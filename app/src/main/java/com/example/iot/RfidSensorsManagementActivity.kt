package com.example.iot

import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class RfidSensorsManagementActivity : AppCompatActivity(), NetworkMonitor.ConnectivityListener {

    private lateinit var rvSensors: RecyclerView
    private lateinit var tvEmpty: TextView
    private lateinit var btnRegisterSensor: AppCompatButton
    private lateinit var adapter: RfidSensorAdapter

    private val sensorRepository by lazy { RfidSensorRepository(this) }
    private val userRepository by lazy { LocalUserRepository(this) }
    private var sensorsList = listOf<SensorRfid>()

    private val currentUser = SessionManager.currentUser
    private val isAdmin = SessionManager.isAdmin()
    private val departmentId = SessionManager.getDepartmentId()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_rfid_sensors_management)

        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener { finish() }

        rvSensors = findViewById(R.id.rvSensors)
        tvEmpty = findViewById(R.id.tvEmpty)
        btnRegisterSensor = findViewById(R.id.btnRegisterSensor)

        rvSensors.layoutManager = LinearLayoutManager(this)
        adapter = RfidSensorAdapter(
            sensors = emptyList(),
            isAdmin = isAdmin,
            onChangeStatus = { sensor -> showChangeStatusDialog(sensor) },
            onMarkLostOrBlocked = { sensor -> showMarkLostOrBlocked(sensor) }
        )
        rvSensors.adapter = adapter

        if (isAdmin) {
            btnRegisterSensor.visibility = View.VISIBLE
            btnRegisterSensor.setOnClickListener { showRegisterSensorDialog() }
        } else {
            btnRegisterSensor.visibility = View.GONE
        }
    }

    override fun onResume() {
        super.onResume()
        loadSensors()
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

    private fun loadSensors() {
        // Cargar desde SQLite local inicialmente
        val localSensors = if (isAdmin) {
            sensorRepository.getSensorsByDepartment(departmentId)
        } else {
            sensorRepository.getAllSensors().filter { it.userId == currentUser?.id }
        }

        sensorsList = localSensors
        updateAdapterData()

        // Sincronizar / Cargar desde AWS
        val loading = AlertUtils.showLoading(this, "Sincronizando sensores con AWS...")
        Thread {
            val result = ApiClient.listSensors(if (isAdmin) departmentId else null)
            runOnUiThread {
                loading.dismissWithAnimation()
                if (result.success) {
                    val arr = result.data?.optJSONArray("sensores")
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val item = arr.getJSONObject(i)
                            val uid = item.optString("uid_mac")
                            val tipoStr = item.optString("tipo", "TARJETA")
                            val depId = item.optInt("departamento_id", departmentId)
                            val userId = if (item.has("usuario_id") && !item.isNull("usuario_id")) item.optInt("usuario_id") else null
                            val estadoStr = item.optString("estado", "ACTIVO")

                            val tipo = try { TipoSensor.valueOf(tipoStr) } catch (e: Exception) { TipoSensor.TARJETA }
                            val estado = try { EstadoSensor.valueOf(estadoStr) } catch (e: Exception) { EstadoSensor.ACTIVO }

                            val existing = sensorRepository.getAllSensors().find { it.uidMac.equals(uid, ignoreCase = true) }
                            if (existing == null) {
                                sensorRepository.insertSensor(uid, tipo, depId, userId, estado)
                            }
                        }
                        sensorsList = if (isAdmin) {
                            sensorRepository.getSensorsByDepartment(departmentId)
                        } else {
                            sensorRepository.getAllSensors().filter { it.userId == currentUser?.id }
                        }
                        updateAdapterData()
                    }
                } else {
                    if (localSensors.isEmpty()) {
                        AlertUtils.showError(this, "Error de Conexión", result.message)
                    }
                }
            }
        }.start()
    }

    private fun updateAdapterData() {
        adapter.updateSensors(sensorsList)
        if (sensorsList.isEmpty()) {
            tvEmpty.visibility = View.VISIBLE
            rvSensors.visibility = View.GONE
        } else {
            tvEmpty.visibility = View.GONE
            rvSensors.visibility = View.VISIBLE
        }
    }

    private fun showRegisterSensorDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_register_sensor, null)
        val etUidMac = dialogView.findViewById<EditText>(R.id.etUidMac)
        val spinnerTipo = dialogView.findViewById<Spinner>(R.id.spinnerTipo)
        val spinnerEstado = dialogView.findViewById<Spinner>(R.id.spinnerEstado)
        val spinnerUsuario = dialogView.findViewById<Spinner>(R.id.spinnerUsuario)

        spinnerTipo.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, TipoSensor.values())
        spinnerEstado.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, EstadoSensor.values())

        val usersInDept = userRepository.getAllUsers().filter { it.departmentId == departmentId || it.departmentId == null }
        val userNames = mutableListOf("Ninguno (Sin asociar)")
        userNames.addAll(usersInDept.map { "${it.firstName} ${it.lastName} (${it.email})" })
        spinnerUsuario.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, userNames)

        AlertDialog.Builder(this)
            .setTitle("Registrar Nuevo Sensor RFID")
            .setView(dialogView)
            .setPositiveButton("Registrar") { _, _ ->
                val uidMac = etUidMac.text.toString().trim().uppercase()
                val tipo = spinnerTipo.selectedItem as TipoSensor
                val estado = spinnerEstado.selectedItem as EstadoSensor
                val userPos = spinnerUsuario.selectedItemPosition
                val selectedUserId = if (userPos > 0 && userPos <= usersInDept.size) usersInDept[userPos - 1].id else null

                // Validaciones
                if (uidMac.isEmpty()) {
                    AlertUtils.showError(this, "Campo Inválido", "El código UID/MAC no puede estar vacío.")
                    return@setPositiveButton
                }

                // Validar duplicados en local
                val existing = sensorRepository.getAllSensors().find { it.uidMac.equals(uidMac, ignoreCase = true) }
                if (existing != null) {
                    AlertUtils.showError(this, "UID Duplicado", "Ya existe un sensor registrado con el código $uidMac.")
                    return@setPositiveButton
                }

                // Enviar a AWS (No simular si servidor falla)
                val loading = AlertUtils.showLoading(this, "Registrando en AWS...")
                Thread {
                    val result = ApiClient.registerSensor(uidMac, tipo.name, departmentId, selectedUserId, estado.name)
                    runOnUiThread {
                        loading.dismissWithAnimation()
                        if (result.success) {
                            sensorRepository.insertSensor(uidMac, tipo, departmentId, selectedUserId, estado)
                            AlertUtils.showSuccess(this, "Registro Exitoso", result.message.ifEmpty { "Sensor RFID registrado correctamente en AWS." })
                            loadSensors()
                        } else {
                            AlertUtils.showError(this, "Error de Servidor", result.message.ifEmpty { "El servidor AWS rechazó el registro del sensor." })
                        }
                    }
                }.start()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun showChangeStatusDialog(sensor: SensorRfid) {
        val states = EstadoSensor.values()
        val stateNames = states.map { it.name }.toTypedArray()
        val currentIndex = states.indexOf(sensor.estado)

        AlertDialog.Builder(this)
            .setTitle("Cambiar Estado del Sensor")
            .setSingleChoiceItems(stateNames, currentIndex) { dialog, which ->
                val newState = states[which]
                dialog.dismiss()

                AlertUtils.showConfirm(
                    this,
                    "Confirmar Cambio",
                    "¿Estás seguro de cambiar el estado del sensor ${sensor.uidMac} a ${newState.name}?"
                ) {
                    updateSensorStateOnServer(sensor.id, newState)
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun showMarkLostOrBlocked(sensor: SensorRfid) {
        AlertDialog.Builder(this)
            .setTitle("Acción Crítica sobre Sensor")
            .setMessage("Seleccione la acción para el sensor ${sensor.uidMac}:")
            .setPositiveButton("Marcar como PERDIDO") { _, _ ->
                updateSensorStateOnServer(sensor.id, EstadoSensor.PERDIDO)
            }
            .setNeutralButton("BLOQUEAR") { _, _ ->
                updateSensorStateOnServer(sensor.id, EstadoSensor.BLOQUEADO)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun updateSensorStateOnServer(sensorId: Int, nuevoEstado: EstadoSensor) {
        val loading = AlertUtils.showLoading(this, "Actualizando en AWS...")
        Thread {
            val result = ApiClient.updateSensorStatus(sensorId, nuevoEstado.name)
            runOnUiThread {
                loading.dismissWithAnimation()
                if (result.success) {
                    sensorRepository.updateSensorState(sensorId, nuevoEstado)
                    AlertUtils.showSuccess(this, "Actualización Exitosa", result.message.ifEmpty { "Estado actualizado correctamente." })
                    loadSensors()
                } else {
                    AlertUtils.showError(this, "Error de Servidor", result.message.ifEmpty { "No se pudo actualizar el estado en AWS." })
                }
            }
        }.start()
    }
}
