package mx.com.gourmeet.app

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import mx.com.gourmeet.app.utils.SesionUsuario

class HomeInvitationActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uri = intent.data
        if (uri?.scheme != "gourmeet" || uri.host != "hogar" || uri.path != "/invitaciones") {
            finish()
            return
        }
        getSharedPreferences("home_invitation", MODE_PRIVATE).edit().putBoolean("pending", true).apply()
        val destino = if (SesionUsuario.obtenerId(this) > 0) Menu_principal_free::class.java else Login::class.java
        if (destino == Login::class.java) Toast.makeText(this, "Inicia sesión con la cuenta que recibió la invitación.", Toast.LENGTH_LONG).show()
        startActivity(Intent(this, destino).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
        finish()
    }
}
