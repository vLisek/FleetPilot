package com.madebylisek.fleetpilot.feature.shared.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.madebylisek.fleetpilot.R
import com.madebylisek.fleetpilot.core.components.FleetPilotHeader
import com.madebylisek.fleetpilot.core.components.FleetPilotSelectionOption
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme
import com.madebylisek.fleetpilot.core.theme.ThemeMode

@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onChangePassword: () -> Unit,
    onAbout: () -> Unit
) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()

    SettingsScreen(
        themeMode = themeMode,
        onThemeChange = viewModel::setThemeMode,
        onBack = onBack,
        onChangePassword = onChangePassword,
        onAbout = onAbout
    )
}

@Composable
private fun SettingsScreen(
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    onBack: () -> Unit,
    onChangePassword: () -> Unit,
    onAbout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        FleetPilotHeader(
            title = "Ustawienia",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            AppearanceSection(
                selectedMode = themeMode,
                onThemeChange = onThemeChange
            )

            SecuritySection(
                onChangePassword = onChangePassword
            )

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Informacje",
                    style = MaterialTheme.typography.titleMedium,
                    color = FleetPilotTheme.colors.onSurface
                )
                AboutActionCard(
                    title = "Informacje o aplikacji",
                    description = "Wersja, licencje i dokumenty",
                    onClick = onAbout
                )
            }
        }
    }
}

@Composable
private fun AppearanceSection(
    selectedMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit
) {
    val colors = FleetPilotTheme.colors

    val modes = listOf(
        ThemeMode.SYSTEM,
        ThemeMode.LIGHT,
        ThemeMode.DARK
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Wygląd",
            style = MaterialTheme.typography.titleMedium,
            color = colors.onSurface
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = colors.surfaceContainer
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
                    .selectableGroup()
            ) {
                modes.forEachIndexed { index, mode ->
                    FleetPilotSelectionOption(
                        label = mode.label,
                        description = when (mode) {
                            ThemeMode.SYSTEM ->
                                "Zgodnie z ustawieniem urządzenia"

                            ThemeMode.LIGHT ->
                                "Jasna kolorystyka aplikacji"

                            ThemeMode.DARK ->
                                "Ciemna kolorystyka aplikacji"
                        },
                        selected = selectedMode == mode,
                        radioAtEnd = true,
                        onClick = { onThemeChange(mode) }
                    )

                    if (index != modes.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(
                                horizontal = 12.dp,
                                vertical = 4.dp
                            ),
                            color = colors.outlineVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SecuritySection(
    onChangePassword: () -> Unit
) {
    val colors = FleetPilotTheme.colors

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Bezpieczeństwo",
            style = MaterialTheme.typography.titleMedium,
            color = colors.onSurface
        )

        Surface(
            onClick = onChangePassword,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = colors.surfaceContainer
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_lock),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = colors.onSurfaceVariant
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Zmień hasło",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurface
                    )

                    Text(
                        text = "Zarządzaj hasłem do swojego konta",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }

                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = colors.onSurfaceVariant
                )
            }
        }
    }
}