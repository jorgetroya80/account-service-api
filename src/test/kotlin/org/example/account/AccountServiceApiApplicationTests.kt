package org.example.account

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.context.SpringBootTest
import kotlin.test.assertEquals

@SpringBootTest
class AccountServiceApiApplicationTests {

    @Value("\${server.port}")
    private lateinit var serverPort: String

    @Test
    fun contextLoads() {
    }

    @Test
    fun `application is configured to run on port 28852`() {
        assertEquals("28852", serverPort)
    }

}
