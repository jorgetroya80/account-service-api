package org.example.account.controller

import org.example.account.support.ApiEndToEndTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class PayrollCorrectionEndToEndTest : ApiEndToEndTest() {

    private val path = "/api/acct/payments"

    private fun putPayment(body: String) = putPayments(body)

    private fun assertBadRequestBody(body: Map<*, *>, expectedMessages: List<String> = emptyList()) {
        assertNotNull(body["timestamp"])
        assertEquals(400, body["status"])
        assertEquals("Bad Request", body["error"])
        assertEquals(path, body["path"])
        val message = body["message"] as String
        assertTrue(message.isNotBlank())
        expectedMessages.forEach { assertTrue(message.contains(it), "message '$message' missing '$it'") }
    }

    /** Seeds johndoe 01-2021 = 123456 through the real POST endpoint. */
    private fun seedJohnJanuary() {
        signupJohnAsUser()
        assertEquals(
            200,
            postPayments("""[{"employee": "johndoe@acme.com", "period": "01-2021", "salary": 123456}]""").statusCode(),
        )
    }

    private fun storedSalary(email: String, year: Int, month: Int): Long? =
        jdbc.queryForList(
            "SELECT p.salary_cents FROM payrolls p JOIN users u ON u.id = p.user_id " +
                "WHERE u.email = ? AND p.period_year = ? AND p.period_month = ?",
            Long::class.java,
            email, year, month,
        ).firstOrNull()

    @Test
    fun `example 4 - correction updates the stored salary and answers 200`() {
        seedJohnJanuary()

        val response = putPayment(
            """{"employee": "johndoe@acme.com", "period": "01-2021", "salary": 123457}""",
        )

        assertEquals(200, response.statusCode())
        assertEquals("Updated successfully!", parse(response.body())["status"])
        assertEquals(123457L, storedSalary("johndoe@acme.com", 2021, 1))
        assertEquals(1, payrollCount())
    }

    @Test
    fun `correction for a period that was never uploaded returns 400 and creates nothing`() {
        seedJohnJanuary()

        val response = putPayment(
            """{"employee": "johndoe@acme.com", "period": "02-2021", "salary": 100}""",
        )

        assertEquals(400, response.statusCode())
        assertBadRequestBody(parse(response.body()), listOf("not found"))
        assertEquals(1, payrollCount())
        assertEquals(null, storedSalary("johndoe@acme.com", 2021, 2))
    }

    @Test
    fun `negative salary returns 400 and leaves the stored value unchanged`() {
        seedJohnJanuary()

        val response = putPayment(
            """{"employee": "johndoe@acme.com", "period": "01-2021", "salary": -1}""",
        )

        assertEquals(400, response.statusCode())
        assertBadRequestBody(parse(response.body()), listOf("salary: Salary must be non negative!"))
        assertEquals(123456L, storedSalary("johndoe@acme.com", 2021, 1))
    }

    @Test
    fun `unknown employee returns 400`() {
        seedJohnJanuary()

        val response = putPayment(
            """{"employee": "nobody@acme.com", "period": "01-2021", "salary": 1}""",
        )

        assertEquals(400, response.statusCode())
        assertBadRequestBody(parse(response.body()), listOf("employee: user not found!"))
        assertEquals(123456L, storedSalary("johndoe@acme.com", 2021, 1))
    }

    @Test
    fun `invalid period returns 400`() {
        seedJohnJanuary()

        val response = putPayment(
            """{"employee": "johndoe@acme.com", "period": "13-2021", "salary": 1}""",
        )

        assertEquals(400, response.statusCode())
        assertBadRequestBody(parse(response.body()), listOf("period: Wrong date!"))
        assertEquals(123456L, storedSalary("johndoe@acme.com", 2021, 1))
    }

    @Test
    fun `missing salary returns 400`() {
        seedJohnJanuary()

        val response = putPayment("""{"employee": "johndoe@acme.com", "period": "01-2021"}""")

        assertEquals(400, response.statusCode())
        assertBadRequestBody(parse(response.body()), listOf("salary: must not be null!"))
    }

    @Test
    fun `malformed body returns 400 in the error contract`() {
        val response = putPayment("{")

        assertEquals(400, response.statusCode())
        assertBadRequestBody(parse(response.body()))
    }

    @Test
    fun `correction without authentication returns 401`() {
        seedJohnJanuary()

        val response = putPayments(
            """{"employee": "johndoe@acme.com", "period": "01-2021", "salary": 5}""",
            authorization = "",
        )

        assertEquals(401, response.statusCode())
    }

    @Test
    fun `correction as a User returns 403`() {
        seedJohnJanuary()

        val response = putPayments(
            """{"employee": "johndoe@acme.com", "period": "01-2021", "salary": 5}""",
            authorization = basic("johndoe@acme.com", JOHN_PASSWORD),
        )

        assertEquals(403, response.statusCode())
    }
}
