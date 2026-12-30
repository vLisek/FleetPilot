
package com.madebylisek.fleetpilot.core.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.madebylisek.fleetpilot.R
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme

enum class BrandLogoVariant {
    SYMBOL,
    HORIZONTAL,
    VERTICAL
}

@Composable
fun BrandLogo(
    modifier: Modifier = Modifier,
    variant: BrandLogoVariant = BrandLogoVariant.HORIZONTAL,
    symbolSize: Dp = 48.dp,
    spacing: Dp = 12.dp
) {
    when (variant) {
        BrandLogoVariant.SYMBOL -> {
            BrandSymbol(
                modifier = modifier,
                size = symbolSize,
                contentDescription = "FleetPilot"
            )
        }

        BrandLogoVariant.HORIZONTAL -> {
            Row(
                modifier = modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing)
            ) {
                BrandSymbol(size = symbolSize)

                BrandWordmark(
                    width = symbolSize * 3.25f,
                    contentDescription = "FleetPilot"
                )
            }
        }

        BrandLogoVariant.VERTICAL -> {
            Column(
                modifier = modifier,
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing)
            ) {
                BrandSymbol(size = symbolSize)

                BrandWordmark(
                    width = symbolSize * 1.65f,
                    contentDescription = "FleetPilot"
                )
            }
        }
    }
}

@Composable
private fun BrandSymbol(
    size: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    Image(
        painter = painterResource(R.drawable.brand_symbol),
        contentDescription = contentDescription,
        modifier = modifier.height(size),
        contentScale = ContentScale.Fit,
        colorFilter = ColorFilter.tint(
            FleetPilotTheme.colors.brandSymbol
        )
    )
}

@Composable
private fun BrandWordmark(
    width: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    Image(
        painter = painterResource(R.drawable.brand_wordmark),
        contentDescription = contentDescription,
        modifier = modifier.width(width),
        contentScale = ContentScale.Fit,
        colorFilter = ColorFilter.tint(
            FleetPilotTheme.colors.brandWordmark
        )
    )
}
