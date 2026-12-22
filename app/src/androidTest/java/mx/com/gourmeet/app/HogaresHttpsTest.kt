package mx.com.gourmeet.app

import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import mx.com.gourmeet.app.data.api.ApiClient
import mx.com.gourmeet.app.data.models.*
import mx.com.gourmeet.app.utils.SesionUsuario
import org.junit.Test
import org.junit.Assume.assumeTrue
import retrofit2.HttpException

// Prueba manual instrumentada, deshabilitada en ejecuciones normales.
// Solo admite la sesión local ya iniciada y acciones explícitas de pruebas.
class HogaresHttpsTest {

    @Test fun sesionLocal() = runBlocking {
        val args = InstrumentationRegistry.getArguments()
        val paso = args.getString("pasoLocal")
        assumeTrue(paso != null)
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        check(contexto.applicationContext.javaClass.name == "mx.com.gourmeet.app.GourMeetLocal")
        val yo = SesionUsuario.obtenerId(contexto)
        val propietario = SesionUsuario.obtenerCorreo(contexto) == "android-hogar-a@example.test"
        check(yo > 0 && (propietario || SesionUsuario.obtenerCorreo(contexto) == "android-hogar-d@example.test"))
        val api = ApiClient.apiService
        suspend fun avisos() = api.notificacionesUsuarios(NotificacionesUsuariosRequest(yo)).also {
            check(it.success && it.notificaciones.all { n -> n.CLI_ID == yo })
        }.notificaciones
        val bandeja = avisos()
        val hogar = api.obtenerHogarUsuario(yo)
        check(hogar.success)
        val alacenas = api.listarAlacenas(ListarAlacenasRequest(yo))
        check(alacenas.success)
        for (a in alacenas.alacenas.orEmpty().take(2)) {
            check(api.listarIngredientesAlacena(CocinaAlacena.solicitud(a.ALC_ID, yo, a.HOG_ID)).success)
        }
        val id = 31
        val destinatario = "android-hogar-d@example.test"
        when (paso) {
            "enviar", "aceptada", "rechazada" -> {
                check(propietario && hogar.hogar?.HOG_ID == id)
                val miembros = api.listarMiembrosHogar(ListarMiembrosHogarRequest(id))
                check(miembros.success)
                val d = api.buscarUsuariosHogar("android-hogar-d", yo).usuarios.single { it.CLI_CORREO == destinatario }
                val pertenece = miembros.miembros.any { it.CLI_ID == d.CLI_ID }
                if (paso == "enviar") {
                    check(!pertenece)
                    val solicitud = AgregarMiembroHogarRequest(id, yo, d.CLI_ID)
                    val r = api.agregarMiembroHogar(solicitud)
                    check(r.success && r.NOT_ESTADO == "PENDIENTE" && r.HOG_USU_ESTADO == "PENDIENTE" &&
                        r.HOG_ID == id && r.CLI_ID == d.CLI_ID && (r.NOT_ID ?: 0) > 0)
                    try {
                        api.agregarMiembroHogar(solicitud)
                        error("Se admitió un duplicado")
                    } catch (e: HttpException) { check(e.code() == 409) }
                } else {
                    val ultima = bandeja.first { it.HOG_ID == id && it.CLI_NOMBRE == d.CLI_NOMBRE }
                    check(ultima.NOT_ESTADO == paso.uppercase() && !ultima.PUEDE_RESPONDER &&
                        pertenece == (paso == "aceptada") && ultima.NOT_LEIDA == 0)
                }
            }
            "leer", "aceptar", "rechazar" -> {
                check(!propietario)
                val ultima = bandeja.first { it.HOG_ID == id }
                if (paso == "aceptar" && ultima.NOT_ESTADO == "ACEPTADA") {
                    check(!ultima.PUEDE_RESPONDER && hogar.tiene_hogar)
                    check(api.listarMiembrosHogar(ListarMiembrosHogarRequest(id)).miembros.any { it.CLI_ID == yo })
                    InstrumentationRegistry.getInstrumentation().sendStatus(0, android.os.Bundle().apply {
                        putString("stream", "Aceptación previa confirmada por el servidor")
                    })
                    return@runBlocking
                }
                val n = bandeja.single { it.PUEDE_RESPONDER && it.HOG_ID == id }
                check(n.NOT_ESTADO == "PENDIENTE" && n.NOT_TIPO == "HOGAR_INVITACION")
                val lectura = api.marcarNotificacionLeida(MarcarNotificacionLeidaRequest(n.NOT_ID, yo))
                check(lectura.success && avisos().single { it.NOT_ID == n.NOT_ID }.let {
                    it.NOT_LEIDA == 1 && it.NOT_ESTADO == "PENDIENTE" && it.PUEDE_RESPONDER
                })
                if (paso == "aceptar") {
                    check(bandeja.first().NOT_ID == n.NOT_ID)
                    val r = api.aceptarInvitacionHogar(AceptarInvitacionHogarRequest(n.NOT_ID, yo))
                    check(r.success && r.NOT_ESTADO == "ACEPTADA" && r.HOG_USU_ESTADO == "ACEPTADO" &&
                        r.CLI_ID == yo && r.HOG_ID == id && r.HOG_USU_ID == n.HOG_USU_ID)
                    check(avisos().single { it.NOT_ID == n.NOT_ID }.NOT_ESTADO == "ACEPTADA")
                    check(api.listarMiembrosHogar(ListarMiembrosHogarRequest(id)).miembros.any { it.CLI_ID == yo })
                    check(api.obtenerHogarUsuario(yo).tiene_hogar)
                } else if (paso == "rechazar") {
                    check(bandeja.first().NOT_ID == n.NOT_ID)
                    val r = api.rechazarInvitacionHogar(RechazarInvitacionHogarRequest(n.NOT_ID, yo))
                    check(r.success && r.NOT_ESTADO == "RECHAZADA" && r.HOG_USU_ESTADO == "RECHAZADO")
                    check(avisos().single { it.NOT_ID == n.NOT_ID }.NOT_ESTADO == "RECHAZADA")
                }
                if (paso != "leer") check(!avisos().single { it.NOT_ID == n.NOT_ID }.PUEDE_RESPONDER)
            }
            "salir" -> {
                check(ApiClient.cerrarSesion())
                SesionUsuario.cerrarSesion(contexto)
                check(!SesionUsuario.haIniciadoSesion(contexto))
            }
            "consulta" -> check(bandeja.isNotEmpty())
            else -> error("Paso desconocido")
        }
        Unit
    }
}
