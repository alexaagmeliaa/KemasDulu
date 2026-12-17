package com.example.kemasdulu.utils

import android.content.Context
import android.content.Intent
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
    // Maksimal 4 bank (layout Checkout & Bayar Denda menyediakan 4 slot tombol).
    data class BankInfo(
        val bankName: String,
        val accountNumber: String,
        val accountHolder: String
    )

    val supportedBanks: List<BankInfo> = listOf(
        BankInfo("BNI", "2135147786", "Arya Kusuma Dinata"),
        BankInfo("BCA", "2833479385", "Alexa Agmelia Rahayu"),
        BankInfo("SeaBank", "901054826919", "Muhammad Irfan Abdul Aziz Ramdani")
    )

    val defaultBank: BankInfo
        get() = supportedBanks.first()

    fun getBank(bankName: String?): BankInfo {
        if (bankName.isNullOrBlank()) return defaultBank
        return supportedBanks.firstOrNull {
            it.bankName.equals(bankName.trim(), ignoreCase = true)
        } ?: defaultBank
    }

    /**
     * Mengambil nama bank dari string metode pembayaran,
     * misalnya "Transfer Bank - BCA" -> "BCA".
     */
    fun parseBankName(paymentMethod: String?): String {
        if (paymentMethod.isNullOrBlank()) return defaultBank.bankName
        val parts = paymentMethod.split("-", limit = 2)
        return if (parts.size == 2) parts[1].trim() else defaultBank.bankName
    }

    fun isTransferMethod(paymentMethod: String?): Boolean {
        return paymentMethod?.startsWith("Transfer Bank", ignoreCase = true) == true
    }

    // Properti kompatibilitas dengan kode lama
    val bankName: String get() = defaultBank.bankName
    val bankAccountNumber: String get() = defaultBank.accountNumber
    val bankAccountHolder: String get() = defaultBank.accountHolder
    val isTransferConfigured: Boolean get() = supportedBanks.isNotEmpty()

    /**
     * Kandidat package aplikasi e-wallet, dicoba berurutan sesuai yang terpasang.
     * Ini hanya untuk MEMBUKA aplikasi (mode demo), bukan auto-deduct payment gateway.
     */
    val walletPackages: Map<String, List<String>> = mapOf(
        "GoPay" to listOf("com.gojek.gopay", "com.gojek.app"),
        "OVO" to listOf("ovo.id", "id.co.ovo"),
        "DANA" to listOf("id.dana")
    )

    /** Intent untuk membuka aplikasi e-wallet yang terpasang, atau null jika tidak ada. */
    fun walletLaunchIntent(context: Context, method: String): Intent? {
        val kandidat = walletPackages[method] ?: return null
        for (pkg in kandidat) {
            val intent = context.packageManager.getLaunchIntentForPackage(pkg)
            if (intent != null) return intent
        }
        return null
    }
}