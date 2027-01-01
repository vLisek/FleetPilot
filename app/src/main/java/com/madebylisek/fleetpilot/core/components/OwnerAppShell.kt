package com.madebylisek.fleetpilot.core.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.madebylisek.fleetpilot.R
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme

enum class OwnerTab(val route: String, val label: String, @param:DrawableRes val icon: Int) {
    DASHBOARD("owner/pulpit", "Pulpit", R.drawable.ic_dashboard),
    FLEET("owner/flota", "Flota", R.drawable.ic_local_shipping),
    FAULTS("owner/usterki", "Usterki", R.drawable.ic_build),
    DEADLINES("owner/terminy", "Terminy", R.drawable.ic_calendar_clock),
    FINANCE("owner/finanse", "Finanse", R.drawable.ic_account_balance_wallet)
}

@Composable
fun OwnerAppShell(
    showBars: Boolean,
    selectedTab: OwnerTab?,
    fullName: String?,
    organizationName: String,
    profileUnavailable: Boolean,
    onTabClick: (OwnerTab) -> Unit,
    onSearch: () -> Unit,
    onQuickActions: () -> Unit,
    onNotifications: () -> Unit,
    onRetryProfile: () -> Unit,
    onSignOut: () -> Unit,
    showTopBar: Boolean = showBars,
    content: @Composable (Modifier) -> Unit
) {
    Scaffold(
        modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
        containerColor = FleetPilotTheme.colors.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (showTopBar) {
                OwnerTopBar(
                    fullName, organizationName, profileUnavailable,
                    onSearch, onQuickActions, onNotifications, onRetryProfile, onSignOut
                )
            }
        },
        bottomBar = {
            if (showBars) OwnerBottomBar(selectedTab, onTabClick)
        },
        content = { padding -> content(Modifier.fillMaxSize().padding(padding)) }
    )
}

@Composable
private fun OwnerTopBar(
    fullName: String?,
    organizationName: String,
    profileUnavailable: Boolean,
    onSearch: () -> Unit,
    onQuickActions: () -> Unit,
    onNotifications: () -> Unit,
    onRetryProfile: () -> Unit,
    onSignOut: () -> Unit
) {
    val colors = FleetPilotTheme.colors
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        val compact = maxWidth < 326.dp
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).padding(start = 4.dp)) {
                BrandLogo(
                    variant = if (compact) BrandLogoVariant.SYMBOL else BrandLogoVariant.HORIZONTAL,
                    symbolSize = 26.dp,
                    spacing = 8.dp
                )
            }
            OwnerRoundButton(R.drawable.ic_search, "Szukaj", colors.surfaceContainer, colors.onSurface, onSearch)
            OwnerRoundButton(R.drawable.ic_add, "Szybkie akcje", colors.primary, colors.onPrimary, onQuickActions)
            OwnerRoundButton(
                R.drawable.ic_notifications, "Powiadomienia", colors.surfaceContainer, colors.onSurface,
                onNotifications
            )
            OwnerProfileMenu(fullName, organizationName, profileUnavailable, onRetryProfile, onSignOut)
        }
    }
}

@Composable
private fun OwnerProfileMenu(
    fullName: String?,
    organizationName: String,
    profileUnavailable: Boolean,
    onRetry: () -> Unit,
    onSignOut: () -> Unit
) {
    val colors = FleetPilotTheme.colors
    var expanded by rememberSaveable { mutableStateOf(false) }
    val initials = fullName?.let(::profileInitials)
    Box {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.size(52.dp).semantics { contentDescription = "Menu profilu" }
        ) {
            Box(
                Modifier.size(40.dp).background(colors.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (initials.isNullOrEmpty()) {
                    Icon(painterResource(R.drawable.ic_person), null, Modifier.size(20.dp), colors.onPrimaryContainer)
                } else {
                    Text(initials, style = MaterialTheme.typography.labelMedium, color = colors.onPrimaryContainer)
                }
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                Text(fullName ?: "Profil", style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
                Text(organizationName, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            if (profileUnavailable) {
                DropdownMenuItem(text = { Text("Ponów odczyt profilu") }, onClick = {
                    expanded = false
                    onRetry()
                })
            }
            DropdownMenuItem(text = { Text("Wyloguj się") }, onClick = {
                expanded = false
                onSignOut()
            })
        }
    }
}

private fun profileInitials(fullName: String): String {
    val names = fullName.trim().split(Regex("\\s+")).filter(String::isNotBlank)
    val initials = if (names.size > 1) listOf(names.first(), names.last()) else names
    return initials.joinToString("") { it.substring(0, it.offsetByCodePoints(0, 1)).uppercase() }
}

@Composable
fun OwnerRoundButton(
    @DrawableRes icon: Int,
    label: String,
    background: Color,
    tint: Color,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick, modifier = Modifier.size(52.dp)) {
        Box(
            Modifier.size(44.dp).background(background, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(icon), label, Modifier.size(24.dp), tint)
        }
    }
}

@Composable
private fun OwnerBottomBar(selectedTab: OwnerTab?, onTabClick: (OwnerTab) -> Unit) {
    val colors = FleetPilotTheme.colors
    val shape = RoundedCornerShape(28.dp)
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
            .background(colors.surfaceContainer, shape).border(1.dp, colors.outlineVariant, shape)
            .padding(horizontal = 5.dp, vertical = 7.dp).selectableGroup()
    ) {
        OwnerTab.entries.forEach { tab ->
            val selected = selectedTab == tab
            Column(
                modifier = Modifier.weight(1f).heightIn(min = 60.dp).clip(RoundedCornerShape(18.dp))
                    .selectable(selected, role = Role.Tab, onClick = { onTabClick(tab) }),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier.width(48.dp).height(32.dp)
                        .background(if (selected) colors.primary else Color.Transparent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(tab.icon), null, Modifier.size(24.dp),
                        if (selected) colors.onPrimary else colors.onSurfaceVariant
                    )
                }
                Text(
                    text = tab.label,
                    modifier = Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) colors.primary else colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
