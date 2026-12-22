package mx.com.gourmeet.app

import android.app.Application
import mx.com.gourmeet.app.data.api.ApiClient
import mx.com.gourmeet.app.utils.SesionUsuario

class GourMeetLocal : Application() {
    override fun onCreate() {
        super.onCreate()
        val emulador = android.os.Build.HARDWARE in setOf("goldfish", "ranchu") ||
            android.os.Build.PRODUCT.startsWith("sdk_")
        val host = if (emulador) "10.0.2.2" else "127.0.0.1"
        val url = "https://$host:3001/api/"
        ApiClient.configurar(this, url)
        // La cookie cifrada y el perfil de otro entorno no identifican al usuario en este servidor.
        val entorno = getSharedPreferences("entorno_debug", MODE_PRIVATE)
        if (entorno.getString("origen", null) != url) {
            if (SesionUsuario.haIniciadoSesion(this)) SesionUsuario.cerrarSesion(this)
            AvisosFcm.limpiar(this)
            entorno.edit().putString("origen", url).apply()
        }
    }
}
