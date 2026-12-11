package org.example.account.service

import org.example.account.repository.RoleRepository
import org.example.account.repository.UserRepository
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.jdbc.core.JdbcTemplate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@SpringBootTest
class JdbcUserDetailsServiceTest {

    @Autowired
    private lateinit var details: JdbcUserDetailsService

    @Autowired
    private lateinit var users: UserRepository

    @Autowired
    private lateinit var roles: RoleRepository

    @Autowired
    private lateinit var jdbc: JdbcTemplate

    private var adminId: Long = 0
    private var userId: Long = 0

    @BeforeEach
    fun setUp() {
        clearTables()
        adminId = users.insert("John", "Doe", "johndoe@acme.com", "hash")
        userId = users.insert("Ivan", "Ivanov", "ivanivanov@acme.com", "hash")
        grant(adminId, "ROLE_ADMINISTRATOR")
        grant(userId, "ROLE_USER")
    }

    @AfterEach
    fun tearDown() {
        clearTables()
    }

    /** payrolls first (FK to users); user_roles cascades from users. */
    private fun clearTables() {
        jdbc.update("DELETE FROM payrolls")
        jdbc.update("DELETE FROM users")
    }

    private fun grant(userId: Long, roleName: String) {
        roles.grant(userId, assertNotNull(roles.idByName(roleName)))
    }

    private fun authoritiesOf(email: String): List<String> =
        details.loadUserByUsername(email).authorities.mapNotNull { it.authority }.sorted()

    @Test
    fun `administrator gets only ROLE_ADMINISTRATOR`() {
        assertEquals(listOf("ROLE_ADMINISTRATOR"), authoritiesOf("johndoe@acme.com"))
    }

    @Test
    fun `user gets only ROLE_USER`() {
        assertEquals(listOf("ROLE_USER"), authoritiesOf("ivanivanov@acme.com"))
    }

    @Test
    fun `granted role appears on next load without restart`() {
        grant(userId, "ROLE_ACCOUNTANT")
        assertEquals(
            listOf("ROLE_ACCOUNTANT", "ROLE_USER"),
            authoritiesOf("ivanivanov@acme.com"),
        )
    }

    @Test
    fun `revoked role disappears on next load`() {
        roles.revoke(userId, assertNotNull(roles.idByName("ROLE_USER")))
        grant(userId, "ROLE_ACCOUNTANT")
        assertEquals(listOf("ROLE_ACCOUNTANT"), authoritiesOf("ivanivanov@acme.com"))
    }
}
