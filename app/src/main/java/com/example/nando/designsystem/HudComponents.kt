package com.example.nando.designsystem

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

@Composable
fun HudBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0A1E3D),
                        NandoColors.MidnightNavy,
                        NandoColors.DeepSpace
                    )
                )
            )
            .drawBehind {
                val step = 48.dp.toPx()
                val gridColor = NandoColors.ElectricCyan.copy(alpha = 0.045f)
                var x = 0f
                while (x <= size.width) {
                    drawLine(
                        color = gridColor,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1f
                    )
                    x += step
                }
                var y = 0f
                while (y <= size.height) {
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                    y += step
                }
            }
    ) {
        content()
    }
}

@Composable
fun HudPanel(
    title: String,
    modifier: Modifier = Modifier,
    accentColor: Color = NandoColors.ElectricCyan,
    trailingBadge: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = NandoColors.PanelSurface.copy(alpha = 0.84f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.38f)),
        tonalElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val corner = 12.dp.toPx()
                    val stroke = 2.dp.toPx()
                    val c = accentColor.copy(alpha = 0.85f)
                    // Top-left corner bracket
                    drawLine(c, Offset(0f, corner), Offset(0f, 0f), stroke)
                    drawLine(c, Offset(0f, 0f), Offset(corner, 0f), stroke)
                    // Bottom-right corner bracket
                    drawLine(c, Offset(size.width - corner, size.height), Offset(size.width, size.height), stroke)
                    drawLine(c, Offset(size.width, size.height), Offset(size.width, size.height - corner), stroke)
                }
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = title.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (trailingBadge != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusBadge(
                        label = trailingBadge,
                        color = accentColor
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
fun StatusBadge(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1
        )
    }
}

@Composable
fun NandoCoreReactor(
    isOnline: Boolean,
    animationsEnabled: Boolean,
    activeBrainLabel: String,
    size: Dp = 220.dp,
    modifier: Modifier = Modifier
) {
    val coreDescription = stringResource(R.string.cd_nando_core)
    val infiniteTransition = rememberInfiniteTransition(label = "nando_core_anim")

    val outerRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outer_ring_rotation"
    )
    val innerRotation by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 11000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "inner_ring_rotation"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val rotA = if (animationsEnabled) outerRotation else 18f
    val rotB = if (animationsEnabled) innerRotation else -24f
    val glowAlpha = if (animationsEnabled) pulseAlpha else 0.6f

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = coreDescription },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            // Ambient radial halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NandoColors.ElectricCyan.copy(alpha = glowAlpha * 0.28f),
                        NandoColors.SapphireBlue.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )

            // Outer dashed telemetry ring
            rotate(degrees = rotA, pivot = center) {
                val ringRadius = radius * 0.90f
                val arcRect = Size(ringRadius * 2f, ringRadius * 2f)
                val topLeft = Offset(center.x - ringRadius, center.y - ringRadius)
                for (i in 0 until 6) {
                    drawArc(
                        color = NandoColors.ElectricCyan.copy(alpha = 0.72f),
                        startAngle = i * 60f + 8f,
                        sweepAngle = 42f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcRect,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // Middle segmented energy ring
            rotate(degrees = rotB, pivot = center) {
                val midRadius = radius * 0.75f
                val arcRect = Size(midRadius * 2f, midRadius * 2f)
                val topLeft = Offset(center.x - midRadius, center.y - midRadius)
                for (i in 0 until 4) {
                    drawArc(
                        color = NandoColors.NeonAzure.copy(alpha = 0.85f),
                        startAngle = i * 90f + 12f,
                        sweepAngle = 62f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcRect,
                        style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Butt)
                    )
                }
            }

            // Inner precision circle
            drawCircle(
                color = NandoColors.ElectricCyan.copy(alpha = 0.32f),
                radius = radius * 0.60f,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Core fill circle
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NandoColors.PanelElevated,
                        NandoColors.DeepSpace
                    ),
                    center = center,
                    radius = radius * 0.56f
                ),
                radius = radius * 0.56f,
                center = center
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "NANDO",
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = 22.sp,
                    letterSpacing = 3.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = NandoColors.ElectricCyan
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (isOnline) NandoColors.StatusOnline else NandoColors.StatusWarning)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isOnline) "ONLINE" else "LOCAL",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isOnline) NandoColors.StatusOnline else NandoColors.StatusWarning
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = activeBrainLabel,
                style = MaterialTheme.typography.labelSmall,
                color = NandoColors.TextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun HolographicGlobeCard(
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = NandoColors.PanelSurface.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, NandoColors.ElectricCyan.copy(alpha = 0.30f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, NandoColors.ElectricCyan.copy(alpha = 0.6f), CircleShape)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_holo_globe),
                    contentDescription = stringResource(R.string.cd_holo_globe),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "GLOBAL TELEMETRY LINK",
                    style = MaterialTheme.typography.labelLarge,
                    color = NandoColors.ElectricCyan
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Strict Approval Gate active. Zero background network or device automation.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NandoColors.TextSecondary
                )
            }
        }
    }
}

@Composable
fun VoiceWaveformBar(
    isListening: Boolean,
    isSpeaking: Boolean = false,
    rmsLevel: Float = 0f,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "waveform")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Canvas(
        modifier = modifier
            .height(26.dp)
            .fillMaxWidth()
    ) {
        val barCount = 16
        val spacing = size.width / barCount
        val barWidth = (spacing * 0.48f).coerceAtLeast(3f)
        val activeColor = when {
            isListening -> NandoColors.ElectricCyan
            isSpeaking -> NandoColors.StatusOnline
            else -> NandoColors.HudBorderBright.copy(alpha = 0.45f)
        }
        for (i in 0 until barCount) {
            val amplitude = when {
                isListening -> {
                    val dynamicBoost = (0.30f + rmsLevel * 0.65f).coerceIn(0.25f, 0.96f)
                    val wave = kotlin.math.abs(kotlin.math.sin(phase + i * 0.6f))
                    (0.20f + dynamicBoost * wave).coerceIn(0.18f, 0.96f)
                }
                isSpeaking -> {
                    0.28f + 0.65f * kotlin.math.abs(kotlin.math.sin(phase * 1.4f + i * 0.5f))
                }
                else -> {
                    val centerBias = 1f - kotlin.math.abs(i - barCount / 2f) / (barCount / 2f)
                    0.18f + 0.16f * centerBias
                }
            }
            val barHeight = size.height * amplitude
            val x = i * spacing + (spacing - barWidth) / 2f
            val y = (size.height - barHeight) / 2f
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
