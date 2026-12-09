package org.example.account.service

import org.example.account.dto.PaymentRequest
import org.example.account.repository.PayrollRepository
import org.example.account.repository.UserRepository
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.mockito.ArgumentMatchers.anyInt
import org.mockito.ArgumentMatchers.anyLong
import org.mockito.Mockito
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean
import org.springframework.jdbc.core.JdbcTemplate
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

@SpringBootTest
class PayrollServiceUploadTest {

    @Autowired
    private lateinit var payrollService: PayrollService

    @Autowired
    private lateinit var users: UserRepository

    @Autowired
    private lateinit var jdbc: JdbcTemplate

    @MockitoSpyBean
    private lateinit var payrolls: PayrollRepository

    @BeforeEach
    fun setUp() {
        clearTables()
        users.insert("John", "Doe", "johndoe@acme.com", "hash")
        users.insert("Jane", "Roe", "janeroe@acme.com", "hash")
    }

    @AfterEach
    fun tearDown() {
        clearTables()
    }

    private fun clearTables() {
        jdbc.update("DELETE FROM payrolls")
        jdbc.update("DELETE FROM users")
    }

    private fun count(): Int = jdbc.queryForObject("SELECT COUNT(*) FROM payrolls", Int::class.java)!!

    @Test
    fun `valid batch stores every item`() {
        payrollService.upload(
            listOf(
                PaymentRequest("johndoe@acme.com", "01-2021", 100),
                PaymentRequest("johndoe@acme.com", "02-2021", 200),
                PaymentRequest("janeroe@acme.com", "01-2021", 300),
            ),
        )

        assertEquals(3, count())
    }

    @Test
    fun `failure on second insert rolls back the first insert`() {
        val calls = AtomicInteger()
        Mockito.doAnswer { invocation ->
            if (calls.incrementAndGet() == 2) throw IllegalStateException("disk full")
            invocation.callRealMethod()
        }.`when`(payrolls).insert(anyLong(), anyInt(), anyInt(), anyLong())

        assertFailsWith<IllegalStateException> {
            payrollService.upload(
                listOf(
                    PaymentRequest("johndoe@acme.com", "01-2021", 100),
                    PaymentRequest("johndoe@acme.com", "02-2021", 200),
                    PaymentRequest("johndoe@acme.com", "03-2021", 300),
                ),
            )
        }

        assertEquals(0, count(), "batch must be all-or-nothing")
    }
}
