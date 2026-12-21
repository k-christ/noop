package com.noop.ui

import androidx.compose.ui.graphics.RectangleShape

import com.noop.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// MARK: - NoopButton — hard-edged industrial button system
//
// Four roles, one square geometry. Flat fills, one-pixel hairlines, no glow or scale bounce. Press
// feedback is a short dim; disabled drops opacity. Labels are sentence-case and single-line.

enum class NoopButtonKind {
    /** Filled accent with dark ink — the one primary action on a screen. */
    Primary,
    /** Raised-surface fill, primary-text label, hairline edge — secondary actions. */
    Secondary,
    /** No fill, accent label — low-emphasis / inline actions. */
    Tertiary,
    /** Filled critical — destructive / irreversible actions. */
    Destructive,
}

private object NoopButtonMetrics {
    val height = 48.dp
    val cornerRadius = 0.dp
    val hPadding = 18.dp
    val iconSpacing = 8.dp
    val minHitTarget = 44.dp
    const val pressedOpacity = 0.82f
    const val disabledOpacity = 0.4f
}

private data class NoopButtonAppearance(
    val fill: Color?,
    val label: Color,
    val border: Color?,
)

@Composable
private fun appearanceFor(kind: NoopButtonKind): NoopButtonAppearance = when (kind) {
    NoopButtonKind.Primary -> NoopButtonAppearance(
        fill = Palette.accentFill, label = Palette.onAccent, border = null,
    )
    NoopButtonKind.Secondary -> NoopButtonAppearance(
        fill = Palette.surfaceRaised, label = Palette.textPrimary, border = Palette.hairline,
    )
    NoopButtonKind.Tertiary -> NoopButtonAppearance(
        fill = null, label = Palette.accent, border = null,
    )
    NoopButtonKind.Destructive -> NoopButtonAppearance(
        fill = Palette.statusCritical, label = Palette.surfaceBase, border = null,
    )
}

@Composable
fun NoopButton(
    text: String,
    leadingIcon: ImageVector? = null,
    kind: NoopButtonKind = NoopButtonKind.Primary,
    fullWidth: Boolean = false,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val appearance = appearanceFor(kind)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val opacity = when {
        !enabled -> NoopButtonMetrics.disabledOpacity
        pressed -> NoopButtonMetrics.pressedOpacity
        else -> 1f
    }
    val shape = RectangleShape

    var box = modifier
        .alpha(opacity)
        .let { if (fullWidth) it.fillMaxWidth() else it }
        .height(NoopButtonMetrics.height)
        .defaultMinSize(minHeight = NoopButtonMetrics.minHitTarget)
    if (appearance.fill != null) box = box.background(appearance.fill, shape)
    if (appearance.border != null) box = box.border(BorderStroke(Metrics.divider, appearance.border), shape)

    box = box
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = Role.Button,
            onClick = onClick,
        )
        .padding(horizontal = NoopButtonMetrics.hPadding)

    Row(
        modifier = box,
        horizontalArrangement = Arrangement.spacedBy(
            NoopButtonMetrics.iconSpacing, Alignment.CenterHorizontally,
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = appearance.label,
                modifier = Modifier.height(Metrics.iconSmall),
            )
        }
        Text(
            text = text,
            style = NoopType.headline.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.2.sp,
            ),
            color = appearance.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun NoopBusyRow() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Metrics.space8),
    ) {
        CircularProgressIndicator(
            color = Palette.accent,
            strokeWidth = 2.dp,
            modifier = Modifier.size(Metrics.iconSmall),
        )
        Text(
            uiString(R.string.l10n_settings_screen_working_13b7bfca),
            style = NoopType.footnote,
            color = Palette.textSecondary,
        )
    }
}
