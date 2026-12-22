package mx.com.gourmeet.app

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.SystemClock
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import mx.com.gourmeet.app.data.api.ApiClient
import mx.com.gourmeet.app.data.api.ApiService
import mx.com.gourmeet.app.data.models.NotificacionesUsuariosRequest
import mx.com.gourmeet.app.data.models.NotificacionesUsuariosResponse
import mx.com.gourmeet.app.utils.SesionUsuario
import java.io.File
import java.security.MessageDigest
import java.util.UUID

internal fun cantidadAvisos(ids: List<Int>): String = when (val total = ids.distinct().size) {
    0 -> ""
    in 1..99 -> total.toString()
    else -> "99+"
}

class AvisosFcm : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
            if (!resources.getBoolean(R.bool.gm_push_habilitado)) return
        // Tomar siempre el token vigente del SDK, incluso si se entregó tarde este evento.
        sincronizarToken(applicationContext)
    }

    override fun onMessageReceived(message: RemoteMessage) {
            if (!resources.getBoolean(R.bool.gm_push_habilitado)) return
        val id = message.data["NOT_ID"]?.toIntOrNull()?.takeIf { it > 0 } ?: return
        val vinculo = message.data["vinculo"] ?: return
        val api = ApiClient.apiService
        val usuario = SesionUsuario.obtenerId(this)
        if (usuario <= 0 || !vigente(api, vinculo)) return
        runBlocking {
            withTimeoutOrNull(8000) {
                try {
                    val respuesta = consultar(api, usuario)
                    if (!vigente(api, vinculo)) return@withTimeoutOrNull
                    cambios.tryEmit(api to respuesta)
                    if (respuesta.notificaciones.none { it.NOT_ID == id && it.NOT_LEIDA == 0 }) return@withTimeoutOrNull
                    operaciones.withLock {
                        val jar = ApiClient.sesionAvisos(api) ?: return@withLock
                        if (!vigente(api, vinculo) || !permitido(this@AvisosFcm)) return@withLock
                        val campos = jar.datosPush().split('|')
                        val vistos = campos.getOrNull(2).orEmpty().split(',').filter { it.isNotEmpty() }
                        if (id.toString() in vistos) return@withLock
                        val gestor = canal(this@AvisosFcm)
                        val abrir = Intent(this@AvisosFcm, Menu_principal_free::class.java)
                            .setAction(ACCION)
                            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                            .putExtra(CLAVE, huella(vinculo))
                        val destino = PendingIntent.getActivity(this@AvisosFcm, id, abrir,
                            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                        val aviso = Notification.Builder(this@AvisosFcm, CANAL)
                            .setSmallIcon(R.drawable.ic_logo_azul)
                            .setColor(getColor(R.color.gm_primary))
                            .setContentTitle("GourMeet")
                            .setContentText(getString(R.string.aviso_generico))
                            .setVisibility(Notification.VISIBILITY_PRIVATE)
                            .setContentIntent(destino).setAutoCancel(true).setOnlyAlertOnce(true).build()
                        synchronized(monitor) {
                            if (vigente(api, vinculo)) {
                                gestor.notify(CANAL, id, aviso)
                                jar.guardarPush(campos.take(2).joinToString("|") + "|" +
                                    (vistos + id.toString()).takeLast(256).joinToString(","))
                            }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // La siguiente sincronización recupera la bandeja sin inventar avisos.
                }
            }
        }
    }

    companion object {
        private const val CANAL = "sistema"
        private const val ACCION = "mx.com.gourmeet.app.ABRIR_SISTEMA"
        private const val CLAVE = "destino_sistema"
        private val monitor = Any()
        private val operaciones = Mutex()
        private val consultas = Mutex()
        private val trabajo = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        internal val cambios = MutableSharedFlow<Pair<ApiService, NotificacionesUsuariosResponse>>(extraBufferCapacity = 1)
        @Volatile private var bloqueada: ApiService? = null
        private val versionToken = java.util.concurrent.atomic.AtomicLong()
        private var registroConfirmado: ApiService? = null
        @Volatile private var anterior: Pair<ApiService, NotificacionesUsuariosResponse>? = null
        private var inicio = 0L

        private fun huella(valor: String) = MessageDigest.getInstance("SHA-256")
            .digest(valor.toByteArray()).joinToString("") { "%02x".format(it) }

        private fun instalacion(ctx: Context): String {
            val archivo = File(ctx.noBackupFilesDir, "instalacion-fcm")
            if (archivo.exists()) return UUID.fromString(archivo.readText()).toString()
            return UUID.randomUUID().toString().also { archivo.writeText(it) }
        }

        private fun vigente(api: ApiService, vinculo: String) = api !== bloqueada &&
            vinculo.matches(Regex("[0-9a-f]{32}")) &&
            ApiClient.sesionAvisos(api)?.datosPush()?.substringBefore('|') == vinculo

        internal fun abrirSistema(intent: Intent, api: ApiService): Boolean {
            if (intent.action != ACCION) return false
            intent.action = null
            val destino = intent.getStringExtra(CLAVE)
            intent.removeExtra(CLAVE)
            val vinculo = ApiClient.sesionAvisos(api)?.datosPush()?.substringBefore('|') ?: return false
            return vigente(api, vinculo) && huella(vinculo) == destino
        }

        internal fun canal(ctx: Context): NotificationManager {
            val gestor = ctx.getSystemService(NotificationManager::class.java)
            gestor.createNotificationChannel(NotificationChannel(CANAL, "Sistema", NotificationManager.IMPORTANCE_DEFAULT))
            return gestor
        }

        private fun permitido(ctx: Context) = ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED && canal(ctx).areNotificationsEnabled()

        internal suspend fun consultar(api: ApiService, usuario: Int): NotificacionesUsuariosResponse {
            val solicitado = SystemClock.elapsedRealtimeNanos()
            return consultas.withLock {
                check(api !== bloqueada && ApiClient.sesionAvisos(api) != null)
                anterior?.takeIf { it.first === api && inicio >= solicitado }?.let { return@withLock it.second }
                val r = api.notificacionesUsuarios(NotificacionesUsuariosRequest())
                check(r.success && r.total == r.notificaciones.size && r.notificaciones.all {
                    it.NOT_ID > 0 && it.CLI_ID == usuario && it.NOT_LEIDA in 0..1
                })
                synchronized(monitor) {
                    check(api !== bloqueada && ApiClient.sesionAvisos(api) != null)
                    anterior = api to r
                    inicio = SystemClock.elapsedRealtimeNanos()
                }
                r
            }
        }

        private var retiroIntentado: ApiService? = null

        internal fun sincronizarToken(ctx: Context) {
            val app = ctx.applicationContext
            val api = ApiClient.apiService
            if (!app.resources.getBoolean(R.bool.gm_push_habilitado)) {
                if (api === retiroIntentado || api === bloqueada) return
                retiroIntentado = api
                limpiar(app)
                trabajo.launch { retirarVinculo(app, api) }
                return
            }
            if (!permitido(app) || api === bloqueada || ApiClient.sesionAvisos(api) == null) return
            val version = versionToken.incrementAndGet()
            FirebaseMessaging.getInstance().token.addOnCompleteListener { tarea ->
                if (!tarea.isSuccessful) return@addOnCompleteListener
                trabajo.launch {
                    try {
                        operaciones.withLock {
                            if (version != versionToken.get() || api === bloqueada || !permitido(app)) return@withLock
                            val jar = ApiClient.sesionAvisos(api) ?: return@withLock
                            val token = tarea.result
                            val hash = huella(token)
                            val campos = jar.datosPush().split('|')
                            val previo = campos.first()
                            val mismoToken = campos.getOrNull(1) == hash
                            if (registroConfirmado === api && previo.isNotBlank() && mismoToken) return@withLock
                            // Al arrancar, confirmar en WEB incluso si se restauró un vínculo local.
                            val renovar = previo.isNotEmpty() && !mismoToken
                            val datos = mutableMapOf("instalacion" to instalacion(app), "token" to token,
                                "operacion" to if (renovar) "renovar" else "registrar")
                            if (renovar) datos["vinculo"] = previo
                            val r = try {
                                withTimeout(12000) { api.dispositivoFcm(datos) }
                            } catch (e: retrofit2.HttpException) {
                                if (e.code() != 409 || !renovar || api === bloqueada ||
                                    version != versionToken.get() || ApiClient.sesionAvisos(api) !== jar) return@withLock
                                jar.guardarPush("")
                                datos.remove("vinculo")
                                datos["operacion"] = "registrar"
                                withTimeout(12000) { api.dispositivoFcm(datos) }
                            }
                            val nuevo = r.vinculo ?: return@withLock
                            if (r.success && nuevo.matches(Regex("[0-9a-f]{32}")) && ApiClient.sesionAvisos(api) === jar) {
                                val vistos = if (nuevo == previo) campos.getOrNull(2).orEmpty() else ""
                                jar.guardarPush(nuevo + "|" + hash + "|" + vistos)
                                registroConfirmado = api
                            }
                        }
                    } catch (_: Exception) {
                        // Reintentar al sincronizar en primer plano. Nunca registrar el token.
                    }
                }
            }
        }

        internal fun bloquear(ctx: Context, api: ApiService) {
            bloqueada = api
            versionToken.incrementAndGet()
            limpiar(ctx)
        }

        internal fun limpiar(ctx: Context) {
            synchronized(monitor) {
                anterior = null
                val gestor = ctx.getSystemService(NotificationManager::class.java)
                gestor.activeNotifications.filter { it.tag == CANAL }.forEach { gestor.cancel(CANAL, it.id) }
            }
        }

        internal suspend fun desvincular(ctx: Context, api: ApiService) {
            bloquear(ctx, api)
            retirarVinculo(ctx, api)
        }

        private suspend fun retirarVinculo(ctx: Context, api: ApiService) {
            withTimeoutOrNull(16000) {
                operaciones.withLock {
                    val jar = ApiClient.sesionAvisos(api) ?: return@withLock
                    val vinculo = jar.datosPush().substringBefore('|')
                    if (vinculo.isEmpty()) return@withLock
                    val retirado = try {
                        withTimeoutOrNull(4000) {
                            api.dispositivoFcm(mapOf("operacion" to "desvincular",
                                "instalacion" to instalacion(ctx), "vinculo" to vinculo)).success
                        } == true
                    } catch (e: retrofit2.HttpException) {
                        e.code() == 409
                    } catch (_: Exception) {
                        false
                    }
                    // Sin red, conservar el vínculo protegido hasta logout o el siguiente arranque.
                    if ((retirado || api === bloqueada) && ApiClient.sesionAvisos(api) === jar &&
                        jar.datosPush().substringBefore('|') == vinculo) jar.guardarPush("")
                }
            }
        }
    }
}
