package com.example.kemasdulu

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.kemasdulu.models.OrderModel
import com.example.kemasdulu.utils.AdminData
import com.example.kemasdulu.utils.Labels
import com.example.kemasdulu.utils.OrderLabels
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AdminOrderAdapter(
    private var items: List<AdminData.Entry>,
    private val onManage: (AdminData.Entry) -> Unit
) : RecyclerView.Adapter<AdminOrderAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val orderId: TextView = view.findViewById(R.id.tvAdminOrderId)
        val status: TextView = view.findViewById(R.id.tvAdminOrderStatus)
        val owner: TextView = view.findViewById(R.id.tvAdminOrderOwner)
        val date: TextView = view.findViewById(R.id.tvAdminOrderDate)
        val summary: TextView = view.findViewById(R.id.tvAdminOrderSummary)
        val total: TextView = view.findViewById(R.id.tvAdminOrderTotal)
        val payment: TextView = view.findViewById(R.id.tvAdminOrderPayment)
        val btnManage: Button = view.findViewById(R.id.btnAdminManageOrder)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_admin_order, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val entry = items[position]
        val order = entry.order
        val context = holder.itemView.context

        holder.orderId.text = order.orderId
        holder.status.text = OrderLabels.status(context, order.status)
        holder.status.setTextColor(
            ContextCompat.getColor(
                context,
                when (order.status) {
                    OrderModel.STATUS_COMPLETED -> R.color.green
                    OrderModel.STATUS_CANCELLED -> R.color.gray
                    else -> R.color.orange
                }
            )
        )
        holder.owner.text = context.getString(R.string.admin_order_owner, entry.ownerEmail)
        holder.date.text = SimpleDateFormat("d MMM yyyy, HH:mm", Labels.locale(context))
            .format(Date(order.orderTimeMillis))

        val jumlahItem = order.items.sumOf { it.qty }
        val ringkasan = order.items.firstOrNull()?.let { "${it.nama} (${it.qty}x)" }
            ?: context.getString(R.string.x_order_fallback)
        holder.summary.text = "$ringkasan • ${context.getString(R.string.admin_order_items, jumlahItem)}"

        holder.total.text = context.getString(R.string.label_total, formatRupiah(order.totalAmount))
        holder.payment.text = OrderLabels.payment(context, order.paymentStatus)
        holder.payment.setTextColor(
            ContextCompat.getColor(
                context,
                when (order.paymentStatus) {
                    OrderModel.PAYMENT_PAID -> R.color.green
                    OrderModel.PAYMENT_CANCELLED -> R.color.gray
                    else -> R.color.orange
                }
            )
        )

        holder.btnManage.setOnClickListener { onManage(entry) }
        holder.itemView.setOnClickListener { onManage(entry) }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<AdminData.Entry>) {
        items = newItems
        notifyDataSetChanged()
    }

    private fun formatRupiah(angka: Int): String {
        val format = NumberFormat.getNumberInstance(Locale("in", "ID"))
        return "Rp ${format.format(angka)}"
    }
}
