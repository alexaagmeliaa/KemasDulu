package com.example.kemasdulu

import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import com.example.kemasdulu.utils.AccountStore
import com.example.kemasdulu.utils.AuditLog
import com.example.kemasdulu.utils.ImageStorage
import com.example.kemasdulu.utils.PaymentConfig
import kotlin.math.roundToInt

/** Admin: kelola rekening bank dan gambar QRIS yang tampil di alur pembayaran. */
class AdminPaymentSettingsActivity : BaseActivity() {

    private val pilihQris =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri == null) return@registerForActivityResult
            val path = ImageStorage.simpanGambarQris(this, uri)
            if (path == null) {
                Toast.makeText(this, getString(R.string.admin_payment_qris_failed), Toast.LENGTH_SHORT).show()
                return@registerForActivityResult
            }
            PaymentConfig.simpanQris(this, path)
            AuditLog.catat(this, getString(R.string.audit_qris_changed))
            renderQris()
            Toast.makeText(this, getString(R.string.admin_payment_qris_saved), Toast.LENGTH_SHORT).show()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccountStore.isAdmin(this)) {
            Toast.makeText(this, getString(R.string.admin_access_denied), Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        setContentView(R.layout.activity_admin_payment_settings)

        findViewById<ImageView>(R.id.btnBackAdminPayment).setOnClickListener { finish() }
        findViewById<View>(R.id.btnAdminAddBank).setOnClickListener { tampilkanDialogBank(null) }
        findViewById<View>(R.id.btnAdminChangeQris).setOnClickListener {
            pilihQris.launch("image/*")
        }
        findViewById<View>(R.id.btnAdminRemoveQris).setOnClickListener {
            PaymentConfig.simpanQris(this, null)
            AuditLog.catat(this, getString(R.string.audit_qris_changed), "-")
            renderQris()
            Toast.makeText(this, getString(R.string.admin_payment_qris_removed), Toast.LENGTH_SHORT).show()
        }
        findViewById<View>(R.id.btnAdminResetPayment).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle(R.string.admin_payment_reset_title)
                .setMessage(R.string.admin_payment_reset_msg)
                .setNegativeButton(R.string.admin_cancel, null)
                .setPositiveButton(R.string.admin_confirm) { _, _ ->
                    PaymentConfig.resetPengaturan(this)
                    AuditLog.catat(this, getString(R.string.audit_payment_reset))
                    renderBanks()
                    renderQris()
                    Toast.makeText(this, getString(R.string.admin_payment_reset_done), Toast.LENGTH_SHORT).show()
                }
                .show()
        }
    }

    override fun onResume() {
        super.onResume()
        renderBanks()
        renderQris()
    }

    private fun Int.dp(): Int = (this * resources.displayMetrics.density).roundToInt()

    private fun renderBanks() {
        val container = findViewById<LinearLayout>(R.id.llAdminBankList)
        container.removeAllViews()

        PaymentConfig.supportedBanks.forEachIndexed { index, bank ->
            val baris = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = getDrawable(R.drawable.bg_card)
                setPadding(14.dp(), 12.dp(), 14.dp(), 12.dp())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 8.dp() }
            }
            baris.addView(TextView(this).apply {
                text = bank.bankName
                setTextColor(getColor(R.color.green_dark))
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
            })
            baris.addView(TextView(this).apply {
                text = "${bank.accountNumber} • ${bank.accountHolder}"
                setTextColor(getColor(R.color.gray))
                textSize = 12f
            })
            baris.setOnClickListener { tampilkanAksiBank(index) }
            container.addView(baris)
        }
    }

    private fun renderQris() {
        PaymentConfig.muatQris(this, findViewById(R.id.ivAdminQris))
        findViewById<View>(R.id.btnAdminRemoveQris).visibility =
            if (PaymentConfig.getQrisPath() != null) View.VISIBLE else View.GONE
    }

    private fun tampilkanAksiBank(index: Int) {
        val bank = PaymentConfig.supportedBanks.getOrNull(index) ?: return
        val opsi = listOf(
            getString(R.string.address_edit) to { tampilkanDialogBank(index) },
            getString(R.string.admin_delete) to { konfirmasiHapusBank(index) }
        )
        AlertDialog.Builder(this)
            .setTitle(bank.bankName)
            .setItems(opsi.map { it.first }.toTypedArray()) { _, which ->
                opsi[which].second()
            }
            .setNegativeButton(R.string.admin_close, null)
            .show()
    }

    private fun tampilkanDialogBank(index: Int?) {
        if (index == null && PaymentConfig.supportedBanks.size >= 4) {
            Toast.makeText(this, getString(R.string.admin_payment_max_banks), Toast.LENGTH_SHORT).show()
            return
        }

        val bank = index?.let { PaymentConfig.supportedBanks.getOrNull(it) }
        val isi = layoutInflater.inflate(R.layout.dialog_admin_bank, null)
        val etNama = isi.findViewById<EditText>(R.id.etAdminBankName)
        val etNomor = isi.findViewById<EditText>(R.id.etAdminBankNumber)
        val etPemilik = isi.findViewById<EditText>(R.id.etAdminBankHolder)
        val tvError = isi.findViewById<TextView>(R.id.tvAdminBankError)

        etNama.setText(bank?.bankName.orEmpty())
        etNomor.setText(bank?.accountNumber.orEmpty())
        etPemilik.setText(bank?.accountHolder.orEmpty())

        val dialog = AlertDialog.Builder(this)
            .setTitle(if (index == null) R.string.admin_bank_add_title else R.string.admin_bank_edit_title)
            .setView(isi)
            .setNegativeButton(R.string.admin_cancel, null)
            .setPositiveButton(R.string.admin_save, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val nama = etNama.text.toString().trim()
                val nomor = etNomor.text.toString().trim()
                val pemilik = etPemilik.text.toString().trim()

                if (nama.isEmpty() || nomor.isEmpty() || pemilik.isEmpty()) {
                    tvError.text = getString(R.string.admin_bank_invalid)
                    tvError.visibility = View.VISIBLE
                    return@setOnClickListener
                }

                val daftar = PaymentConfig.supportedBanks.toMutableList()
                val data = PaymentConfig.BankInfo(nama, nomor, pemilik)
                if (index == null) daftar.add(data) else daftar[index] = data
                PaymentConfig.simpanBanks(this, daftar)
                AuditLog.catat(this, getString(R.string.audit_bank_saved), nama)

                Toast.makeText(this, getString(R.string.admin_payment_bank_saved), Toast.LENGTH_SHORT).show()
                dialog.dismiss()
                renderBanks()
            }
        }
        dialog.show()
    }

    private fun konfirmasiHapusBank(index: Int) {
        if (PaymentConfig.supportedBanks.size <= 1) {
            Toast.makeText(this, getString(R.string.admin_payment_min_banks), Toast.LENGTH_SHORT).show()
            return
        }
        val bank = PaymentConfig.supportedBanks.getOrNull(index) ?: return
        AlertDialog.Builder(this)
            .setTitle(R.string.admin_payment_bank_delete_title)
            .setMessage(getString(R.string.admin_payment_bank_delete_msg, bank.bankName))
            .setNegativeButton(R.string.admin_cancel, null)
            .setPositiveButton(R.string.admin_delete) { _, _ ->
                val daftar = PaymentConfig.supportedBanks.toMutableList()
                daftar.removeAt(index)
                PaymentConfig.simpanBanks(this, daftar)
                AuditLog.catat(this, getString(R.string.audit_bank_deleted), bank.bankName)
                Toast.makeText(this, getString(R.string.admin_payment_bank_deleted), Toast.LENGTH_SHORT).show()
                renderBanks()
            }
            .show()
    }
}
