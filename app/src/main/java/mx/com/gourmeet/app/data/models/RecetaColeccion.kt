package mx.com.gourmeet.app.data.models

import com.google.gson.annotations.SerializedName

data class RecetaColeccion(

    @SerializedName("REC_ID")
    val REC_ID: Int,

    @SerializedName("REC_NOMBRE")
    val REC_NOMBRE: String,

    @SerializedName("REC_TIEMPO_PREPARACION")
    val REC_TIEMPO_PREPARACION: String?,

    @SerializedName("Dificultad")
    val Dificultad: String?,

    @SerializedName("Categoria")
    val Categoria: String?,

    @SerializedName("FotoReceta")
    val FotoReceta: String?,

    @SerializedName("Ingredientes")
    val Ingredientes: List<IngredienteReceta> = emptyList(),

    @SerializedName("fecha_creacion", alternate = ["REC_FECHACREACION", "REC_FECHA_CREACION", "fechaCreacion"])
    val fechaCreacion: String? = null

)