package com.example.kemasdulu

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.ImageView
import android.widget.ViewFlipper
import com.example.kemasdulu.utils.BannerStore
import com.example.kemasdulu.utils.ImageStorage

class HomeActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        // 1. Search Bar -> langsung cari ke ProductListActivity
        val etSearch = findViewById<EditText>(R.id.etSearch)
        etSearch.setOnEditorActionListener { _, actionId, event ->
            val isSearch = actionId == EditorInfo.IME_ACTION_SEARCH ||
                    actionId == EditorInfo.IME_ACTION_DONE ||
                    (event != null && event.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)

            if (isSearch) {
                val query = etSearch.text.toString().trim()
                if (query.isNotEmpty()) {
                    val intent = Intent(this, ProductListActivity::class.java).apply {
                        putExtra("EXTRA_KATEGORI", "All")
                        putExtra("EXTRA_SEARCH", query)
                    }
                    startActivity(intent)
                }
                true
            } else {
                false
            }
        }

        // 2. Klik "See all →" atau "Rent Now →" -> buka halaman CategoriesActivity
        findViewById<View>(R.id.tvSeeAll).setOnClickListener {
            startActivity(Intent(this, CategoriesActivity::class.java))
        }
        findViewById<View>(R.id.btnRentNow).setOnClickListener {
            startActivity(Intent(this, CategoriesActivity::class.java))
        }

        // 3. Klik langsung grid kategori -> langsung ke ProductListActivity sesuai kategori
        val gridKategori = mapOf(
            R.id.catTents to "Tents",
            R.id.catBackpacks to "Backpacks",
            R.id.catSleeping to "Sleeping Gear",
            R.id.catCooking to "Cooking Gear",
            R.id.catHiking to "Hiking Gear",
            R.id.catAccessories to "Accessories"
        )

        gridKategori.forEach { (viewId, namaKategori) ->
            findViewById<View>(viewId).setOnClickListener {
                val intent = Intent(this, ProductListActivity::class.java).apply {
                    putExtra("EXTRA_KATEGORI", namaKategori)
                }
                startActivity(intent)
            }
        }

        // 4. Bottom Navigation bar setup
        setupBottomNav(TAB_HOME)

        // Ikon hati di pojok kanan atas -> halaman Wishlist
        findViewById<View>(R.id.btnWishlist).setOnClickListener {
            startActivity(Intent(this, WishlistActivity::class.java))
        }

        terapkanBanner()
    }

    /** Terapkan pengaturan banner dari Panel Admin (tampil/tidak & gambar kustom). */
    private fun terapkanBanner() {
        val flipper = findViewById<ViewFlipper>(R.id.bannerFlipper)
        val container = findViewById<View>(R.id.bannerContainer)
        var jumlahTampil = 0

        BannerStore.semua(this).forEach { banner ->
            val gambar = flipper.getChildAt(banner.index) as? ImageView ?: return@forEach
            if (!banner.aktif) {
                gambar.visibility = View.GONE
                return@forEach
            }
            jumlahTampil++
            gambar.visibility = View.VISIBLE
            ImageStorage.muatProduk(banner.gambarUri, 1200)?.let { gambar.setImageBitmap(it) }
        }

        container.visibility = if (jumlahTampil == 0) View.GONE else View.VISIBLE
    }

    override fun onResume() {
        super.onResume()
        val etSearch = findViewById<EditText>(R.id.etSearch)
        etSearch.setText("")
        etSearch.clearFocus()
        updateCartBadge()
    }
}