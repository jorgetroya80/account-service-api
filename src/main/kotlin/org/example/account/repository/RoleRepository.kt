package org.example.account.repository

import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.RowMapper
import org.springframework.stereotype.Repository

@Repository
class RoleRepository(private val jdbc: JdbcTemplate) {

    private val idMapper = RowMapper { rs, _ -> rs.getLong("id") }

    fun idByName(name: String): Long? =
        jdbc.query("SELECT id FROM roles WHERE name = ?", idMapper, name).firstOrNull()

    /** Role names held by [userId], ascending. Empty when none. */
    fun roleNamesOf(userId: Long): List<String> =
        jdbc.query(
            "SELECT r.name FROM user_roles ur JOIN roles r ON r.id = ur.role_id " +
                "WHERE ur.user_id = ? ORDER BY r.name",
            RowMapper { rs, _ -> rs.getString("name") },
            userId,
        )

    /** Idempotent: granting a held role changes nothing. */
    fun grant(userId: Long, roleId: Long) {
        jdbc.update(
            "MERGE INTO user_roles (user_id, role_id) KEY (user_id, role_id) VALUES (?, ?)",
            userId, roleId,
        )
    }

    /** Returns 1 when the role was held, 0 otherwise. */
    fun revoke(userId: Long, roleId: Long): Int =
        jdbc.update("DELETE FROM user_roles WHERE user_id = ? AND role_id = ?", userId, roleId)
}
