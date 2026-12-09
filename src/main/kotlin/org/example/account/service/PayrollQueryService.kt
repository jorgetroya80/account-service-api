package org.example.account.service

import org.example.account.dto.PayrollResponse
import org.example.account.exception.PayrollValidationException
import org.example.account.repository.PayrollRepository
import org.example.account.repository.StoredPayroll
import org.example.account.repository.StoredUser
import org.example.account.repository.UserRepository
import org.springframework.stereotype.Service

@Service
class PayrollQueryService(
    private val users: UserRepository,
    private val payrolls: PayrollRepository,
) {

    fun history(login: String): List<PayrollResponse> {
        val user = requireNotNull(users.findByEmail(login))
        return payrolls.findAllByUserNewestFirst(user.id).map { toResponse(user, it) }
    }

    fun forPeriod(login: String, period: String): Any {
        val parsed = Period.parse(period) ?: throw PayrollValidationException("period: Wrong date!")
        val user = requireNotNull(users.findByEmail(login))
        val stored = payrolls.findOne(user.id, parsed.year, parsed.month)
            ?: return emptyMap<String, String>()
        return toResponse(user, stored)
    }

    private fun toResponse(user: StoredUser, payroll: StoredPayroll): PayrollResponse =
        PayrollResponse(
            name = user.name,
            lastname = user.lastname,
            period = Period(payroll.year, payroll.month).label(),
            salary = MoneyFormatter.format(payroll.salaryCents),
        )
}
