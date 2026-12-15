package com.example.iot

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class UserAdapter(
    private var users: List<User>,
    private val onUserClick: (User) -> Unit
) : RecyclerView.Adapter<UserAdapter.UserViewHolder>() {

    fun updateUsers(newUsers: List<User>) {
        this.users = newUsers
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_user, parent, false)
        return UserViewHolder(view)
    }

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        val user = users[position]
        holder.bind(user, position + 1)
    }

    override fun getItemCount(): Int = users.size

    inner class UserViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvUserName: TextView = itemView.findViewById(R.id.tvUserName)
        private val tvUserEmail: TextView = itemView.findViewById(R.id.tvUserEmail)
        private val viewSyncDot: View = itemView.findViewById(R.id.viewSyncDot)
        private val tvSyncStatus: TextView = itemView.findViewById(R.id.tvSyncStatus)

        fun bind(user: User, index: Int) {
            tvUserName.text = "$index ${user.fullName}"
            tvUserEmail.text = user.email

            if (user.isSynced) {
                viewSyncDot.setBackgroundResource(R.drawable.bg_sync_dot_green)
                tvSyncStatus.text = "Sincronizado"
                tvSyncStatus.setTextColor(Color.parseColor("#16A34A"))
            } else {
                viewSyncDot.setBackgroundResource(R.drawable.bg_sync_dot_orange)
                val opName = when (user.pendingOperation) {
                    "INSERT" -> "Pendiente (Crear)"
                    "UPDATE" -> "Pendiente (Modificar)"
                    "DELETE" -> "Pendiente (Eliminar)"
                    else -> "Pendiente de sincronizar"
                }
                tvSyncStatus.text = opName
                tvSyncStatus.setTextColor(Color.parseColor("#D97706"))
            }

            itemView.setOnClickListener {
                onUserClick(user)
            }
        }
    }
}
