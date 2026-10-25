package com.yonababy.app.network

internal fun isAnonymousPath(path: String): Boolean = path in anonymousPaths

private val anonymousPaths = setOf(
    "/api/v1/auth/guest",
    "/api/v1/auth/login",
    "/api/v1/auth/register",
    "/api/v1/auth/firebase",
    "/api/v1/auth/password-reset/request",
    "/api/v1/auth/refresh",
    "/api/v1/auth/logout",
)
