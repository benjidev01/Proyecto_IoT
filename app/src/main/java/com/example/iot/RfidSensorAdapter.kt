package com.example.iot

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.widget.AppCompatButton
import androidx.recyclerview.widget.RecyclerView

class RfidSensorAdapter(
    private var sensors: List<SensorRfid>,
    private val isAdmin: Boolean,
    private val onChangeStatus: (SensorRfid) -> Unit,
    private val onMarkLostOrBlocked: (SensorRfid) -> Unit
) : RecyclerView.Adapter<RfidSensorAdapter.SensorViewHolder>() {

    class SensorViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvUidMac: TextView = view.findViewById(R.id.tvUidMac)
        val tvStatusBadge: TextView = view.findViewById(R.id.tvStatusBadge)
        val tvType: TextView = view.findViewById(R.id.tvType)
        val tvDepartment: TextView = view.findViewById(R.id.tvDepartment)
        val tvUser: TextView = view.findViewById(R.id.tvUser)
        val tvDates: TextView = view.findViewById(R.id.tvDates)
        val layoutAdminActions: View = view.findViewById(R.id.layoutAdminActions)
        val btnChangeStatus: AppCompatButton = view.findViewById(R.id.btnChangeStatus)
        val btnMarkLostOrBlocked: AppCompatButton = view.findViewById(R.id.btnMarkLostOrBlocked)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SensorViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_sensor, parent, false)
        return SensorViewHolder(view)
    }

    override fun onBindViewHolder(holder: SensorViewHolder, position: Int) {
        val sensor = sensors[position]
        holder.tvUidMac.text = "UID/MAC: ${sensor.uidMac}"
        holder.tvType.text = "Tipo: ${sensor.tipo.name}"
        holder.tvDepartment.text = "Departamento ID: ${sensor.departmentId ?: "N/A"}"
        holder.tvUser.text = "Usuario ID: ${sensor.userId ?: "Ninguno"}"
        holder.tvDates.text = "Alta: ${sensor.fechaAlta}" + if (sensor.fechaBaja != null) " | Baja: ${sensor.fechaBaja}" else ""

        holder.tvStatusBadge.text = sensor.estado.name
        when (sensor.estado) {
            EstadoSensor.ACTIVO -> holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_sync_dot_green)
            EstadoSensor.INACTIVO -> holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_sync_dot_orange)
            EstadoSensor.PERDIDO, EstadoSensor.BLOQUEADO -> holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_btn_red)
        }

        if (isAdmin) {
            holder.layoutAdminActions.visibility = View.VISIBLE
            holder.btnChangeStatus.setOnClickListener { onChangeStatus(sensor) }
            holder.btnMarkLostOrBlocked.setOnClickListener { onMarkLostOrBlocked(sensor) }
        } else {
            holder.layoutAdminActions.visibility = View.GONE
        }
    }

    override fun getItemCount(): Int = sensors.size

    fun updateSensors(newSensors: List<SensorRfid>) {
        sensors = newSensors
        notifyDataSetChanged()
    }
}
