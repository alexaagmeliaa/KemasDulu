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

class LoginActivity : AppCompatActivity() {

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
                tvTitle.text = "Create Account"
                tvSubtitle.text = "Daftar sekarang dan mulai petualanganmu."
                btnLogin.text = "Daftar"
                tvSwitch.text = "Sudah punya akun? Login"
            } else {
                tvTitle.text = "Welcome Back!"
                tvSubtitle.text = "Silakan login untuk melanjutkan petualanganmu."
                btnLogin.text = "Login"
                tvSwitch.text = "Belum punya akun? Daftar"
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
                    errorList.add("• Nama Pengguna belum diisi")
                }
                if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                    etEmail.error = "Email tidak valid"
                    errorList.add("• Email belum diisi atau format salah")
                }
                if (phone.isEmpty() || phone.length < 9) {
                    etPhone.error = "Nomor telepon minimal 9 digit"
                    errorList.add("• Nomor Telepon belum diisi (min. 9 digit)")
                }
                if (password.length < 6) {
                    etPassword.error = "Password minimal 6 karakter"
                    errorList.add("• Password minimal 6 karakter")
                }

                if (errorList.isNotEmpty()) {
                    AlertDialog.Builder(this)
                        .setTitle("Persyaratan Belum Lengkap")
                        .setMessage("Harap isi semua persyaratan berikut:\n\n" + errorList.joinToString("\n"))
                        .setPositiveButton("OK", null)
                        .show()
                    return@setOnClickListener
                }

                // Register berhasil -> simpan akun & langsung kembali ke Login
                prefs.edit()
                    .putBoolean("has_account", true)
                    .putString("user_name", name)
                    .putString("user_email", email)
                    .putString("user_password", password)
                    .apply()

                isRegister = false
                updateScreen()
                etEmail.setText(email)
                etPassword.setText("")

            } else {
                if (email.isEmpty() || password.isEmpty()) {
                    AlertDialog.Builder(this)
                        .setTitle("Login Gagal")
                        .setMessage("Email Address dan Password wajib diisi.")
                        .setPositiveButton("OK", null)
                        .show()
                    return@setOnClickListener
                }

                // Cek apakah sudah pernah Register di perangkat ini
                if (!prefs.getBoolean("has_account", false)) {
                    AlertDialog.Builder(this)
                        .setTitle("Akun Belum Terdaftar")
                        .setMessage("Akun Anda belum terdaftar. Silakan lakukan registrasi terlebih dahulu.")
                        .setPositiveButton("Daftar Sekarang") { _, _ ->
                            isRegister = true
                            updateScreen()
                        }
                        .setNegativeButton("Batal", null)
                        .show()
                    return@setOnClickListener
                }

                // Cocokkan email & password dengan data Register
                val savedEmail = prefs.getString("user_email", "")
                val savedPass = prefs.getString("user_password", "")
                if (!email.equals(savedEmail, ignoreCase = true) || password != savedPass) {
                    AlertDialog.Builder(this)
                        .setTitle("Login Gagal")
                        .setMessage("Email atau password salah, atau akun belum terdaftar.")
                        .setPositiveButton("Coba Lagi", null)
                        .show()
                    return@setOnClickListener
                }

                Toast.makeText(this, "Login berhasil!", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, HomeActivity::class.java))
                finish()
            }
        }

        updateScreen()
    }
}