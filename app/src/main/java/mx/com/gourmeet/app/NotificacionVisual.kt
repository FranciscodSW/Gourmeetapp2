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
    val foto: String?,
    val miembroId: Int?,
    val hogarId: Int? = null,
    val puedeResponder: Boolean = false
) {
    val admiteRespuesta: Boolean
        get() = puedeResponder && tipo == "HOGAR_INVITACION" && estadoInvitacion == "pendiente"

    val categoria: String
        get() = when {
            tipo.equals("HOGAR_INVITACION", ignoreCase = true) -> "sistema"
            tipo.equals("ACTIVIDAD", ignoreCase = true) ||
                tipo.startsWith("ACTIVIDAD_", ignoreCase = true) -> "actividad"
            else -> "sistema"
        }
}
