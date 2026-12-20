package com.example.kemasdulu.utils

import android.content.Context
import android.content.SharedPreferences
import com.example.kemasdulu.models.CheckoutDraft
import com.example.kemasdulu.models.OrderModel
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

object AppPreferences {
    /** Batas atas stok yang bisa diatur admin. */
    const val MAX_STOK = 99

    private const val PREF_NAME = "KemasDuluPrefs"
    private const val KEY_STOK = "stock_map_"
    private const val KEY_WISHLIST = "wishlist_set"
    private const val KEY_ORDERS = "orders_list"
    private const val KEY_PROFILE_NAME = "profile_name"
    private const val KEY_PROFILE_EMAIL = "profile_email"
    private const val KEY_PROFILE_PHONE = "profile_phone"
    private const val KEY_PROFILE_IMAGE = "profile_image"
    const val KEY_PROFILE_ADDRESS = "profile_address"
    const val KEY_PROFILE_LAT = "profile_lat"
    const val KEY_PROFILE_LNG = "profile_lng"
    private const val KEY_NOTIF_REMINDER = "notif_reminder"
    private const val KEY_LANGUAGE = "app_language"
    private const val KEY_CHECKOUT_DRAFT = "checkout_draft"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    fun currentUserSuffix(context: Context): String {
        val email = authPrefs(context).getString("user_email", "")
            ?.trim()
            ?.lowercase()
            .orEmpty()
        return if (email.isEmpty()) "guest" else email
    }

    fun userKey(context: Context, baseKey: String): String {
        return "${baseKey}_${currentUserSuffix(context)}"
    }

    fun getStock(context: Context, productName: String): Int {
        return getPrefs(context).getInt(KEY_STOK + productName, 5)
    }

    fun setStock(context: Context, productName: String, stock: Int) {
        getPrefs(context).edit().putInt(KEY_STOK + productName, stock).apply()
    }

    fun resetAllStock(context: Context, allProductNames: List<String>) {
        val editor = getPrefs(context).edit()
        for (name in allProductNames) {
            editor.putInt(KEY_STOK + name, 5)
        }
        editor.apply()
    }

    fun getWishlist(context: Context): MutableSet<String> {
        val set = getPrefs(context).getStringSet(userKey(context, KEY_WISHLIST), mutableSetOf()) ?: mutableSetOf()
        return set.toMutableSet()
    }

    fun toggleWishlist(context: Context, productName: String): Boolean {
        val prefs = getPrefs(context)
        val set = getWishlist(context)
        val isAdded = if (set.contains(productName)) {
            set.remove(productName)
            false
        } else {
            set.add(productName)
            true
        }
        prefs.edit().putStringSet(userKey(context, KEY_WISHLIST), set).apply()
        return isAdded
    }

    fun isWishlisted(context: Context, productName: String): Boolean {
        return getWishlist(context).contains(productName)
    }

    fun getOrders(context: Context): MutableList<OrderModel> =
        bacaOrders(getPrefs(context).getString(userKey(context, KEY_ORDERS), null))

    private fun bacaOrders(json: String?): MutableList<OrderModel> {
        if (json.isNullOrBlank()) return mutableListOf()
        val type = object : TypeToken<MutableList<OrderModel>>() {}.type
        val orders: MutableList<OrderModel> = Gson().fromJson(json, type) ?: mutableListOf()
        // Data lama (dibuat sebelum ada paymentStatus) otomatis dianggap belum dibayar.
        orders.forEach { order ->
            if (order.paymentStatus.isNullOrBlank()) order.paymentStatus = OrderModel.PAYMENT_PENDING
        }
        return orders
    }

    // ==== Akses pesanan per akun (dipakai panel admin) ====

    private fun ordersKeyFor(email: String): String =
        "${KEY_ORDERS}_${email.trim().lowercase()}"

    fun getOrdersFor(context: Context, email: String): MutableList<OrderModel> =
        bacaOrders(getPrefs(context).getString(ordersKeyFor(email), null))

    fun updateOrdersFor(context: Context, email: String, orders: List<OrderModel>) {
        getPrefs(context).edit()
            .putString(ordersKeyFor(email), Gson().toJson(orders))
            .apply()
    }

