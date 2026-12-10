package com.example.kemasdulu.utils

import android.content.Context
import java.security.MessageDigest

/**
 * Penyimpanan & verifikasi password akun lokal (SharedPreferences "kemasdulu_auth").
 * Password selalu disimpan sebagai hash SHA-256, bukan plaintext.
 */
object PasswordUtils {

    const val HASH_PREFIX = "sha256:"
    private const val AUTH_PREF = "kemasdulu_auth"
    private const val KEY_PASSWORD = "user_password"

    fun hash(password: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(password.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun encode(password: String): String = HASH_PREFIX + hash(password)

    fun save(context: Context, password: String) {
        context.getSharedPreferences(AUTH_PREF, Context.MODE_PRIVATE)
            .edit().putString(KEY_PASSWORD, encode(password)).apply()
    }

    /**
     * Cocokkan input dengan password tersimpan.
     * Akun lama yang masih plaintext otomatis dimigrasi ke hash saat berhasil login.
     */
    fun verify(context: Context, input: String): Boolean {
        val prefs = context.getSharedPreferences(AUTH_PREF, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_PASSWORD, "") ?: ""
        return if (saved.startsWith(HASH_PREFIX)) {
            saved == encode(input)
        } else {
            val cocokLama = input == saved
            if (cocokLama) prefs.edit().putString(KEY_PASSWORD, encode(input)).apply()
            cocokLama
        }
    }
}
