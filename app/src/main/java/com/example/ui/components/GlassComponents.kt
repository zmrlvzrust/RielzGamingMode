package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCyanDim
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ThermalCool
import com.example.ui.theme.ThermalCritical
import com.example.ui.theme.ThermalGood
import com.example.ui.theme.ThermalHot
import com.example.ui.theme.ThermalWarm

/**
 * Tactile spring-scale wrapper for organic, responsive console-feel interactions.
 */
@Composable
fun rememberPressScale(interactionSource: MutableInteractionSource): Float {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.972f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 560f),
        label = "pressScale"
    )
    return scale
}

/**
 * Quiet tonal panel: separates by surface elevation & whisper hairline instead of loud cyan borders.
 * Only draws an accent rim when explicitly supplied (e.g. selected/active/warning state).
 */
@Composable
fun CyberCard(
    modifier: Modifier = Modifier,
    borderColor: Color = GlassStroke,
    cornerRadius: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 15.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val scale = if (onClick != null) rememberPressScale(interactionSource) else 1f

    val isDefaultBorder = borderColor == GlassStroke
    val borderStroke = if (isDefaultBorder) {
        BorderStroke(
            0.85.dp,
            Brush.verticalGradient(
                listOf(
                    ElectricBlue.copy(alpha = 0.24f),
                    ElectricBlue.copy(alpha = 0.08f),
                    Color.Transparent
                )
            )
        )
    } else {
        BorderStroke(
            1.05.dp,
            Brush.verticalGradient(
                listOf(
                    borderColor.copy(alpha = 0.80f),
                    borderColor.copy(alpha = 0.28f),
                    borderColor.copy(alpha = 0.10f)
                )
            )
        )
    }

    val surfaceBrush = if (isDefaultBorder) {
        Brush.verticalGradient(
            listOf(
                Color(0xFF0E253F).copy(alpha = 0.94f),
                CarbonSurface.copy(alpha = 0.96f),
                Color(0xFF06101E).copy(alpha = 0.98f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                borderColor.copy(alpha = 0.14f),
                CarbonSurface.copy(alpha = 0.96f),
                Color(0xFF06101E).copy(alpha = 0.98f)
            )
        )
    }

    val baseModifier = modifier
        .scale(scale)
        .fillMaxWidth()
        .clip(shape)
        .background(surfaceBrush)
        .border(borderStroke, shape)
        .then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(color = NeonCyan.copy(alpha = 0.20f)),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                )
            } else Modifier
        )
        .padding(contentPadding)

    Column(modifier = baseModifier, content = content)
}

/**
 * Clean grouped container for lists (prevents "card inside card inside card" clutter).
 */
@Composable
fun GroupedListCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF0C2038).copy(alpha = 0.94f),
                        CarbonSurface.copy(alpha = 0.96f),
                        Color(0xFF06101E).copy(alpha = 0.98f)
                    )
                )
            )
            .border(
                BorderStroke(
                    0.85.dp,
                    Brush.verticalGradient(
                        listOf(
                            ElectricBlue.copy(alpha = 0.24f),
                            ElectricBlue.copy(alpha = 0.06f)
                        )
                    )
                ),
                shape
            ),
        content = content
    )
}

@Composable
fun HairlineDivider(startPadding: Dp = 0.dp) {
    HorizontalDivider(
        modifier = Modifier.padding(start = startPadding),
        thickness = 0.6.dp,
        color = HairlineBorder
    )
}

@Composable
fun SectionOverline(
    title: String,
    trailing: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.1.sp
        )
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Smooth rolling numeral transition so live telemetry numbers glide instead of snapping stiffly.
 */
@Composable
fun RollingNumberText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (slideInVertically(tween(220)) { it / 3 } + fadeIn(tween(180))) togetherWith
                (slideOutVertically(tween(180)) { -it / 3 } + fadeOut(tween(140)))
        },
        modifier = modifier,
        label = "rollingNumber"
    ) { value ->
        Text(
            text = value,
            style = style,
            color = color,
            maxLines = 1
        )
    }
}

