package com.example.animap.ui.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.QuestionMark
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorNode
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.animap.ui.theme.AniMapTheme
import com.example.animap.ui.theme.BrandAmber
import com.example.animap.ui.theme.BrandOrange
import com.example.animap.ui.theme.BrandTeal
import com.example.animap.ui.theme.BrandTealDeep
import com.example.animap.ui.theme.Cream
import com.example.animap.ui.theme.ErrorRed
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkBrownSoft
import com.example.animap.ui.theme.SurfaceWhite
import java.util.Locale
import kotlin.math.sqrt

fun PinKind.color(): Color = when (this) {
    PinKind.CRITICAL -> ErrorRed
    PinKind.URGENT -> BrandOrange
    PinKind.MODERATE -> BrandAmber
    PinKind.UNVERIFIED -> SurfaceWhite
    PinKind.RESOLVED -> BrandTeal
}

fun PinKind.outlineColor(): Color = when (this) {
    PinKind.CRITICAL -> lerp(ErrorRed, InkBrown, 0.36f)
    PinKind.URGENT -> lerp(BrandOrange, InkBrown, 0.36f)
    PinKind.MODERATE -> lerp(BrandAmber, InkBrown, 0.38f)
    PinKind.UNVERIFIED -> InkBrownSoft
    PinKind.RESOLVED -> BrandTealDeep
}

fun PinKind.icon(): ImageVector = when (this) {
    PinKind.CRITICAL -> Icons.Rounded.Warning
    PinKind.URGENT -> Icons.Rounded.PriorityHigh
    PinKind.MODERATE -> Icons.Rounded.Pets
    PinKind.UNVERIFIED -> Icons.Rounded.QuestionMark
    PinKind.RESOLVED -> Icons.Rounded.Check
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
        val tipR = 3.6f * scale * d
        val bodyH = 46f * scale * d
        val pad = 4.5f * d
        val shadowHalf = 3.5f * d

        val width = (w + pad * 2).toInt()
        val height = (pad + bodyH + shadowHalf).toInt()
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val cx = pad + r
        val cy = pad + r
        val tipY = pad + bodyH
        val tipCy = tipY - tipR

        // Ground shadow
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33000000 }
        canvas.drawOval(
            RectF(cx - 8f * scale * d, tipY - 2.5f * d, cx + 8f * scale * d, tipY + 2.5f * d),
            shadow,
        )

        // Exact outer common tangents between top head circle and rounded bottom tip circle
        val dCenters = tipCy - cy
        val dr = r - tipR
        val sinA = (dr / dCenters).coerceIn(-1f, 1f)
        val cosA = sqrt((1f - sinA * sinA).coerceIn(0f, 1f))

        val topTanY = cy + r * sinA
        val topTanDx = r * cosA
        val botTanY = tipCy + tipR * sinA
        val botTanDx = tipR * cosA

        val headCircle = Path().apply {
            addCircle(cx, cy, r, Path.Direction.CW)
        }
        val tipCircle = Path().apply {
            addCircle(cx, tipCy, tipR, Path.Direction.CW)
        }
        val bridge = Path().apply {
            moveTo(cx - topTanDx, topTanY)
            lineTo(cx - botTanDx, botTanY)
            lineTo(cx + botTanDx, botTanY)
            lineTo(cx + topTanDx, topTanY)
            close()
        }
        val teardrop = Path().apply {
            op(headCircle, bridge, Path.Op.UNION)
            op(this, tipCircle, Path.Op.UNION)
        }

        // Fill
        canvas.drawPath(
            teardrop,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = kind.color().toArgb()
            },
        )

        // Darker tone-matched border
        canvas.drawPath(
            teardrop,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.2f * d
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                color = kind.outlineColor().toArgb()
            },
        )

        // Official Material Icons.Rounded vector rendered at pin center
        val iconSize = 18f * scale * d
        val iconPath = kind.icon().toAndroidPath(iconSize)
        val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = kind.onColor().toArgb()
            if (kind == PinKind.RESOLVED) {
                style = Paint.Style.FILL_AND_STROKE
                strokeWidth = 1.15f * scale * d
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            } else {
                style = Paint.Style.FILL
            }
        }
        canvas.save()
        canvas.translate(cx - iconSize / 2f, cy - iconSize / 2f)
        canvas.drawPath(iconPath, iconPaint)
        canvas.restore()

        return MapIcon(bmp, anchorX = 0.5f, anchorY = tipY / height)
    }

    private fun ImageVector.toAndroidPath(targetSizePx: Float): Path {
        val nodes = mutableListOf<PathNode>()
        fun collect(node: VectorNode) {
            when (node) {
                is VectorGroup -> node.forEach(::collect)
                is VectorPath -> nodes.addAll(node.pathData)
            }
        }
        collect(root)

        val composePath = PathParser().addPathNodes(nodes).toPath()
        val androidPath = Path(composePath.asAndroidPath())
        val matrix = Matrix().apply {
            setScale(targetSizePx / viewportWidth, targetSizePx / viewportHeight)
        }
        androidPath.transform(matrix)
        return androidPath
    }

    private fun drawCluster(d: Float, count: Int, highestKind: PinKind): MapIcon {
        val size = (46f * d).toInt()
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val c = size / 2f
        val r = 19.5f * d
        val outline = highestKind.outlineColor().toArgb()

        canvas.drawCircle(c, c + 1.5f * d, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x26000000 })
        canvas.drawCircle(
            c,
            c,
            r,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = highestKind.color().toArgb()
            },
        )
        canvas.drawCircle(
            c,
            c,
            r - 1.1f * d,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.2f * d
                color = outline
            },
        )
        canvas.drawCenteredText(
            count.toString(),
            c,
            c,
            textPaint(highestKind.onColor().toArgb(), 15.5f * d),
        )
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

@Preview(showBackground = true, name = "1. Map Pins (Default & Selected)")
@Composable
private fun MapPinsPreview() {
    val context = LocalContext.current

    AniMapTheme {
        Column(
            modifier = Modifier
                .background(Cream)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            listOf(false to "Default", true to "Selected (1.3x)").forEach { (selected, stateLabel) ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stateLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = InkBrownSoft,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        PinKind.entries.forEach { kind ->
                            val bitmap = remember(kind, selected) {
                                MapIcons.pin(context, kind, selected).bitmap.asImageBitmap()
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Image(
                                    bitmap = bitmap,
                                    contentDescription = kind.name,
                                )
                                Text(
                                    text = kind.name.lowercase(Locale.US)
                                        .replaceFirstChar { it.titlecase(Locale.US) },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkBrown,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "2. Clusters & User Location")
@Composable
private fun MapClustersAndUserDotPreview() {
    val context = LocalContext.current
    val clusterSamples = listOf(
        Triple(12, PinKind.CRITICAL, "Critical"),
        Triple(5, PinKind.URGENT, "Urgent"),
        Triple(3, PinKind.MODERATE, "Moderate"),
        Triple(4, PinKind.UNVERIFIED, "Unverified"),
        Triple(8, PinKind.RESOLVED, "Resolved"),
    )

    AniMapTheme {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Cream)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                clusterSamples.forEach { (count, kind, label) ->
                    val bitmap = remember(count, kind) {
                        MapIcons.cluster(context, count, kind).bitmap.asImageBitmap()
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = label,
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = InkBrown,
                        )
                    }
                }
            }

            val userBitmap = remember {
                MapIcons.userDot(context).bitmap.asImageBitmap()
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Image(
                    bitmap = userBitmap,
                    contentDescription = "User location",
                )
                Text(
                    text = "Your location dot",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkBrown,
                )
            }
        }
    }
}