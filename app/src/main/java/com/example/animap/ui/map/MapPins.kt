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
import com.example.animap.ui.theme.BrandAmber
import com.example.animap.ui.theme.BrandOrange
import com.example.animap.ui.theme.BrandTeal
import com.example.animap.ui.theme.BrandTealDeep
import com.example.animap.ui.theme.ErrorRed
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.SurfaceWhite
import kotlin.math.sqrt

fun PinKind.color(): Color = when (this) {
    PinKind.CRITICAL -> ErrorRed
    PinKind.URGENT -> BrandOrange
    PinKind.MODERATE -> BrandAmber
    PinKind.UNVERIFIED -> SurfaceWhite
    PinKind.RESOLVED -> BrandTeal
}

fun PinKind.glyph(): String = when (this) {
    PinKind.CRITICAL, PinKind.URGENT -> "!"
    PinKind.MODERATE -> "i"
    PinKind.UNVERIFIED -> "?"
    PinKind.RESOLVED -> "✓"
}

fun PinKind.onColor(): Color = when (this) {
    PinKind.MODERATE, PinKind.UNVERIFIED -> InkBrown
    else -> SurfaceWhite
}

class MapIcon(val bitmap: Bitmap, val anchorX: Float, val anchorY: Float)

object MapIcons {
    private val cache = HashMap<String, MapIcon>()

    fun pin(context: Context, kind: PinKind, selected: Boolean): MapIcon =
        cache.getOrPut("pin-${kind.name}-$selected") {
            drawPin(context.resources.displayMetrics.density, kind, selected)
        }

    fun cluster(context: Context, count: Int, highestKind: PinKind = PinKind.MODERATE): MapIcon =
        cache.getOrPut("cluster-$count-${highestKind.name}") {
            drawCluster(context.resources.displayMetrics.density, count, highestKind)
        }

    fun userDot(context: Context): MapIcon =
        cache.getOrPut("user") { drawUserDot(context.resources.displayMetrics.density) }

    // ---------- drawing ----------

    private fun drawPin(d: Float, kind: PinKind, selected: Boolean): MapIcon {
        val scale = if (selected) 1.3f else 1f
        val w = 36f * scale * d
        val r = w / 2f
        val bodyH = 46f * scale * d
        val pad = 4f * d
        val shadowHalf = 3.5f * d

        val width = (w + pad * 2).toInt()
        val height = (pad + bodyH + shadowHalf).toInt()
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val cx = pad + r
        val cy = pad + r
        val tipY = pad + bodyH

        // Ground shadow
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33000000 }
        canvas.drawOval(
            RectF(cx - 8f * scale * d, tipY - 2.5f * d, cx + 8f * scale * d, tipY + 2.5f * d),
            shadow,
        )

        // Exact tangent triangle so the teardrop sides meet the circle smoothly
        val dTip = tipY - cy
        val sinA = (r / dTip).coerceIn(-1f, 1f)
        val cosA = sqrt((1f - sinA * sinA).coerceAtLeast(0f))
        val tanY = cy + r * sinA
        val tanDx = r * cosA

        val circlePath = Path().apply {
            addCircle(cx, cy, r, Path.Direction.CW)
        }
        val tipPath = Path().apply {
            moveTo(cx - tanDx, tanY)
            lineTo(cx, tipY)
            lineTo(cx + tanDx, tanY)
            close()
        }
        val teardrop = Path().apply {
            op(circlePath, tipPath, Path.Op.UNION)
        }

        // Fill
        canvas.drawPath(
            teardrop,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = kind.color().toArgb()
            },
        )

        // Crisp border (dark for unverified white pin, white for colored pins)
        canvas.drawPath(
            teardrop,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f * d
                strokeJoin = Paint.Join.ROUND
                color = if (kind == PinKind.UNVERIFIED) InkBrown.toArgb() else SurfaceWhite.toArgb()
            },
        )

        canvas.drawCenteredText(
            kind.glyph(),
            cx,
            cy,
            textPaint(kind.onColor().toArgb(), 17f * scale * d),
        )

        return MapIcon(bmp, anchorX = 0.5f, anchorY = tipY / height)
    }

    private fun drawCluster(d: Float, count: Int, highestKind: PinKind): MapIcon {
        val size = (46f * d).toInt()
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val c = size / 2f
        val r = 19.5f * d

        val ringColor = when (highestKind) {
            PinKind.CRITICAL -> ErrorRed.toArgb()
            PinKind.URGENT -> BrandOrange.toArgb()
            PinKind.RESOLVED -> BrandTeal.toArgb()
            else -> InkBrown.toArgb()
        }

        canvas.drawCircle(c, c + 1.5f * d, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x26000000 })
        canvas.drawCircle(c, c, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SurfaceWhite.toArgb() })
        canvas.drawCircle(
            c, c, r - 1.2f * d,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.6f * d
                color = ringColor
            },
        )
        canvas.drawCenteredText(count.toString(), c, c, textPaint(InkBrown.toArgb(), 15.5f * d))
        return MapIcon(bmp, 0.5f, 0.5f)
    }

    private fun drawUserDot(d: Float): MapIcon {
        val size = (44f * d).toInt()
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val c = size / 2f
        val teal = BrandTealDeep.toArgb()

        canvas.drawCircle(c, c, 20f * d, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = teal; alpha = 56 })
        canvas.drawCircle(c, c, 9.5f * d, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SurfaceWhite.toArgb() })
        canvas.drawCircle(c, c, 7f * d, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = teal })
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