package com.example.kemasdulu.utils

import android.content.Context

/**
 * Cek ketersediaan stok untuk rentang tanggal tertentu.
 *
 * Kapasitas total dihitung dari stok tersisa + unit yang sedang dipinjam pada
 * pesanan aktif (karena stok dikurangi saat checkout). Lalu dikurangi unit yang
 * sudah dipesan pada tanggal yang beririsan.
 */
object StockAvailability {

    private const val HARI_MILLIS = 24L * 60L * 60L * 1000L

    data class Hasil(val tersedia: Int, val diminta: Int) {
        val cukup: Boolean get() = tersedia >= diminta
    }

    fun cek(
        context: Context,
        namaProduk: String,
        mulaiMillis: Long,
        durasiHari: Int,
        qtyDiminta: Int
    ): Hasil {
        val akhirMillis = mulaiMillis + durasiHari.coerceAtLeast(1) * HARI_MILLIS
        val pesananAktif = AdminData.allOrders(context)
            .filter { !AdminData.isFinal(it.order.status) }

        val unitAktifProduk = pesananAktif.sumOf { entry ->
            entry.order.items.filter { it.nama == namaProduk }.sumOf { it.qty }
        }
        val kapasitas = AppPreferences.getStock(context, namaProduk) + unitAktifProduk

        val terpakai = pesananAktif.sumOf { entry ->
            entry.order.items
                .filter {
                    it.nama == namaProduk &&
                            mulaiMillis < it.tanggalMulaiMillis + it.durasiHari * HARI_MILLIS &&
                            it.tanggalMulaiMillis < akhirMillis
                }
                .sumOf { it.qty }
        }

        return Hasil((kapasitas - terpakai).coerceAtLeast(0), qtyDiminta)
    }
}
