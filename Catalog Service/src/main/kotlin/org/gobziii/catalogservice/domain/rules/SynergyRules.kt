package org.gobziii.catalogservice.domain.rules

import org.springframework.stereotype.Component

@Component
class SynergyRules {
    private val tagPattern = Regex("^[A-Z][A-Z0-9_]{1,31}$")

    fun normalizeAndValidate(tags: List<String>): List<String> {
        if (tags.size > 5) {
            throw IllegalArgumentException("Card can have up to 5 synergy tags")
        }

        val normalized = tags.map { it.trim().uppercase() }.filter { it.isNotBlank() }.distinct()
        if (normalized.any { !tagPattern.matches(it) }) {
            throw IllegalArgumentException("Synergy tags must match pattern: [A-Z][A-Z0-9_]{1,31}")
        }

        return normalized
    }
}

