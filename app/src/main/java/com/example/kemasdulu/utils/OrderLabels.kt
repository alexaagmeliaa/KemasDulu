package com.example.kemasdulu.utils

import android.content.Context
import com.example.kemasdulu.R
import com.example.kemasdulu.models.OrderModel

/** Label status pesanan & pembayaran yang mengikuti bahasa aplikasi. */
object OrderLabels {

    fun status(context: Context, status: String): String = context.getString(
        when (status) {
            OrderModel.STATUS_PREPARING -> R.string.status_preparing
            OrderModel.STATUS_READY -> R.string.status_ready
            OrderModel.STATUS_ONGOING -> R.string.status_ongoing
            OrderModel.STATUS_COMPLETED -> R.string.status_completed
            OrderModel.STATUS_CANCELLED -> R.string.status_cancelled
            else -> R.string.status_unknown
        }
    )

    fun payment(context: Context, status: String?): String = context.getString(
        when (status) {
            OrderModel.PAYMENT_PAID -> R.string.payment_paid
            OrderModel.PAYMENT_CANCELLED -> R.string.payment_cancelled
            else -> R.string.payment_pending
        }
    )

    /** Untuk pesanan yang sudah mengirim bukti bayar, status Pending menjadi "menunggu persetujuan admin". */
    fun payment(context: Context, order: OrderModel): String =
        if (order.paymentStatus == OrderModel.PAYMENT_PENDING &&
            !order.paymentProofUri.isNullOrBlank()
        ) {
            context.getString(R.string.payment_waiting_admin)
        } else {
            payment(context, order.paymentStatus)
        }
}
