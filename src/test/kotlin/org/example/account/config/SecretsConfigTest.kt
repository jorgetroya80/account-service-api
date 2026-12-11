package org.example.account.config

import org.springframework.core.env.MapPropertySource
import org.springframework.core.env.StandardEnvironment
import org.springframework.core.io.ClassPathResource
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SecretsConfigTest {

    private val key = "server.ssl.key-store-password"
    private val placeholder = "\${SERVER_SSL_KEY_STORE_PASSWORD}"

    private fun applicationProperties(): Properties =
        Properties().apply { ClassPathResource("application.properties").inputStream.use { load(it) } }

    /** Spring environment with only the given variables; the real process environment is excluded. */
    private fun environmentWith(variables: Map<String, String>): StandardEnvironment {
        val env = StandardEnvironment()
        env.propertySources.remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME)
        env.propertySources.addLast(MapPropertySource("app", mapOf(key to placeholder)))
        env.propertySources.addLast(MapPropertySource("variables", variables))
        return env
    }

    @Test
    fun `keystore password is read from the environment placeholder, not a literal`() {
        assertEquals(placeholder, applicationProperties().getProperty(key))
    }

    @Test
    fun `unset environment variable fails to resolve, no default password`() {
        assertFailsWith<IllegalArgumentException> {
            environmentWith(emptyMap()).getProperty(key)
        }
    }

    @Test
    fun `set environment variable resolves to the password`() {
        val resolved = environmentWith(mapOf("SERVER_SSL_KEY_STORE_PASSWORD" to "s3cret-test")).getProperty(key)

        assertEquals("s3cret-test", resolved)
    }
}
