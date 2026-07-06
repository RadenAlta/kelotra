package com.kelotra.app.server.auth

import org.mindrot.jbcrypt.BCrypt

interface PasswordHasher {
    fun verify(password: String, passwordHash: String?): Boolean
}

class BCryptPasswordHasher : PasswordHasher {
    override fun verify(password: String, passwordHash: String?): Boolean {
        if (passwordHash.isNullOrBlank()) return false
        return runCatching { BCrypt.checkpw(password, passwordHash) }.getOrDefault(false)
    }
}
