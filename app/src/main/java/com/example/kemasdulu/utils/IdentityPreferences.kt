package com.example.kemasdulu.utils

import android.content.Context

/**
 * Data identitas penyewa: NIK dan tanggal lahir.
 * Disimpan per akun lewat AppPreferences.userKey(...), hanya di HP ini.
 */
object IdentityPreferences {

    const val MIN_UMUR = 10
    const val MAKS_UMUR = 100

    private const val PREF_NAME = "KemasDuluPrefs"
    private const val KEY_NIK = "identity_nik"
    private const val KEY_BIRTH = "identity_birth"

    /** Kode provinsi (2 digit pertama NIK) yang dipakai di Indonesia. */
    private val kodeProvinsiValid = setOf(
        11, 12, 13, 14, 15, 16, 17, 18, 19, 21,
        31, 32, 33, 34, 35, 36,
        51, 52, 53,
        61, 62, 63, 64, 65,
        71, 72, 73, 74, 75, 76,
        81, 82,
        91, 92, 93, 94, 95, 96
    )

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    private fun baca(context: Context, key: String): String =
        prefs(context).getString(AppPreferences.userKey(context, key), "") ?: ""

    fun getNik(context: Context): String = baca(context, KEY_NIK)

    /** NIK akun tertentu (dipakai alur lupa password sebelum login). */
    fun getNikFor(context: Context, email: String): String =
        prefs(context).getString("${KEY_NIK}_${email.trim().lowercase()}", "") ?: ""

    /** Tanggal lahir (yyyy-MM-dd) akun tertentu. */
    fun getBirthDateFor(context: Context, email: String): String =
        prefs(context).getString("${KEY_BIRTH}_${email.trim().lowercase()}", "") ?: ""

    /** Format penyimpanan: yyyy-MM-dd. Kosong jika belum diisi. */
    fun getBirthDate(context: Context): String = baca(context, KEY_BIRTH)

    fun save(context: Context, nik: String, birthIso: String) {
        prefs(context).edit()
            .putString(AppPreferences.userKey(context, KEY_NIK), nik)
            .putString(AppPreferences.userKey(context, KEY_BIRTH), birthIso)
            .apply()
    }

    /** Simpan identitas untuk akun tertentu (dipakai saat registrasi, sebelum login). */
    fun saveFor(context: Context, email: String, nik: String, birthIso: String) {
        val suffix = email.trim().lowercase()
        prefs(context).edit()
            .putString("${KEY_NIK}_$suffix", nik)
            .putString("${KEY_BIRTH}_$suffix", birthIso)
            .apply()
    }

    /** NIK sah: 16 digit angka, bukan angka kembar semua, dan kode provinsi dikenal. */
    fun isNikValid(nik: String): Boolean {
        if (nik.length != 16) return false
        if (!nik.all { it in '0'..'9' }) return false
        if (nik.all { it == nik[0] }) return false
        val provinsi = nik.substring(0, 2).toInt()
        return provinsi in kodeProvinsiValid
    }

    /** Tanggal lahir sah: bisa dibaca, bukan masa depan, dan umur di antara MIN_UMUR dan MAKS_UMUR. */
    fun isBirthValid(birthIso: String): Boolean {
        if (birthIso.isBlank()) return false
        val umur = BirthDatePicker.hitungUmur(birthIso) ?: return false
        return umur in MIN_UMUR..MAKS_UMUR
    }

    /** NIK dan tanggal lahir sudah terisi dan valid (dipakai Checkout). */
    fun isComplete(context: Context): Boolean {
        return isNikValid(getNik(context)) && isBirthValid(getBirthDate(context))
    }
}