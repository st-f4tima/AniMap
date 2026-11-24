package com.example.animap.ui.report.flow

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.animap.data.outbox.AnimalKind
import com.example.animap.data.outbox.Severity
import com.example.animap.ui.theme.BrandOrange
import com.example.animap.ui.theme.BrandSand
import com.example.animap.ui.theme.BrandTeal
import com.example.animap.ui.theme.BrandYellow
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkBrownSoft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

internal val OrangeEdge = Color(0xFFC06F22)
internal val SandEdge = Color(0xFFBBA88F)
internal val LinkOrange = Color(0xFFB4501A)
internal val GreenText = Color(0xFF1E6B3E)
internal val GreenTint = Color(0xFFD9F0DF)
internal val SegmentTrack = Color(0xFFF1E4D4)
private val DisabledFill = Color(0xFFE8DCC8)
private val DisabledEdge = Color(0xFFD5C7B0)

// ---------------------------------------------------------------- buttons

@Composable
internal fun ChunkyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = BrandOrange,
    edge: Color = OrangeEdge,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
) {
    val pill = RoundedCornerShape(50)
    val fill = if (enabled) color else DisabledFill
    val ledge = if (enabled) edge else DisabledEdge
    val content = if (enabled) InkBrown else InkBrownSoft.copy(alpha = 0.7f)
    Box(
        modifier
            .clip(pill)
            .background(ledge)
            .clickable(enabled = enabled && !loading, role = Role.Button, onClick = onClick),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
                .clip(pill)
                .background(fill)
                .heightIn(min = 56.dp)
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (loading) {
                    CircularProgressIndicator(color = InkBrown, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                } else if (icon != null) {
                    Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
                }
                Text(
                    text, maxLines = 1,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold, color = content,
                )
            }
        }
    }
}

@Composable
internal fun OutlinedPillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val pill = RoundedCornerShape(50)
    Box(
        modifier
            .heightIn(min = 56.dp)
            .clip(pill)
            .border(2.dp, InkBrown, pill)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = InkBrown)
    }
}

@Composable
internal fun LinkButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = LinkOrange)
    }
}

@Composable
internal fun RoundIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, tint = InkBrown, modifier = Modifier.size(24.dp))
    }
}

// ---------------------------------------------------------------- layout bits

@Composable
internal fun FlowCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .padding(16.dp),
        content = content,
    )
}

@Composable
internal fun FieldLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = InkBrownSoft,
        modifier = Modifier.padding(bottom = 8.dp).semantics { heading() },
    )
}

@Composable
internal fun StepProgress(step: Int, modifier: Modifier = Modifier, total: Int = 4) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(total) { i ->
            Box(
                Modifier.weight(1f).height(6.dp).clip(CircleShape)
                    .background(if (i <= step) BrandOrange else BrandSand)
            )
        }
    }
}

// ---------------------------------------------------------------- severity

internal data class SeverityPalette(val container: Color, val fill: Color, val onFill: Color, val headline: Color)

@Composable
internal fun severityPalette(s: Severity): SeverityPalette {
    val c = MaterialTheme.colorScheme
    return when (s) {
        Severity.CRITICAL -> SeverityPalette(c.errorContainer, c.error, Color.White, c.error)
        Severity.HIGH -> SeverityPalette(c.primaryContainer, BrandOrange, InkBrown, LinkOrange)
        Severity.MEDIUM -> SeverityPalette(c.tertiaryContainer, BrandYellow, InkBrown, Color(0xFF7A5B00))
        Severity.LOW -> SeverityPalette(c.secondaryContainer, BrandTeal, InkBrown, Color(0xFF1F6A66))
    }
}

@Composable
internal fun SeverityPill(severity: Severity, modifier: Modifier = Modifier) {
    val p = severityPalette(severity)
    Box(modifier.clip(RoundedCornerShape(8.dp)).background(p.fill).padding(horizontal = 14.dp, vertical = 4.dp)) {
        Text(severity.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = p.onFill)
    }
}

// ---------------------------------------------------------------- map pin

@Composable
internal fun ReportPin(modifier: Modifier = Modifier) {
    Canvas(modifier.size(width = 44.dp, height = 58.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w / 2f, h)
            cubicTo(w * 0.1f, h * 0.62f, 0f, h * 0.5f, 0f, w / 2f)
            arcTo(Rect(0f, 0f, w, w), 180f, 180f, false)
            cubicTo(w, h * 0.5f, w * 0.9f, h * 0.62f, w / 2f, h)
            close()
        }
        drawPath(path, BrandOrange)
        drawPath(path, Color.White, style = Stroke(width = 3.dp.toPx(), join = StrokeJoin.Round))
        drawCircle(InkBrown, radius = 6.dp.toPx(), center = Offset(w / 2f, w / 2f))
    }
}

// ---------------------------------------------------------------- photos & avatars

@Composable
internal fun rememberFileBitmap(file: File?, maxEdge: Int = 512): State<ImageBitmap?> =
    produceState<ImageBitmap?>(initialValue = null, file?.path) {
        value = if (file == null) null else withContext(Dispatchers.IO) { decodeSampled(file, maxEdge)?.asImageBitmap() }
    }

private fun decodeSampled(file: File, maxEdge: Int): Bitmap? = try {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxEdge * 2) sample *= 2
    BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
} catch (_: Throwable) { null }

