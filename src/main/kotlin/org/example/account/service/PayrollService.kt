package org.example.account.service

import org.example.account.dto.PaymentRequest
import org.example.account.exception.PayrollValidationException
import org.example.account.repository.PayrollRepository
import org.example.account.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class PayrollService(
    private val validator: PayrollValidator,
    private val users: UserRepository,
    private val payrolls: PayrollRepository,
) {

    @Transactional
    fun upload(items: List<PaymentRequest>) {
        if (items.isEmpty()) throw PayrollValidationException("payments: must not be empty!")

        val errors = mutableListOf<String>()
        val seen = mutableSetOf<Triple<String, Int, Int>>()
        items.forEachIndexed { index, item ->
            val path = "payments[$index]"
            errors += validator.fieldErrors(path, item)

            val email = item.employee?.lowercase()?.takeIf { it.isNotBlank() }
            val period = Period.parse(item.period)
            val userId = email?.let { users.findByEmail(it)?.id }
            if (userId != null && period != null) {
                if (!seen.add(Triple(email, period.year, period.month))) {
                    errors += "$path.period: duplicate for employee in request!"
                } else if (payrolls.findOne(userId, period.year, period.month) != null) {
                    errors += "$path.period: payment for this period already exists!"
                }
            }
        }
        if (errors.isNotEmpty()) throw PayrollValidationException(errors.joinToString(", "))

        items.forEach { item ->
            val userId = requireNotNull(users.findByEmail(requireNotNull(item.employee))).id
            val period = requireNotNull(Period.parse(item.period))
            payrolls.insert(userId, period.year, period.month, requireNotNull(item.salary))
        }
    }

    @Transactional
    fun correct(item: PaymentRequest) {
        val errors = validator.fieldErrors(null, item)
        if (errors.isNotEmpty()) throw PayrollValidationException(errors.joinToString(", "))

        val userId = requireNotNull(users.findByEmail(requireNotNull(item.employee))).id
        val period = requireNotNull(Period.parse(item.period))
        val updated = payrolls.updateSalary(userId, period.year, period.month, requireNotNull(item.salary))
        if (updated == 0) throw PayrollValidationException("payment for this period not found!")
    }
}
