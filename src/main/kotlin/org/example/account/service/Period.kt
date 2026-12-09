package org.example.account.service

import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

data class Period(val year: Int, val month: Int) {

    fun label(): String =
        "${Month.of(month).getDisplayName(TextStyle.FULL, Locale.ENGLISH)}-$year"

    companion object {
        private val FORMAT = Regex("^(0[1-9]|1[0-2])-(\\d{4})$")

        fun parse(value: String?): Period? {
            val match = value?.let { FORMAT.matchEntire(it) } ?: return null
            val (month, year) = match.destructured
            return Period(year = year.toInt(), month = month.toInt())
        }
    }
}
