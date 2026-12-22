package mx.com.gourmeet.app.data.api

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Una instancia por cuenta. Una respuesta tardía no puede reabrir un almacén retirado. */
internal class SesionMovil(private val contexto: Context, private val origen: HttpUrl) : CookieJar {
    private val archivo = AtomicFile(File(contexto.noBackupFilesDir, "sesion-movil.bin"))
    private val alias = "gourmeet.sesion.movil"
    private var activa = true
    private var cargada = false
    private var cookie: Cookie? = null
    private var limite = 0L
    private var titular = 0
    private var push = ""

    @Synchronized fun datosPush(): String {
        restaurar()
        return push
    }

    @Synchronized fun guardarPush(datos: String) {
        if (!activa) return
        push = datos
        guardar()
    }

    private fun clave(): SecretKey {
        val almacen = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (almacen.getKey(alias, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance("AES", "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        }.generateKey()
    }

    private fun guardar() {
        val actual = cookie
        if (actual == null || titular <= 0) {
            archivo.delete()
            return
        }
        runCatching {
            val aes = Cipher.getInstance("AES/GCM/NoPadding")
            aes.init(Cipher.ENCRYPT_MODE, clave())
            aes.updateAAD(origen.toString().toByteArray())
            val datos = aes.iv + aes.doFinal("$titular\n$limite\n$actual\n$push".toByteArray())
            val salida = archivo.startWrite()
            try {
                salida.write(datos)
                archivo.finishWrite(salida)
            } catch (e: Exception) {
                archivo.failWrite(salida)
                throw e
            }
        }.onFailure { archivo.delete() }
    }

    private fun restaurar() {
        if (cargada) return
        cargada = true
        if (!archivo.baseFile.exists()) return
        runCatching {
            val datos = archivo.readFully()
            val aes = Cipher.getInstance("AES/GCM/NoPadding")
            aes.init(Cipher.DECRYPT_MODE, clave(), GCMParameterSpec(128, datos.copyOfRange(0, 12)))
            aes.updateAAD(origen.toString().toByteArray())
            val partes = String(aes.doFinal(datos, 12, datos.size - 12)).split('\n', limit = 4)
            push = partes.getOrNull(3).orEmpty()
            titular = partes[0].toInt()
            limite = partes[1].toLong()
            cookie = Cookie.parse(origen, partes[2])?.takeIf { valida(it) }
        }.onFailure { archivo.delete() }
    }

    private fun local(url: HttpUrl) = url.scheme == origen.scheme &&
        url.host == origen.host && url.port == origen.port

    private fun valida(c: Cookie) = c.name == "GourMeetMovil" && c.httpOnly &&
        c.domain == origen.host && c.path == "/" && c.value.isNotEmpty() &&
        origen.isHttps && c.secure

    @Synchronized override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (!activa || !local(url)) return
        for (c in cookies) {
            if (c.name != "GourMeetMovil" || c.domain != origen.host || c.path != "/") continue
            val ahora = System.currentTimeMillis()
            if (c.expiresAt <= ahora || c.value.isEmpty()) cookie = null
            else if (valida(c)) {
                if (cookie == null) limite = ahora + 8 * 3600000L
                cookie = c
            } else continue
            guardar()
        }
    }

    @Synchronized override fun loadForRequest(url: HttpUrl): List<Cookie> {
        if (!activa || !local(url) || url.encodedPath.endsWith("/login_usuario.php")) return emptyList()
        restaurar()
        val c = cookie ?: return emptyList()
        if (System.currentTimeMillis() >= minOf(limite, c.expiresAt)) {
            cookie = null
            archivo.delete()
            return emptyList()
        }
        if (titular <= 0 || titular != mx.com.gourmeet.app.utils.SesionUsuario.obtenerId(contexto)) return emptyList()
        return listOf(c).filter { it.matches(url) }
    }

    @Synchronized fun asociar(id: Int): Boolean {
        if (!activa || cookie == null || id <= 0) return false
        titular = id
        cargada = true
        guardar()
        return true
    }

    @Synchronized fun retirar() {
        if (!activa) return
        activa = false
        cookie = null
        push = ""
        titular = 0
        archivo.delete()
    }
}
