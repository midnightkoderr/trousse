package com.trousse.alarm

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/** Recognizes the code that stops an alarm, without storing what the code says. */
data class CodeHash(val salt: String, val hash: String) {
    fun matches(content: String): Boolean =
        MessageDigest.isEqual(hash.toByteArray(), digest(salt, content).toByteArray())

    companion object {
        fun of(content: String): CodeHash {
            val salt = randomText()
            return CodeHash(salt, digest(salt, content))
        }

        /** The content of a new code, which nobody can guess. */
        fun randomContent(): String = "trousse:${randomText()}"

        private fun randomText(): String {
            val bytes = ByteArray(16).also(SecureRandom()::nextBytes)
            return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        }

        private fun digest(salt: String, content: String): String {
            val bytes = MessageDigest.getInstance("SHA-256").digest((salt + content).toByteArray())
            return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        }
    }
}
