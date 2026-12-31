package com.madebylisek.fleetpilot.feature.auth

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun OrganizationCreationRoute(
    uid: String,
    onBackClick: () -> Unit,
    onCreated: () -> Unit,
    viewModel: OrganizationCreationViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uid, viewModel) {
        viewModel.start(uid)
    }
    LaunchedEffect(state.organization) {
        if (state.organization != null) onCreated()
    }
    BackHandler(enabled = state.isLoading) {}

    OrganizationCreationScreen(
        state = state,
        onNameChange = viewModel::onNameChange,
        onNipChange = viewModel::onNipChange,
        onCreate = viewModel::createOrganization,
        onRetryLoad = viewModel::retryLoad,
        onBackClick = onBackClick
    )
}
