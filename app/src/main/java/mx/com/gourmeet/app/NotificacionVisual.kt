package mx.com.gourmeet.app

internal data class NotificacionVisual(
    val id: Int,
    val tipo: String,
    val fechaMillis: Long,
    val leida: Boolean,
    val estadoInvitacion: String?,
    val remitente: String,
    val hogar: String?,
    val mensaje: String,
    val fotoResId: Int?
)
