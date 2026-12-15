package com.example.iot

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AccessEventRepository(context: Context) {
    private val dbHelper = DatabaseHelper(context)

    fun logEvent(sensorId: Int, userId: Int?, tipoEvento: String, resultado: ResultadoAcceso): Long {
        val db = dbHelper.writableDatabase
        val fechaHora = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        val values = ContentValues().apply {
            put(DatabaseHelper.COLUMN_EVENT_SENSOR_ID, sensorId)
            userId?.let { put(DatabaseHelper.COLUMN_EVENT_USER_ID, it) }
            put(DatabaseHelper.COLUMN_EVENT_TIPO, tipoEvento)
            put(DatabaseHelper.COLUMN_EVENT_FECHA, fechaHora)
            put(DatabaseHelper.COLUMN_EVENT_RESULTADO, resultado.name)
        }
        return db.insert(DatabaseHelper.TABLE_EVENTS, null, values)
    }

    fun getAllEvents(): List<EventoAcceso> {
        val list = mutableListOf<EventoAcceso>()
        val db = dbHelper.readableDatabase
        val cursor: Cursor = db.query(DatabaseHelper.TABLE_EVENTS, null, null, null, null, null, "${DatabaseHelper.COLUMN_EVENT_ID} DESC")
        cursor.use {
            while (it.moveToNext()) {
                val id = it.getInt(it.getColumnIndexOrThrow(DatabaseHelper.COLUMN_EVENT_ID))
                val sensorId = it.getInt(it.getColumnIndexOrThrow(DatabaseHelper.COLUMN_EVENT_SENSOR_ID))
                val uIdIdx = it.getColumnIndex(DatabaseHelper.COLUMN_EVENT_USER_ID)
                val userId = if (uIdIdx != -1 && !it.isNull(uIdIdx)) it.getInt(uIdIdx) else null
                val tipo = it.getString(it.getColumnIndexOrThrow(DatabaseHelper.COLUMN_EVENT_TIPO))
                val fecha = it.getString(it.getColumnIndexOrThrow(DatabaseHelper.COLUMN_EVENT_FECHA))
                val resStr = it.getString(it.getColumnIndexOrThrow(DatabaseHelper.COLUMN_EVENT_RESULTADO))

                list.add(
                    EventoAcceso(
                        id = id,
                        sensorId = sensorId,
                        userId = userId,
                        tipoEvento = tipo,
                        fechaHora = fecha,
                        resultado = try { ResultadoAcceso.valueOf(resStr) } catch (e: Exception) { ResultadoAcceso.DENEGADO }
                    )
                )
            }
        }
        return list
    }
}
