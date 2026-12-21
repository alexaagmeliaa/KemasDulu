package com.example.kemasdulu

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.kemasdulu.utils.AppPreferences
import com.example.kemasdulu.utils.ProductStore

class WishlistActivity : BaseActivity() {

    private lateinit var adapter: ProdukAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!requireLogin()) return
        setContentView(R.layout.activity_product_list)

        findViewById<TextView>(R.id.tvTitle).text = getString(R.string.wishlist_title)
        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<View>(R.id.etSearch).visibility = View.GONE

        loadWishlist()
    }

    private fun loadWishlist() {
        val wishlistNames = AppPreferences.getWishlist(this)
        val wishlistProduk = ProductStore.getVisible(this).filter { wishlistNames.contains(it.nama) }

        val rvProducts = findViewById<RecyclerView>(R.id.rvProducts)
        val tvEmpty = findViewById<TextView>(R.id.tvEmptyWishlist)

        if (wishlistProduk.isEmpty()) {
            tvEmpty.visibility = View.VISIBLE
            rvProducts.visibility = View.GONE
            return
        }
        tvEmpty.visibility = View.GONE
        rvProducts.visibility = View.VISIBLE

        rvProducts.layoutManager = GridLayoutManager(this, 2)
        adapter = ProdukAdapter(
            listProduk = wishlistProduk,
            onItemClick = { produkDipilih ->
                val intent = Intent(this, ProductDetailActivity::class.java).apply {
                    putExtra("EXTRA_NAMA", produkDipilih.nama)
                    putExtra("EXTRA_HARGA", produkDipilih.harga)
                    putExtra("EXTRA_DESKRIPSI", produkDipilih.deskripsi)
                    putExtra("EXTRA_KATEGORI", produkDipilih.kategori)
                    putExtra("EXTRA_JENIS", produkDipilih.jenis)
                    putExtra("EXTRA_GAMBAR", produkDipilih.gambar)
                    putExtra("EXTRA_GAMBAR_URI", produkDipilih.gambarUri)
                }
                startActivity(intent)
            },
            onWishlistChanged = { loadWishlist() }
        )
        rvProducts.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        loadWishlist()
    }
}