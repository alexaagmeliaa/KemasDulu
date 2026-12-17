package com.example.kemasdulu

import com.example.kemasdulu.utils.Labels
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.kemasdulu.models.OrderModel
import com.example.kemasdulu.utils.OrderLabels
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class OrdersAdapter(
    private val orders: List<OrderModel>,
    private val onTrackClick: (OrderModel) -> Unit
) : RecyclerView.Adapter<OrdersAdapter.OrderViewHolder>() {

    class OrderViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvOrderId: TextView = view.findViewById(R.id.tvItemOrderId)
        val tvStatus: TextView = view.findViewById(R.id.tvItemOrderStatus)
        val tvDate: TextView = view.findViewById(R.id.tvItemOrderDate)
        val tvSummary: TextView = view.findViewById(R.id.tvItemOrderSummary)
        val tvPayment: TextView = view.findViewById(R.id.tvItemOrderPayment)
        val tvTotal: TextView = view.findViewById(R.id.tvItemOrderTotal)
        val btnAction: Button = view.findViewById(R.id.btnViewDetailsOrTrack)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_order, parent, false)
        return OrderViewHolder(view)
    }

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        val order = orders[position]
        val context = holder.itemView.context

        holder.tvOrderId.text = order.orderId
        holder.tvStatus.text = OrderLabels.status(context, order.status)
        holder.tvStatus.setTextColor(ContextCompat.getColor(context, warnaStatus(order.status)))

        holder.tvDate.text = SimpleDateFormat("d MMM yyyy, HH:mm", Labels.locale(context))
            .format(Date(order.orderTimeMillis))

        val jumlahItem = order.items.sumOf { it.qty }
        val ringkasan = if (order.items.isNotEmpty()) {
            val utama = "${order.items[0].nama} (${order.items[0].qty}x)"
            if (order.items.size > 1) {
                "$utama + ${context.getString(R.string.item_lain, order.items.size - 1)}"
            } else {
                utama
            }
        } else {
            context.getString(R.string.x_order_fallback)
        }
        holder.tvSummary.text = "$ringkasan • ${context.getString(R.string.satuan_item, jumlahItem)}"

        holder.tvPayment.text = context.getString(
            R.string.label_pembayaran,
            OrderLabels.payment(context, order.paymentStatus)
        )
        holder.tvPayment.setTextColor(
            ContextCompat.getColor(
                context,
                when (order.paymentStatus) {
                    OrderModel.PAYMENT_PAID -> R.color.green
                    OrderModel.PAYMENT_CANCELLED -> R.color.gray
                    else -> R.color.orange
                }
            )
        )

        holder.tvTotal.text = context.getString(R.string.label_total, formatRupiah(order.totalAmount))
        holder.btnAction.text = context.getString(
            if (order.status == OrderModel.STATUS_COMPLETED || order.status == OrderModel.STATUS_CANCELLED) {
                R.string.btn_lihat_detail
            } else {
                R.string.btn_track_order
            }
        )
        holder.btnAction.setOnClickListener { onTrackClick(order) }
    }

    private fun warnaStatus(status: String): Int = when (status) {
        OrderModel.STATUS_COMPLETED -> R.color.green
        OrderModel.STATUS_CANCELLED -> R.color.gray
        else -> R.color.orange
    }

    override fun getItemCount(): Int = orders.size

    private fun formatRupiah(angka: Int): String {
        val format = NumberFormat.getNumberInstance(Locale("in", "ID"))
        return "Rp ${format.format(angka)}"
    }
}