package org.gobziii.matchservice.presentation.controller

import org.gobziii.matchservice.application.port.input.MatchUseCase
import org.gobziii.matchservice.domain.model.MatchmakingRequest
import org.gobziii.matchservice.domain.model.Move
import org.gobziii.matchservice.presentation.dto.*
import org.springframework.http.ResponseEntity
import org.springframework.messaging.handler.annotation.DestinationVariable
import org.springframework.messaging.handler.annotation.MessageMapping
import org.springframework.messaging.handler.annotation.Payload
import org.springframework.messaging.simp.SimpMessageHeaderAccessor
import org.springframework.web.bind.annotation.*
import java.time.Instant

@RestController
@RequestMapping("/api/v1/matches")
class MatchController(
    private val matchUseCase: MatchUseCase
) {

    @PostMapping("/find")
    fun findMatch(
        @RequestHeader("X-Player-Id") playerId: String,
        @RequestBody request: MatchRequestDTO
    ): ResponseEntity<MatchmakingResponseDTO> {
        val matchmakingRequest = MatchmakingRequest(
            playerId = playerId,
            deckId = request.deckId,
            deckCards = request.deckCards,
            mmr = request.mmr ?: 1000,
            timestamp = Instant.now()
        )

        val result = matchUseCase.findMatch(matchmakingRequest)

        return if (result == "QUEUED") {
            ResponseEntity.ok(
                MatchmakingResponseDTO(
                    status = "QUEUED",
                    matchId = null,
                    message = "Added to matchmaking queue"
                )
            )
        } else {
            ResponseEntity.ok(
                MatchmakingResponseDTO(
                    status = "MATCH_FOUND",
                    matchId = result,
                    message = "Match found"
                )
            )
        }
    }

    @PostMapping("/{matchId}/join")
    fun joinMatch(
        @PathVariable matchId: String,
        @RequestBody request: JoinMatchRequestDTO
    ): ResponseEntity<MatchResponseDTO> {
        val match = matchUseCase.joinMatch(matchId, request.playerId, request.deckCards)
        return ResponseEntity.ok(MatchResponseDTO.fromDomain(match))
    }

    @PostMapping("/{matchId}/moves")
    fun makeMove(
        @PathVariable matchId: String,
        @RequestBody request: MakeMoveRequestDTO
    ): ResponseEntity<MatchResponseDTO> {
        val move = Move(
            playerId = request.playerId,
            cardId = request.cardId,
            position = request.position
        )
        val match = matchUseCase.makeMove(matchId, move)
        return ResponseEntity.ok(MatchResponseDTO.fromDomain(match))
    }

    @GetMapping("/{matchId}")
    fun getMatch(@PathVariable matchId: String): ResponseEntity<MatchResponseDTO> {
        val match = matchUseCase.getMatch(matchId)
        return ResponseEntity.ok(MatchResponseDTO.fromDomain(match))
    }

    @GetMapping("/active/{playerId}")
    fun getActiveMatches(@PathVariable playerId: String): ResponseEntity<List<MatchResponseDTO>> {
        val matches = matchUseCase.getPlayerActiveMatches(playerId)
        return ResponseEntity.ok(matches.map { MatchResponseDTO.fromDomain(it) })
    }

    @DeleteMapping("/{matchId}/cancel")
    fun cancelMatch(
        @PathVariable matchId: String,
        @RequestParam playerId: String
    ): ResponseEntity<MatchResponseDTO> {
        val match = matchUseCase.cancelMatch(matchId, playerId)
        return ResponseEntity.ok(MatchResponseDTO.fromDomain(match))
    }
}

@RestController
@RequestMapping("/api/v1/ws")
class WebSocketMatchController(
    private val matchUseCase: MatchUseCase
) {

    @MessageMapping("/match/{matchId}/move")
    fun handleMove(
        @DestinationVariable matchId: String,
        @Payload moveDTO: MoveDTO,
        headerAccessor: SimpMessageHeaderAccessor
    ) {
        val move = MoveDTO.toDomain(moveDTO)
        matchUseCase.makeMove(matchId, move)
    }

    @MessageMapping("/matchmaking/cancel")
    fun cancelMatchmaking(@Payload playerId: String) {
        // Отменяем поиск матча
        // Нужно добавить метод в use case
    }
}