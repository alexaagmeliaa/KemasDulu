package com.example.kemasdulu

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import com.example.kemasdulu.models.OrderModel
import com.example.kemasdulu.utils.AccountStore
import com.example.kemasdulu.utils.AdminData
import com.example.kemasdulu.utils.ProductStore
import java.text.NumberFormat
import java.util.Locale

/** Halaman utama khusus role admin: ringkasan data + pintu masuk semua halaman kelola. */
class AdminDashboardActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccountStore.isAdmin(this)) {
            Toast.makeText(this, getString(R.string.admin_access_denied), Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        setContentView(R.layout.activity_admin_dashboard)

        findViewById<View>(R.id.menuAdminProducts).setOnClickListener {
            startActivity(Intent(this, AdminProductsActivity::class.java))
        }
        findViewById<View>(R.id.menuAdminOrders).setOnClickListener {
            startActivity(Intent(this, AdminOrdersActivity::class.java))
        }
        findViewById<View>(R.id.menuAdminUsers).setOnClickListener {
            startActivity(Intent(this, AdminUsersActivity::class.java))
        }
        findViewById<View>(R.id.menuAdminAudit).setOnClickListener {
            startActivity(Intent(this, AdminAuditLogActivity::class.java))
        }
        findViewById<View>(R.id.menuAdminReport).setOnClickListener {
            startActivity(Intent(this, AdminReportActivity::class.java))
        }
        findViewById<View>(R.id.menuAdminVouchers).setOnClickListener {
            startActivity(Intent(this, AdminVouchersActivity::class.java))
        }
        findViewById<View>(R.id.menuAdminSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<View>(R.id.menuAdminPayment).setOnClickListener {
            startActivity(Intent(this, AdminPaymentSettingsActivity::class.java))
        }
        findViewById<View>(R.id.menuAdminBanners).setOnClickListener {
            startActivity(Intent(this, AdminBannersActivity::class.java))
        }
        findViewById<View>(R.id.btnAdminViewStore).setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
        }
        findViewById<TextView>(R.id.tvAdminLogout).setOnClickListener {
            AccountStore.logout(this)
            startActivity(
                Intent(this, LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
            )
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        if (AccountStore.isAdmin(this)) muatStatistik()
    }

    private fun muatStatistik() {
        val akun = AccountStore.currentAccount(this)
        findViewById<TextView>(R.id.tvAdminName).text = akun?.name.orEmpty()
        findViewById<TextView>(R.id.tvAdminEmail).text = akun?.email.orEmpty()

        val produk = ProductStore.getAll(this)
        val pengguna = AccountStore.getAll(this)
        val pesanan = AdminData.allOrders(this)
        val pendapatan = pesanan
            .filter { it.order.paymentStatus == OrderModel.PAYMENT_PAID }
            .sumOf { it.order.totalAmount }

        findViewById<TextView>(R.id.tvStatProducts).text = produk.size.toString()
        findViewById<TextView>(R.id.tvStatUsers).text = pengguna.size.toString()
        findViewById<TextView>(R.id.tvStatOrders).text = pesanan.size.toString()
        findViewById<TextView>(R.id.tvStatRevenue).text = formatRupiah(pendapatan)
    }

    private fun formatRupiah(angka: Int): String {
        val format = NumberFormat.getNumberInstance(Locale("in", "ID"))
        return "Rp ${format.format(angka)}"
    }
}
