package com.example.kemasdulu

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.kemasdulu.models.UserAccount
import com.example.kemasdulu.utils.AccountStore

class AdminUserAdapter(
    private var items: List<UserAccount>,
    private val onClick: (UserAccount) -> Unit
) : RecyclerView.Adapter<AdminUserAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val initial: TextView = view.findViewById(R.id.tvAdminUserInitial)
        val name: TextView = view.findViewById(R.id.tvAdminUserName)
        val role: TextView = view.findViewById(R.id.tvAdminUserRole)
        val email: TextView = view.findViewById(R.id.tvAdminUserEmail)
        val banned: TextView = view.findViewById(R.id.tvAdminUserBanned)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_admin_user, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val akun = items[position]
        val context = holder.itemView.context

        holder.initial.text = akun.name.trim().firstOrNull()?.uppercase() ?: "?"

        val isSelf = akun.email.equals(AccountStore.currentEmail(context), ignoreCase = true)
        holder.name.text = akun.name
        val emailText = if (isSelf) {
            "${akun.email} • ${context.getString(R.string.admin_user_you)}"
        } else {
            akun.email
        }
        holder.email.text = emailText

        val isAdmin = akun.role == UserAccount.ROLE_ADMIN
        holder.role.text = context.getString(if (isAdmin) R.string.role_admin else R.string.role_user)
        holder.role.setBackgroundResource(
            if (isAdmin) R.drawable.bg_role_badge else R.drawable.bg_chip_off
        )
        holder.role.setTextColor(
            context.getColor(if (isAdmin) R.color.white else R.color.green_dark)
        )

        holder.banned.visibility = if (akun.banned) View.VISIBLE else View.GONE
        holder.itemView.setOnClickListener { onClick(akun) }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<UserAccount>) {
        items = newItems
        notifyDataSetChanged()
    }
}
