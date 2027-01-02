package com.madebylisek.fleetpilot.feature.shared.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.madebylisek.fleetpilot.R
import com.madebylisek.fleetpilot.core.components.FleetPilotHeader
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme

private enum class AboutPage(val title: String, val asset: String? = null) {
    HOME("Informacje o aplikacji"),
    TERMS("Regulamin", "terms.txt"),
    PRIVACY("Polityka prywatności", "privacy.txt"),
    LICENSES("Licencje"),
    CHAKRA("Chakra Petch", "ChakraPetch-LICENSE.txt"),
    ROBOTO("Roboto", "Roboto-LICENSE.txt"),
    SYMBOLS("Material Symbols", "MaterialSymbols-LICENSE.txt"),
    LIBRARIES("Biblioteki", "libraries.txt");

    fun parent(): AboutPage = when (this) {
        CHAKRA, ROBOTO, SYMBOLS, LIBRARIES -> LICENSES
        else -> HOME
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val colors = FleetPilotTheme.colors
    val context = LocalContext.current
    var pageName by rememberSaveable { mutableStateOf(AboutPage.HOME.name) }
    val page = AboutPage.entries.firstOrNull { it.name == pageName } ?: AboutPage.HOME
    val goBack: () -> Unit = {
        if (page == AboutPage.HOME) onBack() else pageName = page.parent().name
    }
    BackHandler(enabled = page != AboutPage.HOME, onBack = goBack)

    @Suppress("DEPRECATION")
    val version = remember(context) {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "Nieznana"
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        FleetPilotHeader(title = page.title, onBack = goBack)

        key(page) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (page) {
                    AboutPage.HOME -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = colors.surfaceContainer,
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("FleetPilot", style = MaterialTheme.typography.headlineSmall, color = colors.onSurface)
                                Text("Wersja $version", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                                Text("Made by Lisek", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                            }
                        }
                        AboutActionCard("Regulamin", "Projekt dokumentu", { pageName = AboutPage.TERMS.name })
                        AboutActionCard("Polityka prywatności", "Projekt dokumentu", { pageName = AboutPage.PRIVACY.name })
                        AboutActionCard("Licencje", "Fonty, ikony i biblioteki", { pageName = AboutPage.LICENSES.name })
                    }
                    AboutPage.LICENSES -> {
                        AboutActionCard("Chakra Petch", "SIL Open Font License 1.1", { pageName = AboutPage.CHAKRA.name })
                        AboutActionCard("Roboto", "SIL Open Font License 1.1", { pageName = AboutPage.ROBOTO.name })
                        AboutActionCard("Material Symbols", "Apache License 2.0", { pageName = AboutPage.SYMBOLS.name })
                        AboutActionCard("Biblioteki", "Informacje o zależnościach", { pageName = AboutPage.LIBRARIES.name })
                    }
                    else -> {
                        val document = remember(context, page) {
                            try {
                                context.assets.open("fleetpilot/${requireNotNull(page.asset)}")
                                    .bufferedReader(Charsets.UTF_8).use { it.readText() }
                            } catch (_: java.io.IOException) {
                                "Nie udało się odczytać dokumentu."
                            }
                        }
                        Text(document, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                    }
                }
            }
        }
    }
}

@Composable
internal fun AboutActionCard(title: String, description: String, onClick: () -> Unit) {
    val colors = FleetPilotTheme.colors
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        color = colors.surfaceContainer,
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
                Text(description, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = colors.onSurfaceVariant)
        }
    }
}