    fun updateOrderFor(context: Context, email: String, updated: OrderModel) {
        val orders = getOrdersFor(context, email)
        val index = orders.indexOfFirst { it.orderId == updated.orderId }
        if (index >= 0) orders[index] = updated else orders.add(0, updated)
        updateOrdersFor(context, email, orders)
    }

    fun deleteOrderFor(context: Context, email: String, orderId: String) {
        val orders = getOrdersFor(context, email)
        orders.removeAll { it.orderId == orderId }
        updateOrdersFor(context, email, orders)
    }

    /** Hapus seluruh data milik satu akun (dipakai admin saat menghapus akun). */
    fun purgeUserData(context: Context, email: String) {
        val suffix = "_${email.trim().lowercase()}"
        val prefs = getPrefs(context)
        val editor = prefs.edit()
        prefs.all.keys.filter { it.endsWith(suffix) }.forEach { editor.remove(it) }
        editor.apply()
    }

    fun saveOrder(context: Context, order: OrderModel) {
        val orders = getOrders(context)
        orders.add(0, order)
        val json = Gson().toJson(orders)
        getPrefs(context).edit().putString(userKey(context, KEY_ORDERS), json).apply()
        ReminderScheduler.refresh(context)
    }

    fun updateOrders(context: Context, orders: List<OrderModel>) {
        val json = Gson().toJson(orders)
        getPrefs(context).edit().putString(userKey(context, KEY_ORDERS), json).apply()
        ReminderScheduler.refresh(context)
    }

    /** Simpan kembali satu order yang statusnya berubah (dipakai TrackOrder & BayarDenda). */
    fun updateOrder(context: Context, updated: OrderModel) {
        val orders = getOrders(context)
        val index = orders.indexOfFirst { it.orderId == updated.orderId }
        if (index >= 0) orders[index] = updated else orders.add(0, updated)
        updateOrders(context, orders)
    }

    /** Hapus seluruh riwayat order milik akun yang sedang aktif (dipakai Reset Data Demo). */
    fun clearOrders(context: Context) {
        getPrefs(context).edit().remove(userKey(context, KEY_ORDERS)).apply()
        ReminderScheduler.refresh(context)
    }

    /** Hapus pesanan & draft checkout SEMUA akun (dipakai Reset Data Demo). */
    fun resetAllUserData(context: Context): Int {
        val prefs = getPrefs(context)
        val editor = prefs.edit()
        var jumlah = 0
        prefs.all.keys.filter { key ->
            key == KEY_ORDERS || key.startsWith("${KEY_ORDERS}_") ||
                    key == KEY_CHECKOUT_DRAFT || key.startsWith("${KEY_CHECKOUT_DRAFT}_") ||
                    key == "cart_items" || key.startsWith("cart_items_") ||
                    key.startsWith("return_courier_")
        }.forEach { key ->
            editor.remove(key)
            jumlah++
        }
        editor.apply()
        ReminderScheduler.refresh(context)
        return jumlah
    }

    // ==== Draft halaman Checkout ====
    fun getCheckoutDraft(context: Context): CheckoutDraft? {
        val json = getPrefs(context).getString(userKey(context, KEY_CHECKOUT_DRAFT), null) ?: return null
        return runCatching { Gson().fromJson(json, CheckoutDraft::class.java) }.getOrNull()
    }

    fun saveCheckoutDraft(context: Context, draft: CheckoutDraft) {
        getPrefs(context).edit().putString(userKey(context, KEY_CHECKOUT_DRAFT), Gson().toJson(draft)).apply()
    }

    fun clearCheckoutDraft(context: Context) {
        getPrefs(context).edit().remove(userKey(context, KEY_CHECKOUT_DRAFT)).apply()
    }

    fun getProfileName(context: Context): String {
        val tersimpan = getPrefs(context).getString(userKey(context, KEY_PROFILE_NAME), null)
        val namaAkun = authPrefs(context).getString("user_name", null)
        // "Rian Pratama" adalah template lama -> dianggap belum diisi
        if (tersimpan != null && tersimpan != "Rian Pratama") return tersimpan
        return namaAkun ?: tersimpan ?: "Explorer"
    }

