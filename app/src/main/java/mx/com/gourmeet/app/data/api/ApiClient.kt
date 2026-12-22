package mx.com.gourmeet.app.data.api

import okhttp3.OkHttpClient
import okhttp3.HttpUrl.Companion.toHttpUrl
import kotlinx.coroutines.sync.withLock
import mx.com.gourmeet.app.utils.SesionUsuario
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
object ApiClient {
    private const val PRODUCCION = "https://www.gourmeet.com.mx/api/"
    @Volatile private var origen = PRODUCCION.toHttpUrl()
    val BASE_URL: String get() = origen.toString()
    private var contexto: android.content.Context? = null
    @Volatile private var sesion: SesionMovil? = null
    @Volatile private var servicio: ApiService? = null
    private val mutex = kotlinx.coroutines.sync.Mutex()

    internal fun sesionAvisos(api: ApiService): SesionMovil? {
        val url = origen
        val jar = sesion ?: return null
        return jar.takeIf { servicio === api && it.loadForRequest(url).isNotEmpty() }
    }

    @Synchronized internal fun configurar(app: android.app.Application, url: String = PRODUCCION) {
        val destino = url.toHttpUrl()
        require(destino.isHttps && (destino.toString() == PRODUCCION ||
            (mx.com.gourmeet.app.BuildConfig.DEBUG && destino.port == 3001 &&
                destino.encodedPath == "/api/" && destino.host in setOf("127.0.0.1", "10.0.2.2"))))
        check(servicio == null)
        contexto = app
        origen = destino
    }

    val apiService: ApiService
        get() = servicio ?: synchronized(this) {
            servicio ?: crearServicio().also { servicio = it }
        }

    private fun crearServicio(): ApiService {
        val base = origen
        val jar = SesionMovil(requireNotNull(contexto), base)
        sesion = jar
        val cliente = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .cookieJar(jar)
            .connectionPool(okhttp3.ConnectionPool(3, 2, TimeUnit.SECONDS))
            .followRedirects(false)
            .addInterceptor { cadena ->
                val peticion = cadena.request()
                val url = peticion.url
                if (url.scheme != base.scheme || url.host != base.host || url.port != base.port ||
                    !url.encodedPath.startsWith(base.encodedPath)) throw java.io.IOException("Destino no autorizado")
                if (jar !== sesion) throw java.io.IOException("Sesión anterior")
                val ruta = url.encodedPath.removePrefix(base.encodedPath)
                val respuesta = cadena.proceed(peticion)
                if (respuesta.code == 401 && ruta.substringBefore('/') in
                    setOf("hogar", "notificaciones", "alacena", "planeador", "listadecompras")) {
                    expirar(jar)
                }
                respuesta
            }.build()
        return Retrofit.Builder().baseUrl(base).client(cliente)
            .addConverterFactory(GsonConverterFactory.create()).build().create(ApiService::class.java)
    }

    @Synchronized private fun retirar() {
        sesion?.retirar()
        sesion = null
        servicio = null
    }

    @Synchronized private fun expirar(jar: SesionMovil) {
        if (sesion !== jar) return
        val app = contexto ?: return
        mx.com.gourmeet.app.AvisosFcm.limpiar(app)
        retirar()
        if (!SesionUsuario.haIniciadoSesion(app)) return
        SesionUsuario.cerrarSesion(app)
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            if (!SesionUsuario.haIniciadoSesion(app)) {
                android.widget.Toast.makeText(app, "Tu sesión venció. Inicia sesión de nuevo.", android.widget.Toast.LENGTH_LONG).show()
                app.startActivity(android.content.Intent(app, mx.com.gourmeet.app.Login::class.java)
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK))
            }
        }
    }

    private suspend fun invalidar(): Boolean {

        return try {
            val api = apiService
            if (sesion?.loadForRequest(origen).isNullOrEmpty()) true
            else {
                contexto?.let { mx.com.gourmeet.app.AvisosFcm.desvincular(it, api) }
                val r = api.logout()
                r.code() == 401 || (r.isSuccessful && r.body()?.success == true)
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        } finally {
            contexto?.let { mx.com.gourmeet.app.AvisosFcm.limpiar(it) }
            retirar()
        }
    }

    suspend fun cerrarSesion(): Boolean = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        mutex.withLock { invalidar() }
    }

    internal suspend fun entrar(solicitud: mx.com.gourmeet.app.data.models.Login,
        validar: (mx.com.gourmeet.app.data.models.Usuario) -> Boolean
    ): mx.com.gourmeet.app.data.models.AuthResponse = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        mutex.withLock {
            invalidar()
            val respuesta = apiService.loginUsuario(solicitud)
            val usuario = respuesta.usuario
            if (!respuesta.success || usuario == null || !validar(usuario) ||
                sesion?.asociar(usuario.id) != true) {
                retirar()
                return@withLock mx.com.gourmeet.app.data.models.AuthResponse(false, "No se pudo confirmar la sesión.", null)
            }
            respuesta
        }
    }

    fun mensaje(error: Throwable): String = when (error) {
        is javax.net.ssl.SSLException -> "No se pudo verificar la conexión segura."
        is retrofit2.HttpException -> {
            val mensaje = runCatching {
                error.response()?.errorBody()?.use { cuerpo ->
                    val json = org.json.JSONObject(cuerpo.string())
                    json.optString("message").ifBlank { json.optString("mensaje") }
                }
            }.getOrNull().orEmpty()
            when (error.code()) {
                400 -> "Revisa los datos enviados."
                401 -> "Sesión vencida o credenciales incorrectas. Inicia sesión de nuevo."
                403 -> "No tienes permiso para realizar esta operación."
                404 -> "El elemento ya no está disponible."
                409 -> when {
                    mensaje.contains("pendiente", true) -> "Ya existe una invitación pendiente."
                    mensaje.contains("miembro", true) -> "El usuario ya pertenece al hogar."
                    else -> "La invitación ya se resolvió o cambió de estado. Actualiza la lista."
                }
                503 -> "El servicio no está disponible temporalmente."
                else -> "El servidor no pudo completar la solicitud."
            }
        }
        is java.io.IOException -> "No se pudo conectar. Comprueba la red y actualiza antes de reintentar."
        else -> "La respuesta del servidor no confirmó la operación."
    }
}