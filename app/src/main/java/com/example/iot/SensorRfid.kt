package com.example.iot

import java.io.Serializable

data class SensorRfid(
    val id: Int,
    var uidMac: String,
    var tipo: TipoSensor,
    var departmentId: Int?,
    var userId: Int?,
    var estado: EstadoSensor,
    var fechaAlta: String,
    var fechaBaja: String? = null
) : Serializable
