package com.example.kemasdulu.utils

import android.content.Context
import com.example.kemasdulu.R
import com.example.kemasdulu.models.CartItem
import com.example.kemasdulu.models.ProductRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Label tampilan yang mengikuti bahasa aplikasi (Indonesia / Inggris).
 * Nilai internal (mis. "Tents", "Pickup at Store") tetap dipakai untuk logika dan penyimpanan;
 * hanya teks yang tampil di layar yang diterjemahkan lewat object ini.
 */
object Labels {

    /** Locale sesuai bahasa yang dipilih di Settings (untuk tanggal, angka, dan geocoder). */
    fun locale(context: Context): Locale =
        if (AppPreferences.getLanguage(context) == "English") Locale.ENGLISH else Locale("in", "ID")

    fun kategori(context: Context, kategori: String): String {
        val res = when (kategori.lowercase()) {
            "all" -> R.string.cat_all
            "tents" -> R.string.cat_tents
            "backpacks" -> R.string.cat_backpacks
            "sleeping gear" -> R.string.cat_sleeping
            "cooking gear" -> R.string.cat_cooking
            "hiking gear" -> R.string.cat_hiking
            "accessories" -> R.string.cat_accessories
            else -> 0
        }
        return if (res == 0) kategori else context.getString(res)
    }

    fun jenis(context: Context, jenis: String): String {
        val res = when (jenis.lowercase()) {
            "all" -> R.string.cat_all
            "2 orang" -> R.string.jenis_2p
            "4 orang" -> R.string.jenis_4p
            "8 orang" -> R.string.jenis_8p
            "hydropack" -> R.string.jenis_hydropack
            "daypack" -> R.string.jenis_daypack
            "carrier" -> R.string.jenis_carrier
            "sleeping bag" -> R.string.jenis_sleeping_bag
            "matras" -> R.string.jenis_matras
            "bantal" -> R.string.jenis_bantal
            "lainnya" -> R.string.jenis_lainnya
            "kompor" -> R.string.jenis_kompor
            "alat masak" -> R.string.jenis_alat_masak
            "tabung gas" -> R.string.jenis_tabung_gas
            "trekking pole" -> R.string.jenis_trekking_pole
            "headlamp" -> R.string.jenis_headlamp
            "hiking shoes" -> R.string.jenis_hiking_shoes
            "jacket" -> R.string.jenis_jacket
            "dry bag" -> R.string.jenis_dry_bag
            "carabiner" -> R.string.jenis_carabiner
            "rain cover" -> R.string.jenis_rain_cover
            "multifunction knife" -> R.string.jenis_knife
            "paracord" -> R.string.jenis_paracord
            else -> 0
        }
        return if (res == 0) jenis else context.getString(res)
    }

    /** Deskripsi produk sesuai bahasa; jika produk tidak ditemukan, pakai teks cadangan. */
    fun deskripsi(context: Context, namaProduk: String, cadangan: String): String {
        // Deskripsi yang diubah admin dipakai apa adanya.
        if (ProductStore.hasDescriptionOverride(context, namaProduk)) return cadangan
        val index = ProductRepository.allProducts.indexOfFirst { it.nama == namaProduk }
        val daftar = context.resources.getStringArray(R.array.product_desc)
        return if (index in daftar.indices) daftar[index] else cadangan
    }

    /** "Pickup at Store" / "Delivery" -> label bahasa aplikasi. */
    fun fulfillment(context: Context, tipe: String): String = when (tipe) {
        "Pickup at Store" -> context.getString(R.string.auto_028)
        "Delivery" -> context.getString(R.string.auto_032)
        else -> tipe
    }

    /** "Transfer Bank - BNI" -> "Bank Transfer - BNI" (Inggris); metode lain tidak berubah. */
    fun metode(context: Context, metode: String): String {
        if (PaymentConfig.isTransferMethod(metode)) {
            val bank = metode.substringAfter("-", "").trim()
            val judul = context.getString(R.string.pm_transfer)
            return if (bank.isEmpty()) judul else "$judul - $bank"
        }
        return metode
    }

    fun kartu(context: Context, jenis: String): String {
        val res = when (jenis) {
            "Kartu Pelajar" -> R.string.x_card_student
            "Kartu Mahasiswa" -> R.string.x_card_univ
            else -> 0
        }
        return if (res == 0) jenis else context.getString(res)
    }

    /** Rentang tanggal sewa dihitung ulang dari tanggal mulai agar mengikuti bahasa saat ini. */
    fun rentangTanggal(context: Context, startUtc: Long, endUtc: Long): String {
        val utc = TimeZone.getTimeZone("UTC")
        fun fmt(pattern: String) = SimpleDateFormat(pattern, locale(context)).apply { timeZone = utc }
        val s = Date(startUtc)
        val e = Date(endUtc)
        return when {
            startUtc == endUtc -> fmt("d MMM yyyy").format(s)
            fmt("MMyyyy").format(s) == fmt("MMyyyy").format(e) ->
                "${fmt("d").format(s)} - ${fmt("d MMM yyyy").format(e)}"
            else -> "${fmt("d MMM").format(s)} - ${fmt("d MMM yyyy").format(e)}"
        }
    }

    /** Tanggal sewa item keranjang/pesanan: dihitung ulang bila data tanggal tersedia. */
    fun tanggalSewa(context: Context, item: CartItem): String {
        if (item.tanggalMulaiMillis <= 0L || item.durasiHari <= 0) return item.tanggalSewa
        val akhir = item.tanggalMulaiMillis + (item.durasiHari - 1) * 86_400_000L
        return rentangTanggal(context, item.tanggalMulaiMillis, akhir)
    }
}