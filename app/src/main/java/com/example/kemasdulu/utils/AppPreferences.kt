package com.example.kemasdulu.utils

import android.content.Context
import android.content.SharedPreferences
import com.example.kemasdulu.models.CheckoutDraft
import com.example.kemasdulu.models.OrderModel
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

object AppPreferences {
    private const val PREF_NAME = "KemasDuluPrefs"
    private const val KEY_STOK = "stock_map_"
    private const val KEY_WISHLIST = "wishlist_set"
    private const val KEY_ORDERS = "orders_list"
    private const val KEY_PROFILE_NAME = "profile_name"
    private const val KEY_PROFILE_EMAIL = "profile_email"
    private const val KEY_PROFILE_PHONE = "profile_phone"
    private const val KEY_PROFILE_IMAGE = "profile_image"
    private const val KEY_NOTIF_REMINDER = "notif_reminder"
    private const val KEY_LANGUAGE = "app_language"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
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
        val set = getPrefs(context).getStringSet(KEY_WISHLIST, mutableSetOf()) ?: mutableSetOf()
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
        prefs.edit().putStringSet(KEY_WISHLIST, set).apply()
        return isAdded
    }

    fun isWishlisted(context: Context, productName: String): Boolean {
        return getWishlist(context).contains(productName)
    }

    fun getOrders(context: Context): MutableList<OrderModel> {
        val json = getPrefs(context).getString(KEY_ORDERS, null) ?: return mutableListOf()
        val type = object : TypeToken<MutableList<OrderModel>>() {}.type
        val orders: MutableList<OrderModel> = Gson().fromJson(json, type) ?: mutableListOf()
        // Data lama (dibuat sebelum ada paymentStatus) otomatis dianggap belum dibayar.
        orders.forEach { order ->
            if (order.paymentStatus.isNullOrBlank()) order.paymentStatus = OrderModel.PAYMENT_PENDING
        }
        return orders
    }

    fun saveOrder(context: Context, order: OrderModel) {
        val orders = getOrders(context)
        orders.add(0, order)
        val json = Gson().toJson(orders)
        getPrefs(context).edit().putString(KEY_ORDERS, json).apply()
    }

    fun updateOrders(context: Context, orders: List<OrderModel>) {
        val json = Gson().toJson(orders)
        getPrefs(context).edit().putString(KEY_ORDERS, json).apply()
    }

    /** Simpan kembali satu order yang statusnya berubah (dipakai TrackOrder & BayarDenda). */
    fun updateOrder(context: Context, updated: OrderModel) {
        val orders = getOrders(context)
        val index = orders.indexOfFirst { it.orderId == updated.orderId }
        if (index >= 0) orders[index] = updated else orders.add(0, updated)
        updateOrders(context, orders)
    }

    // ==== Draft halaman Checkout ====
    private const val KEY_CHECKOUT_DRAFT = "checkout_draft"

    fun getCheckoutDraft(context: Context): CheckoutDraft? {
        val json = getPrefs(context).getString(KEY_CHECKOUT_DRAFT, null) ?: return null
        return runCatching { Gson().fromJson(json, CheckoutDraft::class.java) }.getOrNull()
    }

    fun saveCheckoutDraft(context: Context, draft: CheckoutDraft) {
        getPrefs(context).edit().putString(KEY_CHECKOUT_DRAFT, Gson().toJson(draft)).apply()
    }

    fun clearCheckoutDraft(context: Context) {
        getPrefs(context).edit().remove(KEY_CHECKOUT_DRAFT).apply()
    }

    fun getProfileName(context: Context): String {
        val tersimpan = getPrefs(context).getString(KEY_PROFILE_NAME, null)
        val namaAkun = authPrefs(context).getString("user_name", null)
        // "Rian Pratama" adalah template lama -> dianggap belum diisi
        if (tersimpan != null && tersimpan != "Rian Pratama") return tersimpan
        return namaAkun ?: tersimpan ?: "Explorer"
    }

    fun getProfileEmail(context: Context): String {
        val tersimpan = getPrefs(context).getString(KEY_PROFILE_EMAIL, null)
        val emailAkun = authPrefs(context).getString("user_email", null)
        if (tersimpan != null && tersimpan != "rian.pratama@gmail.com") return tersimpan
        return emailAkun ?: tersimpan ?: "-"
    }

    fun getProfilePhone(context: Context): String {
        val tersimpan = getPrefs(context).getString(KEY_PROFILE_PHONE, null)
        val teleponAkun = authPrefs(context).getString("user_phone", null)
        if (tersimpan != null && tersimpan != "081234567890") return tersimpan
        return teleponAkun ?: tersimpan ?: ""
    }

    fun getProfileImage(context: Context): String? = getPrefs(context).getString(KEY_PROFILE_IMAGE, null)

    fun saveProfile(context: Context, name: String, email: String, phone: String, imageUri: String?) {
        getPrefs(context).edit()
            .putString(KEY_PROFILE_NAME, name)
            .putString(KEY_PROFILE_EMAIL, email)
            .putString(KEY_PROFILE_PHONE, phone)
            .putString(KEY_PROFILE_IMAGE, imageUri)
            .apply()
    }

    fun getNotifReminder(context: Context): Boolean = getPrefs(context).getBoolean(KEY_NOTIF_REMINDER, true)
    fun setNotifReminder(context: Context, enabled: Boolean) = getPrefs(context).edit().putBoolean(KEY_NOTIF_REMINDER, enabled).apply()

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
