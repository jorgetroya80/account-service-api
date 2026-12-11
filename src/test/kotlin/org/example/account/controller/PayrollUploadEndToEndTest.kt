package org.example.account.controller

import org.example.account.support.ApiEndToEndTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PayrollUploadEndToEndTest : ApiEndToEndTest() {

    private val path = "/api/acct/payments"

    private fun assertBadRequestBody(body: Map<*, *>, expectedMessages: List<String> = emptyList()) {
        assertNotNull(body["timestamp"])
        assertEquals(400, body["status"])
        assertEquals("Bad Request", body["error"])
        assertEquals(path, body["path"])
        val message = body["message"] as String
        assertTrue(message.isNotBlank())
        expectedMessages.forEach { assertTrue(message.contains(it), "message '$message' missing '$it'") }
    }

    private fun threeJohnPayments() = """
        [
            {"employee": "johndoe@acme.com", "period": "01-2021", "salary": 123456},
            {"employee": "johndoe@acme.com", "period": "02-2021", "salary": 123456},
            {"employee": "johndoe@acme.com", "period": "03-2021", "salary": 123456}
        ]
    """

    @Test
    fun `example 1 - valid batch is stored and answered with 200`() {
        signupJohnAsUser()

        val response = postPayments(threeJohnPayments())

        assertEquals(200, response.statusCode())
        assertEquals("Added successfully!", parse(response.body())["status"])
        assertEquals(3, payrollCount())
    }

    @Test
    fun `example 2 - negative salary and wrong period return 400 with both messages and store nothing`() {
        signupJohnAsUser()

        val response = postPayments(
            """
            [
                {"employee": "johndoe@acme.com", "period": "01-2021", "salary": -1},
                {"employee": "johndoe@acme.com", "period": "13-2021", "salary": 123456},
                {"employee": "johndoe@acme.com", "period": "03-2021", "salary": 123456}
            ]
            """,
        )

        assertEquals(400, response.statusCode())
        assertBadRequestBody(
            parse(response.body()),
            listOf("payments[0].salary: Salary must be non negative!", "payments[1].period: Wrong date!"),
        )
        assertEquals(0, payrollCount())
    }

    @Test
    fun `example 3 - same employee and period twice in one request returns 400 and stores nothing`() {
        signupJohnAsUser()

        val response = postPayments(
            """
            [
                {"employee": "johndoe@acme.com", "period": "01-2021", "salary": 123456},
                {"employee": "johndoe@acme.com", "period": "01-2021", "salary": 123456}
            ]
            """,
        )

        assertEquals(400, response.statusCode())
        assertBadRequestBody(parse(response.body()))
        assertEquals(0, payrollCount())
    }

    @Test
    fun `pair already stored returns 400 and the batch is not partially written`() {
        signupJohnAsUser()
        assertEquals(200, postPayments("""[{"employee": "johndoe@acme.com", "period": "01-2021", "salary": 1}]""").statusCode())

        val response = postPayments(
            """
            [
                {"employee": "johndoe@acme.com", "period": "02-2021", "salary": 2},
                {"employee": "johndoe@acme.com", "period": "01-2021", "salary": 3}
            ]
            """,
        )

        assertEquals(400, response.statusCode())
        assertBadRequestBody(parse(response.body()), listOf("payments[1].period"))
        assertEquals(1, payrollCount(), "only the earlier payroll remains")
    }

    @Test
    fun `unknown employee returns 400 and the valid items in the batch are not stored`() {
        signupJohnAsUser()

        val response = postPayments(
            """
            [
                {"employee": "johndoe@acme.com", "period": "01-2021", "salary": 1},
                {"employee": "nobody@acme.com", "period": "01-2021", "salary": 2}
            ]
            """,
        )

        assertEquals(400, response.statusCode())
        assertBadRequestBody(parse(response.body()), listOf("payments[1].employee"))
        assertEquals(0, payrollCount())
    }

    @Test
    fun `employee email is matched case-insensitively`() {
        signupJohnAsUser("JohnDoe@acme.com")

        val response = postPayments(
            """[{"employee": "JOHNDOE@ACME.COM", "period": "01-2021", "salary": 1}]""",
        )

        assertEquals(200, response.statusCode())
        assertEquals(1, payrollCount())
    }

    @Test
    fun `zero salary is accepted`() {
        signupJohnAsUser()

        val response = postPayments("""[{"employee": "johndoe@acme.com", "period": "01-2021", "salary": 0}]""")

        assertEquals(200, response.statusCode())
    }

    @Test
    fun `missing fields return 400`() {
        signupJohnAsUser()

        val response = postPayments(
            """[{"employee": "johndoe@acme.com", "period": "01-2021"}]""",
        )

        assertEquals(400, response.statusCode())
        assertBadRequestBody(parse(response.body()), listOf("payments[0].salary"))
        assertEquals(0, payrollCount())
    }

    @Test
    fun `blank employee returns 400`() {
        signupJohnAsUser()

        val response = postPayments("""[{"employee": " ", "period": "01-2021", "salary": 1}]""")

        assertEquals(400, response.statusCode())
        assertBadRequestBody(parse(response.body()), listOf("payments[0].employee"))
    }

    @Test
    fun `empty array returns 400`() {
        val response = postPayments("[]")

        assertEquals(400, response.statusCode())
        assertBadRequestBody(parse(response.body()))
    }

    @Test
    fun `non-numeric salary returns 400 in the error contract`() {
        signupJohnAsUser()

        val response = postPayments("""[{"employee": "johndoe@acme.com", "period": "01-2021", "salary": "abc"}]""")

        assertEquals(400, response.statusCode())
        assertBadRequestBody(parse(response.body()))
        assertEquals(0, payrollCount())
    }

    @Test
    fun `malformed JSON returns 400 in the error contract`() {
        val response = postPayments("[{")

        assertEquals(400, response.statusCode())
        assertBadRequestBody(parse(response.body()))
    }

    @Test
    fun `a JSON object instead of an array returns 400`() {
        val response = postPayments("""{"employee": "johndoe@acme.com", "period": "01-2021", "salary": 1}""")

        assertEquals(400, response.statusCode())
        assertBadRequestBody(parse(response.body()))
    }
}
