package com.example.vulnfollowup.data

import com.example.vulnfollowup.BuildConfig
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Sesion devuelta por POST /api/auth/login. */
data class Session(val username: String, val role: String, val token: String)

/** Resultado de una llamada a la API: o hay datos o hay un mensaje legible para el usuario. */
sealed interface ApiResult<out T> {
    data class Ok<T>(val value: T) : ApiResult<T>
    data class Error(val message: String) : ApiResult<Nothing>
}

/** Mensaje para el usuario segun el codigo HTTP (0 = no hubo respuesta del servidor). */
fun errorMessageFor(httpCode: Int): String = when (httpCode) {
    0 -> "No se puede conectar con el servidor. Comprueba que el backend esta arrancado y la direccion."
    400 -> "Datos no validos. Revisa usuario y contrasena."
    401 -> "Usuario o contrasena incorrectos."
    403 -> "No tienes permisos para esta operacion."
    else -> "Error del servidor ($httpCode)."
}

/**
 * Cliente minimo de la API REST (T15). Sin librerias externas: HttpURLConnection + org.json (incluidos en Android).
 * Las llamadas son bloqueantes: hay que invocarlas desde un hilo de fondo (Dispatchers.IO).
 */
object ApiClient {

    /**
     * 10.0.2.2 es el "localhost" del PC visto desde el emulador de Android.
     * En un movil fisico, cambialo por la IP del PC (por ejemplo http://192.168.1.20:8080).
     * Cuando el backend use HTTPS (T02/SSL), cambia el esquema a https y el puerto.
     */
    var baseUrl: String = BuildConfig.API_BASE_URL

    fun login(username: String, password: String): ApiResult<Session> {
        val body = JSONObject().put("username", username).put("password", password).toString()
        return try {
            val conn = open("/api/auth/login", "POST", token = null)
            conn.doOutput = true
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            if (code != HttpURLConnection.HTTP_OK) {
                ApiResult.Error(errorMessageFor(code))
            } else {
                val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                ApiResult.Ok(Session(json.getString("username"), json.getString("role"), json.getString("token")))
            }
        } catch (e: Exception) {
            ApiResult.Error(errorMessageFor(0))
        }
    }

    /** GET /api/auth/me: comprueba que el token sigue siendo valido y devuelve el rol. */
    fun me(token: String): ApiResult<String> {
        return try {
            val conn = open("/api/auth/me", "GET", token)
            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_OK) {
                val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                ApiResult.Ok(json.optString("role", ""))
            } else {
                ApiResult.Error(errorMessageFor(code))
            }
        } catch (e: Exception) {
            ApiResult.Error(errorMessageFor(0))
        }
    }

    private fun open(path: String, method: String, token: String?): HttpURLConnection {
        val conn = URL(baseUrl + path).openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.connectTimeout = 5_000
        conn.readTimeout = 10_000
        conn.setRequestProperty("Content-Type", "application/json")
        conn.setRequestProperty("Accept", "application/json")
        if (token != null) conn.setRequestProperty("Authorization", "Bearer $token")
        return conn
    }
}
