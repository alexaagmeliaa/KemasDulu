package com.example.kemasdulu

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText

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
    }

    override fun onResume() {
        super.onResume()
        val etSearch = findViewById<EditText>(R.id.etSearch)
        etSearch.setText("")
        etSearch.clearFocus()
        updateCartBadge()
    }
}