package com.example.iot

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainMenuActivity : AppCompatActivity(), NetworkMonitor.ConnectivityListener {

    private lateinit var tvDateTime: TextView
    private lateinit var cardCrudUser: View
    private lateinit var cardSensors: View
    private lateinit var cardRfidSensors: View
    private lateinit var cardAccessControl: View
    private lateinit var cardAccessHistory: View
    private lateinit var cardDeveloper: View
    private lateinit var btnLogout: AppCompatButton

    private val handler = Handler(Looper.getMainLooper())
    private val dateFormat = SimpleDateFormat("'Fecha/Hora:'dd-MM-yyyy, HH:mm:ss", Locale.getDefault())

    private val timeRunnable = object : Runnable {
        override fun run() {
            val currentDateTime = dateFormat.format(Date())
            tvDateTime.text = currentDateTime
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main_menu)

        tvDateTime = findViewById(R.id.tvDateTime)
        cardCrudUser = findViewById(R.id.cardCrudUser)
        cardSensors = findViewById(R.id.cardSensors)
        cardRfidSensors = findViewById(R.id.cardRfidSensors)
        cardAccessControl = findViewById(R.id.cardAccessControl)
        cardAccessHistory = findViewById(R.id.cardAccessHistory)
        cardDeveloper = findViewById(R.id.cardDeveloper)
        btnLogout = findViewById(R.id.btnLogout)

        cardCrudUser.setOnClickListener {
            val intent = Intent(this, UserManagementMenuActivity::class.java)
            startActivity(intent)
        }

        cardSensors.setOnClickListener {
            val intent = Intent(this, SensorsActivity::class.java)
            startActivity(intent)
        }

        cardRfidSensors.setOnClickListener {
            val intent = Intent(this, RfidSensorsManagementActivity::class.java)
            startActivity(intent)
        }

        cardAccessControl.setOnClickListener {
            val intent = Intent(this, ControlAccesoActivity::class.java)
            startActivity(intent)
        }

        cardAccessHistory.setOnClickListener {
            val intent = Intent(this, AccessHistoryActivity::class.java)
            startActivity(intent)
        }

        cardDeveloper.setOnClickListener {
            val intent = Intent(this, DeveloperActivity::class.java)
            startActivity(intent)
        }

        btnLogout.setOnClickListener {
            AlertUtils.showConfirm(
                context = this,
                title = "Cerrar Sesión",
                message = "¿Estás seguro de que deseas cerrar sesión?",
                confirmText = "Cerrar sesión",
                cancelText = "Cancelar"
            ) {
                val intent = Intent(this, LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                startActivity(intent)
                finish()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        handler.post(timeRunnable)
        NetworkMonitor.registerListener(this)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(timeRunnable)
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
