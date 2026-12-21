package com.example.kemasdulu

import com.example.kemasdulu.utils.Labels
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.example.kemasdulu.models.CartItem
import com.example.kemasdulu.utils.AppPreferences
import com.example.kemasdulu.utils.ImageStorage
import com.google.android.material.datepicker.MaterialDatePicker
import java.text.NumberFormat
import java.util.Locale

class CartAdapter(
    private val items: MutableList<CartItem>,
    private val onAturUlangTanggal: (Int) -> Unit,
    private val onChanged: () -> Unit
) : RecyclerView.Adapter<CartAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val cbItem: CheckBox = view.findViewById(R.id.cbCartItem)
        val ivGambar: ImageView = view.findViewById(R.id.ivCartGambar)
        val tvNama: TextView = view.findViewById(R.id.tvCartNama)
        val tvDurasi: TextView = view.findViewById(R.id.tvCartDurasi)
        val tvWarning: TextView = view.findViewById(R.id.tvCartWarning)
        val tvStock: TextView = view.findViewById(R.id.tvCartStock)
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

        holder.cbItem.setOnCheckedChangeListener(null)
        holder.cbItem.isChecked = item.isSelected
        holder.cbItem.setOnCheckedChangeListener { _, isChecked ->
            item.isSelected = isChecked
            onChanged()
        }

        val gambarProduk = ImageStorage.muatProduk(item.gambarUri, 256)
        if (gambarProduk != null) holder.ivGambar.setImageBitmap(gambarProduk) else holder.ivGambar.setImageResource(item.gambar)
        holder.tvNama.text = item.nama
        holder.tvHarga.text = formatRupiah(subtotal)
        holder.tvQty.text = item.qty.toString()

        val context = holder.itemView.context
        val stok = AppPreferences.getStock(context, item.nama)
        when {
            stok <= 0 -> {
                holder.tvStock.text = context.getString(R.string.stok_habis)
                holder.tvStock.visibility = View.VISIBLE
            }
            stok == 1 -> {
                holder.tvStock.text = context.getString(R.string.stok_tersisa_1)
                holder.tvStock.visibility = View.VISIBLE
            }
            else -> holder.tvStock.visibility = View.GONE
        }

        if (item.tanggalMulaiMillis < todayUtc) {
            holder.tvDurasi.visibility = View.GONE
            holder.tvWarning.visibility = View.VISIBLE
            holder.tvWarning.text = context.getString(R.string.atur_ulang)
            holder.tvWarning.setOnClickListener {
                val pos = holder.adapterPosition
                if (pos != RecyclerView.NO_POSITION) onAturUlangTanggal(pos)
            }
        } else {
            holder.tvDurasi.visibility = View.VISIBLE
            holder.tvDurasi.text = context.getString(R.string.hari_paren, item.durasiHari, Labels.tanggalSewa(context, item))
            holder.tvWarning.visibility = View.GONE
        }

        holder.btnPlus.setOnClickListener {
            val stokTersedia = AppPreferences.getStock(holder.itemView.context, item.nama)
            if (item.qty >= stokTersedia) {
                Toast.makeText(
                    holder.itemView.context,
                    holder.itemView.context.getString(R.string.t_stok_kurang, stokTersedia),
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                item.qty++
                notifyItemChanged(holder.adapterPosition)
                onChanged()
            }
        }

        holder.btnMinus.setOnClickListener {
            val pos = holder.adapterPosition
            if (pos == RecyclerView.NO_POSITION) return@setOnClickListener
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