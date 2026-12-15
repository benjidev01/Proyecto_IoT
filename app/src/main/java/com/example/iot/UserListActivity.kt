package com.example.iot

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class UserListActivity : AppCompatActivity(), NetworkMonitor.ConnectivityListener {

    private lateinit var etSearch: EditText
    private lateinit var rvUsers: RecyclerView
    private lateinit var tvEmpty: TextView
    private lateinit var adapter: UserAdapter

    private var allUsers: List<User> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_user_list)

        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener { finish() }

        etSearch = findViewById(R.id.etSearch)
        rvUsers = findViewById(R.id.rvUsers)
        tvEmpty = findViewById(R.id.tvEmpty)

        rvUsers.layoutManager = LinearLayoutManager(this)
        adapter = UserAdapter(emptyList()) { user ->
            val intent = Intent(this, EditUserActivity::class.java).apply {
                putExtra("EXTRA_USER_ID", user.id)
                putExtra("EXTRA_FIRST_NAME", user.firstName)
                putExtra("EXTRA_LAST_NAME", user.lastName)
                putExtra("EXTRA_EMAIL", user.email)
            }
            startActivity(intent)
        }
        rvUsers.adapter = adapter

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterUsers(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    override fun onResume() {
        super.onResume()
        loadUsers()
        NetworkMonitor.registerListener(this)
    }

    override fun onPause() {
        super.onPause()
        NetworkMonitor.unregisterListener(this)
    }

    override fun onConnectivityChanged(isConnected: Boolean) {
        val viewConnDot = findViewById<View>(R.id.viewConnDot)
        val tvConnStatus = findViewById<TextView>(R.id.tvConnStatus)

        if (isConnected) {
            viewConnDot?.setBackgroundResource(R.drawable.bg_sync_dot_green)
            tvConnStatus?.text = "Conectado"
            tvConnStatus?.setTextColor(Color.parseColor("#16A34A"))
        } else {
            viewConnDot?.setBackgroundResource(R.drawable.bg_sync_dot_orange)
            tvConnStatus?.text = "Sin conexión - Modo offline"
            tvConnStatus?.setTextColor(Color.parseColor("#D97706"))
        }
    }

    private fun loadUsers() {
        rvUsers.visibility = View.GONE
        tvEmpty.visibility = View.VISIBLE
        tvEmpty.text = "Cargando usuarios..."

        SyncWorker.enqueueSync(this)

        val localRepo = LocalUserRepository(this)
        val localUsers = localRepo.getAllUsers()
        if (localUsers.isNotEmpty()) {
            allUsers = localUsers
            filterUsers(etSearch.text.toString())
        }

        Thread {
            val result = ApiClient.listUsers()

            if (result.success) {
                val usersArray = result.data?.optJSONArray("usuarios")
                if (usersArray != null) {
                    for (i in 0 until usersArray.length()) {
                        val item = usersArray.getJSONObject(i)
                        val sId = item.getInt("id")
                        val nombres = item.optString("nombres")
                        val apellidos = item.optString("apellidos")
                        val email = item.optString("email")

                        localRepo.upsertFromServer(sId, nombres, apellidos, email)
                    }
                }
            }

            val updatedUsers = localRepo.getAllUsers()

            runOnUiThread {
                allUsers = updatedUsers
                filterUsers(etSearch.text.toString())

                if (updatedUsers.isEmpty()) {
                    tvEmpty.text = "No hay usuarios registrados."
                } else {
                    tvEmpty.visibility = View.GONE
                    rvUsers.visibility = View.VISIBLE
                }

                if (!result.success && localUsers.isEmpty()) {
                    rvUsers.visibility = View.GONE
                    tvEmpty.visibility = View.VISIBLE
                    tvEmpty.text = "No se pudieron cargar los usuarios (Sin conexión y sin datos locales)."
                    AlertUtils.showError(
                        this,
                        "Error de conexión",
                        result.message
                    )
                }
            }
        }.start()
    }

    private fun filterUsers(query: String) {
        val cleanQuery = ValidationUtils.normalize(query)

        val filtered = if (cleanQuery.isEmpty()) {
            allUsers
        } else {
            allUsers.filter { user ->
                val normalizedFirst = ValidationUtils.normalize(user.firstName)
                val normalizedLast = ValidationUtils.normalize(user.lastName)
                val normalizedFull = ValidationUtils.normalize(user.fullName)

                normalizedFirst.contains(cleanQuery) ||
                        normalizedLast.contains(cleanQuery) ||
                        normalizedFull.contains(cleanQuery)
            }
        }

        adapter.updateUsers(filtered)

        if (filtered.isEmpty()) {
            tvEmpty.visibility = View.VISIBLE
            rvUsers.visibility = View.GONE
        } else {
            tvEmpty.visibility = View.GONE
            rvUsers.visibility = View.VISIBLE
        }
    }
}
