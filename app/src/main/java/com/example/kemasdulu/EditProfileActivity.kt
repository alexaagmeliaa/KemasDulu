package com.example.kemasdulu

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import com.example.kemasdulu.utils.AppPreferences
import com.example.kemasdulu.utils.BirthDatePicker
import com.example.kemasdulu.utils.IdentityPreferences
import com.example.kemasdulu.utils.ImageStorage
import com.yalantis.ucrop.UCrop
import java.io.File

class EditProfileActivity : BaseActivity() {

    private var profileImageUri: String? = null

    /** Tanggal lahir terpilih, format yyyy-MM-dd (kosong jika belum diisi). */
    private var birthIso: String = ""

    private val pickFotoLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@registerForActivityResult
        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: Exception) {
            // Sebagian provider tidak mendukung persistable permission; crop tetap jalan selama sesi ini.
        }
        mulaiCrop(uri)
    }

    private val cropLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            val hasil = UCrop.getOutput(data)
            val path = hasil?.path
            if (path != null) {
                profileImageUri = path
                findViewById<ImageView>(R.id.ivEditProfilePhoto).apply {
                    setPadding(0, 0, 0, 0)
                    setImageBitmap(ImageStorage.muatSampelBulat(File(path), 256))
                }
                Toast.makeText(this, getString(R.string.t_foto_disesuaikan), Toast.LENGTH_SHORT).show()
            }
        } else if (data != null) {
            val error = UCrop.getError(data)
            if (error != null) {
                Toast.makeText(this, getString(R.string.t_crop_gagal, error.message), Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!requireLogin()) return
        setContentView(R.layout.activity_edit_profile)

        findViewById<ImageView>(R.id.btnBackEditProfile).setOnClickListener { finish() }

        val etName = findViewById<EditText>(R.id.etEditName)
        val etEmail = findViewById<EditText>(R.id.etEditEmail)
        val etPhone = findViewById<EditText>(R.id.etEditPhone)
        val ivPhoto = findViewById<ImageView>(R.id.ivEditProfilePhoto)

        val etNik = findViewById<EditText>(R.id.etEditNik)
        val tvBirth = findViewById<TextView>(R.id.tvEditBirth)

        etName.setText(AppPreferences.getProfileName(this))
        etEmail.setText(AppPreferences.getProfileEmail(this))
        etPhone.setText(AppPreferences.getProfilePhone(this))

        // Data identitas milik akun yang sedang login (sudah terisi jika diisi saat Daftar)
        etNik.setText(IdentityPreferences.getNik(this))
        birthIso = IdentityPreferences.getBirthDate(this)
        tvBirth.text = BirthDatePicker.formatTampil(this, birthIso)

        profileImageUri = AppPreferences.getProfileImage(this)
        profileImageUri?.let { path ->
            val file = File(path)
            if (file.exists()) {
                ivPhoto.setPadding(0, 0, 0, 0)
                ivPhoto.setImageBitmap(ImageStorage.muatSampelBulat(file, 256))
            }
        }

        findViewById<Button>(R.id.btnChangePhoto).setOnClickListener {
            pickFotoLauncher.launch(arrayOf("image/*"))
        }

        tvBirth.setOnClickListener {
            BirthDatePicker.tampilkan(this, "BIRTH_PICKER", birthIso) { iso ->
                birthIso = iso
                tvBirth.text = BirthDatePicker.formatTampil(this, birthIso)
            }
        }

        findViewById<Button>(R.id.btnSaveProfile).setOnClickListener {
            val name = etName.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val phone = etPhone.text.toString().trim()
            val nik = etNik.text.toString().trim()

            if (name.isEmpty() || email.isEmpty() || phone.isEmpty()) {
                Toast.makeText(this, getString(R.string.t_field_wajib), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // ---- Validasi data identitas ----
            if (nik.isEmpty()) {
                etNik.error = getString(R.string.ep_err_nik_empty)
                etNik.requestFocus()
                return@setOnClickListener
            }
            if (!IdentityPreferences.isNikValid(nik)) {
                etNik.error = getString(R.string.ep_err_nik_format)
                etNik.requestFocus()
                return@setOnClickListener
            }
            if (birthIso.isBlank()) {
                Toast.makeText(this, getString(R.string.ep_err_birth), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (!IdentityPreferences.isBirthValid(birthIso)) {
                Toast.makeText(this, getString(R.string.ep_err_birth_range), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            AppPreferences.saveProfile(this, name, email, phone, profileImageUri)
            IdentityPreferences.save(this, nik, birthIso)
            Toast.makeText(this, getString(R.string.t_profil_diperbarui), Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    // ================= FOTO PROFIL =================

    private fun mulaiCrop(sumber: Uri) {
        val folder = File(filesDir, "profile").apply { if (!exists()) mkdirs() }
        val tujuan = File(folder, "profile_photo.jpg")

        val opsi = UCrop.Options().apply {
            setCompressionFormat(Bitmap.CompressFormat.JPEG)
            setCompressionQuality(90)
            setToolbarTitle(getString(R.string.x_crop_title))
            setToolbarColor(getColor(R.color.green_dark))
            setStatusBarColor(getColor(R.color.green_dark))
            setActiveControlsWidgetColor(getColor(R.color.green))
            setCircleDimmedLayer(true)
        }

        val intent = UCrop.of(sumber, Uri.fromFile(tujuan))
            .withAspectRatio(1f, 1f)
            .withMaxResultSize(512, 512)
            .withOptions(opsi)
            .getIntent(this)
        try {
            cropLauncher.launch(intent)
        } catch (e: Exception) {
            Toast.makeText(this, getString(R.string.t_crop_tidak_tersedia), Toast.LENGTH_SHORT).show()
        }
    }
}