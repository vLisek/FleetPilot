
package com.madebylisek.fleetpilot.feature.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.madebylisek.fleetpilot.R
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme
import kotlinx.coroutines.delay

@Composable
fun SplashAnimScreen(
    onAnimationComplete: () -> Unit = {}
) {
    val currentOnComplete = rememberUpdatedState(onAnimationComplete)

    val fHeight = remember { Animatable(0f) }
    val fWidth = remember { Animatable(14.4f) }

    val pHeight = remember { Animatable(0f) }
    val pWidth = remember { Animatable(14.4f) }
    val pTop = remember { Animatable(62.4f) }

    val wordmarkReveal = remember { Animatable(0f) }

    val fPainter = painterResource(R.drawable.brand_symbol_f)
    val pPainter = painterResource(R.drawable.brand_symbol_p)

    val symbolColor = FleetPilotTheme.colors.brandSymbol
    val wordmarkColor = FleetPilotTheme.colors.brandWordmark

    LaunchedEffect(Unit) {

        // F — pionowa część
        fHeight.animateTo(
            targetValue = 96f,
            animationSpec = tween(280, easing = LinearEasing)
        )

        // F — poziome ramiona
        fWidth.animateTo(
            targetValue = 67.2f,
            animationSpec = tween(240, easing = EaseOut)
        )

        // P — dolna część
        pHeight.animateTo(
            targetValue = 34.6f,
            animationSpec = tween(110, easing = LinearEasing)
        )

        // P — środkowa część
        pWidth.animateTo(
            targetValue = 62.4f,
            animationSpec = tween(130, easing = LinearEasing)
        )

        // P — górna część
        pTop.animateTo(
            targetValue = 0f,
            animationSpec = tween(210, easing = EaseOut)
        )

        pHeight.snapTo(96f)

        // Wordmark — stopniowe odsłanianie
        wordmarkReveal.animateTo(
            targetValue = 0.28125f,
            animationSpec = tween(210, easing = LinearEasing)
        )

        delay(50)

        wordmarkReveal.animateTo(
            targetValue = 0.53125f,
            animationSpec = tween(140, easing = LinearEasing)
        )

        delay(50)

        wordmarkReveal.animateTo(
            targetValue = 1f,
            animationSpec = tween(150, easing = LinearEasing)
        )

        delay(350)

        currentOnComplete.value()
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Canvas(
                modifier = Modifier.size(
                    width = 92.dp,
                    height = 96.dp
                )
            ) {
                val scale = size.height / 96f
                val tint = ColorFilter.tint(symbolColor)

                // Monogram F
                clipRect(
                    left = 0f,
                    top = 0f,
                    right = fWidth.value * scale,
                    bottom = fHeight.value * scale
                ) {
                    with(fPainter) {
                        draw(
                            size = Size(
                                width = 67.2f * scale,
                                height = 96f * scale
                            ),
                            colorFilter = tint
                        )
                    }
                }

                // Monogram P
                translate(left = 28.8f * scale) {
                    clipRect(
                        left = 0f,
                        top = pTop.value * scale,
                        right = pWidth.value * scale,
                        bottom = (
                                62.4f + pHeight.value
                                ).coerceAtMost(96f) * scale
                    ) {
                        with(pPainter) {
                            draw(
                                size = Size(
                                    width = 62.4f * scale,
                                    height = 96f * scale
                                ),
                                colorFilter = tint
                            )
                        }
                    }
                }
            }

            Image(
                painter = painterResource(R.drawable.brand_wordmark),
                contentDescription = "FleetPilot",
                modifier = Modifier
                    .width(160.dp)
                    .drawWithContent {
                        clipRect(
                            right = size.width * wordmarkReveal.value
                        ) {
                            this@drawWithContent.drawContent()
                        }
                    },
                colorFilter = ColorFilter.tint(wordmarkColor)
            )
        }
    }
}
