package mx.com.gourmeet.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import mx.com.gourmeet.app.data.api.ApiClient
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.net.URI
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

// Prueba optativa de integración contra el catálogo local. No contacta con producción.
@RunWith(AndroidJUnit4::class)
class RecetasRelacionadasLocalTest {
    @Test fun verificarCatalogoLocal() {
        val modo = InstrumentationRegistry.getArguments().getString("catalogoLocal")
        assumeTrue(modo in listOf("conectado", "sinConexion"))
        val host = URI(ApiClient.BASE_URL).host
        assumeTrue(host in setOf("10.0.2.2", "127.0.0.1"))
        val instrumentacion = InstrumentationRegistry.getInstrumentation()
        fun cargar(nombre: String): RecetasRelacionadas.Resultado {
            val fin = CountDownLatch(1)
            val modelo = RecetasRelacionadas()
            instrumentacion.runOnMainSync {
                modelo.resultado.observeForever { if (it != null) fin.countDown() }
                modelo.cargar(1138, nombre)
            }
            assertTrue(fin.await(45, TimeUnit.SECONDS))
            return requireNotNull(modelo.resultado.value)
        }

        val datos = cargar("Frijoles borrachos")
        if (modo == "sinConexion") {
            assertTrue(datos.error)
            assertTrue(datos.recetas.isEmpty())
            return
        }
        assertFalse(datos.error)
        assertTrue(datos.recetas.size in 1..10)
        assertTrue(datos.recetas.none { it.REC_ID == 1138 })
        assertEquals(datos.recetas.size, datos.recetas.distinctBy { it.REC_ID }.size)
        val vacio = cargar("Pruebasincoincidenciagourmeet")
        assertFalse(vacio.error)
        assertTrue(vacio.recetas.isEmpty())
    }
}
