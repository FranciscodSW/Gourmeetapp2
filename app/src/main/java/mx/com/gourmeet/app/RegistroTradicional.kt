package mx.com.gourmeet.app

import android.content.Context
import android.util.Log
import mx.com.gourmeet.app.data.models.RespuestaRegistro
import retrofit2.HttpException
import java.io.IOException
import java.io.EOFException
import java.net.SocketTimeoutException
import com.google.gson.JsonParseException
import com.google.gson.stream.MalformedJsonException
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import mx.com.gourmeet.app.data.api.ApiClient
import mx.com.gourmeet.app.data.api.ApiService
import mx.com.gourmeet.app.data.models.AuthResponse
import mx.com.gourmeet.app.data.models.Login as SolicitudLogin
import mx.com.gourmeet.app.data.models.UsuarioRegistro
import mx.com.gourmeet.app.utils.SesionUsuario
internal val apiTradicional: ApiService get() = ApiClient.apiService

internal suspend fun iniciarSesionTradicional(
    contexto: Context,
    usuario: String,
    password: String,
    correoEsperado: String? = null,
    idEsperado: Int? = null
): AuthResponse {
    val respuesta = ApiClient.entrar(SolicitudLogin(usuario = usuario, password = password)) { cliente ->
        cliente.id > 0 && !cliente.nombre.isNullOrBlank() && !cliente.correo.isNullOrBlank() &&
            (idEsperado == null || cliente.id == idEsperado) &&
            (correoEsperado == null || cliente.correo.trim().equals(correoEsperado, ignoreCase = true))
    }
    val cliente = respuesta.usuario ?: return respuesta
    SesionUsuario.guardarSesion(
        context = contexto, id = cliente.id, nombre = cliente.nombre, correo = cliente.correo,
        foto = cliente.foto, origen = cliente.origen, nivel = cliente.nivel ?: 1,
        puntos = cliente.puntos ?: 0, edad = cliente.edad ?: 0
    )
    return respuesta
}

// Solo conserva el borrador en memoria durante la rotación. No serializa credenciales.
class RegistroTradicional : ViewModel() {
    enum class Estado { EDICION, ENVIANDO, NO_CONFIRMADO, LOGIN_PENDIENTE, RECUPERADO, COMPLETADO }

    private val resultado = MutableLiveData(Estado.EDICION)
    val estado: LiveData<Estado> = resultado
    var etapa = 1
    var correoVerificadoPara = ""
    var borrador: UsuarioRegistro? = null
    var direccion = ""
    var personalizando = false
    private var idConfirmado: Int? = null
    var aviso = ""
        private set

    private fun informar(categoria: String, mensaje: String, comprobar: Boolean) {
        // Solo categorías internas y códigos HTTP. Nunca registrar la excepción ni el cuerpo.
        Log.w("RegistroTradicional", categoria)
        aviso = mensaje
        resultado.value = if (comprobar) Estado.LOGIN_PENDIENTE else Estado.NO_CONFIRMADO
    }

    fun enviar(contexto: Context, solicitud: UsuarioRegistro) {
        val previo = resultado.value
        if (previo == Estado.ENVIANDO || previo == Estado.COMPLETADO || previo == Estado.RECUPERADO) return
        val soloAcceso = previo == Estado.LOGIN_PENDIENTE
        val datos = if (soloAcceso) borrador ?: return else solicitud
        borrador = datos
        resultado.value = Estado.ENVIANDO
        viewModelScope.launch {
            var acceso = soloAcceso
            try {
                if (!soloAcceso) {
                    val alta = apiTradicional.registrarUsuario(datos)
                    val decision = interpretarAlta(alta)
                    if (decision.id == null) {
                        informar(decision.categoria, decision.mensaje, decision.comprobar)
                        return@launch
                    }
                    idConfirmado = decision.id
                    acceso = true
                }
                val sesion = iniciarSesionTradicional(
                    contexto, datos.correo, datos.password, datos.correo, idConfirmado
                )
                if (sesion.success) {
                    borrador = null
                    resultado.value = if (idConfirmado != null) Estado.COMPLETADO else Estado.RECUPERADO
                } else if (idConfirmado == null && sesion.message == "Usuario no encontrado") {
                    informar("acceso_ausente", "El servidor no encontró la cuenta. Puedes volver a confirmar el registro.", false)
                } else {
                    val mensaje = when (sesion.message) {
                        "Cuenta suspendida" -> "La cuenta está suspendida. Contacta con soporte."
                        "Contraseña incorrecta" -> "El correo ya existe. Vuelve a Iniciar sesión para revisar la contraseña."
                        else -> "No se pudo validar el acceso. Reintenta o vuelve a Iniciar sesión."
                    }
                    informar("acceso_rechazado", mensaje, true)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val fallo = diagnosticarFallo(e)
                val paso = if (acceso) "acceso" else "alta"
                val siguiente = if (idConfirmado != null) "Cuenta registrada. Reintenta el acceso."
                    else "Comprueba el acceso antes de volver a registrarte."
                informar("${paso}_${fallo.categoria}", "${fallo.mensaje} $siguiente", true)
            }
        }
    }
}

internal data class DecisionAlta(
    val categoria: String, val mensaje: String, val comprobar: Boolean = true, val id: Int? = null
)

internal fun interpretarAlta(alta: RespuestaRegistro): DecisionAlta {
    if (alta.success == false) {
        val motivo = alta.error ?: alta.message
        return when (motivo) {
            "El correo ya está registrado" -> DecisionAlta("duplicado", "Este correo ya está registrado. Comprueba el acceso sin repetir el registro.")
            "Datos incompletos", "Correo inválido", "La contraseña debe tener al menos 8 caracteres",
            "La contraseña debe contener al menos una mayúscula" ->
                DecisionAlta("validacion", "$motivo. Revisa los datos del registro.", false)
            "Error de conexión BD" -> DecisionAlta("servidor_bd", "El servidor no pudo conectar con su base de datos. Reintenta más tarde.", false)
            else -> DecisionAlta("rechazo", "El servidor rechazó el registro. Revisa los datos o inténtalo más tarde.", false)
        }
    }
    val id = alta.usuarioId
    if (alta.success != true || id == null || id !in 1L..Int.MAX_VALUE.toLong()) {
        return DecisionAlta("incompleta", "El servidor no confirmó el identificador de la cuenta. Comprueba el acceso.")
    }
    return DecisionAlta("confirmada", "", id = id.toInt())
}

internal fun diagnosticarFallo(e: Exception): DecisionAlta = when (e) {
    is HttpException -> DecisionAlta("http_${e.code()}", "El servidor respondió con HTTP ${e.code()}.")
    is SocketTimeoutException -> DecisionAlta("timeout", "Se agotó el tiempo de espera.")
    is JsonParseException, is MalformedJsonException, is EOFException, is NumberFormatException,
    is IllegalStateException -> DecisionAlta("json", "La respuesta del servidor tiene un formato inesperado.")
    is KotlinNullPointerException -> DecisionAlta("incompleta", "El servidor devolvió una respuesta vacía.")
    is IOException -> DecisionAlta("conexion", "No se pudo conectar. Revisa tu conexión.")
    else -> DecisionAlta("inesperado", "No se pudo procesar la respuesta.")
}
