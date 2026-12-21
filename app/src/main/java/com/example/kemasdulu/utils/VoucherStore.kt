package com.example.kemasdulu.utils

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class Voucher(
    val code: String = "",
    val tipe: String = TIPE_PERSEN,
    val nilai: Int = 0,
    val minBelanja: Int = 0,
    val aktif: Boolean = true
) {
    companion object {
        const val TIPE_PERSEN = "persen"
        const val TIPE_NOMINAL = "nominal"
    }
}

/** Daftar voucher/promo global yang dibuat admin. */
object VoucherStore {

    private const val PREF = "kemasdulu_admin"
    private const val KEY = "vouchers_list"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    fun semua(context: Context): List<Voucher> {
        val json = prefs(context).getString(KEY, null) ?: return emptyList()
        val type = object : TypeToken<MutableList<Voucher>>() {}.type
        return runCatching { Gson().fromJson<MutableList<Voucher>>(json, type) }
            .getOrNull() ?: emptyList()
    }

    private fun simpan(context: Context, list: List<Voucher>) {
        prefs(context).edit().putString(KEY, Gson().toJson(list)).apply()
    }

    fun cari(context: Context, kode: String): Voucher? =
        semua(context).firstOrNull { it.code.equals(kode.trim(), ignoreCase = true) }

    /** Tambah voucher baru. False jika kode sudah dipakai atau data tidak valid. */
    fun tambah(context: Context, voucher: Voucher): Boolean {
        val kode = voucher.code.trim().uppercase()
        if (kode.isEmpty() || voucher.nilai <= 0) return false
        if (voucher.tipe == Voucher.TIPE_PERSEN && voucher.nilai > 100) return false
        val list = semua(context).toMutableList()
        if (list.any { it.code.equals(kode, ignoreCase = true) }) return false
        list.add(voucher.copy(code = kode, minBelanja = voucher.minBelanja.coerceAtLeast(0)))
        simpan(context, list)
        return true
    }

    fun hapus(context: Context, kode: String) {
        val list = semua(context).toMutableList()
        list.removeAll { it.code.equals(kode, ignoreCase = true) }
        simpan(context, list)
    }

    fun setAktif(context: Context, kode: String, aktif: Boolean) {
        val list = semua(context).map {
            if (it.code.equals(kode, ignoreCase = true)) it.copy(aktif = aktif) else it
        }
        simpan(context, list)
    }

    fun hitungPotongan(voucher: Voucher, subtotal: Int): Int {
        if (subtotal <= 0) return 0
        val potongan = if (voucher.tipe == Voucher.TIPE_PERSEN) {
            subtotal * voucher.nilai / 100
        } else {
            voucher.nilai
        }
        return potongan.coerceIn(0, subtotal)
    }
}
