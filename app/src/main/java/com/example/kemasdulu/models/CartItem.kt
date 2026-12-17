package com.example.kemasdulu.models

import java.io.Serializable

data class CartItem(
    val nama: String,
    val hargaPerHari: Int,
    val gambar: Int,
    var tanggalSewa: String,
    var durasiHari: Int,
    var tanggalMulaiMillis: Long,
    var qty: Int = 1,
    var isSelected: Boolean = true
) : Serializable

object CartStorage {
    val items = mutableListOf<CartItem>()

    val selectedItems: List<CartItem>
        get() = items.filter { it.isSelected }

    fun removeSelected() {
        items.removeAll { it.isSelected }
    }
}