package com.example.animap.ui.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.animap.ui.theme.BrandOrange
import com.example.animap.ui.theme.BrandTeal
import com.example.animap.ui.theme.BrandYellow
import com.example.animap.ui.theme.ErrorRed
import com.example.animap.ui.theme.InkBrown

fun PinKind.color(): Color = when (this) {
    PinKind.CRITICAL -> ErrorRed
    PinKind.URGENT -> BrandOrange
    PinKind.MODERATE -> BrandYellow
    PinKind.UNVERIFIED -> Color.White
    PinKind.RESOLVED -> BrandTeal
}

fun PinKind.glyph(): String = when (this) {
    PinKind.CRITICAL, PinKind.URGENT -> "!"
    PinKind.MODERATE -> "i"
    PinKind.UNVERIFIED -> "?"
    PinKind.RESOLVED -> "✓"
}

/** Text color that stays readable on top of the pin color. */
fun PinKind.onColor(): Color = when (this) {
    PinKind.MODERATE, PinKind.UNVERIFIED -> InkBrown
    else -> Color.White
}

/** A marker bitmap plus the point of the bitmap that sits on the map coordinate. */
class MapIcon(val bitmap: Bitmap, val anchorX: Float, val anchorY: Float)

/**
 * osmdroid markers need bitmaps/drawables (not composables), so the pins from the design
 * are drawn with the Android Canvas here and cached.
 */
object MapIcons {
    private val cache = HashMap<String, MapIcon>()

    fun pin(context: Context, kind: PinKind, selected: Boolean): MapIcon =
        cache.getOrPut("pin-${kind.name}-$selected") {
            drawPin(context.resources.displayMetrics.density, kind, selected)
        }

    fun cluster(context: Context, count: Int): MapIcon =
        cache.getOrPut("cluster-$count") {
            drawCluster(context.resources.displayMetrics.density, count)
        }

    fun userDot(context: Context): MapIcon =
        cache.getOrPut("user") { drawUserDot(context.resources.displayMetrics.density) }

    // ---------- drawing ----------

    private fun drawPin(d: Float, kind: PinKind, selected: Boolean): MapIcon {
        val scale = if (selected) 1.35f else 1f
        val w = 34f * scale * d          // head diameter
        val bodyH = 44f * scale * d      // head + tip
        val pad = 3f * d
        val shadowHalf = 3f * d

        val width = (w + pad * 2).toInt()
        val height = (pad + bodyH + shadowHalf).toInt()
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val cx = pad + w / 2f
        val tipY = pad + bodyH

        // ground shadow
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x2E000000 }
        canvas.drawOval(
            RectF(cx - 8f * scale * d, tipY - 2.5f * d, cx + 8f * scale * d, tipY + 2.5f * d),
            shadow,
        )

        // teardrop = circle + triangle
        val path = Path().apply {
            addOval(RectF(pad, pad, pad + w, pad + w), Path.Direction.CW)
            moveTo(pad + w * 0.17f, pad + w * 0.75f)
            lineTo(cx, tipY)
            lineTo(pad + w * 0.83f, pad + w * 0.75f)
            close()
        }
        canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = kind.color().toArgb() })

        if (kind == PinKind.UNVERIFIED) {
            canvas.drawPath(
                path,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2.5f * d
                    strokeJoin = Paint.Join.ROUND
                    color = InkBrown.toArgb()
                },
            )
        }

        canvas.drawCenteredText(
            kind.glyph(), cx, pad + w / 2f,
            textPaint(kind.onColor().toArgb(), 17f * scale * d),
        )

        return MapIcon(bmp, anchorX = 0.5f, anchorY = tipY / height)
    }

    private fun drawCluster(d: Float, count: Int): MapIcon {
        val size = (44f * d).toInt()
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val c = size / 2f
        val r = 20f * d

        canvas.drawCircle(c, c, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.White.toArgb() })
        canvas.drawCircle(
            c, c, r - d,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f * d
                color = InkBrown.toArgb()
            },
        )
        canvas.drawCenteredText(count.toString(), c, c, textPaint(InkBrown.toArgb(), 16f * d))
        return MapIcon(bmp, 0.5f, 0.5f)
    }

    private fun drawUserDot(d: Float): MapIcon {
        val size = (40f * d).toInt()
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val c = size / 2f
        val teal = 0xFF1F6F6B.toInt()

        canvas.drawCircle(c, c, 18f * d, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = teal; alpha = 64 })
        canvas.drawCircle(c, c, 8f * d, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = teal })
        return MapIcon(bmp, 0.5f, 0.5f)
    }

    private fun textPaint(color: Int, sizePx: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = sizePx
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }

    private fun Canvas.drawCenteredText(text: String, cx: Float, cy: Float, paint: Paint) {
        val fm = paint.fontMetrics
        drawText(text, cx, cy - (fm.ascent + fm.descent) / 2f, paint)
    }
}