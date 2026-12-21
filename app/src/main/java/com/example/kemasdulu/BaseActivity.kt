package com.example.kemasdulu

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.kemasdulu.models.CartStorage
import com.example.kemasdulu.utils.AccountStore
import com.example.kemasdulu.utils.AppPreferences
import com.example.kemasdulu.utils.PaymentConfig
import java.util.Locale

open class BaseActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Keranjang disimpan per akun; muat setiap kali layar dibuka.
        CartStorage.load(this)
        // Rekening & QRIS bisa diubah admin, jadi selalu baca pengaturan terbaru.
        PaymentConfig.refresh(this)
    }

    override fun onPause() {
        super.onPause()
        // Jaring pengaman: simpan perubahan keranjang sebelum layar ditinggalkan.
        CartStorage.save(this)
    }

    /**
     * Halaman yang wajib akun: jika sesi sudah tidak ada (misalnya habis logout),
     * arahkan ke Login dan kosongkan tumpukan aktivitas.
     * @return true jika boleh lanjut, false jika layar sudah dialihkan.
     */
    protected fun requireLogin(): Boolean {
        if (AccountStore.isLoggedIn(this)) return true
        startActivity(
            Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
        )
        finish()
        return false
    }

    override fun attachBaseContext(newBase: Context) {
        val bahasa = AppPreferences.getLanguage(newBase)
        val locale = if (bahasa == "English") Locale.ENGLISH else Locale("in", "ID")
        val config = Configuration(newBase.resources.configuration)
        config.setLocale(locale)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    protected fun setupBottomNav(activeTab: String, showBottomNav: Boolean = true) {
        val container = findViewById<View>(R.id.bottomNavContainer) ?: return
        if (!showBottomNav) {
            container.visibility = View.GONE
            return
        }
        container.visibility = View.VISIBLE

        if (intent.getBooleanExtra(EXTRA_FROM_BOTTOM_NAV, false)) {
            matikanAnimasiBukaTutupAndroid14()
        }

        val tabs = listOf(
            Triple(TAB_HOME, R.id.navHome, Triple(R.id.pillNavHome, R.id.ivNavHome, R.id.tvNavHome)),
            Triple(TAB_CART, R.id.navCart, Triple(R.id.pillNavCart, R.id.ivNavCart, R.id.tvNavCart)),
            Triple(TAB_ORDERS, R.id.navOrders, Triple(R.id.pillNavOrders, R.id.ivNavOrders, R.id.tvNavOrders)),
            Triple(TAB_PROFILE, R.id.navProfile, Triple(R.id.pillNavProfile, R.id.ivNavProfile, R.id.tvNavProfile))
        )

        val activeColor = getColor(R.color.green_dark)
        val inactiveColor = getColor(R.color.gray)

        tabs.forEach { (tabName, navId, views) ->
            val isAktif = tabName == activeTab
            val pill = findViewById<View>(views.first)
            val icon = findViewById<ImageView>(views.second)
            val label = findViewById<TextView>(views.third)

            if (isAktif) {
                pill.setBackgroundResource(R.drawable.bg_nav_active_pill)
                icon.setColorFilter(activeColor)
                label.setTextColor(activeColor)
                label.setTypeface(null, Typeface.BOLD)
            } else {
                pill.background = null
                icon.setColorFilter(inactiveColor)
                label.setTextColor(inactiveColor)
                label.setTypeface(null, Typeface.NORMAL)
            }

            findViewById<View>(navId).setOnClickListener {
                if (!isAktif) {
                    pindahTabBawah(tabName)
                }
            }
        }

        updateCartBadge()
    }

    protected fun updateCartBadge() {
        val tvBadge = findViewById<TextView>(R.id.tvCartBadge) ?: return
        val totalQty = CartStorage.items.sumOf { it.qty }
        if (totalQty > 0) {
            tvBadge.text = totalQty.toString()
            tvBadge.visibility = View.VISIBLE
        } else {
            tvBadge.visibility = View.GONE
        }
    }

    private fun pindahTabBawah(targetTab: String) {
        if (targetTab == TAB_HOME) {
            val intentHome = Intent(this, HomeActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_FROM_BOTTOM_NAV, true)
            }
            startActivity(intentHome)
            if (this !is HomeActivity) finish()
            matikanAnimasiTransisi()
            return
        }

        val targetClass = when (targetTab) {
            TAB_CART -> CartActivity::class.java
            TAB_ORDERS -> OrdersActivity::class.java
            TAB_PROFILE -> ProfileActivity::class.java
            else -> return
        }

        val intentTujuan = Intent(this, targetClass).apply {
            putExtra(EXTRA_FROM_BOTTOM_NAV, true)
        }
        startActivity(intentTujuan)
        if (this !is HomeActivity) {
            finish()
        }
        matikanAnimasiTransisi()
    }

    private fun matikanAnimasiBukaTutupAndroid14() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        }
    }

    private fun matikanAnimasiTransisi() {
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    companion object {
        const val EXTRA_FROM_BOTTOM_NAV = "EXTRA_FROM_BOTTOM_NAV"
        const val TAB_HOME = "HOME"
        const val TAB_CART = "CART"
        const val TAB_ORDERS = "ORDERS"
        const val TAB_PROFILE = "PROFILE"
        const val TAB_NONE = "NONE"
    }
}