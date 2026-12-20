package com.example.kemasdulu

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.kemasdulu.models.OrderModel
import com.example.kemasdulu.models.UserAccount
import com.example.kemasdulu.utils.AccountStore
import com.example.kemasdulu.utils.AdminData
import com.example.kemasdulu.utils.AppPreferences

/** Admin: daftar akun, ubah role, reset password, blokir, dan hapus akun. */
class AdminUsersActivity : BaseActivity() {

    private lateinit var adapter: AdminUserAdapter
    private var semuaAkun: List<UserAccount> = emptyList()
    private var kataKunci: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AccountStore.isAdmin(this)) {
            Toast.makeText(this, getString(R.string.admin_access_denied), Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        setContentView(R.layout.activity_admin_users)

        findViewById<ImageView>(R.id.btnBackAdminUsers).setOnClickListener { finish() }

        adapter = AdminUserAdapter(emptyList()) { akun -> tampilkanAksi(akun) }
        findViewById<RecyclerView>(R.id.rvAdminUsers).apply {
            layoutManager = LinearLayoutManager(this@AdminUsersActivity)
            adapter = this@AdminUsersActivity.adapter
        }

        findViewById<EditText>(R.id.etAdminUserSearch).addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                kataKunci = s?.toString().orEmpty()
                terapkanFilter()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    override fun onResume() {
        super.onResume()
        muatAkun()
    }

    private fun muatAkun() {
        semuaAkun = AccountStore.getAll(this)
        terapkanFilter()
    }

    private fun terapkanFilter() {
        val q = kataKunci.trim().lowercase()
        val hasil = if (q.isEmpty()) {
            semuaAkun
        } else {
            semuaAkun.filter {
                it.name.lowercase().contains(q) || it.email.lowercase().contains(q)
            }
        }
        adapter.updateData(hasil)
        findViewById<TextView>(R.id.tvAdminUserCount).text = hasil.size.toString()
        findViewById<TextView>(R.id.tvAdminUsersEmpty).visibility =
            if (hasil.isEmpty()) View.VISIBLE else View.GONE
        findViewById<RecyclerView>(R.id.rvAdminUsers).visibility =
            if (hasil.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun tampilkanAksi(akun: UserAccount) {
        val aksi = mutableListOf<Pair<String, () -> Unit>>()
        val dilindungi = akun.builtIn ||
                akun.email.equals(AccountStore.currentEmail(this), ignoreCase = true)

        if (!dilindungi) {
            if (akun.role == UserAccount.ROLE_ADMIN) {
                aksi.add(getString(R.string.admin_user_demote) to {
                    ubahRole(akun, UserAccount.ROLE_USER)
                })
            } else {
                aksi.add(getString(R.string.admin_user_promote) to {
                    ubahRole(akun, UserAccount.ROLE_ADMIN)
                })
            }
        }

        aksi.add(getString(R.string.admin_user_reset_pw) to { resetPassword(akun) })

        if (!dilindungi) {
            if (akun.banned) {
                aksi.add(getString(R.string.admin_user_unblock) to { ubahBlokir(akun, false) })
            } else {
                aksi.add(getString(R.string.admin_user_block) to { ubahBlokir(akun, true) })
            }
            aksi.add(getString(R.string.admin_user_delete) to { konfirmasiHapus(akun) })
        }

        AlertDialog.Builder(this)
            .setTitle(R.string.admin_user_manage_title)
            .setItems(aksi.map { it.first }.toTypedArray()) { _, which ->
                aksi[which].second()
            }
            .setNegativeButton(R.string.admin_close, null)
            .show()
    }

    private fun ubahRole(akun: UserAccount, role: String) {
        AccountStore.setRole(this, akun.email, role)
        Toast.makeText(this, getString(R.string.admin_user_role_changed), Toast.LENGTH_SHORT).show()
        muatAkun()
    }

    private fun ubahBlokir(akun: UserAccount, blokir: Boolean) {
        AccountStore.setBanned(this, akun.email, blokir)
        Toast.makeText(
            this,
            getString(if (blokir) R.string.admin_user_blocked else R.string.admin_user_unblocked),
            Toast.LENGTH_SHORT
        ).show()
        muatAkun()
    }

    private fun resetPassword(akun: UserAccount) {
        val isi = layoutInflater.inflate(R.layout.dialog_admin_input, null)
        val etInput = isi.findViewById<EditText>(R.id.etAdminInput)
        val tvError = isi.findViewById<TextView>(R.id.tvAdminInputError)

        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.admin_reset_pw_title)
            .setView(isi)
            .setNegativeButton(R.string.admin_cancel, null)
            .setPositiveButton(R.string.admin_save, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val baru = etInput.text.toString()
                if (baru.length < 6) {
                    tvError.text = getString(R.string.admin_reset_pw_short)
                    tvError.visibility = View.VISIBLE
                    return@setOnClickListener
                }
                AccountStore.resetPassword(this, akun.email, baru)
                Toast.makeText(
                    this,
                    getString(R.string.admin_reset_pw_done),
                    Toast.LENGTH_SHORT
                ).show()
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun konfirmasiHapus(akun: UserAccount) {
        AlertDialog.Builder(this)
            .setTitle(R.string.admin_user_delete_title)
            .setMessage(getString(R.string.admin_user_delete_msg, akun.email))
            .setNegativeButton(R.string.admin_cancel, null)
            .setPositiveButton(R.string.admin_delete) { _, _ ->
                // Kembalikan stok pesanan yang masih aktif, lalu bersihkan data akun.
                AppPreferences.getOrdersFor(this, akun.email)
                    .filter { !AdminData.isFinal(it.status) }
                    .forEach { order ->
                        AdminData.applyStatusStock(
                            this,
                            order.status,
                            OrderModel.STATUS_CANCELLED,
                            order.items
                        )
                    }
                AppPreferences.purgeUserData(this, akun.email)
                AccountStore.deleteAccount(this, akun.email)
                Toast.makeText(this, getString(R.string.admin_user_deleted), Toast.LENGTH_SHORT).show()
                muatAkun()
            }
            .show()
    }
}
