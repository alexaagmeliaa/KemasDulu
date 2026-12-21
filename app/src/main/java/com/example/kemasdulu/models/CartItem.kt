package com.example.kemasdulu.models

import android.content.Context
import com.example.kemasdulu.utils.AppPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.Serializable

data class CartItem(
    val nama: String,
    val hargaPerHari: Int,
    val gambar: Int,
    var tanggalSewa: String,
    var durasiHari: Int,
    var tanggalMulaiMillis: Long,
    var qty: Int = 1,
    var isSelected: Boolean = true,
    val gambarUri: String? = null
) : Serializable

/**
 * Keranjang belanja. Isinya disimpan per akun di SharedPreferences
 * agar tidak hilang saat aplikasi ditutup.
 */
object CartStorage {

    private const val PREF_NAME = "KemasDuluPrefs"
    private const val KEY_CART = "cart_items"

    val items = mutableListOf<CartItem>()

    /** Akun pemilik isi keranjang di memori (agar tidak tertukar saat login/logout). */
    private var ownerSuffix: String? = null

    val selectedItems: List<CartItem>
        get() = items.filter { it.isSelected }

    fun removeSelected() {
        items.removeAll { it.isSelected }
    }

    /** Muat keranjang milik akun yang sedang login. */
    fun load(context: Context) {
        ownerSuffix = AppPreferences.currentUserSuffix(context)
        val json = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString("${KEY_CART}_$ownerSuffix", null)
        val hasil: MutableList<CartItem> = if (json.isNullOrBlank()) {
            mutableListOf()
        } else {
            val type = object : TypeToken<MutableList<CartItem>>() {}.type
            runCatching { Gson().fromJson<MutableList<CartItem>>(json, type) }
                .getOrNull() ?: mutableListOf()
        }
        items.clear()
        items.addAll(hasil)
    }

    /** Simpan keranjang ke akun pemiliknya (bukan akun yang baru login). */
    fun save(context: Context) {
        val suffix = ownerSuffix ?: AppPreferences.currentUserSuffix(context)
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putString("${KEY_CART}_$suffix", Gson().toJson(items))
            .apply()
    }
}
