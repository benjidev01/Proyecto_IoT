package com.example.iot

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val TAG = "DatabaseHelper"
        private const val DATABASE_NAME = "iot_local.db"
        private const val DATABASE_VERSION = 3

        // Table Users
        const val TABLE_USERS = "users"
        const val COLUMN_ID_LOCAL = "id_local"
        const val COLUMN_ID_SERVIDOR = "id_servidor"
        const val COLUMN_NOMBRES = "nombres"
        const val COLUMN_APELLIDOS = "apellidos"
        const val COLUMN_EMAIL = "email"
        const val COLUMN_CLAVE = "clave"
        const val COLUMN_DEPARTAMENTO_ID = "departamento_id"
        const val COLUMN_ROL = "rol"
        const val COLUMN_ESTADO = "estado"
        const val COLUMN_ESTADO_SINCRONIZACION = "estado_sincronizacion"
        const val COLUMN_OPERACION_PENDIENTE = "operacion_pendiente"

        // Table Pending Operations
        const val TABLE_PENDING_OPS = "pending_operations"
        const val COLUMN_OP_ID = "id"
        const val COLUMN_OP_TIPO = "operacion"
        const val COLUMN_OP_DATOS = "datos"
        const val COLUMN_OP_FECHA = "fecha"
        const val COLUMN_OP_ESTADO = "estado"

        // Table Departments
        const val TABLE_DEPARTMENTS = "departments"
        const val COLUMN_DEP_ID = "id"
        const val COLUMN_DEP_NUMERO = "numero"
        const val COLUMN_DEP_TORRE = "torre"
        const val COLUMN_DEP_DESCRIPCION = "descripcion"

        // Table RFID Sensors
        const val TABLE_SENSORS = "rfid_sensors"
        const val COLUMN_SENSOR_ID = "id"
        const val COLUMN_SENSOR_UID = "uid_mac"
        const val COLUMN_SENSOR_TIPO = "tipo"
        const val COLUMN_SENSOR_DEP_ID = "departamento_id"
        const val COLUMN_SENSOR_USER_ID = "usuario_id"
        const val COLUMN_SENSOR_ESTADO = "estado"
        const val COLUMN_SENSOR_FECHA_ALTA = "fecha_alta"
        const val COLUMN_SENSOR_FECHA_BAJA = "fecha_baja"

        // Table Access Events
        const val TABLE_EVENTS = "access_events"
        const val COLUMN_EVENT_ID = "id"
        const val COLUMN_EVENT_SENSOR_ID = "sensor_id"
        const val COLUMN_EVENT_USER_ID = "usuario_id"
        const val COLUMN_EVENT_TIPO = "tipo_evento"
        const val COLUMN_EVENT_FECHA = "fecha_hora"
        const val COLUMN_EVENT_RESULTADO = "resultado"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createUsersTable = """
            CREATE TABLE $TABLE_USERS (
                $COLUMN_ID_LOCAL INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_ID_SERVIDOR INTEGER,
                $COLUMN_NOMBRES TEXT NOT NULL,
                $COLUMN_APELLIDOS TEXT NOT NULL,
                $COLUMN_EMAIL TEXT UNIQUE NOT NULL,
                $COLUMN_CLAVE TEXT,
                $COLUMN_DEPARTAMENTO_ID INTEGER,
                $COLUMN_ROL TEXT DEFAULT 'OPERADOR',
                $COLUMN_ESTADO TEXT DEFAULT 'ACTIVO',
                $COLUMN_ESTADO_SINCRONIZACION INTEGER DEFAULT 0,
                $COLUMN_OPERACION_PENDIENTE TEXT DEFAULT 'NONE'
            )
        """.trimIndent()

        val createPendingOpsTable = """
            CREATE TABLE $TABLE_PENDING_OPS (
                $COLUMN_OP_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_OP_TIPO TEXT NOT NULL,
                $COLUMN_OP_DATOS TEXT NOT NULL,
                $COLUMN_OP_FECHA TEXT NOT NULL,
                $COLUMN_OP_ESTADO TEXT DEFAULT 'PENDING'
            )
        """.trimIndent()

        val createDepartmentsTable = """
            CREATE TABLE $TABLE_DEPARTMENTS (
                $COLUMN_DEP_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_DEP_NUMERO TEXT NOT NULL,
                $COLUMN_DEP_TORRE TEXT NOT NULL,
                $COLUMN_DEP_DESCRIPCION TEXT
            )
        """.trimIndent()

        val createSensorsTable = """
            CREATE TABLE $TABLE_SENSORS (
                $COLUMN_SENSOR_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_SENSOR_UID TEXT UNIQUE NOT NULL,
                $COLUMN_SENSOR_TIPO TEXT NOT NULL,
                $COLUMN_SENSOR_DEP_ID INTEGER,
                $COLUMN_SENSOR_USER_ID INTEGER,
                $COLUMN_SENSOR_ESTADO TEXT NOT NULL,
                $COLUMN_SENSOR_FECHA_ALTA TEXT NOT NULL,
                $COLUMN_SENSOR_FECHA_BAJA TEXT
            )
        """.trimIndent()

        val createEventsTable = """
            CREATE TABLE $TABLE_EVENTS (
                $COLUMN_EVENT_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_EVENT_SENSOR_ID INTEGER NOT NULL,
                $COLUMN_EVENT_USER_ID INTEGER,
                $COLUMN_EVENT_TIPO TEXT NOT NULL,
                $COLUMN_EVENT_FECHA TEXT NOT NULL,
                $COLUMN_EVENT_RESULTADO TEXT NOT NULL
            )
        """.trimIndent()

        db.execSQL(createUsersTable)
        db.execSQL(createPendingOpsTable)
        db.execSQL(createDepartmentsTable)
        db.execSQL(createSensorsTable)
        db.execSQL(createEventsTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        Log.i(TAG, "Upgrading database from version $oldVersion to $newVersion without dropping existing tables.")

        // Ensure all tables exist
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS $TABLE_USERS (
                $COLUMN_ID_LOCAL INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_ID_SERVIDOR INTEGER,
                $COLUMN_NOMBRES TEXT NOT NULL,
                $COLUMN_APELLIDOS TEXT NOT NULL,
                $COLUMN_EMAIL TEXT UNIQUE NOT NULL,
                $COLUMN_CLAVE TEXT,
                $COLUMN_DEPARTAMENTO_ID INTEGER,
                $COLUMN_ROL TEXT DEFAULT 'OPERADOR',
                $COLUMN_ESTADO TEXT DEFAULT 'ACTIVO',
                $COLUMN_ESTADO_SINCRONIZACION INTEGER DEFAULT 0,
                $COLUMN_OPERACION_PENDIENTE TEXT DEFAULT 'NONE'
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS $TABLE_PENDING_OPS (
                $COLUMN_OP_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_OP_TIPO TEXT NOT NULL,
                $COLUMN_OP_DATOS TEXT NOT NULL,
                $COLUMN_OP_FECHA TEXT NOT NULL,
                $COLUMN_OP_ESTADO TEXT DEFAULT 'PENDING'
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS $TABLE_DEPARTMENTS (
                $COLUMN_DEP_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_DEP_NUMERO TEXT NOT NULL,
                $COLUMN_DEP_TORRE TEXT NOT NULL,
                $COLUMN_DEP_DESCRIPCION TEXT
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS $TABLE_SENSORS (
                $COLUMN_SENSOR_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_SENSOR_UID TEXT UNIQUE NOT NULL,
                $COLUMN_SENSOR_TIPO TEXT NOT NULL,
                $COLUMN_SENSOR_DEP_ID INTEGER,
                $COLUMN_SENSOR_USER_ID INTEGER,
                $COLUMN_SENSOR_ESTADO TEXT NOT NULL,
                $COLUMN_SENSOR_FECHA_ALTA TEXT NOT NULL,
                $COLUMN_SENSOR_FECHA_BAJA TEXT
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS $TABLE_EVENTS (
                $COLUMN_EVENT_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_EVENT_SENSOR_ID INTEGER NOT NULL,
                $COLUMN_EVENT_USER_ID INTEGER,
                $COLUMN_EVENT_TIPO TEXT NOT NULL,
                $COLUMN_EVENT_FECHA TEXT NOT NULL,
                $COLUMN_EVENT_RESULTADO TEXT NOT NULL
            )
        """.trimIndent())

        // Safely add columns to users table if upgrading from older versions
        try {
            db.execSQL("ALTER TABLE $TABLE_USERS ADD COLUMN $COLUMN_DEPARTAMENTO_ID INTEGER")
        } catch (e: Exception) {
            Log.d(TAG, "Column $COLUMN_DEPARTAMENTO_ID already exists or could not be added: ${e.message}")
        }
        try {
            db.execSQL("ALTER TABLE $TABLE_USERS ADD COLUMN $COLUMN_ROL TEXT DEFAULT 'OPERADOR'")
        } catch (e: Exception) {
            Log.d(TAG, "Column $COLUMN_ROL already exists or could not be added: ${e.message}")
        }
        try {
            db.execSQL("ALTER TABLE $TABLE_USERS ADD COLUMN $COLUMN_ESTADO TEXT DEFAULT 'ACTIVO'")
        } catch (e: Exception) {
            Log.d(TAG, "Column $COLUMN_ESTADO already exists or could not be added: ${e.message}")
        }
    }
}
