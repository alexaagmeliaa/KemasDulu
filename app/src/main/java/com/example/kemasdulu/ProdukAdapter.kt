package com.example.kemasdulu

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.kemasdulu.models.Produk
import java.text.NumberFormat
import java.util.Locale

class ProdukAdapter(
    private var listProduk: List<Produk>,
    private val onItemClick: (Produk) -> Unit
) : RecyclerView.Adapter<ProdukAdapter.ViewHolder>() {

    private val favorites = mutableSetOf<String>()

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivGambar: ImageView = view.findViewById(R.id.imgProduct)
        val tvNama: TextView = view.findViewById(R.id.tvProductName)
        val tvHarga: TextView = view.findViewById(R.id.tvProductPrice)
        val btnFavorite: TextView = view.findViewById(R.id.btnFavorite)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_product, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = listProduk[position]
        holder.ivGambar.setImageResource(item.gambar)
        holder.tvNama.text = item.nama
        holder.tvHarga.text = "${formatRupiah(item.harga)}/hari"

        // Favorit
        fun updateFav() {
            val aktif = favorites.contains(item.nama)
            holder.btnFavorite.text = if (aktif) "♥" else "♡"
            holder.btnFavorite.setTextColor(if (aktif) Color.RED else Color.DKGRAY)
        }
        updateFav()
        holder.btnFavorite.setOnClickListener {
            if (favorites.contains(item.nama)) favorites.remove(item.nama) else favorites.add(item.nama)
            updateFav()
        }

        // Klik kartu produk -> kirim ke ProductDetailActivity
        holder.itemView.setOnClickListener {
            onItemClick(item)
        }
    }

    override fun getItemCount(): Int = listProduk.size

    fun updateData(newList: List<Produk>) {
        listProduk = newList
        notifyDataSetChanged()
    }

    private fun formatRupiah(angka: Int): String {
        val format = NumberFormat.getNumberInstance(Locale("in", "ID"))
        return "Rp ${format.format(angka)}"
    }
}