package mx.com.gourmeet.app

import java.util.Locale
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView

import mx.com.gourmeet.app.databinding.ItemNuevaNotificaBinding

internal class NotificacionesAdapter(
    private val notificaciones: List<NotificacionVisual>,
    private val accion: (NotificacionVisual, Boolean?) -> Unit
) : RecyclerView.Adapter<NotificacionesAdapter.NotificacionViewHolder>() {

    inner class NotificacionViewHolder(
        private val binding: ItemNuevaNotificaBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(notificacion: NotificacionVisual) {
            val context = binding.root.context
            binding.notifRemitente.text = notificacion.remitente
            val mensaje = notificacion.mensaje.removePrefix(notificacion.remitente + " ").trim()
            binding.txtMensajeHogar.text = mensaje.replaceFirstChar { it.uppercase() }
            binding.txtMensajeHogar.visibility = if (mensaje.isBlank() || mensaje == notificacion.remitente) View.GONE else View.VISIBLE
            binding.notifHogar.text = notificacion.hogar
            binding.filaHogar.visibility =
                if (notificacion.hogar.isNullOrBlank()) View.GONE else View.VISIBLE
            val minutos = ((System.currentTimeMillis() - notificacion.fechaMillis) / 60000).coerceAtLeast(0)
            val (cantidad, unidad) = when {
                minutos >= 1440 -> minutos / 1440 to "día"
                minutos >= 60 -> minutos / 60 to "hora"
                else -> minutos to "minuto"
            }
            val fecha = java.text.SimpleDateFormat("d MMM yyyy, HH:mm", Locale("es", "MX"))
            val tiempo = if (cantidad == 0L) "Ahora" else "Hace $cantidad $unidad" + if (cantidad == 1L) "" else "s"
            binding.notifTiempo.text = "$tiempo · ${fecha.format(java.util.Date(notificacion.fechaMillis))}"
            binding.notifNueva.visibility = if (notificacion.leida) View.GONE else View.VISIBLE
            binding.imgIconoHogar.cargarAvatar(notificacion.foto, R.drawable.ic_icono_usuario)

            val estado = when (notificacion.estadoInvitacion) {
                "pendiente" -> R.string.notif_pendiente
                "aceptada" -> R.string.notif_aceptada
                "rechazada" -> R.string.notif_rechazada
                else -> null
            }
            binding.notifRespuesta.text = estado?.let { context.getString(it) }.orEmpty()
            binding.notifRespuesta.visibility = if (estado == null) View.GONE else View.VISIBLE
            binding.contenedorBotonesHogar.visibility = if (notificacion.admiteRespuesta) View.VISIBLE else View.GONE
            binding.tarjetaAviso.setOnClickListener { if (!notificacion.leida) accion(notificacion, null) }
            binding.btnGuardarMiembros.setOnClickListener { accion(notificacion, true) }
            binding.btnCancelarMiembros.setOnClickListener { accion(notificacion, false) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotificacionViewHolder {
        val binding = ItemNuevaNotificaBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return NotificacionViewHolder(binding)
    }

    override fun onBindViewHolder(holder: NotificacionViewHolder, position: Int) {
        holder.bind(notificaciones[position])
    }

    override fun getItemCount(): Int = notificaciones.size
}
