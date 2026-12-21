package com.example.kemasdulu.utils

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/** Pengaturan 4 banner promo di halaman Beranda (tampil/tidak + gambar kustom). */
data class BannerSetting(
    val index: Int = 0,
    val aktif: Boolean = true,
    val gambarUri: String? = null
)

object BannerStore {

    const val JUMLAH = 4

    private const val PREF = "kemasdulu_admin"
    private const val KEY = "home_banners"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    private fun baca(context: Context): List<BannerSetting> {
        val json = prefs(context).getString(KEY, null) ?: return emptyList()
        val type = object : TypeToken<MutableList<BannerSetting>>() {}.type
        return runCatching { Gson().fromJson<MutableList<BannerSetting>>(json, type) }
            .getOrNull() ?: emptyList()
    }

    private fun simpan(context: Context, list: List<BannerSetting>) {
        prefs(context).edit().putString(KEY, Gson().toJson(list)).apply()
    }

    /** Selalu mengembalikan 4 banner berurutan (index 0..3). */
    fun semua(context: Context): List<BannerSetting> {
        val tersimpan = baca(context)
        return (0 until JUMLAH).map { index ->
            tersimpan.firstOrNull { it.index == index } ?: BannerSetting(index = index)
        }
    }

    fun setAktif(context: Context, index: Int, aktif: Boolean) {
        simpan(
            context,
            semua(context).map { if (it.index == index) it.copy(aktif = aktif) else it }
        )
    }

    fun setGambar(context: Context, index: Int, path: String?) {
        simpan(
            context,
            semua(context).map { if (it.index == index) it.copy(gambarUri = path) else it }
        )
    }

    fun reset(context: Context) {
        prefs(context).edit().remove(KEY).apply()
    }
}
