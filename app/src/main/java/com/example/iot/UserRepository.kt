package com.example.iot

import java.util.concurrent.atomic.AtomicInteger

/**
 * In-memory repository (Singleton) to store and manage users during the app session.
 * Preloaded with 5 test users as required, respecting roles and departments.
 */
object UserRepository {
    private val nextId = AtomicInteger(6)
    private val users = mutableListOf<User>()

    init {
        // Preload test users with exact roles and department associations
        users.add(
            User(
                id = 1,
                firstName = "Jorge Luis",
                lastName = "Cortes Gallardo",
                email = "jorge.cortes@example.com",
                password = "Password123!",
                departmentId = 1,
                role = RolUsuario.ADMINISTRADOR,
                status = EstadoUsuario.ACTIVO
            )
        )
        users.add(
            User(
                id = 2,
                firstName = "Camila Andrea",
                lastName = "Morales Castro",
                email = "camila.morales@example.com",
                password = "Password123!",
                departmentId = 1,
                role = RolUsuario.OPERADOR,
                status = EstadoUsuario.ACTIVO
            )
        )
        users.add(
            User(
                id = 3,
                firstName = "Matías Ignacio",
                lastName = "Silva Rojas",
                email = "matias.silva@example.com",
                password = "Password123!",
                departmentId = 2,
                role = RolUsuario.ADMINISTRADOR,
                status = EstadoUsuario.ACTIVO
            )
        )
        users.add(
            User(
                id = 4,
                firstName = "Valentina Paz",
                lastName = "Herrera Soto",
                email = "valentina.herrera@example.com",
                password = "Password123!",
                departmentId = 2,
                role = RolUsuario.OPERADOR,
                status = EstadoUsuario.ACTIVO
            )
        )
        users.add(
            User(
                id = 5,
                firstName = "Benjamin Mauricio",
                lastName = "Fuentes Loyola",
                email = "benjamin.fuentes34@inacapmail.cl",
                password = "Password123!",
                departmentId = 3,
                role = RolUsuario.ADMINISTRADOR,
                status = EstadoUsuario.ACTIVO
            )
        )
    }

    @Synchronized
    fun getAllUsers(): List<User> {
        return users.toList()
    }

    @Synchronized
    fun getUserById(id: Int): User? {
        return users.find { it.id == id }
    }

    @Synchronized
    fun getUserByEmail(email: String): User? {
        return users.find { it.email.equals(email.trim(), ignoreCase = true) }
    }

    @Synchronized
    fun emailExists(email: String, excludeUserId: Int? = null): Boolean {
        val cleanEmail = email.trim()
        return users.any { it.email.equals(cleanEmail, ignoreCase = true) && (excludeUserId == null || it.id != excludeUserId) }
    }

    @Synchronized
    fun addUser(
        firstName: String,
        lastName: String,
        email: String,
        password: String,
        departmentId: Int? = null,
        role: RolUsuario = RolUsuario.OPERADOR,
        status: EstadoUsuario = EstadoUsuario.ACTIVO
    ): User {
        val newUser = User(
            id = nextId.getAndIncrement(),
            firstName = firstName.trim(),
            lastName = lastName.trim(),
            email = email.trim().lowercase(),
            password = password,
            departmentId = departmentId,
            role = role,
            status = status
        )
        users.add(newUser)
        return newUser
    }

    @Synchronized
    fun updateUser(
        id: Int,
        firstName: String,
        lastName: String,
        email: String,
        departmentId: Int? = null,
        role: RolUsuario? = null,
        status: EstadoUsuario? = null
    ): Boolean {
        val index = users.indexOfFirst { it.id == id }
        if (index != -1) {
            val user = users[index]
            user.firstName = firstName.trim()
            user.lastName = lastName.trim()
            user.email = email.trim().lowercase()
            departmentId?.let { user.departmentId = it }
            role?.let { user.role = it }
            status?.let { user.status = it }
            return true
        }
        return false
    }

    @Synchronized
    fun updatePassword(email: String, newPassword: String): Boolean {
        val user = getUserByEmail(email)
        return if (user != null) {
            user.password = newPassword
            true
        } else {
            false
        }
    }

    @Synchronized
    fun deleteUser(id: Int): Boolean {
        return users.removeAll { it.id == id }
    }

    @Synchronized
    fun authenticate(identifier: String, password: String): User? {
        val clean = identifier.trim()
        return users.find {
            (it.email.equals(clean, ignoreCase = true) || it.fullName.equals(clean, ignoreCase = true)) &&
                    it.password == password
        }
    }
}
