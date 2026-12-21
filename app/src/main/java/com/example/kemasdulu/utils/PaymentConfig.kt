package com.example.kemasdulu.utils

import android.content.Context
import android.content.Intent
import android.widget.ImageView
import androidx.annotation.DrawableRes
import com.example.kemasdulu.R
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Konfigurasi pembayaran & toko KemasDulu.
 * Rekening bank dan gambar QRIS bisa diubah admin lewat Panel Admin;
 * nilai bawaan di file ini tetap menjadi cadangan.
 */
object PaymentConfig {

    private const val PREF = "kemasdulu_admin"
    private const val KEY_BANKS = "payment_banks"
    private const val KEY_QRIS = "qris_image_path"

    // ==== Lokasi toko ====
    const val STORE_ADDRESS =
        "Jl. Cikutra No.113, Cikutra, Kec. Cibeunying Kidul, Kota Bandung, Jawa Barat 40124"

    // ==== QRIS ====
    @DrawableRes
    val qrisImage: Int = R.drawable.qris

    // ==== Transfer Bank ====
    data class BankInfo(
        val bankName: String,
        val accountNumber: String,
        val accountHolder: String
    )

    private val DEFAULT_BANKS = listOf(
        BankInfo("BNI", "2135147786", "Arya Kusuma Dinata"),
        BankInfo("BCA", "2833479385", "Alexa Agmelia Rahayu"),
        BankInfo("SeaBank", "901054826919", "Muhammad Irfan Abdul Aziz Ramdani")
    )

    private var banksOverride: List<BankInfo>? = null
    private var qrisImagePath: String? = null

    /** Daftar bank aktif; selalu ada minimal satu (cadangan: daftar bawaan). */
    val supportedBanks: List<BankInfo>
        get() = banksOverride?.takeIf { it.isNotEmpty() } ?: DEFAULT_BANKS

    val defaultBank: BankInfo
        get() = supportedBanks.first()

    /**
     * Muat pengaturan terbaru dari SharedPreferences.
     * Dipanggil otomatis setiap layar dibuka lewat BaseActivity.
     */
    fun refresh(context: Context) {
        val prefs = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)

        val json = prefs.getString(KEY_BANKS, null)
        banksOverride = if (json.isNullOrBlank()) {
            null
        } else {
            val type = object : TypeToken<List<BankInfo>>() {}.type
            runCatching { Gson().fromJson<List<BankInfo>>(json, type) }.getOrNull()
        }

        qrisImagePath = prefs.getString(KEY_QRIS, null)
    }

    fun simpanBanks(context: Context, banks: List<BankInfo>) {
        val bersih = banks
            .filter { it.bankName.isNotBlank() && it.accountNumber.isNotBlank() }
            .take(4)
        if (bersih.isEmpty()) return
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit().putString(KEY_BANKS, Gson().toJson(bersih)).apply()
        banksOverride = bersih
    }

    fun simpanQris(context: Context, path: String?) {
        val editor = context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
        if (path.isNullOrBlank()) editor.remove(KEY_QRIS) else editor.putString(KEY_QRIS, path)
        editor.apply()
        qrisImagePath = path
    }

    fun getQrisPath(): String? = qrisImagePath

    fun resetPengaturan(context: Context) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit().remove(KEY_BANKS).remove(KEY_QRIS).apply()
        banksOverride = null
        qrisImagePath = null
    }

    /** Tampilkan QRIS (gambar admin jika ada, selain itu gambar bawaan). */
    fun muatQris(context: Context, imageView: ImageView) {
        val bitmap = ImageStorage.muatProduk(qrisImagePath, 1024)
        if (bitmap != null) imageView.setImageBitmap(bitmap) else imageView.setImageResource(qrisImage)
    }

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
