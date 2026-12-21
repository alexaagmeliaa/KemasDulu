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
import com.example.kemasdulu.models.CartStorage
import com.example.kemasdulu.utils.AccountStore
import com.example.kemasdulu.utils.AdminSettings
import com.example.kemasdulu.utils.AppPreferences
import com.example.kemasdulu.utils.AuditLog
import com.example.kemasdulu.utils.ProductStore
import com.example.kemasdulu.utils.ReminderScheduler
import java.text.NumberFormat
import java.util.Locale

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
                    // Mulai ulang dari Home (atau Panel Admin) agar seluruh layar memakai bahasa baru
                    val tujuan = if (AccountStore.isAdmin(this)) {
                        AdminDashboardActivity::class.java
                    } else {
                        HomeActivity::class.java
                    }
                    startActivity(
                        Intent(this, tujuan)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    )
                    finish()
                }
                .show()
        }

        // Tarif denda hanya bisa diubah admin.
        val layoutAdminFine = findViewById<View>(R.id.layoutAdminFine)
        if (AccountStore.isAdmin(this)) {
            layoutAdminFine.visibility = View.VISIBLE
            perbaruiTarifDenda()
            layoutAdminFine.setOnClickListener { tampilkanDialogDenda() }
        } else {
            layoutAdminFine.visibility = View.GONE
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

    /** Stok kembali ke 5 + hapus pesanan, draft, dan keranjang semua akun. */
    private fun resetDataDemo() {
        val allProducts = ProductStore.getAll(this).map { it.nama }
        AppPreferences.resetAllStock(this, allProducts)
        AppPreferences.resetAllUserData(this)
        CartStorage.items.clear()
        ReminderScheduler.refresh(this)
        Toast.makeText(this, getString(R.string.s_demo_reset_all), Toast.LENGTH_LONG).show()
    }

    private fun perbaruiTarifDenda() {
        findViewById<TextView>(R.id.tvAdminFineValue).text =
            getString(R.string.admin_fine_value, formatRupiah(AdminSettings.getDendaPerHari(this)))
    }

    private fun tampilkanDialogDenda() {
        val isi = layoutInflater.inflate(R.layout.dialog_admin_input, null)
        val etInput = isi.findViewById<EditText>(R.id.etAdminInput)
        val tvHint = isi.findViewById<TextView>(R.id.tvAdminInputHint)
        val tvError = isi.findViewById<TextView>(R.id.tvAdminInputError)

        tvHint.text = getString(R.string.admin_fine_hint)
        etInput.hint = getString(R.string.admin_fine_hint)
        etInput.inputType = android.text.InputType.TYPE_CLASS_NUMBER
        etInput.setText(AdminSettings.getDendaPerHari(this).toString())

        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.admin_fine_title)
            .setView(isi)
            .setNegativeButton(R.string.admin_cancel, null)
            .setPositiveButton(R.string.admin_save, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val nilai = etInput.text.toString().toIntOrNull()
                if (nilai == null || nilai < 0 || nilai > 1_000_000) {
                    tvError.text = getString(R.string.admin_fine_invalid)
                    tvError.visibility = View.VISIBLE
                    return@setOnClickListener
                }
                AdminSettings.setDendaPerHari(this, nilai)
                AuditLog.catat(this, getString(R.string.audit_fine_changed), formatRupiah(nilai))
                perbaruiTarifDenda()
                Toast.makeText(this, getString(R.string.admin_fine_saved), Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun formatRupiah(angka: Int): String {
        val format = NumberFormat.getNumberInstance(Locale("in", "ID"))
        return "Rp ${format.format(angka)}"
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
                    !AccountStore.verifyCurrentPassword(this, lama) -> getString(R.string.pw_err_old)
                    baru.length < 6 -> getString(R.string.pw_err_short)
                    baru != ulang -> getString(R.string.pw_err_match)
                    else -> null
                }

                if (pesan != null) {
                    error.text = pesan
                    error.visibility = View.VISIBLE
                } else {
                    AccountStore.changePassword(this, lama, baru)
                    Toast.makeText(this, getString(R.string.t_password_diubah), Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                }
            }
        }
        dialog.show()
    }
}