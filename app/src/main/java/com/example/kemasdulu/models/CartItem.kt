package com.example.kemasdulu.models

data class CartItem(
    val nama: String,
    val hargaPerHari: Int,
    val gambar: Int,
    var tanggalSewa: String,
    var durasiHari: Int,
    var tanggalMulaiMillis: Long,
    var qty: Int = 1
)

object CartStorage {
    val items = mutableListOf<CartItem>()
}