package com.example.iot

import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AccessHistoryActivity : AppCompatActivity(), NetworkMonitor.ConnectivityListener {

    private lateinit var etFilterDate: EditText
    private lateinit var spinnerFilterResult: Spinner
    private lateinit var tvLastUpdate: TextView
    private lateinit var rvEvents: RecyclerView
    private lateinit var tvEmpty: TextView

    private lateinit var adapter: AccessEventAdapter
    private val eventRepo by lazy { AccessEventRepository(this) }
    private val sensorRepo by lazy { RfidSensorRepository(this) }
    private val userRepo by lazy { LocalUserRepository(this) }

    private var allEvents: List<EventoAcceso> = emptyList()
    private val departmentId = SessionManager.getDepartmentId()

    private val handler = Handler(Looper.getMainLooper())
    private val pollRunnable = object : Runnable {
        override fun run() {
            fetchEventsFromAws()
            handler.postDelayed(this, 5000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_access_history)

        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener { finish() }

        etFilterDate = findViewById(R.id.etFilterDate)
        spinnerFilterResult = findViewById(R.id.spinnerFilterResult)
        tvLastUpdate = findViewById(R.id.tvLastUpdate)
        rvEvents = findViewById(R.id.rvEvents)
        tvEmpty = findViewById(R.id.tvEmpty)

        rvEvents.layoutManager = LinearLayoutManager(this)
        adapter = AccessEventAdapter(emptyList(), sensorRepo, userRepo)
        rvEvents.adapter = adapter

        val results = arrayOf("TODOS", "PERMITIDO", "DENEGADO")
        spinnerFilterResult.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, results)
        spinnerFilterResult.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                applyFilters()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        etFilterDate.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                applyFilters()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        loadLocalEvents()
    }

    override fun onResume() {
        super.onResume()
        handler.post(pollRunnable)
        NetworkMonitor.registerListener(this)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(pollRunnable)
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

    private fun loadLocalEvents() {
        allEvents = eventRepo.getAllEvents()
        applyFilters()
        updateLastUpdateTime()
    }

    private fun fetchEventsFromAws() {
        Thread {
            val result = ApiClient.listAccessEvents(departmentId)
            runOnUiThread {
                if (result.success && result.data != null) {
                    val arr = result.data.optJSONArray("eventos")
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val item = arr.getJSONObject(i)
                            val sId = item.optInt("sensor_id", 1)
                            val uId = if (item.has("usuario_id") && !item.isNull("usuario_id")) item.optInt("usuario_id") else null
                            val tipo = item.optString("tipo_evento", "ACCESO_VALIDO")
                            val fecha = item.optString("fecha_hora", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()))
                            val resStr = item.optString("resultado", "PERMITIDO")

                            val resultado = try { ResultadoAcceso.valueOf(resStr) } catch (e: Exception) { ResultadoAcceso.DENEGADO }

                            // Registrar localmente si no existe
                            val existing = eventRepo.getAllEvents().any { it.sensorId == sId && it.fechaHora == fecha && it.tipoEvento == tipo }
                            if (!existing) {
                                eventRepo.logEvent(sId, uId, tipo, resultado)
                            }
                        }
                    }
                }
                loadLocalEvents()
            }
        }.start()
    }

    private fun applyFilters() {
        val dateQuery = etFilterDate.text.toString().trim()
        val resultFilter = spinnerFilterResult.selectedItem?.toString() ?: "TODOS"

        val filtered = allEvents.filter { event ->
            val matchDate = dateQuery.isEmpty() || event.fechaHora.contains(dateQuery, ignoreCase = true)
            val matchResult = resultFilter == "TODOS" || event.resultado.name.equals(resultFilter, ignoreCase = true)
            matchDate && matchResult
        }

        adapter.updateEvents(filtered)
        if (filtered.isEmpty()) {
            tvEmpty.visibility = View.VISIBLE
            rvEvents.visibility = View.GONE
        } else {
            tvEmpty.visibility = View.GONE
            rvEvents.visibility = View.VISIBLE
        }
    }

    private fun updateLastUpdateTime() {
        val time = SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault()).format(Date())
        tvLastUpdate.text = "Última actualización: $time"
    }
}
