package com.example.kemasdulu

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.kemasdulu.models.Produk
import com.example.kemasdulu.utils.ImageStorage
import com.example.kemasdulu.utils.Labels
import com.example.kemasdulu.utils.ProductStore
import java.text.NumberFormat
import java.util.Locale

class AdminProductAdapter(
    private var items: List<Produk>,
    private val onClick: (Produk) -> Unit
) : RecyclerView.Adapter<AdminProductAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val image: ImageView = view.findViewById(R.id.ivAdminProductImage)
        val name: TextView = view.findViewById(R.id.tvAdminProductName)
        val badge: TextView = view.findViewById(R.id.tvAdminProductBadge)
        val meta: TextView = view.findViewById(R.id.tvAdminProductMeta)
        val price: TextView = view.findViewById(R.id.tvAdminProductPrice)
        val stock: TextView = view.findViewById(R.id.tvAdminProductStock)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_admin_product, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val context = holder.itemView.context

        val bitmap = ImageStorage.muatProduk(item.gambarUri, 256)
        if (bitmap != null) holder.image.setImageBitmap(bitmap) else holder.image.setImageResource(item.gambar)
        holder.name.text = item.nama
        holder.meta.text = "${Labels.kategori(context, item.kategori)} • ${Labels.jenis(context, item.jenis)}"
        holder.price.text = context.getString(R.string.per_hari, formatRupiah(item.harga))
        holder.stock.text = context.getString(
            R.string.admin_product_stock_label,
            ProductStore.getStock(context, item.nama)
        )

        when {
            ProductStore.isHidden(context, item.nama) -> {
                holder.badge.visibility = View.VISIBLE
                holder.badge.text = context.getString(R.string.admin_product_hidden)
            }
            ProductStore.isCustom(context, item.nama) -> {
                holder.badge.visibility = View.VISIBLE
                holder.badge.text = context.getString(R.string.admin_product_custom)
            }
            else -> holder.badge.visibility = View.GONE
        }

        holder.itemView.setOnClickListener { onClick(item) }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<Produk>) {
        items = newItems
        notifyDataSetChanged()
    }

    private fun formatRupiah(angka: Int): String {
        val format = NumberFormat.getNumberInstance(Locale("in", "ID"))
        return "Rp ${format.format(angka)}"
    }
}
