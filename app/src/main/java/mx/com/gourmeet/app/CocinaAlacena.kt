package mx.com.gourmeet.app

import mx.com.gourmeet.app.data.models.Alacena
import mx.com.gourmeet.app.data.models.IngredienteAlacena
import mx.com.gourmeet.app.data.models.ListarIngredientesAlacenaRequest
import mx.com.gourmeet.app.data.models.RecetaconFiltro

internal data class CocinaAlacena(
    val recetas: List<RecetaconFiltro>,
    val porcentajes: Map<Int, Int>
) {
    companion object {
        // La lista procede de listarAlacenas para el usuario autenticado.
        fun seleccionar(lista: List<Alacena>, cliente: Int, preferida: Int?): Alacena? {
            if (cliente <= 0) return null
            val autorizadas = lista.filter {
                it.ALC_ID > 0 && (it.ALC_CLI_ID == cliente || (it.HOG_ID ?: 0) > 0)
            }
            return autorizadas.firstOrNull { it.ALC_ID == preferida } ?: autorizadas.firstOrNull()
        }

        fun solicitud(id: Int, cliente: Int, hogar: Int?) = ListarIngredientesAlacenaRequest(
            ALC_ID = id, ALC_CLI_ID = if ((hogar ?: 0) > 0) null else cliente,
            HOG_ID = hogar?.takeIf { it > 0 }
        )

        fun disponibles(id: Int, filas: List<IngredienteAlacena>) = filas.asSequence()
            .filter { it.ALC_ID == id && it.ING_ID > 0 && it.AI_CANTIDAD > 0 }
            .map { it.ING_ID }.toSet()

        fun ordenar(ids: Set<Int>, candidatas: List<RecetaconFiltro>): CocinaAlacena {
            val porcentajes = mutableMapOf<Int, Int>()
            val recetas = candidatas.asSequence().filter { it.REC_ID > 0 }
                .distinctBy { it.REC_ID }
                .mapNotNull { receta ->
                    val requeridos = receta.Ingredientes.orEmpty().map { it.id }.filter { it > 0 }.toSet()
                    val comunes = requeridos.count { it in ids }
                    if (comunes == 0) return@mapNotNull null
                    // Solo se mide presencia. Una cobertura parcial nunca se redondea a 100 %.
                    porcentajes[receta.REC_ID] = comunes * 100 / requeridos.size
                    receta to comunes.toDouble() / requeridos.size
                }.sortedByDescending { it.second }.map { it.first }.toList()
            return CocinaAlacena(recetas, porcentajes)
        }
    }
}
