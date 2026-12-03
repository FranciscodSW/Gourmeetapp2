package mx.com.gourmeet.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import mx.com.gourmeet.app.data.models.IngredienteAlacena
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

object NotificacionesAlacenaManager {

    const val CHANNEL_ID = "caducidad_alacena_channel"
    private const val CHANNEL_NAME = "Caducidad de Ingredientes"
    private const val CHANNEL_DESC = "Notificaciones sobre la fecha de vencimiento de tus ingredientes"

    const val EXTRA_INGREDIENTE_ID = "extra_ingrediente_id"
    const val EXTRA_INGREDIENTE_NOMBRE = "extra_ingrediente_nombre"
    const val EXTRA_ALACENA_ID = "extra_alacena_id"
    const val EXTRA_ABRIR_RECETAS_Y_ACTUALIZAR = "extra_abrir_recetas_y_actualizar"

    fun crearCanalNotificaciones(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
                description = CHANNEL_DESC
            }
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun evaluarYNotificarIngrediente(context: Context, ingrediente: IngredienteAlacena) {
        val fechaCaducidadStr = ingrediente.AI_FECHA_VENCIMIENTO
        if (fechaCaducidadStr.isNullOrBlank()) return

        val fechaCaducidad = parsearFecha(fechaCaducidadStr) ?: return
        val hoy = LocalDate.now()
        val diasRestantes = ChronoUnit.DAYS.between(hoy, fechaCaducidad)

        val titulo: String
        val mensaje: String
        val notificationId = (ingrediente.ING_ID * 31 + ingrediente.ALC_ID)

        when {
            diasRestantes == 2L -> {
                titulo = "¡Ingrediente por caducar!"
                mensaje = "Tu ingrediente '${ingrediente.ING_DESCRIPCION}' caducará en 2 días. Toca para ver recetas con este ingrediente."
            }
            diasRestantes == 1L -> {
                titulo = "¡Ingrediente por caducar mañana!"
                mensaje = "Tu ingrediente '${ingrediente.ING_DESCRIPCION}' caducará mañana. Haz clic para ver recetas y aprovecharlo."
            }
            diasRestantes == 0L -> {
                titulo = "¡Ingrediente a punto de caducar!"
                mensaje = "Tu ingrediente '${ingrediente.ING_DESCRIPCION}' caduca hoy. Toca para ver recetas e inspirarte."
            }
            diasRestantes < 0L -> {
                titulo = "¡Ingrediente caduco en tu alacena!"
                mensaje = "Tienes el ingrediente '${ingrediente.ING_DESCRIPCION}' caduco en tu alacena. Toca para revisar o actualizarlo."
            }
            else -> return // Más de 2 días de anticipación, no notificar todavía
        }

        lanzarNotificacion(
            context = context,
            notificationId = notificationId,
            titulo = titulo,
            mensaje = mensaje,
            ingredienteId = ingrediente.ING_ID,
            nombreIngrediente = ingrediente.ING_DESCRIPCION,
            alacenaId = ingrediente.ALC_ID
        )
    }

    private fun lanzarNotificacion(
        context: Context,
        notificationId: Int,
        titulo: String,
        mensaje: String,
        ingredienteId: Int,
        nombreIngrediente: String,
        alacenaId: Int
    ) {
        crearCanalNotificaciones(context)

        val intent = Intent(context, Menu_principal_free::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_INGREDIENTE_ID, ingredienteId)
            putExtra(EXTRA_INGREDIENTE_NOMBRE, nombreIngrediente)
            putExtra(EXTRA_ALACENA_ID, alacenaId)
            putExtra(EXTRA_ABRIR_RECETAS_Y_ACTUALIZAR, true)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(titulo)
            .setContentText(mensaje)
            .setStyle(NotificationCompat.BigTextStyle().bigText(mensaje))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        try {
            val notificationManager = NotificationManagerCompat.from(context)
            notificationManager.notify(notificationId, builder.build())
        } catch (e: SecurityException) {
            // Permiso POST_NOTIFICATIONS no concedido aún
        }
    }

    fun parsearFecha(fechaStr: String): LocalDate? {
        val formatos = listOf(
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy")
        )

        val limpia = fechaStr.trim()
        for (formato in formatos) {
            try {
                return LocalDate.parse(limpia.take(10), DateTimeFormatter.ofPattern("yyyy-MM-dd"))
            } catch (e: Exception) {
                try {
                    return LocalDate.parse(limpia, formato)
                } catch (_: Exception) {
                }
            }
        }
        return null
    }

    fun esIngredienteCaducado(ingrediente: IngredienteAlacena): Boolean {
        val estado = ingrediente.AI_ESTADO?.trim()?.lowercase() ?: ""
        if (estado in listOf("pasado", "descompuesto", "caducado", "vencido")) {
            return true
        }
        val fechaStr = ingrediente.AI_FECHA_VENCIMIENTO
        if (!fechaStr.isNullOrBlank()) {
            val fechaCaducidad = parsearFecha(fechaStr)
            if (fechaCaducidad != null && !fechaCaducidad.isAfter(LocalDate.now())) {
                return true
            }
        }
        return false
    }
}
