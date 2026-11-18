package com.example.animap.ui.opening

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.animap.ui.theme.BrandOrange
import com.example.animap.ui.theme.BrandTeal
import com.example.animap.ui.theme.BrandYellow
import com.example.animap.ui.theme.Cream
import com.example.animap.ui.theme.InkBrown

// Illustration-only colors (kept here because they are not part of the app theme)
private val MapBase = Color(0xFFF6E9DA)
private val MapBlock = Color(0xFFEFDBC3)
private val MapPark = Color(0xFFCFE8E6)
private val MapRiver = Color(0xFF9FD5D0)
private val DogFace = Color(0xFFEAD0AE)
private val DogEar = Color(0xFFB9774A)
private val DogPatch = Color(0xFFD9A06B)
private val CatInnerEar = Color(0xFFEE7F2D)
private val CatNose = Color(0xFFE98A8A)

/**
 * Map background, radar, pins, and the peeking dog and cat.
 * The dog and cat sit at 55.5% of the height, just above the bottom sheet
 * (the sheet in OpeningScreen starts at 58% of the height).
 */
@Composable
fun OpeningArtwork(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawRect(MapBase)

        // Parks and water patches
        mapBlock(0.72f, 0.04f, 0.25f, 0.09f, MapPark, w, h)
        mapBlock(0.02f, 0.20f, 0.12f, 0.06f, MapPark, w, h)
        mapBlock(0.36f, 0.28f, 0.20f, 0.09f, MapPark, w, h)

        // City blocks
        mapBlock(0.06f, 0.11f, 0.13f, 0.09f, MapBlock, w, h)
        mapBlock(0.62f, 0.07f, 0.13f, 0.06f, MapBlock, w, h)
        mapBlock(0.08f, 0.37f, 0.11f, 0.09f, MapBlock, w, h)
        mapBlock(0.68f, 0.36f, 0.15f, 0.08f, MapBlock, w, h)
        mapBlock(0.60f, 0.26f, 0.10f, 0.07f, MapBlock, w, h)

        // River
        val river = Path().apply {
            moveTo(-0.05f * w, 0.52f * h)
            cubicTo(0.30f * w, 0.47f * h, 0.60f * w, 0.58f * h, 1.05f * w, 0.51f * h)
        }
        drawPath(
            path = river,
            color = MapRiver,
            style = Stroke(width = 0.07f * w, cap = StrokeCap.Round)
        )

        // Roads
        val roadWidth = 0.035f * w
        drawLine(Color.White, Offset(0f, 0.155f * h), Offset(w, 0.155f * h), roadWidth)
        drawLine(Color.White, Offset(0f, 0.45f * h), Offset(w, 0.45f * h), roadWidth)
        drawLine(Color.White, Offset(0.27f * w, 0f), Offset(0.27f * w, 0.60f * h), roadWidth)
        drawLine(Color.White, Offset(0.56f * w, 0f), Offset(0.56f * w, 0.60f * h), roadWidth)
        drawLine(Color.White, Offset(0.90f * w, 0f), Offset(0.90f * w, 0.60f * h), roadWidth)

        // Radar rings around the main pin
        val radarCenter = Offset(0.5f * w, 0.31f * h)
        val ringStroke = 2.dp.toPx()
        drawCircle(BrandOrange.copy(alpha = 0.10f), radius = 0.36f * w, center = radarCenter)
        drawCircle(
            color = BrandOrange.copy(alpha = 0.55f),
            radius = 0.36f * w,
            center = radarCenter,
            style = Stroke(
                width = ringStroke,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 8.dp.toPx()))
            )
        )
        drawCircle(
            BrandOrange.copy(alpha = 0.35f), radius = 0.25f * w, center = radarCenter,
            style = Stroke(width = ringStroke)
        )
        drawCircle(BrandOrange.copy(alpha = 0.12f), radius = 0.14f * w, center = radarCenter)
        drawCircle(
            BrandOrange.copy(alpha = 0.45f), radius = 0.14f * w, center = radarCenter,
            style = Stroke(width = ringStroke)
        )

        // Small pins
        drawPin(Offset(0.20f * w, 0.24f * h), 0.04f * w, BrandTeal, paw = false)
        drawPin(Offset(0.83f * w, 0.21f * h), 0.04f * w, BrandYellow, paw = false)
        drawPin(Offset(0.82f * w, 0.44f * h), 0.04f * w, BrandTeal, paw = false)
        drawPin(Offset(0.22f * w, 0.45f * h), 0.04f * w, BrandYellow, paw = false)

        // Main pin with ground shadow
        val mainTip = Offset(0.5f * w, 0.345f * h)
        drawOval(
            color = Color.Black.copy(alpha = 0.18f),
            topLeft = Offset(mainTip.x - 0.05f * w, mainTip.y - 0.01f * w),
            size = Size(0.10f * w, 0.03f * w)
        )
        drawPin(mainTip, 0.12f * w, BrandOrange, paw = true)

        // Dog and cat peeking above the sheet
        drawDog(cx = 0.24f * w, cy = 0.555f * h, r = 0.11f * w)
        drawCat(cx = 0.78f * w, cy = 0.555f * h, r = 0.10f * w)
    }
}

private fun DrawScope.mapBlock(
    x: Float, y: Float, bw: Float, bh: Float, color: Color, w: Float, h: Float
) {
    drawRoundRect(
        color = color,
        topLeft = Offset(x * w, y * h),
        size = Size(bw * w, bh * h),
        cornerRadius = CornerRadius(0.02f * w)
    )
}

