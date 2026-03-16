package org.gobziii.serservice.application.service

import org.gobziii.serservice.domain.exception.ValidationException

private val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

fun normalizeEmail(email: String): String {
    val normalized = email.trim().lowercase()
    if (!emailRegex.matches(normalized)) {
        throw ValidationException("Invalid email")
    }
    return normalized
}

