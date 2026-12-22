package mx.com.gourmeet.app

import org.junit.Assert.assertEquals
import org.junit.Test

class NotificacionVisualTest {
    @Test fun soloElPermisoDelServidorSobreUnaInvitacionPendienteHabilitaLasAcciones() {
        val fila = NotificacionVisual(1, "HOGAR_INVITACION", 0L, true, "pendiente", "", null, "", null, 2)
        assertEquals(false, fila.admiteRespuesta)
        val autorizada = fila.copy(puedeResponder = true)
        assertEquals(true, autorizada.admiteRespuesta)
        assertEquals(false, autorizada.copy(estadoInvitacion = "aceptada").admiteRespuesta)
        assertEquals(false, autorizada.copy(tipo = "ACTIVIDAD").admiteRespuesta)
    }

    @Test fun clasificaPorTipoSinCambiarElEstadoDeLectura() {
        val aviso = NotificacionVisual(
            id = 1, tipo = "HOGAR_INVITACION", fechaMillis = 0L, leida = false,
            estadoInvitacion = "pendiente", remitente = "", hogar = null,
            mensaje = "", foto = null, miembroId = null
        )
        assertEquals("sistema", aviso.categoria)
        assertEquals("sistema", aviso.copy(leida = true).categoria)
        assertEquals("sistema", aviso.copy(tipo = "HOGAR_RESPUESTA").categoria)
        assertEquals("actividad", aviso.copy(tipo = "ACTIVIDAD").categoria)
        assertEquals("actividad", aviso.copy(tipo = "actividad_receta").categoria)
    }
}
