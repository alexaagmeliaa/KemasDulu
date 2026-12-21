package com.example.kemasdulu

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.kemasdulu.models.Produk
import com.example.kemasdulu.utils.AppPreferences
import com.example.kemasdulu.utils.ImageStorage
import java.text.NumberFormat
import java.util.Locale

class ProdukAdapter(
    private var listProduk: List<Produk>,
    private val onWishlistChanged: (() -> Unit)? = null,
    private val onItemClick: (Produk) -> Unit
) : RecyclerView.Adapter<ProdukAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivGambar: ImageView = view.findViewById(R.id.imgProduct)
        val tvNama: TextView = view.findViewById(R.id.tvProductName)
        val tvHarga: TextView = view.findViewById(R.id.tvProductPrice)
        val tvStok: TextView = view.findViewById(R.id.tvProductStock)
        val btnFavorite: TextView = view.findViewById(R.id.btnFavorite)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_product, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = listProduk[position]
        val bitmap = ImageStorage.muatProduk(item.gambarUri, 512)
        if (bitmap != null) holder.ivGambar.setImageBitmap(bitmap) else holder.ivGambar.setImageResource(item.gambar)
        holder.tvNama.text = item.nama
        holder.tvHarga.text = holder.itemView.context.getString(R.string.per_hari, formatRupiah(item.harga))

        // Label stok: "Tersisa 1 lagi" (stok 1) / "Out of Stock" (stok 0)
        val context = holder.itemView.context
        val stok = AppPreferences.getStock(context, item.nama)
        when {
            stok <= 0 -> {
                holder.tvStok.text = context.getString(R.string.stok_habis)
                holder.tvStok.visibility = View.VISIBLE
            }
            stok == 1 -> {
                holder.tvStok.text = context.getString(R.string.stok_tersisa_1)
                holder.tvStok.visibility = View.VISIBLE
            }
            else -> holder.tvStok.visibility = View.GONE
        }

        // Favorit (tersimpan permanen di SharedPreferences)
        fun updateFav() {
            val aktif = AppPreferences.isWishlisted(context, item.nama)
            holder.btnFavorite.text = if (aktif) "♥" else "♡"
            holder.btnFavorite.setTextColor(if (aktif) Color.RED else Color.DKGRAY)
        }
        updateFav()
        holder.btnFavorite.setOnClickListener {
            AppPreferences.toggleWishlist(context, item.nama)
            updateFav()
            onWishlistChanged?.invoke()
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