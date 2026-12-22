package mx.com.gourmeet.app

import android.widget.ImageView
import androidx.annotation.DrawableRes
import com.bumptech.glide.Glide

// Solo los nombres de los avatares incluidos en la app se resuelven como drawables.
internal fun recursoAvatar(foto: String?): Int? = when (foto?.trim()?.lowercase()?.removeSuffix(".png")) {
    "ic_usuario_1" -> R.drawable.ic_usuario_1
    "ic_usuario_2" -> R.drawable.ic_usuario_2
    "ic_usuario_3" -> R.drawable.ic_usuario_3
    "ic_usuario_4" -> R.drawable.ic_usuario_4
    "ic_usuario_5" -> R.drawable.ic_usuario_5
    "ic_usuario_6" -> R.drawable.ic_usuario_6
    "ic_usuario_7" -> R.drawable.ic_usuario_7
    "ic_usuario_8" -> R.drawable.ic_usuario_8
    "ic_usuario_f1" -> R.drawable.ic_usuario_f1
    "ic_usuario_f2" -> R.drawable.ic_usuario_f2
    "ic_usuario_f3" -> R.drawable.ic_usuario_f3
    "ic_usuario_f4" -> R.drawable.ic_usuario_f4
    "ic_usuario_f5" -> R.drawable.ic_usuario_f5
    "ic_usuario_f6" -> R.drawable.ic_usuario_f6
    "ic_usuario_f7" -> R.drawable.ic_usuario_f7
    "ic_usuario_f8" -> R.drawable.ic_usuario_f8
    else -> null
}

internal fun ImageView.cargarAvatar(foto: String?, @DrawableRes predeterminado: Int = R.drawable.ic_user) {
    val imagen = foto?.trim()?.takeIf { it.isNotEmpty() }
    val modelo = recursoAvatar(imagen) ?: imagen
    Glide.with(this)
        .load(modelo)
        .fallback(predeterminado)
        .error(predeterminado)
        .circleCrop()
        .into(this)
}
