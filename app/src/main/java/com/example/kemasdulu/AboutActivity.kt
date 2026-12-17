package com.example.kemasdulu

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.example.kemasdulu.utils.PaymentConfig

class AboutActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_about)

        findViewById<ImageView>(R.id.btnBackAbout).setOnClickListener { finish() }

        findViewById<TextView>(R.id.tvAboutVersion).text =
            getString(R.string.about_version, ambilVersiAplikasi())

        // Sumber alamat sama dengan Checkout: PaymentConfig.STORE_ADDRESS
        findViewById<TextView>(R.id.tvAboutAddress).text = PaymentConfig.STORE_ADDRESS

        findViewById<Button>(R.id.btnAboutMaps).setOnClickListener { bukaGoogleMaps() }
        findViewById<Button>(R.id.btnAboutTerms).setOnClickListener { tampilkanSyaratLengkap() }
    }

    /** Versi dibaca dari aplikasi (versionName di build.gradle), bukan ditulis manual. */
    private fun ambilVersiAplikasi(): String {
        return try {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(packageName, 0).versionName ?: "1.0"
        } catch (e: PackageManager.NameNotFoundException) {
            "1.0"
        }
    }

    private fun bukaGoogleMaps() {
        val encodedAddress = Uri.encode(PaymentConfig.STORE_ADDRESS)
        val uri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$encodedAddress")
        val keAplikasiMaps = Intent(Intent.ACTION_VIEW, uri).setPackage("com.google.android.apps.maps")
        try {
            if (keAplikasiMaps.resolveActivity(packageManager) != null) {
                startActivity(keAplikasiMaps)
            } else {
                startActivity(Intent(Intent.ACTION_VIEW, uri))
            }
        } catch (e: Exception) {
            Toast.makeText(this, getString(R.string.t_tidak_ada_app_lokasi), Toast.LENGTH_SHORT).show()
        }
    }

    /** Menampilkan S&K lengkap, memakai layout & teks yang sama dengan dialog di Checkout. */
    private fun tampilkanSyaratLengkap() {
        val isi = layoutInflater.inflate(R.layout.dialog_terms, null)
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.d_sk_title))
            .setView(isi)
            .setPositiveButton(getString(R.string.d_tutup), null)
            .show()
    }
}