package com.example.iot

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class AccessEventAdapter(
    private var events: List<EventoAcceso>,
    private val sensorRepo: RfidSensorRepository,
    private val userRepo: LocalUserRepository
) : RecyclerView.Adapter<AccessEventAdapter.EventViewHolder>() {

    class EventViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvEventType: TextView = view.findViewById(R.id.tvEventType)
        val tvResultBadge: TextView = view.findViewById(R.id.tvResultBadge)
        val tvUser: TextView = view.findViewById(R.id.tvUser)
        val tvSensorInfo: TextView = view.findViewById(R.id.tvSensorInfo)
        val tvDepartment: TextView = view.findViewById(R.id.tvDepartment)
        val tvDateTime: TextView = view.findViewById(R.id.tvDateTime)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EventViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_access_event, parent, false)
        return EventViewHolder(view)
    }

    override fun onBindViewHolder(holder: EventViewHolder, position: Int) {
        val event = events[position]
        holder.tvEventType.text = event.tipoEvento

        holder.tvResultBadge.text = event.resultado.name
        when (event.resultado) {
            ResultadoAcceso.PERMITIDO -> holder.tvResultBadge.setBackgroundResource(R.drawable.bg_sync_dot_green)
            ResultadoAcceso.DENEGADO -> holder.tvResultBadge.setBackgroundResource(R.drawable.bg_btn_red)
        }

        if (event.tipoEvento.contains("MANUAL_APP")) {
            holder.tvResultBadge.setBackgroundResource(R.drawable.bg_btn_dark)
            holder.tvResultBadge.text = "MANUAL"
        }

        val sensor = sensorRepo.getAllSensors().find { it.id == event.sensorId }
        val user = if (event.userId != null) userRepo.getAllUsers().find { it.id == event.userId } else null

        holder.tvUser.text = "Usuario: ${user?.let { "${it.firstName} ${it.lastName}" } ?: "No identificado"}"
        holder.tvSensorInfo.text = "Sensor: ${sensor?.uidMac ?: "ID ${event.sensorId}"} (${sensor?.tipo?.name ?: "N/A"})"
        holder.tvDepartment.text = "Departamento ID: ${sensor?.departmentId ?: "N/A"}"
        holder.tvDateTime.text = "Fecha y Hora: ${event.fechaHora}"
    }

    override fun getItemCount(): Int = events.size

    fun updateEvents(newEvents: List<EventoAcceso>) {
        events = newEvents
        notifyDataSetChanged()
    }
}
