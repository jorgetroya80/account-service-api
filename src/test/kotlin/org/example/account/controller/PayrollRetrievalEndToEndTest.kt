package org.example.account.controller

import org.example.account.support.ApiEndToEndTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PayrollRetrievalEndToEndTest : ApiEndToEndTest() {

    private val path = "/api/empl/payment"

    private fun seedJohn(vararg periods: Pair<String, Long>) {
        signupJohnAsUser()
        periods.forEach { (period, salary) ->
            val response = postPayments(
                """[{"employee": "johndoe@acme.com", "period": "$period", "salary": $salary}]""",
            )
            assertEquals(200, response.statusCode(), "seed $period failed: ${response.body()}")
        }
    }

    private fun seedJane(vararg periods: Pair<String, Long>) {
        postSignup(signupBody("janeroe@acme.com", JOHN_PASSWORD, name = "Jane", lastname = "Roe"))
        periods.forEach { (period, salary) ->
            postPayments(
                """[{"employee": "janeroe@acme.com", "period": "$period", "salary": $salary}]""",
            )
        }
    }

    private fun johnAuth() = basic("johndoe@acme.com", JOHN_PASSWORD)

    private fun parseList(body: String): List<*> = json.readValue(body, List::class.java)

    private fun assertBadRequestBody(body: Map<*, *>) {
        assertNotNull(body["timestamp"])
        assertEquals(400, body["status"])
        assertEquals("Bad Request", body["error"])
        assertEquals(path, body["path"])
        assertTrue((body["message"] as String).isNotBlank())
    }

    @Test
    fun `example 5 - period query returns the matching payroll`() {
        seedJohn("01-2021" to 123456L)

        val response = get("$path?period=01-2021", johnAuth())

        assertEquals(200, response.statusCode())
        assertEquals(
            mapOf(
                "name" to "John",
                "lastname" to "Doe",
                "period" to "January-2021",
                "salary" to "1234 dollar(s) 56 cent(s)",
            ),
            parse(response.body()),
        )
    }

    @Test
    fun `example 6 - no period returns every payroll newest first`() {
        seedJohn("01-2021" to 123456L, "02-2021" to 123456L, "03-2021" to 123456L)

        val response = get(path, johnAuth())

        assertEquals(200, response.statusCode())
        val periods = parseList(response.body()).map { (it as Map<*, *>)["period"] }
        assertEquals(listOf("March-2021", "February-2021", "January-2021"), periods)
        parseList(response.body()).forEach {
            assertEquals("1234 dollar(s) 56 cent(s)", (it as Map<*, *>)["salary"])
        }
    }

    @Test
    fun `history orders by year before month`() {
        seedJohn("01-2021" to 1L, "12-2020" to 2L, "11-2021" to 3L)

        val periods = parseList(get(path, johnAuth()).body()).map { (it as Map<*, *>)["period"] }

        assertEquals(listOf("November-2021", "January-2021", "December-2020"), periods)
    }

    @Test
    fun `no period and no payroll returns an empty array`() {
        signupJohnAsUser()

        val response = get(path, johnAuth())

        assertEquals(200, response.statusCode())
        assertEquals(emptyList<Any>(), parseList(response.body()))
    }

    @Test
    fun `valid period with no payroll returns an empty object`() {
        seedJohn("01-2021" to 1L)

        val response = get("$path?period=05-2021", johnAuth())

        assertEquals(200, response.statusCode())
        assertEquals(emptyMap<String, Any>(), parse(response.body()))
    }

    @Test
    fun `example 7 - period 13-2021 returns 400 in the error contract`() {
        signupJohnAsUser()

        val response = get("$path?period=13-2021", johnAuth())

        assertEquals(400, response.statusCode())
        assertBadRequestBody(parse(response.body()))
    }

    @Test
    fun `empty period value returns 400`() {
        signupJohnAsUser()

        val response = get("$path?period=", johnAuth())

        assertEquals(400, response.statusCode())
        assertBadRequestBody(parse(response.body()))
    }

    @Test
    fun `salary is shown with cents padding rules`() {
        seedJohn("01-2021" to 5L)

        val salary = parse(get("$path?period=01-2021", johnAuth()).body())["salary"]

        assertEquals("0 dollar(s) 5 cent(s)", salary)
    }

    @Test
    fun `employee sees only their own payrolls`() {
        seedJohn("01-2021" to 100L)
        seedJane("02-2021" to 999L)

        val list = parseList(get(path, johnAuth()).body())
        val janePeriod = get("$path?period=02-2021", johnAuth())

        assertEquals(1, list.size)
        assertEquals("January-2021", (list[0] as Map<*, *>)["period"])
        assertEquals(emptyMap<String, Any>(), parse(janePeriod.body()))
    }

    @Test
    fun `query without credentials returns 401`() {
        signupJohnAsUser()

        val response = get(path)

        assertEquals(401, response.statusCode())
    }

    @Test
    fun `period query without credentials returns 401`() {
        signupJohnAsUser()

        val response = get("$path?period=01-2021")

        assertEquals(401, response.statusCode())
    }
}
