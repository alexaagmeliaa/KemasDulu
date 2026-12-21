package com.example.kemasdulu.models

/** Satu alamat di buku alamat akun (Rumah, Kantor, dll). */
data class AddressModel(
    val id: String = "",
    val label: String = "",
    val recipient: String = "",
    val phone: String = "",
    val fullAddress: String = "",
    val city: String = "",
    val postalCode: String = "",
    val lat: Double? = null,
    val lng: Double? = null,
    val isDefault: Boolean = false
)
