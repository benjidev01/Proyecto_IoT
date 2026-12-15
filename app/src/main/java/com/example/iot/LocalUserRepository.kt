package com.example.iot

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LocalUserRepository(context: Context) {
    private val dbHelper = DatabaseHelper(context)

    fun insertUser(
        servidorId: Int?,
        nombres: String,
        apellidos: String,
        email: String,
        clave: String = "Password123!",
        departmentId: Int? = null,
        role: RolUsuario = RolUsuario.OPERADOR,
        status: EstadoUsuario = EstadoUsuario.ACTIVO,
        estadoSync: Int = 0,
        operacionPendiente: String = "INSERT"
    ): Long {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val values = ContentValues().apply {
                servidorId?.let { put(DatabaseHelper.COLUMN_ID_SERVIDOR, it) }
                put(DatabaseHelper.COLUMN_NOMBRES, nombres.trim())
                put(DatabaseHelper.COLUMN_APELLIDOS, apellidos.trim())
                put(DatabaseHelper.COLUMN_EMAIL, email.trim().lowercase())
                put(DatabaseHelper.COLUMN_CLAVE, clave)
                departmentId?.let { put(DatabaseHelper.COLUMN_DEPARTAMENTO_ID, it) }
                put(DatabaseHelper.COLUMN_ROL, role.name)
                put(DatabaseHelper.COLUMN_ESTADO, status.name)
                put(DatabaseHelper.COLUMN_ESTADO_SINCRONIZACION, estadoSync)
                put(DatabaseHelper.COLUMN_OPERACION_PENDIENTE, operacionPendiente)
            }
            val idLocal = db.insertWithOnConflict(
                DatabaseHelper.TABLE_USERS,
                null,
                values,
                SQLiteDatabase.CONFLICT_REPLACE
            )

            if (estadoSync == 0) {
                val opValues = ContentValues().apply {
                    put(DatabaseHelper.COLUMN_OP_TIPO, operacionPendiente)
                    put(DatabaseHelper.COLUMN_OP_DATOS, "id_local=$idLocal, servidor_id=$servidorId, nombres=$nombres, apellidos=$apellidos, email=$email, rol=${role.name}, estado=${status.name}")
                    put(DatabaseHelper.COLUMN_OP_FECHA, SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()))
                    put(DatabaseHelper.COLUMN_OP_ESTADO, "PENDING")
                }
                db.insert(DatabaseHelper.TABLE_PENDING_OPS, null, opValues)
            }

            db.setTransactionSuccessful()
            return idLocal
        } finally {
            db.endTransaction()
        }
    }

    fun getAllUsers(): List<User> {
        val users = mutableListOf<User>()
        val db = dbHelper.readableDatabase
        val cursor: Cursor = db.query(
            DatabaseHelper.TABLE_USERS,
            null,
            null,
            null,
            null,
            null,
            "${DatabaseHelper.COLUMN_ID_LOCAL} DESC"
        )
        cursor.use {
            val idIndex = it.getColumnIndex(DatabaseHelper.COLUMN_ID_LOCAL)
            val servidorIndex = it.getColumnIndex(DatabaseHelper.COLUMN_ID_SERVIDOR)
            val nombresIndex = it.getColumnIndex(DatabaseHelper.COLUMN_NOMBRES)
            val apellidosIndex = it.getColumnIndex(DatabaseHelper.COLUMN_APELLIDOS)
            val emailIndex = it.getColumnIndex(DatabaseHelper.COLUMN_EMAIL)
            val depIndex = it.getColumnIndex(DatabaseHelper.COLUMN_DEPARTAMENTO_ID)
            val rolIndex = it.getColumnIndex(DatabaseHelper.COLUMN_ROL)
            val estadoIndex = it.getColumnIndex(DatabaseHelper.COLUMN_ESTADO)
            val syncIndex = it.getColumnIndex(DatabaseHelper.COLUMN_ESTADO_SINCRONIZACION)
            val opIndex = it.getColumnIndex(DatabaseHelper.COLUMN_OPERACION_PENDIENTE)

            while (it.moveToNext()) {
                val id = if (idIndex != -1) it.getInt(idIndex) else 0
                val servidorId = if (servidorIndex != -1 && !it.isNull(servidorIndex)) it.getInt(servidorIndex) else null
                val nombres = if (nombresIndex != -1) it.getString(nombresIndex) else ""
                val apellidos = if (apellidosIndex != -1) it.getString(apellidosIndex) else ""
                val email = if (emailIndex != -1) it.getString(emailIndex) else ""
                val departmentId = if (depIndex != -1 && !it.isNull(depIndex)) it.getInt(depIndex) else null
                val rolStr = if (rolIndex != -1 && !it.isNull(rolIndex)) it.getString(rolIndex) else RolUsuario.OPERADOR.name
                val estadoStr = if (estadoIndex != -1 && !it.isNull(estadoIndex)) it.getString(estadoIndex) else EstadoUsuario.ACTIVO.name
                val estadoSync = if (syncIndex != -1) it.getInt(syncIndex) else 1
                val opPendiente = if (opIndex != -1) it.getString(opIndex) else "NONE"

                users.add(
                    User(
                        id = servidorId ?: id,
                        firstName = nombres,
                        lastName = apellidos,
                        email = email,
                        password = "",
                        departmentId = departmentId,
                        role = try { RolUsuario.valueOf(rolStr) } catch (e: Exception) { RolUsuario.OPERADOR },
                        status = try { EstadoUsuario.valueOf(estadoStr) } catch (e: Exception) { EstadoUsuario.ACTIVO },
                        isSynced = estadoSync == 1 && opPendiente == "NONE",
                        pendingOperation = opPendiente
                    )
                )
            }
        }
        return users
    }

    fun updateUser(
        idOrServidor: Int,
        nombres: String,
        apellidos: String,
        email: String,
        departmentId: Int? = null,
        role: RolUsuario? = null,
        status: EstadoUsuario? = null
    ): Boolean {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val cursor = db.query(
                DatabaseHelper.TABLE_USERS,
                arrayOf(DatabaseHelper.COLUMN_ID_LOCAL, DatabaseHelper.COLUMN_OPERACION_PENDIENTE, DatabaseHelper.COLUMN_ID_SERVIDOR, DatabaseHelper.COLUMN_CLAVE, DatabaseHelper.COLUMN_DEPARTAMENTO_ID, DatabaseHelper.COLUMN_ROL, DatabaseHelper.COLUMN_ESTADO),
                "${DatabaseHelper.COLUMN_ID_LOCAL} = ? OR ${DatabaseHelper.COLUMN_ID_SERVIDOR} = ?",
                arrayOf(idOrServidor.toString(), idOrServidor.toString()),
                null, null, null
            )
            var localId = -1
            var currentOp = "UPDATE"
            var servidorId: Int? = null
            var claveUser = "Password123!"
            var existingDepId = departmentId
            var existingRole = role ?: RolUsuario.OPERADOR
            var existingStatus = status ?: EstadoUsuario.ACTIVO

            cursor.use {
                if (it.moveToFirst()) {
                    localId = it.getInt(0)
                    val op = it.getString(1)
                    if (op == "INSERT") {
                        currentOp = "INSERT"
                    }
                    val sIdIdx = it.getColumnIndex(DatabaseHelper.COLUMN_ID_SERVIDOR)
                    if (sIdIdx != -1 && !it.isNull(sIdIdx)) {
                        servidorId = it.getInt(sIdIdx)
                    }
                    val claveIdx = it.getColumnIndex(DatabaseHelper.COLUMN_CLAVE)
                    if (claveIdx != -1 && !it.isNull(claveIdx)) {
                        claveUser = it.getString(claveIdx) ?: "Password123!"
                    }
                    val depIdx = it.getColumnIndex(DatabaseHelper.COLUMN_DEPARTAMENTO_ID)
                    if (depIdx != -1 && !it.isNull(depIdx) && departmentId == null) {
                        existingDepId = it.getInt(depIdx)
                    }
                    val rIdx = it.getColumnIndex(DatabaseHelper.COLUMN_ROL)
                    if (rIdx != -1 && !it.isNull(rIdx) && role == null) {
                        existingRole = try { RolUsuario.valueOf(it.getString(rIdx)) } catch (e: Exception) { RolUsuario.OPERADOR }
                    }
                    val stIdx = it.getColumnIndex(DatabaseHelper.COLUMN_ESTADO)
                    if (stIdx != -1 && !it.isNull(stIdx) && status == null) {
                        existingStatus = try { EstadoUsuario.valueOf(it.getString(stIdx)) } catch (e: Exception) { EstadoUsuario.ACTIVO }
                    }
                }
            }

            if (localId == -1) {
                insertUser(null, nombres, apellidos, email, "Password123!", existingDepId, existingRole, existingStatus, 0, "INSERT")
                db.setTransactionSuccessful()
                return true
            }

            val values = ContentValues().apply {
                put(DatabaseHelper.COLUMN_NOMBRES, nombres.trim())
                put(DatabaseHelper.COLUMN_APELLIDOS, apellidos.trim())
                put(DatabaseHelper.COLUMN_EMAIL, email.trim().lowercase())
                existingDepId?.let { put(DatabaseHelper.COLUMN_DEPARTAMENTO_ID, it) }
                put(DatabaseHelper.COLUMN_ROL, existingRole.name)
                put(DatabaseHelper.COLUMN_ESTADO, existingStatus.name)
                put(DatabaseHelper.COLUMN_ESTADO_SINCRONIZACION, 0)
                put(DatabaseHelper.COLUMN_OPERACION_PENDIENTE, currentOp)
            }
            val rows = db.update(
                DatabaseHelper.TABLE_USERS,
                values,
                "${DatabaseHelper.COLUMN_ID_LOCAL} = ?",
                arrayOf(localId.toString())
            )

            if (rows > 0) {
                val opValues = ContentValues().apply {
                    put(DatabaseHelper.COLUMN_OP_TIPO, currentOp)
                    put(DatabaseHelper.COLUMN_OP_DATOS, "id_local=$localId, servidor_id=$servidorId, nombres=$nombres, apellidos=$apellidos, email=$email, rol=${existingRole.name}, estado=${existingStatus.name}")
                    put(DatabaseHelper.COLUMN_OP_FECHA, SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()))
                    put(DatabaseHelper.COLUMN_OP_ESTADO, "PENDING")
                }
                val existingOp = db.query(
                    DatabaseHelper.TABLE_PENDING_OPS,
                    arrayOf(DatabaseHelper.COLUMN_OP_ID),
                    "${DatabaseHelper.COLUMN_OP_DATOS} LIKE ? AND ${DatabaseHelper.COLUMN_OP_ESTADO} = ?",
                    arrayOf("%id_local=$localId%", "PENDING"),
                    null, null, null
                )
                existingOp.use {
                    if (it.moveToFirst()) {
                        val opId = it.getInt(0)
                        db.update(DatabaseHelper.TABLE_PENDING_OPS, opValues, "${DatabaseHelper.COLUMN_OP_ID} = ?", arrayOf(opId.toString()))
                    } else {
                        db.insert(DatabaseHelper.TABLE_PENDING_OPS, null, opValues)
                    }
                }
            }

            db.setTransactionSuccessful()
            return rows > 0
        } finally {
            db.endTransaction()
        }
    }

    fun deleteUser(idOrServidor: Int): Boolean {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val cursor = db.query(
                DatabaseHelper.TABLE_USERS,
                null,
                "${DatabaseHelper.COLUMN_ID_LOCAL} = ? OR ${DatabaseHelper.COLUMN_ID_SERVIDOR} = ?",
                arrayOf(idOrServidor.toString(), idOrServidor.toString()),
                null, null, null
            )
            var localId = -1
            var servidorId: Int? = null
            var emailUser = ""
            cursor.use {
                if (it.moveToFirst()) {
                    localId = it.getInt(it.getColumnIndexOrThrow(DatabaseHelper.COLUMN_ID_LOCAL))
                    val sIdIdx = it.getColumnIndex(DatabaseHelper.COLUMN_ID_SERVIDOR)
                    if (sIdIdx != -1 && !it.isNull(sIdIdx)) {
                        servidorId = it.getInt(sIdIdx)
                    }
                    emailUser = it.getString(it.getColumnIndexOrThrow(DatabaseHelper.COLUMN_EMAIL))
                }
            }

            if (localId == -1) {
                val opValues = ContentValues().apply {
                    put(DatabaseHelper.COLUMN_OP_TIPO, "DELETE")
                    put(DatabaseHelper.COLUMN_OP_DATOS, "servidor_id=$idOrServidor")
                    put(DatabaseHelper.COLUMN_OP_FECHA, SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()))
                    put(DatabaseHelper.COLUMN_OP_ESTADO, "PENDING")
                }
                db.insert(DatabaseHelper.TABLE_PENDING_OPS, null, opValues)
                db.setTransactionSuccessful()
                return true
            }

            val rows = db.delete(
                DatabaseHelper.TABLE_USERS,
                "${DatabaseHelper.COLUMN_ID_LOCAL} = ?",
                arrayOf(localId.toString())
            )

            if (rows > 0) {
                val opValues = ContentValues().apply {
                    put(DatabaseHelper.COLUMN_OP_TIPO, "DELETE")
                    put(DatabaseHelper.COLUMN_OP_DATOS, "id_local=$localId, servidor_id=$servidorId, email=$emailUser")
                    put(DatabaseHelper.COLUMN_OP_FECHA, SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()))
                    put(DatabaseHelper.COLUMN_OP_ESTADO, "PENDING")
                }
                db.insert(DatabaseHelper.TABLE_PENDING_OPS, null, opValues)
            }

            db.setTransactionSuccessful()
            return rows > 0
        } finally {
            db.endTransaction()
        }
    }

    fun emailExists(email: String, excludeId: Int? = null): Boolean {
        val db = dbHelper.readableDatabase
        val query = if (excludeId != null) {
            "SELECT 1 FROM ${DatabaseHelper.TABLE_USERS} WHERE ${DatabaseHelper.COLUMN_EMAIL} = ? AND ${DatabaseHelper.COLUMN_ID_LOCAL} != ? AND ${DatabaseHelper.COLUMN_ID_SERVIDOR} != ?"
        } else {
            "SELECT 1 FROM ${DatabaseHelper.TABLE_USERS} WHERE ${DatabaseHelper.COLUMN_EMAIL} = ?"
        }
        val args = if (excludeId != null) arrayOf(email.trim().lowercase(), excludeId.toString(), excludeId.toString()) else arrayOf(email.trim().lowercase())
        val cursor = db.rawQuery(query, args)
        cursor.use {
            return it.moveToFirst()
        }
    }

    fun upsertFromServer(servidorId: Int, nombres: String, apellidos: String, email: String, departmentId: Int? = null, role: RolUsuario = RolUsuario.OPERADOR, status: EstadoUsuario = EstadoUsuario.ACTIVO) {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val cursor = db.query(
                DatabaseHelper.TABLE_USERS,
                arrayOf(DatabaseHelper.COLUMN_ID_LOCAL),
                "${DatabaseHelper.COLUMN_EMAIL} = ? OR ${DatabaseHelper.COLUMN_ID_SERVIDOR} = ?",
                arrayOf(email.trim().lowercase(), servidorId.toString()),
                null, null, null
            )
            val values = ContentValues().apply {
                put(DatabaseHelper.COLUMN_ID_SERVIDOR, servidorId)
                put(DatabaseHelper.COLUMN_NOMBRES, nombres.trim())
                put(DatabaseHelper.COLUMN_APELLIDOS, apellidos.trim())
                put(DatabaseHelper.COLUMN_EMAIL, email.trim().lowercase())
                departmentId?.let { put(DatabaseHelper.COLUMN_DEPARTAMENTO_ID, it) }
                put(DatabaseHelper.COLUMN_ROL, role.name)
                put(DatabaseHelper.COLUMN_ESTADO, status.name)
                put(DatabaseHelper.COLUMN_ESTADO_SINCRONIZACION, 1)
                put(DatabaseHelper.COLUMN_OPERACION_PENDIENTE, "NONE")
            }
            cursor.use {
                if (it.moveToFirst()) {
                    val idLocal = it.getInt(0)
                    db.update(DatabaseHelper.TABLE_USERS, values, "${DatabaseHelper.COLUMN_ID_LOCAL} = ?", arrayOf(idLocal.toString()))
                } else {
                    db.insert(DatabaseHelper.TABLE_USERS, null, values)
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}
