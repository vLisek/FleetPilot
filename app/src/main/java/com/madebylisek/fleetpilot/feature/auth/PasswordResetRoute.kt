package com.madebylisek.fleetpilot.feature.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun PasswordResetRoute(
    onBackClick: () -> Unit,
    viewModel: PasswordResetViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    PasswordResetScreen(
        state = state,
        onEmailChange = viewModel::onEmailChange,
        onSendLinkClick = viewModel::sendResetLink,
        onBackClick = onBackClick
    )
}