@Composable
fun AccentSectionBanner(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    accent: Color = NeonCyan,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .width(2.5.dp)
                .height(if (subtitle != null) 28.dp else 16.dp)
                .clip(RoundedCornerShape(50))
                .background(accent.copy(alpha = 0.85f))
        )
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                letterSpacing = 0.2.sp
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun StatusPill(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.12f))
            .border(0.7.dp, color.copy(alpha = 0.34f), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(11.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

/**
 * Clean radial hardware gauge pod for telemetry detail views.
 */
@Composable
fun RadialGaugePod(
    label: String,
    value: String,
    unit: String = "",
    badge: String? = null,
    progress: Float?,
    accent: Color = NeonCyan,
    modifier: Modifier = Modifier
) {
    val target = (progress ?: 0f).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = target,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 110f),
        label = "gaugeArc"
    )
    val hasData = progress != null

    CyberCard(
        modifier = modifier,
        cornerRadius = 20.dp,
        contentPadding = 12.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1
            )
            if (badge != null) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent.copy(alpha = 0.9f),
                    maxLines = 1
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(74.dp)) {
                val strokeWidth = 5.5.dp.toPx()
                val inset = strokeWidth / 2f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val startAngle = 140f
                val sweepTotal = 260f

                drawArc(
                    color = Color.White.copy(alpha = 0.06f),
                    startAngle = startAngle,
                    sweepAngle = sweepTotal,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                if (hasData && animatedProgress > 0.01f) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(accent.copy(alpha = 0.55f), accent, Color.White.copy(alpha = 0.85f), accent)
                        ),
                        startAngle = startAngle,
                        sweepAngle = sweepTotal * animatedProgress,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                RollingNumberText(
                    text = value,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
                if (unit.isNotBlank()) {
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }
    }
}

@Composable
fun MetricTile(
    label: String,
    value: String,
    unit: String = "",
    badge: String? = null,
    accent: Color = NeonCyan,
    icon: ImageVector? = null,
    progress: Float? = null,
    modifier: Modifier = Modifier
) {
    CyberCard(
        modifier = modifier,
        cornerRadius = 18.dp,
        contentPadding = 13.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accent.copy(alpha = 0.85f),
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    maxLines = 1
                )
            }
            if (badge != null) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent.copy(alpha = 0.85f),
                    maxLines = 1
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            RollingNumberText(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
            if (unit.isNotBlank()) {
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
        }
        if (progress != null) {
            val anim by animateFloatAsState(
                targetValue = progress.coerceIn(0f, 1f),
                animationSpec = spring(dampingRatio = 0.82f, stiffness = 140f),
                label = "metricBar"
            )
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.06f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(anim)
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(accent)
                )
            }
        }
    }
}

@Composable
fun LiveSparklineChart(
    samples: List<Float>,
    lineColor: Color = NeonCyan,
    minValue: Float? = null,
    maxValue: Float? = null,
    height: Dp = 56.dp,
    showContainer: Boolean = true,
    modifier: Modifier = Modifier
) {
    val boxMod = if (showContainer) {
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianBlack.copy(alpha = 0.45f))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    } else {
        modifier
            .fillMaxWidth()
            .height(height)
    }

    Box(modifier = boxMod) {
        if (samples.size < 2) {
            if (showContainer) {
                Text(
                    text = "Menunggu sampel live...",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        } else {
            Canvas(modifier = Modifier.fillMaxWidth().height(if (showContainer) height - 12.dp else height)) {
                val min = minValue ?: (samples.minOrNull() ?: 0f)
                val max = (maxValue ?: (samples.maxOrNull() ?: 100f)).coerceAtLeast(min + 1f)
                val w = size.width
                val h = size.height

                val linePath = Path()
                val fillPath = Path()
                val coords = samples.mapIndexed { idx, value ->
                    val x = (idx.toFloat() / (samples.size - 1)) * w
                    val norm = ((value - min) / (max - min)).coerceIn(0f, 1f)
                    val y = h - norm * h
                    Offset(x, y)
                }

                linePath.moveTo(coords.first().x, coords.first().y)
                fillPath.moveTo(coords.first().x, h)
                fillPath.lineTo(coords.first().x, coords.first().y)

                for (i in 0 until coords.lastIndex) {
                    val p0 = coords[i]
                    val p1 = coords[i + 1]
                    val midX = (p0.x + p1.x) / 2f
                    val midY = (p0.y + p1.y) / 2f
                    linePath.quadraticTo(p0.x, p0.y, midX, midY)
                    fillPath.quadraticTo(p0.x, p0.y, midX, midY)
                }
                linePath.lineTo(coords.last().x, coords.last().y)
                fillPath.lineTo(coords.last().x, coords.last().y)
                fillPath.lineTo(w, h)
                fillPath.close()

                // Subtle cockpit grid hairlines
                drawLine(
                    color = Color.White.copy(alpha = 0.05f),
                    start = Offset(0f, h * 0.33f),
                    end = Offset(w, h * 0.33f),
                    strokeWidth = 0.8.dp.toPx()
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.05f),
                    start = Offset(0f, h * 0.66f),
                    end = Offset(w, h * 0.66f),
                    strokeWidth = 0.8.dp.toPx()
                )

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.04f), Color.Transparent)
                    )
                )
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 2.1.dp.toPx(), cap = StrokeCap.Round)
                )
                val last = coords.last()
                drawCircle(color = lineColor.copy(alpha = 0.28f), radius = 6.dp.toPx(), center = last)
                drawCircle(color = lineColor, radius = 3.dp.toPx(), center = last)
                drawCircle(color = Color.White, radius = 1.3.dp.toPx(), center = last)
            }
        }
    }
}

