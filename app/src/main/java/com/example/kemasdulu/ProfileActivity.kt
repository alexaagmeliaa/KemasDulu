package com.example.kemasdulu

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.kemasdulu.utils.AppPreferences
import com.example.kemasdulu.utils.ImageStorage
import java.io.File

class ProfileActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile_menu)

        val tvName = findViewById<TextView>(R.id.tvProfileName)
        val tvEmail = findViewById<TextView>(R.id.tvProfileEmail)
        tvName.text = AppPreferences.getProfileName(this)
        tvEmail.text = AppPreferences.getProfileEmail(this)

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
            Toast.makeText(this, getString(R.string.t_alamat_toko, com.example.kemasdulu.utils.PaymentConfig.STORE_ADDRESS), Toast.LENGTH_LONG).show()
        }
        findViewById<View>(R.id.menuPayment).setOnClickListener {
            Toast.makeText(this, getString(R.string.t_metode_aktif), Toast.LENGTH_LONG).show()
        }
        findViewById<View>(R.id.menuSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<View>(R.id.menuHelp).setOnClickListener {
            Toast.makeText(this, getString(R.string.t_support), Toast.LENGTH_LONG).show()
        }
        findViewById<View>(R.id.menuAbout).setOnClickListener {
            Toast.makeText(this, getString(R.string.t_about), Toast.LENGTH_LONG).show()
        }

        findViewById<TextView>(R.id.btnLogout).setOnClickListener {
            AppPreferences.setLoggedIn(this, false)
            Toast.makeText(this, getString(R.string.t_logout), Toast.LENGTH_SHORT).show()
            val intent = Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            }
            startActivity(intent)
            finish()
        }

        findViewById<View>(R.id.navHome).setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
            finish()
        }
        findViewById<View>(R.id.navCart).setOnClickListener {
            startActivity(Intent(this, CartActivity::class.java))
        }
        findViewById<View>(R.id.navOrders).setOnClickListener {
            startActivity(Intent(this, OrdersActivity::class.java))
            finish()
        }
        findViewById<View>(R.id.navProfile).setOnClickListener {
            // Already here
        }
    }

    override fun onResume() {
        super.onResume()
        findViewById<TextView>(R.id.tvProfileName).text = AppPreferences.getProfileName(this)
        findViewById<TextView>(R.id.tvProfileEmail).text = AppPreferences.getProfileEmail(this)
        // Segarkan foto profil setelah diubah di Edit Profile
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
