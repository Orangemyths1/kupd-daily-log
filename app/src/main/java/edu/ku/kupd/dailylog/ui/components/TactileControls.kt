package edu.ku.kupd.dailylog.ui.components

import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.max

/** Light-burst color drawn from the finger contact point. */
val TactileBurstColor = Color(0xFF38BDF8)

/** Selected color for positive inspection states (Pass, Clean, Yes, OK). */
val TactilePositiveGreen = Color(0xFF22C55E)

/** Selected color for negative / alert inspection states (Fail, Dirty, Damaged). */
val TactileNegativeRed = Color(0xFFEF4444)

/** Calibrated haptic profiles. */
enum class TactileHaptic(internal val type: HapticFeedbackType) {
    /** Light tick for quick taps, chips and toggles. */
    Tick(HapticFeedbackType.TextHandleMove),

    /** Firmer pulse for primary confirmations (save, submit, add). */
    Confirm(HapticFeedbackType.LongPress)
}

/** Visual style for [TactilePrimaryButton]; maps onto the matching Material3 button. */
enum class TactileButtonStyle { Filled, Tonal, Outlined, Text }

/** Shortest time the pressed state is held, so quick taps still show a visible squeeze. */
private const val MIN_PRESS_VISIBLE_MS = 90L

/**
 * Tactile press feedback: smooth no-bounce spring compression, a radial light burst that
 * expands from the exact finger contact point, and a haptic pulse when the tap completes.
 *
 * Two ways to use it:
 * - **Standalone** (pass [onClick]): the modifier makes the element clickable, clips it to
 *   [shape] and draws a bounded Material3 ripple.
 * - **Decorating** (pass the [interactionSource] of a Material component such as `Button`,
 *   `NavigationBarItem` or `DropdownMenuItem`, and no [onClick]): the component keeps its own
 *   click handling and bounded ripple; this modifier adds compression, the burst and haptics.
 */
fun Modifier.premiumTactilePress(
    interactionSource: MutableInteractionSource? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    pressedScale: Float = 0.95f,
    haptic: TactileHaptic = TactileHaptic.Tick,
    shape: Shape = RectangleShape,
    burstColor: Color = TactileBurstColor,
    role: Role? = null
): Modifier = composed {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val currentEnabled by rememberUpdatedState(enabled)
    val currentHaptic by rememberUpdatedState(haptic)

    var pressed by remember { mutableStateOf(false) }
    var pressGeneration by remember { mutableIntStateOf(0) }
    var burstCenter by remember { mutableStateOf(Offset.Unspecified) }
    val burstGrowth = remember { Animatable(0f) }
    val burstAlpha = remember { Animatable(0f) }

    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tactileScale"
    )

    LaunchedEffect(source) {
        var pressStartedAt = 0L
        source.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    if (!currentEnabled) return@collect
                    pressGeneration++
                    pressStartedAt = SystemClock.uptimeMillis()
                    pressed = true
                    burstCenter = interaction.pressPosition
                    launch { burstAlpha.snapTo(1f) }
                    launch {
                        burstGrowth.snapTo(0f)
                        burstGrowth.animateTo(1f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
                    }
                }

                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    if (interaction is PressInteraction.Release && currentEnabled) {
                        haptics.performHapticFeedback(currentHaptic.type)
                    }
                    val generation = pressGeneration
                    val heldFor = SystemClock.uptimeMillis() - pressStartedAt
                    launch {
                        delay((MIN_PRESS_VISIBLE_MS - heldFor).coerceAtLeast(0L))
                        if (generation == pressGeneration) {
                            pressed = false
                            burstAlpha.animateTo(0f, tween(durationMillis = 320))
                        }
                    }
                }
            }
        }
    }

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .then(if (onClick != null) Modifier.clip(shape) else Modifier)
        .drawWithContent {
            drawContent()
            val alpha = burstAlpha.value
            val center = burstCenter
            if (alpha <= 0f || !center.isSpecified) return@drawWithContent
            val farthestCorner = max(
                max(hypot(center.x, center.y), hypot(size.width - center.x, center.y)),
                max(hypot(center.x, size.height - center.y), hypot(size.width - center.x, size.height - center.y))
            )
            val radius = (farthestCorner * (0.2f + 0.8f * burstGrowth.value)).coerceAtLeast(1f)
            val clip = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithContent)) }
            clipPath(clip) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            burstColor.copy(alpha = 0.42f * alpha),
                            burstColor.copy(alpha = 0.16f * alpha),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
            }
        }
        .then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = source,
                    indication = ripple(bounded = true),
                    enabled = enabled,
                    role = role,
                    onClick = onClick
                )
            } else {
                Modifier
            }
        )
}

