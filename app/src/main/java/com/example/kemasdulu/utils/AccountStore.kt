package com.example.kemasdulu.utils

import android.content.Context
import com.example.kemasdulu.models.UserAccount
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Pusat data akun & role (disimpan lokal di SharedPreferences "kemasdulu_auth").
 *
 * Sebelumnya aplikasi hanya punya satu akun (key user_email/user_password).
 * Sekarang akun disimpan sebagai daftar [UserAccount] dengan role admin/user,
 * dan akun lama otomatis dimigrasikan saat pertama kali dibaca.
 */
object AccountStore {

    private const val AUTH_PREF = "kemasdulu_auth"
    private const val KEY_ACCOUNTS = "accounts_list"
    private const val KEY_LOGGED_IN = "is_logged_in"
    private const val KEY_EMAIL = "user_email"
    private const val KEY_NAME = "user_name"
    private const val KEY_PHONE = "user_phone"
    private const val KEY_PASSWORD = "user_password"
    private const val KEY_ROLE = "user_role"
    private const val KEY_HAS_ACCOUNT = "has_account"

    /** Akun admin bawaan aplikasi. */
    const val ADMIN_EMAIL = "admin@kemasdulu.com"
    const val ADMIN_PASSWORD = "admin123"

    const val LOGIN_OK = 0
    const val LOGIN_NOT_FOUND = 1
    const val LOGIN_WRONG_PASSWORD = 2
    const val LOGIN_BANNED = 3

    private fun prefs(context: Context) =
        context.getSharedPreferences(AUTH_PREF, Context.MODE_PRIVATE)

    private fun parseAccounts(json: String?): MutableList<UserAccount> {
        if (json.isNullOrBlank()) return mutableListOf()
        val type = object : TypeToken<MutableList<UserAccount>>() {}.type
        return runCatching { Gson().fromJson<MutableList<UserAccount>>(json, type) }
            .getOrNull() ?: mutableListOf()
    }

    private fun simpan(context: Context, accounts: List<UserAccount>) {
        prefs(context).edit().putString(KEY_ACCOUNTS, Gson().toJson(accounts)).apply()
    }

    /** Password lama bisa berupa plaintext (versi awal) atau hash sha256. */
    private fun cocok(input: String, tersimpan: String): Boolean {
        return if (tersimpan.startsWith(PasswordUtils.HASH_PREFIX)) {
            tersimpan == PasswordUtils.encode(input)
        } else {
            input == tersimpan
        }
    }

    /**
     * Pastikan daftar akun sudah ada: migrasi akun lama, seed akun admin bawaan,
     * dan jamin hanya akun admin bawaan yang ber-role admin.
     */
    @Synchronized
    fun ensureSeeded(context: Context) {
        val p = prefs(context)
        val raw = p.getString(KEY_ACCOUNTS, null)
        val accounts = parseAccounts(raw)
        var berubah = raw.isNullOrBlank()

        val emailLama = p.getString(KEY_EMAIL, "").orEmpty().trim()
        if (emailLama.isNotEmpty() && p.getBoolean(KEY_HAS_ACCOUNT, false) &&
            accounts.none { it.email.equals(emailLama, ignoreCase = true) }
        ) {
            accounts.add(
                UserAccount(
                    email = emailLama,
                    name = p.getString(KEY_NAME, "").orEmpty().ifBlank { "Explorer" },
                    phone = p.getString(KEY_PHONE, "").orEmpty(),
                    passwordHash = p.getString(KEY_PASSWORD, "").orEmpty(),
                    role = UserAccount.ROLE_USER
                )
            )
            berubah = true
        }

        if (accounts.none { it.email.equals(ADMIN_EMAIL, ignoreCase = true) }) {
            accounts.add(
                UserAccount(
                    email = ADMIN_EMAIL,
                    name = "Administrator KemasDulu",
                    phone = "081200000000",
                    passwordHash = PasswordUtils.encode(ADMIN_PASSWORD),
                    role = UserAccount.ROLE_ADMIN,
                    builtIn = true
                )
            )
            berubah = true
        }

        // Hanya satu admin: akun admin bawaan. Akun lain yang pernah diangkat
        // menjadi admin dikembalikan menjadi pelanggan.
        accounts.forEach { akun ->
            val adminBawaan = akun.email.equals(ADMIN_EMAIL, ignoreCase = true)
            if (adminBawaan && akun.role != UserAccount.ROLE_ADMIN) {
                akun.role = UserAccount.ROLE_ADMIN
                berubah = true
            } else if (!adminBawaan && akun.role == UserAccount.ROLE_ADMIN) {
                akun.role = UserAccount.ROLE_USER
                berubah = true
            }
        }

        if (berubah) simpan(context, accounts)
    }

    fun getAll(context: Context): MutableList<UserAccount> {
        ensureSeeded(context)
        return parseAccounts(prefs(context).getString(KEY_ACCOUNTS, null))
    }

    fun findByEmail(context: Context, email: String): UserAccount? =
        getAll(context).firstOrNull { it.email.equals(email.trim(), ignoreCase = true) }

