package com.example.kemasdulu

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.kemasdulu.models.CartItem
import com.google.android.material.datepicker.MaterialDatePicker
import java.text.NumberFormat
import java.util.Locale

class CartAdapter(
    private val items: MutableList<CartItem>,
    private val onAturUlangTanggal: (Int) -> Unit,
    private val onChanged: () -> Unit
) : RecyclerView.Adapter<CartAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivGambar: ImageView = view.findViewById(R.id.ivCartGambar)
        val tvNama: TextView = view.findViewById(R.id.tvCartNama)
        val tvDurasi: TextView = view.findViewById(R.id.tvCartDurasi)
        val tvWarning: TextView = view.findViewById(R.id.tvCartWarning)
        val tvHarga: TextView = view.findViewById(R.id.tvCartHarga)
        val tvQty: TextView = view.findViewById(R.id.tvQty)
        val btnMinus: TextView = view.findViewById(R.id.btnMinus)
        val btnPlus: TextView = view.findViewById(R.id.btnPlus)
        val btnDelete: TextView = view.findViewById(R.id.btnDelete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_cart, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val subtotal = item.hargaPerHari * item.durasiHari * item.qty
        val todayUtc = MaterialDatePicker.todayInUtcMilliseconds()

        holder.ivGambar.setImageResource(item.gambar)
        holder.tvNama.text = item.nama
        holder.tvHarga.text = formatRupiah(subtotal)
        holder.tvQty.text = item.qty.toString()

        if (item.tanggalMulaiMillis < todayUtc) {
            holder.tvDurasi.visibility = View.GONE
            holder.tvWarning.visibility = View.VISIBLE
            holder.tvWarning.text = "Atur ulang tanggal"
            holder.tvWarning.setOnClickListener {
                val pos = holder.adapterPosition
                if (pos != RecyclerView.NO_POSITION) onAturUlangTanggal(pos)
            }
        } else {
            holder.tvDurasi.visibility = View.VISIBLE
            holder.tvDurasi.text = "${item.durasiHari} hari (${item.tanggalSewa})"
            holder.tvWarning.visibility = View.GONE
        }

        holder.btnPlus.setOnClickListener {
            item.qty++
            notifyItemChanged(holder.adapterPosition)
            onChanged()
        }

        holder.btnMinus.setOnClickListener {
            val pos = holder.adapterPosition
            if (item.qty > 1) {
                item.qty--
                notifyItemChanged(pos)
            } else {
                items.removeAt(pos)
                notifyItemRemoved(pos)
            }
            onChanged()
        }

        holder.btnDelete.setOnClickListener {
            val pos = holder.adapterPosition
            if (pos != RecyclerView.NO_POSITION) {
                items.removeAt(pos)
                notifyItemRemoved(pos)
                onChanged()
            }
        }
    }

    override fun getItemCount(): Int = items.size

    private fun formatRupiah(angka: Int): String {
        val format = NumberFormat.getNumberInstance(Locale("in", "ID"))
        return "Rp ${format.format(angka)}"
    }
}