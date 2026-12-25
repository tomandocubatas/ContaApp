package com.contaapp.android.core.network

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.net.UnknownServiceException
import javax.net.ssl.SSLHandshakeException

class NetworkErrorMappingTest {
    @Test
    fun mapsCommonNetworkExceptionsToFriendlySpanishMessages() {
        assertTrue(friendlyNetworkMessage(UnknownHostException("bad.host")).contains("No se encuentra el servidor"))
        assertTrue(friendlyNetworkMessage(SocketTimeoutException("timeout")).contains("tardó demasiado"))
        assertTrue(friendlyNetworkMessage(ConnectException("refused")).contains("No se pudo conectar"))
        assertTrue(friendlyNetworkMessage(SSLHandshakeException("cert")).contains("certificado HTTPS"))
        assertTrue(friendlyNetworkMessage(UnknownServiceException("CLEARTEXT")).contains("HTTPS"))
        assertTrue(friendlyNetworkMessage(IOException("")).contains("Error de conexión"))
    }
}
