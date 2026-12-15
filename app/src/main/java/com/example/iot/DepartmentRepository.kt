package com.example.iot

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase

class DepartmentRepository(context: Context) {
    private val dbHelper = DatabaseHelper(context)

    fun insertDepartment(numero: String, torre: String, descripcion: String): Long {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(DatabaseHelper.COLUMN_DEP_NUMERO, numero.trim())
            put(DatabaseHelper.COLUMN_DEP_TORRE, torre.trim())
            put(DatabaseHelper.COLUMN_DEP_DESCRIPCION, descripcion.trim())
        }
        return db.insertWithOnConflict(DatabaseHelper.TABLE_DEPARTMENTS, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getAllDepartments(): List<Departamento> {
        val list = mutableListOf<Departamento>()
        val db = dbHelper.readableDatabase
        val cursor: Cursor = db.query(DatabaseHelper.TABLE_DEPARTMENTS, null, null, null, null, null, "${DatabaseHelper.COLUMN_DEP_ID} ASC")
        cursor.use {
            val idIdx = it.getColumnIndex(DatabaseHelper.COLUMN_DEP_ID)
            val numIdx = it.getColumnIndex(DatabaseHelper.COLUMN_DEP_NUMERO)
            val torreIdx = it.getColumnIndex(DatabaseHelper.COLUMN_DEP_TORRE)
            val descIdx = it.getColumnIndex(DatabaseHelper.COLUMN_DEP_DESCRIPCION)

            while (it.moveToNext()) {
                list.add(
                    Departamento(
                        id = if (idIdx != -1) it.getInt(idIdx) else 0,
                        numero = if (numIdx != -1) it.getString(numIdx) else "",
                        torre = if (torreIdx != -1) it.getString(torreIdx) else "",
                        descripcion = if (descIdx != -1) it.getString(descIdx) else ""
                    )
                )
            }
        }
        return list
    }

    fun getDepartmentById(id: Int): Departamento? {
        val db = dbHelper.readableDatabase
        val cursor = db.query(DatabaseHelper.TABLE_DEPARTMENTS, null, "${DatabaseHelper.COLUMN_DEP_ID} = ?", arrayOf(id.toString()), null, null, null)
        cursor.use {
            if (it.moveToFirst()) {
                return Departamento(
                    id = it.getInt(it.getColumnIndexOrThrow(DatabaseHelper.COLUMN_DEP_ID)),
                    numero = it.getString(it.getColumnIndexOrThrow(DatabaseHelper.COLUMN_DEP_NUMERO)),
                    torre = it.getString(it.getColumnIndexOrThrow(DatabaseHelper.COLUMN_DEP_TORRE)),
                    descripcion = it.getString(it.getColumnIndexOrThrow(DatabaseHelper.COLUMN_DEP_DESCRIPCION))
                )
            }
        }
        return null
    }
}
