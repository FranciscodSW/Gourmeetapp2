package mx.com.gourmeet.app

import mx.com.gourmeet.app.data.models.RecetaconFiltro
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecetasRelacionadasTest {
    private fun receta(id: Int, titulo: String) = RecetaconFiltro(id, titulo, null, null, null, null)
    private val claves = AfinidadRecetas.palabras("Frijoles de Teotihuacán")

    @Test fun normalizaSinRepetir() {
        assertEquals(listOf("frijoles", "teotihuacan"), claves)
        assertEquals(claves, AfinidadRecetas.palabras("los FRIJOLES, con frijoles en TEOTIHUACAN"))
    }

    @Test fun priorizaCoincidenciasYExcluyeActualYDuplicados() {
        val datos = listOf(receta(1, "Frijoles de Teotihuacán"), receta(2, "Pollo Teotihuacán"),
            receta(3, "FRIJOLES charros"), receta(3, "Frijoles"), receta(4, "Frijoles con Teotihuacán"),
            receta(7, "FRIJOLES DE TEOTIHUACAN"), receta(8, "Frijoles   charros"),
            receta(5, "Frijolesca"), receta(6, "Tacos con frijoles"))
        assertEquals(listOf(4, 3, 6, 2), AfinidadRecetas.ordenar(1, "Frijoles de Teotihuacán", datos).map { it.REC_ID })
    }

    @Test fun sinCoincidencias() {
        assertTrue(AfinidadRecetas.ordenar(1, "Frijoles de Teotihuacán", listOf(receta(2, "Sopa"))).isEmpty())
        assertTrue(AfinidadRecetas.palabras("la el con de en los").isEmpty())
    }

    @Test fun limitaADiez() {
        assertEquals(10, AfinidadRecetas.ordenar(1, "Frijoles de Teotihuacán", (1..25).map { receta(it, "Frijoles $it") }).size)
    }
}
