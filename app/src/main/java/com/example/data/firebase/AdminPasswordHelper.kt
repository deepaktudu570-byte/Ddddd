package com.example.data.firebase

import java.security.MessageDigest
import java.security.SecureRandom

object AdminPasswordHelper {
    const val INITIAL_SALT = "sdyc_uparsholi_v1_9f4a2c8e"
    const val INITIAL_HASH = "88b65aff8b9e10ac1549e31e628a44f34c19f851d521ae1659e2d5a6e4f39103"

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPassword(salt: String, password: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$salt:$password".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun verifyPassword(salt: String, expectedHash: String, candidate: String): Boolean {
        val candidateHash = hashPassword(salt, candidate)
        return MessageDigest.isEqual(
            candidateHash.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }
}
