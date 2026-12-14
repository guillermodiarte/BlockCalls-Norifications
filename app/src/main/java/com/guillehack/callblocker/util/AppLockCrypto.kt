package com.guillehack.callblocker.util

import java.security.MessageDigest

object AppLockCrypto {

    fun hashPassword(password: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(password.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun verifyPassword(input: String, storedHash: String): Boolean {
        if (storedHash.isBlank() || input.isEmpty()) return false
        return MessageDigest.isEqual(
            hashPassword(input).toByteArray(Charsets.UTF_8),
            storedHash.toByteArray(Charsets.UTF_8)
        )
    }
}
