package com.example.iot

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class UserManagementMenuActivity : AppCompatActivity(), NetworkMonitor.ConnectivityListener {

    private lateinit var btnIngresarUsuarios: AppCompatButton
    private lateinit var btnListarUsuarios: AppCompatButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_user_management_menu)

        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener { finish() }

        btnIngresarUsuarios = findViewById(R.id.btnIngresarUsuarios)
        btnListarUsuarios = findViewById(R.id.btnListarUsuarios)

        btnIngresarUsuarios.setOnClickListener {
            val intent = Intent(this, AdminRegisterUserActivity::class.java)
            startActivity(intent)
        }

        btnListarUsuarios.setOnClickListener {
            val intent = Intent(this, UserListActivity::class.java)
            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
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
}
