package mx.com.gourmeet.app

import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import mx.com.gourmeet.app.databinding.ItemNuevaNotificaBinding

internal class NotificacionesAdapter(
    private val notificaciones: List<NotificacionVisual>,
    private val onAceptar: (NotificacionVisual) -> Unit,
    private val onEliminar: (NotificacionVisual) -> Unit,
    private val onAbrir: (NotificacionVisual) -> Unit
) : RecyclerView.Adapter<NotificacionesAdapter.NotificacionViewHolder>() {

    inner class NotificacionViewHolder(
        private val binding: ItemNuevaNotificaBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(notificacion: NotificacionVisual) {
            val context = binding.root.context
            binding.notifRemitente.text = notificacion.remitente
            binding.txtMensajeHogar.text = notificacion.mensaje
            binding.notifHogar.text = notificacion.hogar
            binding.notifHogar.visibility =
                if (notificacion.hogar.isNullOrBlank()) View.GONE else View.VISIBLE
            binding.notifTiempo.text = DateUtils.getRelativeTimeSpanString(
                notificacion.fechaMillis,
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS
            )
            binding.notifNueva.visibility = if (notificacion.leida) View.GONE else View.VISIBLE
            binding.root.strokeColor = context.getColor(
                if (notificacion.leida) R.color.gm_border else R.color.gm_accent
            )
            Glide.with(binding.imgIconoHogar)
                .load(notificacion.fotoResId ?: R.drawable.ic_icono_usuario)
                .placeholder(R.drawable.ic_icono_usuario)
                .error(R.drawable.ic_icono_usuario)
                .circleCrop()
                .into(binding.imgIconoHogar)

            val estado = when (notificacion.estadoInvitacion) {
                "pendiente" -> R.string.notif_pendiente
                "aceptada" -> R.string.notif_aceptada
                "rechazada" -> R.string.notif_rechazada
                else -> null
            }
            binding.notifRespuesta.text = estado?.let { context.getString(it) }.orEmpty()
            binding.notifRespuesta.visibility = if (estado == null) View.GONE else View.VISIBLE
            binding.contenedorBotonesHogar.visibility =
                if (notificacion.estadoInvitacion == "pendiente") View.VISIBLE else View.GONE
            binding.root.setOnClickListener { onAbrir(notificacion) }
            binding.btnGuardarMiembros.setOnClickListener { onAceptar(notificacion) }
            binding.btnCancelarMiembros.setOnClickListener { onEliminar(notificacion) }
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
