package com.example.iot

object SessionManager {
    var currentUser: User? = User(
        id = 1,
        firstName = "Jorge Luis",
        lastName = "Cortes Gallardo",
        email = "jorge.cortes@example.com",
        password = "Password123!",
        departmentId = 1,
        role = RolUsuario.ADMINISTRADOR,
        status = EstadoUsuario.ACTIVO
    )

    fun isAdmin(): Boolean {
        return currentUser?.role == RolUsuario.ADMINISTRADOR
    }

    fun getDepartmentId(): Int {
        return currentUser?.departmentId ?: 1
    }
}
