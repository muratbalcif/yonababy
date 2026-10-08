package com.yonababy.app.session

sealed interface SessionState {
    data object LoggedOut : SessionState

    data class SignedIn(val userId: String) : SessionState

    data class Guest(val userId: String) : SessionState

    data class Authenticated(val userId: String) : SessionState
}
