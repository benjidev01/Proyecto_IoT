package com.example.iot

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RfidSensorRepository(context: Context) {
    private val dbHelper = DatabaseHelper(context)

    fun insertSensor(uidMac: String, tipo: TipoSensor, departmentId: Int?, userId: Int?, estado: EstadoSensor = EstadoSensor.ACTIVO): Long {
        val db = dbHelper.writableDatabase
        val fechaAlta = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        val values = ContentValues().apply {
            put(DatabaseHelper.COLUMN_SENSOR_UID, uidMac.trim().uppercase())
            put(DatabaseHelper.COLUMN_SENSOR_TIPO, tipo.name)
            departmentId?.let { put(DatabaseHelper.COLUMN_SENSOR_DEP_ID, it) }
            userId?.let { put(DatabaseHelper.COLUMN_SENSOR_USER_ID, it) }
            put(DatabaseHelper.COLUMN_SENSOR_ESTADO, estado.name)
            put(DatabaseHelper.COLUMN_SENSOR_FECHA_ALTA, fechaAlta)
        }
        return db.insertWithOnConflict(DatabaseHelper.TABLE_SENSORS, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getAllSensors(): List<SensorRfid> {
        val list = mutableListOf<SensorRfid>()
        val db = dbHelper.readableDatabase
        val cursor: Cursor = db.query(DatabaseHelper.TABLE_SENSORS, null, null, null, null, null, "${DatabaseHelper.COLUMN_SENSOR_ID} DESC")
        cursor.use {
            while (it.moveToNext()) {
                list.add(cursorToSensor(it))
            }
        }
        return list
    }

    fun getSensorsByDepartment(departmentId: Int): List<SensorRfid> {
        val list = mutableListOf<SensorRfid>()
        val db = dbHelper.readableDatabase
        val cursor = db.query(DatabaseHelper.TABLE_SENSORS, null, "${DatabaseHelper.COLUMN_SENSOR_DEP_ID} = ?", arrayOf(departmentId.toString()), null, null, null)
        cursor.use {
            while (it.moveToNext()) {
                list.add(cursorToSensor(it))
            }
        }
        return list
    }

    fun updateSensorState(sensorId: Int, nuevoEstado: EstadoSensor): Boolean {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(DatabaseHelper.COLUMN_SENSOR_ESTADO, nuevoEstado.name)
            if (nuevoEstado == EstadoSensor.INACTIVO || nuevoEstado == EstadoSensor.BLOQUEADO) {
                put(DatabaseHelper.COLUMN_SENSOR_FECHA_BAJA, SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()))
            }
        }
        val rows = db.update(DatabaseHelper.TABLE_SENSORS, values, "${DatabaseHelper.COLUMN_SENSOR_ID} = ?", arrayOf(sensorId.toString()))
        return rows > 0
    }

    private fun cursorToSensor(cursor: Cursor): SensorRfid {
        val id = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_SENSOR_ID))
        val uid = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_SENSOR_UID))
        val tipoStr = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_SENSOR_TIPO))
        val depIdIdx = cursor.getColumnIndex(DatabaseHelper.COLUMN_SENSOR_DEP_ID)
        val depId = if (depIdIdx != -1 && !cursor.isNull(depIdIdx)) cursor.getInt(depIdIdx) else null
        val userIdIdx = cursor.getColumnIndex(DatabaseHelper.COLUMN_SENSOR_USER_ID)
        val userId = if (userIdIdx != -1 && !cursor.isNull(userIdIdx)) cursor.getInt(userIdIdx) else null
        val estadoStr = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_SENSOR_ESTADO))
        val fechaAlta = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COLUMN_SENSOR_FECHA_ALTA))
        val bajaIdx = cursor.getColumnIndex(DatabaseHelper.COLUMN_SENSOR_FECHA_BAJA)
        val fechaBaja = if (bajaIdx != -1 && !cursor.isNull(bajaIdx)) cursor.getString(bajaIdx) else null

        return SensorRfid(
            id = id,
            uidMac = uid,
            tipo = try { TipoSensor.valueOf(tipoStr) } catch (e: Exception) { TipoSensor.TARJETA },
            departmentId = depId,
            userId = userId,
            estado = try { EstadoSensor.valueOf(estadoStr) } catch (e: Exception) { EstadoSensor.ACTIVO },
            fechaAlta = fechaAlta,
            fechaBaja = fechaBaja
        )
    }
}