    /** Login multi-akun. Mengembalikan salah satu konstanta LOGIN_*. */
    fun login(context: Context, emailInput: String, password: String): Int {
        val accounts = getAll(context)
        val email = emailInput.trim()
        val akun = accounts.firstOrNull {
            it.email.equals(email, ignoreCase = true) ||
                    (email.equals("admin", ignoreCase = true) && it.email.equals(ADMIN_EMAIL, ignoreCase = true))
        } ?: return LOGIN_NOT_FOUND

        if (!cocok(password, akun.passwordHash)) return LOGIN_WRONG_PASSWORD
        if (akun.banned) return LOGIN_BANNED

        // Migrasi password plaintext lama ke hash saat login berhasil.
        if (!akun.passwordHash.startsWith(PasswordUtils.HASH_PREFIX)) {
            akun.passwordHash = PasswordUtils.encode(password)
            updateAccount(context, akun)
        }

        prefs(context).edit()
            .putBoolean(KEY_LOGGED_IN, true)
            .putBoolean(KEY_HAS_ACCOUNT, true)
            .putString(KEY_EMAIL, akun.email)
            .putString(KEY_NAME, akun.name)
            .putString(KEY_PHONE, akun.phone)
            .putString(KEY_PASSWORD, akun.passwordHash)
            .putString(KEY_ROLE, akun.role)
            .apply()
        return LOGIN_OK
    }

    /** Daftar akun baru (selalu role pelanggan). False jika email sudah dipakai. */
    fun register(context: Context, name: String, email: String, phone: String, password: String): Boolean {
        val accounts = getAll(context)
        if (accounts.any { it.email.equals(email.trim(), ignoreCase = true) }) return false

        accounts.add(
            UserAccount(
                email = email.trim(),
                name = name.trim(),
                phone = phone.trim(),
                passwordHash = PasswordUtils.encode(password)
            )
        )
        simpan(context, accounts)
        prefs(context).edit().putBoolean(KEY_HAS_ACCOUNT, true).apply()
        return true
    }

    fun isLoggedIn(context: Context): Boolean = prefs(context).getBoolean(KEY_LOGGED_IN, false)

    fun currentEmail(context: Context): String =
        prefs(context).getString(KEY_EMAIL, "").orEmpty()

    fun currentAccount(context: Context): UserAccount? {
        val email = currentEmail(context)
        if (email.isBlank()) return null
        return findByEmail(context, email)
    }

    fun role(context: Context): String =
        currentAccount(context)?.role ?: UserAccount.ROLE_USER

    fun isAdmin(context: Context): Boolean =
        isLoggedIn(context) && currentAccount(context)?.role == UserAccount.ROLE_ADMIN

    /** Keluar dari akun; data akun tetap tersimpan untuk login berikutnya. */
    fun logout(context: Context) {
        prefs(context).edit()
            .putBoolean(KEY_LOGGED_IN, false)
            .remove(KEY_EMAIL)
            .remove(KEY_NAME)
            .remove(KEY_PHONE)
            .remove(KEY_PASSWORD)
            .remove(KEY_ROLE)
            .apply()
    }

    fun updateAccount(context: Context, account: UserAccount) {
        val accounts = getAll(context)
        val index = accounts.indexOfFirst { it.email.equals(account.email, ignoreCase = true) }
        if (index < 0) return
        accounts[index] = account
        simpan(context, accounts)

        if (account.email.equals(currentEmail(context), ignoreCase = true)) {
            prefs(context).edit()
                .putString(KEY_NAME, account.name)
                .putString(KEY_PHONE, account.phone)
                .putString(KEY_PASSWORD, account.passwordHash)
                .putString(KEY_ROLE, account.role)
                .apply()
        }
    }

    fun verifyCurrentPassword(context: Context, input: String): Boolean {
        val akun = currentAccount(context) ?: return false
        return cocok(input, akun.passwordHash)
    }

    fun changePassword(context: Context, oldPassword: String, newPassword: String): Boolean {
        if (!verifyCurrentPassword(context, oldPassword)) return false
        val akun = currentAccount(context) ?: return false
        akun.passwordHash = PasswordUtils.encode(newPassword)
        updateAccount(context, akun)
        return true
    }

    // ================= Aksi admin =================

    fun setBanned(context: Context, email: String, banned: Boolean): Boolean {
        val target = findByEmail(context, email) ?: return false
        if (target.builtIn) return false
        if (target.email.equals(currentEmail(context), ignoreCase = true)) return false
        target.banned = banned
        updateAccount(context, target)
        return true
    }

    fun resetPassword(context: Context, email: String, newPassword: String): Boolean {
        val target = findByEmail(context, email) ?: return false
        target.passwordHash = PasswordUtils.encode(newPassword)
        updateAccount(context, target)
        return true
    }

    fun deleteAccount(context: Context, email: String): Boolean {
        val accounts = getAll(context)
        val target = accounts.firstOrNull { it.email.equals(email.trim(), ignoreCase = true) } ?: return false
        if (target.builtIn) return false
        if (target.email.equals(currentEmail(context), ignoreCase = true)) return false
        accounts.removeAll { it.email.equals(email.trim(), ignoreCase = true) }
        simpan(context, accounts)
        return true
    }
}
