package mx.com.gourmeet.app
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.bumptech.glide.Glide
import mx.com.gourmeet.app.databinding.ActivityTrancicionDeCargaParaMenuFreeBinding

class Trancicion_de_carga_para_menu_free : AppCompatActivity() {
    private lateinit var binding: ActivityTrancicionDeCargaParaMenuFreeBinding
    private val handler = Handler(Looper.getMainLooper())
    private var navegacionEjecutada = false
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityTrancicionDeCargaParaMenuFreeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        Glide.with(this)
            .asGif()
            .load(R.drawable.carga_simple)
            .into(binding.rectanguloBlanco)
        // Configurar insets
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        // INICIALMENTE EL CONTENEDOR ESTÁ GONE (del XML)
         binding.transicionContainer.visibility = View.GONE
        // Iniciar animación después de un delay
        Handler(Looper.getMainLooper()).postDelayed({
            iniciarAnimacionSubida()
        }, 100)
        // Configurar botón Continuar
        // Configurar botón Continuar
        binding.btnContinuar.setOnClickListener {
            try {
                val intent = Intent(this, Menu_principal_free::class.java)
                startActivity(intent)
                Log.e("TEST", "Nueva interfaz abierta correctamente")
            } catch (e: Exception) {
                Log.e("TEST", "ERROR al abrir nueva interfaz: ${e.message}")
            }
        }
        // Configurar botón Continuar
        binding.btnContinuar.setOnClickListener {
            abrirMenuPrincipal()
        }

// Si el usuario no pulsa el botón en 2 segundos,
// iniciar automáticamente
        handler.postDelayed({

            abrirMenuPrincipal()

        }, 5000)
    }
    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
    private fun abrirMenuPrincipal() {

        // Evitar ejecutar la navegación más de una vez
        if (navegacionEjecutada) return

        navegacionEjecutada = true

        // Cancelar la ejecución automática pendiente
        handler.removeCallbacksAndMessages(null)

        try {

            val intent = Intent(
                this,
                Menu_principal_free::class.java
            ).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }

            startActivity(intent)

            Log.d(
                "TRANSICION",
                "Abriendo Menu_principal_free"
            )

            // Cerrar la pantalla de transición
            finish()

        } catch (e: Exception) {

            navegacionEjecutada = false

            Log.e(
                "TRANSICION",
                "Error al abrir menú: ${e.message}",
                e
            )
        }
    }
    private fun iniciarAnimacionSubida() {
        // 1. Hacer visible el CONTENEDOR PRINCIPAL
        binding.transicionContainer.visibility = View.VISIBLE
        // 2. Asegurar que el rectángulo está visible
        binding.rectanguloBlanco.visibility = View.VISIBLE
        // 3. Convertir 400dp a pixels
        val alturaDp = 400f
        val densidad = resources.displayMetrics.density
        val alturaPx = alturaDp * densidad
        // 4. Asegurar posición inicial (aunque ya está en 400dp en XML)
        binding.rectanguloBlanco.translationY = alturaPx
        // 5. Animar subida
        binding.rectanguloBlanco.animate()
            .translationY(0f)  // Sube a posición 0
            .setDuration(1000)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .withStartAction {
                // Log para debug
                Log.d("ANIMACION", "Iniciando animación")
                Log.d("ANIMACION", "Posición inicial: ${binding.rectanguloBlanco.translationY}")

            }
            .withEndAction {
                Log.d("ANIMACION", "Animación completada")
            }
            .start()
    }
}