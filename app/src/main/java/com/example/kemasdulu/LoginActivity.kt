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
import androidx.appcompat.app.AppCompatActivity
import com.example.kemasdulu.utils.AppPreferences
import com.example.kemasdulu.utils.PasswordUtils

class LoginActivity : BaseActivity() {

    private var isRegister = false
    private var passwordTerlihat = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)
        setupLoginRegister()
    }

    private fun setupLoginRegister() {
        val etName = findViewById<EditText>(R.id.etName)
        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPhone = findViewById<EditText>(R.id.etPhone)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnTogglePassword = findViewById<ImageView>(R.id.btnTogglePassword)

        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val tvSwitch = findViewById<TextView>(R.id.tvSwitch)
        val tvTitle = findViewById<TextView>(R.id.tvTitle)
        val tvSubtitle = findViewById<TextView>(R.id.tvSubtitle)

        val prefs = getSharedPreferences("kemasdulu_auth", MODE_PRIVATE)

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

        // 2. Mengatur tampilan Login <-> Register
        fun updateScreen() {
            etName.visibility = if (isRegister) View.VISIBLE else View.GONE
            etPhone.visibility = if (isRegister) View.VISIBLE else View.GONE

            etName.error = null
            etEmail.error = null
            etPhone.error = null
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

        // 3. Klik teks bawah untuk pindah Login <-> Register
        tvSwitch.setOnClickListener {
            isRegister = !isRegister
            updateScreen()
        }

        // 4. Klik tombol Login / Daftar
        btnLogin.setOnClickListener {
            val name = etName.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val phone = etPhone.text.toString().trim()
            val password = etPassword.text.toString()

            if (isRegister) {
                val errorList = mutableListOf<String>()

                if (name.isEmpty()) {
                    etName.error = "Nama Pengguna wajib diisi"
                    errorList.add(getString(R.string.d_err_nama))
                }
                if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                    etEmail.error = "Email tidak valid"
                    errorList.add(getString(R.string.d_err_email))
                }
                if (phone.isEmpty() || phone.length < 9) {
                    etPhone.error = "Nomor telepon minimal 9 digit"
                    errorList.add(getString(R.string.d_err_telepon))
                }
                if (password.length < 6) {
                    etPassword.error = "Password minimal 6 karakter"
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
                prefs.edit()
                    .putBoolean("has_account", true)
                    .putString("user_name", name)
                    .putString("user_email", email)
                    .putString("user_phone", phone)
                    .putString("user_password", PasswordUtils.encode(password))
                    .apply()

                isRegister = false
                updateScreen()
                etEmail.setText(email)
                etPassword.setText("")

            } else {
                if (email.isEmpty() || password.isEmpty()) {
                    AlertDialog.Builder(this)
                        .setTitle(getString(R.string.d_login_gagal))
                        .setMessage(getString(R.string.d_login_kosong))
                        .setPositiveButton("OK", null)
                        .show()
                    return@setOnClickListener
                }

                // Cek apakah sudah pernah Register di perangkat ini
                if (!prefs.getBoolean("has_account", false)) {
                    AlertDialog.Builder(this)
                        .setTitle(getString(R.string.d_akun_belum))
                        .setMessage(getString(R.string.d_akun_belum_msg))
                        .setPositiveButton(getString(R.string.d_daftar_sekarang)) { _, _ ->
                            isRegister = true
                            updateScreen()
                        }
                        .setNegativeButton(getString(R.string.d_batal), null)
                        .show()
                    return@setOnClickListener
                }

                // Cocokkan email & password dengan data Register
                val savedEmail = prefs.getString("user_email", "")
                if (!email.equals(savedEmail, ignoreCase = true) || !PasswordUtils.verify(this, password)) {
                    AlertDialog.Builder(this)
                        .setTitle(getString(R.string.d_login_gagal))
                        .setMessage(getString(R.string.d_login_salah))
                        .setPositiveButton(getString(R.string.d_coba_lagi), null)
                        .show()
                    return@setOnClickListener
                }

                AppPreferences.setLoggedIn(this, true)
                Toast.makeText(this, getString(R.string.t_login_berhasil), Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, HomeActivity::class.java))
                finish()
            }
        }

        updateScreen()
    }
}