/** Teardrop pin. [tip] is the bottom point, [r] is the radius of the round head. */
private fun DrawScope.drawPin(tip: Offset, r: Float, fill: Color, paw: Boolean) {
    val c = Offset(tip.x, tip.y - 1.7f * r)
    val path = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(c.x - r * 0.809f, c.y + r * 0.588f)
        arcTo(Rect(c.x - r, c.y - r, c.x + r, c.y + r), 144f, 252f, false)
        close()
    }
    // White outline, then colored fill
    drawPath(path, Color.White, style = Stroke(width = r * 0.4f, join = StrokeJoin.Round))
    drawPath(path, fill)

    if (paw) {
        drawCircle(Color.White, radius = r * 0.55f, center = c)
        // Paw pad
        drawOval(
            color = InkBrown,
            topLeft = Offset(c.x - r * 0.22f, c.y + r * 0.0f),
            size = Size(r * 0.44f, r * 0.34f)
        )
        // Toes
        val toes = listOf(
            Offset(-0.26f, -0.10f), Offset(-0.09f, -0.27f),
            Offset(0.09f, -0.27f), Offset(0.26f, -0.10f)
        )
        toes.forEach { t ->
            drawCircle(InkBrown, radius = r * 0.09f, center = Offset(c.x + t.x * r, c.y + t.y * r))
        }
    } else {
        drawCircle(Color.White, radius = r * 0.38f, center = c)
    }
}

private fun DrawScope.drawDog(cx: Float, cy: Float, r: Float) {
    // Ears (behind the face)
    drawOval(DogEar, Offset(cx - r * 1.30f, cy - r * 0.55f), Size(r * 0.60f, r * 1.25f))
    drawOval(DogEar, Offset(cx + r * 0.70f, cy - r * 0.55f), Size(r * 0.60f, r * 1.25f))
    // Face
    drawCircle(DogFace, radius = r, center = Offset(cx, cy))
    // Patch over the left eye
    drawCircle(DogPatch, radius = r * 0.32f, center = Offset(cx - r * 0.42f, cy - r * 0.08f))
    // Muzzle
    drawOval(Cream, Offset(cx - r * 0.45f, cy + r * 0.05f), Size(r * 0.90f, r * 0.70f))
    // Eyes
    drawCircle(InkBrown, radius = r * 0.09f, center = Offset(cx - r * 0.38f, cy - r * 0.08f))
    drawCircle(InkBrown, radius = r * 0.09f, center = Offset(cx + r * 0.38f, cy - r * 0.08f))
    // Nose
    drawOval(InkBrown, Offset(cx - r * 0.16f, cy + r * 0.12f), Size(r * 0.32f, r * 0.22f))
}

private fun DrawScope.drawCat(cx: Float, cy: Float, r: Float) {
    // Outer ears
    val leftEar = Path().apply {
        moveTo(cx - r * 0.95f, cy - r * 0.20f)
        lineTo(cx - r * 0.80f, cy - r * 1.25f)
        lineTo(cx - r * 0.10f, cy - r * 0.75f)
        close()
    }
    val rightEar = Path().apply {
        moveTo(cx + r * 0.95f, cy - r * 0.20f)
        lineTo(cx + r * 0.80f, cy - r * 1.25f)
        lineTo(cx + r * 0.10f, cy - r * 0.75f)
        close()
    }
    drawPath(leftEar, BrandYellow)
    drawPath(rightEar, BrandYellow)

    // Inner ears
    val leftInner = Path().apply {
        moveTo(cx - r * 0.80f, cy - r * 0.45f)
        lineTo(cx - r * 0.72f, cy - r * 1.00f)
        lineTo(cx - r * 0.32f, cy - r * 0.72f)
        close()
    }
    val rightInner = Path().apply {
        moveTo(cx + r * 0.80f, cy - r * 0.45f)
        lineTo(cx + r * 0.72f, cy - r * 1.00f)
        lineTo(cx + r * 0.32f, cy - r * 0.72f)
        close()
    }
    drawPath(leftInner, CatInnerEar)
    drawPath(rightInner, CatInnerEar)

    // Face and muzzle
    drawCircle(BrandYellow, radius = r, center = Offset(cx, cy))
    drawOval(Cream, Offset(cx - r * 0.40f, cy + r * 0.05f), Size(r * 0.80f, r * 0.60f))

    // Eyes (teal with dark pupils)
    listOf(-0.40f, 0.40f).forEach { dx ->
        drawCircle(BrandTeal, radius = r * 0.15f, center = Offset(cx + dx * r, cy - r * 0.10f))
        drawCircle(InkBrown, radius = r * 0.07f, center = Offset(cx + dx * r, cy - r * 0.10f))
    }

    // Nose
    drawOval(CatNose, Offset(cx - r * 0.09f, cy + r * 0.10f), Size(r * 0.18f, r * 0.12f))

    // Whiskers
    val whisker = InkBrown.copy(alpha = 0.6f)
    val whiskerWidth = 1.5.dp.toPx()
    listOf(-1f, 1f).forEach { side ->
        drawLine(
            whisker,
            Offset(cx + side * r * 0.50f, cy + r * 0.22f),
            Offset(cx + side * r * 1.30f, cy + r * 0.12f),
            whiskerWidth
        )
        drawLine(
            whisker,
            Offset(cx + side * r * 0.50f, cy + r * 0.32f),
            Offset(cx + side * r * 1.30f, cy + r * 0.38f),
            whiskerWidth
        )
    }
}