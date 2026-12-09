package org.example.account.service

import org.example.account.dto.PaymentRequest
import org.example.account.repository.UserRepository
import org.springframework.stereotype.Component

@Component
class PayrollValidator(private val users: UserRepository) {

    fun fieldErrors(path: String?, item: PaymentRequest): List<String> {
        val errors = mutableListOf<String>()
        val employee = item.employee
        val salary = item.salary

        if (employee.isNullOrBlank()) {
            errors += message(path, "employee", "must not be blank!")
        } else if (users.findByEmail(employee) == null) {
            errors += message(path, "employee", "user not found!")
        }
        if (Period.parse(item.period) == null) {
            errors += message(path, "period", "Wrong date!")
        }
        when {
            salary == null -> errors += message(path, "salary", "must not be null!")
            salary < 0 -> errors += message(path, "salary", "Salary must be non negative!")
        }
        return errors
    }

    private fun message(path: String?, field: String, text: String): String =
        if (path == null) "$field: $text" else "$path.$field: $text"
}
