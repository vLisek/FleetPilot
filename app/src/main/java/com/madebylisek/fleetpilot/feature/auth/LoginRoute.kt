package com.madebylisek.fleetpilot.feature.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun LoginRoute(
    onLoginSuccess: () -> Unit,
    onForgotPasswordClick: () -> Unit,
    onCreateAccountClick: () -> Unit,
    onInvitationClick: () -> Unit,
    skipStartupIntro: Boolean = false,
    viewModel: LoginViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val loginSuccessful by viewModel.loginSuccessful.collectAsStateWithLifecycle()

    LaunchedEffect(loginSuccessful) {
        if (loginSuccessful) {
            onLoginSuccess()
        }
    }

    LoginScreen(
        state = state,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onLoginClick = viewModel::login,
        onForgotPasswordClick = onForgotPasswordClick,
        onCreateAccountClick = onCreateAccountClick,
        onInvitationClick = onInvitationClick,
        skipStartupIntro = skipStartupIntro
    )
}
