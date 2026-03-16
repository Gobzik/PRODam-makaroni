package org.gobziii.matchservice.presentation.dto

import org.gobziii.matchservice.domain.model.BotDifficulty
import org.gobziii.matchservice.domain.model.MatchGameMode

data class MatchFindRequestDTO(
    val gameMode: MatchGameMode = MatchGameMode.MATCHMAKING,
    val friendId: String? = null,
    val startWithBot: Boolean = false,
    /**
     * Список модификаторов для матча. Только для BOT и FRIEND режимов.
     * null = без модификаторов (чистая игра).
     * [] = без модификаторов (чистая игра).
     * ["COMBO", "PLUS"] = конкретные модификаторы.
     * Доступные: OPEN, SUDDEN_DEATH, REVERSE, PLUS, SAME, COMBO, ELEMENTAL
     */
    val modifiers: List<String>? = null,
    /**
     * Сложность бота (только для BOT режима): EASY, MEDIUM, HARD.
     * Если не передано, сложность выбирается автоматически по MMR.
     */
    val botDifficulty: BotDifficulty? = null
)

data class MatchmakingResponseDTO(
    val status: String,
    val matchId: String?,
    val message: String?,
    val gameMode: MatchGameMode? = null
)