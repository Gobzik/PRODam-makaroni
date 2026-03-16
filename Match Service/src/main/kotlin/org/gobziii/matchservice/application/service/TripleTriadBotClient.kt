package org.gobziii.matchservice.application.service

import org.gobziii.matchservice.domain.model.Match
import org.gobziii.matchservice.domain.model.BotDifficulty
import org.gobziii.matchservice.presentation.dto.MoveCardDTO
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient

@Component
class TripleTriadBotClient(
    @Value("\${match.bot.base-url:http://localhost:8000}") baseUrl: String
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val client = RestClient.builder().baseUrl(baseUrl).build()

    @Suppress("UNCHECKED_CAST")
    fun requestBotDeck(
        playerDeck: List<String>,
        difficulty: BotDifficulty,
        ruleMode: String = "basic"
    ): List<String> {
        return try {
            val payload = mapOf(
                "rule_mode" to ruleMode,
                "difficulty" to difficulty.apiValue()
            )
            val response = client.post()
                .uri("/pve/new-game")
                .body(payload)
                .retrieve()
                .body(Map::class.java)
                ?: emptyMap<String, Any>()

            val state = response["state"] as? Map<*, *> ?: emptyMap<Any, Any>()
            val opponentHand = state["opponent_hand"] as? List<*> ?: emptyList<Any>()
            val parsedDeck = opponentHand.mapNotNull { card ->
                (card as? Map<*, *>)?.get("id")?.toString()
            }

            if (parsedDeck.size == 5) parsedDeck else fallbackDeck(playerDeck)
        } catch (ex: Exception) {
            log.warn("Failed to initialize PvE game with bot API (difficulty={}, ruleMode={}): {}", difficulty, ruleMode, ex.message)
            fallbackDeck(playerDeck)
        }
    }

    @Suppress("UNCHECKED_CAST")
    fun requestBotMove(match: Match, statsProvider: MatchCardStatsProvider): BotMoveDecision? {
        return try {
            val allCardIds = (match.player1Deck + match.player2Deck.orEmpty() + match.moves.map { it.cardId }).distinct()
            val cardsById = statsProvider.resolveAll(allCardIds)
            if (allCardIds.any { !cardsById.containsKey(it) }) {
                log.warn("Skipping bot API move for match {}: missing card stats", match.id)
                return null
            }

            val state = buildBotState(match, cardsById)
            val payload = buildMap<String, Any> {
                put("state", state)
                match.botDifficulty?.let { put("difficulty", it.apiValue()) }
            }
            val response = client.post()
                .uri("/pve/bot-move")
                .body(payload)
                .retrieve()
                .body(Map::class.java)
                ?: return null

            val cardId = response["card_id"]?.toString() ?: return null
            val positionMap = response["position"] as? Map<*, *> ?: return null
            val row = (positionMap["row"] as? Number)?.toInt() ?: return null
            val col = (positionMap["col"] as? Number)?.toInt() ?: return null
            if (row !in 0..2 || col !in 0..2) return null

            BotMoveDecision(cardId = cardId, position = row * 3 + col)
        } catch (ex: Exception) {
            log.warn("Failed to get bot move from bot API for match {}: {}", match.id, ex.message)
            null
        }
    }

    private fun buildBotState(match: Match, cardsById: Map<String, MoveCardDTO>): Map<String, Any> {
        val botId = BotMatchService.BOT_PLAYER_ID
        val botDeck = match.player2Deck.orEmpty()

        val usedByPlayer = match.moves.filter { it.playerId == match.player1Id }.map { it.cardId }.toSet()
        val usedByBot = match.moves.filter { it.playerId == botId }.map { it.cardId }.toSet()

        val playerHand = match.player1Deck.filterNot { it in usedByPlayer }.map { toCardMap(cardsById.getValue(it)) }
        val opponentHand = botDeck.filterNot { it in usedByBot }.map { toCardMap(cardsById.getValue(it)) }

        val boardIndex = match.moves.associateBy { it.position }
        val boardCells = (0..2).map { row ->
            (0..2).map { col ->
                val position = row * 3 + col
                val move = boardIndex[position] ?: return@map null
                val ownerId = if (move.playerId == botId) "bot" else match.player1Id
                mapOf(
                    "owner_id" to ownerId,
                    "card" to toCardMap(cardsById.getValue(move.cardId))
                )
            }
        }

        return mapOf(
            "match_id" to match.id,
            "board" to mapOf("cells" to boardCells),
            "current_turn" to if (match.currentTurn == botId) "opponent" else "player",
            "player_hand" to playerHand,
            "opponent_hand" to opponentHand,
            "player_id" to match.player1Id,
            "opponent_id" to "bot",
            "is_opponent_bot" to true,
            "rule_mode" to resolveRuleMode(match),
            "elemental_cells" to buildElementalCells(match),
        ) + listOfNotNull(
            match.botDifficulty?.let { "bot_difficulty" to it.apiValue() }
        ).toMap()
    }

    private fun resolveRuleMode(match: Match): String = when {
        "ELEMENTAL" in match.modifiers -> "elemental"
        "COMBO" in match.modifiers -> "combo"
        else -> "basic"
    }

    private fun buildElementalCells(match: Match): List<Map<String, Any>> {
        return match.boardElements.map { (position, element) ->
            mapOf(
                "row" to position / 3,
                "col" to position % 3,
                "element" to element.lowercase()
            )
        }
    }

    private fun toCardMap(card: MoveCardDTO): Map<String, Any> {
        return mapOf(
            "id" to card.id,
            "top" to card.top,
            "right" to card.right,
            "bottom" to card.bottom,
            "left" to card.left
        )
    }

    private fun fallbackDeck(playerDeck: List<String>): List<String> {
        return if (playerDeck.size >= 5) playerDeck.shuffled().take(5) else playerDeck
    }
}

data class BotMoveDecision(
    val cardId: String,
    val position: Int
)