/**
 * Drop-in replacement for Material3 buttons with 96% spring compression, the contact-point
 * light burst and a [TactileHaptic.Confirm] pulse (overridable for secondary actions).
 * Buttons are at least 48dp tall so the whole visible button is the touch target.
 */
@Composable
fun TactilePrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: TactileButtonStyle = TactileButtonStyle.Filled,
    haptic: TactileHaptic = TactileHaptic.Confirm,
    content: @Composable RowScope.() -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val tactileModifier = modifier
        .heightIn(min = 48.dp)
        .premiumTactilePress(
            interactionSource = source,
            enabled = enabled,
            pressedScale = 0.96f,
            haptic = haptic,
            shape = ButtonDefaults.shape
        )
    when (style) {
        TactileButtonStyle.Filled -> Button(
            onClick = onClick,
            modifier = tactileModifier,
            enabled = enabled,
            interactionSource = source,
            content = content
        )

        TactileButtonStyle.Tonal -> FilledTonalButton(
            onClick = onClick,
            modifier = tactileModifier,
            enabled = enabled,
            interactionSource = source,
            content = content
        )

        TactileButtonStyle.Outlined -> OutlinedButton(
            onClick = onClick,
            modifier = tactileModifier,
            enabled = enabled,
            interactionSource = source,
            content = content
        )

        TactileButtonStyle.Text -> TextButton(
            onClick = onClick,
            modifier = tactileModifier,
            enabled = enabled,
            interactionSource = source,
            content = content
        )
    }
}

/**
 * Pill / chip button with 93% spring compression, an animated border glow, a tinted fill
 * when [selected], and light [TactileHaptic.Tick] haptics. [accentColor] drives the selected
 * border, glow, fill tint and label color.
 */
@Composable
fun TactileChipButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    leadingIcon: ImageVector? = null,
    haptic: TactileHaptic = TactileHaptic.Tick,
    content: @Composable RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(percent = 50)
    val idleBorder = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val idleContent = MaterialTheme.colorScheme.onSurface

    val fill by animateColorAsState(
        targetValue = if (selected) accentColor.copy(alpha = 0.20f) else Color.Transparent,
        animationSpec = tween(220),
        label = "chipFill"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) accentColor else idleBorder,
        animationSpec = tween(220),
        label = "chipBorder"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (selected) 1.5.dp else 1.dp,
        animationSpec = tween(220),
        label = "chipBorderWidth"
    )
    val glow by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(260),
        label = "chipGlow"
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            !enabled -> idleContent.copy(alpha = 0.38f)
            selected -> accentColor
            else -> idleContent
        },
        animationSpec = tween(220),
        label = "chipContent"
    )

    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .semantics { this.selected = selected }
            .premiumTactilePress(
                onClick = onClick,
                enabled = enabled,
                pressedScale = 0.93f,
                haptic = haptic,
                shape = shape,
                role = Role.Button
            )
            .background(fill, shape)
            .drawBehind {
                if (glow > 0f) {
                    drawOutline(
                        outline = shape.createOutline(size, layoutDirection, this),
                        color = accentColor.copy(alpha = 0.35f * glow),
                        style = Stroke(width = 6.dp.toPx())
                    )
                }
            }
            .border(BorderStroke(borderWidth, borderColor), shape)
            .heightIn(min = 34.dp)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
    ) {
        CompositionLocalProvider(
            LocalContentColor provides contentColor,
            LocalTextStyle provides MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        ) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            content()
        }
    }
}

/** Convenience overload of [TactileChipButton] with a text label. */
@Composable
fun TactileChipButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    leadingIcon: ImageVector? = null,
    haptic: TactileHaptic = TactileHaptic.Tick
) {
    TactileChipButton(
        onClick = onClick,
        modifier = modifier,
        selected = selected,
        enabled = enabled,
        accentColor = accentColor,
        leadingIcon = leadingIcon,
        haptic = haptic
    ) {
        Text(text)
    }
}

/**
 * Icon button (mic, theme toggle, edit, delete, "now"/"today") built on
 * [premiumTactilePress]: circular bounded ripple, compression, burst and a haptic tick.
 */
@Composable
fun TactileIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    haptic: TactileHaptic = TactileHaptic.Tick,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(40.dp)
            .premiumTactilePress(
                onClick = onClick,
                enabled = enabled,
                haptic = haptic,
                shape = CircleShape,
                role = Role.Button
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
