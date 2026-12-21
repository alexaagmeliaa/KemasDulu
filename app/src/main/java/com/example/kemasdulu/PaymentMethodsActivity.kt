package com.example.kemasdulu

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import com.example.kemasdulu.utils.PaymentConfig
import com.example.kemasdulu.utils.PaymentPreferences

class PaymentMethodsActivity : BaseActivity() {

    private data class WalletView(val nama: String, val statusId: Int, val tombolId: Int)

    private val daftarWallet = listOf(
        WalletView("GoPay", R.id.tvStatusGopay, R.id.btnTestGopay),
        WalletView("OVO", R.id.tvStatusOvo, R.id.btnTestOvo),
        WalletView("DANA", R.id.tvStatusDana, R.id.btnTestDana)
    )

    private val radioKeMetode = mapOf(
        R.id.rbDefQris to PaymentPreferences.METHOD_QRIS,
        R.id.rbDefTransfer to PaymentPreferences.METHOD_TRANSFER,
        R.id.rbDefGopay to PaymentPreferences.METHOD_GOPAY,
        R.id.rbDefOvo to PaymentPreferences.METHOD_OVO,
        R.id.rbDefDana to PaymentPreferences.METHOD_DANA
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!requireLogin()) return
        setContentView(R.layout.activity_payment_methods)

        findViewById<ImageView>(R.id.btnBackPaymentMethods).setOnClickListener { finish() }

        setupMetodeUtama()
        setupTombolWallet()
        tampilkanDaftarVa()
    }

    override fun onResume() {
        super.onResume()
        // Dipanggil lagi saat kembali dari aplikasi e-wallet agar status selalu terbaru
        perbaruiStatusWallet()
    }

    // ================= METODE UTAMA =================

    private fun setupMetodeUtama() {
        val grup = findViewById<RadioGroup>(R.id.rgDefaultMethod)
        val tersimpan = PaymentPreferences.getDefaultMethod(this)
        val idAwal = radioKeMetode.entries.firstOrNull { it.value == tersimpan }?.key ?: R.id.rbDefGopay
        grup.check(idAwal)

        grup.setOnCheckedChangeListener { _, checkedId ->
            val metode = radioKeMetode[checkedId] ?: return@setOnCheckedChangeListener
            PaymentPreferences.setDefaultMethod(this, metode)
            val label = findViewById<RadioButton>(checkedId).text.toString()
            Toast.makeText(this, getString(R.string.pm_default_saved, label), Toast.LENGTH_SHORT).show()
        }
    }

    // ================= STATUS E-WALLET =================

    private fun setupTombolWallet() {
        daftarWallet.forEach { wallet ->
            findViewById<Button>(wallet.tombolId).setOnClickListener {
                val intent = PaymentConfig.walletLaunchIntent(this, wallet.nama)
                if (intent != null) {
                    startActivity(intent)
                } else {
                    Toast.makeText(
                        this,
                        getString(R.string.pm_wallet_missing_toast, wallet.nama),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun perbaruiStatusWallet() {
        daftarWallet.forEach { wallet ->
            val terpasang = PaymentConfig.walletLaunchIntent(this, wallet.nama) != null
            val tv = findViewById<TextView>(wallet.statusId)
            tv.text = getString(if (terpasang) R.string.pm_wallet_installed else R.string.pm_wallet_missing)
            tv.setTextColor(getColor(if (terpasang) R.color.green else R.color.red_error))
        }
    }

    // ================= DAFTAR VIRTUAL ACCOUNT =================

    private fun tampilkanDaftarVa() {
        val wadah = findViewById<LinearLayout>(R.id.layoutBankList)
        wadah.removeAllViews()
        PaymentConfig.supportedBanks.forEachIndexed { index, bank ->
            val baris = layoutInflater.inflate(R.layout.item_bank_va, wadah, false)
            baris.findViewById<TextView>(R.id.tvBankName).text = bank.bankName
            baris.findViewById<TextView>(R.id.tvBankHolder).text = bank.accountHolder
            baris.findViewById<TextView>(R.id.tvBankVa).text = bank.accountNumber
            baris.findViewById<View>(R.id.vBankDivider).visibility =
                if (index == 0) View.GONE else View.VISIBLE
            baris.setOnClickListener { salinVa(bank) }
            wadah.addView(baris)
        }
    }

    private fun salinVa(bank: PaymentConfig.BankInfo) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(
            ClipData.newPlainText("Nomor Virtual Account KemasDulu", bank.accountNumber)
        )
        Toast.makeText(this, getString(R.string.pm_va_copied, bank.bankName), Toast.LENGTH_SHORT).show()
    }
}