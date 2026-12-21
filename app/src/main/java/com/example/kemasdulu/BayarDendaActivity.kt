package com.example.kemasdulu

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import com.example.kemasdulu.models.OrderModel
import com.example.kemasdulu.utils.AdminSettings
import com.example.kemasdulu.utils.AppPreferences
import com.example.kemasdulu.utils.PaymentConfig
import java.io.Serializable
import java.text.NumberFormat
import java.util.Locale

class BayarDendaActivity : BaseActivity() {

    private var selectedMethod = "QRIS"
    private var selectedBank = PaymentConfig.defaultBank.bankName
    private var proofUri: Uri? = null

    private lateinit var ivFineProof: ImageView
    private lateinit var tvFineProofStatus: TextView
    private lateinit var btnUploadFineProof: Button

    private val pickProofLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                proofUri = uri
                ivFineProof.setImageURI(uri)
                ivFineProof.visibility = View.VISIBLE
                tvFineProofStatus.text = getString(R.string.x_fine_proof_ok)
                tvFineProofStatus.setTextColor(getColor(R.color.green))
                btnUploadFineProof.text = getString(R.string.x_fine_change_photo)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!requireLogin()) return
        setContentView(R.layout.activity_bayar_denda)

        findViewById<ImageView>(R.id.btnBackFine).setOnClickListener { finish() }

        val order = intent.serializable<OrderModel>("EXTRA_ORDER") ?: run { finish(); return }
        val fineAmount = intent.getIntExtra("EXTRA_FINE", AdminSettings.getDendaPerHari(this))
        val lateDays = intent.getIntExtra("EXTRA_LATE_DAYS", 1).coerceAtLeast(1)
        val returnCourier = intent.getStringExtra("EXTRA_RETURN_COURIER")

        findViewById<TextView>(R.id.tvFineOrderId).text = getString(R.string.x_order_id, order.orderId)
        findViewById<TextView>(R.id.tvFineDays).text = getString(R.string.x_fine_days, lateDays)
        findViewById<TextView>(R.id.tvFineRate).text =
            getString(R.string.per_hari, formatRupiah(AdminSettings.getDendaPerHari(this)))
        findViewById<TextView>(R.id.tvFineAmount).text = formatRupiah(fineAmount)

        ivFineProof = findViewById(R.id.ivFineProof)
        tvFineProofStatus = findViewById(R.id.tvFineProofStatus)
        btnUploadFineProof = findViewById(R.id.btnUploadFineProof)

        setupMetodePembayaran(allowCash = returnCourier == null)

        btnUploadFineProof.setOnClickListener {
            pickProofLauncher.launch("image/*")
        }

        val btnPayFine = findViewById<Button>(R.id.btnPayFine)
        btnPayFine.text = if (returnCourier != null) {
            getString(R.string.x_fine_btn_courier, returnCourier)
        } else {
            getString(R.string.x_fine_confirm)
        }

        btnPayFine.setOnClickListener {
            if (selectedMethod != "Cash" && proofUri == null) {
                Toast.makeText(
                    this,
                    getString(R.string.x_fine_need_proof),
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            order.isLate = true
            order.fineAmount = fineAmount

            if (returnCourier != null) {
                // Denda lunas, lanjutkan proses penjemputan kurir di TrackOrderActivity
                AppPreferences.updateOrder(this, order)
                getSharedPreferences("KemasDuluPrefs", Context.MODE_PRIVATE)
                    .edit()
                    .putString("return_courier_${order.orderId}", returnCourier)
                    .apply()
                Toast.makeText(
                    this,
                    getString(R.string.x_fine_paid_courier, returnCourier),
                    Toast.LENGTH_LONG
                ).show()
                finish()
                return@setOnClickListener
            }

            // Kembalikan stok & selesaikan pesanan (Antar ke Toko)
            for (item in order.items) {
                val currentStock = AppPreferences.getStock(this, item.nama)
                val newStock = (currentStock + item.qty).coerceAtMost(AppPreferences.MAX_STOK)
                AppPreferences.setStock(this, item.nama, newStock)
            }

            order.status = OrderModel.STATUS_COMPLETED
            AppPreferences.updateOrder(this, order)

            val intentNota = Intent(this, NotaDigitalActivity::class.java).apply {
                putExtra("EXTRA_ORDER", order)
                putExtra("EXTRA_FINE", fineAmount)
            }
            startActivity(intentNota)
            finish()
            Toast.makeText(this, getString(R.string.t_denda_dibayar), Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupMetodePembayaran(allowCash: Boolean) {
        val rgPayment = findViewById<RadioGroup>(R.id.rgFinePayment)
        val rbCash = findViewById<RadioButton>(R.id.rbFineCash)
        val tvCashInfo = findViewById<TextView>(R.id.tvFineCashInfo)
        val cardProof = findViewById<View>(R.id.cardFineProof)
        val layoutBank = findViewById<View>(R.id.layoutFineBank)
        val ivQris = findViewById<ImageView>(R.id.ivFineQris)
        val btnOpenWallet = findViewById<Button>(R.id.btnOpenFineWallet)
        val tvVaInfo = findViewById<TextView>(R.id.tvFineVaInfo)
        val btnCopyVa = findViewById<Button>(R.id.btnCopyFineVa)

        rbCash.visibility = if (allowCash) View.VISIBLE else View.GONE

        val chipIds = listOf(
            R.id.chipFineBca,
            R.id.chipFineBri,
            R.id.chipFineMandiri,
            R.id.chipFineBni
        )
        val chipMap = linkedMapOf<String, TextView>()
        PaymentConfig.supportedBanks.take(chipIds.size).forEachIndexed { index, bank ->
            val chip = findViewById<TextView>(chipIds[index])
            chip.visibility = View.VISIBLE
            chipMap[bank.bankName] = chip
        }
        chipIds.drop(PaymentConfig.supportedBanks.size).forEach {
            findViewById<TextView>(it).visibility = View.GONE
        }
        if (chipMap.keys.none { it == selectedBank }) {
            selectedBank = chipMap.keys.firstOrNull() ?: PaymentConfig.defaultBank.bankName
        }

        fun updateBankUi() {
            chipMap.forEach { (bank, chip) ->
                chip.text = bank
                val aktif = bank == selectedBank
                chip.setBackgroundResource(if (aktif) R.drawable.bg_chip_on else R.drawable.bg_chip_off)
                chip.setTextColor(getColor(if (aktif) R.color.white else R.color.green_dark))
            }
            val bankInfo = PaymentConfig.getBank(selectedBank)
            tvVaInfo.text = getString(R.string.fine_bank_info, bankInfo.bankName, bankInfo.accountNumber, bankInfo.accountHolder)
        }

        chipMap.forEach { (bank, chip) ->
            chip.setOnClickListener {
                selectedBank = bank
                updateBankUi()
            }
        }

        btnCopyVa.setOnClickListener {
            val bankInfo = PaymentConfig.getBank(selectedBank)
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(
                ClipData.newPlainText("Nomor Rekening Denda KemasDulu", bankInfo.accountNumber)
            )
            Toast.makeText(this, getString(R.string.bank_copied, bankInfo.bankName), Toast.LENGTH_SHORT).show()
        }

        btnOpenWallet.setOnClickListener {
            val launchIntent = PaymentConfig.walletLaunchIntent(this, selectedMethod)
            if (launchIntent != null) {
                startActivity(launchIntent)
            } else {
                Toast.makeText(
                    this,
                    getString(R.string.d_info_wallet_tidak, selectedMethod),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        PaymentConfig.muatQris(this, ivQris)
        updateBankUi()

        fun refreshPaymentDetail() {
            val isCash = selectedMethod == "Cash"
            tvCashInfo.visibility = if (isCash) View.VISIBLE else View.GONE
            cardProof.visibility = if (isCash) View.GONE else View.VISIBLE
            layoutBank.visibility = if (selectedMethod == "Transfer Bank") View.VISIBLE else View.GONE
            ivQris.visibility = if (selectedMethod == "QRIS") View.VISIBLE else View.GONE
            val isWallet = selectedMethod in listOf("GoPay", "OVO", "DANA")
            btnOpenWallet.visibility = if (isWallet) View.VISIBLE else View.GONE
            if (isWallet) {
                btnOpenWallet.text = getString(R.string.d_buka_app_nama, selectedMethod)
            }
        }

        rgPayment.setOnCheckedChangeListener { _, checkedId ->
            selectedMethod = when (checkedId) {
                R.id.rbFineCash -> "Cash"
                R.id.rbFineTransfer -> "Transfer Bank"
                R.id.rbFineGopay -> "GoPay"
                R.id.rbFineOvo -> "OVO"
                R.id.rbFineDana -> "DANA"
                else -> "QRIS"
            }
            refreshPaymentDetail()
        }
        refreshPaymentDetail()
    }

    private inline fun <reified T : Serializable> Intent.serializable(key: String): T? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getSerializableExtra(key, T::class.java)
        } else {
            @Suppress("DEPRECATION")
            getSerializableExtra(key) as? T
        }
    }

    private fun formatRupiah(angka: Int): String {
        val format = NumberFormat.getNumberInstance(Locale("in", "ID"))
        return "Rp ${format.format(angka)}"
    }
}