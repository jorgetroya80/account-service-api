package org.example.account.repository

import org.example.account.exception.UserExistException
import org.springframework.dao.DuplicateKeyException
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.RowMapper
import org.springframework.jdbc.core.simple.SimpleJdbcInsert
import org.springframework.stereotype.Repository

data class StoredUser(
    val id: Long,
    val name: String,
    val lastname: String,
    val email: String,
    val passwordHash: String,
    val failedAttempts: Int = 0,
    val locked: Boolean = false,
)

@Repository
class UserRepository(private val jdbc: JdbcTemplate) {

    private val rowMapper = RowMapper { rs, _ ->
        StoredUser(
            id = rs.getLong("id"),
            name = rs.getString("name"),
            lastname = rs.getString("lastname"),
            email = rs.getString("email"),
            passwordHash = rs.getString("password"),
            failedAttempts = rs.getInt("failed_attempts"),
            locked = rs.getBoolean("locked"),
        )
    }

    private val inserter = SimpleJdbcInsert(jdbc)
        .withTableName("users")
        .usingColumns("name", "lastname", "email", "password")
        .usingGeneratedKeyColumns("id")

    /** Email is case insensitive: stored and compared in lowercase. */
    fun findByEmail(email: String): StoredUser? =
        jdbc.query(
            "SELECT id, name, lastname, email, password, failed_attempts, locked FROM users WHERE email = ?",
            rowMapper,
            email.lowercase(),
        ).firstOrNull()

    /** All users, ascending by id. */
    fun findAll(): List<StoredUser> =
        jdbc.query(
            "SELECT id, name, lastname, email, password, failed_attempts, locked FROM users ORDER BY id",
            rowMapper,
        )

    /** Removes the user; user_roles cascade. Payrolls must be removed first. */
    fun delete(id: Long) {
        jdbc.update("DELETE FROM users WHERE id = ?", id)
    }

    fun count(): Long = jdbc.queryForObject("SELECT COUNT(*) FROM users", Long::class.java)!!

    /** Adds one failed login. Returns the new count. */
    fun incrementFailedAttempts(id: Long): Int {
        jdbc.update("UPDATE users SET failed_attempts = failed_attempts + 1 WHERE id = ?", id)
        return jdbc.queryForObject("SELECT failed_attempts FROM users WHERE id = ?", Int::class.java, id)!!
    }

    fun resetFailedAttempts(id: Long) {
        jdbc.update("UPDATE users SET failed_attempts = 0 WHERE id = ?", id)
    }

    fun setLocked(id: Long, locked: Boolean) {
        jdbc.update("UPDATE users SET locked = ? WHERE id = ?", locked, id)
    }

    fun updatePassword(id: Long, passwordHash: String) {
        jdbc.update("UPDATE users SET password = ? WHERE id = ?", passwordHash, id)
    }

    /** Returns generated id. Unique constraint on email guards races. */
    fun insert(name: String, lastname: String, email: String, passwordHash: String): Long =
        try {
            inserter.executeAndReturnKey(
                mapOf(
                    "name" to name,
                    "lastname" to lastname,
                    "email" to email.lowercase(),
                    "password" to passwordHash,
                ),
            ).toLong()
        } catch (e: DuplicateKeyException) {
            throw UserExistException()
        }
}