    fun getProfileEmail(context: Context): String {
        val tersimpan = getPrefs(context).getString(userKey(context, KEY_PROFILE_EMAIL), null)
        val emailAkun = authPrefs(context).getString("user_email", null)
        if (tersimpan != null && tersimpan != "rian.pratama@gmail.com") return tersimpan
        return emailAkun ?: tersimpan ?: "-"
    }

    fun getProfilePhone(context: Context): String {
        val tersimpan = getPrefs(context).getString(userKey(context, KEY_PROFILE_PHONE), null)
        val teleponAkun = authPrefs(context).getString("user_phone", null)
        if (tersimpan != null && tersimpan != "081234567890") return tersimpan
        return teleponAkun ?: tersimpan ?: ""
    }

    fun getProfileImage(context: Context): String? =
        getPrefs(context).getString(userKey(context, KEY_PROFILE_IMAGE), null)

    fun getProfileAddress(context: Context): String {
        return getPrefs(context).getString(userKey(context, KEY_PROFILE_ADDRESS), "") ?: ""
    }

    fun getProfileLat(context: Context): Double? = bacaKoordinat(userKey(context, KEY_PROFILE_LAT))

    fun getProfileLng(context: Context): Double? = bacaKoordinat(userKey(context, KEY_PROFILE_LNG))

    private fun bacaKoordinat(key: String): Double? {
        // Context tidak diperlukan di sini jika dipanggil via prefs, tapi kita pakai wrapper di atas
        return null
    }

    fun saveProfileAddress(context: Context, address: String, lat: Double? = null, lng: Double? = null) {
        val editor = getPrefs(context).edit().putString(userKey(context, KEY_PROFILE_ADDRESS), address)
        if (lat != null && lng != null) {
            editor.putFloat(userKey(context, KEY_PROFILE_LAT), lat.toFloat())
                .putFloat(userKey(context, KEY_PROFILE_LNG), lng.toFloat())
        }
        editor.apply()
    }

    fun getSavedCoord(context: Context, baseKey: String): Double? {
        val raw = getPrefs(context).all[userKey(context, baseKey)] ?: return null
        val nilai = when (raw) {
            is Float -> raw.toDouble()
            is Double -> raw
            is Number -> raw.toDouble()
            is String -> raw.toDoubleOrNull()
            else -> null
        } ?: return null
        return if (nilai != 0.0 && nilai.isFinite()) nilai else null
    }

    fun saveProfile(context: Context, name: String, email: String, phone: String, imageUri: String?) {
        getPrefs(context).edit()
            .putString(userKey(context, KEY_PROFILE_NAME), name)
            .putString(userKey(context, KEY_PROFILE_EMAIL), email)
            .putString(userKey(context, KEY_PROFILE_PHONE), phone)
            .putString(userKey(context, KEY_PROFILE_IMAGE), imageUri)
            .apply()
    }

    /** Switch notifikasi per akun. Jika akun belum pernah mengatur, pakai nilai lama (global), default aktif. */
    fun getNotifReminder(context: Context): Boolean {
        val prefs = getPrefs(context)
        val nilaiLama = prefs.getBoolean(KEY_NOTIF_REMINDER, true)
        return prefs.getBoolean(userKey(context, KEY_NOTIF_REMINDER), nilaiLama)
    }

    fun setNotifReminder(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(userKey(context, KEY_NOTIF_REMINDER), enabled).apply()
    }

    fun getLanguage(context: Context): String = getPrefs(context).getString(KEY_LANGUAGE, "Bahasa Indonesia") ?: "Bahasa Indonesia"
    fun setLanguage(context: Context, lang: String) {
        getPrefs(context).edit().putString(KEY_LANGUAGE, lang).apply()
    }

    // ==== Sesi login (file prefs sama dengan LoginActivity: "kemasdulu_auth") ====
    private const val AUTH_PREF_NAME = "kemasdulu_auth"
    private const val KEY_LOGGED_IN = "is_logged_in"

    private fun authPrefs(context: Context) =
        context.getSharedPreferences(AUTH_PREF_NAME, Context.MODE_PRIVATE)

    fun isLoggedIn(context: Context): Boolean =
        context.getSharedPreferences(AUTH_PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_LOGGED_IN, false)

    fun setLoggedIn(context: Context, loggedIn: Boolean) {
        context.getSharedPreferences(AUTH_PREF_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_LOGGED_IN, loggedIn).apply()
    }
}