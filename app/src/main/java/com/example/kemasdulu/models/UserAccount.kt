package com.example.kemasdulu.models

/**
 * Satu akun pengguna aplikasi. Role menentukan hak akses:
 * - [ROLE_USER] : pelanggan biasa (alur sewa seperti sebelumnya)
 * - [ROLE_ADMIN] : admin yang bisa mengelola katalog, pesanan, dan pengguna
 *
 * [builtIn] menandai akun admin bawaan aplikasi yang tidak boleh dihapus/diturunkan.
 */
data class UserAccount(
    val email: String,
    var name: String,
    var phone: String,
    var passwordHash: String,
    var role: String = ROLE_USER,
    var banned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val builtIn: Boolean = false
) {
    val isAdmin: Boolean get() = role == ROLE_ADMIN

    companion object {
        const val ROLE_USER = "user"
        const val ROLE_ADMIN = "admin"
    }
}
