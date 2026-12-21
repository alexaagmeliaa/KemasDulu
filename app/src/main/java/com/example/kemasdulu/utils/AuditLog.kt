package com.example.kemasdulu.utils

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class AuditEntry(
    val waktu: Long = 0L,
    val aktor: String = "",
    val aksi: String = "",
    val detail: String = ""
)

/**
 * Riwayat aktivitas admin (audit log) disimpan lokal dan dibatasi jumlahnya.
 * Dipakai agar perubahan penting lewat panel admin bisa ditelusuri.
 */
object AuditLog {

    private const val PREF = "kemasdulu_admin"
    private const val KEY = "audit_log"
    private const val MAKS_ENTRI = 250

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    fun semua(context: Context): List<AuditEntry> {
        val json = prefs(context).getString(KEY, null) ?: return emptyList()
        val type = object : TypeToken<MutableList<AuditEntry>>() {}.type
        return runCatching { Gson().fromJson<MutableList<AuditEntry>>(json, type) }
            .getOrNull() ?: emptyList()
    }

    fun catat(context: Context, aksi: String, detail: String = "") {
        val daftar = semua(context).toMutableList()
        daftar.add(
            0,
            AuditEntry(
                waktu = System.currentTimeMillis(),
                aktor = AccountStore.currentEmail(context).ifBlank { "-" },
                aksi = aksi,
                detail = detail
            )
        )
        while (daftar.size > MAKS_ENTRI) daftar.removeAt(daftar.lastIndex)
        prefs(context).edit().putString(KEY, Gson().toJson(daftar)).apply()
    }

    fun hapus(context: Context) {
        prefs(context).edit().remove(KEY).apply()
    }
}
