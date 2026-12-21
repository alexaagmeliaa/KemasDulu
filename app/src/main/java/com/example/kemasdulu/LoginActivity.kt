package com.example.kemasdulu

import android.content.Intent
import android.os.Bundle
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.example.kemasdulu.utils.AccountStore
import com.example.kemasdulu.utils.AppPreferences
import com.example.kemasdulu.utils.BirthDatePicker
import com.example.kemasdulu.utils.IdentityPreferences

class LoginActivity : BaseActivity() {

    private var isRegister = false
    private var passwordTerlihat = false

    /** Tanggal lahir terpilih saat Daftar, format yyyy-MM-dd (kosong jika belum dipilih). */
    private var birthIso: String = ""

    /** Tanggal lahir pada dialog lupa password. */
    private var birthForgotIso: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)
        setupLoginRegister()
    }

    private fun setupLoginRegister() {
        val etName = findViewById<EditText>(R.id.etName)
        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPhone = findViewById<EditText>(R.id.etPhone)
        val etNik = findViewById<EditText>(R.id.etNik)
        val tvBirth = findViewById<TextView>(R.id.tvBirth)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnTogglePassword = findViewById<ImageView>(R.id.btnTogglePassword)

        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val tvSwitch = findViewById<TextView>(R.id.tvSwitch)
        val tvTitle = findViewById<TextView>(R.id.tvTitle)
        val tvSubtitle = findViewById<TextView>(R.id.tvSubtitle)
        val tvAdminHint = findViewById<TextView>(R.id.tvAdminHint)
        val tvForgotPassword = findViewById<TextView>(R.id.tvForgotPassword)

        // 1. Toggle Visible / Invisible Password
        btnTogglePassword.setOnClickListener {
            passwordTerlihat = !passwordTerlihat
            if (passwordTerlihat) {
                etPassword.transformationMethod = HideReturnsTransformationMethod.getInstance()
                btnTogglePassword.setImageResource(R.drawable.ic_eye_open)
            } else {
                etPassword.transformationMethod = PasswordTransformationMethod.getInstance()
                btnTogglePassword.setImageResource(R.drawable.ic_eye_closed)
            }
            etPassword.setSelection(etPassword.text.length)
        }

        // 2. Kalender tanggal lahir
        tvBirth.setOnClickListener {
            BirthDatePicker.tampilkan(this, "REGISTER_BIRTH_PICKER", birthIso) { iso ->
                birthIso = iso
                tvBirth.text = BirthDatePicker.formatTampil(this, birthIso)
            }
        }

        // 3. Mengatur tampilan Login <-> Register
        fun updateScreen() {
            val modeDaftar = if (isRegister) View.VISIBLE else View.GONE
            etName.visibility = modeDaftar
            etPhone.visibility = modeDaftar
            etNik.visibility = modeDaftar
            tvBirth.visibility = modeDaftar
            tvForgotPassword.visibility = if (isRegister) View.GONE else View.VISIBLE

            etName.error = null
            etEmail.error = null
            etPhone.error = null
            etNik.error = null
            etPassword.error = null

            if (isRegister) {
                tvTitle.text = getString(R.string.login_title_daftar)
                tvSubtitle.text = getString(R.string.login_subtitle_daftar)
                btnLogin.text = getString(R.string.login_btn_daftar)
                tvSwitch.text = getString(R.string.login_switch_ke_login)
            } else {
                tvTitle.text = getString(R.string.login_title_masuk)
                tvSubtitle.text = getString(R.string.login_subtitle_masuk)
                btnLogin.text = getString(R.string.login_btn_masuk)
                tvSwitch.text = getString(R.string.login_switch_ke_daftar)
            }
        }

        // 4. Klik teks bawah untuk pindah Login <-> Register
        tvSwitch.setOnClickListener {
            isRegister = !isRegister
            updateScreen()
        }

        // 5. Klik tombol Login / Daftar
        btnLogin.setOnClickListener {
            val name = etName.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val phone = etPhone.text.toString().trim()
            val nik = etNik.text.toString().trim()
            val password = etPassword.text.toString()

            if (isRegister) {
                val errorList = mutableListOf<String>()

                if (name.isEmpty()) {
                    etName.error = getString(R.string.x_err_name)
                    errorList.add(getString(R.string.d_err_nama))
                }
                if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                    etEmail.error = getString(R.string.x_err_email)
                    errorList.add(getString(R.string.d_err_email))
                }
                if (phone.isEmpty() || phone.length < 9) {
                    etPhone.error = getString(R.string.x_err_phone)
                    errorList.add(getString(R.string.d_err_telepon))
                }
                if (nik.isEmpty()) {
                    etNik.error = getString(R.string.ep_err_nik_empty)
                    errorList.add(getString(R.string.d_err_nik))
                } else if (!IdentityPreferences.isNikValid(nik)) {
                    etNik.error = getString(R.string.ep_err_nik_format)
                    errorList.add(getString(R.string.d_err_nik))
                }
                if (!IdentityPreferences.isBirthValid(birthIso)) {
                    errorList.add(getString(R.string.d_err_birth))
                }
                if (password.length < 6) {
                    etPassword.error = getString(R.string.x_err_password)
                    errorList.add(getString(R.string.d_err_password))
                }

                if (errorList.isNotEmpty()) {
                    AlertDialog.Builder(this)
                        .setTitle(getString(R.string.d_persyaratan_title))
                        .setMessage(getString(R.string.d_persyaratan_msg, errorList.joinToString("\n")))
                        .setPositiveButton("OK", null)
                        .show()
                    return@setOnClickListener
                }

                // Register berhasil -> simpan akun & langsung kembali ke Login
                if (!AccountStore.register(this, name, email, phone, password)) {
                    AlertDialog.Builder(this)
                        .setTitle(getString(R.string.d_login_gagal))
                        .setMessage(getString(R.string.d_email_terdaftar))
                        .setPositiveButton("OK", null)
                        .show()
                    return@setOnClickListener
                }

                // NIK & tanggal lahir langsung masuk ke profil akun yang baru dibuat
                IdentityPreferences.saveFor(this, email, nik, birthIso)

                isRegister = false
                updateScreen()
                etEmail.setText(email)
                etPassword.setText("")
                etNik.setText("")
                birthIso = ""
                tvBirth.text = ""

            } else {
                if (email.isEmpty() || password.isEmpty()) {
                    AlertDialog.Builder(this)
                        .setTitle(getString(R.string.d_login_gagal))
                        .setMessage(getString(R.string.d_login_kosong))
                        .setPositiveButton("OK", null)
                        .show()
                    return@setOnClickListener
                }

                when (AccountStore.login(this, email, password)) {
                    AccountStore.LOGIN_OK -> {
                        AppPreferences.setLoggedIn(this, true)
                        Toast.makeText(this, getString(R.string.t_login_berhasil), Toast.LENGTH_SHORT).show()
                        val tujuan = if (AccountStore.isAdmin(this)) {
                            AdminDashboardActivity::class.java
                        } else {
                            HomeActivity::class.java
                        }
                        startActivity(Intent(this, tujuan))
                        finish()
                    }
                    AccountStore.LOGIN_BANNED -> {
                        AlertDialog.Builder(this)
                            .setTitle(getString(R.string.d_login_gagal))
                            .setMessage(getString(R.string.d_akun_diblokir))
                            .setPositiveButton(getString(R.string.d_coba_lagi), null)
                            .show()
                    }
                    AccountStore.LOGIN_WRONG_PASSWORD -> {
                        AlertDialog.Builder(this)
                            .setTitle(getString(R.string.d_login_gagal))
                            .setMessage(getString(R.string.d_login_salah))
                            .setPositiveButton(getString(R.string.d_coba_lagi), null)
                            .show()
                    }
                    else -> {
                        AlertDialog.Builder(this)
                            .setTitle(getString(R.string.d_akun_belum))
                            .setMessage(getString(R.string.d_akun_belum_msg))
                            .setPositiveButton(getString(R.string.d_daftar_sekarang)) { _, _ ->
                                isRegister = true
                                updateScreen()
                            }
                            .setNegativeButton(getString(R.string.d_batal), null)
                            .show()
                    }
                }
            }
        }

        // Isi cepat akun admin demo saat teks petunjuk admin diketuk.
        tvAdminHint.setOnClickListener {
            etEmail.setText(AccountStore.ADMIN_EMAIL)
            etPassword.setText(AccountStore.ADMIN_PASSWORD)
            isRegister = false
            updateScreen()
        }

        tvForgotPassword.setOnClickListener { tampilkanDialogLupaPassword() }

        updateScreen()
    }

    private fun tampilkanDialogLupaPassword() {
        birthForgotIso = ""
        val isi = layoutInflater.inflate(R.layout.dialog_forgot_password, null)
        val etEmail = isi.findViewById<EditText>(R.id.etForgotEmail)
        val etNik = isi.findViewById<EditText>(R.id.etForgotNik)
        val tvBirth = isi.findViewById<TextView>(R.id.tvForgotBirth)
        val tvError = isi.findViewById<TextView>(R.id.tvForgotError)

        tvBirth.setOnClickListener {
            BirthDatePicker.tampilkan(this, "FORGOT_BIRTH_PICKER", birthForgotIso) { iso ->
                birthForgotIso = iso
                tvBirth.text = BirthDatePicker.formatTampil(this, birthForgotIso)
            }
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle(getString(R.string.forgot_title))
            .setMessage(getString(R.string.forgot_desc))
            .setView(isi)
            .setNegativeButton(getString(R.string.d_batal), null)
            .setPositiveButton(getString(R.string.forgot_next), null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val email = etEmail.text.toString().trim()
                val nik = etNik.text.toString().trim()
                val akun = AccountStore.findByEmail(this, email)

                if (akun == null) {
                    tvError.text = getString(R.string.forgot_no_account)
                    tvError.visibility = View.VISIBLE
                    return@setOnClickListener
                }
                if (nik.isEmpty() || nik != IdentityPreferences.getNikFor(this, email) ||
                    birthForgotIso.isEmpty() ||
                    birthForgotIso != IdentityPreferences.getBirthDateFor(this, email)
                ) {
                    tvError.text = getString(R.string.forgot_error)
                    tvError.visibility = View.VISIBLE
                    return@setOnClickListener
                }

                dialog.dismiss()
                tampilkanDialogPasswordBaru(email)
            }
        }
        dialog.show()
    }

    private fun tampilkanDialogPasswordBaru(email: String) {
        val isi = layoutInflater.inflate(R.layout.dialog_new_password, null)
        val etBaru = isi.findViewById<EditText>(R.id.etNewPassword)
        val etUlang = isi.findViewById<EditText>(R.id.etConfirmPassword)
        val tvError = isi.findViewById<TextView>(R.id.tvNewPasswordError)

        val dialog = AlertDialog.Builder(this)
            .setTitle(getString(R.string.forgot_new_title))
            .setView(isi)
            .setNegativeButton(getString(R.string.d_batal), null)
            .setPositiveButton(getString(R.string.forgot_save), null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val baru = etBaru.text.toString()
                val ulang = etUlang.text.toString()
                when {
                    baru.length < 6 -> {
                        tvError.text = getString(R.string.forgot_short)
                        tvError.visibility = View.VISIBLE
                    }
                    baru != ulang -> {
                        tvError.text = getString(R.string.forgot_mismatch)
                        tvError.visibility = View.VISIBLE
                    }
                    else -> {
                        AccountStore.resetPassword(this, email, baru)
                        dialog.dismiss()
                        Toast.makeText(this, getString(R.string.forgot_success), Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
        dialog.show()
    }
}