package com.example.iot

import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ControlAccesoActivity : AppCompatActivity(), NetworkMonitor.ConnectivityListener {

    private lateinit var tvBarrierState: TextView
    private lateinit var tvNodeMcuStatus: TextView
    private lateinit var btnOpenBarrier: AppCompatButton
    private lateinit var btnCloseBarrier: AppCompatButton
    private lateinit var tvLastEvent: TextView

    private val accessEventRepository by lazy { AccessEventRepository(this) }
    private val currentUser = SessionManager.currentUser
    private var isBarrierOpen = false
    private var isOperationInProgress = false

    private val handler = Handler(Looper.getMainLooper())
    private val statusPollRunnable = object : Runnable {
        override fun run() {
            checkBarrierAndDeviceStatus()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_control_acceso)

        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener { finish() }

        tvBarrierState = findViewById(R.id.tvBarrierState)
        tvNodeMcuStatus = findViewById(R.id.tvNodeMcuStatus)
        btnOpenBarrier = findViewById(R.id.btnOpenBarrier)
        btnCloseBarrier = findViewById(R.id.btnCloseBarrier)
        tvLastEvent = findViewById(R.id.tvLastEvent)

        // Seguridad: Verificar si el usuario está autorizado para controlar la barrera
        if (currentUser == null || currentUser.status != EstadoUsuario.ACTIVO) {
            AlertUtils.showError(this, "Acceso No Autorizado", "Su usuario no está activo o autorizado para controlar el acceso.") {
                finish()
            }
            return
        }

        btnOpenBarrier.setOnClickListener {
            confirmAndExecuteAction("ABRIR", "APERTURA_MANUAL_APP")
        }

        btnCloseBarrier.setOnClickListener {
            confirmAndExecuteAction("CERRAR", "CIERRE_MANUAL_APP")
        }

        updateBarrierUI(false, "Desconocido")
        loadLastEvent()
    }

    override fun onResume() {
        super.onResume()
        checkBarrierAndDeviceStatus()
        NetworkMonitor.registerListener(this)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(statusPollRunnable)
        NetworkMonitor.unregisterListener(this)
    }

    override fun onConnectivityChanged(isConnected: Boolean) {
        val viewConnDot = findViewById<View>(R.id.viewConnDot)
        val tvConnStatus = findViewById<TextView>(R.id.tvConnStatus)

        if (isConnected) {
            viewConnDot?.setBackgroundResource(R.drawable.bg_sync_dot_green)
            tvConnStatus?.text = "Conectado con AWS / App"
            tvConnStatus?.setTextColor(Color.parseColor("#16A34A"))
        } else {
            viewConnDot?.setBackgroundResource(R.drawable.bg_sync_dot_orange)
            tvConnStatus?.text = "Sin conexión - Modo offline"
            tvConnStatus?.setTextColor(Color.parseColor("#D97706"))
        }
    }

    private fun checkBarrierAndDeviceStatus() {
        Thread {
            val result = ApiClient.getBarrierStatus()
            runOnUiThread {
                if (result.success && result.data != null) {
                    val estado = result.data.optString("estado", "CERRADO")
                    val isOpen = estado.equals("ABIERTO", ignoreCase = true)
                    val nodeMcuConnected = result.data.optBoolean("conectado_nodemcu", true)

                    updateBarrierUI(isOpen, if (nodeMcuConnected) "Conectado y listo" else "Desconectado (NodeMCU sin respuesta)")
                } else {
                    tvNodeMcuStatus.text = "Dispositivo IoT (NodeMCU): Servidor AWS sin respuesta / Endpoint pendiente"
                }
                handler.postDelayed(statusPollRunnable, 10000)
            }
        }.start()
    }

    private fun confirmAndExecuteAction(accion: String, tipoEvento: String) {
        if (isOperationInProgress) return

        val title = if (accion == "ABRIR") "Abrir Barrera" else "Cerrar Barrera"
        val message = if (accion == "ABRIR") "¿Estás seguro de que deseas enviar la orden de ABRIR barrera?" else "¿Estás seguro de que deseas enviar la orden de CERRAR barrera?"

        AlertUtils.showConfirm(
            context = this,
            title = title,
            message = message,
            confirmText = "Sí, ejecutar",
            cancelText = "Cancelar"
        ) {
            executeBarrierCommand(accion, tipoEvento)
        }
    }

    private fun executeBarrierCommand(accion: String, tipoEvento: String) {
        isOperationInProgress = true
        setButtonsEnabled(false)

        val loading = AlertUtils.showLoading(this, "Enviando orden a AWS / NodeMCU...")

        Thread {
            val result = ApiClient.controlBarrier(accion, currentUser?.id)

            runOnUiThread {
                loading.dismissWithAnimation()
                isOperationInProgress = false
                setButtonsEnabled(true)

                if (result.success && result.data != null) {
                    val confirmado = result.data.optBoolean("confirmado", true)
                    val nuevoEstado = result.data.optString("estado", accion)
                    val isOpen = nuevoEstado.equals("ABIERTO", ignoreCase = true)

                    if (confirmado) {
                        // Actualizar estado visual SOLO cuando exista confirmación del dispositivo
                        updateBarrierUI(isOpen, "Confirmado por NodeMCU")

                        // Registrar evento local y UI
                        val fechaHora = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
                        tvLastEvent.text = "$tipoEvento - ${currentUser?.fullName} ($fechaHora) [EXITOSO]"

                        AlertUtils.showSuccess(
                            this,
                            "Orden Ejecutada",
                            result.message.ifEmpty { "Dispositivo IoT confirmó la acción correctamente." }
                        )
                    } else {
                        AlertUtils.showError(
                            this,
                            "Sin Confirmación del Dispositivo",
                            "El servidor AWS no recibió confirmación de movimiento del servo por parte del NodeMCU."
                        )
                    }
                } else {
                    // Mostrar error claramente si el dispositivo está desconectado o el endpoint no responde
                    AlertUtils.showError(
                        this,
                        "Dispositivo Desconectado o Error",
                        result.message.ifEmpty { "No se pudo comunicar con el dispositivo IoT. Verifique la conexión del NodeMCU." }
                    )
                }
            }
        }.start()
    }

    private fun updateBarrierUI(isOpen: Boolean, nodeMcuStatusText: String) {
        isBarrierOpen = isOpen
        if (isOpen) {
            tvBarrierState.text = "ABIERTO"
            tvBarrierState.setBackgroundResource(R.drawable.bg_btn_green)
        } else {
            tvBarrierState.text = "CERRADO"
            tvBarrierState.setBackgroundResource(R.drawable.bg_btn_red)
        }
        tvNodeMcuStatus.text = "Dispositivo IoT (NodeMCU): $nodeMcuStatusText"
    }

    private fun setButtonsEnabled(enabled: Boolean) {
        btnOpenBarrier.isEnabled = enabled
        btnCloseBarrier.isEnabled = enabled
        btnOpenBarrier.alpha = if (enabled) 1.0f else 0.5f
        btnCloseBarrier.alpha = if (enabled) 1.0f else 0.5f
    }

    private fun loadLastEvent() {
        val events = accessEventRepository.getAllEvents()
        if (events.isNotEmpty()) {
            val last = events[0]
            tvLastEvent.text = "${last.tipoEvento} - ${last.fechaHora} [${last.resultado.name}]"
        } else {
            tvLastEvent.text = "Ningún evento reciente registrado."
        }
    }
}
