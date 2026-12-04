package com.example.kemasdulu.models

data class CartItem(
    val nama: String,
    val hargaPerHari: Int,
    val gambar: Int,
    val tanggalSewa: String,
    val durasiHari: Int,
    var qty: Int = 1
)

object CartStorage {
    val items = mutableListOf<CartItem>()
}