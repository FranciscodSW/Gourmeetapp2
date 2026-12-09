package mx.com.gourmeet.app

import android.content.res.ColorStateList
import android.graphics.Typeface
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import mx.com.gourmeet.app.utils.SesionUsuario
import mx.com.gourmeet.app.data.api.ApiClient
import mx.com.gourmeet.app.data.models.*
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class UserNotificationsController(private val activity: AppCompatActivity, private val root: View) {
    private val filtros = listOf("Todas", "Proveedores", "Alacena", "Planeador", "Sistema")
    private val estado = root.findViewById<TextView>(R.id.notificacionEstado)
    private val reintentar = root.findViewById<Button>(R.id.notificacionReintentar)
    private val lista = root.findViewById<RecyclerView>(R.id.notificaciones_de_usuario)
    private val chips = root.findViewById<ChipGroup>(R.id.notificacionFiltros)
    private val fuente = ResourcesCompat.getFont(activity, R.font.caviardreams)
    private var seleccion = "Todas"
    private var datos = emptyList<NotificacionUsuario>()
    private var visibles = emptyList<NotificacionUsuario>()
    private var carga: Job? = null
    private val pendientes = mutableSetOf<Int>()
    private val adaptador = NotificationAdapter()

    init {
        lista.layoutManager = LinearLayoutManager(activity)
        lista.adapter = adaptador
        filtros.forEach { nombre ->
            val chip = Chip(activity).apply {
                id = View.generateViewId()
                text = nombre
                typeface = fuente
                isCheckable = true
                isChecked = nombre == seleccion
                chipBackgroundColor = ColorStateList(arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                    intArrayOf(color(R.color.recipe_selection), color(R.color.gm_surface_secondary)))
                setTextColor(color(R.color.gm_text_primary))
                chipStrokeColor = ColorStateList.valueOf(color(R.color.azulgourmeet))
                chipStrokeWidth = dp(1).toFloat()
                setOnCheckedChangeListener { _, checked ->
                    if (checked) { seleccion = nombre; mostrar() }
                }
            }
            chips.addView(chip)
        }
        reintentar.setOnClickListener { cargar() }
    }

    fun cancelar() { carga?.cancel() }

    fun cargar() {
        carga?.cancel()
        val cliente = SesionUsuario.obtenerId(activity)
        reintentar.visibility = View.GONE
        datos = emptyList()
        mostrar()
        estado.text = if (cliente > 0) "Cargando notificaciones…" else "Inicia sesión para consultar tus notificaciones."
        estado.visibility = View.VISIBLE
        if (cliente <= 0) return
        carga = activity.lifecycleScope.launch {
            try {
                val respuesta = ApiClient.apiService.listarNotificacionesUsuario(NotificacionesUsuariosRequest(cliente))
                if (!respuesta.success) throw IllegalStateException()
                datos = respuesta.notificaciones.filter { it.CLI_ID == cliente }
                    .sortedWith(compareByDescending<NotificacionUsuario> { it.NOT_FECHA }.thenByDescending { it.NOT_ID })
                mostrar()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                estado.text = "No pudimos cargar tus notificaciones. Intenta de nuevo."
                estado.visibility = View.VISIBLE
                reintentar.visibility = View.VISIBLE
            }
        }
    }

    private fun mostrar() {
        visibles = datos.filter { seleccion == "Todas" || (if (categoria(it.NOT_TIPO) == "Invitaciones") "Sistema" else categoria(it.NOT_TIPO)) == seleccion }
        estado.text = if (seleccion == "Todas") "Todavía no tienes notificaciones." else "No hay notificaciones en $seleccion."
        estado.visibility = if (visibles.isEmpty()) View.VISIBLE else View.GONE
        adaptador.notifyDataSetChanged()
    }

    private fun color(id: Int) = ContextCompat.getColor(activity, id)
    private fun dp(value: Int) = (value * activity.resources.displayMetrics.density).toInt()
    private fun texto(value: String, size: Float = 15f, destacado: Boolean = false) = TextView(activity).apply {
        text = value
        textSize = size
        typeface = if (destacado) Typeface.create(fuente, Typeface.BOLD) else fuente
        setTextColor(color(R.color.gm_text_primary))
        setPadding(0, dp(3), 0, dp(3))
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    private fun fecha(value: String): String = try {
        LocalDateTime.parse(value, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
            .format(DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale("es", "MX")))
    } catch (_: Exception) { value }

    private fun marcarLeida(item: NotificacionUsuario) {
        if (item.NOT_LEIDA == 1 || !pendientes.add(item.NOT_ID)) return
        adaptador.notifyDataSetChanged()
        activity.lifecycleScope.launch {
            try {
                val resultado = ApiClient.apiService.marcarNotificacionLeida(MarcarNotificacionLeidaRequest(item.NOT_ID, item.CLI_ID))
                if (!resultado.success) throw IllegalStateException()
                datos = datos.map { if (it.NOT_ID == item.NOT_ID) it.copy(NOT_LEIDA = 1) else it }
            } catch (error: CancellationException) { throw error }
            catch (_: Exception) { Toast.makeText(activity, "No pudimos marcarla como leída.", Toast.LENGTH_SHORT).show() }
            finally { pendientes.remove(item.NOT_ID); mostrar() }
        }
    }

    private fun responder(item: NotificacionUsuario, aceptar: Boolean) {
        if (item.NOT_ID in pendientes) return
        MaterialAlertDialogBuilder(activity, R.style.ThemeOverlay_GourMeet_Dialog)
            .setTitle(if (aceptar) "¿Aceptar la invitación?" else "¿Rechazar la invitación?")
            .setMessage(item.NOT_MENSAJE)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton(if (aceptar) "Aceptar" else "Rechazar") { _, _ ->
                if (!pendientes.add(item.NOT_ID)) return@setPositiveButton
                adaptador.notifyDataSetChanged()
                activity.lifecycleScope.launch {
                    try {
                        val resultado = if (aceptar) {
                            val r = ApiClient.apiService.aceptarInvitacionHogar(AceptarInvitacionHogarRequest(item.NOT_ID, item.CLI_ID))
                            r.success to r.message
                        } else {
                            val r = ApiClient.apiService.rechazarInvitacionHogar(RechazarInvitacionHogarRequest(item.NOT_ID, item.CLI_ID))
                            r.success to r.message
                        }
                        if (!resultado.first) throw IllegalStateException()
                        Toast.makeText(activity, resultado.second, Toast.LENGTH_SHORT).show()
                        if (root.isShown) cargar()
                    } catch (error: CancellationException) { throw error }
                    catch (_: Exception) { Toast.makeText(activity, "No pudimos actualizar la invitación. Intenta de nuevo.", Toast.LENGTH_LONG).show() }
                    finally { pendientes.remove(item.NOT_ID); adaptador.notifyDataSetChanged() }
                }
            }.show()
    }

    private inner class NotificationAdapter : RecyclerView.Adapter<NotificationHolder>() {
        override fun getItemCount() = visibles.size
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = NotificationHolder(MaterialCardView(parent.context).apply {
            layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(12)
            }
            radius = dp(16).toFloat()
            cardElevation = 0f
            setCardBackgroundColor(color(R.color.gm_surface_secondary))
        })
        override fun onBindViewHolder(holder: NotificationHolder, position: Int) { holder.bind(visibles[position]) }
    }

    private inner class NotificationHolder(private val card: MaterialCardView) : RecyclerView.ViewHolder(card) {
        fun bind(item: NotificacionUsuario) {
            card.removeAllViews()
            card.strokeWidth = if (item.NOT_LEIDA == 0) dp(1) else 0
            card.strokeColor = color(R.color.azulgourmeet)
            val contenido = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(12), dp(16), dp(12)) }
            contenido.addView(texto(item.NOT_TITULO, 18f, true))
            if (item.NOT_LEIDA == 0) contenido.addView(texto("Nueva", 12f).apply { setTextColor(color(R.color.recipe_link)) })
            contenido.addView(texto(item.NOT_MENSAJE))
            contenido.addView(texto(fecha(item.NOT_FECHA), 12f).apply { setTextColor(color(R.color.gm_text_secondary)) })
            if (categoria(item.NOT_TIPO) == "Invitaciones") {
                if (item.NOT_ESTADO == "PENDIENTE") {
                    val botones = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
                    listOf(false, true).forEach { aceptar ->
                        botones.addView(MaterialButton(activity).apply {
                            text = if (aceptar) "Aceptar" else "Rechazar"
                            typeface = fuente
                            isEnabled = item.NOT_ID !in pendientes
                            contentDescription = "$text: ${item.NOT_TITULO}"
                            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
                            setOnClickListener { responder(item, aceptar) }
                        })
                    }
                    contenido.addView(botones)
                } else contenido.addView(texto(if (item.NOT_ESTADO == "ACEPTADA") "Aceptada" else "Rechazada").apply {
                    setTextColor(color(R.color.recipe_link))
                })
            }
            card.addView(contenido)
            card.isClickable = item.NOT_LEIDA == 0
            card.isFocusable = true
            card.setOnClickListener { marcarLeida(item) }
        }
    }

    companion object {
        fun categoria(tipo: String): String {
            val valor = tipo.uppercase(Locale.ROOT)
            return when {
                valor.contains("INVIT") -> "Invitaciones"
                valor.contains("ALACENA") || valor.contains("CADUC") -> "Alacena"
                valor.contains("PLANEADOR") -> "Planeador"
                valor.contains("PROVEEDOR") -> "Proveedores"
                valor.contains("ACTIV") -> "Sistema"
                else -> "Sistema"
            }
        }
    }
}
