package mx.com.gourmeet.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AvatarUsuarioTest {
    @Test fun resuelveNombresDeRegistro() {
        assertEquals(R.drawable.ic_usuario_2, recursoAvatar("ic_usuario_2.png"))
        assertEquals(R.drawable.ic_usuario_f4, recursoAvatar(" ic_usuario_f4.PNG "))
        assertEquals(R.drawable.ic_usuario_1, recursoAvatar("ic_usuario_1"))
    }

    @Test fun respetaFotosExternasYValoresAusentes() {
        listOf(null, "", "avatar1.png", "ic_usuario_99.png", "https://example.test/ic_usuario_2.png")
            .forEach { assertNull(recursoAvatar(it)) }
    }
}
