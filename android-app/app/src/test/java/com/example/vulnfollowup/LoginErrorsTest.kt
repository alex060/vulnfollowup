package com.example.vulnfollowup

import com.example.vulnfollowup.data.errorMessageFor
import org.junit.Assert.assertTrue
import org.junit.Test

class LoginErrorsTest {
    @Test
    fun credencialesIncorrectasMuestranMensajeClaro() {
        assertTrue(errorMessageFor(401).contains("incorrectos"))
    }

    @Test
    fun sinRespuestaDelServidorExplicaQueNoHayConexion() {
        assertTrue(errorMessageFor(0).contains("No se puede conectar"))
    }

    @Test
    fun otroCodigoIncluyeElNumero() {
        assertTrue(errorMessageFor(500).contains("500"))
    }
}
