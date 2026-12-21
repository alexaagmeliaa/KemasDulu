package com.example.kemasdulu.utils

import android.content.Context
import com.example.kemasdulu.models.ProductRepository
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class ProductReview(
    val id: String = "",
    val productName: String = "",
    val userEmail: String = "",
    val userName: String = "",
    val rating: Int = 5,
    val komentar: String = "",
    val waktu: Long = 0L
)

/** Ulasan & rating produk, disimpan lokal per perangkat. */
object ReviewStore {

    private const val PREF = "kemasdulu_reviews"
    private const val KEY = "reviews_list"
    private const val KEY_SEEDED = "seeded_v1"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    private fun baca(context: Context): MutableList<ProductReview> {
        val json = prefs(context).getString(KEY, null) ?: return mutableListOf()
        val type = object : TypeToken<MutableList<ProductReview>>() {}.type
        return runCatching { Gson().fromJson<MutableList<ProductReview>>(json, type) }
            .getOrNull() ?: mutableListOf()
    }

    private fun simpan(context: Context, list: List<ProductReview>) {
        prefs(context).edit().putString(KEY, Gson().toJson(list)).apply()
    }

    fun semua(context: Context): List<ProductReview> {
        seedContoh(context)
        return baca(context).sortedByDescending { it.waktu }
    }

    /**
     * Isi awal contoh ulasan agar halaman produk tidak kosong.
     * Hanya dijalankan sekali; tidak menimpa ulasan yang sudah ada.
     */
    @Synchronized
    private fun seedContoh(context: Context) {
        val p = prefs(context)
        if (p.getBoolean(KEY_SEEDED, false)) return

        val list = baca(context)
        if (list.isEmpty()) {
            val nama = listOf(
                "Rian Pratama", "Dewi Lestari", "Bagas Saputra", "Nadia Putri", "Fajar Nugraha"
            )
            val komentar = listOf(
                "Barangnya bagus dan masih nyaman dipakai. Recommended!",
                "Sesuai deskripsi, kondisi bersih saat diambil.",
                "Pelayanan cepat, alat lengkap. Akan sewa lagi.",
                "Cukup membantu untuk pendakian singkat.",
                "Kualitas oke, harga sewa masuk akal."
            )
            val rating = listOf(5, 4, 5, 4, 5)
            val sekarang = System.currentTimeMillis()

            ProductRepository.allProducts.forEachIndexed { i, produk ->
                repeat(2) { j ->
                    val idx = i * 2 + j
                    list.add(
                        ProductReview(
                            id = "DUMMY-$i-$j",
                            productName = produk.nama,
                            userEmail = "contoh${idx % nama.size}@demo.kemasdulu",
                            userName = nama[idx % nama.size],
                            rating = rating[idx % rating.size],
                            komentar = komentar[idx % komentar.size],
                            waktu = sekarang - (idx + 1) * 86_400_000L
                        )
                    )
                }
            }
        }

        p.edit()
            .putBoolean(KEY_SEEDED, true)
            .putString(KEY, Gson().toJson(list))
            .apply()
    }

    fun untukProduk(context: Context, namaProduk: String): List<ProductReview> =
        semua(context).filter { it.productName.equals(namaProduk, ignoreCase = true) }

    fun rataRata(context: Context, namaProduk: String): Double {
        val list = untukProduk(context, namaProduk)
        if (list.isEmpty()) return 0.0
        return list.sumOf { it.rating }.toDouble() / list.size
    }

    fun jumlah(context: Context, namaProduk: String): Int =
        untukProduk(context, namaProduk).size

    /** Satu akun hanya punya satu ulasan per produk (ulasan lama diganti). */
    fun tambah(context: Context, review: ProductReview): Boolean {
        if (review.rating !in 1..5) return false
        val list = baca(context)
        list.removeAll {
            it.productName.equals(review.productName, ignoreCase = true) &&
                    it.userEmail.equals(review.userEmail, ignoreCase = true)
        }
        val waktu = System.currentTimeMillis()
        list.add(review.copy(id = "RV-$waktu", waktu = waktu))
        simpan(context, list)
        return true
    }

    fun hapus(context: Context, id: String) {
        val list = baca(context)
        list.removeAll { it.id == id }
        simpan(context, list)
    }
}
