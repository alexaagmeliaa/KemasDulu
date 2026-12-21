package com.example.kemasdulu

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.activity.result.contract.ActivityResultContracts
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.kemasdulu.models.Produk
import com.example.kemasdulu.utils.AccountStore
import com.example.kemasdulu.utils.AuditLog
import com.example.kemasdulu.utils.ImageStorage
import com.example.kemasdulu.utils.Labels
import com.example.kemasdulu.utils.ProductStore

/** Admin: daftar seluruh produk, ubah harga/stok/deskripsi, sembunyikan, tambah, dan reset. */
class AdminProductsActivity : BaseActivity() {

    private lateinit var adapter: AdminProductAdapter
    private var semuaProduk: List<Produk> = emptyList()
    private var kataKunci: String = ""
    private var pendingGambar: ((String) -> Unit)? = null

    private val pilihGambarProduk =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri == null) return@registerForActivityResult
            val path = ImageStorage.simpanGambarProduk(this, uri)
            val callback = pendingGambar
            pendingGambar = null
            if (path == null) {
                Toast.makeText(this, getString(R.string.admin_product_image_failed), Toast.LENGTH_SHORT).show()
            } else {
                callback?.invoke(path)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccountStore.isAdmin(this)) {
            Toast.makeText(this, getString(R.string.admin_access_denied), Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        setContentView(R.layout.activity_admin_products)

        findViewById<ImageView>(R.id.btnBackAdminProducts).setOnClickListener { finish() }
        findViewById<View>(R.id.btnAdminAddProduct).setOnClickListener { tampilkanDialogProduk(null) }
        findViewById<View>(R.id.btnAdminResetCatalog).setOnClickListener { konfirmasiResetKatalog() }

        adapter = AdminProductAdapter(emptyList()) { produk -> tampilkanDialogProduk(produk) }
        findViewById<RecyclerView>(R.id.rvAdminProducts).apply {
            layoutManager = LinearLayoutManager(this@AdminProductsActivity)
            adapter = this@AdminProductsActivity.adapter
        }

        findViewById<EditText>(R.id.etAdminProductSearch).addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                kataKunci = s?.toString().orEmpty()
                terapkanFilter()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    override fun onResume() {
        super.onResume()
        muatProduk()
    }

    private fun muatProduk() {
        semuaProduk = ProductStore.getAll(this)
        terapkanFilter()
    }

    private fun terapkanFilter() {
        val q = kataKunci.trim().lowercase()
        val hasil = if (q.isEmpty()) {
            semuaProduk
        } else {
            semuaProduk.filter {
                it.nama.lowercase().contains(q) ||
                        it.kategori.lowercase().contains(q) ||
                        it.jenis.lowercase().contains(q)
            }
        }
        adapter.updateData(hasil)
        findViewById<TextView>(R.id.tvAdminProductsEmpty).visibility =
            if (hasil.isEmpty()) View.VISIBLE else View.GONE
        findViewById<RecyclerView>(R.id.rvAdminProducts).visibility =
            if (hasil.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun tampilkanDialogProduk(produk: Produk?) {
        val isi = layoutInflater.inflate(R.layout.dialog_admin_product, null)
        val etName = isi.findViewById<EditText>(R.id.etAdminProductName)
        val spinner = isi.findViewById<Spinner>(R.id.spAdminProductCategory)
        val tvCategoryLabel = isi.findViewById<TextView>(R.id.tvAdminCategoryLabel)
        val etType = isi.findViewById<EditText>(R.id.etAdminProductType)
        val etPrice = isi.findViewById<EditText>(R.id.etAdminProductPrice)
        val etStock = isi.findViewById<EditText>(R.id.etAdminProductStock)
        val etDesc = isi.findViewById<EditText>(R.id.etAdminProductDescription)
        val switchHidden = isi.findViewById<Switch>(R.id.switchAdminProductHidden)
        val tvError = isi.findViewById<TextView>(R.id.tvAdminProductError)
        val ivGambar = isi.findViewById<ImageView>(R.id.ivAdminProductImage)
        val btnPilihGambar = isi.findViewById<View>(R.id.btnAdminPickImage)

        val item = produk
        val modeTambah = item == null

        var gambarUri: String? = item?.gambarUri

        fun renderGambar() {
            val bitmap = ImageStorage.muatProduk(gambarUri, 512)
            if (bitmap != null) {
                ivGambar.setImageBitmap(bitmap)
            } else {
                val posisi = spinner.selectedItemPosition
                    .coerceIn(0, ProductStore.daftarKategori.lastIndex)
                val fallback = item?.gambar
                    ?: ProductStore.gambarKategori(ProductStore.daftarKategori[posisi])
                ivGambar.setImageResource(fallback)
            }
        }
        renderGambar()

        btnPilihGambar.setOnClickListener {
            pendingGambar = { path ->
                gambarUri = path
                renderGambar()
            }
            pilihGambarProduk.launch("image/*")
        }

        val spinnerAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            ProductStore.daftarKategori.map { Labels.kategori(this, it) }
        )
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = spinnerAdapter

        if (modeTambah) {
            switchHidden.visibility = View.GONE
        } else {
            etName.setText(item.nama)
            etName.isEnabled = false
            spinner.visibility = View.GONE
            tvCategoryLabel.visibility = View.GONE
            etType.setText(item.jenis)
            etType.isEnabled = false
            etPrice.setText(item.harga.toString())
            etStock.setText(ProductStore.getStock(this, item.nama).toString())
            etDesc.setText(item.deskripsi)
            switchHidden.isChecked = ProductStore.isHidden(this, item.nama)
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle(if (modeTambah) R.string.admin_add_product_title else R.string.admin_edit_product_title)
            .setView(isi)
            .setNegativeButton(R.string.admin_cancel, null)
            .setPositiveButton(R.string.admin_save, null)
            .create()

        if (item != null) {
            dialog.setButton(AlertDialog.BUTTON_NEUTRAL, getString(R.string.admin_delete)) { _, _ ->
                konfirmasiHapus(item)
            }
        }

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val nama = etName.text.toString().trim()
                val harga = etPrice.text.toString().toIntOrNull() ?: 0
                val stok = etStock.text.toString().toIntOrNull() ?: 0
                val deskripsi = etDesc.text.toString().trim()

                if (nama.isEmpty() || harga <= 0 || stok < 0 || deskripsi.isEmpty()) {
                    tvError.text = getString(R.string.admin_product_invalid)
                    tvError.visibility = View.VISIBLE
                    return@setOnClickListener
                }

                if (modeTambah) {
                    val kategori = ProductStore.daftarKategori
                        .getOrElse(spinner.selectedItemPosition) { ProductStore.daftarKategori.first() }
                    val jenis = etType.text.toString().trim().ifEmpty { kategori }
                    val berhasil = ProductStore.addCustom(this, nama, harga, deskripsi, kategori, jenis, gambarUri)
                    if (!berhasil) {
                        tvError.text = getString(R.string.admin_product_duplicate)
                        tvError.visibility = View.VISIBLE
                        return@setOnClickListener
                    }
                    ProductStore.setStock(this, nama, stok)
                    AuditLog.catat(this, getString(R.string.audit_product_added), nama)
                    Toast.makeText(this, getString(R.string.admin_product_added), Toast.LENGTH_SHORT).show()
                } else {
                    ProductStore.update(this, item.nama, harga, deskripsi, switchHidden.isChecked)
                    ProductStore.setGambar(this, item.nama, gambarUri)
                    ProductStore.setStock(this, item.nama, stok)
                    AuditLog.catat(this, getString(R.string.audit_product_updated), item.nama)
                    Toast.makeText(this, getString(R.string.admin_product_saved), Toast.LENGTH_SHORT).show()
                }

                dialog.dismiss()
                muatProduk()
            }
        }
        dialog.show()
    }

    private fun konfirmasiHapus(produk: Produk) {
        AlertDialog.Builder(this)
            .setTitle(R.string.admin_product_delete_title)
            .setMessage(getString(R.string.admin_product_delete_msg, produk.nama))
            .setNegativeButton(R.string.admin_cancel, null)
            .setPositiveButton(R.string.admin_delete) { _, _ ->
                ProductStore.remove(this, produk.nama)
                AuditLog.catat(this, getString(R.string.audit_product_removed), produk.nama)
                Toast.makeText(this, getString(R.string.admin_product_removed), Toast.LENGTH_SHORT).show()
                muatProduk()
            }
            .show()
    }

    private fun konfirmasiResetKatalog() {
        AlertDialog.Builder(this)
            .setTitle(R.string.admin_reset_catalog_title)
            .setMessage(R.string.admin_reset_catalog_msg)
            .setNegativeButton(R.string.admin_cancel, null)
            .setPositiveButton(R.string.admin_confirm) { _, _ ->
                ProductStore.resetCatalog(this)
                AuditLog.catat(this, getString(R.string.audit_catalog_reset))
                Toast.makeText(this, getString(R.string.admin_catalog_reset), Toast.LENGTH_SHORT).show()
                muatProduk()
            }
            .show()
    }
}
