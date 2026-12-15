package com.example.iot

import java.io.Serializable

data class EventoAcceso(
    val id: Int,
    var sensorId: Int,
    var userId: Int?,
    var tipoEvento: String,
    var fechaHora: String,
    var resultado: ResultadoAcceso
) : Serializable
