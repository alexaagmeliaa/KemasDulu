package com.example.kemasdulu

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import com.example.kemasdulu.utils.AccountStore
import com.example.kemasdulu.utils.AuditLog
import com.example.kemasdulu.utils.BannerStore
import com.example.kemasdulu.utils.ImageStorage

/** Admin: mengatur banner promo yang tampil di halaman Beranda. */
class AdminBannersActivity : BaseActivity() {

    private val gambarBawaan = listOf(
        R.drawable.home_banner,
        R.drawable.slider1_home,
        R.drawable.slider2_home,
        R.drawable.slider3_home
    )

    private var pendingBannerIndex: Int? = null

    private val pilihBanner =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            val index = pendingBannerIndex ?: return@registerForActivityResult
            pendingBannerIndex = null
            if (uri == null) return@registerForActivityResult

            val path = ImageStorage.simpanGambarBanner(this, uri)
            if (path == null) {
                Toast.makeText(this, getString(R.string.admin_banner_image_failed), Toast.LENGTH_SHORT).show()
                return@registerForActivityResult
            }
            BannerStore.setGambar(this, index, path)
            AuditLog.catat(
                this,
                getString(R.string.audit_banner_changed),
                getString(R.string.admin_banner_n, index + 1)
            )
            renderBanners()
            Toast.makeText(this, getString(R.string.admin_banner_image_saved), Toast.LENGTH_SHORT).show()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccountStore.isAdmin(this)) {
            Toast.makeText(this, getString(R.string.admin_access_denied), Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        setContentView(R.layout.activity_admin_banners)

        findViewById<ImageView>(R.id.btnBackAdminBanners).setOnClickListener { finish() }
        findViewById<View>(R.id.btnAdminResetBanners).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle(R.string.admin_banners_reset_title)
                .setMessage(R.string.admin_banners_reset_msg)
                .setNegativeButton(R.string.admin_cancel, null)
                .setPositiveButton(R.string.admin_confirm) { _, _ ->
                    BannerStore.reset(this)
                    AuditLog.catat(this, getString(R.string.audit_banner_changed), "-")
                    renderBanners()
                    Toast.makeText(this, getString(R.string.admin_banners_reset_done), Toast.LENGTH_SHORT).show()
                }
                .show()
        }

        renderBanners()
    }

    private fun renderBanners() {
        val container = findViewById<LinearLayout>(R.id.llAdminBannerList)
        container.removeAllViews()

        BannerStore.semua(this).forEach { banner ->
            val row = layoutInflater.inflate(R.layout.item_admin_banner, container, false)
            val preview = row.findViewById<ImageView>(R.id.ivAdminBannerPreview)
            val title = row.findViewById<TextView>(R.id.tvAdminBannerTitle)
            val status = row.findViewById<TextView>(R.id.tvAdminBannerStatus)
            val switch = row.findViewById<Switch>(R.id.switchAdminBanner)
            val btnChange = row.findViewById<View>(R.id.btnAdminChangeBanner)

            title.text = getString(R.string.admin_banner_n, banner.index + 1)
            status.text = getString(
                if (banner.aktif) R.string.admin_banner_active else R.string.admin_banner_inactive
            )
            switch.isChecked = banner.aktif

            val bitmap = ImageStorage.muatProduk(banner.gambarUri, 512)
            if (bitmap != null) {
                preview.setImageBitmap(bitmap)
            } else {
                preview.setImageResource(gambarBawaan.getOrElse(banner.index) { R.drawable.home_banner })
            }

            switch.setOnCheckedChangeListener { _, checked ->
                BannerStore.setAktif(this, banner.index, checked)
                status.text = getString(
                    if (checked) R.string.admin_banner_active else R.string.admin_banner_inactive
                )
                AuditLog.catat(
                    this,
                    getString(R.string.audit_banner_changed),
                    "${getString(R.string.admin_banner_n, banner.index + 1)}: " +
                            getString(
                                if (checked) R.string.admin_banner_active else R.string.admin_banner_inactive
                            )
                )
            }

            btnChange.setOnClickListener {
                pendingBannerIndex = banner.index
                pilihBanner.launch("image/*")
            }

            container.addView(row)
        }
    }
}
