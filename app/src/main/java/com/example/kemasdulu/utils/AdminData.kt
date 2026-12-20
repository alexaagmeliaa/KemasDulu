package com.example.kemasdulu.utils

import android.content.Context
import com.example.kemasdulu.models.CartItem
import com.example.kemasdulu.models.OrderModel

/**
 * Helper khusus panel admin untuk membaca pesanan dari SEMUA akun
 * (biasanya pesanan disimpan per akun di SharedPreferences).
 */
object AdminData {

    data class Entry(val ownerEmail: String, val order: OrderModel)

    fun allOrders(context: Context): List<Entry> {
        val hasil = mutableListOf<Entry>()
        for (akun in AccountStore.getAll(context)) {
            AppPreferences.getOrdersFor(context, akun.email).forEach { order ->
                hasil.add(Entry(akun.email, order))
            }
        }
        return hasil.sortedByDescending { it.order.orderTimeMillis }
    }

    fun updateOrder(context: Context, entry: Entry, updated: OrderModel) {
        AppPreferences.updateOrderFor(context, entry.ownerEmail, updated)
    }

    fun deleteOrder(context: Context, entry: Entry) {
        AppPreferences.deleteOrderFor(context, entry.ownerEmail, entry.order.orderId)
    }

    fun isFinal(status: String): Boolean =
        status == OrderModel.STATUS_COMPLETED || status == OrderModel.STATUS_CANCELLED

    /**
     * Samakan stok saat admin mengubah status pesanan:
     * - status akhir (Selesai/Batal) -> stok kembali
     * - dari status akhir ke status aktif -> stok dikurangi lagi
     */
    fun applyStatusStock(
        context: Context,
        oldStatus: String,
        newStatus: String,
        items: List<CartItem>
    ) {
        if (oldStatus == newStatus) return
        val lamaFinal = isFinal(oldStatus)
        val baruFinal = isFinal(newStatus)
        when {
            !lamaFinal && baruFinal -> items.forEach { item ->
                val stok = AppPreferences.getStock(context, item.nama)
                AppPreferences.setStock(
                    context,
                    item.nama,
                    (stok + item.qty).coerceAtMost(AppPreferences.MAX_STOK)
                )
            }
            lamaFinal && !baruFinal -> items.forEach { item ->
                val stok = AppPreferences.getStock(context, item.nama)
                AppPreferences.setStock(
                    context,
                    item.nama,
                    (stok - item.qty).coerceAtLeast(0)
                )
            }
        }
    }
}
