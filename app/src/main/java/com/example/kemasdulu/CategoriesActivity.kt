package com.example.kemasdulu

import com.example.kemasdulu.utils.Labels
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageView

class CategoriesActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_categories)

        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            finish()
        }

        val categories = mapOf(
            R.id.catTent to "Tents",
            R.id.catBackpack to "Backpacks",
            R.id.catSleeping to "Sleeping Gear",
            R.id.catCooking to "Cooking Gear",
            R.id.catHiking to "Hiking Gear",
            R.id.catAccessories to "Accessories"
        )

        categories.forEach { (viewId, namaKategori) ->
            findViewById<View>(viewId).setOnClickListener {
                val intent = Intent(this, ProductListActivity::class.java).apply {
                    putExtra("EXTRA_KATEGORI", namaKategori)
                }
                startActivity(intent)
            }
        }

        val etSearch = findViewById<EditText>(R.id.etSearch)
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val keyword = s?.toString()?.trim().orEmpty()
                categories.forEach { (viewId, namaKategori) ->
                    findViewById<View>(viewId).visibility =
                        if (keyword.isEmpty() || namaKategori.contains(keyword, ignoreCase = true) ||
                            Labels.kategori(this@CategoriesActivity, namaKategori).contains(keyword, ignoreCase = true)) {
                            View.VISIBLE
                        } else {
                            View.GONE
                        }
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    override fun onResume() {
        super.onResume()
        val etSearch = findViewById<EditText>(R.id.etSearch)
        etSearch.setText("")
        etSearch.clearFocus()
    }
}