package com.madebylisek.fleetpilot.feature.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import com.madebylisek.fleetpilot.R
import com.madebylisek.fleetpilot.core.components.FleetPilotButton
import com.madebylisek.fleetpilot.core.components.FleetPilotButtonVariant
import com.madebylisek.fleetpilot.core.components.FleetPilotPasswordField
import com.madebylisek.fleetpilot.core.components.FleetPilotTextField
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme
import com.madebylisek.fleetpilot.feature.splash.SplashAnimatedLogo

@Composable
fun LoginScreen(
    state: LoginUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onLoginClick: () -> Unit,
    onForgotPasswordClick: () -> Unit,
    onCreateAccountClick: () -> Unit,
    onInvitationClick: () -> Unit,
    modifier: Modifier = Modifier,
    skipStartupIntro: Boolean = false
) {
    val colors = FleetPilotTheme.colors

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val scrollState = rememberScrollState()
    val density = LocalDensity.current

    val isKeyboardVisible =
        WindowInsets.ime.getBottom(density) > 0

    LaunchedEffect(isKeyboardVisible) {
        if (!isKeyboardVisible) {
            scrollState.animateScrollTo(
                value = 0,
                animationSpec = tween(durationMillis = 250)
            )
        }
    }

    var introCompleted by rememberSaveable { mutableStateOf(skipStartupIntro) }

    val skipIntro = remember { introCompleted }

    var logoRevealed by remember { mutableStateOf(skipIntro) }
    var showForm by remember { mutableStateOf(skipIntro) }

    val transition = remember {
        Animatable(if (skipIntro) 1f else 0f)
    }

    LaunchedEffect(logoRevealed) {
        if (logoRevealed && !introCompleted) {
            transition.animateTo(1f, tween(480, easing = EaseInOut))
            showForm = true
            introCompleted = true
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding()
    ) {
        val progress = transition.value
        val symbolSize = (96f - 24f * progress).dp
        val wordmarkWidth = (160f + (118.8f - 160f) * progress).dp
        val spacing = (16f - 4f * progress).dp
        val initialLogoHeight = 96.dp + 16.dp + 160.dp / 6f
        val initialTop = ((maxHeight - initialLogoHeight) / 2f)
            .coerceAtLeast(0.dp)
        val logoTop = initialTop + (48.dp - initialTop) * progress

        Column(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(onTap = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    })
                }
                .verticalScroll(scrollState, enabled = showForm)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(logoTop))

            SplashAnimatedLogo(
                symbolSize = symbolSize,
                wordmarkWidth = wordmarkWidth,
                spacing = spacing,
                skipAnimation = skipIntro,
                onAnimationComplete = { logoRevealed = true }
            )

            AnimatedVisibility(
                visible = showForm,
                enter = fadeIn(tween(250))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(48.dp))

                    // Nagłówek
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Zaloguj się",
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.onSurface
                        )

                        Text(
                            text = "Uzyskaj dostęp do swojej floty.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    // Formularz
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        FleetPilotTextField(
                            value = state.email,
                            onValueChange = onEmailChange,
                            label = "Adres e-mail",
                            errorMessage = state.emailError,
                            enabled = !state.isLoading,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            ),
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_mail),
                                    contentDescription = null,
                                    tint = colors.onSurfaceVariant
                                )
                            }
                        )

                        FleetPilotPasswordField(
                            value = state.password,
                            onValueChange = onPasswordChange,
                            errorMessage = state.passwordError,
                            enabled = !state.isLoading
                        )
                    }

                    FleetPilotButton(
                        text = "Nie pamiętasz hasła?",
                        onClick = onForgotPasswordClick,
                        modifier = Modifier.align(Alignment.End),
                        variant = FleetPilotButtonVariant.TEXT,
                        enabled = !state.isLoading
                    )

                    state.loginError?.let { error ->
                        Text(
                            text = error,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.error
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    FleetPilotButton(
                        text = "Zaloguj się",
                        onClick = onLoginClick,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isLoading,
                        loading = state.isLoading
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    FleetPilotButton(
                        text = "Utwórz konto i organizację",
                        onClick = onCreateAccountClick,
                        modifier = Modifier.fillMaxWidth(),
                        variant = FleetPilotButtonVariant.TEXT,
                        enabled = !state.isLoading
                    )

                    FleetPilotButton(
                        text = "Mam zaproszenie",
                        onClick = onInvitationClick,
                        modifier = Modifier.fillMaxWidth(),
                        variant = FleetPilotButtonVariant.TEXT,
                        enabled = !state.isLoading
                    )

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}
