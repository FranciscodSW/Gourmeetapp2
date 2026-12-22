package mx.com.gourmeet.app

import android.os.Bundle
import android.view.View
import androidx.appcompat.view.ContextThemeWrapper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.platform.app.InstrumentationRegistry
import mx.com.gourmeet.app.data.models.RecetaconFiltro
import mx.com.gourmeet.app.data.models.SeccionResultados
import org.junit.Assert.assertEquals
import org.junit.Test

class SeccionesInicioTest {
    @Test fun filtraVaciasYConservaEncabezadoAlContraer() {
        val prueba = InstrumentationRegistry.getInstrumentation()
        prueba.runOnMainSync {
            val padre = RecyclerView(ContextThemeWrapper(prueba.targetContext, R.style.Theme_Gourmeet2_DayNight))
            padre.layoutManager = LinearLayoutManager(padre.context)
            val adapter = AdapterResultados(mutableListOf(), Bundle(), {}, {})
            val vacia = SeccionResultados("Vacía", emptyList())
            val llena = SeccionResultados("Calorías", listOf(RecetaconFiltro(1, "Prueba", null, null, null, null)))
            adapter.actualizar(listOf(vacia), true)
            assertEquals(0, adapter.itemCount)
            adapter.actualizar(listOf(vacia, llena, vacia), true)
            assertEquals(1, adapter.itemCount)
            val holder = adapter.onCreateViewHolder(padre, 0)
            holder.bind(vacia)
            assertEquals(View.GONE, holder.itemView.visibility)
            adapter.onBindViewHolder(holder, 0)
            assertEquals(View.VISIBLE, holder.itemView.visibility)
            val encabezado = holder.itemView.findViewById<View>(R.id.headerCoincidencia)
            encabezado.performClick()
            assertEquals(View.VISIBLE, encabezado.visibility)
            assertEquals(View.GONE, holder.itemView.findViewById<View>(R.id.rvCoincidencia).visibility)
            adapter.actualizar(emptyList(), true)
            adapter.actualizarCocina(llena, mapOf(1 to 100))
            assertEquals(1, adapter.itemCount)
            adapter.actualizarCocina(null, emptyMap())
            assertEquals(0, adapter.itemCount)
        }
    }
}
