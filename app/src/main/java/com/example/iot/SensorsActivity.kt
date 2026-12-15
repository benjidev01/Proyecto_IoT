package com.example.iot

import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SensorsActivity : AppCompatActivity(), NetworkMonitor.ConnectivityListener {

    private lateinit var layoutHumidity: View
    private lateinit var layoutTemperature: View
    private lateinit var tvHumidityValue: TextView
    private lateinit var tvTemperatureValue: TextView
    private lateinit var tvLastUpdate: TextView
    private lateinit var ivTemperature: ImageView

    private lateinit var ivBulb: ImageView
    private lateinit var tvBulbState: TextView
    private lateinit var ivFlashlight: ImageView
    private lateinit var tvFlashlightState: TextView

    private var isBulbOn = true
    private var isFlashlightOn = false

    private val cameraManager by lazy { getSystemService(CAMERA_SERVICE) as CameraManager }
    private var cameraId: String? = null

    private val handler = Handler(Looper.getMainLooper())
    private val updateRunnable = object : Runnable {
        override fun run() {
            fetchSensorData()
        }
    }

    private val url = "https://www.pnk.cl/muestra_datos.php"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sensors)

        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener { finish() }

        layoutHumidity = findViewById(R.id.layoutHumidity)
        layoutTemperature = findViewById(R.id.layoutTemperature)
        tvHumidityValue = findViewById(R.id.tvHumidityValue)
        tvTemperatureValue = findViewById(R.id.tvTemperatureValue)
        tvLastUpdate = findViewById(R.id.tvLastUpdate)
        ivTemperature = findViewById(R.id.ivTemperature)

        ivBulb = findViewById(R.id.ivBulb)
        tvBulbState = findViewById(R.id.tvBulbState)
        ivFlashlight = findViewById(R.id.ivFlashlight)
        tvFlashlightState = findViewById(R.id.tvFlashlightState)

        // Inicializar estado visual de linterna
        ivFlashlight.setImageResource(R.drawable.ic_flashlight_off)
        tvFlashlightState.text = "Apagada"

        // Detectar cámara con flash disponible
        initCameraFlash()

        // Carga inicial al abrir la pantalla
        fetchSensorData()

        // Permitir refrescar al tocar los datos de sensores manualmente
        layoutHumidity.setOnClickListener {
            fetchSensorData()
        }
        layoutTemperature.setOnClickListener {
            fetchSensorData()
        }

        // Control interactivo ampolleta
        ivBulb.setOnClickListener {
            toggleBulb()
        }

        // Control interactivo linterna física
        ivFlashlight.setOnClickListener {
            toggleFlashlight()
        }
    }

    private fun initCameraFlash() {
        try {
            for (id in cameraManager.cameraIdList) {
                val characteristics = cameraManager.getCameraCharacteristics(id)
                val flashAvailable = characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) ?: false
                if (flashAvailable) {
                    cameraId = id
                    break
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onResume() {
        super.onResume()
        // Iniciar actualización periódica al estar activo (cada 5 segundos)
        handler.postDelayed(updateRunnable, 5000)
        NetworkMonitor.registerListener(this)
    }

    override fun onPause() {
        super.onPause()
        // Detener actualizaciones periódicas y apagar linterna física por seguridad al salir
        handler.removeCallbacks(updateRunnable)
        turnOffFlashlightSafety()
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

    private fun turnOffFlashlightSafety() {
        if (isFlashlightOn && cameraId != null) {
            try {
                cameraManager.setTorchMode(cameraId!!, false)
                isFlashlightOn = false
                ivFlashlight.setImageResource(R.drawable.ic_flashlight_off)
                tvFlashlightState.text = "Apagada"
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun fetchSensorData() {
        val queue = Volley.newRequestQueue(this)

        val jsonObjectRequest = JsonObjectRequest(
            Request.Method.GET, url, null,
            { response ->
                try {
                    val temperatura = response.optString("temperatura", "0")
                    val humedad = response.optString("humedad", "0")

                    tvTemperatureValue.text = "$temperatura°"
                    tvHumidityValue.text = "$humedad%"

                    val tempVal = temperatura.toDoubleOrNull() ?: 0.0
                    if (tempVal <= 22.0) {
                        ivTemperature.setImageResource(R.drawable.ic_temp_cold)
                    } else {
                        ivTemperature.setImageResource(R.drawable.ic_temp_hot)
                    }

                    val currentTime = SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault()).format(Date())
                    tvLastUpdate.text = "Última actualización: $currentTime"
                } catch (e: Exception) {
                    tvLastUpdate.text = "Última actualización: Error de formato"
                }

                handler.removeCallbacks(updateRunnable)
                handler.postDelayed(updateRunnable, 5000)
            },
            { error ->
                tvLastUpdate.text = "Sin conexión - Mostrando últimos valores"
                handler.removeCallbacks(updateRunnable)
                handler.postDelayed(updateRunnable, 5000)
            }
        )

        queue.add(jsonObjectRequest)
    }

    private fun toggleBulb() {
        isBulbOn = !isBulbOn
        if (isBulbOn) {
            ivBulb.setImageResource(R.drawable.ic_bulb_on)
            tvBulbState.text = "Encendida"
        } else {
            ivBulb.setImageResource(R.drawable.ic_bulb_off)
            tvBulbState.text = "Apagada"
        }
    }

    private fun toggleFlashlight() {
        if (cameraId == null) {
            AlertUtils.showError(
                this,
                "Dispositivo sin Flash",
                "No se detectó un flash de cámara disponible en este dispositivo."
            )
            return
        }

        val newState = !isFlashlightOn
        try {
            cameraManager.setTorchMode(cameraId!!, newState)
            isFlashlightOn = newState
            if (isFlashlightOn) {
                ivFlashlight.setImageResource(R.drawable.ic_flashlight_on)
                tvFlashlightState.text = "Encendida"
            } else {
                ivFlashlight.setImageResource(R.drawable.ic_flashlight_off)
                tvFlashlightState.text = "Apagada"
            }
        } catch (e: Exception) {
            AlertUtils.showError(
                this,
                "Error de Linterna",
                "No se pudo controlar el flash físico (${e.localizedMessage ?: "Cámara ocupada o no disponible"})."
            )
        }
    }
}
