package com.example.kemasdulu.utils

import android.content.Context

/**
 * Metode pembayaran utama (default) per akun.
 * Kunci disimpan lewat AppPreferences.userKey(...) sehingga tiap akun punya pilihan sendiri.
 */
object PaymentPreferences {

    const val METHOD_QRIS = "QRIS"
    const val METHOD_TRANSFER = "Transfer Bank"
    const val METHOD_GOPAY = "GoPay"
    const val METHOD_OVO = "OVO"
    const val METHOD_DANA = "DANA"

    val supportedMethods = listOf(
        METHOD_QRIS, METHOD_TRANSFER, METHOD_GOPAY, METHOD_OVO, METHOD_DANA
    )

    private const val PREF_NAME = "KemasDuluPrefs"
    private const val KEY_DEFAULT_PAYMENT = "default_payment_method"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun getDefaultMethod(context: Context): String {
        val key = AppPreferences.userKey(context, KEY_DEFAULT_PAYMENT)
        val tersimpan = prefs(context).getString(key, null)
        return if (tersimpan != null && tersimpan in supportedMethods) tersimpan else METHOD_GOPAY
    }

    fun setDefaultMethod(context: Context, method: String) {
        if (method !in supportedMethods) return
        prefs(context).edit()
            .putString(AppPreferences.userKey(context, KEY_DEFAULT_PAYMENT), method)
            .apply()

        // Draft Checkout yang belum jadi order ikut diperbarui agar pilihan baru langsung terpakai
        val draft = AppPreferences.getCheckoutDraft(context)
        if (draft != null && draft.pendingOrderId == null) {
            draft.paymentMethod = method
            AppPreferences.saveCheckoutDraft(context, draft)
        }
    }
}