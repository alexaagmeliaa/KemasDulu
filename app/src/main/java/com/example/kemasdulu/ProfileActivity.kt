package com.example.kemasdulu

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import com.example.kemasdulu.utils.AccountStore
import com.example.kemasdulu.utils.AppPreferences
import com.example.kemasdulu.utils.ImageStorage
import java.io.File

class ProfileActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!requireLogin()) return
        setContentView(R.layout.activity_profile_menu)

        val tvName = findViewById<TextView>(R.id.tvProfileName)
        val tvEmail = findViewById<TextView>(R.id.tvProfileEmail)
        val tvRole = findViewById<TextView>(R.id.tvProfileRole)
        tvName.text = AppPreferences.getProfileName(this)
        tvEmail.text = AppPreferences.getProfileEmail(this)

        val isAdmin = AccountStore.isAdmin(this)
        tvRole.text = getString(if (isAdmin) R.string.role_admin else R.string.role_user)
        findViewById<View>(R.id.menuAdminPanel).visibility = if (isAdmin) View.VISIBLE else View.GONE
        findViewById<View>(R.id.menuAdminPanel).setOnClickListener {
            startActivity(Intent(this, AdminDashboardActivity::class.java))
        }

        findViewById<ImageView>(R.id.ivProfileAvatar).setOnClickListener {
            startActivity(Intent(this, EditProfileActivity::class.java))
        }
        findViewById<View>(R.id.layoutNamaAkun).setOnClickListener {
            startActivity(Intent(this, EditProfileActivity::class.java))
        }

        findViewById<View>(R.id.menuMyOrders).setOnClickListener {
            startActivity(Intent(this, OrdersActivity::class.java))
        }
        findViewById<View>(R.id.menuWishlist).setOnClickListener {
            startActivity(Intent(this, WishlistActivity::class.java))
        }
        findViewById<View>(R.id.menuAddress).setOnClickListener {
            startActivity(Intent(this, AddressActivity::class.java))
        }
        findViewById<View>(R.id.menuPayment).setOnClickListener {
            startActivity(Intent(this, PaymentMethodsActivity::class.java))
        }
        findViewById<View>(R.id.menuSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<View>(R.id.menuHelp).setOnClickListener {
            startActivity(Intent(this, HelpActivity::class.java))
        }
        findViewById<View>(R.id.menuAbout).setOnClickListener {
            startActivity(Intent(this, AboutActivity::class.java))
        }

        findViewById<TextView>(R.id.btnLogout).setOnClickListener {
            AccountStore.logout(this)
            Toast.makeText(this, getString(R.string.t_logout), Toast.LENGTH_SHORT).show()
            val intent = Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
        }

        setupBottomNav(TAB_PROFILE)
    }

    override fun onResume() {
        super.onResume()
        updateCartBadge()
        findViewById<TextView>(R.id.tvProfileName).text = AppPreferences.getProfileName(this)
        findViewById<TextView>(R.id.tvProfileEmail).text = AppPreferences.getProfileEmail(this)
        val isAdmin = AccountStore.isAdmin(this)
        findViewById<TextView>(R.id.tvProfileRole).text =
            getString(if (isAdmin) R.string.role_admin else R.string.role_user)
        findViewById<View>(R.id.menuAdminPanel).visibility = if (isAdmin) View.VISIBLE else View.GONE
        val avatar = findViewById<ImageView>(R.id.ivProfileAvatar)
        val path = AppPreferences.getProfileImage(this)
        val file = path?.let { File(it) }
        if (file != null && file.exists()) {
            avatar.setPadding(0, 0, 0, 0)
            avatar.setImageBitmap(ImageStorage.muatSampelBulat(file, 256))
        } else {
            val pad = (12 * resources.displayMetrics.density).toInt()
            avatar.setPadding(pad, pad, pad, pad)
            avatar.setImageResource(R.drawable.ic_profile)
        }
    }
}