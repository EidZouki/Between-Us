package com.example.ui.components

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brightness7
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.AvatarOption
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DarkPlum
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassCardSurface
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MintGlow
import com.example.ui.theme.MutedLavenderGrey
import com.example.ui.theme.SoftCoral
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.WarmRose
import com.example.ui.theme.WarmWhite
import kotlinx.coroutines.delay
import kotlin.math.sin

@Composable
fun shouldAnimate(animationsEnabled: Boolean): Boolean {
    return remember(animationsEnabled) {
        animationsEnabled && ValueAnimator.areAnimatorsEnabled()
    }
}

@Composable
fun BetweenUsBackdrop(
    animationsEnabled: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val animate = shouldAnimate(animationsEnabled)
    val infiniteTransition = rememberInfiniteTransition(label = "stars")
    val drift by if (animate) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 6.2831855f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 14000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "star_drift"
        )
    } else {
        remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(MidnightNavy, DarkPlum, MidnightNavy)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft romantic nebula glows
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(WarmRose.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(w * 0.18f, h * 0.16f),
                    radius = w * 0.6f
                ),
                center = Offset(w * 0.18f, h * 0.16f),
                radius = w * 0.6f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(SoftLavender.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(w * 0.85f, h * 0.72f),
                    radius = w * 0.65f
                ),
                center = Offset(w * 0.85f, h * 0.72f),
                radius = w * 0.65f
            )

            // Subtle floating stardust points
            val starSpecs = listOf(
                Triple(0.12f, 0.14f, WarmRose),
                Triple(0.84f, 0.19f, ChampagneGold),
                Triple(0.28f, 0.38f, SoftLavender),
                Triple(0.72f, 0.45f, WarmWhite),
                Triple(0.18f, 0.66f, ChampagneGold),
                Triple(0.88f, 0.62f, WarmRose),
                Triple(0.45f, 0.84f, SoftLavender),
                Triple(0.62f, 0.12f, WarmWhite)
            )
            starSpecs.forEachIndexed { index, (fx, fy, color) ->
                val pulse = 0.35f + 0.35f * sin(drift + index * 1.1f)
                val dy = sin(drift + index) * 8f
                drawCircle(
                    color = color.copy(alpha = pulse.coerceIn(0.15f, 0.75f)),
                    radius = if (index % 2 == 0) 3.5f else 2.2f,
                    center = Offset(w * fx, h * fy + dy)
                )
            }
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = GlassBorder,
    containerColor: Color = GlassCardSurface,
    cornerRadius: Dp = 24.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 4.dp
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            content = content
        )
    }
}

@Composable
fun AvatarBadge(
    avatarId: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val option = AvatarOption.fromId(avatarId)
    val (colors, icon) = avatarVisuals(option)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(colors))
            .border(1.5.dp, WarmWhite.copy(alpha = 0.35f), CircleShape)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = option.label,
            tint = WarmWhite,
            modifier = Modifier.size(size * 0.54f)
        )
    }
}

fun avatarVisuals(option: AvatarOption): Pair<List<Color>, ImageVector> = when (option) {
    AvatarOption.CELESTIAL_ROSE -> listOf(WarmRose, Color(0xFFB45B7A)) to Icons.Rounded.AutoAwesome
    AvatarOption.MOON_LAVENDER -> listOf(SoftLavender, Color(0xFF6B5BA6)) to Icons.Rounded.Nightlight
    AvatarOption.STAR_GOLD -> listOf(ChampagneGold, Color(0xFFB38443)) to Icons.Rounded.Flare
    AvatarOption.AURORA_MINT -> listOf(MintGlow, Color(0xFF3E8C6D)) to Icons.Rounded.WbTwilight
    AvatarOption.SUNSET_AMBER -> listOf(Color(0xFFF39F78), WarmRose) to Icons.Rounded.Brightness7
    AvatarOption.MIDNIGHT_COMET -> listOf(Color(0xFF5D7CF2), SoftLavender) to Icons.Rounded.RocketLaunch
    AvatarOption.CONSTELLATION -> listOf(Color(0xFF9C7CEB), WarmRose) to Icons.Rounded.Hub
    AvatarOption.VELVET_HEART -> listOf(Color(0xFFD9658B), Color(0xFF7B3E6B)) to Icons.Rounded.Favorite
}

@Composable
fun ConnectionStatusPill(
    statusLabel: String,
    isConnected: Boolean,
    isWarning: Boolean = false,
    animationsEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val dotColor = when {
        isConnected -> MintGlow
        isWarning -> ChampagneGold
        else -> SoftCoral
    }
    val animate = shouldAnimate(animationsEnabled)
    val infinite = rememberInfiniteTransition(label = "conn")
    val alpha by if (animate) {
        infinite.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "conn_alpha"
        )
    } else {
        remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = dotColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor.copy(alpha = alpha))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelMedium,
                color = WarmWhite
            )
        }
    }
}

@Composable
fun SparksPill(
    sparks: Int,
    label: String = "Sparks",
    modifier: Modifier = Modifier
) {
    val animatedSparks by animateIntAsState(
        targetValue = sparks,
        animationSpec = spring(stiffness = 280f),
        label = "sparks_counter"
    )
    Surface(
        shape = RoundedCornerShape(50),
        color = ChampagneGold.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = ChampagneGold,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "$animatedSparks $label",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = ChampagneGold
            )
        }
    }
}

@Composable
fun ReunionCountdownRow(
    targetEpochMs: Long,
    modifier: Modifier = Modifier
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(targetEpochMs) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val diffSec = ((targetEpochMs - nowMs).coerceAtLeast(0L)) / 1000L
    val days = diffSec / 86400L
    val hours = (diffSec % 86400L) / 3600L
    val minutes = (diffSec % 3600L) / 60L
    val seconds = diffSec % 60L

    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        CountdownUnitBox(value = days.toString().padStart(2, '0'), label = "DAYS", modifier = Modifier.weight(1f))
        CountdownUnitBox(value = hours.toString().padStart(2, '0'), label = "HRS", modifier = Modifier.weight(1f))
        CountdownUnitBox(value = minutes.toString().padStart(2, '0'), label = "MIN", modifier = Modifier.weight(1f))
        CountdownUnitBox(value = seconds.toString().padStart(2, '0'), label = "SEC", modifier = Modifier.weight(1f))
    }
}

@Composable
private fun CountdownUnitBox(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MidnightNavy.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.3f)),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontFamily = com.example.ui.theme.JetBrainsMonoFamily,
                color = ChampagneGold,
                textAlign = TextAlign.Center
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MutedLavenderGrey
            )
        }
    }
}

@Composable
fun ErrorBanner(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(visible = !message.isNullOrBlank(), modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SoftCoral.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, SoftCoral.copy(alpha = 0.6f)),
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = message.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = WarmWhite,
                modifier = Modifier.padding(14.dp)
            )
        }
    }
}
