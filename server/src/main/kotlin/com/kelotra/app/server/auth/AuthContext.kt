package com.kelotra.app.server.auth

import com.kelotra.app.server.model.BackendUserRole

data class AuthenticatedUser(
    val id: String,
    val role: BackendUserRole,
)
