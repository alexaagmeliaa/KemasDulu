package com.example.kemasdulu.utils

import android.content.Context
import com.example.kemasdulu.R
import com.example.kemasdulu.models.ProductRepository
import com.example.kemasdulu.models.Produk
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Katalog produk yang bisa dikelola admin.
 *
 * Data awal tetap berasal dari [ProductRepository], lalu admin dapat:
 * - mengubah harga / deskripsi produk,
 * - menyembunyikan produk,
 * - menambah produk baru,
 * - mengembalikan katalog ke kondisi awal.
 *
 * Perubahan disimpan sebagai "override" di SharedPreferences, sehingga data
 * bawaan tidak pernah hilang. Stok tetap memakai penyimpanan yang sudah ada
 * ([AppPreferences.getStock] / [AppPreferences.setStock]).
 */
object ProductStore {

    private const val PREF = "kemasdulu_admin"
    private const val KEY_OVERRIDES = "product_overrides"
    private const val KEY_CUSTOM = "custom_products"

    data class ProdukOverride(
        val harga: Int? = null,
        val deskripsi: String? = null,
        val hidden: Boolean = false,
        val gambarUri: String? = null
    )

    data class ProdukTambahan(
        val nama: String,
        val harga: Int,
        val deskripsi: String,
        val kategori: String,
        val jenis: String,
        val gambarUri: String? = null
    )

    val daftarKategori = listOf(
        "Tents", "Backpacks", "Sleeping Gear", "Cooking Gear", "Hiking Gear", "Accessories"
    )

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    private fun bacaOverrides(context: Context): MutableMap<String, ProdukOverride> {
        val json = prefs(context).getString(KEY_OVERRIDES, null) ?: return mutableMapOf()
        val type = object : TypeToken<MutableMap<String, ProdukOverride>>() {}.type
        return runCatching { Gson().fromJson<MutableMap<String, ProdukOverride>>(json, type) }
            .getOrNull() ?: mutableMapOf()
    }

    private fun simpanOverrides(context: Context, data: Map<String, ProdukOverride>) {
        prefs(context).edit().putString(KEY_OVERRIDES, Gson().toJson(data)).apply()
    }

    private fun bacaCustom(context: Context): MutableList<ProdukTambahan> {
        val json = prefs(context).getString(KEY_CUSTOM, null) ?: return mutableListOf()
        val type = object : TypeToken<MutableList<ProdukTambahan>>() {}.type
        return runCatching { Gson().fromJson<MutableList<ProdukTambahan>>(json, type) }
            .getOrNull() ?: mutableListOf()
    }

    private fun simpanCustom(context: Context, data: List<ProdukTambahan>) {
        prefs(context).edit().putString(KEY_CUSTOM, Gson().toJson(data)).apply()
    }

    /** Gambar untuk produk tambahan, mengikuti kategorinya. */
    fun gambarKategori(kategori: String): Int = when (kategori) {
        "Backpacks" -> R.drawable.backpack_categories
        "Sleeping Gear" -> R.drawable.sleepinggear_categories
        "Cooking Gear" -> R.drawable.cookinggear_categories
        "Hiking Gear" -> R.drawable.hikinggear_categories
        "Accessories" -> R.drawable.accessories_categories
        else -> R.drawable.tents_categories
    }

    /** Seluruh produk (termasuk yang disembunyikan) setelah override admin. */
    fun getAll(context: Context): List<Produk> {
        val overrides = bacaOverrides(context)
        val dasar = ProductRepository.allProducts
        val tambahan = bacaCustom(context).map {
            Produk(
                it.nama,
                it.harga,
                it.deskripsi,
                it.kategori,
                it.jenis,
                gambarKategori(it.kategori),
                gambarUri = it.gambarUri
            )
        }
        return (dasar + tambahan).map { produk ->
            val ov = overrides[produk.nama] ?: return@map produk
            produk.copy(
                harga = ov.harga ?: produk.harga,
                deskripsi = ov.deskripsi ?: produk.deskripsi,
                gambarUri = ov.gambarUri ?: produk.gambarUri
            )
        }
    }

