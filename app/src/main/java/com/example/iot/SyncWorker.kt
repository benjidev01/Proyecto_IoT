package com.example.iot

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters

class SyncWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    override fun doWork(): Result {
        val dbHelper = DatabaseHelper(applicationContext)
        val db = dbHelper.writableDatabase

        val cursor = db.query(
            DatabaseHelper.TABLE_PENDING_OPS,
            null,
            "${DatabaseHelper.COLUMN_OP_ESTADO} = ?",
            arrayOf("PENDING"),
            null, null, null
        )

        var allSuccess = true

        cursor.use {
            val opIdIdx = it.getColumnIndex(DatabaseHelper.COLUMN_OP_ID)
            val tipoIdx = it.getColumnIndex(DatabaseHelper.COLUMN_OP_TIPO)
            val datosIdx = it.getColumnIndex(DatabaseHelper.COLUMN_OP_DATOS)

            while (it.moveToNext()) {
                val opId = if (opIdIdx != -1) it.getInt(opIdIdx) else -1
                val tipo = if (tipoIdx != -1) it.getString(tipoIdx) else ""
                val datos = if (datosIdx != -1) it.getString(datosIdx) else ""

                val success = processOperation(db, tipo, datos)
                if (success) {
                    val updateValues = android.content.ContentValues().apply {
                        put(DatabaseHelper.COLUMN_OP_ESTADO, "SYNCED")
                    }
                    db.update(
                        DatabaseHelper.TABLE_PENDING_OPS,
                        updateValues,
                        "${DatabaseHelper.COLUMN_OP_ID} = ?",
                        arrayOf(opId.toString())
                    )
                } else {
                    allSuccess = false
                }
            }
        }

        return if (allSuccess) Result.success() else Result.retry()
    }

    private fun processOperation(db: SQLiteDatabase, tipo: String, datos: String): Boolean {
        try {
            val map = parseDatos(datos)
            val idLocal = map["id_local"]?.toIntOrNull() ?: -1
            val servidorId = map["servidor_id"]?.toIntOrNull()
            val nombres = map["nombres"] ?: ""
            val apellidos = map["apellidos"] ?: ""
            val email = map["email"] ?: ""
            val clave = map["clave"] ?: "Password123!"

            when (tipo) {
                "INSERT" -> {
                    val result = ApiClient.register(nombres, apellidos, email, clave)
                    if (result.success) {
                        val usuarioObj = result.data?.optJSONObject("usuario")
                        val newServerId = usuarioObj?.optInt("id", 0) ?: 0

                        if (idLocal != -1) {
                            val userValues = android.content.ContentValues().apply {
                                if (newServerId > 0) put(DatabaseHelper.COLUMN_ID_SERVIDOR, newServerId)
                                put(DatabaseHelper.COLUMN_ESTADO_SINCRONIZACION, 1)
                                put(DatabaseHelper.COLUMN_OPERACION_PENDIENTE, "NONE")
                            }
                            db.update(
                                DatabaseHelper.TABLE_USERS,
                                userValues,
                                "${DatabaseHelper.COLUMN_ID_LOCAL} = ?",
                                arrayOf(idLocal.toString())
                            )
                        }
                        return true
                    }
                }
                "UPDATE" -> {
                    val targetId = servidorId ?: idLocal
                    if (targetId > 0) {
                        val result = ApiClient.updateUser(targetId, nombres, apellidos, email)
                        if (result.success) {
                            if (idLocal != -1) {
                                val userValues = android.content.ContentValues().apply {
                                    put(DatabaseHelper.COLUMN_ESTADO_SINCRONIZACION, 1)
                                    put(DatabaseHelper.COLUMN_OPERACION_PENDIENTE, "NONE")
                                }
                                db.update(
                                    DatabaseHelper.TABLE_USERS,
                                    userValues,
                                    "${DatabaseHelper.COLUMN_ID_LOCAL} = ?",
                                    arrayOf(idLocal.toString())
                                )
                            }
                            return true
                        }
                    }
                }
                "DELETE" -> {
                    val targetId = servidorId ?: idLocal
                    if (targetId > 0) {
                        val result = ApiClient.deleteUser(targetId)
                        if (result.success) {
                            return true
                        }
                    } else {
                        return true
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return false
    }

    private fun parseDatos(datos: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        val pairs = datos.split(", ")
        for (pair in pairs) {
            val parts = pair.split("=")
            if (parts.size == 2) {
                map[parts[0].trim()] = parts[1].trim()
            }
        }
        return map
    }

    companion object {
        fun enqueueSync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val syncRequest = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "IotSyncWork",
                ExistingWorkPolicy.REPLACE,
                syncRequest
            )
        }
    }
}
