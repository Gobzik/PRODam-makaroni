package org.gobziii.matchservice.application.service

import org.springframework.stereotype.Service
import kotlin.random.Random

@Service
class MatchModifiersService {
    private val pool = listOf(
        "OPEN",
        "SUDDEN_DEATH",
        "REVERSE",
        "PLUS",
        "SAME"
    )

    fun randomModifiers(): List<String> {
        val count = Random.nextInt(1, 3)
        return pool.shuffled().take(count)
    }
}

