package mx.com.gourmeet.app

import mx.com.gourmeet.app.data.models.Alacena
import mx.com.gourmeet.app.data.models.IngredienteReceta
import mx.com.gourmeet.app.data.models.RecetaconFiltro
import org.junit.Assert.*
import org.junit.Test

class CocinaAlacenaTest {
    private fun receta(id: Int, vararg ingredientes: Int) = RecetaconFiltro(
        id, "Receta $id", null, null, null, null,
        ingredientes.map { IngredienteReceta(it, "Ingrediente", null) }
    )

    @Test fun usuarioSinAlacenaOConAlacenaVacia() {
        assertNull(CocinaAlacena.seleccionar(emptyList(), 1, null))
        assertTrue(CocinaAlacena.ordenar(emptySet(), listOf(receta(1, 4))).recetas.isEmpty())
    }

    @Test fun unicaAlacenaAutorizadaPorUsuario() {
        val personal = Alacena(5, 7, null, "Personal", "")
        val hogar = Alacena(8, 0, 2, "Casa", "")
        assertNull(CocinaAlacena.seleccionar(listOf(personal), 9, 5))
        assertNull(CocinaAlacena.seleccionar(listOf(hogar), 0, 8))
        assertEquals(hogar, CocinaAlacena.seleccionar(listOf(personal, hogar), 7, 8))
        assertNull(CocinaAlacena.solicitud(8, 7, 2).ALC_CLI_ID)
        assertNull(CocinaAlacena.solicitud(5, 7, null).HOG_ID)
    }

    @Test fun ordenaPorCoberturaSinDuplicarRecetasNiIngredientes() {
        val datos = listOf(receta(1, 1, 2, 3), receta(2, 1, 1), receta(3, 2, 4),
            receta(4, 9), receta(1, 1, 2, 3), receta(5))
        val resultado = CocinaAlacena.ordenar(setOf(1, 2), datos)
        assertEquals(listOf(2, 1, 3), resultado.recetas.map { it.REC_ID })
        assertEquals(mapOf(2 to 100, 1 to 66, 3 to 50), resultado.porcentajes)
    }

    @Test fun cambiaAlAgregarYRetirarIngredientes() {
        val datos = listOf(receta(1, 5, 6))
        assertEquals(50, CocinaAlacena.ordenar(setOf(5), datos).porcentajes[1])
        assertEquals(100, CocinaAlacena.ordenar(setOf(5, 6), datos).porcentajes[1])
        assertTrue(CocinaAlacena.ordenar(setOf(8), datos).recetas.isEmpty())
    }
}
