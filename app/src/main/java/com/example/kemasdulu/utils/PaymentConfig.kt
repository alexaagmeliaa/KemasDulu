package com.example.kemasdulu.utils

import androidx.annotation.DrawableRes
import com.example.kemasdulu.R

/**
 * Konfigurasi pembayaran & toko KemasDulu.
 * Semua nilai yang nanti perlu diganti (QRIS, rekening bank) ada di file ini.
 */
object PaymentConfig {

    // ==== Lokasi toko ====
    const val STORE_ADDRESS =
        "Jl. Cikutra No.113, Cikutra, Kec. Cibeunying Kidul, Kota Bandung, Jawa Barat 40124"

    // ==== QRIS ====
    // Gambar QRIS resmi ada di res/drawable/qris.jpeg.
    // Untuk mengganti gambar, cukup timpa file qris.jpeg (nama resource tetap "qris").
    @DrawableRes
    val qrisImage: Int = R.drawable.qris

    // ==== Transfer Bank ====
    // Isi dengan data rekening resmi KemasDulu. Biarkan null selama belum tersedia.
    val bankName: String? = null
    val bankAccountNumber: String? = null
    val bankAccountHolder: String? = null

    val isTransferConfigured: Boolean
        get() = !bankName.isNullOrBlank() && !bankAccountNumber.isNullOrBlank()

    /**
     * Kandidat package aplikasi e-wallet, dicoba berurutan sesuai yang terpasang.
     * Ini hanya untuk MEMBUKA aplikasi, bukan halaman pembayaran.
     */
    val walletPackages: Map<String, List<String>> = mapOf(
        "GoPay" to listOf("com.gojek.gopay", "com.gojek.app"),
        "OVO" to listOf("ovo.id", "id.co.ovo"),
        "DANA" to listOf("id.dana")
    )

    /** Intent untuk membuka aplikasi e-wallet yang terpasang, atau null jika tidak ada. */
    fun walletLaunchIntent(context: android.content.Context, method: String): android.content.Intent? {
        val kandidat = walletPackages[method] ?: return null
        for (pkg in kandidat) {
            val intent = context.packageManager.getLaunchIntentForPackage(pkg)
            if (intent != null) return intent
        }
        return null
    }
}
