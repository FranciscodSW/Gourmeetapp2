package mx.com.gourmeet.app

import mx.com.gourmeet.app.data.models.RecetaconFiltro
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object RecetasBalancerUtil {

    private const val DIAS_LIMITE_RECIENTE = 15L

    /**
     * Comprueba si la fecha de creación de la receta es de hace 15 días o menos.
     */
    fun esReciente(fechaCreacionStr: String?, diasLimite: Long = DIAS_LIMITE_RECIENTE): Boolean {
        if (fechaCreacionStr.isNullOrBlank()) return false

        val formatos = listOf(
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()),
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault()),
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()),
            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        )

        var fechaCreacion: Date? = null
        for (formato in formatos) {
            try {
                fechaCreacion = formato.parse(fechaCreacionStr)
                if (fechaCreacion != null) break
            } catch (_: Exception) {
            }
        }

        if (fechaCreacion == null) return false

        val tiempoTranscurridoMs = System.currentTimeMillis() - fechaCreacion.time
        if (tiempoTranscurridoMs < 0) return true // Fecha reciente/futura

        val diasTranscurridos = TimeUnit.MILLISECONDS.toDays(tiempoTranscurridoMs)
        return diasTranscurridos <= diasLimite
    }

    /**
     * Clasificación de recetas en 4 categorías entrelazadas de forma equilibrada:
     * 1. Recientes Colaborativas
     * 2. Recientes No Colaborativas
     * 3. No Recientes Colaborativas
     * 4. No Recientes No Colaborativas
     */
    fun balancearRecetas(recetas: List<RecetaconFiltro?>?): List<RecetaconFiltro> {
        if (recetas.isNullOrEmpty()) return emptyList()

        val recientesColaborativas = mutableListOf<RecetaconFiltro>()
        val recientesNoColaborativas = mutableListOf<RecetaconFiltro>()
        val noRecientesColaborativas = mutableListOf<RecetaconFiltro>()
        val noRecientesNoColaborativas = mutableListOf<RecetaconFiltro>()

        for (receta in recetas) {
            if (receta == null) continue
            val reciente = esReciente(receta.fechaCreacion)
            val colaborativa = receta.esColaborativa == true

            when {
                reciente && colaborativa -> recientesColaborativas.add(receta)
                reciente && !colaborativa -> recientesNoColaborativas.add(receta)
                !reciente && colaborativa -> noRecientesColaborativas.add(receta)
                else -> noRecientesNoColaborativas.add(receta)
            }
        }

        val listas = listOf(
            recientesColaborativas,
            recientesNoColaborativas,
            noRecientesColaborativas,
            noRecientesNoColaborativas
        )

        val resultado = mutableListOf<RecetaconFiltro>()
        var hayMasElementos = true
        var index = 0

        while (hayMasElementos) {
            hayMasElementos = false
            for (lista in listas) {
                if (index < lista.size) {
                    resultado.add(lista[index])
                    hayMasElementos = true
                }
            }
            index++
        }

        return resultado
    }

    /**
     * Equilibra los resultados al buscar recetas por ingredientes:
     * - Mantiene en Tier 1 prioritario las recetas con coincidencia >= umbralPorcentaje (50%).
     * - Mantiene en Tier 2 las recetas con < 50% de coincidencia.
     * - Dentro de cada Tier, entrelaza equilibradamente las 4 categorías preservando la coincidencia.
     */
    fun balancearRecetasPorIngredientes(
        recetas: List<RecetaconFiltro?>?,
        umbralPorcentaje: Double = 50.0
    ): List<RecetaconFiltro> {
        if (recetas.isNullOrEmpty()) return emptyList()

        val tierAltoCoincidencia = mutableListOf<RecetaconFiltro>()
        val tierBajoCoincidencia = mutableListOf<RecetaconFiltro>()

        for (receta in recetas) {
            if (receta == null) continue
            val coincidencias = receta.coincidencias ?: 0
            val total = receta.totalIngredientesBuscados ?: 1
            val porcentaje = if (total > 0) (coincidencias.toDouble() / total) * 100 else 0.0

            if (porcentaje >= umbralPorcentaje) {
                tierAltoCoincidencia.add(receta)
            } else {
                tierBajoCoincidencia.add(receta)
            }
        }

        val tierAltoBalanceado = balancearYOrdenarPorSubRangos(tierAltoCoincidencia)
        val tierBajoBalanceado = balancearYOrdenarPorSubRangos(tierBajoCoincidencia)

        return tierAltoBalanceado + tierBajoBalanceado
    }

    private fun balancearYOrdenarPorSubRangos(lista: List<RecetaconFiltro?>?): List<RecetaconFiltro> {
        if (lista.isNullOrEmpty()) return emptyList()

        val validos = lista.filterNotNull()
        val grupos = validos.groupBy { receta ->
            val c = receta.coincidencias ?: 0
            val t = receta.totalIngredientesBuscados ?: 1
            val pct = if (t > 0) (c.toDouble() / t) * 100 else 0.0
            (pct / 10).toInt()
        }.toSortedMap(Comparator.reverseOrder())

        val resultado = mutableListOf<RecetaconFiltro>()
        for ((_, subGrupo) in grupos) {
            resultado.addAll(balancearRecetas(subGrupo))
        }

        return resultado
    }
}
