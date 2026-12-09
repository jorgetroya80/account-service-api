package org.example.account.repository

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.jdbc.core.JdbcTemplate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

@SpringBootTest
class PayrollRepositoryTest {

    @Autowired
    private lateinit var payrolls: PayrollRepository

    @Autowired
    private lateinit var users: UserRepository

    @Autowired
    private lateinit var jdbc: JdbcTemplate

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

    /** payrolls first: it references users via foreign key. */
    private fun clearTables() {
        jdbc.update("DELETE FROM payrolls")
        jdbc.update("DELETE FROM users")
    }

    @Test
    fun `insert then findOne returns the stored payroll`() {
        payrolls.insert(johnId, 2021, 1, 123456)

        assertEquals(
            StoredPayroll(userId = johnId, year = 2021, month = 1, salaryCents = 123456),
            payrolls.findOne(johnId, 2021, 1),
        )
    }

    @Test
    fun `findOne returns null when pair is not stored`() {
        assertNull(payrolls.findOne(johnId, 2021, 1))
    }

    @Test
    fun `same employee and period twice is rejected by unique constraint`() {
        payrolls.insert(johnId, 2021, 1, 100)

        assertFailsWith<DataIntegrityViolationException> {
            payrolls.insert(johnId, 2021, 1, 200)
        }
    }

    @Test
    fun `same period for different employees is allowed`() {
        payrolls.insert(johnId, 2021, 1, 100)
        payrolls.insert(janeId, 2021, 1, 200)

        assertEquals(200L, payrolls.findOne(janeId, 2021, 1)?.salaryCents)
    }

    @Test
    fun `negative salary is rejected by check constraint`() {
        assertFailsWith<DataIntegrityViolationException> {
            payrolls.insert(johnId, 2021, 1, -1)
        }
    }

    @Test
    fun `payroll for unknown user is rejected by foreign key`() {
        assertFailsWith<DataIntegrityViolationException> {
            payrolls.insert(999_999L, 2021, 1, 100)
        }
    }

    @Test
    fun `findAllByUserNewestFirst orders by year then month descending`() {
        payrolls.insert(johnId, 2021, 1, 1)
        payrolls.insert(johnId, 2021, 3, 3)
        payrolls.insert(johnId, 2020, 12, 4)
        payrolls.insert(johnId, 2021, 2, 2)
        payrolls.insert(janeId, 2021, 9, 9)

        assertEquals(
            listOf(
                StoredPayroll(johnId, 2021, 3, 3),
                StoredPayroll(johnId, 2021, 2, 2),
                StoredPayroll(johnId, 2021, 1, 1),
                StoredPayroll(johnId, 2020, 12, 4),
            ),
            payrolls.findAllByUserNewestFirst(johnId),
        )
    }

    @Test
    fun `findAllByUserNewestFirst is empty when user has no payroll`() {
        assertEquals(emptyList(), payrolls.findAllByUserNewestFirst(johnId))
    }

    @Test
    fun `updateSalary changes stored value and returns 1`() {
        payrolls.insert(johnId, 2021, 1, 123456)

        assertEquals(1, payrolls.updateSalary(johnId, 2021, 1, 123457))
        assertEquals(123457L, payrolls.findOne(johnId, 2021, 1)?.salaryCents)
    }

    @Test
    fun `updateSalary returns 0 and writes nothing when pair is missing`() {
        assertEquals(0, payrolls.updateSalary(johnId, 2021, 1, 100))
        assertNull(payrolls.findOne(johnId, 2021, 1))
    }
}
