package com.example.iot

import java.io.Serializable

data class Departamento(
    val id: Int,
    var numero: String,
    var torre: String,
    var descripcion: String
) : Serializable
