package org.example.account.support

import org.springframework.core.io.ClassPathResource
import java.net.http.HttpClient
import java.security.KeyStore
import java.security.cert.Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLParameters
import javax.net.ssl.TrustManagerFactory

/**
 * HTTP client for tests. Trusts only the certificate in the local keystore, so the
 * chain is verified against that certificate. Hostname checking is off: the
 * certificate CN is `accountant_service`, not `localhost`.
 */
object TlsTestClient {

    const val ALIAS = "accountant_service"

    fun keystore(): KeyStore {
        val password = (System.getenv("SERVER_SSL_KEY_STORE_PASSWORD")
            ?: error("SERVER_SSL_KEY_STORE_PASSWORD is not set. Generate the keystore first (see constitution, Technology constraints)."))
            .toCharArray()
        val resource = ClassPathResource("keystore/service.p12")
        check(resource.exists()) {
            "Missing src/main/resources/keystore/service.p12. Generate it locally (see constitution, Technology constraints)."
        }
        return KeyStore.getInstance("PKCS12").apply { resource.inputStream.use { load(it, password) } }
    }

    fun certificate(): Certificate = keystore().getCertificate(ALIAS)

    fun httpClient(): HttpClient {
        val trust = KeyStore.getInstance(KeyStore.getDefaultType()).apply {
            load(null, null)
            setCertificateEntry(ALIAS, certificate())
        }
        val trustManagers = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
            .apply { init(trust) }.trustManagers
        val context = SSLContext.getInstance("TLS").apply { init(null, trustManagers, null) }
        return HttpClient.newBuilder()
            .sslContext(context)
            .sslParameters(SSLParameters())
            .build()
    }
}
