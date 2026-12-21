package com.example.kemasdulu

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.kemasdulu.utils.Voucher
import java.text.NumberFormat
import java.util.Locale

class AdminVoucherAdapter(
    private var items: List<Voucher>,
    private val onClick: (Voucher) -> Unit
) : RecyclerView.Adapter<AdminVoucherAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val code: TextView = view.findViewById(R.id.tvVoucherCode)
        val status: TextView = view.findViewById(R.id.tvVoucherStatus)
        val value: TextView = view.findViewById(R.id.tvVoucherValue)
        val min: TextView = view.findViewById(R.id.tvVoucherMin)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_admin_voucher, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val voucher = items[position]
        val context = holder.itemView.context

        holder.code.text = voucher.code
        holder.status.text = context.getString(
            if (voucher.aktif) R.string.admin_voucher_active else R.string.admin_voucher_inactive
        )
        holder.status.setBackgroundResource(
            if (voucher.aktif) R.drawable.bg_role_badge else R.drawable.bg_chip_off
        )
        holder.status.setTextColor(
            context.getColor(if (voucher.aktif) R.color.white else R.color.green_dark)
        )

        holder.value.text = if (voucher.tipe == Voucher.TIPE_PERSEN) {
            context.getString(R.string.admin_voucher_percent_value, voucher.nilai)
        } else {
            context.getString(R.string.admin_voucher_nominal_value, formatRupiah(voucher.nilai))
        }
        holder.min.text = context.getString(
            R.string.admin_voucher_min_label,
            formatRupiah(voucher.minBelanja)
        )

        holder.itemView.setOnClickListener { onClick(voucher) }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<Voucher>) {
        items = newItems
        notifyDataSetChanged()
    }

    private fun formatRupiah(angka: Int): String {
        val format = NumberFormat.getNumberInstance(Locale("in", "ID"))
        return "Rp ${format.format(angka)}"
    }
}
