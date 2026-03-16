package org.gobziii.matchservice.application.service

import org.springframework.stereotype.Service
import kotlin.random.Random

@Service
class MatchModifiersService {
    companion object {
        val VALID_MODIFIERS = setOf(
            "OPEN",
            "SUDDEN_DEATH",
            "REVERSE",
            "PLUS",
            "SAME",
            "COMBO",
            "ELEMENTAL"
        )

        private val ELEMENTS = listOf(
            "FIRE", "ICE", "WIND", "EARTH", "THUNDER", "WATER", "HOLY", "POISON"
        )
    }

    private val pool = VALID_MODIFIERS.toList()

    fun randomModifiers(): List<String> {
        val count = Random.nextInt(1, 3)
        return pool.shuffled().take(count)
    }

    /**
     * Генерирует случайные элементы на доске (3–5 ячеек), если в модификаторах есть ELEMENTAL.
     * Возвращает Map<position (0–8), element>.
     */
    fun generateBoardElements(modifiers: List<String>): Map<Int, String> {
        if ("ELEMENTAL" !in modifiers) return emptyMap()
        val count = Random.nextInt(3, 6)
        val positions = (0..8).shuffled().take(count)
        return positions.associateWith { ELEMENTS.random() }
    }

    /**
     * Возвращает только допустимые модификаторы из переданного списка.
     */
    fun validateModifiers(requested: List<String>): List<String> =
        requested.filter { it in VALID_MODIFIERS }.distinct()
}
