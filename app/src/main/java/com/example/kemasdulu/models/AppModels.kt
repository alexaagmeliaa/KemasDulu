package com.example.kemasdulu.models

import java.io.Serializable

data class OrderModel(
    val orderId: String,
    val items: List<CartItem>,
    val totalAmount: Int,
    val fulfillmentType: String,
    val addressOrStore: String,
    val paymentMethod: String,
    val identityType: String,
    val identityImageUri: String?,
    var status: String,
    val orderTimeMillis: Long,
    val rentalDays: Int,
    var isLate: Boolean = false,
    var fineAmount: Int = 0,
    var paymentStatus: String = PAYMENT_PENDING,
    /** Path gambar bukti transfer yang sudah DIKIRIM pembeli (terlihat oleh admin). */
    var paymentProofUri: String? = null,
    /** Path bukti yang baru diunggah tetapi belum dikirim; tidak terlihat oleh admin. */
    var pendingPaymentProofUri: String? = null,
    /** Voucher yang dipakai saat checkout (opsional). */
    var voucherCode: String? = null,
    var discountAmount: Int = 0
) : Serializable {
    companion object {
        // Status pesanan
        const val STATUS_PREPARING = "Sedang Dipersiapkan"
        const val STATUS_READY = "Siap Diambil"
        const val STATUS_ONGOING = "Sedang Berlangsung"
        const val STATUS_COMPLETED = "Completed"
        const val STATUS_CANCELLED = "Cancelled"

        // Status pembayaran
        const val PAYMENT_PENDING = "Pending"
        const val PAYMENT_PAID = "Paid"
        const val PAYMENT_CANCELLED = "Cancelled"
    }
}

/**
 * Draft halaman Checkout agar pilihan pengguna (termasuk foto identitas)
 * tetap tersedia saat Activity dibuat ulang / aplikasi dibuka kembali.
 */
data class CheckoutDraft(
    var identityPath: String? = null,
    var identityName: String? = null,
    var fulfillmentType: String = "Pickup at Store",
    var deliveryCourier: String = "GoSend",
    var deliveryAddress: String = "",
    var paymentMethod: String = "GoPay",
    var pendingOrderId: String? = null
)

data class UserProfile(
    val name: String,
    val email: String,
    val phone: String,
    val profileImageUri: String?
)
