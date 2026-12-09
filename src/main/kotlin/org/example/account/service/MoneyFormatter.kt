package org.example.account.service

object MoneyFormatter {

    fun format(cents: Long): String =
        "${cents / 100} dollar(s) ${cents % 100} cent(s)"
}
