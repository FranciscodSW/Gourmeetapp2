package mx.com.gourmeet.app

import org.junit.Assert.assertEquals
import org.junit.Test

class ContadorAvisosTest {
    @Test fun contadorOcultoSinAvisos() = assertEquals("", cantidadAvisos(emptyList()))
    @Test fun noDuplicaIdentificadores() = assertEquals("1", cantidadAvisos(listOf(7, 7)))
    @Test fun cuentaVarios() = assertEquals("3", cantidadAvisos(listOf(1, 2, 3)))
    @Test fun limite() = assertEquals("99", cantidadAvisos((1..99).toList()))
    @Test fun superaLimite() = assertEquals("99+", cantidadAvisos((1..100).toList()))
}
