package mx.com.gourmeet.app

import android.security.NetworkSecurityPolicy
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import mx.com.gourmeet.app.data.api.ApiClient
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

class EntornoLocalTest {
    @Test fun catalogoPuertoLocal() {
        val args = InstrumentationRegistry.getArguments()
        assumeTrue(args.getString("catalogoLocal") == "conectado")
        val host = args.getString("hostEsperado") ?: java.net.URI(ApiClient.BASE_URL).host
        require(host in setOf("10.0.2.2", "127.0.0.1"))
        assertEquals("https://$host:3001/api/", ApiClient.BASE_URL)
        val politica = NetworkSecurityPolicy.getInstance()
        assertFalse(politica.isCleartextTrafficPermitted(host))
        assertFalse(politica.isCleartextTrafficPermitted("www.gourmeet.com.mx"))
        assertFalse(InstrumentationRegistry.getInstrumentation().targetContext.resources
            .getBoolean(R.bool.gm_push_habilitado))
        runBlocking {
            val api = ApiClient.apiService
            val recetas = api.autocompleteRecetas("frijol")
            assertTrue(recetas.success && recetas.recetas.isNotEmpty())
            val ingredientes = api.autocompleteIngredientes("tomate")
            assertTrue(ingredientes.success && ingredientes.ingredientes.isNotEmpty())
        }
    }

    @Test fun verificarSesionLocal() {
        val prueba = InstrumentationRegistry.getInstrumentation()
        val cuenta = InstrumentationRegistry.getArguments().getString("cuenta")
        assumeTrue(cuenta in listOf("A", "B", "anonima"))
        requireNotNull(cuenta)
        val contexto = prueba.targetContext
        val id = mx.com.gourmeet.app.utils.SesionUsuario.obtenerId(contexto)
        val host = java.net.URI(ApiClient.BASE_URL).host
        check(host in setOf("10.0.2.2", "127.0.0.1") && ApiClient.BASE_URL == "https://$host:3001/api/")
        val api = ApiClient.apiService
        runBlocking {
            if (cuenta == "anonima") {
                check(id == 0)
                try {
                    api.notificacionesUsuarios(mx.com.gourmeet.app.data.models.NotificacionesUsuariosRequest())
                    fail("La bandeja requiere sesión")
                } catch (error: retrofit2.HttpException) {
                    assertEquals(401, error.code())
                }
            } else {
                val esperado = mapOf("A" to 32, "B" to 33).getValue(cuenta)
                check(id == esperado && mx.com.gourmeet.app.utils.SesionUsuario.obtenerCorreo(contexto)
                    .equals("android-hogar-${cuenta.lowercase()}@example.test", ignoreCase = true))
                val avisos = AvisosFcm.consultar(api, id)
                assertTrue(avisos.notificaciones.all { it.CLI_ID == id })
                // Ambas identidades son cuentas ficticias confirmadas del entorno local.
                val otraCuenta = if (cuenta == "A") 33 else 32
                try {
                    api.notificacionesUsuarios(
                        mx.com.gourmeet.app.data.models.NotificacionesUsuariosRequest(otraCuenta))
                    fail("El servidor debe rechazar una bandeja ajena")
                } catch (error: retrofit2.HttpException) {
                    assertEquals(403, error.code())
                }
                val hogares = api.obtenerHogarUsuario(id)
                assertTrue(hogares.success)
                hogares.hogar?.let { hogar ->
                    val miembros = api.listarMiembrosHogar(
                        mx.com.gourmeet.app.data.models.ListarMiembrosHogarRequest(hogar.HOG_ID))
                    assertTrue(miembros.success && miembros.miembros.any { it.CLI_ID == id })
                }
                val alacenas = api.listarAlacenas(mx.com.gourmeet.app.data.models.ListarAlacenasRequest(id))
                assertTrue(alacenas.success)
            }
        }
    }
}
