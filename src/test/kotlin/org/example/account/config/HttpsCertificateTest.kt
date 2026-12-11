package org.example.account.config

import org.springframework.core.io.ClassPathResource
import java.security.KeyStore
import java.security.cert.X509Certificate
import javax.naming.ldap.LdapName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HttpsCertificateTest {

    private val password: CharArray by lazy {
        (System.getenv("SERVER_SSL_KEY_STORE_PASSWORD")
            ?: error("SERVER_SSL_KEY_STORE_PASSWORD is not set. Generate the keystore first (see constitution, Technology constraints)."))
            .toCharArray()
    }

    private fun keystore(): KeyStore {
        val resource = ClassPathResource("keystore/service.p12")
        check(resource.exists()) {
            "Missing src/main/resources/keystore/service.p12. Generate it locally (see constitution, Technology constraints)."
        }
        return KeyStore.getInstance("PKCS12").apply {
            resource.inputStream.use { load(it, password) }
        }
    }

    @Test
    fun `keystore loads as PKCS12 with the configured password`() {
        assertEquals("PKCS12", keystore().type)
    }

    @Test
    fun `alias accountant_service holds a private key`() {
        assertTrue(keystore().isKeyEntry("accountant_service"))
    }

    @Test
    fun `certificate subject common name is accountant_service`() {
        val cert = keystore().getCertificate("accountant_service") as X509Certificate
        val cn = LdapName(cert.subjectX500Principal.name).rdns.single { it.type.equals("CN", ignoreCase = true) }.value
        assertEquals("accountant_service", cn)
    }
}
