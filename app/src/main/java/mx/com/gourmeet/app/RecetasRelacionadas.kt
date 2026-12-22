package mx.com.gourmeet.app

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mx.com.gourmeet.app.data.api.ApiClient
import mx.com.gourmeet.app.data.models.FiltrosRecetasNombreRequest
import mx.com.gourmeet.app.data.models.RecetaconFiltro
import java.text.Normalizer
import java.util.Locale

internal object AfinidadRecetas {
    private val conectores = setOf("de", "del", "con", "en", "la", "el", "los", "las", "al",
        "para", "por", "sin", "una", "un", "unos", "unas", "tipo", "estilo", "receta")
    private val marcas = Regex("\\p{M}+")
    private val separador = Regex("[^\\p{L}]+")

    private fun normalizar(nombre: String) =
        Normalizer.normalize(nombre.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(marcas, "").trim().replace(Regex("\\s+"), " ")

    fun palabras(nombre: String): List<String> {
        return normalizar(nombre).split(separador)
            .filter { it.length > 1 && it !in conectores }.distinct()
    }

    fun ordenar(id: Int, nombre: String, candidatas: List<RecetaconFiltro>): List<RecetaconFiltro> {
        val claves = palabras(nombre)
        if (claves.isEmpty()) return emptyList()
        val vistos = mutableSetOf(normalizar(nombre))
        return candidatas.asSequence().filter { it.REC_ID > 0 && it.REC_ID != id }
            .distinctBy { it.REC_ID }
            .mapNotNull { receta ->
                val titulo = receta.REC_NOMBRE.orEmpty()
                if (!vistos.add(normalizar(titulo))) return@mapNotNull null
                val tokens = palabras(titulo)
                val comunes = claves.count { it in tokens }
                if (comunes == 0) return@mapNotNull null
                // Primero más términos compartidos. En empate prima el ingrediente principal.
                val puntos = comunes * 100 + (if (claves.first() in tokens) 20 else 0) +
                    (if (tokens.firstOrNull() == claves.first()) 10 else 0)
                receta to puntos
            }.sortedWith(compareByDescending<Pair<RecetaconFiltro, Int>> { it.second }
                .thenBy { it.first.REC_NOMBRE.length }.thenBy { it.first.REC_ID })
            .take(10).map { it.first }.toList()
    }
}

// Una instancia por detalle. Una rotación reutiliza las consultas y la posición del carrusel.
class RecetasRelacionadas : ViewModel() {
    data class Resultado(val recetas: List<RecetaconFiltro>, val error: Boolean)
    val resultado = MutableLiveData<Resultado?>()
    val posicion = android.os.Bundle()
    private var iniciada = false

    fun cargar(id: Int, nombre: String, reintentar: Boolean = false) {
        if (iniciada && !(reintentar && resultado.value?.error == true)) return
        iniciada = true
        resultado.value = null
        viewModelScope.launch {
            resultado.value = withContext(Dispatchers.Default) {
                val claves = AfinidadRecetas.palabras(nombre)
                val candidatas = mutableListOf<RecetaconFiltro>()
                var fallo = false
                // La API usa solo la primera palabra. Limitar la carga a tres términos distintos.
                for (clave in claves.take(3)) {
                    try {
                        val respuesta = ApiClient.apiService.getFiltrosRecetasNombre(
                            FiltrosRecetasNombreRequest(busqueda = clave)
                        )
                        if (respuesta.success) candidatas.addAll(respuesta.coincidencia.orEmpty())
                        else fallo = true
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        fallo = true
                        break
                    }
                }
                val recetas = AfinidadRecetas.ordenar(id, nombre, candidatas)
                Resultado(recetas, recetas.isEmpty() && fallo)
            }
        }
    }
}
