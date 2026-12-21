package com.example.kemasdulu.utils

import android.content.Context

/** Pengaturan toko yang bisa diubah admin (disimpan lokal). */
object AdminSettings {

    private const val PREF = "KemasDuluPrefs"
    private const val KEY_DENDA = "denda_per_hari"

    const val DEFAULT_DENDA = 25000
    private const val MAKS_DENDA = 1_000_000

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    /** Denda keterlambatan pengembalian per hari (Rupiah). */
    fun getDendaPerHari(context: Context): Int =
        prefs(context).getInt(KEY_DENDA, DEFAULT_DENDA).coerceIn(0, MAKS_DENDA)

    fun setDendaPerHari(context: Context, nilai: Int) {
        prefs(context).edit().putInt(KEY_DENDA, nilai.coerceIn(0, MAKS_DENDA)).apply()
    }
}
