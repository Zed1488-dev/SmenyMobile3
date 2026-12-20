package ru.bemz.smeny.util

import java.security.MessageDigest

/** Хеш пароля SHA-256 в шестнадцатеричном виде — как DataStore.HashPassword в десктопной программе. */
object PasswordHash {
    fun sha256(password: String): String =
        MessageDigest.getInstance("SHA-256").digest(password.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
}
