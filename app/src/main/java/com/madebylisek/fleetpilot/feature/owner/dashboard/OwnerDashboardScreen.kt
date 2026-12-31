package com.madebylisek.fleetpilot.feature.owner.dashboard

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.madebylisek.fleetpilot.R
import com.madebylisek.fleetpilot.core.components.FleetPilotInfoCard
import com.madebylisek.fleetpilot.core.components.OwnerTab
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme
import com.madebylisek.fleetpilot.data.model.VehicleStatus
import com.madebylisek.fleetpilot.feature.owner.fleet.FleetUiState

@Composable
fun OwnerDashboardScreen(fleet: FleetUiState, onOpenTab: (OwnerTab) -> Unit) {
    val colors = FleetPilotTheme.colors
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Twoja flota", style = MaterialTheme.typography.headlineLarge, color = colors.onSurface)
            Text("Przegląd operacyjny", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DashboardCard(
                onClick = { onOpenTab(OwnerTab.FLEET) },
                modifier = Modifier.weight(1.2f).fillMaxHeight(),
                brush = Brush.linearGradient(listOf(colors.primaryContainer, colors.surfaceContainer))
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    DashboardIcon(R.drawable.ic_local_shipping, tint = colors.onPrimaryContainer)
                    Spacer(Modifier.weight(1f))
                    DashboardIcon(R.drawable.ic_chevron_right)
                }
                Spacer(Modifier.height(8.dp))
                Text("Pojazdy", style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
                val ready = !fleet.loading && !fleet.error
                val count = fleet.vehicles.size
                val available = fleet.vehicles.count { it.status == VehicleStatus.AVAILABLE }
                val inService = fleet.vehicles.count { it.status == VehicleStatus.IN_SERVICE }
                DashboardValue(if (ready) count.toString() else "—")
                Spacer(Modifier.weight(1f))
                DashboardSegments(segments = 12) { segment ->
                    when {
                        !ready || count == 0 -> colors.outlineVariant
                        (segment + 0.5f) * count / 12 < available -> colors.success
                        (segment + 0.5f) * count / 12 < available + inService -> colors.warning
                        else -> colors.error
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    if (ready) "Dostępne · $available" else "Dostępne · —",
                    style = MaterialTheme.typography.bodyMedium, color = colors.onSurface
                )
            }
            DashboardCard(
                onClick = { onOpenTab(OwnerTab.FAULTS) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Usterki", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                    Spacer(Modifier.weight(1f))
                    DashboardIcon(R.drawable.ic_build, tint = colors.error)
                }
                DashboardValue()
                Text("Otwarte zgłoszenia", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Text("Pilne · —", style = MaterialTheme.typography.labelMedium, color = colors.error)
                Spacer(Modifier.weight(1f))
                Text("Zobacz usterki →", style = MaterialTheme.typography.labelMedium, color = colors.primary)
            }
        }

        DashboardCard(
            onClick = { onOpenTab(OwnerTab.FINANCE) },
            minHeight = 172,
            brush = Brush.linearGradient(
                listOf(lerp(colors.surface, colors.primaryContainer, 0.68f), colors.surfaceContainer)
            )
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Koszty w tym miesiącu",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f)
                )
                DashboardIcon(R.drawable.ic_chevron_right)
            }
            DashboardValue()
            Spacer(Modifier.height(8.dp))
            DashboardSegments(segments = 3)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("Paliwo", "Serwis", "Części").forEach { label ->
                    Text(label, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                }
            }
        }

        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Najbliższe terminy", style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurface, modifier = Modifier.weight(1f)
                )
                Row(
                    Modifier.heightIn(min = 48.dp)
                        .clickable(role = Role.Button, onClick = { onOpenTab(OwnerTab.DEADLINES) }),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Wszystkie", style = MaterialTheme.typography.labelMedium, color = colors.primary)
                    DashboardIcon(R.drawable.ic_chevron_right)
                }
            }
            FleetPilotInfoCard(
                title = "Terminy będą widoczne tutaj",
                description = "Dane pojawią się po uruchomieniu modułu Terminy.",
                iconRes = R.drawable.ic_calendar_clock
            )
        }
        Text(
            "Wskaźniki będą dostępne po uruchomieniu odpowiednich modułów.",
            style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
        )
    }
}

@Composable
private fun DashboardCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Int = 206,
    brush: Brush? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = FleetPilotTheme.colors
    Surface(
        modifier = modifier,
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainer,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Column(
            modifier = Modifier.heightIn(min = minHeight.dp)
                .then(if (brush == null) Modifier else Modifier.background(brush))
                .padding(16.dp),
            content = content
        )
    }
}

@Composable
private fun DashboardValue(value: String = "—") {
    Text(
        value,
        style = MaterialTheme.typography.displayMedium,
        color = FleetPilotTheme.colors.onSurface
    )
}

@Composable
private fun DashboardSegments(segments: Int, segmentColor: ((Int) -> Color)? = null) {
    val colors = FleetPilotTheme.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(segments) {
            Box(
                Modifier.weight(1f).height(7.dp)
                    .background(segmentColor?.invoke(it) ?: colors.outlineVariant, RoundedCornerShape(3.dp))
            )
        }
    }
}

@Composable
private fun DashboardIcon(@DrawableRes icon: Int, tint: Color = FleetPilotTheme.colors.onSurfaceVariant) {
    Icon(painterResource(icon), null, Modifier.size(22.dp), tint)
}
