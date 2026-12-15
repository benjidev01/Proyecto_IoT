package com.example.iot

import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object ApiClient {
    private const val BASE_URL = "http://3.92.253.161/api/auth"
    private const val USERS_URL = "http://3.92.253.161/api/users"
    private const val SENSORS_URL = "http://3.92.253.161/api/sensors"
    private const val BARRIER_URL = "http://3.92.253.161/api/barrier"
    private const val EVENTS_URL = "http://3.92.253.161/api/events"

    data class Result(
        val success: Boolean,
        val message: String,
        val data: JSONObject? = null
    )

    fun register(nombres: String, apellidos: String, email: String, clave: String): Result {
        return post("$BASE_URL/register.php", JSONObject().apply {
            put("nombres", nombres)
            put("apellidos", apellidos)
            put("email", email)
            put("clave", clave)
        })
    }

    fun login(email: String, clave: String): Result {
        return post("$BASE_URL/login.php", JSONObject().apply {
            put("email", email)
            put("clave", clave)
        })
    }

    fun listUsers(): Result {
        return post("$USERS_URL/list.php", JSONObject())
    }

    fun updateUser(
        id: Int,
        nombres: String,
        apellidos: String,
        email: String
    ): Result {
        return post("$USERS_URL/update.php", JSONObject().apply {
            put("id", id)
            put("nombres", nombres)
            put("apellidos", apellidos)
            put("email", email)
        })
    }

    fun deleteUser(id: Int): Result {
        return post("$USERS_URL/delete.php", JSONObject().apply {
            put("id", id)
        })
    }

    fun recoverPassword(email: String): Result {
        return post("$BASE_URL/recover.php", JSONObject().apply {
            put("email", email)
        })
    }

    fun verifyCode(email: String, codigo: String): Result {
        return post("$BASE_URL/verify.php", JSONObject().apply {
            put("email", email)
            put("codigo", codigo)
        })
    }

    fun resetPassword(email: String, token: String, clave: String, confirmarClave: String): Result {
        return post("$BASE_URL/reset.php", JSONObject().apply {
            put("email", email)
            put("token", token)
            put("clave", clave)
            put("confirmarClave", confirmarClave)
        })
    }

    fun listSensors(departmentId: Int? = null): Result {
        return post("$SENSORS_URL/list.php", JSONObject().apply {
            departmentId?.let { put("departamento_id", it) }
        })
    }

    fun registerSensor(uidMac: String, tipo: String, departamentoId: Int, usuarioId: Int?, estado: String): Result {
        return post("$SENSORS_URL/register.php", JSONObject().apply {
            put("uid_mac", uidMac)
            put("tipo", tipo)
            put("departamento_id", departamentoId)
            usuarioId?.let { put("usuario_id", it) }
            put("estado", estado)
        })
    }

    fun updateSensorStatus(sensorId: Int, estado: String): Result {
        return post("$SENSORS_URL/update_status.php", JSONObject().apply {
            put("id", sensorId)
            put("estado", estado)
        })
    }

    fun controlBarrier(accion: String, usuarioId: Int?): Result {
        return post("$BARRIER_URL/control.php", JSONObject().apply {
            put("accion", accion)
            usuarioId?.let { put("usuario_id", it) }
            put("origen", "APLICACION_MOVIL")
        })
    }

    fun getBarrierStatus(): Result {
        return post("$BARRIER_URL/status.php", JSONObject())
    }

    fun listAccessEvents(departmentId: Int? = null): Result {
        return post("$EVENTS_URL/list.php", JSONObject().apply {
            departmentId?.let { put("departamento_id", it) }
        })
    }

    private fun post(urlString: String, jsonBody: JSONObject): Result {
        var connection: HttpURLConnection? = null
        try {
            val url = URL(urlString)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
                doOutput = true
                doInput = true
                connectTimeout = 12000
                readTimeout = 12000
            }

            OutputStreamWriter(connection.outputStream, "UTF-8").use { writer ->
                writer.write(jsonBody.toString())
                writer.flush()
            }

            val responseCode = connection.responseCode
            val inputStream = if (responseCode in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }

            val responseString = inputStream?.let { stream ->
                BufferedReader(InputStreamReader(stream, "UTF-8")).use { reader ->
                    val sb = StringBuilder()
                    var line = reader.readLine()
                    while (line != null) {
                        sb.append(line)
                        line = reader.readLine()
                    }
                    sb.toString()
                }
            } ?: ""

            if (responseString.isNotBlank()) {
                val jsonResponse = JSONObject(responseString)
                val ok = jsonResponse.optBoolean("ok", false) || jsonResponse.optString("ok").lowercase() == "true"
                val message = jsonResponse.optString("mensaje", jsonResponse.optString("message", "Respuesta recibida del servidor"))
                return Result(success = ok, message = message, data = jsonResponse)
            } else {
                return Result(success = responseCode in 200..299, message = "Código HTTP: $responseCode")
            }
        } catch (e: Exception) {
            return Result(success = false, message = "Error de conexión: ${e.localizedMessage ?: "No se pudo conectar al servidor AWS."}")
        } finally {
            connection?.disconnect()
        }
    }
}
