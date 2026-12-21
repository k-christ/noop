package com.noop.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.noop.R

// MARK: - Health hub
//
// One entry in More, with the individual health surfaces nested here. This is deliberately a landing
// page for now: each row opens the existing screen unchanged, so the scaffold changes where things are
// found without rewriting four screens at once. Later passes can fold their content into tabs here.

/**
 * The Health group's front door. Rows are the existing screens, each already owning its own title and
 * detail; this screen only decides what belongs together and in what order.
 */
@Composable
fun HealthHubScreen(
    onOpenHealth: () -> Unit,
    onOpenVitals: () -> Unit,
    onOpenRhythm: () -> Unit,
    onOpenHydration: () -> Unit,
) {
    ScreenScaffold(title = uiString(R.string.nav_health)) {
        NoopCard(padding = 0.dp) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HubRow(
                    icon = Icons.Filled.MonitorHeart,
                    label = uiString(R.string.l10n_health_screen_health_monitor_c4abc3fc),
                    onClick = onOpenHealth,
                )
                HubDivider()
                HubRow(
                    icon = Icons.Filled.HealthAndSafety,
                    label = uiString(R.string.nav_vital_signs),
                    onClick = onOpenVitals,
                )
                HubDivider()
                HubRow(
                    icon = Icons.Filled.MonitorHeart,
                    label = uiString(R.string.nav_rhythm),
                    onClick = onOpenRhythm,
                )
                HubDivider()
                HubRow(
                    icon = Icons.Filled.WaterDrop,
                    label = uiString(R.string.nav_hydration),
                    onClick = onOpenHydration,
                )
            }
        }
    }
}

@Composable
private fun HubRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = Palette.accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, style = NoopType.body, color = Palette.textPrimary, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun HubDivider() {
    HorizontalDivider(
        color = Palette.hairline,
        modifier = Modifier.padding(start = 50.dp),
    )
}
