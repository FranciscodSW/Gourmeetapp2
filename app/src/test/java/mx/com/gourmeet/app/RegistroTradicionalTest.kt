package mx.com.gourmeet.app

import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import mx.com.gourmeet.app.data.models.RespuestaRegistro
import mx.com.gourmeet.app.data.models.UsuarioRegistro
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException
import retrofit2.HttpException
import retrofit2.Response
import okhttp3.ResponseBody.Companion.toResponseBody

class RegistroTradicionalTest {
    private val gson = Gson()

    @Test fun contratoDeSolicitud() {
        val datos = UsuarioRegistro("Ejemplo", "prueba@example.invalid", "Ejemplo123", "0.0.0.0",
            "APP_GOURMEET", 25, 1, "avatar1.png", 0.0, 0.0, emptyList())
        val json = gson.toJsonTree(datos).asJsonObject
        assertEquals(setOf("nombre", "correo", "password", "origen", "avatar", "edad", "nivel",
            "latitud", "longitud", "restricciones", "cli_primer_ip"), json.keySet())
        assertTrue(json["edad"].asJsonPrimitive.isNumber)
        assertTrue(json["latitud"].asJsonPrimitive.isNumber)
    }

    @Test fun confirmaSoloConIdDePhp() {
        for (json in listOf("""{"success":true,"usuario_id":42}""", """{"success":true,"usuario_id":"42"}""")) {
            assertEquals(42, interpretarAlta(gson.fromJson(json, RespuestaRegistro::class.java)).id)
        }
    }

    @Test fun sinConfirmacionSeCompruebaAccesoAntesDeRepetir() {
        for (alta in listOf(RespuestaRegistro(), RespuestaRegistro(true), RespuestaRegistro(true, 0),
            RespuestaRegistro(true, -1), RespuestaRegistro(true, Long.MAX_VALUE))) {
            val decision = interpretarAlta(alta)
            assertNull(decision.id)
            assertTrue(decision.comprobar)
        }
    }

    @Test fun correoExistenteNoConfirmaUnAlta() {
        val alta = gson.fromJson("""{"success":false,"error":"El correo ya está registrado"}""",
            RespuestaRegistro::class.java)
        val decision = interpretarAlta(alta)
        assertTrue(decision.comprobar)
        assertNull(decision.id)
        assertEquals("duplicado", decision.categoria)
    }

    @Test fun rechazoTienePrioridadSobreIdYNoExponeTextoArbitrario() {
        val error = interpretarAlta(RespuestaRegistro(false, 42, "contenido privado"))
        assertNull(error.id)
        assertFalse(error.mensaje.contains("contenido privado"))
        assertFalse(error.comprobar)
        assertEquals("servidor_bd", interpretarAlta(RespuestaRegistro(false, error = "Error de conexión BD")).categoria)
    }

    @Test fun distingueFallosSinExponerCuerpos() {
        val http = HttpException(Response.error<String>(503, "privado".toResponseBody()))
        for ((excepcion, categoria) in listOf(http to "http_503", IOException("privado") to "conexion",
            SocketTimeoutException() to "timeout", JsonSyntaxException("privado") to "json")) {
            val fallo = diagnosticarFallo(excepcion)
            assertEquals(categoria, fallo.categoria)
            assertFalse(fallo.mensaje.contains("privado"))
            assertTrue(fallo.comprobar)
        }
    }
}