@Composable
fun NeonActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    testTag: String = "neon_button"
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressScale = if (enabled) rememberPressScale(interactionSource) else 1f

    val infinite = rememberInfiniteTransition(label = "ctaGlow")
    val pulseAlpha by if (isActive && enabled) {
        infinite.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Reverse),
            label = "pulse"
        )
    } else {
        remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    }

    val brush = when {
        !enabled -> Brush.horizontalGradient(listOf(ElevatedCarbon, ElevatedCarbon))
        isActive -> Brush.horizontalGradient(
            listOf(ThermalCritical.copy(alpha = pulseAlpha), Color(0xFFE11D48).copy(alpha = pulseAlpha))
        )
        else -> Brush.horizontalGradient(listOf(Color(0xFF1EC8FF), Color(0xFF0284C7)))
    }

    val fgColor = when {
        !enabled -> TextMuted
        isActive -> Color.White
        else -> ObsidianBlack
    }

    Box(
        modifier = modifier
            .scale(pressScale)
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(brush)
            .border(
                width = 0.8.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (enabled) 0.32f else 0.06f),
                        Color.Transparent
                    )
                ),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = Color.White.copy(alpha = 0.25f)),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                }
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = fgColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ShizukuRequiredBanner(
    onOpenShizuku: () -> Unit,
    message: String = "Shizuku belum tersambung. Kontrol sistem (downscale, Game Mode, DND) dinonaktifkan."
) {
    CyberCard(
        borderColor = ThermalWarm,
        cornerRadius = 16.dp,
        onClick = onOpenShizuku,
        contentPadding = 12.dp,
        modifier = Modifier.testTag("shizuku_required_banner")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.WarningAmber,
                contentDescription = "Shizuku required",
                tint = ThermalWarm,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Shizuku Diperlukan",
                    style = MaterialTheme.typography.titleSmall,
                    color = ThermalWarm,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            StatusPill(label = "ATUR", color = ThermalWarm)
        }
    }
}

@Composable
fun SubScreenTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        color = Color.Transparent,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onBack()
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(CarbonSurface)
                    .border(0.6.dp, HairlineBorder, CircleShape)
                    .testTag("subscreen_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun InfoKeyValueRow(label: String, value: String, valueColor: Color = TextPrimary) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = valueColor,
            maxLines = 2
        )
    }
}

fun thermalColorFor(levelLabel: String): Color = when (levelLabel.lowercase()) {
    "cool" -> ThermalCool
    "normal" -> ThermalGood
    "warm" -> ThermalWarm
    "hot" -> ThermalHot
    "very hot", "critical" -> ThermalCritical
    else -> TextSecondary
}
