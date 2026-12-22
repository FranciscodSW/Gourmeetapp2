package mx.com.gourmeet.app

import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.wifi.WifiManager
import android.os.Bundle
import android.util.Log
import android.util.Patterns
import android.view.*
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.LinearSnapHelper
import androidx.recyclerview.widget.RecyclerView
import mx.com.gourmeet.app.data.api.ApiClient
import mx.com.gourmeet.app.data.models.*
import mx.com.gourmeet.app.databinding.ActivityRegistroBinding
import com.facebook.CallbackManager
import com.facebook.FacebookCallback
import com.facebook.FacebookException
import com.facebook.FacebookSdk
import com.facebook.GraphRequest
import com.facebook.appevents.AppEventsLogger
import com.facebook.login.LoginManager
import com.facebook.login.LoginResult
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Collections.addAll
import kotlin.collections.emptyList

class Registro : AppCompatActivity() {
    private val tradicional by lazy {
        androidx.lifecycle.ViewModelProvider(this)[RegistroTradicional::class.java]
    }
    private var agradecimiento: Dialog? = null
    lateinit var btnEdad: MaterialButton
    lateinit var callbackManager: CallbackManager
    private enum class EstadoContenedor {
        EXPANDIDO,      // Altura máxima
        MINIMIZADO,     // Altura mínima (solo se ve la barra)
        CERRADO         // Completamente oculto
    }
    data class NivelCocina(
        val id: Int,
        val nombre: String,
        val descripcion: String,
        val imagen: Int
    )
    var edadSeleccionada = 0
    var nivelSeleccionado: Int = 0
    var avatarSeleccionado = "avatar1.png"
    var latitudSeleccionada = 0.0
    var longitudSeleccionada = 0.0
    var nombreSeleccionado = ""
    var correoSeleccionado = ""
    var passSeleccionado = ""
    var facebookIdSeleccionado: String = ""
    var googleIdSeleccionado: String = ""
    private var etapaRegistro = 1
    private var correoVerificado = false
    private var correoVerificadoPara = ""
    private var verificacionEnCurso: kotlinx.coroutines.Job? = null
    var restriccionesSeleccionadas = mutableListOf<Restriccion>()
    private var estadoActual = EstadoContenedor.CERRADO
    private var alturaExpandida = 0
    private var alturaMinimizada = 0
    private var lastY = 0f
    private var contenedorExpandido = false

    private val MAP_REQUEST = 100
    private val ALTURA_BARRA = 80
    private var ubicacionSeleccionada: String = ""

