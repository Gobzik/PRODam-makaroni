package org.gobziii.catalogservice.domain.rules

import org.springframework.stereotype.Component

@Component
class BalanceRules {
    fun validateSides(top: Int, right: Int, bottom: Int, left: Int) {
        val values = listOf(top, right, bottom, left)
        if (values.any { it !in 1..10 }) {
            throw IllegalArgumentException("Card side values must be in range 1..10")
        }

        val total = values.sum()
        if (total !in 8..34) {
            throw IllegalArgumentException("Card total power must be in range 8..34")
        }
    }
}

