package com.kelotra.app.server.auth

import com.kelotra.app.server.model.BackendUserRole
import java.util.UUID

data class AuthenticatedUser(
    val id: UUID,
    val name: String,
    val email: String,
    val role: BackendUserRole,
    val unit: String,
    val contact: String,
)
