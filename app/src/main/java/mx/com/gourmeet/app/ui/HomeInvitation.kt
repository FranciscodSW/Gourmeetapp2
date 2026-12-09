package mx.com.gourmeet.app.ui

import android.content.Intent

object HomeInvitation {
    const val link = "gourmeet://hogar/invitaciones"
    fun share(nombre: String) = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Invitación a mi hogar en GourMeet")
        putExtra(Intent.EXTRA_TEXT, "Te invito a compartir el hogar $nombre en GourMeet. Abre la app con la cuenta a la que te envié la invitación y acéptala en Notificaciones.\n\n$link\n\n${ShareIdentity.footer}")
    }
}
