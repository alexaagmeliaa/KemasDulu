package com.example.kemasdulu.models

data class Produk(
    val nama: String,
    val harga: Int,
    val deskripsi: String,
    val kategori: String,
    val jenis: String,
    val gambar: Int,
    val stokAwal: Int = 5,
    /** Path gambar milik admin (opsional). Jika null, pakai [gambar]. */
    val gambarUri: String? = null
)
