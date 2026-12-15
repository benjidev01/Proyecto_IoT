package com.example.iot

import java.io.Serializable

data class User(
    val id: Int,
    var firstName: String,
    var lastName: String,
    var email: String,
    var password: String,
    var departmentId: Int? = null,
    var role: RolUsuario = RolUsuario.OPERADOR,
    var status: EstadoUsuario = EstadoUsuario.ACTIVO,
    var isSynced: Boolean = true,
    var pendingOperation: String = "NONE"
) : Serializable {
    val fullName: String
        get() = "$firstName $lastName"
}
