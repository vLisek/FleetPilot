package com.madebylisek.fleetpilot.feature.auth

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun OwnerRegistrationRoute(
    onBackClick: () -> Unit,
    onRegistrationComplete: (OwnerVerificationEntry) -> Unit,
    viewModel: OwnerRegistrationViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    BackHandler {
        if (!state.isLoading) onBackClick()
    }

    LaunchedEffect(state.verification) {
        state.verification?.let(onRegistrationComplete)
    }

    OwnerRegistrationScreen(
        state = state,
        onFullNameChange = viewModel::onFullNameChange,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onTermsChange = viewModel::onTermsChange,
        onSubmit = viewModel::submit,
        onBackClick = onBackClick
    )
}
