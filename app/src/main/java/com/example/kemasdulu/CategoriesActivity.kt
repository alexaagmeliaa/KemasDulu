package com.example.kemasdulu

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity

class CategoriesActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_categories)

        // 1. Tombol Back kembali ke Home
        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            finish()
        }

        // 2. Daftar 6 kategori beserta nama resminya
        val categories = mapOf(
            R.id.catTent to "Tents",
            R.id.catBackpack to "Backpacks",
            R.id.catSleeping to "Sleeping Gear",
            R.id.catCooking to "Cooking Gear",
            R.id.catHiking to "Hiking Gear",
            R.id.catAccessories to "Accessories"
        )

        // 3. Klik salah satu kategori -> buka ProductListActivity
        categories.forEach { (viewId, namaKategori) ->
            findViewById<View>(viewId).setOnClickListener {
                val intent = Intent(this, ProductListActivity::class.java).apply {
                    putExtra("EXTRA_KATEGORI", namaKategori)
                }
                startActivity(intent)
            }
        }

        // 4. Filter kategori saat mengetik di Search Bar
        val etSearch = findViewById<EditText>(R.id.etSearch)
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val keyword = s?.toString()?.trim().orEmpty()
                categories.forEach { (viewId, namaKategori) ->
                    findViewById<View>(viewId).visibility =
                        if (keyword.isEmpty() || namaKategori.contains(keyword, ignoreCase = true)) {
                            View.VISIBLE
                        } else {
                            View.GONE
                        }
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        // 5. Tombol Bottom Navigation: Home & My Cart
        findViewById<View>(R.id.navHome).setOnClickListener {
            startActivity(
                Intent(this, HomeActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            )
            finish()
        }

        findViewById<View>(R.id.navCart).setOnClickListener {
            startActivity(Intent(this, CartActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        val etSearch = findViewById<EditText>(R.id.etSearch)
        etSearch.setText("")
        etSearch.clearFocus()
    }
}