package mx.com.gourmeet.app

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.view.ContextThemeWrapper
import androidx.recyclerview.widget.RecyclerView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import mx.com.gourmeet.app.data.api.ApiClient
import mx.com.gourmeet.app.data.models.*
import mx.com.gourmeet.app.utils.SesionUsuario
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException
import java.net.URI

@RunWith(AndroidJUnit4::class)
class CocinaAlacenaLocalTest {
    @Test fun catalogoYCarrusel() {
        val modo = InstrumentationRegistry.getArguments().getString("catalogoLocal")
        assumeTrue(modo == "conectado" || modo == "sinConexion")
        val instrumento = InstrumentationRegistry.getInstrumentation()
        val contexto = instrumento.targetContext
        assumeTrue(URI(ApiClient.BASE_URL).host in setOf("10.0.2.2", "127.0.0.1"))
        assumeTrue(SesionUsuario.obtenerCorreo(contexto).endsWith("@example.test"))
        val usuario = SesionUsuario.obtenerId(contexto)
        assertTrue(usuario > 0)
        val api = ApiClient.apiService
        if (modo == "sinConexion") {
            try {
                runBlocking { api.listarAlacenas(ListarAlacenasRequest(usuario)) }
                fail("Se esperaba un error de conexión")
            } catch (_: IOException) { }
            return
        }

        val lista = runBlocking { api.listarAlacenas(ListarAlacenasRequest(usuario)) }
        assertTrue(lista.success)
        val seleccion = CocinaAlacena.seleccionar(lista.alacenas, usuario, null)
        if (seleccion != null) {
            val peticion = CocinaAlacena.solicitud(seleccion.ALC_ID, usuario, seleccion.HOG_ID)
            val datos = runBlocking { api.listarIngredientesAlacena(peticion) }
            assertTrue(datos.success)
            assertTrue(datos.ingredientes.all { it.ALC_ID == seleccion.ALC_ID })
        }
        // Ingredientes de prueba en memoria a partir de una receta real. No se escribe en la alacena.
        val inicio = runBlocking { api.getRecetasInicio(RecetasInicioRequest()) }
        val base = inicio.coincidencia.filter { !it.Ingredientes.isNullOrEmpty() }
            .minBy { it.Ingredientes.size }
        val ids = base.Ingredientes.map { it.id }.toSet()
        val respuesta = runBlocking { api.getFiltrosRecetas(FiltrosRecetasRequest(ids.toList())) }
        assertTrue(respuesta.success)
        val cocina = CocinaAlacena.ordenar(ids, respuesta.coincidencia)
        assertEquals(100, cocina.porcentajes[base.REC_ID])
        val orden = cocina.recetas.map { cocina.porcentajes.getValue(it.REC_ID) }
        assertEquals(orden.sortedDescending(), orden)
        assertEquals(cocina.porcentajes.size, cocina.recetas.size)

        instrumento.runOnMainSync {
            val padre = RecyclerView(ContextThemeWrapper(contexto, R.style.Theme_Gourmeet2_DayNight)).apply {
                layoutManager = androidx.recyclerview.widget.LinearLayoutManager(context)
            }
            var abierta = 0
            val adaptador = AdapterResultados(mutableListOf(), Bundle(), {}) { abierta = it.REC_ID }
            adaptador.actualizar(listOf(SeccionResultados("Inicio", inicio.coincidencia),
                SeccionResultados("Calorías", inicio.calorias)), esInicio = true)
            val fila = SeccionResultados(contexto.getString(R.string.cocina_alacena), cocina.recetas)
            adaptador.actualizarCocina(fila, cocina.porcentajes)
            assertEquals(3, adaptador.itemCount)
            val seccion = adaptador.onCreateViewHolder(padre, 0)
            adaptador.onBindViewHolder(seccion, 2)
            val rv = seccion.itemView.findViewById<RecyclerView>(R.id.rvCoincidencia)
            val tarjetas = rv.adapter as CoincidenciaAdapter
            val tarjeta = tarjetas.onCreateViewHolder(rv, 0)
            tarjetas.onBindViewHolder(tarjeta, 0)
            assertEquals("100%", tarjeta.itemView.findViewById<TextView>(R.id.txtCoincidencia).text.toString())
            val boton = seccion.itemView.findViewById<View>(R.id.headerCoincidencia)
            boton.performClick()
            assertEquals(View.GONE, rv.visibility)
            boton.performClick()
            assertEquals(View.VISIBLE, rv.visibility)
            assertSame(tarjetas, rv.adapter)
            tarjeta.itemView.performClick()
            assertEquals(cocina.recetas.first().REC_ID, abierta)
            adaptador.indicarBusqueda(true)
            assertEquals(2, adaptador.itemCount)
            adaptador.indicarBusqueda(false)
            assertEquals(3, adaptador.itemCount)
            adaptador.actualizarCocina(null, emptyMap())
            assertEquals(2, adaptador.itemCount)
        }
    }
}
