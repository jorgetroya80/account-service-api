package org.example.account.repository

import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.RowMapper
import org.springframework.stereotype.Repository

data class StoredPayroll(
    val userId: Long,
    val year: Int,
    val month: Int,
    val salaryCents: Long,
)

@Repository
class PayrollRepository(private val jdbc: JdbcTemplate) {

    private val rowMapper = RowMapper { rs, _ ->
        StoredPayroll(
            userId = rs.getLong("user_id"),
            year = rs.getInt("period_year"),
            month = rs.getInt("period_month"),
            salaryCents = rs.getLong("salary_cents"),
        )
    }

    fun insert(userId: Long, year: Int, month: Int, salaryCents: Long) {
        jdbc.update(
            "INSERT INTO payrolls (user_id, period_year, period_month, salary_cents) VALUES (?, ?, ?, ?)",
            userId, year, month, salaryCents,
        )
    }

    fun findOne(userId: Long, year: Int, month: Int): StoredPayroll? =
        jdbc.query(
            "SELECT user_id, period_year, period_month, salary_cents FROM payrolls " +
                "WHERE user_id = ? AND period_year = ? AND period_month = ?",
            rowMapper,
            userId, year, month,
        ).firstOrNull()

    fun updateSalary(userId: Long, year: Int, month: Int, salaryCents: Long): Int =
        jdbc.update(
            "UPDATE payrolls SET salary_cents = ? WHERE user_id = ? AND period_year = ? AND period_month = ?",
            salaryCents, userId, year, month,
        )

    fun deleteAllForUser(userId: Long) {
        jdbc.update("DELETE FROM payrolls WHERE user_id = ?", userId)
    }

    fun findAllByUserNewestFirst(userId: Long): List<StoredPayroll> =
        jdbc.query(
            "SELECT user_id, period_year, period_month, salary_cents FROM payrolls " +
                "WHERE user_id = ? ORDER BY period_year DESC, period_month DESC",
            rowMapper,
            userId,
        )
}
