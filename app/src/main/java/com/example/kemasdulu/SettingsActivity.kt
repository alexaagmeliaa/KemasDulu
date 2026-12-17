package com.example.kemasdulu

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.kemasdulu.utils.AppPreferences
import com.example.kemasdulu.utils.PasswordUtils
import com.example.kemasdulu.utils.ReminderScheduler

class SettingsActivity : BaseActivity() {

    private val izinNotifikasi = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { diizinkan ->
        if (!diizinkan) {
            Toast.makeText(this, getString(R.string.s_notif_izin_ditolak), Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        findViewById<ImageView>(R.id.btnBackSettings).setOnClickListener { finish() }

        val switchNotif = findViewById<Switch>(R.id.switchNotif)
        switchNotif.isChecked = AppPreferences.getNotifReminder(this)
        if (switchNotif.isChecked) mintaIzinNotifikasiJikaPerlu()

        switchNotif.setOnCheckedChangeListener { _, isChecked ->
            AppPreferences.setNotifReminder(this, isChecked)
            ReminderScheduler.refresh(this)
            if (isChecked) mintaIzinNotifikasiJikaPerlu()
            Toast.makeText(
                this,
                getString(if (isChecked) R.string.s_notif_on else R.string.s_notif_off),
                Toast.LENGTH_SHORT
            ).show()
        }

        findViewById<Button>(R.id.btnTestReminder).setOnClickListener {
            if (!AppPreferences.getNotifReminder(this)) {
                Toast.makeText(this, getString(R.string.s_test_off), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            mintaIzinNotifikasiJikaPerlu()
            ReminderScheduler.scheduleTest(this)
            Toast.makeText(this, getString(R.string.s_test_dijadwalkan), Toast.LENGTH_LONG).show()
        }

        findViewById<View>(R.id.layoutChangePassword).setOnClickListener {
            tampilkanUbahPassword()
        }

        val tvLang = findViewById<TextView>(R.id.tvCurrentLanguage)
        tvLang.text = AppPreferences.getLanguage(this)

        findViewById<View>(R.id.layoutLanguage).setOnClickListener {
            val languages = arrayOf("Bahasa Indonesia", "English")
            val current = if (AppPreferences.getLanguage(this) == "English") 1 else 0
            AlertDialog.Builder(this)
                .setTitle("Pilih Bahasa / Choose Language")
                .setSingleChoiceItems(languages, current) { dialog, which ->
                    val selected = languages[which]
                    AppPreferences.setLanguage(this, selected)
                    dialog.dismiss()
                    // Mulai ulang dari Home agar seluruh layar memakai bahasa baru
                    startActivity(
                        Intent(this, HomeActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    )
                    finish()
                }
                .show()
        }

        findViewById<Button>(R.id.btnResetDemoData).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle(getString(R.string.s_reset_title))
                .setMessage(getString(R.string.s_reset_msg))
                .setNegativeButton(getString(R.string.s_batal), null)
                .setPositiveButton(getString(R.string.s_reset_ya)) { _, _ -> resetDataDemo() }
                .show()
        }
    }

    private fun mintaIzinNotifikasiJikaPerlu() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            izinNotifikasi.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    /** Stok kembali ke 5 + hapus riwayat order & draft checkout milik akun yang sedang aktif. */
    private fun resetDataDemo() {
        val allProducts = listOf(
            "Naturehike Cloud Up 2", "Eiger Bayan 2P", "Snow Peak Land Nest", "Eiger X-Santalum", "Naturehike Cape", "Eiger Novus Guardian",
            "Salomon ADV SKIN 5", "adidas Terrex Multi Climacool 5L", "Osprey Sportlite 20", "Osprey Hikelite 26", "Osprey Atmos AG 50", "Osprey Kestrel LT 65",
            "Rab Mythic Ultra", "Marmot Lithium", "Snow Peak Compact Mat", "Decathlon Forclaz MT500", "Naturehike Inflatable Pillow", "Decathlon Ultim Comfort",
            "Snow Peak GigaPower Stove 2.0", "Naturehike Snowfield G01", "Snow Peak Trek 900 Titanium", "Naturehike TrailCook Cookset", "Snow Peak GigaPower 110", "Snow Peak GigaPower 250",
            "Eiger Javelin", "Decathlon Forclaz MT900", "Eiger Monocle 350", "Decathlon Forclaz HL500 USB V3", "Salomon Quest 4 GTX", "Salomon X Ultra Alpine GTX",
            "Arc'teryx Beta AR", "Rab Kinetic 2.0",
            "Eiger Dry Bag 13L", "Naturehike Dry Bag 25L", "Eiger A11098KW", "Eiger A2448-S", "Osprey Ultralight Medium", "The North Face Pack Rain Cover",
            "Eiger Iron Crow Multy Tool", "Eiger Bishop 6119", "Paracord Product 01", "Paracord Product 02"
        )
        AppPreferences.resetAllStock(this, allProducts)
        AppPreferences.clearOrders(this)
        AppPreferences.clearCheckoutDraft(this)
        ReminderScheduler.refresh(this)
        Toast.makeText(this, getString(R.string.s_demo_reset_all), Toast.LENGTH_LONG).show()
    }

    private fun tampilkanUbahPassword() {
        val isi = layoutInflater.inflate(R.layout.dialog_change_password, null)
        val dialog = AlertDialog.Builder(this)
            .setTitle(getString(R.string.pw_title))
            .setView(isi)
            .setNegativeButton(getString(R.string.pw_cancel), null)
            .setPositiveButton(getString(R.string.pw_save), null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val lama = isi.findViewById<EditText>(R.id.etOldPassword).text.toString()
                val baru = isi.findViewById<EditText>(R.id.etNewPassword).text.toString()
                val ulang = isi.findViewById<EditText>(R.id.etConfirmPassword).text.toString()
                val error = isi.findViewById<TextView>(R.id.tvPasswordError)

                val pesan = when {
                    !PasswordUtils.verify(this, lama) -> getString(R.string.pw_err_old)
                    baru.length < 6 -> getString(R.string.pw_err_short)
                    baru != ulang -> getString(R.string.pw_err_match)
                    else -> null
                }

                if (pesan != null) {
                    error.text = pesan
                    error.visibility = View.VISIBLE
                } else {
                    PasswordUtils.save(this, baru)
                    Toast.makeText(this, getString(R.string.t_password_diubah), Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                }
            }
        }
        dialog.show()
    }
}