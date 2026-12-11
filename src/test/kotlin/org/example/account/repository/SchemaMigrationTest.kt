package org.example.account.repository

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.core.io.ClassPathResource
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator
import javax.sql.DataSource
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Simulates users created before roles existed, then re-runs schema.sql
 * (what startup does) and checks the migration.
 */
@SpringBootTest
class SchemaMigrationTest {

    @Autowired
    private lateinit var users: UserRepository

    @Autowired
    private lateinit var roles: RoleRepository

    @Autowired
    private lateinit var jdbc: JdbcTemplate

    @Autowired
    private lateinit var dataSource: DataSource

    @BeforeEach
    fun setUp() = clearTables()

    @AfterEach
    fun tearDown() = clearTables()

    private fun clearTables() {
        jdbc.update("DELETE FROM payrolls")
        jdbc.update("DELETE FROM users")
    }

    private fun runSchema() {
        ResourceDatabasePopulator(ClassPathResource("schema.sql")).execute(dataSource)
    }

    private fun grant(userId: Long, roleName: String) {
        roles.grant(userId, roles.idByName(roleName)!!)
    }

    private fun rolesOf(email: String): List<String> {
        val id = users.findByEmail(email)!!.id
        return roles.roleNamesOf(id)
    }

    @Test
    fun `legacy users with no roles - earliest becomes administrator, others user`() {
        users.insert("John", "Doe", "johndoe@acme.com", "hash")
        users.insert("Ivan", "Ivanov", "ivanivanov@acme.com", "hash")
        users.insert("Jane", "Roe", "janeroe@acme.com", "hash")

        runSchema()

        assertEquals(listOf("ROLE_ADMINISTRATOR"), rolesOf("johndoe@acme.com"))
        assertEquals(listOf("ROLE_USER"), rolesOf("ivanivanov@acme.com"))
        assertEquals(listOf("ROLE_USER"), rolesOf("janeroe@acme.com"))
    }

    @Test
    fun `running the migration twice changes nothing`() {
        users.insert("John", "Doe", "johndoe@acme.com", "hash")
        users.insert("Ivan", "Ivanov", "ivanivanov@acme.com", "hash")
        runSchema()

        runSchema()

        assertEquals(listOf("ROLE_ADMINISTRATOR"), rolesOf("johndoe@acme.com"))
        assertEquals(listOf("ROLE_USER"), rolesOf("ivanivanov@acme.com"))
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM user_roles", Int::class.java))
    }

    @Test
    fun `when an administrator exists, roleless users get user and no new administrator`() {
        val johnId = users.insert("John", "Doe", "johndoe@acme.com", "hash")
        grant(johnId, "ROLE_ADMINISTRATOR")
        users.insert("Ivan", "Ivanov", "ivanivanov@acme.com", "hash")

        runSchema()

        assertEquals(listOf("ROLE_ADMINISTRATOR"), rolesOf("johndoe@acme.com"))
        assertEquals(listOf("ROLE_USER"), rolesOf("ivanivanov@acme.com"))
    }

    @Test
    fun `users that already have a role are left unchanged`() {
        users.insert("John", "Doe", "johndoe@acme.com", "hash")
        val ivanId = users.insert("Ivan", "Ivanov", "ivanivanov@acme.com", "hash")
        grant(ivanId, "ROLE_ACCOUNTANT")

        runSchema()

        assertEquals(listOf("ROLE_ADMINISTRATOR"), rolesOf("johndoe@acme.com"))
        assertEquals(listOf("ROLE_ACCOUNTANT"), rolesOf("ivanivanov@acme.com"))
    }

    @Test
    fun `empty database migrates without error`() {
        runSchema()

        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM user_roles", Int::class.java))
    }

    @Test
    fun `legacy users get zero failed attempts and not locked`() {
        users.insert("John", "Doe", "johndoe@acme.com", "hash")

        runSchema()

        val row = jdbc.queryForMap(
            "SELECT failed_attempts, locked FROM users WHERE email = ?", "johndoe@acme.com",
        )
        assertEquals(0, (row["FAILED_ATTEMPTS"] as Number).toInt())
        assertEquals(false, row["LOCKED"])
    }

    @Test
    fun `ROLE_AUDITOR is seeded once across repeated runs`() {
        runSchema()
        runSchema()

        assertEquals(
            1,
            jdbc.queryForObject("SELECT COUNT(*) FROM roles WHERE name = 'ROLE_AUDITOR'", Int::class.java),
        )
    }
}
