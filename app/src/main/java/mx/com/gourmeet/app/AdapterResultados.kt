package mx.com.gourmeet.app

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import mx.com.gourmeet.app.data.models.Proveedor
import mx.com.gourmeet.app.data.models.RecetaconFiltro
import mx.com.gourmeet.app.data.models.SeccionResultados

class AdapterResultados(
    private val secciones: MutableList<SeccionResultados>,
    private val estado: Bundle,
    onProveedor: (Proveedor) -> Unit,
    private val onClick: (RecetaconFiltro) -> Unit
) : RecyclerView.Adapter<AdapterResultados.ViewHolder>() {

    private val proveedores = mutableListOf<Proveedor>()
    private val tarjetasProveedores = ProveedorAdapter(proveedores, onClick = onProveedor)
    private var inicio = false
    private var buscando = false
    private val mostrarProveedores: Boolean
        get() = inicio && !buscando && secciones.isNotEmpty() && proveedores.isNotEmpty()

    init {
        stateRestorationPolicy = StateRestorationPolicy.PREVENT_WHEN_EMPTY
    }

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val encabezado = itemView.findViewById<View>(R.id.headerCoincidencia)
        private val titulo = itemView.findViewById<TextView>(R.id.txtCoincidencia)
        private val flecha = itemView.findViewById<ImageView>(R.id.btnToggleCoincidencia)
        private val rv = itemView.findViewById<RecyclerView>(R.id.rvCoincidencia)
        private val horizontal = LinearLayoutManager(itemView.context, RecyclerView.HORIZONTAL, false)
        private var clave = ""

        init {
            rv.layoutManager = horizontal
            rv.addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    val primero = horizontal.findFirstVisibleItemPosition()
                    val vista = horizontal.findViewByPosition(primero) ?: return
                    if (primero >= 0 && rv.visibility == View.VISIBLE) {
                        estado.putInt("posicion:$clave", primero)
                        val margen = (vista.layoutParams as RecyclerView.LayoutParams).leftMargin
                        val desfase = horizontal.getDecoratedLeft(vista) - margen - rv.paddingLeft
                        estado.putInt("desfase:$clave", desfase)
                    }
                }
            })
            encabezado.setOnClickListener {
                estado.putBoolean(clave, !estado.getBoolean(clave))
                actualizarExpansion(true)
            }
        }

        fun bind(seccion: SeccionResultados?) {
            rv.stopScroll()
            clave = when {
                seccion == null -> "proveedores"
                inicio -> "inicio:${seccion.titulo}"
                else -> "resultados:${seccion.titulo}"
            }
            titulo.text = seccion?.titulo ?: itemView.context.getString(R.string.proveedores_para_ti)
            if (seccion != null) {
                rv.adapter = CoincidenciaAdapter(seccion.recetas.toMutableList(), onClick)
            } else if (rv.adapter !== tarjetasProveedores) {
                rv.adapter = tarjetasProveedores
            }
            val posicion = estado.getInt("posicion:$clave")
            if (posicion < (rv.adapter?.itemCount ?: 0)) {
                horizontal.scrollToPositionWithOffset(posicion, estado.getInt("desfase:$clave"))
            } else {
                horizontal.scrollToPositionWithOffset(0, 0)
            }
            actualizarExpansion(false)
        }

        private fun actualizarExpansion(animar: Boolean) {
            val contraida = estado.getBoolean(clave)
            val angulo = if (contraida) 0f else 180f
            rv.visibility = if (contraida) View.GONE else View.VISIBLE
            val accion = if (contraida) R.string.expandir_seccion else R.string.contraer_seccion
            encabezado.contentDescription = itemView.context.getString(accion, titulo.text)
            flecha.animate().cancel()
            if (animar) flecha.animate().rotation(angulo).setDuration(200L).start()
            else flecha.rotation = angulo
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_resultados, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        // La segunda fila de Inicio tiene su propio adaptador, sin recetas ficticias.
        val fila = when {
            !mostrarProveedores || position == 0 -> secciones[position]
            position == 1 -> null
            else -> secciones[position - 1]
        }
        holder.bind(fila)
    }

    override fun getItemCount(): Int = secciones.size + if (mostrarProveedores) 1 else 0

    fun actualizar(lista: List<SeccionResultados>, esInicio: Boolean = false) {
        inicio = esInicio
        secciones.clear()
        secciones.addAll(lista)
        notifyDataSetChanged()
    }

    fun actualizarProveedores(lista: List<Proveedor>, latitud: Double?, longitud: Double?) {
        if (lista == proveedores && tarjetasProveedores.latitudUsuario == latitud &&
            tarjetasProveedores.longitudUsuario == longitud) return

        val visible = mostrarProveedores
        proveedores.clear()
        proveedores.addAll(lista)
        tarjetasProveedores.latitudUsuario = latitud
        tarjetasProveedores.longitudUsuario = longitud
        tarjetasProveedores.notifyDataSetChanged()
        actualizarVisibilidad(visible)
    }

    fun actualizarUbicacion(latitud: Double, longitud: Double) {
        if (proveedores.isEmpty()) return
        if (tarjetasProveedores.latitudUsuario == latitud &&
            tarjetasProveedores.longitudUsuario == longitud) return
        tarjetasProveedores.latitudUsuario = latitud
        tarjetasProveedores.longitudUsuario = longitud
        tarjetasProveedores.notifyItemRangeChanged(0, proveedores.size)
    }

    fun indicarBusqueda(activa: Boolean) {
        val visible = mostrarProveedores
        buscando = activa
        actualizarVisibilidad(visible)
    }

    private fun actualizarVisibilidad(antes: Boolean) {
        if (antes == mostrarProveedores) return
        if (mostrarProveedores) notifyItemInserted(1) else notifyItemRemoved(1)
    }
}
