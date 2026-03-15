package org.gobziii.serservice.application.service

import org.gobziii.serservice.domain.exception.ValidationException

fun normalizePhone(phone: String): String {
    val compact = phone.filter { it.isDigit() || it == '+' }
    val withPlus = if (compact.startsWith("+")) compact else "+$compact"
    val isValid = Regex("^\\+[1-9]\\d{9,14}$").matches(withPlus)
    if (!isValid) {
        throw ValidationException("Invalid phone number")
    }
    return withPlus
}

