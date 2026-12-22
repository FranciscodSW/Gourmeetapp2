package mx.com.gourmeet.app

import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import mx.com.gourmeet.app.data.api.ApiClient
import mx.com.gourmeet.app.data.models.*
import mx.com.gourmeet.app.databinding.ActivityMenuPrincipalFreeBinding
import mx.com.gourmeet.app.utils.SesionUsuario
import kotlinx.coroutines.launch
import android.app.Dialog
import android.view.ViewGroup
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.ScrollView
import androidx.core.view.children
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import androidx.core.widget.doAfterTextChanged
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.Manifest
import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.WindowManager
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ListView
import android.widget.PopupWindow
import android.widget.Toast.makeText
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import mx.com.gourmeet.app.ui.adapters.IngredienteMiniAdapter
import mx.com.gourmeet.app.utils.SesionUsuario.actualizarNombre
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.collections.emptyList
import kotlin.toString
import androidx.drawerlayout.widget.DrawerLayout
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlin.coroutines.cancellation.CancellationException

class Menu_principal_free : AppCompatActivity() {
    private var autocompleteJob: Job? = null
    private var resultadosJob: Job? = null

    private var versionAutocomplete = 0
    private var versionResultados = 0
    private var regresarDeCrearHogar = false

    private var menuAbierto = false
    private var consultaAlacena: Job? = null
    private var consultaCocina: Job? = null
    private var usuarioCocina = 0
    private var idAlacenaCocina: Int? = null
    private var ingredientesCocina = emptySet<Int>()
    private var categoriaCocina: Int? = null
    private var cocinaConsultada = false
    private var versionAlacena = 0
    private val editarMiAlacena = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        consultarAlacenaInicio()
    }
    private lateinit var binding: ActivityMenuPrincipalFreeBinding
    private lateinit var adapterNotificaciones: NotificacionesAdapter
    private val notificacionesVisibles = mutableListOf<NotificacionVisual>()
    private var filtroNotificaciones = ""
    private val filtrosNotificaciones by lazy {
        with(binding.includenotificaiones) {
            mapOf("" to filtroTodas, "actividad" to filtroActividad, "sistema" to filtroSistema)
        }
    }
    private var avisos = emptyList<NotificacionVisual>()
    private var cargandoNotificaciones = false
    private var errorNotificaciones = false
    private var modoActual = Modo.INGREDIENTES
    private var nombreUsuarioActual = ""
    enum class Modo {INGREDIENTES,RECETAS }
    private val listaProveedores = mutableListOf<Proveedor>()
    private var cargaProveedores: Job? = null
    enum class Seccion { BUSCADOR, ALACENA, PLANEADOR,LISTA_DE_COMPRAS}
    private var panelBusquedaAbierto = false
    private var seccionActual = Seccion.BUSCADOR
    private var textoBusqueda = ""
    private var busquedaProveedorAbierta = false
    private val ingredientesSeleccionados = mutableListOf<BuscarIngredientes>()
    private lateinit var seleccionadosAdapter: SeleccionadosAdapter
    private val recetasSeleccionadas = mutableListOf<BuscarRecetas>()
    private lateinit var recetasAdapter: RecetasAdapter
    private var categoriaSeleccionada: Int? = null
    private lateinit var adapterResultados: AdapterResultados
    private lateinit var adapter: IngredienteAdapter
    private lateinit var adapterSeccionesProveedores: SeccionesProveedoresAdapter
    private var latitudUsuario: Double? = null
    private var longitudUsuario: Double? = null
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private val listaAlacenas = mutableListOf<Alacena>()
    private var alacenaSeleccionada: Alacena? = null
    private var ingredienteSeleccionadoId: Int? = null
    private lateinit var adapterConsumePrimero: IngredienteAlacenaAdapter
    private lateinit var adapterMisIngredientes: IngredienteAlacenaAdapter
    private lateinit var adapterCategoriasIngredientes: CategoriaIngredientesAdapter
    private enum class ModoIngrediente {
        AGREGAR,
        EDITAR,
        USAR_EN_RECETA
    }
    private val solicitarPermisosUbicacion =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permisos ->
            val fineLocation =
                permisos[
                    Manifest.permission.ACCESS_FINE_LOCATION
                ] ?: false
            val coarseLocation =
                permisos[
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ] ?: false
            Log.d(
                "UBICACION",
                "RESULTADO FINE = $fineLocation"
            )
            Log.d(
                "UBICACION",
                "RESULTADO COARSE = $coarseLocation"
            )
            // ==========================================
            // PERMISO CONCEDIDO
            // ==========================================

            if (fineLocation || coarseLocation) {
                Log.d(
                    "UBICACION",
                    "PERMISO CONCEDIDO"
                )
                obtenerUbicacionUsuario()
                return@registerForActivityResult
            }


            // ==========================================
            // PERMISO RECHAZADO
            // ==========================================

            Log.d(
                "UBICACION",
                "PERMISO RECHAZADO"
            )


            val puedeVolverAPreguntar =
                ActivityCompat.shouldShowRequestPermissionRationale(
                    this,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) ||
                        ActivityCompat.shouldShowRequestPermissionRationale(
                            this,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )


            if (puedeVolverAPreguntar) {

                // ======================================
                // TODAVÍA PODEMOS VOLVER A SOLICITAR
                // ======================================

                mostrarDialogoPermisoUbicacion()

            } else {

                // ======================================
                // ANDROID YA NO MOSTRARÁ EL PERMISO
                // ======================================

                mostrarDialogoIrConfiguracion()
            }
        }
    var familiaIngredienteSeleccionado: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding =
            ActivityMenuPrincipalFreeBinding.inflate(layoutInflater)

        setContentView(binding.root)
        if (savedInstanceState != null &&
            supportFragmentManager.findFragmentById(R.id.containerDetalleReceta) is DetalleRecetaFragment
        ) {
            binding.containerDetalleReceta.visibility = View.VISIBLE
        }
        if (resources.configuration.smallestScreenWidthDp < 600) {
            configurarPerfilTelefono()
        }

        // =========================================================
        // BOTÓN ATRÁS
        // =========================================================

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {

                override fun handleOnBackPressed() {
                    if (menuAbierto) {
                        cerrarMenu()
                        return
                    }
                    if (binding.fondoPerfilTelefono.visibility == View.VISIBLE) {
                        if (binding.panelPreferenciasCuenta.visibility == View.VISIBLE) {
                            cerrarPreferenciasCuenta()
                        } else {
                            cerrarPerfilTelefono()
                        }
                        return
                    }
                    if (binding.panelnotificaciones.visibility == View.VISIBLE) {
                        cerrarNotificaciones_usuario()
                        return
                    }

                    // ======================================
                    // DETALLE DE RECETA ABIERTO
                    // ======================================

                    if (
                        binding.containerDetalleReceta.visibility ==
                        View.VISIBLE
                    ) {

                        cerrarDetalleReceta()

                        return
                    }


                    // ======================================
                    // DETALLE DE PROVEEDOR ABIERTO
                    // ======================================

                    if (
                        binding.containerDetalleProveedor.visibility ==
                        View.VISIBLE
                    ) {

                        cerrarDetalleProveedor()

                        return
                    }


                    // ======================================
                    // MIS COLECCIONES ABIERTAS
                    // ======================================

                    if (
                        binding.rvMisColeccionesProveedores.visibility ==
                        View.VISIBLE
                    ) {

                        cerrarMisColeccionesProveedores()

                        return
                    }


                    // ======================================
                    // FILTROS ABIERTOS
                    // ======================================

                    if (
                        binding.panelFiltrosProveedores.visibility ==
                        View.VISIBLE
                    ) {

                        cerrarFiltrosProveedores()

                        return
                    }


                    // ======================================
                    // BÚSQUEDA DE PROVEEDOR ABIERTA
                    // ======================================

                    if (busquedaProveedorAbierta) {

                        cerrarBusquedaProveedor()

                        return
                    }


                    // ======================================
                    // PREFERENCIAS DE CUENTA
                    // ======================================

                    if (
                        binding.panelPreferenciasCuenta.visibility ==
                        View.VISIBLE
                    ) {

                        cerrarPreferenciasCuenta()

                        return
                    }


                    if (binding.drawerLayout.isDrawerOpen(GravityCompat.END)) {
                        binding.drawerLayout.closeDrawer(GravityCompat.END)
                        return
                    }
                    if (binding.panelProveedores.visibility == View.VISIBLE) {
                        binding.btnProveedores.performClick()
                        return
                    }

                if (seccionActual != Seccion.BUSCADOR) {
                    navegarSeccion(Seccion.BUSCADOR)
                    return
                }
                confirmarSalida()
                }
            }
        )


        // =========================================================
        // INICIALIZACIÓN GENERAL
        // =========================================================


        cargarInformacionUsuario()
        inicializarMenuLateral()
        configurarPreferenciasCuenta()
        configurarNotificaciones()
        configurarBarraInferior()
        fusedLocationClient =
            LocationServices.getFusedLocationProviderClient(this)
        inicializarProveedores()
        configurarBusquedaProveedores()
        // =========================================================
        // UBICACIÓN
        // =========================================================

        fusedLocationClient =
            LocationServices.getFusedLocationProviderClient(this)
        inicializarProveedores()
        configurarBusquedaProveedores()
        if (tienePermisoUbicacion()) {
            obtenerUbicacionUsuario()
        }

        // =========================================================
        // BACK STACK
        // =========================================================
        supportFragmentManager.addOnBackStackChangedListener {
            if (
                supportFragmentManager.backStackEntryCount == 0
            ) {
                binding.containerDetalleReceta.visibility = View.GONE
                binding.containerDetalleProveedor.visibility = View.GONE
            }
        }


        // =========================================================
        // MODO ACTUAL
        // =========================================================

        actualizarModo()


        // =========================================================
        // BOTÓN AGREGAR INGREDIENTE
        // =========================================================

        val btnAgregarIngrediente =
            binding.panelAlacena.findViewById<MaterialButton>(
                R.id.btnAgregarIngrediente
            )


        btnAgregarIngrediente.setOnClickListener {

            mostrarDialogAgregarIngrediente()
        }


        // =========================================================
        // BUSCADOR
        // =========================================================

        binding.editBusqueda.setOnEditorActionListener { _, _, _ ->

            true
        }


        binding.editBusqueda.addTextChangedListener {
            val texto = it.toString()
            textoBusqueda = texto
            if (texto.length < 2) {
                autocompleteJob?.cancel()
                binding.panelingredietes.visibility = View.GONE
                binding.rvResultados.visibility = View.GONE
            }
            if (::adapterResultados.isInitialized) {
                adapterResultados.indicarBusqueda(texto.isNotBlank())
            }


            if (texto.length >= 2) {

                if (
                    modoActual == Modo.INGREDIENTES
                ) {

                    buscarIngredientes(texto)

                } else {

                    buscarRecetas(texto)
                }
            }
        }


        // =========================================================
        // BOTÓN PROVEEDORES
        // =========================================================
        binding.btnProveedores.setOnClickListener {
            cerrarPerfilTelefono()


            // ==========================================
            // CERRAR PANEL
            // ==========================================

            if (
                binding.panelProveedores.visibility ==
                View.VISIBLE
            ) {

                binding.panelProveedores.animate()
                    .translationX(
                        -binding.panelProveedores.width.toFloat()
                    )
                    .setDuration(300)
                    .withEndAction {

                        binding.panelProveedores.visibility =
                            View.GONE

                        binding.panelProveedores.translationX = 0f
                        actualizarSeleccionBarraInferior()
                    }
                    .start()

                return@setOnClickListener
            }


            // ==========================================
            // VERIFICAR UBICACIÓN
            // ==========================================

            if (!tienePermisoUbicacion()) {

                mostrarDialogoPermisoUbicacion()

                return@setOnClickListener
            }
            // ==========================================
            // CERRAR MIS COLECCIONES
            // ==========================================
            binding.rvMisColeccionesProveedores.visibility =
                View.GONE
            // ==========================================
            // MOSTRAR LISTA NORMAL
            // ==========================================
            if (listaProveedores.isNotEmpty()) {
                binding.rvProveedores.visibility =
                    View.VISIBLE
                binding.layoutSinProveedores.visibility =
                    View.GONE
            } else {
                binding.rvProveedores.visibility =
                    View.GONE
                binding.layoutSinProveedores.visibility =
                    View.VISIBLE
            }
            // ==========================================
            // ABRIR PANEL
            // ==========================================
            binding.panelProveedores.visibility =
                View.VISIBLE

            actualizarSeleccionBarraInferior()
            binding.panelProveedores.post {
                if (binding.panelProveedores.visibility != View.VISIBLE) return@post

                binding.panelProveedores.translationX =
                    -binding.panelProveedores.width.toFloat()

                binding.panelProveedores.animate()
                    .translationX(0f)
                    .setDuration(300)
                    .start()
            }

            // ==========================================
            // CARGAR PROVEEDORES
            // ==========================================

            cargarProveedores()
        }
        // =========================================================
        // BLOQUEAR ENTER
        // =========================================================
        binding.editBusqueda.setOnKeyListener { _, keyCode, event ->

            if (
                keyCode == KeyEvent.KEYCODE_ENTER &&
                event.action == KeyEvent.ACTION_DOWN
            ) {

                true

            } else {

                false
            }
        }
        // =========================================================
        // ADAPTER DE INGREDIENTES
        // =========================================================

        adapter =
            IngredienteAdapter(
                emptyList()
            ) { ingrediente ->

                moverASeleccionados(ingrediente)

                binding.rvResultados.visibility =
                    View.GONE

                binding.panelingredietes.visibility =
                    View.GONE

                binding.editBusqueda.setText("")
            }


        // =========================================================
        // ADAPTER DE RESULTADOS
        // =========================================================

        val estadoInicio = savedStateRegistry.consumeRestoredStateForKey("secciones_inicio") ?: Bundle()
        categoriaSeleccionada = estadoInicio.getInt("categoria").takeIf { it in 1..5 }
        if (estadoInicio.getBoolean("porReceta")) modoActual = Modo.RECETAS
        if (estadoInicio.getInt("cliente") == SesionUsuario.obtenerId(this)) {
            idAlacenaCocina = estadoInicio.getInt("alacena").takeIf { it > 0 }
        }
        savedStateRegistry.registerSavedStateProvider("secciones_inicio") {
            Bundle(estadoInicio).apply {
                putInt("categoria", categoriaSeleccionada ?: 0)
                putBoolean("porReceta", modoActual == Modo.RECETAS)
                putInt("cliente", usuarioCocina)
                putInt("alacena", idAlacenaCocina ?: 0)
            }
        }
        adapterResultados =
            AdapterResultados(
                mutableListOf(),
                estadoInicio,
                ::abrirDetalleProveedor
            ) { receta ->

                abrirDetalleReceta(
                    receta.REC_ID
                )
            }


        // =========================================================
        // ADAPTER CONSUME PRIMERO
        // =========================================================

        adapterConsumePrimero =
            IngredienteAlacenaAdapter(
                emptyList()
            ) { ingredienteSeleccionado ->

                mostrarDialogAgregarIngrediente(
                    ingredienteSeleccionado
                )
            }


        // =========================================================
        // ADAPTER MIS INGREDIENTES
        // =========================================================

        adapterMisIngredientes =
            IngredienteAlacenaAdapter(
                emptyList()
            ) { ingredienteSeleccionado ->
                mostrarDialogAgregarIngrediente(
                    ingredienteSeleccionado
                )
            }


        // =========================================================
        // ADAPTER CATEGORÍAS
        // =========================================================

        adapterCategoriasIngredientes =
            CategoriaIngredientesAdapter(
                emptyList()
            ) { ingredienteSeleccionado ->
                mostrarDialogAgregarIngrediente(
                    ingredienteSeleccionado
                )
            }


        // =========================================================
        // RECYCLER VIEWS DE ALACENA
        // =========================================================

        val rvConsumePrimero =
            binding.panelAlacena.findViewById<RecyclerView>(
                R.id.rvConsumePrimero
            )


        val rvMisIngredientes =
            binding.panelAlacena.findViewById<RecyclerView>(
                R.id.rvMisIngredientes
            )


        // =========================================================
        // CONSUME PRIMERO
        // =========================================================

        rvConsumePrimero.layoutManager =
            LinearLayoutManager(
                this,
                LinearLayoutManager.HORIZONTAL,
                false
            )


        rvConsumePrimero.adapter =
            adapterConsumePrimero


        // =========================================================
        // MIS INGREDIENTES POR CATEGORÍA
        // =========================================================

        rvMisIngredientes.layoutManager =
            LinearLayoutManager(
                this,
                LinearLayoutManager.VERTICAL,
                false
            )


        rvMisIngredientes.adapter =
            adapterCategoriasIngredientes


        // =========================================================
        // RECYCLER PRINCIPAL
        // =========================================================

        binding.rvPrincipal.layoutManager =
            LinearLayoutManager(this)


        binding.rvPrincipal.adapter =
            adapterResultados


        binding.rvPrincipal.layoutManager =
            LinearLayoutManager(this)


        binding.rvPrincipal.adapter =
            adapterResultados


        // =========================================================
        // RESULTADOS DE BÚSQUEDA
        // =========================================================

        binding.rvResultados.layoutManager =
            GridLayoutManager(
                this,
                1,
                GridLayoutManager.HORIZONTAL,
                false
            )


        binding.rvResultados.adapter =
            adapter





        // =========================================================
        // ALACENA
        // =========================================================

        binding.panelAlacena
            .findViewById<MaterialButton>(
                R.id.actAlacena
            )
            .setOnClickListener {

                mostrarMenuMisAlacenas()
            }


        // =========================================================
        // CAMBIAR MODO INGREDIENTES / RECETAS
        // =========================================================

        binding.opModo.setOnClickListener {

            // Evitar conservar resultados del modo anterior
            limpiarResultadosAlCambiarModo()

            modoActual = when (modoActual) {
                Modo.INGREDIENTES -> Modo.RECETAS
                Modo.RECETAS -> Modo.INGREDIENTES
            }

            // Actualizar encabezados
            binding.txtTitulo.text = when (modoActual) {
                Modo.INGREDIENTES -> "Ingredientes"
                Modo.RECETAS -> "Recetas"
            }

            actualizarModo()
            cerrarMenu()


            // Recuperar la búsqueda en el modo nuevo
            if (textoBusqueda.length >= 2) {

                when (modoActual) {

                    Modo.INGREDIENTES -> {
                        buscarIngredientes(textoBusqueda)
                    }

                    Modo.RECETAS -> {
                        buscarRecetas(textoBusqueda)
                    }
                }
            }

            actualizarBusquedaCategoria()
        }


        // =========================================================
        // FLECHA DEL MENÚ
        // =========================================================

        binding.imgFiltro.setOnClickListener {
            if (menuAbierto) cerrarMenu() else mostrarMenuAnimado()
        }
        opcionesCategoria.forEachIndexed { indice, opcion ->
            opcion.setOnClickListener {
                val categoria = indice.takeIf { it != 0 }
                val cambio = categoriaSeleccionada != categoria
                categoriaSeleccionada = categoria
                actualizarCategoria()
                if (cambio) {
                    consultaCocina?.cancel()
                    cocinaConsultada = false
                    adapterResultados.actualizarCocina(null, emptyMap())
                    actualizarBusquedaCategoria()
                }
            }
        }
        actualizarCategoria()
        actualizarModo()


        // =========================================================
        // EXPANDIR BÚSQUEDA
        // =========================================================

        binding.barraExpandirBusqueda.setOnClickListener {

            if (!panelBusquedaAbierto) {

                abrirPanelBusqueda()

            } else {

                cerrarPanelBusqueda()
            }


            panelBusquedaAbierto =
                !panelBusquedaAbierto
        }


        // =========================================================
        // BÚSQUEDA DE PROVEEDORES
        // =========================================================

        binding.headerProveedores.btnbuscar.setOnClickListener {

            if (busquedaProveedorAbierta) {

                cerrarBusquedaProveedor()

            } else {

                abrirBusquedaProveedor()
            }
        }


        // =========================================================
        // MAPA DE PROVEEDORES
        // =========================================================

        binding.headerProveedores.btnubicaion.setOnClickListener {

            val proveedoresMapa =
                listaProveedores.mapNotNull { proveedor ->

                    val latitud =
                        proveedor.Pro_Latitud?.toDoubleOrNull()

                    val longitud =
                        proveedor.Pro_Longitud?.toDoubleOrNull()


                    if (
                        latitud != null &&
                        longitud != null
                    ) {

                        ProveedorMapa(
                            id =
                                proveedor.Id_Proveedor.toString(),

                            nombre =
                                proveedor.Pro_nombre
                                    ?: "Proveedor",

                            latitud =
                                latitud,

                            longitud =
                                longitud,

                            fotoPerfil =
                                proveedor.Pro_Foto_Perfil
                        )

                    } else {

                        null
                    }
                }


            val intent =
                Intent(
                    this,
                    MapaProveedoresActivity::class.java
                )


            intent.putExtra(
                MapaProveedoresActivity.EXTRA_PROVEEDORES,
                ArrayList(proveedoresMapa)
            )


            startActivity(intent)
        }


        // =========================================================
        // MIS COLECCIONES DE PROVEEDORES
        // =========================================================

        binding.headerProveedores.btnmiscoleccionesprovedor
            .setOnClickListener {

                mostrarMisColeccionesProveedores()
            }


        // =========================================================
        // FILTROS DE PROVEEDORES
        // =========================================================

        binding.headerProveedores.btnfiltros.setOnClickListener {

            if (
                binding.panelFiltrosProveedores.visibility ==
                View.VISIBLE
            ) {

                cerrarFiltrosProveedores()


                binding.headerProveedores.btnfiltros
                    .setImageResource(
                        R.drawable.ic_filtro
                    )

            } else {

                if (
                    binding.rvMisColeccionesProveedores.visibility ==
                    View.VISIBLE
                ) {

                    cerrarMisColeccionesProveedores()
                }


                binding.headerProveedores.btnfiltros
                    .setImageResource(
                        R.drawable.ic_filtro
                    )


                abrirFiltrosProveedores()
            }
        }


        // =========================================================
        // CERRAR FILTROS
        // =========================================================

        binding.panelFiltrosProveedores
            .findViewById<ImageView>(
                R.id.btnCerrarFiltros
            )
            .setOnClickListener {

                cerrarFiltrosProveedores()
            }


        // =========================================================
        // LIMPIAR FILTROS
        // =========================================================

        binding.panelFiltrosProveedores
            .findViewById<MaterialButton>(
                R.id.btnLimpiarFiltros
            )
            .setOnClickListener {

                limpiarFiltrosProveedores()
            }


        // =========================================================
        // APLICAR FILTROS
        // =========================================================

        binding.panelFiltrosProveedores
            .findViewById<MaterialButton>(
                R.id.btnAplicarFiltros
            )
            .setOnClickListener {

                aplicarFiltrosProveedores()
            }


        // =========================================================
        // INGREDIENTES SELECCIONADOS
        // =========================================================


        seleccionadosAdapter =
            SeleccionadosAdapter(
                ingredientesSeleccionados
            ) { ingrediente ->

                // Eliminar ingrediente
                ingredientesSeleccionados.remove(ingrediente)

                // Actualizar lista visual
                seleccionadosAdapter.notifyDataSetChanged()

                // Actualizar las recetas según el estado actual
                actualizarBusquedaCategoria()
            }



        binding.rvSeleccionados.layoutManager =
            GridLayoutManager(
                this,
                1,
                GridLayoutManager.HORIZONTAL,
                false
            )


        binding.rvSeleccionados.adapter =
            seleccionadosAdapter





        // =========================================================
        // PERFIL
        // =========================================================

        binding.btnPerfil.setOnClickListener {
            if (binding.fondoPerfilTelefono.visibility == View.VISIBLE) {
                cerrarPerfilTelefono()
                return@setOnClickListener
            }
            cargarInformacionUsuario()
            if (binding.drawerDerecho.parent === binding.tarjetaPerfilTelefono) {
                currentFocus?.let { vista ->
                    val teclado = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                    teclado.hideSoftInputFromWindow(vista.windowToken, 0)
                    vista.clearFocus()
                }
                binding.fondoPerfilTelefono.visibility = View.VISIBLE
                actualizarSeleccionBarraInferior()
            } else {
                binding.drawerLayout.openDrawer(GravityCompat.END)
            }
        }


        // =========================================================
        // RECETAS INICIO
        // =========================================================

        cargarRecetasInicio()
        consultarAlacenaInicio()
        cargarProveedores()
    }
    companion object {
        private const val REQUEST_PERMISO_UBICACION = 1001
    }
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {

        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )


        if (
            requestCode ==
            REQUEST_PERMISO_UBICACION
        ) {

            if (
                grantResults.isNotEmpty() &&
                grantResults.any {
                    it == PackageManager.PERMISSION_GRANTED
                }
            ) {

                // ======================================
                // PERMISO CONCEDIDO
                // ======================================

                obtenerUbicacionUsuario()

                cargarProveedores()

            } else {

                // ======================================
                // PERMISO RECHAZADO
                // ======================================

                makeText(
                    this,
                    "Necesitamos tu ubicación para mostrar proveedores cercanos.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    override fun dispatchTouchEvent(event: android.view.MotionEvent): Boolean {
        if (menuAbierto && event.actionMasked == android.view.MotionEvent.ACTION_DOWN) {
            val area = android.graphics.Rect()
            val dentro = listOf(binding.imgFiltro, binding.menuCategorias).any {
                it.getGlobalVisibleRect(area) && area.contains(event.rawX.toInt(), event.rawY.toInt())
            }
            if (!dentro) cerrarMenu()
        }
        return super.dispatchTouchEvent(event)
    }

    private fun cerrarMenu() {
        if (!menuAbierto) return
        menuAbierto = false
        ocultarMenuAnimado()
    }
    private fun actualizarModo() {
        binding.editBusqueda.hint = if (modoActual == Modo.INGREDIENTES) "Buscar ingredientes…" else "Buscar recetas…"
        if (modoActual == Modo.INGREDIENTES) {
            binding.imgModo.setImageResource(R.drawable.ic_recetas)
            binding.txtModo.text = "Recetas"
        } else {
            binding.imgModo.setImageResource(R.drawable.ic_ingredientes)
            binding.txtModo.text = "Ingredientes"
        }
    }
    private fun mostrarMenuAnimado() {
        menuAbierto = true
        val teclado = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        teclado.hideSoftInputFromWindow(binding.editBusqueda.windowToken, 0)
        binding.editBusqueda.clearFocus()
        binding.menuCategorias.apply {
            animate().cancel()
            visibility = View.VISIBLE
            bringToFront()
            alpha = 0f
            translationY = 8 * resources.displayMetrics.density
            animate().alpha(1f).translationY(0f).setDuration(160).start()
        }
    }

    private fun ocultarMenuAnimado() {
        binding.menuCategorias.animate().cancel()
        binding.menuCategorias.visibility = View.GONE
    }

    // El orden de esta lista corresponde a los identificadores de categoría de la API.
    private val opcionesCategoria by lazy {
        with(binding) { listOf(opTodas, opSnack, opBebida, opPlatoFuerte, opPostre, opEntrada) }
    }

    private fun actualizarCategoria() = with(binding) {
        val opciones = opcionesCategoria
        val indice = categoriaSeleccionada ?: 0
        opciones.forEachIndexed { posicion, opcion ->
            opcion.isSelected = indice == posicion
            opcion.setBackgroundResource(if (opcion.isSelected) R.drawable.bg_nav_seleccion else 0)
        }
        val activa = opciones[indice]
        val nombre = (activa.getChildAt(1) as TextView).text.toString()
        val logos = intArrayOf(R.drawable.ic_logo_circular, R.drawable.ic_logo_morado,
            R.drawable.ic_logo_naranja, R.drawable.ic_logo_azul, R.drawable.ic_logo_rosa,
            R.drawable.ic_logo_verde)
        val titulo = if (indice != 0) nombre else if (modoActual == Modo.RECETAS) "Recetas" else "Ingredientes"
        cambiarEncabezado(titulo, logos[indice])
        imgFiltro.imageTintList = if (indice == 0) ContextCompat.getColorStateList(
            this@Menu_principal_free, R.color.gm_on_primary) else null
        val icono = (activa.getChildAt(0) as ImageView).drawable
        imgFiltro.setImageDrawable(icono.constantState?.newDrawable(resources)?.mutate() ?: icono)
        imgFiltro.contentDescription = getString(R.string.categoria_activa, nombre)
    }

    private fun mostrarSeccionAlacena() {
        binding.rvPrincipal.visibility = View.GONE
        binding.panelingredietes.visibility = View.GONE
        binding.panelBusqueda.visibility = View.GONE
        binding.panelPlaneador.visibility = View.GONE
        binding.panelAlacena.visibility = View.VISIBLE
        binding.panelAlacena.bringToFront()
        binding.barraInferior.bringToFront()
        cargarAlacenas()
    }

    private fun ocultarSeccionAlacena() {

        binding.panelAlacena.visibility =
            View.GONE
    }
    private fun mostrarSeccionBuscador() {

        // Ocultar los demás paneles.
        binding.panelAlacena.visibility = View.GONE
        binding.panelPlaneador.visibility = View.GONE

        // Mostrar el buscador.
        binding.rvPrincipal.visibility = View.VISIBLE
        binding.panelBusqueda.visibility = View.VISIBLE
        if (!cocinaConsultada && ingredientesCocina.isNotEmpty()) actualizarCocina()

        // Mantener los elementos del buscador al frente.
        binding.rvPrincipal.bringToFront()
        binding.panelingredietes.bringToFront()
        binding.panelBusqueda.bringToFront()

        // La barra inferior siempre debe permanecer visible.
        binding.barraInferior.bringToFront()
    }

    private fun cambiarEncabezado(titulo: String, imagen: Int) {
        binding.txtTitulo.text = titulo
        binding.imgLogo.setImageResource(imagen)
        cerrarMenu()
    }
    private fun abrirPanelBusqueda() {
        binding.cardSeleccionados.visibility = View.VISIBLE
        binding.cardSeleccionados.alpha = 0f
        binding.cardSeleccionados.translationY = 50f
        binding.cardSeleccionados.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(250)
            .start()
    }
    private fun cerrarPanelBusqueda() {
        binding.cardSeleccionados.animate()
            .alpha(0f)
            .translationY(50f)
            .setDuration(250)
            .withEndAction {
                binding.cardSeleccionados.visibility = View.GONE
            }
            .start()
    }
    private fun buscarIngredientes(texto: String) {

        val version = ++versionAutocomplete

        autocompleteJob?.cancel()

        autocompleteJob = lifecycleScope.launch {

            try {

                val respuesta =
                    ApiClient.apiService.autocompleteIngredientes(texto)

                // Ignorar respuestas antiguas
                if (version != versionAutocomplete) return@launch

                if (modoActual != Modo.INGREDIENTES) return@launch

                if (respuesta.success) {

                    binding.rvResultados.adapter = adapter

                    binding.rvResultados.visibility = View.VISIBLE
                    binding.panelingredietes.visibility = View.VISIBLE

                    adapter.updateData(respuesta.ingredientes)
                }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                Log.e("BUSQUEDA", "Error buscando ingredientes", e)
            }
        }
    }
    private fun buscarRecetas(texto: String) {
        val version = ++versionAutocomplete
        autocompleteJob?.cancel()
        autocompleteJob = lifecycleScope.launch {
            try {
                val response = ApiClient.apiService.autocompleteRecetas(texto)
                if (version != versionAutocomplete || modoActual != Modo.RECETAS) return@launch
                if (response.success) {
                    binding.rvResultados.visibility = View.VISIBLE
                    binding.panelingredietes.visibility = View.VISIBLE
                    val lista = response.recetas
                    recetasAdapter = RecetasAdapter(lista) { receta ->
                        moverRecetasSeleccionadas(receta)
                        binding.rvResultados.visibility = View.GONE
                        binding.panelingredietes.visibility = View.GONE
                        binding.editBusqueda.setText("")
                    }
                    binding.rvResultados.adapter = recetasAdapter
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
    private fun moverRecetasSeleccionadas(receta: BuscarRecetas) {

        val yaExiste = recetasSeleccionadas.any {
            it.id == receta.id
        }
        if (!yaExiste) {
            recetasSeleccionadas.add(receta)
            recetasAdapter.notifyDataSetChanged()
            cargarRecetasPorNombre(receta.nombre)
        }
    }
    private fun moverASeleccionados(ingrediente: BuscarIngredientes) {
        val yaExiste = ingredientesSeleccionados.any {
            it.id == ingrediente.id
        }
        if (!yaExiste) {
            ingredientesSeleccionados.add(ingrediente)
            seleccionadosAdapter.notifyDataSetChanged()
            cargarRecetasPorIngredientes()
        }
    }
    private fun cargarRecetasInicio() {
        val versionInicio = ++versionResultados
        adapterResultados.indicarBusqueda(!binding.editBusqueda.text.isNullOrBlank())
        actualizarCocina()
        resultadosJob?.cancel()
        resultadosJob = lifecycleScope.launch {
            try {
                val request = RecetasInicioRequest(categoriaId = categoriaSeleccionada ?: 0)
                val response = ApiClient.apiService.getRecetasInicio(request)
                check(response.success)
                if (versionInicio == versionResultados) {
                    val secciones = listOf(
                        SeccionResultados("Más recientes", response.coincidencia),
                        SeccionResultados("Menos calorías", response.calorias),
                        SeccionResultados("Preparación rápida", response.tiempo),
                        SeccionResultados("Más económicas", response.gasto),
                        SeccionResultados("Sin lácteos", response.sin_lacteos),
                        SeccionResultados("Sin azúcar", response.sin_azucar),
                        SeccionResultados("Difíciles", response.dificultad))
                    adapterResultados.actualizar(secciones, esInicio = true)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                if (versionInicio == versionResultados) {
                    adapterResultados.actualizar(emptyList(), esInicio = true)
                    Toast.makeText(this@Menu_principal_free, "No se pudieron cargar las recetas.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    private fun cargarRecetasPorIngredientes() {
        val version = ++versionResultados
        adapterResultados.indicarBusqueda(true)
        resultadosJob?.cancel()
        resultadosJob = lifecycleScope.launch {
            try {
                val request = FiltrosRecetasRequest(
                    ingredientes = ingredientesSeleccionados.map { it.id },
                    categoriaId = categoriaSeleccionada
                )
                val response = ApiClient.apiService.getFiltrosRecetas(request)
                if (response.success && version == versionResultados) {
                    val secciones = listOf(
                        SeccionResultados("Coincidencia", response.coincidencia),
                        SeccionResultados("Calorías", response.calorias),
                        SeccionResultados("Tiempo", response.tiempo),
                        SeccionResultados("Gasto", response.gasto),
                        SeccionResultados("Sin lácteos", response.sin_lacteos),
                        SeccionResultados("Sin azúcar", response.sin_azucar),
                        SeccionResultados("Dificultad", response.dificultad)
                    )
                    adapterResultados.actualizar(secciones)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
    private fun cargarRecetasPorNombre(nombreReceta: String) {
        val version = ++versionResultados
        adapterResultados.indicarBusqueda(true)
        resultadosJob?.cancel()
        resultadosJob = lifecycleScope.launch {
            try {
                val request =
                    FiltrosRecetasNombreRequest(
                        busqueda = nombreReceta,
                        categoriaId = categoriaSeleccionada
                    )
                val response =
                    ApiClient.apiService.getFiltrosRecetasNombre(request)
                if (response.success && version == versionResultados) {
                    val secciones = listOf(
                        SeccionResultados(
                            "Coincidencia",
                            response.coincidencia
                        ),
                        SeccionResultados(
                            "Calorías",
                            response.calorias
                        ),
                        SeccionResultados(
                            "Tiempo",
                            response.tiempo
                        ),
                        SeccionResultados(
                            "Gasto",
                            response.gasto
                        ),
                        SeccionResultados(
                            "Sin lácteos",
                            response.sin_lacteos
                        ),
                        SeccionResultados(
                            "Sin azúcar",
                            response.sin_azucar
                        ),
                        SeccionResultados(
                            "Dificultad",
                            response.dificultad
                        )
                    )
                    adapterResultados.actualizar(secciones)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

    }
    fun abrirDetalleReceta(recetaId: Int) {

        // ==========================================
        // VALIDAR RECETA
        // ==========================================

        if (recetaId <= 0) {
            return
        }


        // ==========================================
        // OCULTAR TECLADO
        // ==========================================

        currentFocus?.let { view ->

            val imm =
                getSystemService(
                    INPUT_METHOD_SERVICE
                ) as InputMethodManager

            imm.hideSoftInputFromWindow(
                view.windowToken,
                0
            )

            view.clearFocus()
        }


        // ==========================================
        // OCULTAR DETALLE DEL PROVEEDOR
        // ==========================================

        binding.containerDetalleProveedor.visibility =
            View.GONE


        // ==========================================
        // MOSTRAR DETALLE DE RECETA
        // ==========================================

        binding.containerDetalleReceta.visibility =
            View.VISIBLE


        // ==========================================
        // CREAR DETALLE DE RECETA
        // ==========================================

        val fragment =
            DetalleRecetaFragment.newInstance(
                recetaId
            )


        // ==========================================
        // ABRIR FRAGMENT
        // ==========================================

        supportFragmentManager
            .beginTransaction()
            .replace(
                R.id.containerDetalleReceta,
                fragment
            )
            .addToBackStack(null)
            .commit()
    }
    private fun cerrarDetalleProveedor() {

        // ==========================================
        // OCULTAR DETALLE DEL PROVEEDOR
        // ==========================================

        binding.containerDetalleProveedor.visibility =
            View.GONE


        // Desde Inicio, volver al mismo carrusel sin abrir la ventana de Proveedores.
        if (binding.panelProveedores.visibility != View.VISIBLE &&
            supportFragmentManager.backStackEntryCount > 0
        ) {
            supportFragmentManager.popBackStack()
            return
        }


        // ==========================================
        // ELIMINAR FRAGMENT DEL DETALLE
        // ==========================================

        supportFragmentManager.findFragmentById(
            R.id.containerDetalleProveedor
        )?.let { fragment ->

            supportFragmentManager.beginTransaction()
                .remove(fragment)
                .commit()
        }
    }


    private fun actualizarBusquedaCategoria() {

        when (modoActual) {

            Modo.INGREDIENTES -> {

                if (ingredientesSeleccionados.isNotEmpty()) {

                    // Buscar con los ingredientes seleccionados
                    cargarRecetasPorIngredientes()

                } else {

                    // Sin ingredientes: mostrar recetas de inicio
                    cargarRecetasInicio()
                }
            }

            Modo.RECETAS -> {

                if (recetasSeleccionadas.isNotEmpty()) {

                    // Buscar por la última receta seleccionada
                    cargarRecetasPorNombre(
                        recetasSeleccionadas.last().nombre
                    )

                } else {

                    // Sin recetas seleccionadas: mostrar recetas de inicio
                    cargarRecetasInicio()
                }
            }
        }
    }

    private fun cargarInformacionUsuario() {

        val encabezado = binding.navigationView.getHeaderView(0)

        val imgFotoPerfil =
            encabezado.findViewById<ImageView>(R.id.imgFotoPerfil)

        val txtNombreUsuario =
            encabezado.findViewById<TextView>(R.id.txtNombreUsuario)

        val txtNivel =
            encabezado.findViewById<TextView>(R.id.txtNivel)

        val txtExperiencia =
            encabezado.findViewById<TextView>(R.id.txtExperiencia)

        val progresoNivel =
            encabezado.findViewById<ProgressBar>(R.id.progresoNivel)

        //------------------------------------------------------

        val nombre = SesionUsuario.obtenerNombre(this)

        val nivelActual = SesionUsuario.obtenerNivel(this)

        val puntos = SesionUsuario.obtenerPuntos(this)


        val nivel = obtenerInformacionNivel(nivelActual)

        txtNombreUsuario.text = nombre

        txtNivel.text = nivel.nombre

        if (nivelActual == 5) {

            txtExperiencia.text = "$puntos pts"

            progresoNivel.max = nivel.minimo

            progresoNivel.progress = nivel.minimo

        } else {

            txtExperiencia.text = "$puntos / ${nivel.maximo} pts"

            progresoNivel.max = nivel.maximo

            progresoNivel.progress = puntos

        }

        val foto = SesionUsuario.obtenerFoto(this)

        imgFotoPerfil.cargarAvatar(foto, R.drawable.ic_icono_usuario)
        binding.iconoNavPerfil.clearColorFilter()
        binding.iconoNavPerfil.cargarAvatar(foto, R.drawable.ic_nav_perfil)


    }
    private fun obtenerInformacionNivel(nivel: Int): Nivel {

        return when (nivel) {

            1 -> Nivel("Novato", 0, 250)

            2 -> Nivel("Principiante", 250, 700)

            3 -> Nivel("Experto", 700, 2500)

            4 -> Nivel("Experimentado", 2500, 4000)

            else -> Nivel("Especialista", 4000, Int.MAX_VALUE)
        }

    }
    private fun configurarPerfilTelefono() = with(binding) {
        // Reutilizar el NavigationView con su encabezado, opciones y preferencias.
        drawerLayout.removeView(drawerDerecho)
        tarjetaPerfilTelefono.addView(
            drawerDerecho, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        tarjetaPerfilTelefono.clipToOutline = true
        navigationView.layoutParams.height = ViewGroup.LayoutParams.WRAP_CONTENT
        navigationView.elevation = 0f
        fondoPerfilTelefono.setOnClickListener { cerrarPerfilTelefono() }

        // Medir desde la barra incluso con el menú cerrado, antes de su primera apertura.
        barraInferior.addOnLayoutChangeListener { barra, _, _, _, _, _, _, _, _ ->
            val seguro = ViewCompat.getRootWindowInsets(barra)?.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val superior = seguro?.top ?: 0
            val separacion = resources.getDimensionPixelSize(R.dimen.spacing_small)
            val disponible = (barra.top - superior - separacion).coerceAtLeast(0)
            // La restricción inferior ya descuenta la barra y los insets de navegación.
            fondoPerfilTelefono.setPadding(
                seguro?.left ?: 0, superior + (disponible + 4) / 5, seguro?.right ?: 0, 0
            )
        }
    }

    private fun cerrarPerfilTelefono() {
        if (binding.fondoPerfilTelefono.visibility != View.VISIBLE) return
        if (binding.panelPreferenciasCuenta.visibility == View.VISIBLE) cerrarPreferenciasCuenta()
        binding.fondoPerfilTelefono.visibility = View.GONE
        actualizarSeleccionBarraInferior()
    }

    fun inicializarMenuLateral() {

        binding.navigationView.setNavigationItemSelectedListener { item ->

            Log.d(
                "MENU_LATERAL",
                "ITEM SELECCIONADO: ${item.itemId} - ${item.title}"
            )

            // Ejecutamos la acción correspondiente.
            val seleccionado = when (item.itemId) {

                R.id.menu_notificaciones -> {
                    Log.d(
                        "MENU_LATERAL",
                        "Abriendo notificaciones"
                    )

                    abrir_notificaciones_usuarios()
                    true
                }

                R.id.menu_preferencias -> {
                    Log.d(
                        "MENU_LATERAL",
                        "Abriendo preferencias de cuenta"
                    )

                    abrirPreferenciasCuenta()
                    true
                }

                R.id.menu_administrar_hogar -> {
                    Log.d(
                        "MENU_LATERAL",
                        "Abriendo administrar hogar"
                    )

                    startActivity(
                        Intent(
                            this,
                            MiHogarActivity::class.java
                        )
                    )
                    true
                }

                R.id.menu_mis_colecciones -> {
                    Log.d(
                        "MENU_LATERAL",
                        "Abriendo mis colecciones"
                    )

                    startActivity(
                        Intent(
                            this,
                            MisColeccionesActivity::class.java
                        )
                    )
                    true
                }

                R.id.menu_planeador_semanal -> {

                    Log.d(
                        "MENU_LATERAL",
                        "Abriendo planeador semanal"
                    )

                    abrirPlaneadorDesdeMenu()

                    true
                }

                R.id.menu_mi_alacena -> {
                    Log.d(
                        "MENU_LATERAL",
                        "Abriendo mi alacena"
                    )

                    editarMiAlacena.launch(Intent(this, MiAlacenaActivity::class.java))
                    true
                }

                R.id.menu_premium -> {
                    Log.d(
                        "MENU_LATERAL",
                        "Abriendo GourMeet Premium"
                    )
                    startActivity(
                        Intent(
                            this,
                            PremiumActivity::class.java
                        )
                    )
                    true
                }
                R.id.cerrar_sesion -> {

                    Log.d(
                        "MENU_LATERAL",
                        "Solicitando cerrar sesión"
                    )

                    confirmarCerrarSesion()

                    true
                }


                else -> {
                    Log.w(
                        "MENU_LATERAL",
                        "Opción sin acción: ${item.itemId}"
                    )

                    false
                }
            }

            // Cerramos el menú después de procesar la selección.
            if (seleccionado) {
                if (binding.fondoPerfilTelefono.visibility == View.VISIBLE) {
                    if (item.itemId != R.id.menu_preferencias) cerrarPerfilTelefono()
                } else {
                    binding.drawerLayout.closeDrawer(GravityCompat.END)
                }
            }

            seleccionado
        }
    }
    private fun abrirBusquedaProveedor() {

        // ==========================================
        // CERRAR MIS COLECCIONES SI ESTÁN ABIERTAS
        // ==========================================

        if (
            binding.rvMisColeccionesProveedores.visibility ==
            View.VISIBLE
        ) {

            cerrarMisColeccionesProveedores()
        }


        val buscador =
            binding.headerProveedores.layoutBusquedaProveedor


        // ==========================================
        // OCULTAR 📍 💾 ⚙
        // ==========================================

        binding.headerProveedores.btnubicaion.visibility =
            View.GONE

        binding.headerProveedores.btnmiscoleccionesprovedor.visibility =
            View.GONE

        binding.headerProveedores.btnfiltros.visibility =
            View.GONE


        // ==========================================
        // MOSTRAR BUSCADOR
        // ==========================================

        buscador.visibility =
            View.VISIBLE


        // ==========================================
        // ANIMACIÓN
        // ==========================================

        buscador.post {

            buscador.translationX =
                -buscador.width.toFloat()

            buscador.animate()
                .translationX(0f)
                .setDuration(300)
                .start()
        }


        busquedaProveedorAbierta = true


        // ==========================================
        // ENFOCAR CAMPO
        // ==========================================

        binding.headerProveedores.edtBuscarProveedor
            .requestFocus()


        // ==========================================
        // MOSTRAR TECLADO
        // ==========================================

        val imm =
            getSystemService(
                INPUT_METHOD_SERVICE
            ) as InputMethodManager

        imm.showSoftInput(
            binding.headerProveedores.edtBuscarProveedor,
            InputMethodManager.SHOW_IMPLICIT
        )
    }
    private fun cerrarBusquedaProveedor() {

        val buscador =
            binding.headerProveedores.layoutBusquedaProveedor


        // ==========================================
        // ANIMACIÓN
        // SALE HACIA LA DERECHA
        // ==========================================

        buscador.animate()
            .translationX(
                buscador.width.toFloat()
            )
            .setDuration(300)
            .withEndAction {

                // ==================================
                // OCULTAR BUSCADOR
                // ==================================

                buscador.visibility =
                    View.GONE

                buscador.translationX =
                    0f


                // ==================================
                // MOSTRAR 📍 💾 ⚙
                // ==================================

                binding.headerProveedores.btnubicaion.visibility =
                    View.VISIBLE

                binding.headerProveedores.btnmiscoleccionesprovedor.visibility =
                    View.VISIBLE

                binding.headerProveedores.btnfiltros.visibility =
                    View.VISIBLE
            }
            .start()


        busquedaProveedorAbierta = false


        // ==========================================
        // OCULTAR TECLADO
        // ==========================================

        val imm =
            getSystemService(
                INPUT_METHOD_SERVICE
            ) as InputMethodManager

        imm.hideSoftInputFromWindow(
            binding.headerProveedores
                .edtBuscarProveedor
                .windowToken,
            0
        )
    }
    private fun cerrarMisColeccionesProveedores() {

        // ==========================================
        // OCULTAR COLECCIONES
        // ==========================================

        binding.rvMisColeccionesProveedores.visibility =
            View.GONE


        // ==========================================
        // MOSTRAR LISTA DE PROVEEDORES
        // ==========================================

        binding.rvProveedores.visibility =
            View.VISIBLE


        // ==========================================
        // SI NO HAY PROVEEDORES
        // ==========================================

        if (listaProveedores.isEmpty()) {

            binding.rvProveedores.visibility =
                View.GONE

            binding.layoutSinProveedores.visibility =
                View.VISIBLE

        } else {

            binding.layoutSinProveedores.visibility =
                View.GONE
        }
    }
    private fun configurarRecyclerProveedores() {


        binding.rvProveedores.apply {

            layoutManager =
                LinearLayoutManager(
                    this@Menu_principal_free,
                    LinearLayoutManager.VERTICAL,
                    false
                )

            adapter =
                adapterSeccionesProveedores

            setHasFixedSize(false)

            overScrollMode =
                View.OVER_SCROLL_NEVER
        }
    }
    private fun inicializarProveedores() {

        adapterSeccionesProveedores =
            SeccionesProveedoresAdapter(
                mutableListOf()
            ) { proveedor ->

                abrirDetalleProveedor(
                    proveedor
                )
            }

        configurarRecyclerProveedores()
    }
    private fun cargarProveedores() {

        if (cargaProveedores?.isActive == true) return
        cargaProveedores = lifecycleScope.launch {

            try {

                val response =
                    ApiClient.apiService.listarProveedores()

                if (!response.success) {
                    adapterResultados.actualizarProveedores(emptyList(), latitudUsuario, longitudUsuario)
                    return@launch
                }

                listaProveedores.clear()

                listaProveedores.addAll(
                    response.proveedores
                )
                adapterResultados.actualizarProveedores(listaProveedores, latitudUsuario, longitudUsuario)

                // ==========================================
                // CREAR SECCIONES
                // ==========================================

                val secciones =
                    response.categorias.mapNotNull { categoria ->

                        val proveedoresCategoria =
                            response.proveedores.filter { proveedor ->

                                // --------------------------
                                // INGREDIENTES
                                // --------------------------

                                val tieneIngrediente =
                                    proveedor.CATEGORIAS.any { cat ->

                                        cat.trim().equals(
                                            categoria.trim(),
                                            ignoreCase = true
                                        )
                                    }

                                // --------------------------
                                // RECETAS
                                // --------------------------

                                val tieneReceta =
                                    proveedor.RECETAS.isNotEmpty() &&
                                            proveedor.Pro_Des_Giro
                                                ?.trim()
                                                ?.equals(
                                                    categoria.trim(),
                                                    ignoreCase = true
                                                ) == true

                                // --------------------------
                                // PERTENECE A LA SECCIÓN
                                // --------------------------

                                tieneIngrediente || tieneReceta
                            }

                        if (proveedoresCategoria.isNotEmpty()) {

                            SeccionProveedores(
                                categoria = categoria,
                                proveedores = proveedoresCategoria
                            )

                        } else {
                            null
                        }
                    }

                adapterSeccionesProveedores.actualizar(
                    secciones
                )
                mostrarEstadoProveedores(
                    secciones.isNotEmpty()
                )

            } catch (e: Exception) {

                Log.e(
                    "PROVEEDORES",
                    "Error cargando proveedores",
                    e
                )
                adapterResultados.actualizarProveedores(emptyList(), latitudUsuario, longitudUsuario)
            }
        }
    }
    private fun obtenerUbicacionUsuario() {

        // ==========================================
        // VERIFICAR PERMISOS
        // ==========================================

        if (
            ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
            &&
            ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {

            ActivityCompat.requestPermissions(
                this,
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ),
                1001
            )

            return
        }


        // ==========================================
        // OBTENER ÚLTIMA UBICACIÓN
        // ==========================================

        fusedLocationClient.lastLocation
            .addOnSuccessListener { location ->

                if (location != null) {

                    latitudUsuario = location.latitude
                    longitudUsuario = location.longitude



                    adapterSeccionesProveedores.actualizarUbicacion(
                        latitudUsuario!!,
                        longitudUsuario!!
                    )
                    if (::adapterResultados.isInitialized) {
                        adapterResultados.actualizarUbicacion(location.latitude, location.longitude)
                    }
                }
            }
            // ==========================================
            // ERROR AL OBTENER UBICACIÓN
            // ==========================================
            .addOnFailureListener { error ->
                Log.e(
                    "UBICACION",
                    "Error obteniendo ubicación: ${error.message}",
                    error
                )
            }
    }
    private fun abrirFiltrosProveedores() {

        val panel = binding.panelFiltrosProveedores

        panel.visibility = View.VISIBLE

        panel.post {

            val vista =
                panel.getChildAt(0)

            vista.translationY =
                vista.height.toFloat()

            vista.animate()
                .translationY(0f)
                .setDuration(350)
                .setInterpolator(
                    DecelerateInterpolator()
                )
                .start()
        }
    }
    private fun cerrarFiltrosProveedores() {

        val panel =
            binding.panelFiltrosProveedores

        val vista =
            panel.getChildAt(0)

        vista.animate()
            .translationY(vista.height.toFloat())
            .setDuration(300)
            .setInterpolator(
                AccelerateInterpolator()
            )
            .withEndAction {

                panel.visibility =
                    View.GONE

                vista.translationY = 0f
            }
            .start()
    }
    private fun limpiarFiltrosProveedores() {

        binding.panelFiltrosProveedores
            .findViewById<ChipGroup>(
                R.id.chipGroupDistancia
            )
            .clearCheck()

        binding.panelFiltrosProveedores
            .findViewById<ChipGroup>(
                R.id.chipGroupIngredientes
            )
            .clearCheck()

        binding.panelFiltrosProveedores
            .findViewById<ChipGroup>(
                R.id.chipGroupRecetas
            )
            .clearCheck()


        val secciones =
            crearSeccionesProveedores(
                listaProveedores
            )

        adapterSeccionesProveedores.actualizar(
            secciones
        )

        // Volver a mostrar los proveedores
        mostrarEstadoProveedores(
            secciones.isNotEmpty()
        )

        Log.d(
            "FILTROS",
            "Filtros limpiados"
        )
    }
    private fun aplicarFiltrosProveedores() {

        // ==========================================
        // DISTANCIA
        // ==========================================

        val chipDistanciaSeleccionado =
            binding.panelFiltrosProveedores.findViewById<ChipGroup>(R.id.chipGroupDistancia)
                .checkedChipId


        // ==========================================
        // INGREDIENTES
        // ==========================================

        val categoriasIngredientes =
            obtenerChipsSeleccionados(
                binding.panelFiltrosProveedores.findViewById<ChipGroup>(R.id.chipGroupIngredientes)
            )


        // ==========================================
        // RECETAS
        // ==========================================

        val categoriasRecetas =
            obtenerChipsSeleccionados(
                binding.panelFiltrosProveedores.findViewById<ChipGroup>(R.id.chipGroupRecetas)

            )


        Log.d(
            "FILTROS",
            "Distancia: $chipDistanciaSeleccionado"
        )

        Log.d(
            "FILTROS",
            "Ingredientes: $categoriasIngredientes"
        )

        Log.d(
            "FILTROS",
            "Recetas: $categoriasRecetas"
        )


        // ==========================================
        // FILTRAR
        // ==========================================

        val proveedoresFiltrados =
            listaProveedores.filter { proveedor ->

                cumpleFiltroDistancia(
                    proveedor,
                    chipDistanciaSeleccionado
                ) &&
                        cumpleFiltroIngredientes(
                            proveedor,
                            categoriasIngredientes
                        ) &&
                        cumpleFiltroRecetas(
                            proveedor,
                            categoriasRecetas
                        )
            }


        // ==========================================
        // ACTUALIZAR RECYCLER
        // ==========================================

        val seccionesFiltradas =
            crearSeccionesProveedores(
                proveedoresFiltrados
            )

        adapterSeccionesProveedores.actualizar(
            seccionesFiltradas
        )

// Mostrar RecyclerView o mensaje de "sin resultados"
        mostrarEstadoProveedores(
            seccionesFiltradas.isNotEmpty()
        )

        cerrarFiltrosProveedores()


        Log.d(
            "FILTROS",
            "Proveedores encontrados: ${proveedoresFiltrados.size}"
        )
    }
    private fun obtenerChipsSeleccionados(chipGroup: ChipGroup): List<String> {

        return chipGroup.children
            .filter { it is Chip && it.isChecked }
            .map { (it as Chip).text.toString() }
            .toList()
    }
    private fun cumpleFiltroIngredientes(proveedor: Proveedor, categoriasSeleccionadas: List<String>): Boolean {

        // No hay filtro
        if (categoriasSeleccionadas.isEmpty()) {
            return true
        }

        return proveedor.INGREDIENTES.any { ingrediente ->

            categoriasSeleccionadas.any { categoria ->

                ingrediente.CATEGORIA
                    ?.trim()
                    ?.equals(
                        categoria.trim(),
                        ignoreCase = true
                    ) == true
            }
        }
    }
    private fun cumpleFiltroRecetas(proveedor: Proveedor, categoriasSeleccionadas: List<String>): Boolean {

        // No hay filtro
        if (categoriasSeleccionadas.isEmpty()) {
            return true
        }

        return proveedor.RECETAS.any { receta ->

            categoriasSeleccionadas.any { categoria ->

                receta.CATEGORIA
                    ?.trim()
                    ?.equals(
                        categoria.trim(),
                        ignoreCase = true
                    ) == true
            }
        }
    }
    private fun cumpleFiltroDistancia(proveedor: Proveedor, chipDistancia: Int): Boolean {

        // ==========================================
        // SIN FILTRO DE DISTANCIA
        // ==========================================

        if (chipDistancia == View.NO_ID) {
            return true
        }

        // ==========================================
        // VERIFICAR UBICACIÓN DEL USUARIO
        // ==========================================

        val latUsuario = latitudUsuario
        val lonUsuario = longitudUsuario

        if (latUsuario == null || lonUsuario == null) {

            Log.d(
                "FILTROS",
                "No hay ubicación del usuario"
            )

            return false
        }

        // ==========================================
        // UBICACIÓN DEL PROVEEDOR
        // ==========================================

        val latProveedor =
            proveedor.Pro_Latitud
                ?.toDoubleOrNull()

        val lonProveedor =
            proveedor.Pro_Longitud
                ?.toDoubleOrNull()

        if (
            latProveedor == null ||
            lonProveedor == null
        ) {

            return false
        }

        // ==========================================
        // CALCULAR DISTANCIA EN METROS
        // ==========================================

        val ubicacionUsuario =
            Location("usuario").apply {
                latitude = latUsuario
                longitude = lonUsuario
            }

        val ubicacionProveedor =
            Location("proveedor").apply {
                latitude = latProveedor
                longitude = lonProveedor
            }

        val distanciaKm =
            ubicacionUsuario.distanceTo(
                ubicacionProveedor
            ) / 1000.0

        // ==========================================
        // COMPARAR CON EL CHIP
        // ==========================================

        return when (chipDistancia) {

            R.id.chip0a5 -> {
                distanciaKm >= 0 &&
                        distanciaKm <= 5
            }

            R.id.chip5a10 -> {
                distanciaKm > 5 &&
                        distanciaKm <= 10
            }

            R.id.chip10a15 -> {
                distanciaKm > 10 &&
                        distanciaKm <= 15
            }

            R.id.chip15mas -> {
                distanciaKm > 15
            }

            else -> true
        }
    }
    private fun crearSeccionesProveedores(
        proveedores: List<Proveedor>
    ): List<SeccionProveedores> {

        val secciones = mutableListOf<SeccionProveedores>()

        // ==========================================
        // OBTENER CATEGORÍAS
        // ==========================================

        val categorias = mutableListOf<String>()

        for (proveedor in proveedores) {

            // --------------------------
            // CATEGORÍAS DE INGREDIENTES
            // --------------------------

            proveedor.CATEGORIAS.forEach { categoria ->

                val categoriaLimpia =
                    categoria.trim()

                if (
                    categoriaLimpia.isNotEmpty() &&
                    !categorias.any {
                        it.equals(
                            categoriaLimpia,
                            ignoreCase = true
                        )
                    }
                ) {

                    categorias.add(
                        categoriaLimpia
                    )
                }
            }

            // --------------------------
            // CATEGORÍAS DE RECETAS
            // --------------------------

            proveedor.CATEGORIAS_RECETAS.forEach { categoria ->

                val categoriaLimpia =
                    categoria.trim()

                if (
                    categoriaLimpia.isNotEmpty() &&
                    !categorias.any {
                        it.equals(
                            categoriaLimpia,
                            ignoreCase = true
                        )
                    }
                ) {

                    categorias.add(
                        categoriaLimpia
                    )
                }
            }
        }

        // ==========================================
        // CREAR CADA SECCIÓN
        // ==========================================

        for (categoria in categorias) {

            val proveedoresCategoria =
                proveedores.filter { proveedor ->

                    // --------------------------
                    // INGREDIENTES
                    // --------------------------

                    val tieneIngrediente =
                        proveedor.INGREDIENTES.any { ingrediente ->

                            ingrediente.CATEGORIA
                                ?.trim()
                                ?.equals(
                                    categoria.trim(),
                                    ignoreCase = true
                                ) == true
                        }

                    // --------------------------
                    // RECETAS
                    // --------------------------

                    val tieneReceta =
                        proveedor.RECETAS.any { receta ->

                            receta.CATEGORIA
                                ?.trim()
                                ?.equals(
                                    categoria.trim(),
                                    ignoreCase = true
                                ) == true
                        }

                    tieneIngrediente || tieneReceta
                }

            if (proveedoresCategoria.isNotEmpty()) {

                secciones.add(
                    SeccionProveedores(
                        categoria = categoria,
                        proveedores = proveedoresCategoria
                    )
                )
            }
        }

        return secciones
    }
    private fun mostrarEstadoProveedores(
        hayResultados: Boolean
    ) {

        if (hayResultados) {

            binding.rvProveedores.visibility =
                View.VISIBLE

            binding.layoutSinProveedores.visibility =
                View.GONE

        } else {

            binding.rvProveedores.visibility =
                View.GONE

            binding.layoutSinProveedores.visibility =
                View.VISIBLE
        }
    }
    private fun configurarBusquedaProveedores() {

        binding.headerProveedores.edtBuscarProveedor
            .doAfterTextChanged { textoEditable ->

                val texto =
                    textoEditable
                        ?.toString()
                        ?.trim()
                        ?: ""

                // ==========================================
                // SIN TEXTO
                // ==========================================

                if (texto.isEmpty()) {

                    val secciones =
                        crearSeccionesProveedores(
                            listaProveedores
                        )

                    adapterSeccionesProveedores.actualizar(
                        secciones
                    )

                    mostrarEstadoProveedores(
                        listaProveedores.isNotEmpty()
                    )

                    return@doAfterTextChanged
                }


                // ==========================================
                // BUSCAR PROVEEDORES
                // ==========================================

                val proveedoresFiltrados =
                    listaProveedores.filter { proveedor ->

                        // ----------------------------------
                        // 1. BUSCAR POR NOMBRE DEL PROVEEDOR
                        // ----------------------------------

                        val coincideNombreProveedor =
                            proveedor.Pro_nombre
                                ?.contains(
                                    texto,
                                    ignoreCase = true
                                ) == true


                        // ----------------------------------
                        // 2. BUSCAR POR INGREDIENTE
                        //    INGREDIENTES.NOMBRE
                        // ----------------------------------

                        val coincideIngrediente =
                            proveedor.INGREDIENTES.any { ingrediente ->

                                ingrediente.NOMBRE
                                    ?.contains(
                                        texto,
                                        ignoreCase = true
                                    ) == true
                            }


                        // ----------------------------------
                        // 3. BUSCAR POR CATEGORÍA
                        //    INGREDIENTES.CATEGORIA
                        // ----------------------------------

                        val coincideCategoriaIngrediente =
                            proveedor.INGREDIENTES.any { ingrediente ->

                                ingrediente.CATEGORIA
                                    ?.contains(
                                        texto,
                                        ignoreCase = true
                                    ) == true
                            }
                        // ----------------------------------
                        // 4. BUSCAR POR CATEGORÍA
                        //    Recetas.nombre
                        // ----------------------------------
                        val coincideRecetaNombre =
                            proveedor.RECETAS.any{ receta ->
                                receta.NOMBRE
                                    ?.contains(
                                        texto,
                                        ignoreCase = true
                                    )== true


                            }


                        // ----------------------------------
                        // EL PROVEEDOR COINCIDE SI CUALQUIERA
                        // DE LOS TRES CRITERIOS SE CUMPLE
                        // ----------------------------------

                        coincideNombreProveedor ||
                                coincideIngrediente ||
                                coincideCategoriaIngrediente ||
                                coincideRecetaNombre
                    }


                // ==========================================
                // LOG
                // ==========================================



                Log.d(
                    "BUSQUEDA_PROVEEDOR",
                    "Resultados: ${proveedoresFiltrados.size}"
                )


                // ==========================================
                // MOSTRAR RESULTADOS
                // ==========================================

                if (proveedoresFiltrados.isNotEmpty()) {

                    val secciones =
                        crearSeccionesProveedores(
                            proveedoresFiltrados
                        )

                    adapterSeccionesProveedores.actualizar(
                        secciones
                    )

                    mostrarEstadoProveedores(
                        true
                    )

                } else {

                    // ==========================================
                    // SIN RESULTADOS
                    // ==========================================

                    adapterSeccionesProveedores.actualizar(
                        emptyList()
                    )

                    mostrarEstadoProveedores(
                        false
                    )
                }
            }
    }
    private fun abrirDetalleProveedor(
        proveedor: Proveedor
    ) {

        // ==========================================
        // OCULTAR TECLADO
        // ==========================================

        currentFocus?.let { view ->

            val imm =
                getSystemService(
                    INPUT_METHOD_SERVICE
                ) as InputMethodManager

            imm.hideSoftInputFromWindow(
                view.windowToken,
                0
            )

            view.clearFocus()
        }


        // ==========================================
        // MOSTRAR CONTENEDOR
        // ==========================================

        binding.containerDetalleProveedor.visibility =
            View.VISIBLE


        // ==========================================
        // CREAR FRAGMENT
        // ==========================================

        val fragment =
            DetalleProveedorFragment.newInstance(

                proveedor.Id_Proveedor.toString(),

                latitudUsuario,

                longitudUsuario
            )


        // ==========================================
        // MOSTRAR DETALLE
        // ==========================================

        supportFragmentManager
            .beginTransaction()
            .setCustomAnimations(
                android.R.anim.fade_in,
                android.R.anim.fade_out
            )
            .replace(
                R.id.containerDetalleProveedor,
                fragment
            )
            .addToBackStack(
                "detalle_proveedor"
            )
            .commit()
    }
    private fun mostrarMisColeccionesProveedores() {

        // ==========================================
        // CERRAR BUSCADOR SI ESTÁ ABIERTO
        // ==========================================

        if (busquedaProveedorAbierta) {

            cerrarBusquedaProveedor()
        }


        // ==========================================
        // CERRAR FILTROS SI ESTÁN ABIERTOS
        // ==========================================

        if (
            binding.panelFiltrosProveedores.visibility ==
            View.VISIBLE
        ) {

            cerrarFiltrosProveedores()

            binding.headerProveedores.btnfiltros
                .setImageResource(
                    R.drawable.ic_filtro
                )
        }
        binding.panelPreferenciasCuenta
            .findViewById<ImageView>(
                R.id.btnRegresar
            )
            .setOnClickListener {

                cerrarPreferenciasCuenta()
            }


        // ==========================================
        // OCULTAR LISTA NORMAL
        // ==========================================

        binding.rvProveedores.visibility =
            View.GONE

        binding.layoutSinProveedores.visibility =
            View.GONE


        // ==========================================
        // MOSTRAR MIS COLECCIONES
        // ==========================================

        binding.rvMisColeccionesProveedores.visibility =
            View.VISIBLE


        // ==========================================
        // CONFIGURAR RECYCLER
        // ==========================================

        binding.rvMisColeccionesProveedores.apply {

            layoutManager =
                LinearLayoutManager(
                    this@Menu_principal_free,
                    LinearLayoutManager.VERTICAL,
                    false
                )

            setHasFixedSize(false)

            isNestedScrollingEnabled =
                true

            overScrollMode =
                RecyclerView.OVER_SCROLL_NEVER
        }


        // ==========================================
        // CARGAR COLECCIONES
        // ==========================================

        cargarColeccionesProveedores()
    }
    private fun cargarColeccionesProveedores() {

        // ==========================================
        // OBTENER USUARIO
        // ==========================================

        val clienteId =
            SesionUsuario.obtenerId(this)

        if (clienteId <= 0) {

            makeText(
                this,
                "Debes iniciar sesión.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }


        // ==========================================
        // CREAR PETICIÓN
        // ==========================================

        val datos =
            ConsultarColeccionesProveedor(
                CLI_ID = clienteId
            )


        // ==========================================
        // CONSULTAR API
        // ==========================================

        lifecycleScope.launch {

            try {

                val respuesta =
                    ApiClient.apiService
                        .listarColeccionesProveedores(
                            datos
                        )


                // ======================================
                // RESPUESTA
                // ======================================

                if (respuesta.success) {

                    val colecciones =
                        respuesta.colecciones
                            ?: emptyList()


                    // ==================================
                    // MOSTRAR COLECCIONES
                    // ==================================

                    mostrarColeccionesProveedores(
                        colecciones
                    )


                    // ==================================
                    // SI NO HAY COLECCIONES
                    // ==================================

                    if (colecciones.isEmpty()) {

                        makeText(
                            this@Menu_principal_free,
                            "Aún no tienes colecciones de proveedores.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }


                } else {

                    makeText(
                        this@Menu_principal_free,
                        respuesta.mensaje
                            ?: "No se pudieron cargar las colecciones.",
                        Toast.LENGTH_SHORT
                    ).show()
                }


            } catch (e: Exception) {

                e.printStackTrace()

                makeText(
                    this@Menu_principal_free,
                    "Error al consultar las colecciones.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
    private fun mostrarColeccionesProveedores(
        colecciones: List<ColeccionProveedor>
    ) {

        val adapter =
            ColeccionesProveedoresAdapter(
                colecciones
            ) { proveedor ->

                // ======================================
                // CLICK EN PROVEEDOR
                // ======================================

                abrirDetalleProveedor(
                    proveedor
                )
            }


        binding.rvMisColeccionesProveedores.apply {

            layoutManager =
                LinearLayoutManager(
                    this@Menu_principal_free,
                    LinearLayoutManager.VERTICAL,
                    false
                )

            this.adapter =
                adapter

            setHasFixedSize(false)

            isNestedScrollingEnabled =
                true

            overScrollMode =
                View.OVER_SCROLL_NEVER
        }
    }
    private fun tienePermisoUbicacion(): Boolean {

        val fineLocation =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED


        val coarseLocation =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED


        Log.d(
            "UBICACION",
            "FINE actual = $fineLocation"
        )

        Log.d(
            "UBICACION",
            "COARSE actual = $coarseLocation"
        )


        return fineLocation || coarseLocation
    }
    private fun mostrarDialogoIrConfiguracion() {

        AlertDialog.Builder(this)
            .setTitle("Permiso de ubicación")
            .setMessage(
                "Para mostrar proveedores cercanos necesitamos " +
                        "acceder a tu ubicación.\n\n" +
                        "Activa el permiso desde:\n\n" +
                        "Configuración → Aplicaciones → GourMeet → " +
                        "Permisos → Ubicación."
            )
            .setNegativeButton(
                "Cancelar",
                null
            )
            .setPositiveButton(
                "Abrir configuración"
            ) { _, _ ->

                val intent =
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                    ).apply {

                        data =
                            Uri.parse(
                                "package:$packageName"
                            )
                    }

                startActivity(intent)
            }
            .show()
    }
    private fun solicitarPermisoUbicacion() {

        Log.d(
            "UBICACION",
            "INICIANDO SOLICITUD DE PERMISOS"
        )


        // ==========================================
        // ¿YA TIENE PERMISO?
        // ==========================================

        if (tienePermisoUbicacion()) {

            Log.d(
                "UBICACION",
                "EL PERMISO YA ESTÁ CONCEDIDO"
            )

            obtenerUbicacionUsuario()

            return
        }


        // ==========================================
        // SOLICITAR PERMISOS
        // ==========================================

        solicitarPermisosUbicacion.launch(

            arrayOf(

                Manifest.permission.ACCESS_FINE_LOCATION,

                Manifest.permission.ACCESS_COARSE_LOCATION

            )
        )
    }
    private fun mostrarDialogoPermisoUbicacion() {

        // ==========================================
        // CREAR DIÁLOGO
        // ==========================================

        val dialog =
            Dialog(this)


        // ==========================================
        // CARGAR DISEÑO
        // ==========================================

        val vista =
            layoutInflater.inflate(
                R.layout.dialog_permiso_ubicacion,
                null
            )


        dialog.setContentView(vista)


        // ==========================================
        // CONFIGURAR VENTANA
        // ==========================================

        dialog.window?.apply {

            setBackgroundDrawableResource(
                android.R.color.transparent
            )

            setDimAmount(0.6f)
        }


        // ==========================================
        // BOTÓN PERMITIR
        // ==========================================

        vista.findViewById<MaterialButton>(
            R.id.btnPermitirUbicacion
        ).setOnClickListener {

            // Primero cerramos nuestro diálogo
            dialog.dismiss()


            // Después solicitamos el permiso oficial
            solicitarPermisoUbicacion()
        }


        // ==========================================
        // BOTÓN CANCELAR
        // ==========================================

        vista.findViewById<MaterialButton>(
            R.id.btnCancelarUbicacion
        ).setOnClickListener {

            dialog.dismiss()
        }


        // ==========================================
        // EVITAR CERRAR TOCANDO FUERA
        // ==========================================

        dialog.setCanceledOnTouchOutside(false)


        // ==========================================
        // MOSTRAR
        // ==========================================

        dialog.show()


        // ==========================================
        // TAMAÑO
        // ==========================================

        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.90).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }
    private fun abrirPreferenciasCuenta() {

        Log.d("PREFERENCIAS", "ENTRANDO A abrirPreferenciasCuenta()")

        binding.navigationView.visibility = View.GONE

        binding.panelPreferenciasCuenta.visibility = View.VISIBLE

        binding.panelPreferenciasCuenta.bringToFront()

        Log.d(
            "PREFERENCIAS",
            "panelPreferenciasCuenta VISIBLE"
        )
    }
    private fun cerrarPreferenciasCuenta() {

        Log.d("PREFERENCIAS", "CERRANDO PREFERENCIAS")

        binding.panelPreferenciasCuenta.visibility = View.GONE

        binding.navigationView.visibility = View.VISIBLE
    }
    private fun configurarPreferenciasCuenta() {

        // REGRESAR
        val btnRegresar = binding.panelPreferenciasCuenta
            .findViewById<View>(R.id.btnRegresar)

        btnRegresar?.setOnClickListener {
            cerrarPreferenciasCuenta()
        }


        // CAMBIAR NOMBRE
        val btnCambiarNombre = binding.panelPreferenciasCuenta
            .findViewById<View>(R.id.btnCambiarNombre)

        btnCambiarNombre?.setOnClickListener {
            mostrarDialogoCambiarNombre()
        }


        // TÉRMINOS Y CONDICIONES
        val btnTerminos = binding.panelPreferenciasCuenta
            .findViewById<View>(R.id.btnTerminosCondiciones)

        btnTerminos?.setOnClickListener {
            mostrarTerminosCompletos()
        }


        // PREMIUM
        val btnPremium = binding.panelPreferenciasCuenta
            .findViewById<View>(R.id.btnPremium)

        btnPremium?.setOnClickListener {

            val intent = Intent(this, PremiumActivity::class.java)
            startActivity(intent)
        }


        // REPORTAR PROBLEMA
        val btnReportar = binding.panelPreferenciasCuenta
            .findViewById<View>(R.id.btnReportarproblemas)

        btnReportar?.setOnClickListener {

            val intent = Intent(this, ReportarProblemaActivity::class.java)
            startActivity(intent)
        }
    }
    private fun mostrarDialogoCambiarNombre() {

        val dialog =
            Dialog(this)


        // ======================================================
        // CARGAR DISEÑO
        // ======================================================

        val vista =
            layoutInflater.inflate(
                R.layout.dialog_cambiar_nombre,
                null
            )


        dialog.setContentView(vista)


        // ======================================================
        // FONDO TRANSPARENTE
        // ======================================================

        dialog.window?.setBackgroundDrawableResource(
            android.R.color.transparent
        )


        // ======================================================
        // ELEMENTOS
        // ======================================================

        val edtNombre =
            vista.findViewById<EditText>(
                R.id.edtNuevoNombre
            )


        val btnGuardar =
            vista.findViewById<MaterialButton>(
                R.id.btnGuardarNombre
            )


        val btnCancelar =
            vista.findViewById<MaterialButton>(
                R.id.btnCancelarNombre
            )


        // ======================================================
        // NOMBRE ACTUAL
        // ======================================================

        edtNombre.setText(
            nombreUsuarioActual
        )

        edtNombre.setSelection(
            edtNombre.text.length
        )


        // ======================================================
        // CANCELAR
        // ======================================================

        btnCancelar.setOnClickListener {

            Log.d(
                "PREFERENCIAS",
                "CANCELAR CAMBIO DE NOMBRE"
            )

            dialog.dismiss()
        }


        // ======================================================
        // GUARDAR
        // ======================================================

        btnGuardar.setOnClickListener {

            val nuevoNombre =
                edtNombre.text
                    .toString()
                    .trim()


            // ==================================================
            // VALIDAR
            // ==================================================

            if (nuevoNombre.isEmpty()) {

                edtNombre.error =
                    "Escribe un nombre"

                return@setOnClickListener
            }


            if (nuevoNombre.length < 2) {

                edtNombre.error =
                    "El nombre debe tener al menos 2 caracteres"

                return@setOnClickListener
            }


            if (nuevoNombre.length > 50) {

                edtNombre.error =
                    "El nombre no puede superar los 50 caracteres"

                return@setOnClickListener
            }


            // ==================================================
            // OBTENER ID DEL USUARIO
            // ==================================================

            val clienteId =
                SesionUsuario.obtenerId(this)


            if (clienteId <= 0) {

                makeText(
                    this,
                    "No se encontró el usuario.",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }


            // ==================================================
            // DESHABILITAR BOTÓN
            // ==================================================

            btnGuardar.isEnabled = false


            // ==================================================
            // CREAR REQUEST
            // ==================================================

            val datos =
                CambiarNombreRequest(

                    CLI_ID =
                        clienteId,

                    CLI_NOMBRE =
                        nuevoNombre
                )





            // ==================================================
            // LLAMAR API
            // ==================================================

            lifecycleScope.launch {

                try {

                    val respuesta =
                        ApiClient.apiService
                            .cambiarNombreUsuario(
                                datos
                            )


                    // ==================================================
                    // RESPUESTA EXITOSA
                    // ==================================================

                    if (respuesta.success) {

                        val nombreActualizado =
                            respuesta.CLI_NOMBRE
                                ?: nuevoNombre


                        // ==============================================
                        // ACTUALIZAR VARIABLE
                        // ==============================================

                        nombreUsuarioActual =
                            nombreActualizado


                        // ==============================================
                        // ACTUALIZAR SESIÓN
                        // ==============================================

                        actualizarNombre(
                            context = this@Menu_principal_free,
                            nombre = nombreActualizado
                        )





                        // ==============================================
                        // MENSAJE
                        // ==============================================

                        makeText(
                            this@Menu_principal_free,
                            respuesta.mensaje
                                ?: "Nombre actualizado correctamente.",
                            Toast.LENGTH_SHORT
                        ).show()


                        // ==============================================
                        // CERRAR
                        // ==============================================

                        dialog.dismiss()

                    } else {

                        makeText(
                            this@Menu_principal_free,
                            respuesta.mensaje
                                ?: "No se pudo actualizar el nombre.",
                            Toast.LENGTH_SHORT
                        ).show()


                        btnGuardar.isEnabled =
                            true
                    }

                } catch (e: Exception) {

                    Log.e(
                        "PREFERENCIAS",
                        "Error al actualizar nombre",
                        e
                    )


                    makeText(
                        this@Menu_principal_free,
                        "Error al actualizar el nombre.",
                        Toast.LENGTH_SHORT
                    ).show()


                    btnGuardar.isEnabled =
                        true
                }
            }
        }


        // ======================================================
        // MOSTRAR DIÁLOGO
        // ======================================================

        dialog.show()


        // ======================================================
        // TAMAÑO
        // ======================================================

        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.90).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }
    private fun mostrarTerminosCompletos() {

        val dialogView =
            layoutInflater.inflate(
                R.layout.terminos_completos,
                null
            )


        val builder =
            AlertDialog.Builder(this)


        builder.setView(dialogView)


        // ======================================================
        // ELEMENTOS
        // ======================================================

        val scrollView =
            dialogView.findViewById<ScrollView>(
                R.id.scrollView
            )


        val txtTerminosCompletos =
            dialogView.findViewById<TextView>(
                R.id.txtTerminosCompletos
            )


        val btnCerrar =
            dialogView.findViewById<Button>(
                R.id.btnCerrar
            )


        // ======================================================
        // TÉRMINOS
        // ======================================================

        val terminosTexto = """
        
        TÉRMINOS Y CONDICIONES DE USO
        
        1. TÉRMINOS Y CONDICIONES DE USO DE GOURMEET
        
        Los presentes Términos y Condiciones de Uso (en lo sucesivo, los “TÉRMINOS Y CONDICIONES”) regulan de manera integral el acceso, navegación, uso y, en su caso, la interacción del usuario con el sitio web www.gourmeet.com.mx (en lo sucesivo, el “SITIO WEB”), el cual es propiedad y está operado por GourMeet (en lo sucesivo, el “TITULAR”).
        
        Al acceder, navegar o utilizar el SITIO WEB, toda persona (en lo sucesivo, el “USUARIO”) manifiesta expresa e inequívocamente que ha leído, entendido y aceptado sujetarse a lo dispuesto en los presentes TÉRMINOS Y CONDICIONES, así como al Aviso de Privacidad, la Política de Cookies y cualesquiera otras políticas, lineamientos o avisos legales complementarios que el TITULAR publique o ponga a disposición.
        
        El uso del SITIO WEB constituye un consentimiento expreso para vincularse jurídicamente conforme a lo aquí estipulado. En caso de no estar de acuerdo, el USUARIO deberá abstenerse de acceder o utilizar el SITIO WEB y sus funcionalidades.
        
        I. OBJETO
        
        El presente documento tiene como finalidad establecer los derechos, obligaciones, limitaciones y alcances que rigen el acceso, navegación y uso del SITIO WEB, incluyendo, de forma enunciativa pero no limitativa:
        
        1. Recetas de cocina de acceso libre y gratuito para consulta pública.
        
        2. Recomendaciones personalizadas de restaurantes y establecimientos gastronómicos cercanos al USUARIO, obtenidas mediante algoritmos y criterios del TITULAR.
        
        3. Contenido editorial y multimedia relacionado con gastronomía, técnicas culinarias, cultura gastronómica y estilo de vida culinario.
        
        El acceso general al SITIO WEB es gratuito, no obstante, algunos servicios, funcionalidades o contenidos podrían requerir registro previo, autenticación de cuenta, aceptación de condiciones particulares o pago de tarifas que se informarán previamente.
        
        II. TITULARIDAD Y LEGISLACIÓN APLICABLE
        
        Titular: Job Isaac Gutierrez Hernandez
        
        Dirección:
        Francisco I. Madero 15, Delegación Santa María Totoltepec, 50240 Santa María Totoltepec, Méx.
        
        Página web:
        https://www.gourmeet.com.mx
        
        Correo electrónico:
        soporte@gourmeet.com.mx
        
        Teléfono:
        722 889 1315
        
        El SITIO WEB y sus contenidos se rigen, interpretan y ejecutan de conformidad con la legislación vigente en los Estados Unidos Mexicanos.
        
        Cualquier acto jurídico, transacción, reclamación o controversia que derive directa o indirectamente del acceso, navegación o uso del SITIO WEB se someterá, para su interpretación y cumplimiento, a las leyes mexicanas.
        
        III. CONDICIÓN DE USUARIO Y RESPONSABILIDADES
        
        El acceso y/o uso del SITIO WEB confiere la condición de USUARIO, lo que implica la aceptación plena y sin reservas de lo aquí establecido.
        
        El USUARIO se compromete a:
        
        1. Cumplir con la ley, la moral, el orden público y las buenas costumbres.
        
        2. No realizar actos ilícitos, ofensivos, difamatorios, fraudulentos o lesivos.
        
        3. Proporcionar información veraz, completa y actualizada.
        
        4. No introducir virus, malware, código malicioso o cualquier mecanismo que pueda dañar el funcionamiento del SITIO WEB.
        
        IV. FUNCIONALIDADES DEL SITIO WEB
        
        1. Recetas de cocina.
        
        Las recetas pueden ser elaboradas por el equipo del TITULAR, usuarios colaboradores o fuentes autorizadas.
        
        El TITULAR no garantiza la exactitud, seguridad o resultados de la preparación.
        
        2. Recomendaciones gastronómicas.
        
        Las sugerencias de restaurantes u otros establecimientos son meramente informativas.
        
        V. USO DE UBICACIÓN Y DATOS
        
        El SITIO WEB podrá solicitar acceso a la ubicación del USUARIO para ofrecer recomendaciones personalizadas.
        
        Este acceso es opcional y puede deshabilitarse en la configuración del dispositivo.
        
        El tratamiento de datos personales se realizará conforme a lo establecido en el Aviso de Privacidad y en la Ley Federal de Protección de Datos Personales en Posesión de los Particulares.
        
        VI. CONTENIDO GENERADO POR USUARIOS
        
        El SITIO WEB podrá permitir que los USUARIOS publiquen recetas, comentarios, fotografías u otros materiales.
        
        El USUARIO garantiza que posee todos los derechos necesarios sobre dicho CONTENIDO.
        
        VII. PROPIEDAD INTELECTUAL E INDUSTRIAL
        
        Todos los elementos del SITIO WEB, incluidos textos, recetas, fotografías, videos, diseños, logotipos, marcas, nombres comerciales y código fuente son propiedad del TITULAR o de terceros con licencia.
        
        Queda estrictamente prohibida su reproducción, distribución, modificación o explotación con fines comerciales sin autorización previa.
        
        VIII. DISPONIBILIDAD Y LIMITACIÓN DE RESPONSABILIDAD
        
        El TITULAR realizará esfuerzos razonables para mantener el SITIO WEB disponible y operativo, sin embargo, no garantiza disponibilidad ininterrumpida ni libre de errores.
        
        IX. POLÍTICA DE ENLACES
        
        El SITIO WEB puede contener enlaces a sitios externos.
        
        El TITULAR no es responsable de su contenido, seguridad o disponibilidad.
        
        X. USO DE COOKIES
        
        El SITIO WEB utiliza cookies y tecnologías similares para mejorar la experiencia del USUARIO.
        
        XI. MODIFICACIONES
        
        El TITULAR podrá modificar en cualquier momento los presentes TÉRMINOS Y CONDICIONES.
        
        XII. CONTACTO
        
        Para dudas, aclaraciones o comentarios:
        
        Correo electrónico:
        soporte@gourmeet.com.mx
        
        Ubicación:
        Francisco I. Madero 15, Delegación Santa María Totoltepec, 50240 Santa María Totoltepec, Méx.
        
        Teléfono:
        722 889 1315
        
        Última actualización:
        14 de agosto de 2025
        
        """.trimIndent()


        txtTerminosCompletos.text =
            terminosTexto


        // ======================================================
        // CREAR DIÁLOGO
        // ======================================================

        val dialog =
            builder.create()


        // ======================================================
        // CERRAR
        // ======================================================

        btnCerrar.setOnClickListener {

            dialog.dismiss()
        }


        // ======================================================
        // MOSTRAR
        // ======================================================

        dialog.show()


        // ======================================================
        // TAMAÑO
        // ======================================================

        dialog.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            (resources.displayMetrics.heightPixels * 0.85).toInt()
        )
    }
    //////////////////////////////////////////////////////////////alacenas Individual/////////////////
    private fun limpiarCocina() {
        consultaAlacena?.cancel()
        consultaCocina?.cancel()
        versionAlacena++
        ingredientesCocina = emptySet()
        idAlacenaCocina = null
        cocinaConsultada = false
        usuarioCocina = 0
        adapterResultados.actualizarCocina(null, emptyMap())
    }

    override fun onResume() {
        super.onResume()
        if (!saliendoAvisos) {
            if (resources.getBoolean(R.bool.gm_push_habilitado) && AvisosFcm.abrirSistema(intent, ApiClient.apiService)) {
                filtroNotificaciones = "sistema"
                abrir_notificaciones_usuarios()
            }
            cargarAvisos()
            pulsoAvisos?.cancel()
            pulsoAvisos = lifecycleScope.launch {
                launch {
                    AvisosFcm.cambios.collect { (api, respuesta) ->
                        if (api === ApiClient.apiService && !resolviendoAviso && !saliendoAvisos &&
                            respuesta.notificaciones.all { it.CLI_ID == SesionUsuario.obtenerId(this@Menu_principal_free) }) {
                            mostrarBandeja(respuesta)
                        }
                    }
                }
                while (true) {
                    kotlinx.coroutines.delay(90000)
                    cargarAvisos()
                }
            }
        }
        if (::adapterResultados.isInitialized && usuarioCocina != SesionUsuario.obtenerId(this)) {
            limpiarCocina()
            alacenaSeleccionada = null
            consultarAlacenaInicio()
        }
    }

    // Consulta de solo lectura. Abrir Inicio no actualiza los estados de conservación.
    private fun consultarAlacenaInicio() {
        val usuario = SesionUsuario.obtenerId(this)
        if (usuario <= 0) {
            limpiarCocina()
            return
        }
        usuarioCocina = usuario
        consultaAlacena?.cancel()
        val version = ++versionAlacena
        consultaAlacena = lifecycleScope.launch {
            try {
                val lista = ApiClient.apiService.listarAlacenas(ListarAlacenasRequest(ALC_CLI_ID = usuario))
                if (version != versionAlacena || usuario != SesionUsuario.obtenerId(this@Menu_principal_free)) return@launch
                if (lista.success) {
                    listaAlacenas.clear()
                    listaAlacenas.addAll(lista.alacenas.orEmpty())
                }
                val actual = if (lista.success) CocinaAlacena.seleccionar(
                    lista.alacenas.orEmpty(), usuario, idAlacenaCocina
                ) else null
                if (actual == null) {
                    recibirIngredientesCocina(null, emptyList())
                    return@launch
                }
                val solicitud = CocinaAlacena.solicitud(actual.ALC_ID, usuario, actual.HOG_ID)
                val datos = ApiClient.apiService.listarIngredientesAlacena(solicitud)
                if (version != versionAlacena || usuario != SesionUsuario.obtenerId(this@Menu_principal_free)) return@launch
                recibirIngredientesCocina(actual.ALC_ID, if (datos.success) datos.ingredientes.orEmpty() else emptyList())
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (version == versionAlacena) recibirIngredientesCocina(idAlacenaCocina, emptyList())
            }
        }
    }

    private fun recibirIngredientesCocina(id: Int?, filas: List<IngredienteAlacena>) {
        val ids = if (id == null) emptySet() else CocinaAlacena.disponibles(id, filas)
        if (id != idAlacenaCocina || ids != ingredientesCocina) {
            idAlacenaCocina = id
            ingredientesCocina = ids
            cocinaConsultada = false
        }
        actualizarCocina()
    }

    private fun actualizarCocina() {
        val usuario = usuarioCocina
        if (usuario <= 0 || usuario != SesionUsuario.obtenerId(this)) return
        if (cocinaConsultada && categoriaCocina == categoriaSeleccionada) return
        consultaCocina?.cancel()
        adapterResultados.actualizarCocina(null, emptyMap())
        val ids = ingredientesCocina
        if (ids.isEmpty()) return
        val categoria = categoriaSeleccionada
        val alacena = idAlacenaCocina
        categoriaCocina = categoria
        cocinaConsultada = true
        consultaCocina = lifecycleScope.launch {
            try {
                val respuesta = ApiClient.apiService.getFiltrosRecetas(
                    FiltrosRecetasRequest(ids.toList(), categoria)
                )
                if (!respuesta.success) {
                    cocinaConsultada = false
                    return@launch
                }
                val cocina = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                    CocinaAlacena.ordenar(ids, respuesta.coincidencia.orEmpty())
                }
                if (usuario != SesionUsuario.obtenerId(this@Menu_principal_free) ||
                    alacena != idAlacenaCocina || categoria != categoriaSeleccionada || ids != ingredientesCocina
                ) return@launch
                if (cocina.recetas.isNotEmpty()) {
                    adapterResultados.actualizarCocina(
                        SeccionResultados(getString(R.string.cocina_alacena), cocina.recetas),
                        cocina.porcentajes
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                cocinaConsultada = false
            }
        }
    }

    private fun cargarAlacenas() {
        val clienteId = SesionUsuario.obtenerId(this)
        if (clienteId <= 0) {
            Toast.makeText(
                this,
                "No se pudo obtener el usuario.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        consultaAlacena?.cancel()
        val version = ++versionAlacena
        consultaAlacena = lifecycleScope.launch {
            try {

                val request = ListarAlacenasRequest(
                    ALC_CLI_ID = clienteId
                )



                val respuesta = ApiClient.apiService.listarAlacenas(request)
                if (version != versionAlacena || clienteId != SesionUsuario.obtenerId(this@Menu_principal_free)) return@launch



                if (respuesta.success) {

                    listaAlacenas.clear()
                    listaAlacenas.addAll(respuesta.alacenas)

                    val elegida = CocinaAlacena.seleccionar(listaAlacenas, clienteId, idAlacenaCocina)
                    alacenaSeleccionada = elegida
                    if (elegida == null) {
                        recibirIngredientesCocina(null, emptyList())

                        Log.d(
                            "ALACENA",
                            "El usuario no tiene alacenas."
                        )

                        mostrarSinAlacenas()

                    } else {

                        Log.d(
                            "ALACENA",
                            "Alacenas encontradas: ${listaAlacenas.size}"
                        )

                        mostrarAlacenas()

                        // =================================
                        // SELECCIONAR LA PRIMERA ALACENA
                        // =================================

                        val alacenaInicial = elegida

                        Log.d(
                            "ALACENA",
                            """
                        Primera alacena seleccionada:
                        ALC_ID: ${alacenaInicial.ALC_ID}
                        ALC_NOMBRE: ${alacenaInicial.ALC_NOMBRE}
                        ALC_CLI_ID: ${alacenaInicial.ALC_CLI_ID}
                        HOG_ID: ${alacenaInicial.HOG_ID}
                        """.trimIndent()
                        )

                        // =================================
                        // ACTUALIZAR ESTADOS Y CARGAR
                        // INGREDIENTES
                        // =================================

                        actualizarEstadosYCargarAlacena(
                            alcId = alacenaInicial.ALC_ID,
                            clienteId = clienteId,
                            hogId = alacenaInicial.HOG_ID,
                            alcCliId = alacenaInicial.ALC_CLI_ID
                        )
                    }

                } else {
                    recibirIngredientesCocina(idAlacenaCocina, emptyList())
                    Toast.makeText(
                        this@Menu_principal_free,
                        "No fue posible cargar las alacenas.",
                        Toast.LENGTH_SHORT
                    ).show()
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (version == versionAlacena) recibirIngredientesCocina(idAlacenaCocina, emptyList())


                Toast.makeText(
                    this@Menu_principal_free,
                    ApiClient.mensaje(e),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
    private fun mostrarSinAlacenas() {

        val panel = binding.panelAlacena
            .findViewById<View>(R.id.panelSinAlacenas)

        val selector = binding.panelAlacena
            .findViewById<View>(R.id.tilAlacena)

        val consumePrimero = binding.panelAlacena
            .findViewById<View>(R.id.rvConsumePrimero)

        val tituloConsume = binding.panelAlacena
            .findViewById<View>(R.id.txtConsumePrimero)

        val ingredientes = binding.panelAlacena
            .findViewById<View>(R.id.rvMisIngredientes)

        val tituloIngredientes = binding.panelAlacena
            .findViewById<View>(R.id.txtMisIngredientes)

        val btnAgregar = binding.panelAlacena
            .findViewById<View>(R.id.btnAgregarIngrediente)

        val btnCrear = binding.panelAlacena
            .findViewById<View>(R.id.btnCrearPrimeraAlacena)


        // ==========================================
        // OCULTAR CONTENIDO DE ALACENA
        // ==========================================

        selector.visibility = View.GONE

        tituloConsume.visibility = View.GONE
        consumePrimero.visibility = View.GONE

        tituloIngredientes.visibility = View.GONE
        ingredientes.visibility = View.GONE

        btnAgregar.visibility = View.GONE


        // ==========================================
        // MOSTRAR PANEL SIN ALACENAS
        // ==========================================

        panel.visibility = View.VISIBLE


        // ==========================================
        // BOTÓN CREAR
        // ==========================================

        btnCrear.setOnClickListener {

            mostrarDialogCrearAlacena()
        }
    }
    private fun mostrarDialogCrearAlacena() {

        val bottomSheet = BottomSheetDialog(this)

        val view = layoutInflater.inflate(
            R.layout.dialog_crear_alacena,
            null
        )

        bottomSheet.setContentView(view)

        val edtNombre = view.findViewById<TextInputEditText>(
            R.id.edtNombreAlacena
        )

        val btnCasa = view.findViewById<ImageButton>(
            R.id.btnIconoCasa
        )

        val btnOficina = view.findViewById<ImageButton>(
            R.id.btnIconoOficina
        )

        val btnRefrigerador = view.findViewById<ImageButton>(
            R.id.btnIconoRefrigerador
        )

        val btnCancelar = view.findViewById<MaterialButton>(
            R.id.btnCancelarAlacena
        )

        val btnGuardar = view.findViewById<MaterialButton>(
            R.id.btnGuardarAlacena
        )

        var iconoSeleccionado = "CASA"

        // CASA seleccionada inicialmente
        seleccionarIcono(
            btnSeleccionado = btnCasa,
            btnCasa,
            btnOficina,
            btnRefrigerador
        )

        btnCasa.setOnClickListener {

            iconoSeleccionado = "CASA"

            seleccionarIcono(
                btnCasa,
                btnCasa,
                btnOficina,
                btnRefrigerador
            )
        }

        btnOficina.setOnClickListener {

            iconoSeleccionado = "OFICINA"

            seleccionarIcono(
                btnOficina,
                btnCasa,
                btnOficina,
                btnRefrigerador
            )
        }

        btnRefrigerador.setOnClickListener {

            iconoSeleccionado = "REFRIGERADOR"

            seleccionarIcono(
                btnRefrigerador,
                btnCasa,
                btnOficina,
                btnRefrigerador
            )
        }

        btnCancelar.setOnClickListener {
            bottomSheet.dismiss()
        }

        btnGuardar.setOnClickListener {

            val nombre = edtNombre.text
                ?.toString()
                ?.trim()
                .orEmpty()

            if (nombre.isEmpty()) {
                edtNombre.error = "Ingresa un nombre"
                edtNombre.requestFocus()
                return@setOnClickListener
            }

            crearAlacena(
                nombre = nombre,
                icono = iconoSeleccionado,
                dialog = bottomSheet
            )
        }

        bottomSheet.setOnShowListener {

            val dialog = it as BottomSheetDialog

            val bottomSheetView =
                dialog.findViewById<View>(
                    com.google.android.material.R.id.design_bottom_sheet
                )

            bottomSheetView?.let { sheet ->

                val behavior = BottomSheetBehavior.from(sheet)

                behavior.state = BottomSheetBehavior.STATE_EXPANDED
                behavior.skipCollapsed = true

                sheet.background = ContextCompat.getDrawable(
                    this,
                    R.drawable.bg_bottom_sheet_alacena
                )
            }
        }

        bottomSheet.show()
    }
    private fun seleccionarIcono(
        btnSeleccionado: ImageButton,
        btnCasa: ImageButton,
        btnOficina: ImageButton,
        btnRefrigerador: ImageButton
    ) {

        // Quitar selección
        btnCasa.background =
            ContextCompat.getDrawable(
                this,
                R.drawable.bg_icono_alacena_normal
            )

        btnOficina.background =
            ContextCompat.getDrawable(
                this,
                R.drawable.bg_icono_alacena_normal
            )

        btnRefrigerador.background =
            ContextCompat.getDrawable(
                this,
                R.drawable.bg_icono_alacena_normal
            )

        // Poner selección
        btnSeleccionado.background =
            ContextCompat.getDrawable(
                this,
                R.drawable.bg_icono_alacena_seleccionado
            )
    }
    private fun crearAlacena(
        nombre: String,
        icono: String,
        dialog: BottomSheetDialog
    ) {

        val clienteId = SesionUsuario.obtenerId(this)

        if (clienteId <= 0) {
            makeText(
                this,
                "No se pudo obtener el usuario.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        lifecycleScope.launch {

            try {

                val request = CrearAlacenaRequest(
                    ALC_CLI_ID = clienteId,
                    ALC_NOMBRE = nombre,
                    ALC_ICONO = icono
                )



                val respuesta = ApiClient.apiService.crearAlacena(request)



                if (respuesta.success) {

                    makeText(
                        this@Menu_principal_free,
                        respuesta.message ?: "Alacena creada correctamente",
                        Toast.LENGTH_SHORT
                    ).show()

                    dialog.dismiss()

                    // Volvemos a cargar las alacenas
                    cargarAlacenas()

                } else {

                    makeText(
                        this@Menu_principal_free,
                        respuesta.message ?: "No se pudo crear la alacena.",
                        Toast.LENGTH_LONG
                    ).show()
                }

            } catch (e: Exception) {

                Log.e(
                    "ALACENA",
                    "Error al crear la alacena",
                    e
                )

                makeText(
                    this@Menu_principal_free,
                    "Error de conexión con el servidor.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
    private fun mostrarAlacenas() {

        val panel = binding.panelAlacena
            .findViewById<View>(R.id.panelSinAlacenas)

        val selector = binding.panelAlacena
            .findViewById<View>(R.id.tilAlacena)

        val tituloConsume = binding.panelAlacena
            .findViewById<View>(R.id.txtConsumePrimero)

        val consumePrimero = binding.panelAlacena
            .findViewById<View>(R.id.rvConsumePrimero)

        val tituloIngredientes = binding.panelAlacena
            .findViewById<View>(R.id.txtMisIngredientes)

        val ingredientes = binding.panelAlacena
            .findViewById<View>(R.id.rvMisIngredientes)

        val btnAgregar = binding.panelAlacena
            .findViewById<View>(R.id.btnAgregarIngrediente)
        val btnRegresar = binding.panelAlacena.findViewById<View>(R.id.btnRegresarAlacena)


        // ==========================================
        // MOSTRAR CONTENIDO
        // ==========================================

        panel.visibility = View.GONE
        btnRegresar.visibility = View.GONE
        selector.visibility = View.VISIBLE

        tituloConsume.visibility = View.VISIBLE
        consumePrimero.visibility = View.VISIBLE


        tituloIngredientes.visibility = View.VISIBLE
        ingredientes.visibility = View.VISIBLE

        btnAgregar.visibility = View.VISIBLE


        // ==========================================
        // CONFIGURAR ALACENA SELECCIONADA
        // ==========================================

        configurarSelectorAlacenas()
    }
    private fun configurarSelectorAlacenas() {

        val btnAlacena =
            binding.panelAlacena.findViewById<MaterialButton>(
                R.id.actAlacena
            )

        // ==========================================
        // VERIFICAR QUE EXISTAN ALACENAS
        // ==========================================

        if (listaAlacenas.isEmpty()) {
            btnAlacena.text = "Seleccionar alacena"
            return
        }


        // ==========================================
        // SELECCIONAR LA PRIMERA ALACENA
        // ==========================================

        if (alacenaSeleccionada == null) {

            alacenaSeleccionada = listaAlacenas[0]
        }


        // ==========================================
        // MOSTRAR ALACENA ACTUAL
        // ==========================================

        btnAlacena.text =
            alacenaSeleccionada?.ALC_NOMBRE
                ?: "Seleccionar alacena"





        // ==========================================
        // ABRIR MIS ALACENAS
        // ==========================================

        btnAlacena.setOnClickListener {

            mostrarMenuMisAlacenas()
        }
    }

    private fun mostrarMenuMisAlacenas() {

        val bottomSheet = BottomSheetDialog(this)

        val view = layoutInflater.inflate(
            R.layout.dialog_mis_alacenas,
            null
        )

        bottomSheet.setContentView(view)

        val rvMisAlacenas =
            view.findViewById<RecyclerView>(
                R.id.rvMisAlacenas
            )

        rvMisAlacenas.layoutManager =
            LinearLayoutManager(this)

        val adapter = AlacenaMenuAdapter(

            lista = listaAlacenas,

            // ======================================
            // SELECCIONAR ALACENA
            // ======================================

        onSeleccionar = { alacena ->

            val alacenaAnterior = alacenaSeleccionada

            // Evitar recargar si selecciona la misma alacena
            if (alacenaAnterior?.ALC_ID == alacena.ALC_ID) {
                bottomSheet.dismiss()
            } else {

                // 1. Actualizar la alacena seleccionada
                alacenaSeleccionada = alacena

                // 2. Actualizar el nombre del botón
                val btnAlacena =
                    binding.panelAlacena.findViewById<MaterialButton>(
                        R.id.actAlacena
                    )

                btnAlacena.text = alacena.ALC_NOMBRE

                // 3. Registrar el cambio
                Log.d(
                    "ALACENA",
                    """
            Cambio de alacena:
            Anterior: ${alacenaAnterior?.ALC_ID}
            Nueva: ${alacena.ALC_ID}
            Nombre: ${alacena.ALC_NOMBRE}
            Hogar: ${alacena.HOG_ID}
            """.trimIndent()
                )

                // 4. Cerrar el menú
                bottomSheet.dismiss()

                // 5. Cargar los ingredientes de la nueva alacena
                // Sustituir clienteIdActual por la variable real
                // donde guardas el CLI_ID del usuario que inició sesión.
                actualizarEstadosYCargarAlacena(
                    alcId = alacena.ALC_ID,
                    clienteId = alacena.ALC_CLI_ID ?: 0,
                    hogId = alacena.HOG_ID,
                    alcCliId = alacena.ALC_CLI_ID
                )
            }
        },


            // ======================================
            // EDITAR
            // ======================================
            onEditar = { alacena ->

                bottomSheet.dismiss()

                mostrarDialogEditarAlacena(alacena)
            },

            // ======================================
            // ELIMINAR
            // ======================================
            onEliminar = { alacena ->

                bottomSheet.dismiss()

                mostrarConfirmacionEliminarAlacena(alacena)
            }
        )

        rvMisAlacenas.adapter = adapter

        // ==========================================
        // CONFIGURAR BOTTOM SHEET
        // ==========================================
        bottomSheet.setOnShowListener {

            val dialog = it as BottomSheetDialog

            val sheet =
                dialog.findViewById<View>(
                    com.google.android.material.R.id.design_bottom_sheet
                )

            sheet?.let { bottomSheetView ->

                val behavior =
                    BottomSheetBehavior.from(bottomSheetView)

                behavior.state =
                    BottomSheetBehavior.STATE_EXPANDED

                behavior.skipCollapsed = true

                bottomSheetView.background =
                    ContextCompat.getDrawable(
                        this,
                        R.drawable.bg_bottom_sheet_alacena
                    )
            }
        }

        bottomSheet.show()
    }

    private fun mostrarDialogEditarAlacena(
        alacena: Alacena
    ) {

        val bottomSheet = BottomSheetDialog(this)

        val view = layoutInflater.inflate(
            R.layout.dialog_crear_alacena,
            null
        )

        bottomSheet.setContentView(view)

        val txtTitulo =
            view.findViewById<TextView>(
                R.id.txtTituloAlacena
            )

        val edtNombre =
            view.findViewById<TextInputEditText>(
                R.id.edtNombreAlacena
            )

        val btnCasa =
            view.findViewById<ImageButton>(
                R.id.btnIconoCasa
            )

        val btnOficina =
            view.findViewById<ImageButton>(
                R.id.btnIconoOficina
            )

        val btnRefrigerador =
            view.findViewById<ImageButton>(
                R.id.btnIconoRefrigerador
            )

        val btnCancelar =
            view.findViewById<MaterialButton>(
                R.id.btnCancelarAlacena
            )

        val btnGuardar =
            view.findViewById<MaterialButton>(
                R.id.btnGuardarAlacena
            )

        // Titulo
        txtTitulo.text = "EDITAR ALACENA"

        // Cargar nombre
        edtNombre.setText(
            alacena.ALC_NOMBRE
        )

        // Icono actual
        var iconoSeleccionado =
            alacena.ALC_ICONO.uppercase()

        when (iconoSeleccionado) {

            "CASA" -> seleccionarIconoAlacena(
                btnCasa,
                btnCasa,
                btnOficina,
                btnRefrigerador
            )

            "OFICINA" -> seleccionarIconoAlacena(
                btnOficina,
                btnCasa,
                btnOficina,
                btnRefrigerador
            )

            "REFRIGERADOR" -> seleccionarIconoAlacena(
                btnRefrigerador,
                btnCasa,
                btnOficina,
                btnRefrigerador
            )
        }

        // CASA
        btnCasa.setOnClickListener {

            iconoSeleccionado = "CASA"

            seleccionarIconoAlacena(
                btnCasa,
                btnCasa,
                btnOficina,
                btnRefrigerador
            )
        }

        // OFICINA
        btnOficina.setOnClickListener {

            iconoSeleccionado = "OFICINA"

            seleccionarIconoAlacena(
                btnOficina,
                btnCasa,
                btnOficina,
                btnRefrigerador
            )
        }

        // REFRIGERADOR
        btnRefrigerador.setOnClickListener {

            iconoSeleccionado = "REFRIGERADOR"

            seleccionarIconoAlacena(
                btnRefrigerador,
                btnCasa,
                btnOficina,
                btnRefrigerador
            )
        }

        // CANCELAR
        btnCancelar.setOnClickListener {
            bottomSheet.dismiss()
        }

        // GUARDAR
        btnGuardar.setOnClickListener {

            val nombre =
                edtNombre.text
                    ?.toString()
                    ?.trim()
                    .orEmpty()

            if (nombre.isEmpty()) {

                edtNombre.error =
                    "Ingresa un nombre"

                edtNombre.requestFocus()

                return@setOnClickListener
            }

            editarAlacena(
                alacena = alacena,
                nombre = nombre,
                icono = iconoSeleccionado,
                dialog = bottomSheet
            )
        }

        bottomSheet.setOnShowListener {

            val dialog = it as BottomSheetDialog

            val sheet =
                dialog.findViewById<View>(
                    com.google.android.material.R.id.design_bottom_sheet
                )

            sheet?.let {

                val behavior =
                    BottomSheetBehavior.from(it)

                behavior.state =
                    BottomSheetBehavior.STATE_EXPANDED

                behavior.skipCollapsed = true

                it.background =
                    ContextCompat.getDrawable(
                        this,
                        R.drawable.bg_bottom_sheet_alacena
                    )
            }
        }

        bottomSheet.show()
    }
    private fun editarAlacena(
        alacena: Alacena,
        nombre: String,
        icono: String,
        dialog: BottomSheetDialog
    ) {

        val clienteId =
            SesionUsuario.obtenerId(this)

        if (clienteId <= 0) {

            makeText(
                this,
                "No se pudo obtener el usuario.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        lifecycleScope.launch {

            try {

                val request =
                    EditarAlacenaRequest(
                        ALC_ID = alacena.ALC_ID,
                        ALC_CLI_ID = clienteId,
                        ALC_NOMBRE = nombre,
                        ALC_ICONO = icono
                    )



                val respuesta =
                    ApiClient.apiService.editarAlacena(
                        request
                    )



                if (respuesta.success) {

                    makeText(
                        this@Menu_principal_free,
                        respuesta.message
                            ?: "Alacena actualizada correctamente.",
                        Toast.LENGTH_SHORT
                    ).show()

                    dialog.dismiss()

                    cargarAlacenas()

                } else {

                    makeText(
                        this@Menu_principal_free,
                        respuesta.message
                            ?: "No se pudo actualizar la alacena.",
                        Toast.LENGTH_LONG
                    ).show()
                }

            } catch (e: Exception) {

                Log.e(
                    "ALACENA",
                    "Error al editar alacena",
                    e
                )

                makeText(
                    this@Menu_principal_free,
                    "Error de conexión con el servidor.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
    private fun mostrarConfirmacionEliminarAlacena(
        alacena: Alacena
    ) {

        AlertDialog.Builder(this)
            .setTitle("ELIMINAR ALACENA")
            .setMessage(
                "¿Quieres eliminar la alacena " +
                        "\"${alacena.ALC_NOMBRE}\"?\n\n" +
                        "Esta acción no se puede deshacer."
            )
            .setNegativeButton("CANCELAR", null)
            .setPositiveButton("ELIMINAR") { _, _ ->

                eliminarAlacena(alacena)
            }
            .show()
    }
    private fun eliminarAlacena(
        alacena: Alacena
    ) {

        val clienteId =
            SesionUsuario.obtenerId(this)

        if (clienteId <= 0) {

            makeText(
                this,
                "No se pudo obtener el usuario.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        lifecycleScope.launch {

            try {

                val request =
                    EliminarAlacenaRequest(
                        ALC_ID = alacena.ALC_ID,
                        ALC_CLI_ID = clienteId
                    )



                val respuesta =
                    ApiClient.apiService.eliminarAlacena(
                        request
                    )



                if (respuesta.success) {

                    makeText(
                        this@Menu_principal_free,
                        respuesta.message
                            ?: "Alacena eliminada correctamente.",
                        Toast.LENGTH_SHORT
                    ).show()

                    cargarAlacenas()

                } else {

                    makeText(
                        this@Menu_principal_free,
                        respuesta.message
                            ?: "No se pudo eliminar la alacena.",
                        Toast.LENGTH_LONG
                    ).show()
                }

            } catch (e: Exception) {

                Log.e(
                    "ALACENA",
                    "Error al eliminar alacena",
                    e
                )

                makeText(
                    this@Menu_principal_free,
                    "Error de conexión con el servidor.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
    private fun seleccionarIconoAlacena(
        btnSeleccionado: ImageButton,
        btnCasa: ImageButton,
        btnOficina: ImageButton,
        btnRefrigerador: ImageButton
    ) {

        // Quitar el círculo azul de todos
        btnCasa.background =
            ContextCompat.getDrawable(
                this,
                R.drawable.bg_icono_alacena_normal
            )

        btnOficina.background =
            ContextCompat.getDrawable(
                this,
                R.drawable.bg_icono_alacena_normal
            )

        btnRefrigerador.background =
            ContextCompat.getDrawable(
                this,
                R.drawable.bg_icono_alacena_normal
            )

        // Colocar el círculo azul al icono seleccionado
        btnSeleccionado.background =
            ContextCompat.getDrawable(
                this,
                R.drawable.bg_icono_alacena_seleccionado
            )
    }

    private fun mostrarDialogAgregarIngrediente(ingredienteEditar: IngredienteAlacena? = null) {
        val bottomSheet = BottomSheetDialog(this)
        val modoIngrediente =
            when {
                ingredienteEditar == null ->
                    ModoIngrediente.AGREGAR

                ingredienteEditar.AI_ESTADO
                    ?.trim()
                    ?.equals(
                        "descompuesto",
                        ignoreCase = true
                    ) == true ->
                    ModoIngrediente.USAR_EN_RECETA

                else ->
                    ModoIngrediente.EDITAR
            }

        val view = layoutInflater.inflate(
            R.layout.dialog_agregar_ingrediente,
            null
        )
        val flechaSeleccionarAlacena =
            view.findViewById<ImageView>(
                R.id.flechaseleccionaralacena
            )
        val txtTituloIngrediente =
            view.findViewById<TextView>(
                R.id.txtTituloIngrediente
            )
        val edtIngrediente =
            view.findViewById<EditText>(
                R.id.edtIngrediente
            )
        var cargandoIngredienteEditar = ingredienteEditar != null

        val txtEmojiIngrediente =
            view.findViewById<ImageView>(
                R.id.txtEmojiIngrediente
            )

        val txtCantidad =
            view.findViewById<EditText>(
                R.id.txtCantidad
            )

        val actUnidadCantidad =
            view.findViewById<MaterialAutoCompleteTextView>(
                R.id.actUnidadCantidad
            )

        val txtPrecioCompra =
            view.findViewById<EditText>(
                R.id.txtPrecioCompra
            )

        val txtAlacenaSeleccionada =
            view.findViewById<TextView>(
                R.id.txtAlacenaSeleccionada
            )

        val imgIconoAlacenaSeleccionada =
            view.findViewById<ImageView>(
                R.id.imgIconoAlacenaSeleccionada
            )

        if (ingredienteEditar != null) {
            txtTituloIngrediente.text = "EDITAR INGREDIENTE"
        } else {
            txtTituloIngrediente.text = "AGREGAR INGREDIENTE"
        }

        flechaSeleccionarAlacena.setOnClickListener {

            val txtAlacenaSeleccionada =
                view.findViewById<TextView>(
                    R.id.txtAlacenaSeleccionada
                )

            val flechaSeleccionarAlacena =
                view.findViewById<ImageView>(
                    R.id.flechaseleccionaralacena
                )

            flechaSeleccionarAlacena.setOnClickListener {

                mostrarMenuMisAlacenas2(
                    txtAlacenaSeleccionada
                )
            }

        }
        bottomSheet.setContentView(view)

        val txtTipoEstado =
            view.findViewById<TextView>(
                R.id.txtTipodeestado
            )

        val txtTipoAlmacenamiento =
            view.findViewById<TextView>(
                R.id.txtTipodealmacenamiento
            )
        val txtcontenedeor =
            view.findViewById<TextView>(
                R.id.txtcontenedeor
            )
        val cardFechadecon =
            view.findViewById<MaterialCardView>(
                R.id.cardFechadecon
            )

        val cardCantidad =
            view.findViewById<MaterialCardView>(
                R.id.cardCantidad
            )

        val vermasrecetas =
            view.findViewById<MaterialButton>(
                R.id.vermasrecetas
            )
        vermasrecetas.setOnClickListener {

            if (ingredienteEditar == null) {
                return@setOnClickListener
            }

            val ingredienteId =
                ingredienteEditar.ING_ID

            val nombreIngrediente =
                ingredienteEditar.ING_DESCRIPCION

            buscarRecetasDelIngrediente(
                ingredienteId,
                nombreIngrediente
            )
        }
// Referencias a las fechas del XML
        val txtFechaCompra =
            view.findViewById<TextView>(R.id.txtFechadecompra)

        val txtFechaConsumo =
            view.findViewById<TextView>(R.id.txtFechadecon)

// Inicializar las fechas al abrir la ventana
        val calendario = Calendar.getInstance()
        val formatoFecha = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

// Fecha de compra: fecha actual
        txtFechaCompra.text = formatoFecha.format(calendario.time)

// Fecha de consumo: 10 días después de hoy
        calendario.add(Calendar.DAY_OF_YEAR, 10)
        txtFechaConsumo.text = formatoFecha.format(calendario.time)

        bottomSheet.setOnShowListener {

            // Evitar que el teclado mueva o redimensione el BottomSheet
            bottomSheet.window?.setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
            )

            val dialog = it as BottomSheetDialog

            val sheet = dialog.findViewById<View>(
                com.google.android.material.R.id.design_bottom_sheet
            )

            sheet?.let { bottomSheetView ->

                val behavior =
                    BottomSheetBehavior.from(bottomSheetView)

                behavior.state =
                    BottomSheetBehavior.STATE_EXPANDED

                behavior.skipCollapsed = true
            }
        }

        // =========================================================
        // FECHA DE COMPRA
        // =========================================================



        txtFechaCompra.setOnClickListener {

            val calendario = Calendar.getInstance()

            val year = calendario.get(Calendar.YEAR)
            val month = calendario.get(Calendar.MONTH)
            val day = calendario.get(Calendar.DAY_OF_MONTH)

            val datePicker = DatePickerDialog(
                this,
                R.style.TemaCalendarioGourMeet,
                { _, selectedYear, selectedMonth, selectedDay ->

                    val fechaSeleccionada = String.format(
                        "%02d/%02d/%04d",
                        selectedDay,
                        selectedMonth + 1,
                        selectedYear
                    )

                    txtFechaCompra.text = fechaSeleccionada
                    actualizarFechaCaducidad(
                        txtFechaCompra,
                        txtTipoEstado,
                        txtTipoAlmacenamiento,
                        txtFechaConsumo,
                        edtIngrediente
                    )
                },
                year,
                month,
                day
            )

            datePicker.show()
            datePicker.getButton(DatePickerDialog.BUTTON_POSITIVE)
                .setTextColor(ContextCompat.getColor(this, R.color.gm_accent))

            datePicker.getButton(DatePickerDialog.BUTTON_NEGATIVE)
                .setTextColor(ContextCompat.getColor(this, R.color.gm_accent))
        }

        // =========================================================
        // FECHA DE CONSUMO
        // =========================================================



        txtFechaConsumo.setOnClickListener {

            val calendario = Calendar.getInstance()

            val year = calendario.get(Calendar.YEAR)
            val month = calendario.get(Calendar.MONTH)
            val day = calendario.get(Calendar.DAY_OF_MONTH)

            val datePicker = DatePickerDialog(
                this,
                R.style.TemaCalendarioGourMeet,
                { _, selectedYear, selectedMonth, selectedDay ->

                    val fechaSeleccionada = String.format(
                        "%02d/%02d/%04d",
                        selectedDay,
                        selectedMonth + 1,
                        selectedYear
                    )

                    txtFechaConsumo.text = fechaSeleccionada
                },
                year,
                month,
                day
            )

            datePicker.show()
            datePicker.getButton(DatePickerDialog.BUTTON_POSITIVE)
                .setTextColor(ContextCompat.getColor(this, R.color.gm_accent))

            datePicker.getButton(DatePickerDialog.BUTTON_NEGATIVE)
                .setTextColor(ContextCompat.getColor(this, R.color.gm_accent))
        }


        // =========================================================
        // SELECTOR DE UNIDAD
        // =========================================================



        val imgFlechaUnidad =
            view.findViewById<ImageView>(
                R.id.imgFlechaUnidad
            )


        // =========================================================
        // LISTA DE UNIDADES
        // =========================================================

        val unidades = listOf(
            // PESO
            "⚖️ Peso",
            "g",          // gramos
            "kg",         // kilogramos

            // VOLUMEN
            "🥛 Volumen",
            "tza",        // taza // tazas
            "L",          // litros
            "mL",         // mililitros

            // PEQUEÑAS
            "🥄 Pequeñas",
            "cdta",       // cucharadita // cucharaditas
            "cda",        // cucharada // cucharadas
            "pizca",
            "pizcas",
            "al gusto",

            // PORCIONES
            "🍽️ Porciones",
            "pza",        // pieza // piezas
            "diente",
            "dientes",
            "rama",
            "ramas"
        )


        // =========================================================
        // TÍTULOS DE LAS CATEGORÍAS
        // NO SON SELECCIONABLES
        // =========================================================

        val titulos = setOf(
            "🥄 Pequeñas",
            "🥛 Volumen",
            "⚖️ Peso",
            "🍽️ Porciones"
        )


        // =========================================================
        // ADAPTER PERSONALIZADO
        // =========================================================

        val adapterUnidades = UnidadAdapter(
            this,
            unidades,
            titulos
        ) { unidadSeleccionada ->

            // Colocar la unidad seleccionada
            actUnidadCantidad.setText(
                unidadSeleccionada,
                false
            )

            // Cerrar el menú
            actUnidadCantidad.dismissDropDown()
        }

        actUnidadCantidad.setAdapter(
            adapterUnidades
        )


        // =========================================================
        // ANCHO DEL MENÚ
        // =========================================================

        val anchoMenu =
            (300 * resources.displayMetrics.density).toInt()

        actUnidadCantidad.dropDownWidth = anchoMenu

        actUnidadCantidad.setDropDownBackgroundDrawable(
            ContextCompat.getDrawable(
                this,
                R.drawable.bg_rectangulo_blanco
            )
        )


        // =========================================================
        // SELECCIÓN DE UNIDAD
        // =========================================================

        actUnidadCantidad.setOnItemClickListener {
                _,
                _,
                position,
                _ ->

            val seleccion = unidades[position]

            // Solo se permite seleccionar unidades,
            // no los títulos de categoría.
            if (seleccion !in titulos) {

                actUnidadCantidad.setText(
                    seleccion,
                    false
                )
            }
        }


        // =========================================================
        // BOTÓN FLECHA DE UNIDAD
        // =========================================================

        imgFlechaUnidad.setOnClickListener {

            actUnidadCantidad.requestFocus()

            actUnidadCantidad.showDropDown()
        }


        // =========================================================
        // CLIC SOBRE LA UNIDAD
        // =========================================================

        actUnidadCantidad.setOnClickListener {

            actUnidadCantidad.showDropDown()
        }


        // =========================================================
        // BOTÓN CERRAR
        // =========================================================

        val btnCerrar =
            view.findViewById<ImageButton>(
                R.id.btnCerrarIngrediente
            )

        btnCerrar.setOnClickListener {

            bottomSheet.dismiss()
        }


        // =========================================================
        // BOTÓN LIMPIAR
        // =========================================================

        val btnLimpiar =
            view.findViewById<MaterialButton>(
                R.id.btnCancelarIngrediente
            )

        btnLimpiar.setOnClickListener {

            // ==========================================
            // MODO EDICIÓN
            // ==========================================

            if (ingredienteEditar != null) {

                // ======================================
                // CONFIRMAR ELIMINACIÓN
                // ======================================

                val dialog = AlertDialog.Builder(this)
                    .setTitle("Eliminar ingrediente")
                    .setMessage(
                        "¿Estás seguro de que deseas eliminar " +
                                "\"${ingredienteEditar.ING_DESCRIPCION}\" " +
                                "de esta alacena?"
                    )
                    .setNegativeButton("CANCELAR", null)
                    .setPositiveButton("ELIMINAR") { _, _ ->

                        eliminarIngredienteDeAlacena(
                            ingredienteEditar.ALC_ID,
                            ingredienteEditar.ING_ID,
                            bottomSheet
                        )
                    }
                    .create()
                dialog.setOnShowListener {
                    // BOTÓN CANCELAR
                    dialog.getButton(
                        AlertDialog.BUTTON_NEGATIVE
                    ).setTextColor(
                        ContextCompat.getColor(
                            this,
                            R.color.azulgourmeet
                        )
                    )
                    // BOTÓN ELIMINAR
                    dialog.getButton(
                        AlertDialog.BUTTON_POSITIVE
                    ).setTextColor(
                        ContextCompat.getColor(
                            this,
                            R.color.azulgourmeet
                        )
                    )
                }

                dialog.show()

                return@setOnClickListener
            }


            // ==========================================
            // MODO AGREGAR
            // ==========================================


            val edtIngrediente =
                view.findViewById<EditText>(
                    R.id.edtIngrediente
                )


            val txtCantidad =
                view.findViewById<EditText>(
                    R.id.txtCantidad
                )

            val txtPrecioCompra =
                view.findViewById<EditText>(
                    R.id.txtPrecioCompra
                )


            edtIngrediente.text?.clear()

            txtCantidad.setText("500")

            actUnidadCantidad.setText(
                "g",
                false
            )

            txtPrecioCompra.text?.clear()
            val calendario = Calendar.getInstance()

// Formato de fecha: dd/MM/yyyy
            val formatoFecha = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

// Fecha de compra: hoy
            txtFechaCompra.text = formatoFecha.format(calendario.time)

// Fecha de consumo: 10 días después de hoy
            calendario.add(Calendar.DAY_OF_YEAR, 10)
            txtFechaConsumo.text = formatoFecha.format(calendario.time)


        }


        // =========================================================
        // BOTÓN AGREGAR
        // =========================================================

        val btnGuardar =
            view.findViewById<MaterialButton>(
                R.id.btnGuardarIngrediente
            )


        btnGuardar.setOnClickListener {
            if (modoIngrediente == ModoIngrediente.USAR_EN_RECETA) {

                eliminarIngredienteUsadoEnReceta(
                    ingredienteEditar!!,
                    bottomSheet
                )

                return@setOnClickListener
            }


            // ==========================================
            // CAMPOS
            // ==========================================

            val edtIngrediente =
                view.findViewById<EditText>(
                    R.id.edtIngrediente
                )

            val txtCantidad =
                view.findViewById<EditText>(
                    R.id.txtCantidad
                )

            val txtPrecioCompra =
                view.findViewById<EditText>(
                    R.id.txtPrecioCompra
                )

            val txtTipoEstado =
                view.findViewById<TextView>(
                    R.id.txtTipodeestado
                )

            val txtTipoAlmacenamiento =
                view.findViewById<TextView>(
                    R.id.txtTipodealmacenamiento
                )

            val txtTipoFrecuencia =
                view.findViewById<TextView>(
                    R.id.txtTipodeFrecuencia
                )

            val txtTipoAbastecimiento =
                view.findViewById<TextView>(
                    R.id.txtTipodeAbastecimiento
                )



            // ==========================================
            // OBTENER DATOS
            // ==========================================

            val ingrediente =
                edtIngrediente.text
                    ?.toString()
                    ?.trim()
                    .orEmpty()

            val cantidad =
                txtCantidad.text
                    ?.toString()
                    ?.trim()
                    .orEmpty()

            val unidad =
                actUnidadCantidad.text
                    ?.toString()
                    ?.trim()
                    .orEmpty()

            val precio =
                txtPrecioCompra.text
                    ?.toString()
                    ?.trim()
                    .orEmpty()


            // ==========================================
            // VALIDAR INGREDIENTE
            // ==========================================

            if (ingrediente.isEmpty()) {

                edtIngrediente.error =
                    "Ingresa un ingrediente"

                edtIngrediente.requestFocus()

                return@setOnClickListener
            }


            // ==========================================
            // VALIDAR INGREDIENTE SELECCIONADO
            // ==========================================

            if (ingredienteSeleccionadoId == null) {

                makeText(
                    this,
                    "Selecciona un ingrediente de la lista.",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }


            // ==========================================
            // VALIDAR ALACENA
            // ==========================================

            if (alacenaSeleccionada == null) {

                makeText(
                    this,
                    "Selecciona una alacena.",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }


            // ==========================================
            // VALIDAR CANTIDAD
            // ==========================================

            if (cantidad.isEmpty()) {

                txtCantidad.error =
                    "Ingresa una cantidad"

                txtCantidad.requestFocus()

                return@setOnClickListener
            }

            val cantidadDouble =
                cantidad.toDoubleOrNull()

            if (cantidadDouble == null) {

                txtCantidad.error =
                    "Ingresa una cantidad válida"

                txtCantidad.requestFocus()

                return@setOnClickListener
            }


            // ==========================================
            // VALIDAR UNIDAD
            // ==========================================

            if (unidad.isEmpty()) {

                makeText(
                    this,
                    "Selecciona una unidad.",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }


            // ==========================================
            // PRECIO
            // ==========================================

            val precioDouble =
                if (precio.isEmpty()) {

                    null

                } else {

                    precio.toDoubleOrNull()
                }


            // ==========================================
            // CREAR REQUEST
            // ==========================================
            val request = GuardarIngredienteAlacenaRequest(

                ALC_ID =
                    alacenaSeleccionada!!.ALC_ID,

                ING_ID =
                    ingredienteSeleccionadoId!!,

                AI_CANTIDAD =
                    cantidadDouble,

                AI_UNIDAD =
                    unidad,

                AI_FECHA_COMPRA =
                    convertirFechaMySQL(
                        txtFechaCompra.text.toString()
                    ),

                AI_FECHA_VENCIMIENTO =
                    convertirFechaMySQL(
                        txtFechaConsumo.text.toString()
                    ),

                AI_ESTADO =
                    txtTipoEstado.text
                        .toString()
                        .trim()
                        .ifEmpty { null },

                AI_PRECIO_COMPRA =
                    precioDouble,

                AI_ALMACENAMIENTO =
                    txtTipoAlmacenamiento.text
                        .toString()
                        .trim()
                        .ifEmpty { null },

                AI_FRECUENCIA_CONSUMO =
                    txtTipoFrecuencia.text
                        .toString()
                        .trim()
                        .ifEmpty { null },

                AI_TIPO_ABASTECIMIENTO =
                    txtTipoAbastecimiento.text
                        .toString()
                        .trim()
                        .ifEmpty { null },

                // IDENTIFICADORES DE LA ALACENA
                HOG_ID =
                    alacenaSeleccionada!!.HOG_ID,

                ALC_CLI_ID =
                    alacenaSeleccionada!!.ALC_CLI_ID
            )



            // ==========================================
            // MOSTRAR DATOS
            // ==========================================

            Log.d(
                "ALACENA_API",
                """
===== DATOS A ENVIAR =====
MODO: ${
                    if (ingredienteEditar == null)
                        "AGREGAR"
                    else
                        "EDITAR"
                }
ALC_ID: ${request.ALC_ID}
ING_ID: ${request.ING_ID}
CANTIDAD: ${request.AI_CANTIDAD}
UNIDAD: ${request.AI_UNIDAD}
FECHA COMPRA: ${request.AI_FECHA_COMPRA}
FECHA VENCIMIENTO: ${request.AI_FECHA_VENCIMIENTO}
ESTADO: ${request.AI_ESTADO}
PRECIO: ${request.AI_PRECIO_COMPRA}
ALMACENAMIENTO: ${request.AI_ALMACENAMIENTO}
FRECUENCIA: ${request.AI_FRECUENCIA_CONSUMO}
ABASTECIMIENTO: ${request.AI_TIPO_ABASTECIMIENTO}
==========================
""".trimIndent()
            )


            // ==========================================
            // CONECTAR CON LA API
            // ==========================================

            lifecycleScope.launch {

                try {

                    val response =

                        if (ingredienteEditar == null) {

                            // ==================================
                            // AGREGAR NUEVO INGREDIENTE
                            // ==================================

                            Log.d(
                                "ALACENA_API",
                                "Agregando ingrediente..."
                            )

                            ApiClient.apiService
                                .guardarIngredienteAlacena(
                                    request
                                )

                        } else {

                            // ==================================
                            // EDITAR INGREDIENTE EXISTENTE
                            // ==================================

                            Log.d(
                                "ALACENA_API",
                                "Editando ingrediente..."
                            )

                            ApiClient.apiService
                                .editarIngredienteAlacena(
                                    request
                                )
                        }


                    // ==========================================
                    // RESPUESTA EXITOSA
                    // ==========================================

                    if (response.success) {

                        Log.d(
                            "ALACENA_API",
                            "ÉXITO: ${response.message}"
                        )

                        makeText(
                            this@Menu_principal_free,
                            response.message,
                            Toast.LENGTH_SHORT
                        ).show()


                        // ======================================
                        // CERRAR BOTTOM SHEET
                        // ======================================

                        bottomSheet.dismiss()


                        // ======================================
                        // RECARGAR ALACENA
                        // ======================================


                        alacenaSeleccionada?.let { alacena ->

                            val clienteId = SesionUsuario.obtenerId(
                                this@Menu_principal_free
                            )

                            Log.d(
                                "ALACENA_API",
                                """
        Recargando alacena después de guardar:
        ALC_ID: ${alacena.ALC_ID}
        ALC_CLI_ID: ${alacena.ALC_CLI_ID}
        HOG_ID: ${alacena.HOG_ID}
        CLI_ID: $clienteId
        """.trimIndent()
                            )

                            actualizarEstadosYCargarAlacena(
                                alcId = alacena.ALC_ID,
                                clienteId = clienteId,
                                hogId = alacena.HOG_ID,
                                alcCliId = alacena.ALC_CLI_ID
                            )

                        } ?: run {

                            Log.e(
                                "ALACENA_API",
                                "No se encontró una alacena seleccionada para recargar."
                            )
                        }



                    } else {

                        // ======================================
                        // ERROR DE LA API
                        // ======================================

                        Log.e(
                            "ALACENA_API",
                            "ERROR: ${response.message}"
                        )

                        makeText(
                            this@Menu_principal_free,
                            response.message,
                            Toast.LENGTH_SHORT
                        ).show()
                    }

                } catch (e: Exception) {

                    // ==========================================
                    // ERROR DE CONEXIÓN
                    // ==========================================

                    Log.e(
                        "ALACENA_API",
                        "Error al conectar con la API",
                        e
                    )

                    makeText(
                        this@Menu_principal_free,
                        "Error de conexión con el servidor.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
        // =========================================================
// CONFIGURACIÓN DE BOTONES SEGÚN EL MODO
// =========================================================

// =========================================================
// AGREGAR NUEVO INGREDIENTE
// =========================================================

        when (modoIngrediente) {

            ModoIngrediente.AGREGAR -> {

                btnLimpiar.text = "LIMPIAR"
                btnGuardar.text = "AGREGAR"

                vermasrecetas.visibility = View.GONE
                txtcontenedeor.visibility = View.GONE
            }

            ModoIngrediente.EDITAR -> {

                btnLimpiar.text = "ELIMINAR"
                btnGuardar.text = "GUARDAR CAMBIOS"

                vermasrecetas.visibility = View.VISIBLE
                txtcontenedeor.visibility = View.GONE
            }

            ModoIngrediente.USAR_EN_RECETA -> {

                vermasrecetas.visibility = View.GONE
                txtcontenedeor.visibility = View.VISIBLE

                btnLimpiar.text = "ELIMINAR"

                btnLimpiar.setTextColor(
                    ContextCompat.getColor(
                        this,
                        R.color.gm_on_primary
                    )
                )
                cardFechadecon.setCardBackgroundColor(
                    ContextCompat.getColor(
                        this,
                        R.color.gm_danger_fill
                    )
                )
                btnLimpiar.backgroundTintList =
                    ContextCompat.getColorStateList(
                        this,
                        R.color.gm_danger_fill
                    )

                btnGuardar.text = "LO USÉ EN UNA RECETA"
            }
        }

        // =========================================================
        // MOSTRAR BOTTOM SHEET
        // =========================================================


        // =========================================================
// SELECTOR DE TIPO DE ALMACENAMIENTO
// =========================================================



        val imgFlechaAlmacenamiento =
            view.findViewById<ImageView>(
                R.id.imgFlechaalmacenamiento
            )


// =========================================================
// OPCIONES DE ALMACENAMIENTO
// =========================================================

        val tiposAlmacenamiento = mutableListOf(
            "Refrigerador",
            "Ambiente",
            "Congelador"
        )


// =========================================================
// ADAPTER
// =========================================================

        val adapterAlmacenamiento = ArrayAdapter(
            this,
            android.R.layout.simple_dropdown_item_1line,
            tiposAlmacenamiento
        )


// =========================================================
// POPUP
// =========================================================

        val popupAlmacenamiento = PopupWindow(
            view.context
        )

        val listaAlmacenamiento =
            ListView(view.context)

        listaAlmacenamiento.adapter =
            adapterAlmacenamiento

        listaAlmacenamiento.divider = null

        listaAlmacenamiento.setPadding(
            0,
            8,
            0,
            8
        )

        popupAlmacenamiento.contentView =
            listaAlmacenamiento

        popupAlmacenamiento.width =
            (220 * resources.displayMetrics.density).toInt()

        WindowManager.LayoutParams.WRAP_CONTENT.also { popupAlmacenamiento.height = it }

        popupAlmacenamiento.isFocusable = true
        popupAlmacenamiento.isOutsideTouchable = true

        popupAlmacenamiento.setBackgroundDrawable(
            ContextCompat.getDrawable(
                this,
                R.drawable.bg_rectangulo_blanco
            )
        )


// =========================================================
// SELECCIONAR ALMACENAMIENTO
// =========================================================
        // =========================================================
// CONFIGURAR ALMACENAMIENTO SEGÚN LA FAMILIA
// =========================================================

        fun actualizarTipoAlmacenamiento() {

            val familia =
                familiaIngredienteSeleccionado
                    ?.trim()
                    ?.lowercase()


            // ==================================================
            // IDENTIFICAR TIPO DE FAMILIA
            // ==================================================
            val esLicorODestilado =
                familia == "licores y destilados"

            val esNoPerecedero =
                familia == "cereales leguminosas" ||
                        familia == "especias" ||
                        familia == "pastas" ||
                        familia == "semillas"

            val esIndustrializadoOAbarrote =
                familia == "industrializados" ||
                        familia == "abarrotes"

            // ==================================================
// LICORES Y DESTILADOS
// ==================================================

            if (esLicorODestilado) {

                // Por defecto
                if (
                    txtTipoAlmacenamiento.text
                        .toString()
                        .trim()
                        .isEmpty()
                ) {

                    txtTipoAlmacenamiento.text =
                        "Ambiente"
                }


                txtTipoAlmacenamiento.isClickable =
                    true

                txtTipoAlmacenamiento.isFocusable =
                    true


                imgFlechaAlmacenamiento.isEnabled =
                    true

                imgFlechaAlmacenamiento.alpha =
                    1.0f


                // Solo Ambiente y Refrigerador
                adapterAlmacenamiento.clear()

                adapterAlmacenamiento.addAll(
                    listOf(
                        "Ambiente",
                        "Refrigerador"
                    )
                )

                adapterAlmacenamiento.notifyDataSetChanged()

                return
            }


            // ==================================================
            // NO PERECEDEROS
            // SOLO AMBIENTE
            // ==================================================

            if (esNoPerecedero) {

                txtTipoAlmacenamiento.text =
                    "Ambiente"


                // Bloquear texto
                txtTipoAlmacenamiento.isClickable =
                    false

                txtTipoAlmacenamiento.isFocusable =
                    false


                // Bloquear flecha
                imgFlechaAlmacenamiento.isEnabled =
                    false

                imgFlechaAlmacenamiento.alpha =
                    0.4f


                // Cerrar popup
                popupAlmacenamiento.dismiss()


                // Solo Ambiente
                adapterAlmacenamiento.clear()

                adapterAlmacenamiento.add(
                    "Ambiente"
                )

                adapterAlmacenamiento.notifyDataSetChanged()


                return
            }


            // ==================================================
            // INDUSTRIALIZADOS / ABARROTES
            // AMBIENTE O CONGELADOR
            // ==================================================

            if (esIndustrializadoOAbarrote) {

                // Si actualmente tiene Refrigerador,
                // cambiarlo automáticamente a Ambiente.

                if (
                    txtTipoAlmacenamiento.text
                        .toString()
                        .trim()
                        .equals(
                            "Refrigerador",
                            ignoreCase = true
                        )
                ) {

                    txtTipoAlmacenamiento.text =
                        "Ambiente"
                }


                // Permitir seleccionar
                txtTipoAlmacenamiento.isClickable =
                    true

                txtTipoAlmacenamiento.isFocusable =
                    true


                imgFlechaAlmacenamiento.isEnabled =
                    true

                imgFlechaAlmacenamiento.alpha =
                    1.0f


                // ==============================================
                // OPCIONES
                // ==============================================

                adapterAlmacenamiento.clear()

                adapterAlmacenamiento.addAll(
                    listOf(
                        "Ambiente",
                        "Congelador"
                    )
                )

                adapterAlmacenamiento.notifyDataSetChanged()


                return
            }


            // ==================================================
            // RESTO DE FAMILIAS
            // REFRIGERADOR / AMBIENTE / CONGELADOR
            // ==================================================

            txtTipoAlmacenamiento.isClickable =
                true

            txtTipoAlmacenamiento.isFocusable =
                true


            imgFlechaAlmacenamiento.isEnabled =
                true

            imgFlechaAlmacenamiento.alpha =
                1.0f


            // ==============================================
            // RESTAURAR TODAS LAS OPCIONES
            // ==============================================

            adapterAlmacenamiento.clear()

            adapterAlmacenamiento.addAll(
                listOf(
                    "Refrigerador",
                    "Ambiente",
                    "Congelador"
                )
            )

            adapterAlmacenamiento.notifyDataSetChanged()
        }

        listaAlmacenamiento.setOnItemClickListener {
                _,
                _,
                position,
                _ ->

            val seleccion =
                tiposAlmacenamiento[position]

            txtTipoAlmacenamiento.text =
                seleccion
            actualizarFechaCaducidad(
                txtFechaCompra,
                txtTipoEstado,
                txtTipoAlmacenamiento,
                txtFechaConsumo,
                edtIngrediente
            )

            popupAlmacenamiento.dismiss()
        }


// =========================================================
// ABRIR CON LA FLECHA
// =========================================================

        imgFlechaAlmacenamiento.setOnClickListener {

            val familia =
                familiaIngredienteSeleccionado
                    ?.trim()
                    ?.lowercase()

            val esNoPerecedero =
                familia == "cereales leguminosas" ||
                        familia == "especias" ||
                        familia == "pastas" ||
                        familia == "semillas"

            if (esNoPerecedero) {
                return@setOnClickListener
            }

            ocultarTeclado(imgFlechaAlmacenamiento)

            popupAlmacenamiento.showAsDropDown(
                imgFlechaAlmacenamiento,
                -180,
                5
            )
        }


// =========================================================
// TAMBIÉN ABRIR AL TOCAR EL TEXTO
// =========================================================

        txtTipoAlmacenamiento.setOnClickListener {

            val familia =
                familiaIngredienteSeleccionado
                    ?.trim()
                    ?.lowercase()

            val esNoPerecedero =
                familia == "cereales leguminosas" ||
                        familia == "especias" ||
                        familia == "pastas" ||
                        familia == "semillas"

            if (esNoPerecedero) {
                return@setOnClickListener
            }

            popupAlmacenamiento.showAsDropDown(
                txtTipoAlmacenamiento,
                -180,
                5
            )
        }
        // =========================================================
// SELECTOR DE ESTADO
// =========================================================



        val imgFlechaEstado =
            view.findViewById<ImageView>(
                R.id.imgFlechaestado
            )


// =========================================================
// OPCIONES DE ESTADO
// =========================================================
        val estados = mutableListOf(
            "Fresco",
            "Maduro",
            "Pasado",
            "Sellado",
            "Descompuesto"
        )

// =========================================================
// ADAPTER
// =========================================================

        val adapterEstados = ArrayAdapter(
            this,
            android.R.layout.simple_dropdown_item_1line,
            estados
        )


        fun actualizarListaEstados() {

            val familia =
                familiaIngredienteSeleccionado
                    ?.trim()
                    ?.lowercase()

            Log.d(
                "ESTADOS",
                "Familia recibida: [$familia]"
            )

            estados.clear()


            // ==================================================
            // FRUTAS Y VERDURAS
            // ==================================================

            if (
                familia == "fruta" ||
                familia == "frutas" ||
                familia == "verdura" ||
                familia == "verduras"
            ) {

                estados.addAll(
                    listOf(
                        "Verde",
                        "Fresco",
                        "Maduro",
                        "Pasado",
                        "Sellado",
                        "Descompuesto"
                    )
                )

                txtTipoEstado.text = "Verde"
            }


            // ==================================================
            // NO PERECEDEROS
            // ==================================================

            else if (
                familia == "cereales leguminosas" ||
                familia == "especias" ||
                familia == "pastas" ||
                familia == "semillas"
            ) {

                estados.addAll(
                    listOf(
                        "No perecedero",
                        "Pasado",
                        "Sellado",
                        "Descompuesto"
                    )
                )

                txtTipoEstado.text = "Sellado"
            }

            else if (
                familia == "embutidos"
            ) {
                estados.addAll(
                    listOf(
                        "Verde",
                        "Maduro",
                        "Pasado",
                        "Sellado",
                        "Descompuesto"
                    )
                )

                txtTipoEstado.text = "Verde"
            }


            // ==================================================
            // INDUSTRIALIZADOS Y HIERBAS AROMÁTICAS
            // ==================================================

            else if (
                familia == "industrializados" ||
                familia == "hierbas aromatica"
            ) {

                estados.addAll(
                    listOf(
                        "Fresco",
                        "Maduro",
                        "Pasado",
                        "Sellado",
                        "Descompuesto"
                    )
                )

                txtTipoEstado.text = "Sellado"
            }

            // ==================================================
// LICORES Y DESTILADOS
// ==================================================

            else if (
                familia == "licores y destilados"
            ) {

                val nombreIngrediente =
                    edtIngrediente.text
                        .toString()
                        .trim()
                        .lowercase()


                // ==================================================
                // VINO
                // ==================================================

                if (nombreIngrediente == "vino") {

                    estados.addAll(
                        listOf(
                            "Fresco",
                            "Maduro",
                            "Pasado",
                            "Sellado",
                            "Descompuesto"
                        )
                    )

                    txtTipoEstado.text = "Sellado"
                }


                // ==================================================
                // DEMÁS LICORES Y DESTILADOS
                // ==================================================

                else {

                    estados.add(
                        "Sellado"
                    )

                    txtTipoEstado.text =
                        "Sellado"
                }
            }

            // ==================================================
            // LÁCTEOS
            // ==================================================

            else if (
                familia == "lacteos"
            ) {

                estados.addAll(
                    listOf(
                        "Fresco",
                        "Maduro",
                        "Pasado",
                        "Sellado",
                        "Descompuesto"
                    )
                )

                txtTipoEstado.text = "Fresco"
            }// ==================================================
// ABARROTES
// ==================================================

            else if (
                familia == "abarrotes"
            ) {

                estados.addAll(
                    listOf(
                        "Fresco",
                        "Maduro",
                        "Pasado",
                        "Sellado",
                        "Descompuesto"
                    )
                )

                // Estado inicial
                txtTipoEstado.text = "Sellado"
            }




            // ==================================================
            // DEMÁS FAMILIAS
            // ==================================================

            else {

                estados.addAll(
                    listOf(
                        "Fresco",
                        "Maduro",
                        "Pasado",
                        "Sellado",
                        "Descompuesto"
                    )
                )

                txtTipoEstado.text = "Fresco"
            }


            Log.d(
                "ESTADOS",
                "Estados actuales: $estados"
            )

            Log.d(
                "ESTADOS",
                "Estado por defecto: ${txtTipoEstado.text}"
            )

            adapterEstados.notifyDataSetChanged()
        }

// =========================================================
// LISTA DESPLEGABLE
// =========================================================

        val listaEstados = ListView(this)

        listaEstados.adapter = adapterEstados

        listaEstados.divider = null

        listaEstados.setPadding(
            0,
            5,
            0,
            5
        )


// =========================================================
// POPUP
// =========================================================

        val popupEstado = PopupWindow(
            listaEstados,
            (180 * resources.displayMetrics.density).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT,
            true
        )

        popupEstado.setBackgroundDrawable(
            ContextCompat.getDrawable(
                this,
                R.drawable.bg_rectangulo_blanco
            )
        )

        popupEstado.isOutsideTouchable = true
        popupEstado.elevation = 8f


// =========================================================
// SELECCIONAR ESTADO
// =========================================================

        listaEstados.setOnItemClickListener {
                _,
                _,
                position,
                _ ->

            val estadoSeleccionado = estados[position]

            txtTipoEstado.text =
                estadoSeleccionado

            if (estadoSeleccionado == "Sellado") {

                // El usuario tendrá que introducir
                // manualmente la fecha de caducidad.

            } else {

                actualizarFechaCaducidad(
                    txtFechaCompra,
                    txtTipoEstado,
                    txtTipoAlmacenamiento,
                    txtFechaConsumo,
                    edtIngrediente
                )
            }

            popupEstado.dismiss()
        }


// =========================================================
// ABRIR CON LA FLECHA
// =========================================================

        imgFlechaEstado.setOnClickListener {
            ocultarTeclado(imgFlechaEstado)

            popupEstado.showAsDropDown(
                imgFlechaEstado,
                -150,
                5
            )
        }


// =========================================================
// ABRIR AL TOCAR EL TEXTO
// =========================================================

        txtTipoEstado.setOnClickListener {

            popupEstado.showAsDropDown(
                txtTipoEstado,
                -150,
                5
            )
        }
        // =========================================================
// SELECTOR DE FRECUENCIA
// =========================================================

        val txtTipoFrecuencia =
            view.findViewById<TextView>(
                R.id.txtTipodeFrecuencia
            )

        val imgFlechaFrecuencia =
            view.findViewById<ImageView>(
                R.id.imgFlechaFrecuencia
            )


// =========================================================
// OPCIONES DE FRECUENCIA
// =========================================================

        val frecuencias = listOf(
            "Diariamente",
            "De vez en cuando",
            "+ de 2 veces por semana",
            "Ocasionalmente — 2 a 3 por semana",
            "Poco habitual — 1 vez por semana"
        )


// =========================================================
// ADAPTER
// =========================================================

        val adapterFrecuencia = ArrayAdapter(
            this,
            android.R.layout.simple_dropdown_item_1line,
            frecuencias
        )


// =========================================================
// LISTA DESPLEGABLE
// =========================================================

        val listaFrecuencia = ListView(this)

        listaFrecuencia.adapter = adapterFrecuencia

        listaFrecuencia.divider = null

        listaFrecuencia.setPadding(
            0,
            5,
            0,
            5
        )


// =========================================================
// POPUP
// =========================================================

        val popupFrecuencia = PopupWindow(
            listaFrecuencia,
            (250 * resources.displayMetrics.density).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT,
            true
        )

        popupFrecuencia.setBackgroundDrawable(
            ContextCompat.getDrawable(
                this,
                R.drawable.bg_rectangulo_blanco
            )
        )

        popupFrecuencia.isOutsideTouchable = true
        popupFrecuencia.elevation = 8f


// =========================================================
// SELECCIONAR FRECUENCIA
// =========================================================

        listaFrecuencia.setOnItemClickListener {
                _,
                _,
                position,
                _ ->

            val frecuenciaSeleccionada =
                frecuencias[position]

            txtTipoFrecuencia.text =
                frecuenciaSeleccionada

            popupFrecuencia.dismiss()
        }


// =========================================================
// ABRIR CON LA FLECHA
// =========================================================

        imgFlechaFrecuencia.setOnClickListener {
            ocultarTeclado(imgFlechaFrecuencia)
            popupFrecuencia.showAsDropDown(
                imgFlechaFrecuencia,
                -220,
                5
            )
        }


// =========================================================
// ABRIR AL TOCAR EL TEXTO
// =========================================================

        txtTipoFrecuencia.setOnClickListener {

            popupFrecuencia.showAsDropDown(
                txtTipoFrecuencia,
                -220,
                5
            )
        }
        // =========================================================
// SELECTOR DE ABASTECIMIENTO
// =========================================================

        val txtTipoAbastecimiento =
            view.findViewById<TextView>(
                R.id.txtTipodeAbastecimiento
            )

        val imgFlechaAbastecimiento =
            view.findViewById<ImageView>(
                R.id.imgFlechaAbastecimiento
            )


// =========================================================
// OPCIONES DE ABASTECIMIENTO
// =========================================================

        val abastecimientos = listOf(
            "De un solo uso",
            "Compra minorista (200 gr a 900 gr)",
            "Por porción grande (1 kg a 4 kg)",
            "A granel",
            "Mayoreo (+ 5 kg)"
        )


// =========================================================
// ADAPTER
// =========================================================

        val adapterAbastecimiento = ArrayAdapter(
            this,
            android.R.layout.simple_dropdown_item_1line,
            abastecimientos
        )


// =========================================================
// LISTA DESPLEGABLE
// =========================================================

        val listaAbastecimiento = ListView(this)

        listaAbastecimiento.adapter =
            adapterAbastecimiento

        listaAbastecimiento.divider = null

        listaAbastecimiento.setPadding(
            0,
            5,
            0,
            5
        )


// =========================================================
// POPUP
// =========================================================

        val popupAbastecimiento = PopupWindow(
            listaAbastecimiento,
            (300 * resources.displayMetrics.density).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT,
            true
        )

        popupAbastecimiento.setBackgroundDrawable(
            ContextCompat.getDrawable(
                this,
                R.drawable.bg_rectangulo_blanco
            )
        )

        popupAbastecimiento.isOutsideTouchable = true
        popupAbastecimiento.elevation = 8f


// =========================================================
// SELECCIONAR ABASTECIMIENTO
// =========================================================

        listaAbastecimiento.setOnItemClickListener {
                _,
                _,
                position,
                _ ->

            val abastecimientoSeleccionado =
                abastecimientos[position]

            txtTipoAbastecimiento.text =
                abastecimientoSeleccionado

            popupAbastecimiento.dismiss()
        }


// =========================================================
// ABRIR CON LA FLECHA
// =========================================================

        imgFlechaAbastecimiento.setOnClickListener {
            ocultarTeclado(imgFlechaAbastecimiento)
            popupAbastecimiento.showAsDropDown(
                imgFlechaAbastecimiento,
                -270,
                5
            )
        }


// =========================================================
// ABRIR AL TOCAR EL TEXTO
// =========================================================

        txtTipoAbastecimiento.setOnClickListener {

            popupAbastecimiento.showAsDropDown(
                txtTipoAbastecimiento,
                -270,
                5
            )
        }
        val rvResultadosIngrediente =
            view.findViewById<RecyclerView>(
                R.id.rvResultadosIngrediente
            )


        val contenedorResultados =
            view.findViewById<View>(
                R.id.contenedorResultadosIngrediente
            )
        rvResultadosIngrediente.layoutManager =
            LinearLayoutManager(
                this,
                LinearLayoutManager.HORIZONTAL,
                false
            )
        var ingredienteSeleccionadoManualmente = false


        val adapterIngredientes =
            IngredienteMiniAdapter(
                emptyList()
            ) { ingredienteSeleccionado ->

                // ==========================================
                // INDICAR QUE SE SELECCIONÓ MANUALMENTE
                // ==========================================

                ingredienteSeleccionadoManualmente = true


                // ==========================================
                // COLOCAR NOMBRE
                // ==========================================

                edtIngrediente.setText(
                    ingredienteSeleccionado.nombre
                )
                ocultarTeclado(edtIngrediente)


                // ==========================================
                // COLOCAR IMAGEN
                // ==========================================

                if (
                    !ingredienteSeleccionado
                        .imagen_url
                        .isNullOrEmpty()
                ) {

                    Glide.with(this)
                        .load(
                            ingredienteSeleccionado.imagen_url
                        )
                        .placeholder(
                            R.drawable.ic_ingredientes
                        )
                        .error(
                            R.drawable.ic_ingredientes
                        )
                        .into(
                            txtEmojiIngrediente
                        )

                } else {

                    txtEmojiIngrediente.setImageResource(
                        R.drawable.ic_ingredientes
                    )
                }


                // ==========================================
                // GUARDAR ID DEL INGREDIENTE
                // ==========================================

                ingredienteSeleccionadoId =
                    ingredienteSeleccionado.id

                familiaIngredienteSeleccionado =
                    ingredienteSeleccionado.categoria

                actualizarListaEstados()
                actualizarTipoAlmacenamiento()


                // ==========================================
                // OCULTAR RESULTADOS
                // ==========================================

                contenedorResultados.visibility =
                    View.GONE


                // ==========================================
                // LIMPIAR RESULTADOS
                // ==========================================

                /*adapterIngredientes.actualizarLista(
                    emptyList()
                )*/
            }

        rvResultadosIngrediente.adapter =
            adapterIngredientes
        edtIngrediente.addTextChangedListener(

            object : TextWatcher {

                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int
                ) {
                }

                override fun onTextChanged(
                    s: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int
                ) {

                    // ==========================================
                    // CARGANDO INGREDIENTE DEL MODO EDICIÓN
                    // ==========================================

                    if (cargandoIngredienteEditar) {

                        return
                    }


                    // ==========================================
                    // SI ACABA DE SELECCIONAR UN INGREDIENTE
                    // ==========================================

                    if (ingredienteSeleccionadoManualmente) {

                        ingredienteSeleccionadoManualmente =
                            false

                        return
                    }


                    // ==========================================
                    // TEXTO ESCRITO POR EL USUARIO
                    // ==========================================

                    val busqueda =
                        s?.toString()
                            ?.trim()
                            .orEmpty()


                    // ==========================================
                    // CAMPO VACÍO
                    // ==========================================

                    if (busqueda.isEmpty()) {

                        contenedorResultados.visibility =
                            View.GONE

                        adapterIngredientes.actualizarLista(
                            emptyList()
                        )

                        ingredienteSeleccionadoId =
                            null

                        return
                    }


                    // ==========================================
                    // BUSCAR INGREDIENTES
                    // ==========================================

                    buscarIngredientes(
                        busqueda,
                        adapterIngredientes,
                        contenedorResultados
                    )
                }


                override fun afterTextChanged(
                    s: Editable?
                ) {
                }
            }
        )
        // =========================================================
// MODO EDICIÓN
// =========================================================

        if (ingredienteEditar != null) {

            val contenedorResultadosIngrediente =
                view.findViewById<View>(
                    R.id.contenedorResultadosIngrediente
                )

            contenedorResultadosIngrediente.visibility =
                View.GONE
            familiaIngredienteSeleccionado =
                ingredienteEditar.categoria
            actualizarListaEstados()
            actualizarTipoAlmacenamiento()

            // =====================================================
            // TÍTULO
            // =====================================================

            txtTituloIngrediente.text =
                "EDITAR INGREDIENTE"


            // =====================================================
            // ID DEL INGREDIENTE
            // =====================================================

            ingredienteSeleccionadoId =
                ingredienteEditar.ING_ID


            // =====================================================
            // NOMBRE DEL INGREDIENTE
            // =====================================================

            edtIngrediente.setText(
                ingredienteEditar.ING_DESCRIPCION
            )

            // =====================================================
            // IMAGEN DEL INGREDIENTE
            // =====================================================

            if (
                !ingredienteEditar.Foto_Ingrediente
                    .isNullOrEmpty()
            ) {

                Glide.with(this)
                    .load(
                        ingredienteEditar.Foto_Ingrediente
                    )
                    .placeholder(
                        R.drawable.ic_ingredientes
                    )
                    .error(
                        R.drawable.ic_ingredientes
                    )
                    .into(
                        txtEmojiIngrediente
                    )

            } else {

                txtEmojiIngrediente.setImageResource(
                    R.drawable.ic_ingredientes
                )
            }


            // =====================================================
            // CANTIDAD
            // =====================================================

            val cantidad =
                ingredienteEditar.AI_CANTIDAD

            txtCantidad.setText(
                if (cantidad % 1.0 == 0.0) {
                    cantidad.toInt().toString()
                } else {
                    cantidad.toString()
                }
            )


            // =====================================================
            // UNIDAD
            // =====================================================

            actUnidadCantidad.setText(
                ingredienteEditar.AI_UNIDAD,
                false
            )


            // =====================================================
            // PRECIO
            // =====================================================

            if (
                ingredienteEditar.AI_PRECIO_COMPRA != null
            ) {

                val precio =
                    ingredienteEditar.AI_PRECIO_COMPRA

                txtPrecioCompra.setText(
                    if (precio % 1.0 == 0.0) {
                        precio.toInt().toString()
                    } else {
                        precio.toString()
                    }
                )

            } else {

                txtPrecioCompra.setText("")
            }


            // =====================================================
            // FECHA DE COMPRA
            // =====================================================

            txtFechaCompra.text =
                formatearFechaDialogo(
                    ingredienteEditar.AI_FECHA_COMPRA
                )


            // =====================================================
            // FECHA DE CADUCIDAD
            // =====================================================

            txtFechaConsumo.text =
                formatearFechaDialogo(
                    ingredienteEditar.AI_FECHA_VENCIMIENTO
                )


            // =====================================================
            // ESTADO
            // =====================================================

            txtTipoEstado.text =
                ingredienteEditar.AI_ESTADO
                    ?: ""


            // =====================================================
            // ALMACENAMIENTO
            // =====================================================

            txtTipoAlmacenamiento.text =
                ingredienteEditar.AI_ALMACENAMIENTO
                    ?: ""


            // =====================================================
            // FRECUENCIA
            // =====================================================

            val txtTipoFrecuencia =
                view.findViewById<TextView>(
                    R.id.txtTipodeFrecuencia
                )

            txtTipoFrecuencia.text =
                ingredienteEditar.AI_FRECUENCIA_CONSUMO
                    ?: ""


            // =====================================================
            // ABASTECIMIENTO
            // =====================================================

            val txtTipoAbastecimiento =
                view.findViewById<TextView>(
                    R.id.txtTipodeAbastecimiento
                )

            txtTipoAbastecimiento.text =
                ingredienteEditar.AI_TIPO_ABASTECIMIENTO
                    ?: ""


            // =====================================================
            // ALACENA
            // =====================================================

            val alacenaEditar =
                listaAlacenas.find {
                    it.ALC_ID ==
                            ingredienteEditar.ALC_ID
                }

            if (alacenaEditar != null) {

                txtAlacenaSeleccionada.text =
                    alacenaEditar.ALC_NOMBRE


                // =================================================
                // ICONO DE LA ALACENA
                // =================================================

                when (
                    alacenaEditar.ALC_ICONO
                        ?.trim()
                        ?.uppercase()
                ) {

                    "CASA" -> {

                        imgIconoAlacenaSeleccionada
                            .setImageResource(
                                R.drawable.ic_casa2
                            )
                    }

                    "OFICINA" -> {

                        imgIconoAlacenaSeleccionada
                            .setImageResource(
                                R.drawable.ic_casa2
                            )
                    }

                    "REFRIGERADOR" -> {

                        imgIconoAlacenaSeleccionada
                            .setImageResource(
                                R.drawable.ic_casa_azul
                            )
                    }
                }
            }
        }
        cargandoIngredienteEditar = false
        bottomSheet.show()
    }
    private fun buscarIngredientes(
        busqueda: String,
        adapter: IngredienteMiniAdapter,
        contenedorResultados: View
    ) {

        lifecycleScope.launch {

            try {



                val respuesta =
                    ApiClient.apiService
                        .buscarIngredientesClasificacion(
                            busqueda
                        )

                if (
                    respuesta.success &&
                    !respuesta.ingredientes.isNullOrEmpty()
                ) {

                    adapter.actualizarLista(
                        respuesta.ingredientes.map { ingrediente ->

                            BuscarIngredientes(
                                id = ingrediente.id,
                                nombre = ingrediente.nombre,
                                imagen_url = ingrediente.imagen_url,
                                categoria = ingrediente.categoria,
                                familia = ingrediente.familia
                            )
                        }
                    )

                    contenedorResultados.visibility =
                        View.VISIBLE

                    Log.d(
                        "INGREDIENTE",
                        "Resultados: ${respuesta.count}"
                    )

                } else {

                    adapter.actualizarLista(
                        emptyList()
                    )

                    contenedorResultados.visibility =
                        View.GONE
                }

            } catch (e: Exception) {

                Log.e(
                    "INGREDIENTE",
                    "Error al buscar ingredientes",
                    e
                )

                adapter.actualizarLista(
                    emptyList()
                )

                contenedorResultados.visibility =
                    View.GONE
            }
        }
    }
    private fun ocultarTeclado(view: View) {
        val imm = getSystemService(INPUT_METHOD_SERVICE)
                as InputMethodManager
        imm.hideSoftInputFromWindow(view.windowToken, 0)
        // Quitar el foco del campo que estaba escribiendo
        view.clearFocus()
    }
    private fun mostrarMenuMisAlacenas2(
        txtAlacena: TextView
    ) {

        val bottomSheet = BottomSheetDialog(this)

        val view = layoutInflater.inflate(
            R.layout.dialog_mis_alacenas,
            null
        )

        bottomSheet.setContentView(view)

        // ==========================================
        // RECYCLERVIEW
        // ==========================================

        val rvMisAlacenas =
            view.findViewById<RecyclerView>(
                R.id.rvMisAlacenas
            )

        rvMisAlacenas.layoutManager =
            LinearLayoutManager(this)

        // ==========================================
        // ADAPTER
        // ==========================================

        val adapter = AlacenaMenuAdapter(

            lista = listaAlacenas,

            // ======================================
            // SELECCIONAR ALACENA
            // ======================================
            onSeleccionar = { alacena ->

                val alacenaAnterior = alacenaSeleccionada

                // Evitar recargar si selecciona la misma alacena.
                if (alacenaAnterior?.ALC_ID == alacena.ALC_ID) {
                    bottomSheet.dismiss()
                    return@AlacenaMenuAdapter
                }

                // Guardar la nueva alacena seleccionada.
                alacenaSeleccionada = alacena

                // Actualizar el nombre visible.
                txtAlacena.text = alacena.ALC_NOMBRE

                Log.d(
                    "ALACENA",
                    """
        ===== CAMBIO DE ALACENA =====
        ALC_ID: ${alacena.ALC_ID}
        ALC_CLI_ID: ${alacena.ALC_CLI_ID}
        HOG_ID: ${alacena.HOG_ID}
        NOMBRE: ${alacena.ALC_NOMBRE}
        =============================
        """.trimIndent()
                )

                bottomSheet.dismiss()

                // Recargar estados e ingredientes de la nueva alacena.
                // La función debe adaptarse para aceptar alacenas personales
                // y colaborativas.
                actualizarEstadosYCargarAlacena(
                    alcId = alacena.ALC_ID,
                    clienteId = alacena.ALC_CLI_ID ?: 0,
                    hogId = alacena.HOG_ID,
                    alcCliId = alacena.ALC_CLI_ID
                )
            },

            // ======================================
            // EDITAR ALACENA
            // ======================================

            onEditar = { alacena ->

                bottomSheet.dismiss()

                mostrarDialogEditarAlacena(alacena)
            },

            // ======================================
            // ELIMINAR ALACENA
            // ======================================

            onEliminar = { alacena ->

                bottomSheet.dismiss()

                mostrarConfirmacionEliminarAlacena(alacena)
            }
        )

        rvMisAlacenas.adapter = adapter

        // ==========================================
        // CONFIGURAR BOTTOM SHEET
        // ==========================================

        bottomSheet.setOnShowListener {

            val dialog = it as BottomSheetDialog

            val sheet =
                dialog.findViewById<View>(
                    com.google.android.material.R.id.design_bottom_sheet
                )

            sheet?.let { bottomSheetView ->

                val behavior =
                    BottomSheetBehavior.from(
                        bottomSheetView
                    )

                behavior.state =
                    BottomSheetBehavior.STATE_EXPANDED

                behavior.skipCollapsed = true

                bottomSheetView.background =
                    ContextCompat.getDrawable(
                        this,
                        R.drawable.bg_bottom_sheet_alacena
                    )
            }
        }

        // ==========================================
        // MOSTRAR
        // ==========================================

        bottomSheet.show()
    }
    private fun convertirFechaMySQL(
        fecha: String
    ): String? {

        return try {

            val formatoEntrada =
                SimpleDateFormat(
                    "dd/MM/yyyy",
                    Locale.getDefault()
                )

            val formatoSalida =
                SimpleDateFormat(
                    "yyyy-MM-dd",
                    Locale.getDefault()
                )

            val date =
                formatoEntrada.parse(fecha)

            if (date != null) {
                formatoSalida.format(date)
            } else {
                null
            }

        } catch (e: Exception) {

            null
        }
    }

    private fun cargarIngredientesAlacena(
        alcId: Int,
        clienteId: Int,
        hogId: Int? = null,
        alcCliId: Int? = null
    ) {
        val version = versionAlacena
        consultaAlacena = lifecycleScope.launch {
            try {
                Log.d(
                    "ALACENA_ING",
                    """
                Consultando ingredientes:
                ALC_ID=$alcId
                CLI_ID=$clienteId
                HOG_ID=$hogId
                ALC_CLI_ID=$alcCliId
                """.trimIndent()
                )

                // Solicitud compatible con alacena personal y de hogar
                val request = CocinaAlacena.solicitud(alcId, alcCliId ?: clienteId, hogId)



                val respuesta =
                    ApiClient.apiService.listarIngredientesAlacena(request)
                if (version != versionAlacena || alacenaSeleccionada?.ALC_ID != alcId ||
                    usuarioCocina != SesionUsuario.obtenerId(this@Menu_principal_free)) return@launch

                Log.d(
                    "ALACENA_ING",
                    "Respuesta: success=${respuesta.success}, total=${respuesta.total}"
                )

                if (respuesta.success) {

                    val todosLosIngredientes = respuesta.ingredientes
                    recibirIngredientesCocina(alcId, todosLosIngredientes)

                    Log.d(
                        "ALACENA_ING",
                        "Ingredientes recibidos: ${todosLosIngredientes.size}"
                    )

                    // ==========================================
                    // MIS INGREDIENTES POR CATEGORÍA
                    // ==========================================

                    val ingredientesPorCategoria =
                        todosLosIngredientes
                            .groupBy {
                                it.categoria
                                    ?.trim()
                                    ?.ifEmpty { "Sin categoría" }
                                    ?: "Sin categoría"
                            }
                            .map { (categoria, ingredientes) ->
                                CategoriaIngredientesAdapter.CategoriaIngredientes(
                                    nombreCategoria = categoria,
                                    ingredientes = ingredientes
                                )
                            }

                    // Actualizar adapter de categorías
                    adapterCategoriasIngredientes.actualizarLista(
                        ingredientesPorCategoria
                    )

                    // ==========================================
                    // CONSUME PRIMERO
                    // ==========================================

                    val consumePrimero = todosLosIngredientes
                        .filter {
                            val estado = it.AI_ESTADO
                                ?.trim()
                                ?.lowercase()

                            estado == "pasado" ||
                                    estado == "descompuesto"
                        }
                        .sortedWith(
                            compareBy<IngredienteAlacena> {
                                when (
                                    it.AI_ESTADO
                                        ?.trim()
                                        ?.lowercase()
                                ) {
                                    "descompuesto" -> 0
                                    "pasado" -> 1
                                    else -> 2
                                }
                            }.thenBy {
                                it.AI_FECHA_VENCIMIENTO
                            }
                        )

                    adapterConsumePrimero.actualizarLista(
                        consumePrimero
                    )

                    // ==========================================
                    // LOGS
                    // ==========================================

                    Log.d(
                        "ALACENA_ING",
                        "Mis ingredientes: ${todosLosIngredientes.size}"
                    )

                    Log.d(
                        "ALACENA_ING",
                        "Categorías: ${ingredientesPorCategoria.size}"
                    )

                    Log.d(
                        "ALACENA_ING",
                        "Consume primero: ${consumePrimero.size}"
                    )

                } else {
                    recibirIngredientesCocina(alcId, emptyList())

                    Log.e(
                        "ALACENA_ING",
                        "La API respondió success=false: ${respuesta.message}"
                    )
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (version == versionAlacena) recibirIngredientesCocina(alcId, emptyList())

                Log.e(
                    "ALACENA_ING",
                    "Error al cargar ingredientes",
                    e
                )
            }
        }
    }

    private fun calcularFechaCaducidadCarne(
        fechaCompra: String,
        estado: String,
        almacenamiento: String
    ): String? {

        try {

            val formato =
                SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

            formato.isLenient = false

            val fecha = formato.parse(fechaCompra) ?: return null

            /*
             * Días que tarda en llegar a DESCOMPUESTO
             * dependiendo del estado actual.
             */
            val diasEstado = when (estado) {

                "Fresco" -> 9

                "Maduro" -> 9 - 5

                "Pasado" -> 9 - 9

                "Descompuesto" -> 0

                "Sellado" -> return null

                else -> return null
            }

            val calendario = Calendar.getInstance()
            calendario.time = fecha

            calendario.add(
                Calendar.DAY_OF_MONTH,
                diasEstado
            )

            /*
             * Modificador según almacenamiento
             */
            val modificadorAlmacenamiento = when (almacenamiento) {

                "Refrigerador" -> 2

                "Ambiente" -> -1

                "Congelador" -> 3

                else -> 0
            }

            calendario.add(
                Calendar.DAY_OF_MONTH,
                modificadorAlmacenamiento
            )

            return formato.format(calendario.time)

        } catch (e: Exception) {

            Log.e(
                "CADUCIDAD",
                "Error calculando fecha de caducidad",
                e
            )

            return null
        }
    }

    private fun calcularFechaCaducidadFrutasVerduras(
        fechaCompra: String,
        estado: String,
        almacenamiento: String
    ): String? {

        try {

            val formato =
                SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

            formato.isLenient = false

            val fecha =
                formato.parse(fechaCompra) ?: return null

            /*
             * Días que ya tiene el ingrediente
             * dependiendo del estado actual.
             *
             * Verde       = día 0
             * Fresco      = día 3
             * Maduro      = día 6
             * Pasado      = día 9
             * Descompuesto = día 10
             */
            val diasEstado = when (estado) {

                "Verde" -> 10

                "Fresco" -> 10 - 3

                "Maduro" -> 10 - 6

                "Pasado" -> 10 - 9

                "Descompuesto" -> 0

                "Sellado" -> return null

                else -> return null
            }

            val calendario = Calendar.getInstance()
            calendario.time = fecha

            calendario.add(
                Calendar.DAY_OF_MONTH,
                diasEstado
            )

            /*
             * Modificador según almacenamiento
             */
            val modificadorAlmacenamiento = when (almacenamiento) {

                "Refrigerador" -> 1

                "Ambiente" -> -1

                "Congelador" -> 5

                else -> 0
            }

            calendario.add(
                Calendar.DAY_OF_MONTH,
                modificadorAlmacenamiento
            )

            return formato.format(calendario.time)

        } catch (e: Exception) {

            Log.e(
                "CADUCIDAD",
                "Error calculando fecha de caducidad de frutas y verduras",
                e
            )

            return null
        }
    }
    private fun calcularFechaCaducidadLacteos(
        fechaCompra: String,
        estado: String,
        almacenamiento: String
    ): String? {

        try {

            val formato =
                SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

            formato.isLenient = false

            val fecha =
                formato.parse(fechaCompra) ?: return null

            /*
             * Días que ya tiene el ingrediente
             * dependiendo del estado actual.
             *
             * Fresco        = día 0
             * Maduro        = día 3
             * Pasado        = día 4
             * Descompuesto  = día 5
             *
             * La función calcula cuántos días faltan
             * para llegar al día 5 (descompuesto).
             */
            val diasEstado = when (estado) {

                "Fresco" -> 5

                "Maduro" -> 5 - 3

                "Pasado" -> 5 - 4

                "Descompuesto" -> 0

                "Sellado" -> return null

                else -> return null
            }

            val calendario = Calendar.getInstance()

            calendario.time = fecha

            calendario.add(
                Calendar.DAY_OF_MONTH,
                diasEstado
            )

            /*
             * Modificador según almacenamiento
             */
            val modificadorAlmacenamiento = when (almacenamiento) {

                "Refrigerador" -> 2

                "Ambiente" -> -1

                "Congelador" -> 3

                else -> 0
            }

            calendario.add(
                Calendar.DAY_OF_MONTH,
                modificadorAlmacenamiento
            )

            return formato.format(calendario.time)

        } catch (e: Exception) {

            Log.e(
                "CADUCIDAD",
                "Error calculando fecha de caducidad de lácteos",
                e
            )

            return null
        }
    }
    private fun calcularFechaCaducidadNoPerecedero(
        fechaCompra: String,
        fechaCaducidadActual: String
    ): String? {

        try {

            val formato =
                SimpleDateFormat(
                    "dd/MM/yyyy",
                    Locale.getDefault()
                )

            formato.isLenient = false


            // ==============================================
            // FECHA DE CADUCIDAD POR DEFECTO
            // ==============================================

            val fechaCaducidadPorDefecto = "09/10/2026"


            // ==============================================
            // VERIFICAR SI EL USUARIO CAMBIÓ LA FECHA
            // ==============================================

            if (
                fechaCaducidadActual.isNotEmpty() &&
                fechaCaducidadActual != fechaCaducidadPorDefecto
            ) {

                // El usuario cambió la fecha.
                // Se conserva exactamente la fecha introducida.

                return fechaCaducidadActual
            }


            // ==============================================
            // EL USUARIO NO CAMBIÓ LA FECHA
            //
            // Se calcula:
            //
            // FECHA COMPRA + 2 AÑOS
            // ==============================================

            val fecha =
                formato.parse(fechaCompra)
                    ?: return null


            val calendario =
                Calendar.getInstance()

            calendario.time = fecha


            calendario.add(
                Calendar.YEAR,
                2
            )


            // ==============================================
            // DEVOLVER FECHA CALCULADA
            // ==============================================

            return formato.format(
                calendario.time
            )

        } catch (e: Exception) {

            Log.e(
                "CADUCIDAD",
                "Error calculando fecha de caducidad de no perecedero",
                e
            )

            return null
        }
    }
    private fun calcularFechaCaducidadAbarrotes(
        fechaCompra: String,
        estado: String
    ): String? {

        try {

            val formato =
                SimpleDateFormat(
                    "dd/MM/yyyy",
                    Locale.getDefault()
                )

            formato.isLenient = false

            val fecha =
                formato.parse(fechaCompra)
                    ?: return null

            val calendario =
                Calendar.getInstance()

            calendario.time = fecha

            when (estado) {

                "Sellado" -> {

                    calendario.add(
                        Calendar.YEAR,
                        1
                    )
                }

                "Pasado" -> {

                    calendario.add(
                        Calendar.YEAR,
                        1
                    )
                }

                "Descompuesto" -> {

                    return formato.format(
                        calendario.time
                    )
                }

                else -> {
                    return null
                }
            }

            return formato.format(
                calendario.time
            )

        } catch (e: Exception) {

            Log.e(
                "CADUCIDAD",
                "Error calculando caducidad de abarrotes",
                e
            )

            return null
        }
    }
    private fun calcularFechaCaducidadVino(
        fechaCompra: String,
        estado: String,
        almacenamiento: String
    ): String? {

        try {

            val formato =
                SimpleDateFormat(
                    "dd/MM/yyyy",
                    Locale.getDefault()
                )

            formato.isLenient = false

            val fecha =
                formato.parse(fechaCompra)
                    ?: return null


            // ==================================================
            // DÍAS HASTA DESCOMPUESTO
            // ==================================================

            val diasEstado = when (estado) {

                "Fresco" -> 13

                "Maduro" -> 13 - 2

                "Pasado" -> 13 - 8

                "Descompuesto" -> 0

                "Sellado" -> return null

                else -> return null
            }


            val calendario =
                Calendar.getInstance()

            calendario.time =
                fecha


            calendario.add(
                Calendar.DAY_OF_MONTH,
                diasEstado
            )


            // ==================================================
            // ALMACENAMIENTO
            // ==================================================

            val modificadorAlmacenamiento =
                when (almacenamiento) {

                    "Refrigerador" -> 1

                    "Ambiente" -> 0

                    else -> 0
                }


            calendario.add(
                Calendar.DAY_OF_MONTH,
                modificadorAlmacenamiento
            )


            return formato.format(
                calendario.time
            )

        } catch (e: Exception) {

            Log.e(
                "CADUCIDAD",
                "Error calculando caducidad de vino",
                e
            )

            return null
        }
    }
    private fun calcularFechaCaducidadEmbutidos(
        fechaCompra: String,
        estado: String,
        almacenamiento: String
    ): String? {
        try {
            val formato =
                SimpleDateFormat(
                    "dd/MM/yyyy",
                    Locale.getDefault()
                )
            formato.isLenient = false

            val fecha =
                formato.parse(fechaCompra)
                    ?: return null

            val diasEstado = when (estado) {
                "Verde" -> 7
                "Maduro" -> 7 - 5
                "Pasado" -> 7 - 6
                "Descompuesto" -> 0
                "Sellado" -> return null
                else -> return null
            }

            val calendario =
                Calendar.getInstance()

            calendario.time = fecha

            calendario.add(
                Calendar.DAY_OF_MONTH,
                diasEstado
            )

            val modificadorAlmacenamiento =
                when (almacenamiento) {
                    "Refrigerador" -> 2
                    "Ambiente" -> -1
                    "Congelador" -> 3
                    else -> 0
                }

            calendario.add(
                Calendar.DAY_OF_MONTH,
                modificadorAlmacenamiento
            )

            return formato.format(calendario.time)

        } catch (e: Exception) {
            Log.e(
                "CADUCIDAD",
                "Error calculando caducidad de embutidos",
                e
            )
            return null
        }
    }

    private fun actualizarFechaCaducidad(
        txtFechaCompra: TextView,
        txtTipoEstado: TextView,
        txtTipoAlmacenamiento: TextView,
        txtFechaConsumo: TextView,
        edtIngrediente : TextView? = null

    ) {
        val nombreIngrediente =
            edtIngrediente
                ?.text
                ?.toString()
                ?.trim()
                ?.lowercase()
                .orEmpty()

        val fechaCompra =
            txtFechaCompra.text
                .toString()
                .trim()

        val estado =
            txtTipoEstado.text
                .toString()
                .trim()

        val almacenamiento =
            txtTipoAlmacenamiento.text
                .toString()
                .trim()


        // ==========================================
        // VALIDAR FECHA DE COMPRA
        // ==========================================

        if (fechaCompra.isEmpty()) {
            return
        }


        // ==========================================
        // VALIDAR ESTADO
        // ==========================================

        if (estado.isEmpty()) {
            return
        }


        // ==========================================
        // SELLADO
        // ==========================================

        // Sellado utiliza la fecha que proporciona
        // el usuario. No hacemos cálculo automático.
        if (estado == "Sellado") {
            return
        }


        // ==========================================
        // CATEGORÍA CARNE
        // ==========================================
        // ==========================================
// CALCULAR SEGÚN LA FAMILIA
// ==========================================

        val familia =
            familiaIngredienteSeleccionado
                ?.trim()
                ?.lowercase()

        val fechaCaducidad: String?

        when (familia) {
            "cereales leguminosas",
            "especias",
            "pastas",
            "semillas",
            "industrializados",
            "hierbas aromatica"-> {

                fechaCaducidad =
                    calcularFechaCaducidadNoPerecedero(
                        fechaCompra = fechaCompra,
                        fechaCaducidadActual = txtFechaConsumo.text
                            .toString()
                            .trim()
                    )
            }
            "abarrotes"->{

                fechaCaducidad =
                    calcularFechaCaducidadAbarrotes(
                        fechaCompra = fechaCompra,
                        estado = estado
                    )
            }
            "licores y destilados" -> {
                if (nombreIngrediente == "vino") {

                    fechaCaducidad =
                        calcularFechaCaducidadVino(
                            fechaCompra = fechaCompra,
                            estado = estado,
                            almacenamiento = almacenamiento
                        )

                } else {

                    // Los demás licores son Sellados
                    // y no tienen cálculo automático.
                    return
                }
            }
            "embutidos" -> {
                fechaCaducidad =
                    calcularFechaCaducidadEmbutidos(
                        fechaCompra = fechaCompra,
                        estado = estado,
                        almacenamiento = almacenamiento
                    )
            }


            "lacteos" -> {

                fechaCaducidad =
                    calcularFechaCaducidadLacteos(
                        fechaCompra = fechaCompra,
                        estado = estado,
                        almacenamiento = almacenamiento
                    )
            }

            "carne" -> {

                fechaCaducidad =
                    calcularFechaCaducidadCarne(
                        fechaCompra = fechaCompra,
                        estado = estado,
                        almacenamiento = almacenamiento
                    )
            }

            "fruta",
            "frutas",
            "verdura",
            "verduras" -> {

                fechaCaducidad =
                    calcularFechaCaducidadFrutasVerduras(
                        fechaCompra = fechaCompra,
                        estado = estado,
                        almacenamiento = almacenamiento
                    )
            }

            else -> {

                Log.d(
                    "CADUCIDAD",
                    "No existen reglas para la familia: $familia"
                )

                return
            }
        }

        // ==========================================
        // MOSTRAR RESULTADO
        // ==========================================

        if (fechaCaducidad != null) {

            txtFechaConsumo.text =
                fechaCaducidad
        }
    }

    private fun actualizarEstadosYCargarAlacena(
        alcId: Int,
        clienteId: Int,
        hogId: Int? = null,
        alcCliId: Int? = null
    ) {
        val version = ++versionAlacena
        if (alcId != idAlacenaCocina) recibirIngredientesCocina(alcId, emptyList())
        actualizarEstadosAlacena(alcId) {
            if (version != versionAlacena || alacenaSeleccionada?.ALC_ID != alcId) return@actualizarEstadosAlacena
            cargarIngredientesAlacena(
                alcId = alcId,
                clienteId = clienteId,
                hogId = hogId,
                alcCliId = alcCliId
            )
        }
    }

    private fun actualizarEstadosAlacena(
        alcId: Int,
        onComplete: (() -> Unit)? = null
    ) {

        lifecycleScope.launch {

            try {

                Log.d(
                    "ESTADOS_ALACENA",
                    "Actualizando estados de alacena: $alcId"
                )

                val respuesta =
                    ApiClient.apiService
                        .actualizarEstadosAlacena(alcId)

                if (respuesta.success) {

                    Log.d(
                        "ESTADOS_ALACENA",
                        "Estados actualizados correctamente"
                    )

                    Log.d(
                        "ESTADOS_ALACENA",
                        "Procesados: ${respuesta.procesados}"
                    )

                    Log.d(
                        "ESTADOS_ALACENA",
                        "Actualizados: ${respuesta.actualizados}"
                    )

                    Log.d(
                        "ESTADOS_ALACENA",
                        "Sin cambios: ${respuesta.sin_cambios}"
                    )

                    Log.d(
                        "ESTADOS_ALACENA",
                        "No aplican: ${respuesta.no_aplican}"
                    )

                    onComplete?.invoke()

                } else {

                    Log.e(
                        "ESTADOS_ALACENA",
                        "Error: ${respuesta.message}"
                    )

                    // Aunque la API haya respondido con error,
                    // intentamos cargar la alacena para no dejar
                    // la pantalla vacía.
                    onComplete?.invoke()
                }

            } catch (e: Exception) {

                Log.e(
                    "ESTADOS_ALACENA",
                    "Error conectando con API",
                    e
                )

                // Si falla la conexión también cargamos
                // los datos existentes.
                onComplete?.invoke()
            }
        }
    }
    private fun formatearFechaDialogo(
        fecha: String?
    ): String {

        if (fecha.isNullOrBlank()) {
            return ""
        }

        return try {

            val formatoEntrada =
                SimpleDateFormat(
                    "yyyy-MM-dd",
                    Locale.getDefault()
                )

            val formatoSalida =
                SimpleDateFormat(
                    "dd/MM/yyyy",
                    Locale.getDefault()
                )

            val fechaConvertida =
                formatoEntrada.parse(fecha)

            if (fechaConvertida != null) {
                formatoSalida.format(fechaConvertida)
            } else {
                ""
            }

        } catch (e: Exception) {

            Log.e(
                "ALACENA",
                "Error convirtiendo fecha: $fecha",
                e
            )

            ""
        }
    }

    private fun eliminarIngredienteDeAlacena(
        alcId: Int,
        ingId: Int,
        bottomSheet: BottomSheetDialog
    ) {

        lifecycleScope.launch {
            try {

                // ======================================
                // REGISTRAR SOLICITUD
                // ======================================

                Log.d(
                    "ALACENA_ELIMINAR",
                    """
                ===== ELIMINAR INGREDIENTE =====
                ALC_ID: $alcId
                ING_ID: $ingId
                ================================
                """.trimIndent()
                )

                // ======================================
                // CREAR REQUEST
                // ======================================

                val request = EliminarIngredienteAlacenaRequest(
                    ALC_ID = alcId,
                    ING_ID = ingId
                )

                // ======================================
                // LLAMAR API
                // ======================================

                val response = ApiClient.apiService
                    .eliminarIngredienteAlacena(request)

                // ======================================
                // PROCESAR RESPUESTA
                // ======================================

                if (response.success) {

                    Log.d(
                        "ALACENA_ELIMINAR",
                        "ÉXITO: ${response.message}"
                    )

                    Toast.makeText(
                        this@Menu_principal_free,
                        response.message,
                        Toast.LENGTH_SHORT
                    ).show()

                    bottomSheet.dismiss()

                    // ======================================
                    // RECARGAR ALACENA PERSONAL O DEL HOGAR
                    // ======================================

                    val alacena = alacenaSeleccionada

                    if (alacena != null && alacena.ALC_ID == alcId) {

                        val clienteId = SesionUsuario.obtenerId(
                            this@Menu_principal_free
                        )

                        Log.d(
                            "ALACENA_ELIMINAR",
                            """
                        Recargando alacena:
                        ALC_ID: ${alacena.ALC_ID}
                        CLI_ID: $clienteId
                        ALC_CLI_ID: ${alacena.ALC_CLI_ID}
                        HOG_ID: ${alacena.HOG_ID}
                        """.trimIndent()
                        )

                        actualizarEstadosYCargarAlacena(
                            alcId = alacena.ALC_ID,
                            clienteId = clienteId,
                            hogId = alacena.HOG_ID,
                            alcCliId = alacena.ALC_CLI_ID
                        )

                    } else {

                        Log.e(
                            "ALACENA_ELIMINAR",
                            "No coincide la alacena seleccionada con ALC_ID=$alcId"
                        )

                        Toast.makeText(
                            this@Menu_principal_free,
                            "Ingrediente eliminado, pero no se pudo recargar la alacena.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }

                } else {

                    Log.e(
                        "ALACENA_ELIMINAR",
                        "ERROR: ${response.message}"
                    )

                    Toast.makeText(
                        this@Menu_principal_free,
                        response.message,
                        Toast.LENGTH_SHORT
                    ).show()
                }

            } catch (e: Exception) {

                Log.e(
                    "ALACENA_ELIMINAR",
                    "Error al eliminar ingrediente",
                    e
                )

                Toast.makeText(
                    this@Menu_principal_free,
                    "Error de conexión con el servidor.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun buscarRecetasDelIngrediente(
        ingredienteId: Int,
        nombreIngrediente: String
    ) {

        lifecycleScope.launch {

            try {

                val request =
                    BuscarRecetasPorIngredientesRequest(
                        ingredientes =
                            listOf(ingredienteId)
                    )

                val response =
                    ApiClient.apiService
                        .buscarRecetasPorIngredientes(
                            request
                        )

                if (response.success) {

                    mostrarVentanaRecetas(
                        nombreIngrediente,
                        response.recetas
                    )

                } else {

                    makeText(
                        this@Menu_principal_free,
                        "No se encontraron recetas.",
                        Toast.LENGTH_SHORT
                    ).show()
                }

            } catch (e: Exception) {

                Log.e(
                    "RECETAS_INGREDIENTE",
                    "Error buscando recetas",
                    e
                )

                makeText(
                    this@Menu_principal_free,
                    "Error de conexión.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
    private fun mostrarVentanaRecetas(
        nombreIngrediente: String,
        recetas: List<RecetaconFiltro>
    ) {

        val dialog = BottomSheetDialog(this)

        val view = layoutInflater.inflate(
            R.layout.dialog_recetas_ingrediente,
            null
        )

        val txtTituloRecetasIngrediente =
            view.findViewById<TextView>(
                R.id.txtTituloRecetasIngrediente
            )

        val rvRecetasIngrediente =
            view.findViewById<RecyclerView>(
                R.id.rvRecetasIngrediente
            )

        // -----------------------------------
        // TÍTULO
        // -----------------------------------

        txtTituloRecetasIngrediente.text =
            "RECETAS CON: ${nombreIngrediente.uppercase()}"

        // -----------------------------------
        // CONFIGURAR RECYCLERVIEW
        // -----------------------------------

        rvRecetasIngrediente.layoutManager =
            LinearLayoutManager(
                this,
                LinearLayoutManager.HORIZONTAL,
                false
            )

        // -----------------------------------
        // ADAPTER
        // -----------------------------------

        val adapter = RecetasPorIngredienteAdapter(
            recetas
        ) { receta ->

            abrirDetalleReceta2(receta.REC_ID)
        }

        rvRecetasIngrediente.adapter = adapter

        // -----------------------------------
        // MOSTRAR
        // -----------------------------------

        dialog.setContentView(view)

        dialog.show()
    }
    private fun abrirDetalleReceta2(recetaId: Int) {

        if (recetaId <= 0) {

            makeText(
                this,
                "Receta no válida.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val intent =
            Intent(
                this,
                DetalleRecetaActivity::class.java
            )

        intent.putExtra(
            "REC_ID",
            recetaId
        )

        startActivity(intent)
    }

    private fun eliminarIngredienteUsadoEnReceta(
        ingrediente: IngredienteAlacena,
        bottomSheet: BottomSheetDialog
    ) {

        lifecycleScope.launch {
            try {

                // ==========================================
                // CREAR REQUEST
                // ==========================================

                val request = EliminarIngredienteAlacenaRequest(
                    ALC_ID = ingrediente.ALC_ID,
                    ING_ID = ingrediente.ING_ID
                )

                // ==========================================
                // LOG DE LA SOLICITUD
                // ==========================================

                Log.d(
                    "ALACENA_API",
                    """
                ===== ELIMINAR INGREDIENTE USADO EN RECETA =====
                ALC_ID: ${request.ALC_ID}
                ING_ID: ${request.ING_ID}
                ===============================================
                """.trimIndent()
                )

                // ==========================================
                // LLAMAR API
                // ==========================================

                val response = ApiClient.apiService
                    .eliminarIngredienteAlacena(request)

                // ==========================================
                // PROCESAR RESPUESTA
                // ==========================================

                if (response.success) {

                    Log.d(
                        "ALACENA_API",
                        "Ingrediente eliminado: ${response.message}"
                    )

                    Toast.makeText(
                        this@Menu_principal_free,
                        response.message,
                        Toast.LENGTH_SHORT
                    ).show()

                    // ======================================
                    // CERRAR BOTTOM SHEET
                    // ======================================

                    bottomSheet.dismiss()

                    // ======================================
                    // RECARGAR LA ALACENA SELECCIONADA
                    // PERSONAL O DEL HOGAR
                    // ======================================

                    alacenaSeleccionada?.let { alacena ->

                        Log.d(
                            "ALACENA_API",
                            """
                        Recargando alacena:
                        ALC_ID: ${alacena.ALC_ID}
                        ALC_CLI_ID: ${alacena.ALC_CLI_ID}
                        HOG_ID: ${alacena.HOG_ID}
                        """.trimIndent()
                        )

                        actualizarEstadosYCargarAlacena(
                            alcId = alacena.ALC_ID,
                            clienteId = SesionUsuario.obtenerId(
                                this@Menu_principal_free
                            ),
                            hogId = alacena.HOG_ID,
                            alcCliId = alacena.ALC_CLI_ID
                        )

                    } ?: run {

                        Log.e(
                            "ALACENA_API",
                            "No hay una alacena seleccionada para recargar."
                        )
                    }

                } else {

                    Log.e(
                        "ALACENA_API",
                        "Error al eliminar: ${response.message}"
                    )

                    Toast.makeText(
                        this@Menu_principal_free,
                        response.message,
                        Toast.LENGTH_SHORT
                    ).show()
                }

            } catch (e: Exception) {

                Log.e(
                    "ALACENA_API",
                    "Error al eliminar ingrediente usado en receta",
                    e
                )

                Toast.makeText(
                    this@Menu_principal_free,
                    "Error de conexión con el servidor.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun cerrarDetalleReceta() {
        binding.containerDetalleReceta.visibility =
            View.GONE
        binding.containerDetalleProveedor.visibility =
            View.VISIBLE
        supportFragmentManager.popBackStack()
    }
    /////////////Apartado de notificaciones del usuario///////////////////////////////////////////
    private var pulsoAvisos: Job? = null
    private var saliendoAvisos = false
    private val permisoAvisos = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { concedido -> if (concedido) AvisosFcm.sincronizarToken(this) }

    override fun onPause() {
        pulsoAvisos?.cancel()
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    private fun ofrecerAvisos() {
        if (!resources.getBoolean(R.bool.gm_push_habilitado)) return
        if (SesionUsuario.obtenerId(this) <= 0 || isFinishing || isDestroyed) return
        AvisosFcm.canal(this)
        val permiso = android.Manifest.permission.POST_NOTIFICATIONS
        val prefs = getSharedPreferences("preferencias_avisos", MODE_PRIVATE)
        if (checkSelfPermission(permiso) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
            prefs.getBoolean("consultado", false)) return
        prefs.edit().putBoolean("consultado", true).apply()
        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle(R.string.activar_avisos)
            .setMessage(R.string.permiso_avisos)
            .setPositiveButton(R.string.activar_avisos) { _, _ -> permisoAvisos.launch(permiso) }
            .setNegativeButton(R.string.no_ahora_avisos, null).show()
    }

    private fun abrir_notificaciones_usuarios() {
        binding.panelnotificaciones.visibility = View.VISIBLE
        binding.panelnotificaciones.bringToFront()
        actualizarPanelNotificaciones()
        cargarAvisos()
        ofrecerAvisos()
    }

    private fun cerrarNotificaciones_usuario() {
        binding.panelnotificaciones.visibility = View.GONE
    }

    private fun configurarNotificaciones() {
        val panel = binding.includenotificaiones

        panel.btnRegresar.setOnClickListener { cerrarNotificaciones_usuario() }
        panel.notifReintentar.setOnClickListener { cargarAvisos() }
        panel.actualizarAvisos.setOnClickListener { cargarAvisos() }

        ViewCompat.setOnApplyWindowInsetsListener(binding.panelnotificaciones) { view, insets ->
            val areasSeguras = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.setPadding(areasSeguras.left, areasSeguras.top, areasSeguras.right, areasSeguras.bottom)
            insets
        }

        filtrosNotificaciones.forEach { (filtro, boton) ->
            boton.setOnClickListener {
                filtroNotificaciones = filtro
                actualizarPanelNotificaciones()
            }
        }

        adapterNotificaciones = NotificacionesAdapter(notificacionesVisibles, ::seleccionarAviso).apply {
            stateRestorationPolicy = RecyclerView.Adapter.StateRestorationPolicy.PREVENT_WHEN_EMPTY
        }
        panel.notificacionesDeUsuario.layoutManager = LinearLayoutManager(this)
        panel.notificacionesDeUsuario.adapter = adapterNotificaciones
        val guardado = savedStateRegistry.consumeRestoredStateForKey("panel_notificaciones")
        filtroNotificaciones = guardado?.getString("filtro")?.takeIf { it in filtrosNotificaciones }.orEmpty()
        savedStateRegistry.registerSavedStateProvider("panel_notificaciones") {
            Bundle().apply {
                putString("filtro", filtroNotificaciones)
                putBoolean("abierto", binding.panelnotificaciones.visibility == View.VISIBLE)
            }
        }
        if (guardado?.getBoolean("abierto") == true) abrir_notificaciones_usuarios()
    }

    private var consultaAvisos: Job? = null
    private var resolviendoAviso = false
    private var errorAvisos: String? = null

    private var titularAvisos = 0


    private fun mostrarBandeja(r: mx.com.gourmeet.app.data.models.NotificacionesUsuariosResponse) {
        val ids = r.notificaciones.filter { it.NOT_LEIDA == 0 }.map { it.NOT_ID }.distinct()
        binding.actualizarIndicadoresAvisos(ids)
        val gestor = getSystemService(android.app.NotificationManager::class.java)
        gestor.activeNotifications.filter { it.tag == "sistema" && it.id !in ids }.forEach {
            gestor.cancel(it.tag, it.id)
        }
        val formato = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        val zona = java.time.ZoneId.of("America/Mexico_City")
        presentarNotificaciones(r.notificaciones.map { n ->
            NotificacionVisual(n.NOT_ID, n.NOT_TIPO,
                java.time.LocalDateTime.parse(n.NOT_FECHA, formato).atZone(zona).toInstant().toEpochMilli(),
                n.NOT_LEIDA == 1, if (n.NOT_TIPO == "HOGAR_INVITACION") n.NOT_ESTADO?.lowercase() else null,
                n.CLI_NOMBRE?.takeIf { it.isNotBlank() } ?: n.NOT_TITULO.orEmpty(),
                n.HOG_NOMBRE, n.NOT_MENSAJE.orEmpty(), n.FotoUsuario, n.HOG_USU_ID, n.HOG_ID, n.PUEDE_RESPONDER)
        })
    }

    private fun cargarAvisos() {
        val cliente = SesionUsuario.obtenerId(this)
        if (cliente != titularAvisos) {
            titularAvisos = cliente
            consultaAvisos?.cancel()
            binding.actualizarIndicadoresAvisos(emptyList())
            presentarNotificaciones(emptyList())
        }
        if (consultaAvisos?.isActive == true || resolviendoAviso || saliendoAvisos) return
        errorAvisos = null
        if (cliente <= 0) {
            presentarNotificaciones(emptyList())
            return
        }
        val api = ApiClient.apiService
        if (avisos.isEmpty() && binding.panelnotificaciones.isShown) {
            presentarNotificaciones(emptyList(), cargando = true)
        }
        consultaAvisos = lifecycleScope.launch {
            try {
                val r = AvisosFcm.consultar(api, cliente)
                if (api !== ApiClient.apiService || saliendoAvisos ||
                    cliente != SesionUsuario.obtenerId(this@Menu_principal_free)) return@launch
                mostrarBandeja(r)
                AvisosFcm.sincronizarToken(this@Menu_principal_free)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorAvisos = ApiClient.mensaje(e)
                if (binding.panelnotificaciones.isShown) presentarNotificaciones(emptyList(), error = true)
            }
        }
    }

    private fun seleccionarAviso(fila: NotificacionVisual, aceptar: Boolean?) {
        if (resolviendoAviso || fila !in avisos) return
        if (aceptar == null) {
            if (!fila.leida) operarAviso(fila, null)
            return
        }
        if (!fila.admiteRespuesta) return
        val vista = mx.com.gourmeet.app.databinding.DialogConfirmarInvitacionHogarBinding.inflate(layoutInflater)
        vista.notifFotoDialogo.cargarAvatar(fila.foto, R.drawable.ic_icono_usuario)
        vista.notifRemitenteDialogo.text = fila.remitente
        vista.notifHogarDialogo.text = fila.hogar
        val hogar = fila.hogar?.takeIf { it.isNotBlank() } ?: "indicado en la invitación"
        vista.notifMensajeDialogo.text = if (aceptar) getString(R.string.notif_aceptar_pregunta, fila.remitente, hogar)
            else getString(R.string.notif_rechazar_pregunta, hogar)
        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle(if (aceptar) R.string.notif_unirse else R.string.notif_eliminar_invitacion)
            .setView(vista.root)
            .setNegativeButton(R.string.notif_cancelar, null)
            .setPositiveButton(if (aceptar) R.string.notif_aceptar else R.string.notif_eliminar) { _, _ ->
                operarAviso(fila, aceptar)
            }.show()
    }

    private fun operarAviso(fila: NotificacionVisual, aceptar: Boolean?) {
        val cliente = SesionUsuario.obtenerId(this)
        if (cliente <= 0 || resolviendoAviso || fila !in avisos || (aceptar != null && !fila.admiteRespuesta)) return
        consultaAvisos?.cancel()
        resolviendoAviso = true
        presentarNotificaciones(emptyList(), cargando = true)
        lifecycleScope.launch {
            val api = ApiClient.apiService
            try {
                when (aceptar) {
                    null -> api.marcarNotificacionLeida(MarcarNotificacionLeidaRequest(fila.id, cliente)).run {
                        check(success && NOT_ID == fila.id && NOT_LEIDA == 1)
                    }
                    true -> api.aceptarInvitacionHogar(AceptarInvitacionHogarRequest(fila.id, cliente)).run {
                        check(success && NOT_ID == fila.id && CLI_ID == cliente && HOG_USU_ID == fila.miembroId &&
                            HOG_ID == fila.hogarId && NOT_ESTADO == "ACEPTADA" && HOG_USU_ESTADO == "ACEPTADO")
                    }
                    false -> api.rechazarInvitacionHogar(RechazarInvitacionHogarRequest(fila.id, cliente)).run {
                        check(success && NOT_ID == fila.id && CLI_ID == cliente && HOG_USU_ID == fila.miembroId &&
                            HOG_ID == fila.hogarId && NOT_ESTADO == "RECHAZADA" && HOG_USU_ESTADO == "RECHAZADO")
                    }
                }
                if (cliente != SesionUsuario.obtenerId(this@Menu_principal_free)) return@launch
                if (aceptar == true) {
                    consultarAlacenaInicio()
                    Toast.makeText(this@Menu_principal_free, R.string.notif_aceptada, Toast.LENGTH_SHORT).show()
                } else if (aceptar == false) {
                    Toast.makeText(this@Menu_principal_free, R.string.notif_rechazada, Toast.LENGTH_SHORT).show()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(this@Menu_principal_free, ApiClient.mensaje(e), Toast.LENGTH_LONG).show()
            } finally {
                resolviendoAviso = false
                if (!isDestroyed) cargarAvisos()
            }
        }
    }

    private fun presentarNotificaciones(
        filas: List<NotificacionVisual>,
        cargando: Boolean = false,
        error: Boolean = false
    ) {
        avisos = filas.distinctBy { it.id }.sortedByDescending { it.fechaMillis }
        cargandoNotificaciones = cargando
        errorNotificaciones = error
        actualizarPanelNotificaciones()
    }

    private fun actualizarPanelNotificaciones() {
        val panel = binding.includenotificaiones
        notificacionesVisibles.clear()
        avisos.filterTo(notificacionesVisibles) {
            filtroNotificaciones.isEmpty() || it.categoria == filtroNotificaciones
        }
        adapterNotificaciones.notifyDataSetChanged()

        filtrosNotificaciones.forEach { (filtro, boton) ->
            val seleccionado = filtro == filtroNotificaciones
            boton.isSelected = seleccionado
            boton.backgroundTintList = android.content.res.ColorStateList.valueOf(
                getColor(if (seleccionado) R.color.azulgourmeet else R.color.gm_surface)
            )
            boton.setTextColor(getColor(if (seleccionado) R.color.gm_on_primary else R.color.gm_text_primary))
        }

        val nuevas = avisos.count { !it.leida }
        panel.tituloAvisos.text = getString(R.string.notif_titulo) + if (nuevas == 0) "" else " ($nuevas)"
        panel.actualizarAvisos.isEnabled = !cargandoNotificaciones
        val mostrarLista = !cargandoNotificaciones && !errorNotificaciones && notificacionesVisibles.isNotEmpty()
        panel.notificacionesDeUsuario.visibility = if (mostrarLista) View.VISIBLE else View.GONE
        panel.notifEstadoPanel.visibility = if (mostrarLista) View.GONE else View.VISIBLE
        panel.notifProgreso.visibility = if (cargandoNotificaciones) View.VISIBLE else View.GONE
        panel.notifReintentar.visibility = if (errorNotificaciones) View.VISIBLE else View.GONE
        panel.notifEstadoTexto.setText(
            when {
                cargandoNotificaciones -> R.string.notif_cargando
                errorNotificaciones -> R.string.notif_error
                else -> R.string.notif_vacio
            }
        )
        if (errorNotificaciones) panel.notifEstadoTexto.text = errorAvisos ?: getString(R.string.notif_error)

    }


    private fun confirmarSalida() {
        val azul = getColor(R.color.azulgourmeet)
        val icono = requireNotNull(getDrawable(R.drawable.ic_cerrar_sesion_negativo)).mutate()
        icono.setTint(azul)
        val dialogo = com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setBackground(com.google.android.material.shape.MaterialShapeDrawable().apply {
                fillColor = android.content.res.ColorStateList.valueOf(this@Menu_principal_free.getColor(R.color.gm_surface))
                setCornerSize(24 * resources.displayMetrics.density)
            })
            .setIcon(icono)
            .setTitle(R.string.salir_titulo)
            .setMessage(R.string.salir_mensaje)
            .setNegativeButton(R.string.notif_cancelar, null)
            .setPositiveButton(R.string.salir_accion) { _, _ -> finishAffinity() }
            .show()
        val dp = resources.displayMetrics.density
        val fuente = androidx.core.content.res.ResourcesCompat.getFont(this, R.font.caviardreams)
        dialogo.findViewById<android.widget.TextView>(android.R.id.message)?.typeface = fuente
        dialogo.findViewById<android.widget.TextView>(androidx.appcompat.R.id.alertTitle)?.typeface = fuente
        for (accion in listOf(AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_POSITIVE)) {
            val salir = accion == AlertDialog.BUTTON_POSITIVE
            dialogo.getButton(accion).apply {
                typeface = fuente
                isAllCaps = false
                setTextColor(if (salir) getColor(R.color.gm_on_primary) else azul)
                backgroundTintList = null
                background = android.graphics.drawable.GradientDrawable().apply {
                    cornerRadius = 22 * dp
                    setColor(if (salir) azul else this@Menu_principal_free.getColor(R.color.gm_surface))
                    setStroke(dp.toInt().coerceAtLeast(1), azul)
                }
                setPadding((18 * dp).toInt(), 0, (18 * dp).toInt(), 0)
                (layoutParams as? android.view.ViewGroup.MarginLayoutParams)?.marginStart = (8 * dp).toInt()
            }
        }
    }

    private fun confirmarCerrarSesion() {

        val dialog = AlertDialog.Builder(this)
            .setTitle("Cerrar sesión")
            .setMessage("¿Estás seguro de que deseas cerrar tu sesión en GourMeet?")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Cerrar sesión", null)
            .create()

        dialog.setOnShowListener {

            // Botón CANCELAR: azul con letras blancas
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).apply {
                setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                        context.getColor(R.color.gm_primary)
                    )
                )
                setTextColor(context.getColor(R.color.gm_on_primary))
            }

            // Botón CERRAR SESIÓN: rojo con letras blancas
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).apply {
                setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                        context.getColor(R.color.gm_danger_fill)
                    )
                )
                setTextColor(context.getColor(R.color.gm_on_primary))

                setOnClickListener {

                isEnabled = false
                dialog.setCancelable(false)
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE).isEnabled = false
                saliendoAvisos = true
                pulsoAvisos?.cancel()
                binding.actualizarIndicadoresAvisos(emptyList())
                AvisosFcm.bloquear(this@Menu_principal_free, ApiClient.apiService)
                consultaAvisos?.cancel()
                limpiarCocina()
                avisos = emptyList()
                notificacionesVisibles.clear()
                listaAlacenas.clear()
                alacenaSeleccionada = null
                lifecycleScope.launch {
                    val confirmado = kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                        try {
                            ApiClient.cerrarSesion()
                        } finally {
                            SesionUsuario.cerrarSesion(this@Menu_principal_free)
                            Glide.get(applicationContext).clearMemory()
                        }
                    }
                    if (isDestroyed) return@launch
                    dialog.dismiss()
                    Toast.makeText(this@Menu_principal_free,
                        if (confirmado) "Has cerrado sesión" else "Sesión local cerrada. El servidor no confirmó el cierre.",
                        Toast.LENGTH_LONG).show()
                    startActivity(Intent(this@Menu_principal_free, Login::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    })
                }
                }
            }
        }

        dialog.show()
    }

    // Solo para las vistas integradas en este menú. Las pantallas independientes mantienen sus márgenes.
    internal fun ajustarContenidoFlotante(contenido: ViewGroup, control: View? = null) {
        val paddingInicial = contenido.paddingBottom
        val margenInicial = (control?.layoutParams as? ViewGroup.MarginLayoutParams)?.bottomMargin ?: 0
        contenido.clipToPadding = false

        val ajustar = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            val altoBarra = binding.barraInferior.height
            var espacio = altoBarra + paddingInicial
            if (control != null) {
                val params = control.layoutParams as ViewGroup.MarginLayoutParams
                val margen = altoBarra + margenInicial
                if (params.bottomMargin != margen) {
                    params.bottomMargin = margen
                    control.layoutParams = params
                }
                if (control.visibility != View.GONE) espacio += control.height + margenInicial
            }
            if (contenido.paddingBottom != espacio) {
                contenido.setPadding(contenido.paddingLeft, contenido.paddingTop, contenido.paddingRight, espacio)
            }
        }
        contenido.addOnLayoutChangeListener(ajustar)
        control?.addOnLayoutChangeListener(ajustar)
        contenido.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                binding.barraInferior.addOnLayoutChangeListener(ajustar)
            }

            override fun onViewDetachedFromWindow(v: View) {
                binding.barraInferior.removeOnLayoutChangeListener(ajustar)
            }
        })
        if (contenido.isAttachedToWindow) binding.barraInferior.addOnLayoutChangeListener(ajustar)
    }

    private fun configurarBarraInferior() {
        ajustarContenidoFlotante(binding.rvProveedores)
        ajustarContenidoFlotante(binding.estadoSinHogar)
        val ingredientes = binding.panelAlacena.findViewById<RecyclerView>(R.id.rvMisIngredientes)
        val paramsLista = ingredientes.layoutParams as ViewGroup.MarginLayoutParams
        paramsLista.bottomMargin = 0
        ingredientes.layoutParams = paramsLista
        ajustarContenidoFlotante(ingredientes, binding.panelAlacena.findViewById(R.id.btnAgregarIngrediente))

        // La lista se dibuja detrás de los controles, pero puede desplazarse hasta dejarlos libres.
        val ajustarEspacioInferior = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            val lista = binding.rvPrincipal
            if (lista.visibility == View.VISIBLE && binding.panelBusqueda.visibility == View.VISIBLE) {
                val limite = if (binding.panelingredietes.visibility == View.VISIBLE) {
                    binding.panelingredietes.top
                } else {
                    binding.panelBusqueda.top
                }
                val espacio = (lista.bottom - limite).coerceAtLeast(0)
                if (lista.paddingBottom != espacio) {
                    lista.setPadding(lista.paddingLeft, lista.paddingTop, lista.paddingRight, espacio)
                }
            }
        }
        binding.rvPrincipal.addOnLayoutChangeListener(ajustarEspacioInferior)
        binding.panelBusqueda.addOnLayoutChangeListener(ajustarEspacioInferior)
        binding.panelingredietes.addOnLayoutChangeListener(ajustarEspacioInferior)

        ViewCompat.setOnApplyWindowInsetsListener(binding.barraInferior) { barra, insets ->
            val margen = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val teclado = if (binding.editBusqueda.hasFocus() ||
                binding.panelAlacena.hasFocus() || binding.panelPlaneador.hasFocus()
            ) {
                insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            } else 0
            barra.setPadding(0, 0, 0, maxOf(margen.bottom, teclado))
            val params = barra.layoutParams as ViewGroup.MarginLayoutParams
            if (params.leftMargin != margen.left || params.rightMargin != margen.right) {
                params.leftMargin = margen.left
                params.rightMargin = margen.right
                barra.layoutParams = params
            }
            insets
        }
        binding.btnBuscador.setOnClickListener { navegarSeccion(Seccion.BUSCADOR) }
        binding.btnAlacena.setOnClickListener { navegarSeccion(Seccion.ALACENA) }
        binding.btnPlaneador.setOnClickListener { navegarSeccion(Seccion.PLANEADOR) }

        binding.drawerLayout.addDrawerListener(object : DrawerLayout.SimpleDrawerListener() {
            override fun onDrawerOpened(drawerView: View) {
                actualizarSeleccionBarraInferior()
            }

            override fun onDrawerClosed(drawerView: View) {
                actualizarSeleccionBarraInferior()
            }
        })
        actualizarSeleccionBarraInferior()
    }

    private fun navegarSeccion(destino: Seccion) {
        cerrarMenu()
        cerrarPerfilTelefono()
        if (binding.panelProveedores.visibility == View.VISIBLE) {
            binding.panelProveedores.animate().cancel()
            binding.panelProveedores.visibility = View.GONE
            binding.panelProveedores.translationX = 0f
            if (busquedaProveedorAbierta) cerrarBusquedaProveedor()
        }
        if (destino != seccionActual) {
            seccionActual = destino
            when (destino) {
                Seccion.BUSCADOR -> mostrarSeccionBuscador()
                Seccion.ALACENA -> mostrarSeccionAlacena()
                Seccion.PLANEADOR -> mostrarSeccionPlaneador()
                else -> Unit
            }
        }
        actualizarSeleccionBarraInferior()
    }

    private fun actualizarSeleccionBarraInferior() = with(binding) {
        barraInferior.translationZ = when {
            panelProveedores.visibility == View.VISIBLE -> panelProveedores.z + 1f
            panelAlacena.visibility == View.VISIBLE -> panelAlacena.z + 1f
            panelPlaneador.visibility == View.VISIBLE -> panelPlaneador.z + 1f
            else -> 0f
        }
        val seleccionado = when {
            fondoPerfilTelefono.visibility == View.VISIBLE ||
                drawerLayout.isDrawerOpen(GravityCompat.END) -> btnPerfil
            panelProveedores.visibility == View.VISIBLE -> btnProveedores
            seccionActual == Seccion.ALACENA -> btnAlacena
            seccionActual == Seccion.PLANEADOR -> btnPlaneador
            else -> btnBuscador
        }
        listOf(
            Triple(btnBuscador, iconoNavBuscador, fondoNavBuscador),
            Triple(btnAlacena, iconoNavAlacena, fondoNavAlacena),
            Triple(btnPlaneador, iconoNavPlaneador, fondoNavPlaneador),
            Triple(btnProveedores, iconoNavProveedores, fondoNavProveedores),
            Triple(btnPerfil, iconoNavPerfil, fondoNavPerfil)
        ).forEach { (boton, icono, fondo) ->
            val activo = boton === seleccionado
            boton.isSelected = activo
            val color = if (activo) R.color.gm_primary else R.color.gm_text_primary
            if (icono === iconoNavPerfil && !SesionUsuario.obtenerFoto(this@Menu_principal_free).isNullOrBlank()) {
                icono.clearColorFilter()
            } else {
                icono.setColorFilter(ContextCompat.getColor(icono.context, color))
            }
            val opacidad = if (activo) 1f else 0f
            fondo.animate().cancel()
            if (fondo.isLaidOut) {
                fondo.animate().alpha(opacidad).setDuration(180L).start()
            } else {
                fondo.alpha = opacidad
            }
        }
    }

    private fun abrirPlaneadorDesdeMenu() {

        val cliId = SesionUsuario.obtenerId(this)

        if (cliId <= 0) {
            Toast.makeText(
                this,
                "No se pudo identificar al usuario.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        lifecycleScope.launch {

            try {

                // Consultar el hogar asociado al usuario.
                val respuesta = ApiClient.apiService
                    .obtenerHogarUsuario(cliId)

                if (!respuesta.success) {

                    Toast.makeText(
                        this@Menu_principal_free,
                        respuesta.mensaje,
                        Toast.LENGTH_LONG
                    ).show()

                    return@launch
                }

                // Verificar que tenga un hogar.
                if (!respuesta.tiene_hogar || respuesta.hogar == null) {

                    Toast.makeText(
                        this@Menu_principal_free,
                        "Primero debes crear o unirte a un hogar.",
                        Toast.LENGTH_LONG
                    ).show()

                    return@launch
                }

                val hogar = respuesta.hogar

                // Validar membresía.
                if (hogar.HOG_USU_ID <= 0) {

                    Toast.makeText(
                        this@Menu_principal_free,
                        "No se pudo identificar tu membresía del hogar.",
                        Toast.LENGTH_LONG
                    ).show()

                    return@launch
                }

                // Abrir el planeador existente.
                val intent = Intent(
                    this@Menu_principal_free,
                    PlaneadorSemanalActivity::class.java
                ).apply {

                    putExtra("CLI_ID", cliId)
                    putExtra("HOG_ID", hogar.HOG_ID)
                    putExtra("HOG_USU_ID", hogar.HOG_USU_ID)

                }

                startActivity(intent)

            } catch (e: Exception) {

                Log.e(
                    "MENU_PLANEADOR",
                    "Error al abrir el planeador semanal",
                    e
                )

                Toast.makeText(
                    this@Menu_principal_free,
                    "No se pudo cargar el planeador. Verifica tu conexión.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
    private fun mostrarSeccionPlaneador() {

        binding.rvPrincipal.visibility = View.GONE
        binding.panelingredietes.visibility = View.GONE
        binding.panelBusqueda.visibility = View.GONE
        binding.panelAlacena.visibility = View.GONE

        binding.panelPlaneador.visibility = View.VISIBLE
        binding.panelPlaneador.bringToFront()

        val cliId = SesionUsuario.obtenerId(this)

        if (cliId <= 0) {
            Toast.makeText(
                this,
                "No se pudo identificar al usuario.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        lifecycleScope.launch {
            try {

                val response = ApiClient.apiService
                    .obtenerHogarUsuario(cliId)

                if (!response.success) {
                    Toast.makeText(
                        this@Menu_principal_free,
                        response.mensaje,
                        Toast.LENGTH_LONG
                    ).show()
                    return@launch
                }

                // El usuario todavía no tiene hogar.
                if (!response.tiene_hogar || response.hogar == null) {
                    mostrarEstadoSinHogar()
                    return@launch
                }

                // El usuario sí tiene hogar.
                val hogar = response.hogar

                if (hogar.HOG_USU_ID <= 0) {
                    Toast.makeText(
                        this@Menu_principal_free,
                        "No se pudo identificar tu membresía del hogar.",
                        Toast.LENGTH_LONG
                    ).show()
                    return@launch
                }

                mostrarPlaneador(
                    cliId = cliId,
                    hogId = hogar.HOG_ID,
                    hogUsuId = hogar.HOG_USU_ID
                )

            } catch (e: Exception) {

                Log.e(
                    "MENU_PLANEADOR",
                    "Error al consultar el hogar",
                    e
                )

                Toast.makeText(
                    this@Menu_principal_free,
                    "Error al abrir el planeador: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
    private fun mostrarEstadoSinHogar() {

        // Ocultar el contenedor del fragmento.
        binding.contenedorFragmentoPlaneador.visibility = View.GONE

        // Si había un fragmento anterior, lo retiramos.
        val fragment = supportFragmentManager
            .findFragmentByTag("PLANEADOR_SEMANAL")

        if (fragment != null) {
            supportFragmentManager.beginTransaction()
                .remove(fragment)
                .commit()
        }

        // Mostrar imagen y botón.
        binding.estadoSinHogar.visibility = View.VISIBLE

        binding.btnCrearHogar.setOnClickListener {

            regresarDeCrearHogar = true

            val intent = Intent(
                this@Menu_principal_free,
                MiHogarActivity::class.java
            )

            startActivity(intent)
        }
    }
    private fun mostrarPlaneador(
        cliId: Int,
        hogId: Int,
        hogUsuId: Int
    ) {

        // Ocultar el estado sin hogar.
        binding.estadoSinHogar.visibility = View.GONE

        // Mostrar el contenedor del fragmento.
        binding.contenedorFragmentoPlaneador.visibility = View.VISIBLE

        val fragment = supportFragmentManager
            .findFragmentByTag("PLANEADOR_SEMANAL")

        if (fragment == null) {

            supportFragmentManager.beginTransaction()
                .replace(
                    R.id.contenedorFragmentoPlaneador,
                    PlaneadorSemanalFragment.newInstance(
                        cliId = cliId,
                        hogId = hogId,
                        hogUsuId = hogUsuId
                    ),
                    "PLANEADOR_SEMANAL"
                )
                .commit()

        }
    }
    private fun limpiarResultadosAlCambiarModo() {

        // Invalidar respuestas anteriores
        versionAutocomplete++
        versionResultados++

        // Cancelar consultas pendientes
        autocompleteJob?.cancel()
        autocompleteJob = null

        resultadosJob?.cancel()
        resultadosJob = null

        // Limpiar resultados principales
        adapterResultados.actualizar(emptyList())

        // Limpiar autocompletado
        adapter.updateData(emptyList())

        // Desvincular el adaptador anterior
        binding.rvResultados.adapter = null

        // Ocultar panel de resultados
        binding.rvResultados.visibility = View.GONE
        binding.panelingredietes.visibility = View.GONE

        // Mantener el contenido seleccionado del usuario
    }




}

internal fun ActivityMenuPrincipalFreeBinding.actualizarIndicadoresAvisos(ids: List<Int>) {
    val binding = this
    with(root.context) {
        binding.contadorPerfil.text = cantidadAvisos(ids)
        binding.contadorPerfil.visibility = if (ids.isEmpty()) View.GONE else View.VISIBLE
        binding.btnPerfil.contentDescription = if (ids.isEmpty()) getString(R.string.nav_perfil)
            else getString(R.string.perfil_avisos, ids.size)
        val opcion = binding.navigationView.menu.findItem(R.id.menu_notificaciones) ?: return
        val titulo = getString(R.string.notif_titulo)
        if (ids.isEmpty()) {
            if (opcion.title is android.text.Spanned) opcion.title = titulo
            opcion.contentDescription = titulo
        } else if (opcion.title !is android.text.Spanned) {
            val punto = requireNotNull(getDrawable(R.drawable.bg_contador_perfil)).mutate()
            val lado = (9 * resources.displayMetrics.density).toInt()
            punto.setBounds(0, 0, lado, lado)
            opcion.title = android.text.SpannableString("$titulo \uFFFC").apply {
                setSpan(android.text.style.ImageSpan(punto, android.text.style.DynamicDrawableSpan.ALIGN_CENTER),
                    length - 1, length, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            opcion.contentDescription = getString(R.string.notif_sin_leer_menu)
        }
    }
}