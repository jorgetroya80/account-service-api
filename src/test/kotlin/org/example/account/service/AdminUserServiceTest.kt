package org.example.account.service

import org.example.account.repository.UserRepository
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.jdbc.core.JdbcTemplate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@SpringBootTest
class AdminUserServiceTest {

    @Autowired
    private lateinit var admin: AdminUserService

    @Autowired
    private lateinit var users: UserRepository

    @Autowired
    private lateinit var jdbc: JdbcTemplate

    @BeforeEach
    fun clear() {
        jdbc.update("DELETE FROM payrolls")
        jdbc.update("DELETE FROM users")
    }

    @Test
    fun `list is empty when there are no users`() {
        assertEquals(emptyList(), admin.list())
    }

    @Test
    fun `list returns users in id order with their roles`() {
        val first = users.insert("John", "Doe", "johndoe@acme.com", "hash")
        val second = users.insert("Ivan", "Ivanov", "ivanivanov@acme.com", "hash")

        val listed = admin.list()

        assertEquals(listOf(first, second), listed.map { it.id })
        assertTrue(listed.all { it.roles.isEmpty() })
    }
}