/** Shows the real photo if there is one, otherwise a friendly drawn face. Caller sets size and clip. */
@Composable
internal fun PhotoThumb(
    file: File?,
    animal: AnimalKind,
    injured: Boolean,
    modifier: Modifier = Modifier,
    background: Color = Color(0xFFCFEEEB),
) {
    val bitmap by rememberFileBitmap(file)
    val b = bitmap
    Box(modifier, contentAlignment = Alignment.Center) {
        if (b != null) {
            Image(bitmap = b, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            AnimalAvatar(animal, injured, Modifier.fillMaxSize(), background)
        }
    }
}

@Composable
internal fun AnimalAvatar(animal: AnimalKind, injured: Boolean, modifier: Modifier = Modifier, background: Color = Color(0xFFCFEEEB)) {
    Box(modifier.background(background), contentAlignment = Alignment.Center) {
        when (animal) {
            AnimalKind.DOG -> Canvas(Modifier.fillMaxSize(0.9f)) { dogFace(injured) }
            AnimalKind.CAT -> Canvas(Modifier.fillMaxSize(0.9f)) { catFace(injured) }
            else -> Icon(Icons.Outlined.Pets, contentDescription = null, tint = InkBrown, modifier = Modifier.fillMaxSize(0.5f))
        }
    }
}

private fun DrawScope.dogFace(injured: Boolean) {
    val u = size.minDimension / 100f
    val ear = Color(0xFF7A4A22); val fur = Color(0xFFD69A5E); val cream = Color(0xFFFCEBD3); val ink = Color(0xFF2B1D14)
    drawOval(ear, Offset(4 * u, 28 * u), Size(24 * u, 46 * u))
    drawOval(ear, Offset(72 * u, 28 * u), Size(24 * u, 46 * u))
    drawCircle(fur, 36 * u, Offset(50 * u, 54 * u))
    drawOval(cream, Offset(30 * u, 56 * u), Size(40 * u, 30 * u))
    drawCircle(ink, 4.2f * u, Offset(38 * u, 48 * u))
    drawCircle(ink, 4.2f * u, Offset(62 * u, 48 * u))
    drawOval(ink, Offset(43 * u, 58 * u), Size(14 * u, 10 * u))
    val mouth = Path().apply {
        if (injured) { moveTo(42 * u, 78 * u); quadraticBezierTo(50 * u, 71 * u, 58 * u, 78 * u) }
        else { moveTo(42 * u, 72 * u); quadraticBezierTo(50 * u, 80 * u, 58 * u, 72 * u) }
    }
    drawPath(mouth, ink, style = Stroke(width = 2.4f * u, cap = StrokeCap.Round))
    if (injured) bandage(u)
}

private fun DrawScope.catFace(injured: Boolean) {
    val u = size.minDimension / 100f
    val fur = Color(0xFFE9A25B); val inner = Color(0xFFF6C9A0); val ink = Color(0xFF2B1D14)
    val earL = Path().apply { moveTo(16 * u, 48 * u); lineTo(22 * u, 12 * u); lineTo(46 * u, 30 * u); close() }
    val earR = Path().apply { moveTo(84 * u, 48 * u); lineTo(78 * u, 12 * u); lineTo(54 * u, 30 * u); close() }
    drawPath(earL, fur); drawPath(earR, fur)
    drawCircle(fur, 36 * u, Offset(50 * u, 56 * u))
    drawOval(inner, Offset(34 * u, 62 * u), Size(32 * u, 22 * u))
    drawOval(ink, Offset(33 * u, 46 * u), Size(8 * u, 10 * u))
    drawOval(ink, Offset(59 * u, 46 * u), Size(8 * u, 10 * u))
    drawOval(Color(0xFFB4501A), Offset(45 * u, 60 * u), Size(10 * u, 7 * u))
    val mouth = Path().apply {
        if (injured) { moveTo(42 * u, 77 * u); quadraticBezierTo(50 * u, 71 * u, 58 * u, 77 * u) }
        else { moveTo(42 * u, 71 * u); quadraticBezierTo(50 * u, 79 * u, 58 * u, 71 * u) }
    }
    drawPath(mouth, ink, style = Stroke(width = 2.2f * u, cap = StrokeCap.Round))
    if (injured) bandage(u)
}

private fun DrawScope.bandage(u: Float) {
    val ink = Color(0xFF2B1D14)
    rotate(-18f, pivot = Offset(62 * u, 26 * u)) {
        drawRoundRect(Color.White, Offset(48 * u, 18 * u), Size(30 * u, 16 * u), CornerRadius(8 * u))
        drawRoundRect(ink, Offset(48 * u, 18 * u), Size(30 * u, 16 * u), CornerRadius(8 * u), style = Stroke(2.2f * u))
        drawRect(Color(0xFFB3261E), Offset(60.5f * u, 20 * u), Size(5 * u, 12 * u))
        drawRect(Color(0xFFB3261E), Offset(56 * u, 23.5f * u), Size(14 * u, 5 * u))
    }
}

// ---------------------------------------------------------------- misc helpers

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

internal fun Context.openAppSettings() = startActivity(
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
)

internal fun formatKb(bytes: Long): String = "${maxOf(1L, (bytes + 512) / 1024)} KB"