package com.jatm.callfilter.domain

import com.google.i18n.phonenumbers.PhoneNumberUtil

class NumberNormaliser(private val phoneUtil: PhoneNumberUtil = PhoneNumberUtil.getInstance()) {
    fun normaliseCompleteNumber(input: String): String? {
        return try {
            val raw = input.trim()
            if (raw.isBlank()) {
                null
            } else {
                val number = phoneUtil.parse(raw, "AU")
                if (!phoneUtil.isValidNumber(number)) null else phoneUtil.format(number, PhoneNumberUtil.PhoneNumberFormat.E164)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun normalisePrefix(input: String): String? {
        var value = input.trim().replace(" ", "").replace("(", "").replace(")", "").replace("-", "")
        if (value.endsWith("*")) value = value.dropLast(1)
        if (value.isBlank()) return null
        if (value.count { it == '+' } > 1 || (value.contains('+') && !value.startsWith('+'))) return null
        value = value.filterIndexed { index, c -> c.isDigit() || (index == 0 && c == '+') }
        val canonical = when {
            value.startsWith("0") -> "+61" + value.drop(1)
            value.startsWith("+61") -> value
            value.startsWith("+") -> value
            else -> return null
        }
        return canonical.takeIf { isValidPrefix(it) }
    }

    fun isPrivateOrUnavailable(number: String?): Boolean = number.isNullOrBlank()

    private fun isValidPrefix(value: String): Boolean {
        if (!Regex("^\\+[1-9][0-9]{1,14}$").matches(value)) return false
        if (value.startsWith("+61")) return value.length >= 4 && value.substring(3).all { it.isDigit() }
        return value.length >= 5
    }
}
