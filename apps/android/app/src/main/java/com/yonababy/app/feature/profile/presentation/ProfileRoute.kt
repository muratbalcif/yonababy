package com.yonababy.app.feature.profile.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.hilt.navigation.compose.hiltViewModel
import com.yonababy.app.feature.auth.page.DeletionScreen
import com.yonababy.app.feature.profile.page.ProfileEditScreen
import com.yonababy.app.feature.profile.viewmodel.ProfileViewModel
import com.yonababy.app.feature.settings.page.AccountScreen
import com.yonababy.app.state.UiState

@Composable
fun ProfileEditRoute(state: UiState) {
    val profile: ProfileViewModel = hiltViewModel()
    ProfileEditScreen(state, profile::saveProfile)
}

@Composable
fun DeletionRoute(state: UiState) {
    val profile: ProfileViewModel = hiltViewModel()
    DeletionScreen(state, profile::requestDeletion, profile::cancelDeletion)
}

@Composable
fun AccountRoute(
    state: UiState,
    onLogin: () -> Unit,
    onRegister: () -> Unit,
    onPassword: () -> Unit,
    onPasswordReset: () -> Unit,
    onDeletion: () -> Unit,
    onRelease: () -> Unit,
    onVerify: () -> Unit,
    onLinkGoogle: () -> Unit,
) {
    val profile: ProfileViewModel = hiltViewModel()
    LaunchedEffect(state.userId) { profile.refreshIdentity() }
    AccountScreen(state, onLogin, onRegister, onPassword, onPasswordReset, onDeletion, onRelease, onVerify, onLinkGoogle)
}
