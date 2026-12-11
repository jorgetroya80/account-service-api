package org.example.account.repository

import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.RowMapper
import org.springframework.jdbc.core.simple.SimpleJdbcInsert
import org.springframework.stereotype.Repository
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset

data class StoredSecurityEvent(
    val id: Long,
    val date: Instant,
    val action: String,
    val subject: String,
    val target: String,
    val path: String,
)

@Repository
class SecurityEventRepository(private val jdbc: JdbcTemplate) {

    private val inserter = SimpleJdbcInsert(jdbc)
        .withTableName("security_events")
        .usingGeneratedKeyColumns("id")

    private val rowMapper = RowMapper { rs, _ ->
        StoredSecurityEvent(
            id = rs.getLong("id"),
            date = rs.getObject("event_date", OffsetDateTime::class.java).toInstant(),
            action = rs.getString("action"),
            subject = rs.getString("subject"),
            target = rs.getString("target"),
            path = rs.getString("path"),
        )
    }

    fun insert(date: Instant, action: String, subject: String, target: String, path: String): Long =
        inserter.executeAndReturnKey(
            mapOf(
                "event_date" to OffsetDateTime.ofInstant(date, ZoneOffset.UTC),
                "action" to action,
                "subject" to subject,
                "target" to target,
                "path" to path,
            ),
        ).toLong()

    fun findAllAscending(): List<StoredSecurityEvent> =
        jdbc.query("SELECT * FROM security_events ORDER BY id ASC", rowMapper)
}