    /** Produk yang tampil di toko (menyembunyikan produk nonaktif). */
    fun getVisible(context: Context): List<Produk> =
        getAll(context).filterNot { isHidden(context, it.nama) }

    fun isHidden(context: Context, nama: String): Boolean =
        bacaOverrides(context)[nama]?.hidden == true

    /** Produk masih ada di katalog dan tidak dinonaktifkan admin. */
    fun isAvailable(context: Context, nama: String): Boolean {
        val produk = getAll(context).firstOrNull { it.nama.equals(nama, ignoreCase = true) }
            ?: return false
        return !isHidden(context, produk.nama)
    }

    fun hasDescriptionOverride(context: Context, nama: String): Boolean =
        bacaOverrides(context)[nama]?.deskripsi != null

    fun isCustom(context: Context, nama: String): Boolean =
        bacaCustom(context).any { it.nama.equals(nama, ignoreCase = true) }

    fun getStock(context: Context, nama: String): Int = AppPreferences.getStock(context, nama)

    fun setStock(context: Context, nama: String, stock: Int) {
        AppPreferences.setStock(context, nama, stock.coerceIn(0, AppPreferences.MAX_STOK))
    }

    fun update(
        context: Context,
        nama: String,
        harga: Int,
        deskripsi: String,
        hidden: Boolean
    ) {
        val overrides = bacaOverrides(context)
        val lama = overrides[nama] ?: ProdukOverride()
        overrides[nama] = lama.copy(harga = harga, deskripsi = deskripsi, hidden = hidden)
        simpanOverrides(context, overrides)
    }

    /** Pasang / ganti gambar produk milik admin (null = kembali ke gambar bawaan). */
    fun setGambar(context: Context, nama: String, gambarUri: String?) {
        val overrides = bacaOverrides(context)
        val lama = overrides[nama] ?: ProdukOverride()
        overrides[nama] = lama.copy(gambarUri = gambarUri)
        simpanOverrides(context, overrides)
    }

    /** Tambah produk baru. False jika nama sudah dipakai. */
    fun addCustom(
        context: Context,
        nama: String,
        harga: Int,
        deskripsi: String,
        kategori: String,
        jenis: String,
        gambarUri: String? = null
    ): Boolean {
        if (getAll(context).any { it.nama.equals(nama.trim(), ignoreCase = true) }) return false
        val custom = bacaCustom(context)
        custom.add(ProdukTambahan(nama.trim(), harga, deskripsi, kategori, jenis, gambarUri))
        simpanCustom(context, custom)
        return true
    }

    /** Hapus produk tambahan, atau sembunyikan produk bawaan. */
    fun remove(context: Context, nama: String) {
        val custom = bacaCustom(context)
        val isCustom = custom.removeAll { it.nama.equals(nama, ignoreCase = true) }
        if (isCustom) simpanCustom(context, custom)

        val overrides = bacaOverrides(context)
        if (isCustom) {
            overrides.remove(nama)
        } else {
            val lama = overrides[nama] ?: ProdukOverride()
            overrides[nama] = lama.copy(hidden = true)
        }
        simpanOverrides(context, overrides)
    }

    /** Tampilkan kembali produk yang tadi disembunyikan. */
    fun restore(context: Context, nama: String) {
        val overrides = bacaOverrides(context)
        val lama = overrides[nama] ?: return
        overrides[nama] = lama.copy(hidden = false)
        simpanOverrides(context, overrides)
    }

    /** Kembalikan seluruh katalog ke kondisi awal (produk tambahan & override dihapus). */
    fun resetCatalog(context: Context) {
        prefs(context).edit().remove(KEY_OVERRIDES).remove(KEY_CUSTOM).apply()
    }
}
