package mx.com.gourmeet.app

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.text.Spanned
import android.text.style.ImageSpan
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import androidx.test.platform.app.InstrumentationRegistry
import mx.com.gourmeet.app.databinding.ActivityMenuPrincipalFreeBinding
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class IndicadoresHogarTest {
    @Test fun comprobarVistasSinSesion() {
        val prueba = InstrumentationRegistry.getInstrumentation()
        val app = prueba.targetContext
        for (noche in listOf(false, true)) {
            val tema = if (noche) "oscuro" else "claro"
            val config = Configuration(app.resources.configuration).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                    (if (noche) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO)
            }
            val vistas = mutableMapOf<String, Bitmap>()
            prueba.runOnMainSync {
                val ctx = ContextThemeWrapper(app.createConfigurationContext(config), R.style.Theme_Gourmeet2_DayNight)
                val inflater = LayoutInflater.from(ctx)
                val menu = ActivityMenuPrincipalFreeBinding.inflate(inflater)
                val opcion = menu.navigationView.menu.findItem(R.id.menu_notificaciones)
                menu.actualizarIndicadoresAvisos(listOf(1, 1))
                assertEquals("1", menu.contadorPerfil.text.toString())
                val titulo = opcion.title as Spanned
                assertEquals(1, titulo.getSpans(0, titulo.length, ImageSpan::class.java).size)
                val ancho = ctx.resources.displayMetrics.widthPixels
                fun capturar(nombre: String, vista: View, anchoVista: Int) {
                    vista.visibility = View.VISIBLE
                    vista.measure(View.MeasureSpec.makeMeasureSpec(anchoVista, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
                    vista.layout(0, 0, vista.measuredWidth, vista.measuredHeight)
                    val imagen = Bitmap.createBitmap(vista.width, vista.height, Bitmap.Config.ARGB_8888)
                    vista.draw(Canvas(imagen))
                    vistas[nombre] = imagen
                }
                capturar("perfil", menu.navigationView, minOf(ancho, (340 * ctx.resources.displayMetrics.density).toInt()))
                menu.actualizarIndicadoresAvisos(emptyList())
                assertEquals(View.GONE, menu.contadorPerfil.visibility)
                assertEquals(ctx.getString(R.string.notif_titulo), opcion.title.toString())
                val hogar = inflater.inflate(R.layout.item_agregar_hogar, null)
                val campo = hogar.findViewById<EditText>(R.id.txtNombreusuariobuscar)
                campo.setText("Prueba")
                assertEquals(ctx.getColor(R.color.gm_text_primary), campo.currentTextColor)
                assertEquals(ctx.getColor(R.color.gm_hint), campo.currentHintTextColor)
                capturar("buscador", hogar, ancho)
            }
            for ((nombre, imagen) in vistas) {
                File(app.externalCacheDir, "gm-$nombre-$tema.png").outputStream().use {
                    check(imagen.compress(Bitmap.CompressFormat.PNG, 100, it))
                }
                imagen.recycle()
            }
        }
    }
}
