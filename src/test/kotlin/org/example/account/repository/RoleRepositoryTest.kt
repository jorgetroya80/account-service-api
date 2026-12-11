package org.example.account.repository

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.core.io.ClassPathResource
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator
import javax.sql.DataSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@SpringBootTest
class RoleRepositoryTest {

    @Autowired
    private lateinit var roles: RoleRepository

    @Autowired
    private lateinit var users: UserRepository

    @Autowired
    private lateinit var jdbc: JdbcTemplate

    @Autowired
    private lateinit var dataSource: DataSource

    private var johnId: Long = 0
    private var janeId: Long = 0

    @BeforeEach
    fun setUp() {
        clearTables()
        johnId = users.insert("John", "Doe", "johndoe@acme.com", "hash")
        janeId = users.insert("Jane", "Roe", "janeroe@acme.com", "hash")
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

    @Test
    fun `startup seeds the four roles`() {
        assertNotNull(roles.idByName("ROLE_ADMINISTRATOR"))
        assertNotNull(roles.idByName("ROLE_ACCOUNTANT"))
        assertNotNull(roles.idByName("ROLE_USER"))
        assertNotNull(roles.idByName("ROLE_AUDITOR"))
        assertEquals(4, jdbc.queryForObject("SELECT COUNT(*) FROM roles", Int::class.java))
    }

    @Test
    fun `rerunning the schema script does not duplicate roles`() {
        grant(johnId, "ROLE_USER")

        ResourceDatabasePopulator(ClassPathResource("schema.sql")).execute(dataSource)

        assertEquals(4, jdbc.queryForObject("SELECT COUNT(*) FROM roles", Int::class.java))
        assertEquals(listOf("ROLE_USER"), roles.roleNamesOf(johnId))
    }

    @Test
    fun `duplicate role name is rejected by unique constraint`() {
        assertFailsWith<DataIntegrityViolationException> {
            jdbc.update("INSERT INTO roles (name) VALUES (?)", "ROLE_USER")
        }
    }

    @Test
    fun `unknown role name has no id`() {
        assertNull(roles.idByName("ROLE_NOBODY"))
    }

    @Test
    fun `roleNamesOf returns names sorted ascending`() {
        grant(johnId, "ROLE_USER")
        grant(johnId, "ROLE_ACCOUNTANT")

        assertEquals(listOf("ROLE_ACCOUNTANT", "ROLE_USER"), roles.roleNamesOf(johnId))
    }

    @Test
    fun `user without roles has an empty list`() {
        assertEquals(emptyList(), roles.roleNamesOf(johnId))
    }

    @Test
    fun `granting the same role twice stores one row`() {
        grant(johnId, "ROLE_USER")
        grant(johnId, "ROLE_USER")

        assertEquals(listOf("ROLE_USER"), roles.roleNamesOf(johnId))
    }

    @Test
    fun `revoke returns 1 when the role was held and 0 otherwise`() {
        grant(johnId, "ROLE_USER")
        val userRole = assertNotNull(roles.idByName("ROLE_USER"))
        val accountantRole = assertNotNull(roles.idByName("ROLE_ACCOUNTANT"))

        assertEquals(1, roles.revoke(johnId, userRole))
        assertEquals(0, roles.revoke(johnId, accountantRole))
        assertEquals(emptyList(), roles.roleNamesOf(johnId))
    }

    @Test
    fun `roles are per user`() {
        grant(johnId, "ROLE_ACCOUNTANT")
        grant(janeId, "ROLE_USER")

        assertEquals(listOf("ROLE_ACCOUNTANT"), roles.roleNamesOf(johnId))
        assertEquals(listOf("ROLE_USER"), roles.roleNamesOf(janeId))
    }

    @Test
    fun `deleting a user removes its role rows`() {
        grant(johnId, "ROLE_USER")
        grant(johnId, "ROLE_ACCOUNTANT")

        jdbc.update("DELETE FROM users WHERE id = ?", johnId)

        assertEquals(
            0,
            jdbc.queryForObject("SELECT COUNT(*) FROM user_roles WHERE user_id = ?", Int::class.java, johnId),
        )
    }

    @Test
    fun `granting a role to an unknown user is rejected by foreign key`() {
        val userRole = assertNotNull(roles.idByName("ROLE_USER"))

        assertFailsWith<DataIntegrityViolationException> {
            roles.grant(999_999L, userRole)
        }
    }
}
