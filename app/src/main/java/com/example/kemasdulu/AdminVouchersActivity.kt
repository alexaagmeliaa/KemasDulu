package com.example.kemasdulu

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.kemasdulu.utils.AccountStore
import com.example.kemasdulu.utils.AuditLog
import com.example.kemasdulu.utils.Voucher
import com.example.kemasdulu.utils.VoucherStore
import java.text.NumberFormat
import java.util.Locale

/** Admin: membuat, mengaktifkan, dan menghapus voucher/promo. */
class AdminVouchersActivity : BaseActivity() {

    private lateinit var adapter: AdminVoucherAdapter
    private var semua: List<Voucher> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccountStore.isAdmin(this)) {
            Toast.makeText(this, getString(R.string.admin_access_denied), Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        setContentView(R.layout.activity_admin_vouchers)

        findViewById<ImageView>(R.id.btnBackAdminVouchers).setOnClickListener { finish() }
        findViewById<View>(R.id.btnAdminAddVoucher).setOnClickListener { tampilkanDialogTambah() }

        adapter = AdminVoucherAdapter(emptyList()) { voucher -> tampilkanAksi(voucher) }
        findViewById<RecyclerView>(R.id.rvAdminVouchers).apply {
            layoutManager = LinearLayoutManager(this@AdminVouchersActivity)
            adapter = this@AdminVouchersActivity.adapter
        }
    }

    override fun onResume() {
        super.onResume()
        muat()
    }

    private fun muat() {
        semua = VoucherStore.semua(this).sortedBy { it.code }
        adapter.updateData(semua)
        findViewById<TextView>(R.id.tvAdminVouchersEmpty).visibility =
            if (semua.isEmpty()) View.VISIBLE else View.GONE
        findViewById<RecyclerView>(R.id.rvAdminVouchers).visibility =
            if (semua.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun tampilkanAksi(voucher: Voucher) {
        val opsi = mutableListOf<Pair<String, () -> Unit>>()
        opsi.add(
            getString(
                if (voucher.aktif) R.string.admin_voucher_deactivate else R.string.admin_voucher_activate
            ) to {
                VoucherStore.setAktif(this, voucher.code, !voucher.aktif)
                AuditLog.catat(
                    this,
                    getString(R.string.audit_voucher_toggled),
                    "${voucher.code} → ${if (!voucher.aktif) getString(R.string.admin_voucher_active) else getString(R.string.admin_voucher_inactive)}"
                )
                muat()
            }
        )
        opsi.add(getString(R.string.admin_delete) to { konfirmasiHapus(voucher) })

        AlertDialog.Builder(this)
            .setTitle(voucher.code)
            .setItems(opsi.map { it.first }.toTypedArray()) { _, which ->
                opsi[which].second()
            }
            .setNegativeButton(R.string.admin_close, null)
            .show()
    }

    private fun tampilkanDialogTambah() {
        val isi = layoutInflater.inflate(R.layout.dialog_admin_voucher, null)
        val etKode = isi.findViewById<EditText>(R.id.etVoucherCode)
        val spinner = isi.findViewById<Spinner>(R.id.spVoucherType)
        val etNilai = isi.findViewById<EditText>(R.id.etVoucherValue)
        val etMin = isi.findViewById<EditText>(R.id.etVoucherMin)
        val switchAktif = isi.findViewById<Switch>(R.id.switchVoucherActive)
        val tvError = isi.findViewById<TextView>(R.id.tvVoucherError)

        val tipeLabel = listOf(
            getString(R.string.admin_voucher_percent),
            getString(R.string.admin_voucher_nominal)
        )
        val spinnerAdapter =
            ArrayAdapter(this, android.R.layout.simple_spinner_item, tipeLabel)
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = spinnerAdapter

        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.admin_voucher_add_title)
            .setView(isi)
            .setNegativeButton(R.string.admin_cancel, null)
            .setPositiveButton(R.string.admin_save, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val kode = etKode.text.toString().trim()
                val nilai = etNilai.text.toString().toIntOrNull() ?: 0
                val min = etMin.text.toString().toIntOrNull() ?: 0
                val tipe = if (spinner.selectedItemPosition == 0) {
                    Voucher.TIPE_PERSEN
                } else {
                    Voucher.TIPE_NOMINAL
                }

                if (kode.isEmpty() || nilai <= 0 || min < 0 ||
                    (tipe == Voucher.TIPE_PERSEN && nilai > 100)
                ) {
                    tvError.text = getString(R.string.admin_voucher_invalid)
                    tvError.visibility = View.VISIBLE
                    return@setOnClickListener
                }

                val berhasil = VoucherStore.tambah(
                    this,
                    Voucher(kode, tipe, nilai, min, switchAktif.isChecked)
                )
                if (!berhasil) {
                    tvError.text = getString(R.string.admin_voucher_duplicate)
                    tvError.visibility = View.VISIBLE
                    return@setOnClickListener
                }

                AuditLog.catat(this, getString(R.string.audit_voucher_added), kode.uppercase())
                Toast.makeText(this, getString(R.string.admin_voucher_added), Toast.LENGTH_SHORT).show()
                dialog.dismiss()
                muat()
            }
        }
        dialog.show()
    }

    private fun konfirmasiHapus(voucher: Voucher) {
        AlertDialog.Builder(this)
            .setTitle(R.string.admin_voucher_delete_title)
            .setMessage(getString(R.string.admin_voucher_delete_msg, voucher.code))
            .setNegativeButton(R.string.admin_cancel, null)
            .setPositiveButton(R.string.admin_delete) { _, _ ->
                VoucherStore.hapus(this, voucher.code)
                AuditLog.catat(this, getString(R.string.audit_voucher_deleted), voucher.code)
                Toast.makeText(this, getString(R.string.admin_voucher_deleted), Toast.LENGTH_SHORT).show()
                muat()
            }
            .show()
    }

    @Suppress("unused")
    private fun formatRupiah(angka: Int): String {
        val format = NumberFormat.getNumberInstance(Locale("in", "ID"))
        return "Rp ${format.format(angka)}"
    }
}
