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
        )
    }

    private val inserter = SimpleJdbcInsert(jdbc)
        .withTableName("users")
        .usingGeneratedKeyColumns("id")

    /** Email is case insensitive: stored and compared in lowercase. */
    fun findByEmail(email: String): StoredUser? =
        jdbc.query(
            "SELECT id, name, lastname, email, password FROM users WHERE email = ?",
            rowMapper,
            email.lowercase(),
        ).firstOrNull()

    /** All users, ascending by id. */
    fun findAll(): List<StoredUser> =
        jdbc.query(
            "SELECT id, name, lastname, email, password FROM users ORDER BY id",
            rowMapper,
        )

    /** Removes the user; user_roles cascade. Payrolls must be removed first. */
    fun delete(id: Long) {
        jdbc.update("DELETE FROM users WHERE id = ?", id)
    }

    fun count(): Long = jdbc.queryForObject("SELECT COUNT(*) FROM users", Long::class.java)!!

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
