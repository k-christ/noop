package com.noop.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CheckboxColors
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.SliderColors
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Slider as MaterialSlider
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Button as MaterialButton
import androidx.compose.material3.OutlinedButton as MaterialOutlinedButton
import androidx.compose.material3.TextButton as MaterialTextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlin.math.roundToInt

// MARK: - Square controls
//
// Hard-edged replacements for the Material3 controls that are round by construction (the pill switch,
// the circular slider thumb, the rounded checkbox). Same call signatures for the parameters the app
// uses, so call sites keep their own colour choices; only the geometry changes.

/** A square toggle: a hairline track with a solid thumb block that slides between its two ends. */
@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: SwitchColors = SwitchDefaults.colors(),
) {
    val track = if (checked) colors.checkedTrackColor else colors.uncheckedTrackColor
    val thumb = if (checked) colors.checkedThumbColor else colors.uncheckedThumbColor
    val rim = if (checked) colors.checkedBorderColor else colors.uncheckedBorderColor
    val reduced = rememberReduceMotion()
    val offset by animateDpAsState(
        targetValue = if (checked) 22.dp else 0.dp,
        animationSpec = tween(if (reduced) 0 else 140),
        label = uiString(com.noop.R.string.animation_label),
    )
    Box(
        modifier = modifier
            .width(48.dp)
            .height(26.dp)
            .background(track, RectangleShape)
            .border(1.dp, rim, RectangleShape)
            .toggleable(
                value = checked,
                enabled = enabled && onCheckedChange != null,
                role = Role.Switch,
                onValueChange = { onCheckedChange?.invoke(it) },
            )
            .alpha(if (enabled) 1f else 0.5f)
            .padding(3.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(20.dp)
                .offset(x = offset)
                .background(thumb, RectangleShape),
        )
    }
}

/** A square icon button: the Material state layer and ripple, clipped to a rectangle. */
@Composable
fun IconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(RectangleShape)
            .clickable(
                interactionSource = source,
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** A square checkbox: a hairline box that fills with the checked colour and shows a check glyph. */
@Composable
fun Checkbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: CheckboxColors = CheckboxDefaults.colors(),
) {
    val box = if (checked) colors.checkedBoxColor else colors.uncheckedBoxColor
    val rim = if (checked) colors.checkedBorderColor else colors.uncheckedBorderColor
    val mark = if (checked) colors.checkedCheckmarkColor else colors.uncheckedCheckmarkColor
    Box(
        modifier = modifier
            .size(20.dp)
            .background(box, RectangleShape)
            .border(1.dp, rim, RectangleShape)
            .toggleable(
                value = checked,
                enabled = enabled && onCheckedChange != null,
                role = Role.Checkbox,
                onValueChange = { onCheckedChange?.invoke(it) },
            )
            .alpha(if (enabled) 1f else 0.5f),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Icon(
                Icons.Filled.Check,
                contentDescription = null,
                tint = mark,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

/** A flat slider: hairline track, accent fill, and a square thumb. Gestures stay Material's. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Slider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
    colors: SliderColors = SliderDefaults.colors(),
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
) {
    MaterialSlider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        onValueChangeFinished = onValueChangeFinished,
        colors = colors,
        steps = steps,
        valueRange = valueRange,
        thumb = {
            Box(
                Modifier
                    .size(16.dp)
                    .background(colors.thumbColor, RectangleShape),
            )
        },
        track = { state ->
            Canvas(Modifier.fillMaxWidth().height(4.dp)) {
                drawRect(color = colors.inactiveTrackColor)
                val span = state.valueRange.endInclusive - state.valueRange.start
                val frac = if (span > 0f) ((state.value - state.valueRange.start) / span).coerceIn(0f, 1f) else 0f
                drawRect(
                    color = colors.activeTrackColor,
                    size = Size(size.width * frac, size.height),
                )
            }
        },
    )
}

/** The sheet grabber, squared: a short hairline bar with no rounded ends. */
@Composable
fun SquareSheetHandle() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(width = 32.dp, height = 3.dp)
                .background(Palette.hairlineStrong, RectangleShape),
        )
    }
}

/** A hard-edged dropdown surface: the Material menu's rounded container, squared off. */
@Composable
fun DropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!expanded) return
    Popup(
        popupPositionProvider = object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset {
                val x = anchorBounds.left.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
                val below = anchorBounds.bottom
                val y = if (below + popupContentSize.height <= windowSize.height) {
                    below
                } else {
                    (anchorBounds.top - popupContentSize.height).coerceAtLeast(0)
                }
                return IntOffset(x, y)
            }
        },
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true),
    ) {
        Column(
            modifier = modifier
                .background(Palette.surfaceRaised, RectangleShape)
                .border(1.dp, Palette.hairline, RectangleShape)
                .padding(vertical = 4.dp),
            content = content,
        )
    }
}

/** A hard-edged primary button. Shape is always square; colour comes from the caller. */
@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    MaterialButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RectangleShape,
        colors = colors,
        contentPadding = contentPadding,
        content = content,
    )
}

/** A hard-edged outlined button. Shape is always square; colour comes from the caller. */
@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    MaterialOutlinedButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RectangleShape,
        colors = colors,
        contentPadding = contentPadding,
        content = content,
    )
}

/** A hard-edged text button. Shape is always square; colour comes from the caller. */
@Composable
fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    MaterialTextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RectangleShape,
        colors = colors,
        contentPadding = contentPadding,
        content = content,
    )
}

/**
 * An indeterminate square spinner: a hairline frame whose four edges brighten in sequence. Poses still
 * (all edges at one tone) under Reduce Motion, battery saver or quiet motion.
 */
@Composable
fun SquareSpinner(
    modifier: Modifier = Modifier,
    color: Color = Palette.accent,
    strokeWidth: Dp = 2.dp,
) {
    val still = rememberPoseStill()
    val transition = rememberInfiniteTransition(label = uiString(com.noop.R.string.animation_label))
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
        label = uiString(com.noop.R.string.animation_label),
    )
    Canvas(modifier.size(18.dp)) {
        val stroke = strokeWidth.toPx()
        val tone = if (still) 0.6f else 0f
        val p = if (still) 0f else phase
        for (edge in 0..3) {
            val alpha = if (still) tone else 0.25f + 0.75f * ((p + edge / 4f) % 1f)
            val c = color.copy(alpha = alpha)
            when (edge) {
                0 -> drawLine(c, Offset.Zero, Offset(size.width, 0f), stroke)
                1 -> drawLine(c, Offset(size.width, 0f), Offset(size.width, size.height), stroke)
                2 -> drawLine(c, Offset(size.width, size.height), Offset(0f, size.height), stroke)
                else -> drawLine(c, Offset(0f, size.height), Offset.Zero, stroke)
            }
        }
    }
}