    lateinit var googleSignInClient: GoogleSignInClient
    val RC_SIGN_IN = 1001
    private val TAG = "RegistroDebug"
    private var avatar: String = ""
    private val mapaLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            result.data?.let { data ->
                if (!data.hasExtra("lat") || !data.hasExtra("lng")) return@let
                val lat = data.getDoubleExtra("lat", Double.NaN)
                val lng = data.getDoubleExtra("lng", Double.NaN)
                if (lat !in -90.0..90.0 || lng !in -180.0..180.0) return@let
                latitudSeleccionada = lat
                longitudSeleccionada = lng
                val direccion = data.getStringExtra("direccion").orEmpty().ifBlank { "$lat, $lng" }
                // Actualizar el texto del botón con la ubicación seleccionada
                binding.btneditUbicacion.text = direccion
                ubicacionSeleccionada = direccion
                // Mostrar un toast de confirmación
                Toast.makeText(this, "Ubicación seleccionada", Toast.LENGTH_SHORT).show()
            }
        }
    }
    private lateinit var binding: ActivityRegistroBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FacebookSdk.sdkInitialize(applicationContext)
        AppEventsLogger.activateApp(application)
        enableEdgeToEdge()

        callbackManager = CallbackManager.Factory.create()
        LoginManager.getInstance().registerCallback(callbackManager,
            object : FacebookCallback<LoginResult> {
                override fun onSuccess(result: LoginResult) {
                    val request = GraphRequest.newMeRequest(
                        result.accessToken
                    ) { obj, _ ->
                        val json = obj ?: return@newMeRequest
                        val facebookId = json.optString("id", "")
                        val nombre = json.optString("name", "")
                        val correo = json.optString("email", "")
                        val avatar = "https://graph.facebook.com/$facebookId/picture?type=large"



                        // 🔥 MISMA VALIDACIÓN QUE GOOGLE
                        lifecycleScope.launch {
                            try {
                                val requestApi = VerificarUsuario(nombre, correo)
                                val response = ApiClient.apiService.verificarUsuario(requestApi)
                                if (response.correoExiste) {
                                    mostrarError("Este correo ya está registrado, inicia sesión")
                                    return@launch
                                }
                                // 🔥 MISMAS VARIABLES
                                nombreSeleccionado = nombre
                                correoSeleccionado = correo
                                avatarSeleccionado = avatar
                                facebookIdSeleccionado = facebookId

                                // 🔥 MISMO FLUJO
                                mostrarPersonalizar(nombreSeleccionado, correoSeleccionado)

                            } catch (e: Exception) {
                                mostrarError("Error al conectar con el servidor")
                            }
                        }
                    }

                    val parameters = Bundle()
                    parameters.putString("fields", "id,name,email")
                    request.parameters = parameters
                    request.executeAsync()
                }
                override fun onCancel() {
                    mostrarError("Inicio cancelado")
                }
                override fun onError(error: FacebookException) {
                    mostrarError("Error Facebook")
                }
            })
        binding = ActivityRegistroBinding.inflate(layoutInflater)
        setContentView(binding.root)
        btnEdad = binding.btneditSeleccionEdad
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or
                WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        binding.btnReenviarcodigo.setOnClickListener {

            if (etapaRegistro != 2 || verificacionEnCurso?.isActive == true) {
                return@setOnClickListener
            }

            val correo = binding.editCorreo.text.toString().trim()

            if (!validarCorreo(correo)) {
                return@setOnClickListener
            }

            enviarCodigoVerificacion(correo)
        }
        binding.btneditUbicacion.setOnClickListener {
            if (binding.contenedorInferior.visibility == View.VISIBLE) {
                ocultarContenedorInferior()
                limpiarContenedorInferior()
            }
            val intent = Intent(this, MapaSeleccionActivity::class.java)
            if (ubicacionSeleccionada.isNotBlank()) {
                intent.putExtra("lat", latitudSeleccionada)
                    .putExtra("lng", longitudSeleccionada)
                    .putExtra("direccion", ubicacionSeleccionada)
            }
            mapaLauncher.launch(intent)
        }
        setupContenedor()

        binding.btnSeleccionAvatar.setOnClickListener {
            mostrarSelectorAvatarEnContenedor()
            setupBarraArrastre()
        }

        binding.btneditSeleccionEdad.setOnClickListener {
            mostrarSelectorEdad()
            setupBarraArrastre()
        }


        binding.btnFin.setOnClickListener {

            when {
                googleIdSeleccionado.isNotEmpty() -> {
                    Log.d("DEBUG", "Entró a registrarUsuarioGoogle()")
                    registrarUsuarioGoogle()
                }

                facebookIdSeleccionado.isNotEmpty() -> {
                    Log.d("DEBUG", "Entró a registrarUsuarioFacebook()")
                    //registrarUsuarioFacebook()
                }

                else -> {
                    registrarUsuario()
                    return@setOnClickListener
                }
            }

            mostrarPantallaFinal()
        }
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestId()
            .build()

        googleSignInClient = GoogleSignIn.getClient(this, gso)
        binding.btnGoogle.setOnClickListener {
            googleSignInClient.signOut().addOnCompleteListener {
                val signInIntent = googleSignInClient.signInIntent
                startActivityForResult(signInIntent, RC_SIGN_IN)
            }
        }

        setupValidaciones()
        restaurarRegistroTradicional()
    }
    fun obtenerDatosGoogle() {
        val signInIntent = googleSignInClient.signInIntent
        startActivityForResult(signInIntent, RC_SIGN_IN)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        callbackManager.onActivityResult(requestCode, resultCode, data)

        if (requestCode == RC_SIGN_IN) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(data)

            try {
                val account = task.getResult(ApiException::class.java)
                val nombre = account.displayName ?: ""
                val correo = account.email ?: ""
                val avatar = account.photoUrl?.toString() ?: ""
                val googleId = account.id ?: ""



                // 🔥 VALIDACIÓN ANTES DE AVANZAR
                lifecycleScope.launch {
                    try {
                        val request = VerificarUsuario(nombre, correo)
                        val response = ApiClient.apiService.verificarUsuario(request)
                        if (response.correoExiste) {
                            mostrarError("Este correo ya está registrado, inicia sesión")
                            return@launch
                        }
                        // ✅ SI TODO BIEN → GUARDAS Y AVANZAS
                        nombreSeleccionado = nombre
                        correoSeleccionado = correo
                        avatarSeleccionado = avatar
                        googleIdSeleccionado = googleId

                        mostrarPersonalizar(nombreSeleccionado, correoSeleccionado)

                    } catch (e: Exception) {
                        mostrarError("Error al conectar con el servidor")
                    }
                }

            } catch (e: ApiException) {

                Toast.makeText(this, "Error: ${e.statusCode}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    fun mostrarPersonalizar(nombre:String, correo:String){
        Log.d("mostrarPersonalizar", "mostrarPersonalizar")
        val editNombre = findViewById<TextInputEditText>(R.id.editNombre)
        val editCorreo = findViewById<TextInputEditText>(R.id.editCorreo)
        val layoutRegistro = findViewById<LinearLayout>(R.id.layoutRegistro)
        val layoutPersonalizar = findViewById<LinearLayout>(R.id.layoutPersonalizar)
        layoutRegistro.visibility = View.GONE
        layoutPersonalizar.visibility = View.VISIBLE
        editNombre.setText(nombre)
        editCorreo.setText(correo)
    }
    private fun mostrarPantallaFinal() {
        if (isFinishing || isDestroyed || agradecimiento?.isShowing == true) return
        val dialog = Dialog(this)
        agradecimiento = dialog
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_registro_exitoso)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.setCancelable(false)
        dialog.findViewById<Button>(R.id.btnContinuar).setOnClickListener {
            dialog.dismiss()
            val destino = if (tradicional.estado.value == RegistroTradicional.Estado.COMPLETADO) {
                Trancicion_de_carga_para_menu_free::class.java
            } else Menu_principal_free::class.java
            startActivity(Intent(this, destino))
            finish()
        }
        dialog.show()
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
    }

    override fun onDestroy() {
        agradecimiento?.dismiss()
        super.onDestroy()
    }
    private fun setupContenedor() {
        // Convertir dp a píxeles
        alturaMinimizada = (ALTURA_BARRA * resources.displayMetrics.density).toInt()
        binding.main.addOnLayoutChangeListener { vista, _, _, _, _, _, _, _, _ ->
            val disponible = vista.height - vista.paddingTop - vista.paddingBottom
            val nuevaAltura = (disponible * 0.9f).toInt().coerceAtLeast(alturaMinimizada)
            if (nuevaAltura == alturaExpandida) return@addOnLayoutChangeListener
            alturaExpandida = nuevaAltura
            if (contenedorExpandido && binding.contenedorInferior.height != alturaExpandida) {
                actualizarAlturaContenedor(alturaExpandida)
            }
        }
        // Estado inicial: minimizado
        estadoActual = EstadoContenedor.MINIMIZADO
        actualizarAlturaContenedor(alturaMinimizada)
        actualizarTextoBarra()
        binding.barraArrastre.setOnClickListener {
            toggleContenedor()
        }
        binding.barraArrastre.setOnLongClickListener {
            ocultarContenedorInferior()
            true
        }
    }
    private fun actualizarAlturaContenedor(altura: Int) {
        val params = binding.contenedorInferior.layoutParams
        params.height = altura
        binding.contenedorInferior.layoutParams = params
    }
    private fun setupBarraArrastre() {

        binding.barraArrastre.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    lastY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val deltaY = event.rawY - lastY
                    val newHeight = (binding.contenedorInferior.height - deltaY).toInt()

                    if (newHeight in alturaMinimizada..alturaExpandida) {
                        val params = binding.contenedorInferior.layoutParams
                        params.height = newHeight
                        binding.contenedorInferior.layoutParams = params
                    }
                    lastY = event.rawY
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val alturaActual = binding.contenedorInferior.height
                    contenedorExpandido = alturaActual > (alturaMinimizada + alturaExpandida) / 2
                    actualizarTextoBarra()
                    true
                }
                else -> false
            }
        }
    }
    private fun toggleContenedor() {
        contenedorExpandido = !contenedorExpandido
        val params = binding.contenedorInferior.layoutParams
        params.height = if (contenedorExpandido) alturaExpandida else alturaMinimizada
        binding.contenedorInferior.layoutParams = params
        // Animar el cambio
        binding.contenedorInferior.animate()
            .setDuration(300)
            .start()
        actualizarTextoBarra()
    }
    private fun actualizarTextoBarra() {
        binding.tvExpandirContraer.text = if (contenedorExpandido) {
            "Desliza para contraer"
        } else {
            "Desliza para expandir"
        }
    }
    private fun setupValidaciones() {

        binding.btnRegistrar.setOnClickListener {
            if (verificacionEnCurso?.isActive == true) return@setOnClickListener

            val nombre = binding.editNombre.text
                .toString()
                .trim()

            val correo = binding.editCorreo.text
                .toString()
                .trim()


            when (etapaRegistro) {

                // ==========================================
                // ETAPA 1
                // ENVIAR CÓDIGO
                // ==========================================
                1 -> {

                    if (!validarNombre(nombre)) {
                        return@setOnClickListener
                    }

                    if (!validarCorreo(correo)) {
                        return@setOnClickListener
                    }


                    // Primero comprobamos que el correo
                    // y nombre no estén registrados
                    verificacionEnCurso = lifecycleScope.launch {

                        try {

                            val request =
                                VerificarUsuario(
                                    nombre,
                                    correo
                                )

                            val response =
                                apiTradicional
                                    .verificarUsuario(request)


                            if (response.correoExiste) {

                                mostrarError(
                                    "El correo ya está registrado"
                                )

                                return@launch
                            }


                            if (response.nombreExiste) {

                                mostrarError(
                                    "El nombre de usuario ya está ocupado"
                                )

                                return@launch
                            }


                            // ==================================
                            // TODO CORRECTO
                            // ENVIAMOS CÓDIGO
                            // ==================================

                            if (binding.editCorreo.text.toString().trim() != correo ||
                                binding.editNombre.text.toString().trim() != nombre) return@launch
                            nombreSeleccionado = nombre
                            correoSeleccionado = correo

                            enviarCodigoVerificacion(correo)

                        } catch (e: Exception) {



                            mostrarError(
                                "Error al conectar con el servidor"
                            )
                        }
                    }
                }


                // ==========================================
                // ETAPA 2
                // VERIFICAR CÓDIGO
                // ==========================================
                2 -> {

                    if (correo != correoVerificadoPara) {
                        mostrarError("Solicita un código para el correo actual.")
                        return@setOnClickListener
                    }
                    val codigo = binding.verificacion.text
                        .toString()
                        .trim()


                    if (codigo.length != 6) {

                        mostrarError(
                            "Introduce el código de 6 dígitos"
                        )

                        return@setOnClickListener
                    }


                    verificarCodigoCorreo(
                        correo,
                        codigo
                    )
                }


                // ==========================================
                // ETAPA 3
                // CREAR CUENTA
                // ==========================================
                3 -> {

                    val pass =
                        binding.editPassword.text
                            .toString()

                    val confirmPass =
                        binding.editConfirmPassword.text
                            .toString()


                    // Seguridad adicional
                    if (!correoVerificado) {

                        mostrarError(
                            "Primero debes verificar tu correo"
                        )

                        return@setOnClickListener
                    }


                    if (correo != correoVerificadoPara) {

                        correoVerificado = false

                        mostrarError(
                            "El correo cambió. Debes verificarlo nuevamente"
                        )

                        return@setOnClickListener
                    }


                    if (!validarPassword(pass)) {
                        return@setOnClickListener
                    }


                    if (pass != confirmPass) {

                        mostrarError(
                            "Las contraseñas no coinciden"
                        )

                        return@setOnClickListener
                    }


                    if (!validarNombre(nombre)) return@setOnClickListener
                    nombreSeleccionado = nombre
                    correoSeleccionado = correo
                    passSeleccionado = pass


                    // ==================================
                    // CREAR CUENTA
                    // ==================================

                    tradicional.personalizando = true
                    mostrarExito()
                }
            }
        }
    }
    private fun enviarCodigoVerificacion(correo: String) {

        verificacionEnCurso = lifecycleScope.launch {

            try {

                val request =
                    EnviarCodigoVerificacionRequest(
                        correo = correo
                    )





                val response =
                    apiTradicional
                        .enviarCodigoVerificacion(
                            request
                        )





                if (binding.editCorreo.text.toString().trim() != correo) return@launch
                if (response.success) {

                    Toast.makeText(
                        this@Registro,
                        "Código enviado a tu correo",
                        Toast.LENGTH_LONG
                    ).show()


                    // ==================================
                    // CAMBIAR A ETAPA 2
                    // ==================================

                    etapaRegistro = 2


                    // Mostrar código
                    binding.layoutVerificacion.visibility =
                        View.VISIBLE


                    // Cambiar botón
                    binding.btnRegistrar.text =
                        "Verificar código"
                    binding.btnReenviarcodigo.visibility=
                        View.VISIBLE


                    // Limpiar error
                    binding.txtError.visibility =
                        View.GONE


                    // Guardamos el correo
                    correoVerificadoPara = correo


                } else {

                    mostrarError(
                        response.mensaje
                    )
                }


            } catch (e: Exception) {



                mostrarError(
                    "Error al conectar con el servidor"
                )
            }
        }
    }
    private fun verificarCodigoCorreo(
        correo: String,
        codigo: String
    ) {

        verificacionEnCurso = lifecycleScope.launch {

            try {

                val request =
                    VerificarCodigoCorreoRequest(
                        correo = correo,
                        codigo = codigo
                    )





                val response =
                    apiTradicional
                        .verificarCodigoCorreo(
                            request
                        )


                if (binding.editCorreo.text.toString().trim() != correo) return@launch
                if (response.success) {

                    // ==================================
                    // CÓDIGO CORRECTO
                    // ==================================

                    correoVerificado = true
                    correoVerificadoPara = correo


                    Toast.makeText(
                        this@Registro,
                        "Correo verificado correctamente",
                        Toast.LENGTH_LONG
                    ).show()


                    // ==================================
                    // MOSTRAR CONTRASEÑAS
                    // ==================================

                    binding.layoutVerificacion.visibility = View.GONE
                    binding.layoutPassword.visibility =
                        View.VISIBLE

                    binding.layoutConfirmPassword.visibility =
                        View.VISIBLE
                    binding.btnReenviarcodigo.visibility =
                        View.GONE

                    // ==================================
                    // CAMBIAR BOTÓN
                    // ==================================

                    etapaRegistro = 3

                    binding.btnRegistrar.text =
                        "Crear cuenta"


                    binding.txtError.visibility =
                        View.GONE


                    // Ya no necesitamos modificar
                    // el correo durante este proceso
                    binding.editCorreo.isEnabled = false


                } else {

                    // ==================================
                    // CÓDIGO INCORRECTO
                    // ==================================

                    correoVerificado = false

                    mostrarError(
                        response.mensaje
                    )
                }


            } catch (e: Exception) {



                mostrarError(
                    "Error al conectar con el servidor"
                )
            }
        }
    }

    private fun registrarUsuarioGoogle() {

        binding.txtError.visibility = View.GONE

        CoroutineScope(Dispatchers.IO).launch {

            try {

                val request = RegistroGoogle(
                    correo = correoSeleccionado,
                    nombre = nombreSeleccionado,
                    google_id = googleIdSeleccionado,
                    avatar = avatarSeleccionado,
                    edad = edadSeleccionada,
                    nivel = nivelSeleccionado,
                    latitud = latitudSeleccionada,
                    longitud = longitudSeleccionada
                )

                val response =
                    ApiClient.apiService.registroGoogle(request)

                withContext(Dispatchers.Main) {

                    if (response.success && response.usuario != null) {

                        val usuario = response.usuario

                        //------------------------------------------------
                        // Guardar sesión
                        //------------------------------------------------

                        val shared =
                            getSharedPreferences("user", MODE_PRIVATE)

                        shared.edit()
                            .putInt("id", usuario.id)
                            .putString("nombre", usuario.nombre)
                            .putString("correo", usuario.correo)
                            .putString("foto", usuario.foto)
                            .putString("origen", usuario.origen)
                            .apply()

                        mostrarExito()

                    } else {

                        mostrarError(response.message)

                    }

                }

            } catch (e: Exception) {

                e.printStackTrace()

                withContext(Dispatchers.Main) {

                    mostrarError("Error de conexión")

                }

            }

        }

    }
    private fun datosRegistro() = UsuarioRegistro(
        nombre = nombreSeleccionado,
        correo = correoSeleccionado,
        password = passSeleccionado,
        cliPrimerIp = obtenerIP(),
        origen = "APP_GOURMEET",
        edad = edadSeleccionada,
        nivel = nivelSeleccionado.coerceAtLeast(1),
        avatar = avatarSeleccionado,
        latitud = latitudSeleccionada,
        longitud = longitudSeleccionada,
        restricciones = restriccionesSeleccionadas.map { it.id }
    )

    private fun registrarUsuario() {
        if (!correoVerificado || correoSeleccionado != correoVerificadoPara ||
            correoSeleccionado.isBlank() || passSeleccionado.isEmpty()) {
            mostrarError("Verifica tu correo y completa los datos de acceso.")
            return
        }
        tradicional.enviar(applicationContext, datosRegistro())
    }

    override fun onSaveInstanceState(outState: Bundle) {
        if (googleIdSeleccionado.isEmpty() && facebookIdSeleccionado.isEmpty()) {
            tradicional.etapa = etapaRegistro
            tradicional.correoVerificadoPara = correoVerificadoPara
            tradicional.direccion = ubicacionSeleccionada
            if (tradicional.personalizando && tradicional.estado.value in listOf(
                    RegistroTradicional.Estado.EDICION, RegistroTradicional.Estado.NO_CONFIRMADO
                )) {
                tradicional.borrador = datosRegistro()
            }
        }
        super.onSaveInstanceState(outState)
    }

    private fun restaurarRegistroTradicional() {
        etapaRegistro = tradicional.etapa
        correoVerificadoPara = tradicional.correoVerificadoPara
        correoVerificado = etapaRegistro == 3 && correoVerificadoPara.isNotBlank()
        if (etapaRegistro == 2) {
            binding.layoutVerificacion.visibility = View.VISIBLE
            binding.btnReenviarcodigo.visibility = View.VISIBLE
            binding.btnRegistrar.text = "Verificar código"
        } else if (correoVerificado) {
            binding.editCorreo.isEnabled = false
            binding.layoutPassword.visibility = View.VISIBLE
            binding.layoutConfirmPassword.visibility = View.VISIBLE
            binding.btnRegistrar.text = "Crear cuenta"
        }
        tradicional.borrador?.let { datos ->
            nombreSeleccionado = datos.nombre
            correoSeleccionado = datos.correo
            passSeleccionado = datos.password
            edadSeleccionada = datos.edad
            nivelSeleccionado = datos.nivel
            avatarSeleccionado = datos.avatar
            latitudSeleccionada = datos.latitud
            longitudSeleccionada = datos.longitud
            ubicacionSeleccionada = tradicional.direccion
            if (edadSeleccionada > 0) btnEdad.text = "$edadSeleccionada años"
            if (ubicacionSeleccionada.isNotBlank()) binding.btneditUbicacion.text = ubicacionSeleccionada
            val icono = recursoAvatar(datos.avatar) ?: 0
            if (icono != 0) {
                binding.btnSeleccionAvatar.iconTint = null
                binding.btnSeleccionAvatar.setIconResource(icono)
                binding.btnSeleccionAvatar.text = "Avatar seleccionado"
            }
        }
        if (tradicional.personalizando) mostrarExito()
        tradicional.estado.observe(this) { estado ->
            val ocupado = estado == RegistroTradicional.Estado.ENVIANDO ||
                estado == RegistroTradicional.Estado.COMPLETADO
            val soloLogin = estado == RegistroTradicional.Estado.LOGIN_PENDIENTE
            binding.btnFin.isEnabled = !ocupado
            binding.btnFin.text = when {
                soloLogin -> "Comprobar acceso"
                ocupado -> "Procesando…"
                else -> "Confirmar"
            }
            binding.btnSeleccionAvatar.isEnabled = !ocupado && !soloLogin
            binding.btneditSeleccionEdad.isEnabled = !ocupado && !soloLogin
            binding.btneditUbicacion.isEnabled = !ocupado && !soloLogin
            binding.errorPersonalizar.visibility = View.GONE
            when (estado) {
                RegistroTradicional.Estado.NO_CONFIRMADO,
                RegistroTradicional.Estado.LOGIN_PENDIENTE -> mostrarError(tradicional.aviso)
                RegistroTradicional.Estado.RECUPERADO -> {
                    passSeleccionado = ""
                    startActivity(Intent(this, Trancicion_de_carga_para_menu_free::class.java))
                    finish()
                }
                RegistroTradicional.Estado.COMPLETADO -> {
                    passSeleccionado = ""
                    binding.editPassword.text?.clear()
                    binding.editConfirmPassword.text?.clear()
                    mostrarPantallaFinal()
                }
                else -> Unit
            }
        }
    }
    // =========================
    // ✅ VALIDAR NOMBRE
    // =========================
    private fun validarNombre(nombre: String): Boolean {

        if (nombre.isEmpty()) {
            mostrarError("Ingresa tu nombre")
            return false
        }
        val regex = Regex("^[A-ZÁÉÍÓÚÑ][a-záéíóúñA-ZÁÉÍÓÚÑ ]*$")

        if (!regex.matches(nombre)) {
            mostrarError("Nombre inválido. Solo letras y debe iniciar con mayúscula")
            return false
        }
        return true
    }
    // =========================
    // ✅ VALIDAR CORREO
    // =========================
    private fun validarCorreo(correo: String): Boolean {

        if (correo.isEmpty()) {
            mostrarError("Ingresa tu correo")
            return false
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            mostrarError("Correo inválido")
            return false
        }

        return true
    }
    // =========================
    // ✅ VALIDAR PASSWORD
    // =========================
    private fun validarPassword(pass: String): Boolean {

        // El PHP de acceso recorta estos espacios, mientras que el de alta los conserva.
        if (pass != pass.trim()) {
            mostrarError("Evita espacios al inicio o al final de la contraseña")
            return false
        }
        if (pass.length < 8) {
            mostrarError("La contraseña debe tener mínimo 8 caracteres")
            return false
        }

        val regexMayuscula = Regex(".*[A-Z].*")

        if (!regexMayuscula.matches(pass)) {
            mostrarError("La contraseña debe contener al menos una mayúscula")
            return false
        }

        return true
    }
    // =========================
    // ✅ MENSAJES
    // =========================
    private fun mostrarError(msg: String) {
        val error = if (binding.layoutPersonalizar.visibility == View.VISIBLE)
            binding.errorPersonalizar else binding.txtError
        error.apply {
            text = msg
            visibility = View.VISIBLE
            alpha = 0f
            animate().alpha(1f).setDuration(250).start()
        }
    }
    private fun mostrarExito() {
        binding.layoutRegistro.visibility = View.GONE
        binding.layoutPersonalizar.visibility = View.VISIBLE
        binding.scrollPersonalizar.scrollTo(0, 0)
    }
    private fun obtenerIP(): String {
        return try {
            val wifiManager = applicationContext.getSystemService(WIFI_SERVICE) as WifiManager
            val ipInt = wifiManager.connectionInfo.ipAddress

            String.format(
                "%d.%d.%d.%d",
                ipInt and 0xff,
                ipInt shr 8 and 0xff,
                ipInt shr 16 and 0xff,
                ipInt shr 24 and 0xff
            )
        } catch (e: Exception) {
            "0.0.0.0"
        }
    }
    private fun limpiarContenedorInferior() {
        val contenido = binding.contenedorContenido
        for (indice in contenido.childCount - 1 downTo 0) {
            val vista = contenido.getChildAt(indice)
            if (vista.tag in setOf("avatar_container", "edad_container", "nivel_container", "restricciones_container")) {
                contenido.removeViewAt(indice)
            }
        }
        binding.recyclerOpciones.visibility = View.VISIBLE
    }
    private fun mostrarSelectorAvatarEnContenedor() {
        Log.d(TAG, "Entrando a avatar")
        if (binding.contenedorInferior.visibility == View.VISIBLE) {
            limpiarContenedorInferior()
        }
        binding.tvTituloContenedor.text = "Selecciona tu avatar"
        // Inflar el layout de avatares
        val avatarView = layoutInflater.inflate(R.layout.dialog_avatar, null)
        val radioGroup = avatarView.findViewById<RadioGroup>(R.id.radiogroupgenero)
        val grid = avatarView.findViewById<GridLayout>(R.id.gridavatares)
        val contenedorAvatar = LinearLayout(this)
        contenedorAvatar.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        fun cargarAvatares(genero: String) {
            grid.removeAllViews()
            val margen = (6 * resources.displayMetrics.density).toInt()
            val disponible = (binding.contenedorInferior.width.takeIf { it > 0 }
                ?: minOf(binding.main.width, (560 * resources.displayMetrics.density).toInt())) -
                binding.contenedorInferior.paddingLeft - binding.contenedorInferior.paddingRight -
                grid.paddingLeft - grid.paddingRight
            val objetivo = resources.getDimensionPixelSize(R.dimen.registro_avatar)
            val columnas = (disponible / (objetivo + margen * 2)).coerceIn(1, 5)
            grid.columnCount = columnas
            val lado = minOf(objetivo, disponible / columnas - 2 * margen).coerceAtLeast(1)
            for (i in 1..5) {
                val imageView = ImageView(this)
                val params = GridLayout.LayoutParams()
                params.width = lado
                params.height = lado
                params.setMargins(margen, margen, margen, margen)
                imageView.layoutParams = params
                imageView.scaleType = ImageView.ScaleType.FIT_CENTER
                imageView.contentDescription = "Avatar $i"
                val nombreImagen = if (genero == "M") {
                    "ic_usuario_$i"
                } else {
                    "ic_usuario_f$i"
                }
                val resourceId = recursoAvatar(nombreImagen) ?: 0
                if (resourceId != 0) {
                    imageView.setImageResource(resourceId)
                }
                imageView.setOnClickListener {
                    avatarSeleccionado = "$nombreImagen.png"   // 🔥 ESTE ES EL QUE VA A LA API
                    binding.btnSeleccionAvatar.text = "Avatar seleccionado"
                    val resourceId = resources.getIdentifier(
                        nombreImagen,
                        "drawable",
                        packageName
                    )
                    binding.btnSeleccionAvatar.iconTint = null
                    binding.btnSeleccionAvatar.setIconResource(resourceId)
                    ocultarContenedorInferior()
                    Toast.makeText(this, "Avatar seleccionado", Toast.LENGTH_SHORT).show()
                    avatar = avatarSeleccionado
                }
                grid.addView(imageView)
            }
        }

        // Cargar avatares masculinos por defecto
        if (googleIdSeleccionado.isNotEmpty()) {
            val btnGoogleAvatar = avatarView.findViewById<Button>(R.id.btnGoogleAvatar)

            btnGoogleAvatar.visibility = View.VISIBLE

            btnGoogleAvatar.setOnClickListener {
                binding.btnSeleccionAvatar.text = "Foto de Google seleccionada"
                ocultarContenedorInferior()

            }
        }
        cargarAvatares("M")

        // Configurar cambio de género
        radioGroup.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId == R.id.rbmasculino) {
                cargarAvatares("M")
            } else {
                cargarAvatares("F")
            }
        }

        contenedorAvatar.orientation = LinearLayout.VERTICAL
        contenedorAvatar.addView(avatarView)
        // Reemplazar el contenido del contenedor inferior
        binding.recyclerOpciones.visibility = View.GONE
        contenedorAvatar.tag = "avatar_container"
        binding.contenedorContenido.addView(contenedorAvatar)
        mostrarContenedorInferior()
    }
    private fun ocultarContenedorInferior() {
        Log.d(TAG, "Entrando a contenedor inferior")

        binding.contenedorInferior.animate()
            .translationY(binding.contenedorInferior.height.toFloat()) // baja
            .alpha(0f) // desaparece
            .setDuration(300)
            .withEndAction {

                binding.contenedorInferior.visibility = View.GONE

                // resetear posición para cuando vuelva a mostrarse
                binding.contenedorInferior.translationY = 0f
                binding.contenedorInferior.alpha = 1f

                // limpiar vistas dinámicas
                limpiarContenedorInferior()
            }
    }
    private fun mostrarContenedorInferior() {

        binding.contenedorInferior.visibility = View.VISIBLE

        // 🔥 Forzar expansión
        val params = binding.contenedorInferior.layoutParams
        params.height = alturaExpandida
        binding.contenedorInferior.layoutParams = params

        contenedorExpandido = true
        actualizarTextoBarra()

        // Iniciar desde abajo
        binding.contenedorInferior.translationY = binding.contenedorInferior.height.toFloat()
        binding.contenedorInferior.alpha = 0f
        binding.contenedorInferior.animate()
            .translationY(0f) // sube
            .alpha(1f)        // aparece
            .setDuration(300)
            .setListener(null)
    }
    class NivelAdapter(private val lista: List<NivelCocina>) :
        RecyclerView.Adapter<NivelAdapter.ViewHolder>() {
        inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val img = view.findViewById<ImageView>(R.id.img)
            val txt = view.findViewById<TextView>(R.id.txtNivel)
        }
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.aceptar_terminos, parent, false)
            return ViewHolder(view)
        }
        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = lista[position]
            holder.img.setImageResource(item.imagen)
            holder.txt.text = item.nombre
        }
        override fun getItemCount() = lista.size
    }
    private fun mostrarSelectorEdad() {
        Log.d(TAG, "Entrando a edad")
        if (binding.contenedorInferior.visibility == View.VISIBLE) {
            limpiarContenedorInferior()
        }
        binding.tvTituloContenedor.text = "Selecciona tu edad"
        // Crear contenedor principal
        val contenedorEdad = LinearLayout(this)
        contenedorEdad.orientation = LinearLayout.VERTICAL
        contenedorEdad.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        // Crear TextView para mostrar la edad seleccionada
        val txtEdadSeleccionada = TextView(this).apply {
            text = "${edadSeleccionada.coerceAtLeast(18)} años"
            textSize = 24f
            gravity = Gravity.CENTER
            setTextColor(getColor(R.color.gm_text_primary))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = resources.getDimensionPixelSize(R.dimen.registro_margen)
                bottomMargin = topMargin
            }
        }
        // Crear RecyclerView para el carrusel
        val recyclerView = RecyclerView(this)
        recyclerView.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        // Configurar LayoutManager horizontal con centrado
        val layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        recyclerView.layoutManager = layoutManager
        // Agregar SnapHelper para efecto de centrado
        val snapHelper = LinearSnapHelper()
        snapHelper.attachToRecyclerView(recyclerView)
        // Crear lista de edades (18 a 100 años)
        val edades = (18..100).toList()
        // Crear y configurar el adaptador
        val adapter = EdadAdapter(edades) { edad ->
            txtEdadSeleccionada.text = "$edad años"
            edadSeleccionada = edad
        }
        recyclerView.adapter = adapter
        // Scroll a la edad por defecto (18)
        recyclerView.post {
            layoutManager.scrollToPosition((edadSeleccionada - 18).coerceAtLeast(0))
        }
        // Agregar vistas al contenedor
        contenedorEdad.addView(txtEdadSeleccionada)
        contenedorEdad.addView(recyclerView)
        // Botón para confirmar selección
        val btnConfirmar = MaterialButton(this).apply {
            text = "CONFIRMAR EDAD"
            setBackgroundColor(ContextCompat.getColor(context, R.color.gm_primary))
            setTextColor(getColor(R.color.gm_on_primary))
            typeface = ResourcesCompat.getFont(context, R.font.caviardreams)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                val margen = resources.getDimensionPixelSize(R.dimen.registro_margen)
                setMargins(margen, margen, margen, margen)
            }
            cornerRadius = 20
            setOnClickListener {
                // Si no seleccionó edad → usar 18
                if (edadSeleccionada <= 0) {
                    edadSeleccionada = 18
                }
                btnEdad.text = "$edadSeleccionada años"
                ocultarContenedorInferior()

                Toast.makeText(
                    this@Registro,
                    "Edad seleccionada: $edadSeleccionada",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        contenedorEdad.addView(btnConfirmar)
        // Ocultar RecyclerView principal
        binding.recyclerOpciones.visibility = View.GONE
        // Eliminar contenedor anterior si existe
        contenedorEdad.tag = "edad_container"
        binding.contenedorContenido.addView(contenedorEdad)
        mostrarContenedorInferior()
    }
    inner class EdadAdapter(
        private val edades: List<Int>,
        private val onItemClick: (Int) -> Unit
    ) : RecyclerView.Adapter<EdadAdapter.EdadViewHolder>() {
        private var selectedPosition = (edadSeleccionada - 18).coerceAtLeast(0)
        inner class EdadViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val txtEdad: TextView = itemView.findViewById(R.id.txtEdad)
            private val txtEdadUnidad: TextView = itemView.findViewById(R.id.txtEdadUnidad)
            private val cardView: CardView = itemView.findViewById(R.id.cardView)
            fun bind(edad: Int, isSelected: Boolean) {
                txtEdad.text = edad.toString()
                // Cambiar estilo según si está seleccionado
                if (isSelected) {
                    cardView.setCardBackgroundColor(getColor(R.color.gm_selected_background))
                    txtEdad.setTextColor(getColor(R.color.gm_selected_text))
                    txtEdadUnidad.setTextColor(getColor(R.color.gm_selected_text))
                    cardView.cardElevation = 8f
                } else {
                    cardView.setCardBackgroundColor(getColor(R.color.gm_surface))
                    txtEdad.setTextColor(getColor(R.color.gm_text_primary))
                    txtEdadUnidad.setTextColor(getColor(R.color.gm_text_secondary))
                    cardView.cardElevation = 2f
                }
                itemView.setOnClickListener {
                    val previousPosition = selectedPosition
                    selectedPosition = adapterPosition
                    notifyItemChanged(previousPosition)
                    notifyItemChanged(selectedPosition)
                    onItemClick(edad)
                }
            }
        }
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EdadViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_edad, parent, false)
            return EdadViewHolder(view)
        }
        override fun onBindViewHolder(holder: EdadViewHolder, position: Int) {
            val edad = edades[position]
            val isSelected = position == selectedPosition
            holder.bind(edad, isSelected)
        }
        override fun getItemCount() = edades.size
    }
    private fun mostrarSelectorRestricciones(titulo: String, lista: List<Restriccion>) {
        binding.tvTituloContenedor.text = titulo

        // Contenedor principal
        val contenedorPrincipal = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        // Contenedor SOLO para la lista
        val contenedorLista = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val seleccionadas = mutableSetOf<Int>().apply {
            addAll(restriccionesSeleccionadas)
        }
        lista.forEach { restriccion ->
            val item = layoutInflater.inflate(R.layout.item_restriccion, null)
            val nombre = item.findViewById<TextView>(R.id.tvNombre)
            val descripcion = item.findViewById<TextView>(R.id.tvDescripcion)
            val typeface = ResourcesCompat.getFont(this, R.font.caviardreams)
            nombre.typeface = typeface
            descripcion.typeface = typeface
            nombre.text = restriccion.nombre
            descripcion.text = restriccion.descripcion
            item.setOnClickListener {
                if (seleccionadas.contains(restriccion.id)) {
                    seleccionadas.remove(restriccion.id)
                    nombre.setTextColor(getColor(R.color.gm_text_primary))
                    descripcion.setTextColor(getColor(R.color.gm_text_secondary))
                    item.setBackgroundColor(Color.TRANSPARENT)
                } else {
                    seleccionadas.add(restriccion.id)
                    nombre.setTextColor(getColor(R.color.gm_selected_text))
                    descripcion.setTextColor(getColor(R.color.gm_selected_text))
                    item.setBackgroundColor(getColor(R.color.gm_selected_background))
                }
            }
            contenedorLista.addView(item)
        }
        // Botón confirmar
        val btnConfirmar = MaterialButton(this).apply {
            text = "CONFIRMAR"
            setBackgroundColor(ContextCompat.getColor(context, R.color.gm_primary))
            setTextColor(getColor(R.color.gm_on_primary))
            textSize = 18f
            typeface = ResourcesCompat.getFont(context, R.font.caviardreams)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 32
                leftMargin = 32
                rightMargin = 32
            }
            setOnClickListener {
                Toast.makeText(
                    this@Registro,
                    "Seleccionaste ${seleccionadas.size} restricciones",
                    Toast.LENGTH_SHORT
                ).show()
                binding.contenedorContenido.removeView(contenedorPrincipal)
                ocultarContenedorInferior()
            }
        }
        // Orden correcto
        contenedorPrincipal.addView(contenedorLista)
        contenedorPrincipal.addView(btnConfirmar)
        binding.recyclerOpciones.visibility = View.GONE
// eliminar contenedor anterior si existe
        val existing = binding.contenedorContenido.findViewWithTag<View>("restricciones_container")
        existing?.let { binding.contenedorContenido.removeView(it) }
// agregar nuevo contenedor
        contenedorPrincipal.tag = "restricciones_container"
        binding.contenedorContenido.addView(contenedorPrincipal)
        mostrarContenedorInferior()
    }



}