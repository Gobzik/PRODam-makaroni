package org.gobziii.matchservice.presentation.controller

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.tags.Tag
import org.gobziii.matchservice.application.service.MatchCatalogCardService
import org.gobziii.matchservice.application.service.MatchDeckResolverService
import org.gobziii.matchservice.application.service.MatchResultPersistenceService
import org.gobziii.matchservice.application.port.input.MatchUseCase
import org.gobziii.matchservice.domain.exception.MatchmakingException
import org.gobziii.matchservice.domain.model.MatchGameMode
import org.gobziii.matchservice.domain.model.MatchmakingRequest
import org.gobziii.matchservice.domain.model.Move
import org.gobziii.matchservice.presentation.dto.*
import org.springframework.http.ResponseEntity
import org.springframework.messaging.handler.annotation.DestinationVariable
import org.springframework.messaging.handler.annotation.MessageMapping
import org.springframework.messaging.handler.annotation.Payload
import org.springframework.messaging.simp.SimpMessagingTemplate
import org.springframework.web.bind.annotation.*
import java.time.Instant
import java.util.UUID

@RestController
@RequestMapping("/api/v1/matches")
@Tag(name = "Match", description = "Поиск матча, ходы, состояние и фиксация результата")
@SecurityRequirement(name = "bearerAuth")
class MatchController(
    private val matchUseCase: MatchUseCase,
    private val catalogCardService: MatchCatalogCardService,
    private val matchDeckResolverService: MatchDeckResolverService,
    private val matchResultPersistenceService: MatchResultPersistenceService
) {

    @PostMapping("/find")
    @Operation(summary = "Поиск матча", description = "Ставит игрока в очередь или сразу возвращает найденный матч")
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Матч найден или игрок поставлен в очередь", content = [Content(schema = Schema(implementation = MatchmakingResponseDTO::class))]),
            ApiResponse(responseCode = "400", description = "Ошибка валидации/матчмейкинга")
        ]
    )
    fun findMatch(
        @Parameter(hidden = true) @RequestAttribute("userId") playerId: String,
        @RequestHeader("Authorization") authorizationHeader: String,
        @RequestBody(required = false) request: MatchFindRequestDTO?
    ): ResponseEntity<MatchmakingResponseDTO> {
        val requestedGameMode = request?.gameMode ?: MatchGameMode.MATCHMAKING
        val effectiveGameMode = if (requestedGameMode == MatchGameMode.MATCHMAKING && request?.startWithBot == true) {
            MatchGameMode.BOT
        } else {
            requestedGameMode
        }

        val matchmakingRequest = when (effectiveGameMode) {
            MatchGameMode.FRIEND -> {
                val friendId = request?.friendId?.takeIf { it.isNotBlank() }
                    ?: throw MatchmakingException("friendId is required for FRIEND mode")
                val friendContext = matchDeckResolverService.resolveFriendMatchContext(playerId, friendId)
                MatchmakingRequest(
                    playerId = playerId,
                    deckId = friendContext.challengerDeckId,
                    deckCards = friendContext.challengerDeckCards,
                    mmr = friendContext.challengerMmr,
                    gameMode = MatchGameMode.FRIEND,
                    targetPlayerId = friendId,
                    targetDeckId = friendContext.friendDeckId,
                    targetDeckCards = friendContext.friendDeckCards,
                    targetMmr = friendContext.friendMmr,
                    timestamp = Instant.now(),
                    requestedModifiers = null,
                    requestedBotDifficulty = null
                )
            }

            MatchGameMode.BOT,
            MatchGameMode.MATCHMAKING -> {
                val resolvedContext = matchDeckResolverService.resolveMatchmakingContext(authorizationHeader)
                MatchmakingRequest(
                    playerId = playerId,
                    deckId = resolvedContext.deckId,
                    deckCards = resolvedContext.deckCards,
                    mmr = resolvedContext.mmr,
                    gameMode = effectiveGameMode,
                    startWithBot = request?.startWithBot == true,
                    timestamp = Instant.now(),
                    requestedModifiers = null,
                    requestedBotDifficulty = if (effectiveGameMode == MatchGameMode.BOT) request?.botDifficulty else null
                )
            }
        }

        val result = matchUseCase.findMatch(matchmakingRequest)

        if (result.startsWith("INVITE_SENT:")) {
            val inviteId = result.removePrefix("INVITE_SENT:")
            return ResponseEntity.ok(
                MatchmakingResponseDTO(
                    status = "INVITE_SENT",
                    matchId = null,
                    message = "Friend invite sent",
                    inviteId = inviteId,
                    gameMode = effectiveGameMode
                )
            )
        }

        return if (result == "QUEUED") {
            ResponseEntity.ok(
                MatchmakingResponseDTO(
                    status = "QUEUED",
                    matchId = null,
                    message = "Added to matchmaking queue",
                    gameMode = effectiveGameMode
                )
            )
        } else {
            ResponseEntity.ok(
                MatchmakingResponseDTO(
                    status = "MATCH_FOUND",
                    matchId = result,
                    message = "Match found",
                    gameMode = effectiveGameMode
                )
            )
        }
    }

    @GetMapping("/friend/invites/incoming")
    @Operation(summary = "Входящие приглашения в дружеский матч")
    fun getIncomingFriendInvites(
        @Parameter(hidden = true) @RequestAttribute("userId") playerId: String
    ): ResponseEntity<List<FriendInviteResponseDTO>> {
        val invites = matchUseCase.getIncomingFriendInvites(playerId).map { it.toDto() }
        return ResponseEntity.ok(invites)
    }

    @PostMapping("/friend/invites/{inviteId}/accept")
    @Operation(summary = "Принять приглашение в дружеский матч")
    fun acceptFriendInvite(
        @PathVariable inviteId: String,
        @Parameter(hidden = true) @RequestAttribute("userId") playerId: String
    ): ResponseEntity<MatchmakingResponseDTO> {
        val matchId = matchUseCase.acceptFriendInvite(inviteId, playerId)
        return ResponseEntity.ok(
            MatchmakingResponseDTO(
                status = "MATCH_FOUND",
                matchId = matchId,
                message = "Friend match created",
                gameMode = MatchGameMode.FRIEND
            )
        )
    }

    @PostMapping("/friend/invites/{inviteId}/reject")
    @Operation(summary = "Отклонить приглашение в дружеский матч")
    fun rejectFriendInvite(
        @PathVariable inviteId: String,
        @Parameter(hidden = true) @RequestAttribute("userId") playerId: String
    ): ResponseEntity<CancelMatchmakingResponseDTO> {
        val rejected = matchUseCase.rejectFriendInvite(inviteId, playerId)
        return ResponseEntity.ok(
            CancelMatchmakingResponseDTO(
                status = if (rejected) "REJECTED" else "NOT_PENDING",
                message = if (rejected) "Friend invite rejected" else "Invite already processed"
            )
        )
    }

    @DeleteMapping("/matchmaking")
    @Operation(summary = "Отменить поиск матча", description = "Удаляет игрока из очереди матчмейкинга")
    fun cancelMatchmaking(@Parameter(hidden = true) @RequestAttribute("userId") playerId: String): ResponseEntity<CancelMatchmakingResponseDTO> {
        val canceled = matchUseCase.cancelMatchmaking(playerId)
        return ResponseEntity.ok(
            CancelMatchmakingResponseDTO(
                status = if (canceled) "CANCELED" else "NOT_IN_QUEUE",
                message = if (canceled) "Matchmaking canceled" else "Player is not in matchmaking queue"
            )
        )
    }


    @PostMapping("/{matchId}/moves")
    @Operation(summary = "Сделать ход", description = "Выполняет ход и возвращает обновленное состояние матча с card-статами в moves")
    fun makeMove(
        @PathVariable matchId: String,
        @Parameter(hidden = true) @RequestAttribute("userId") playerId: String,
        @RequestBody request: MakeMoveRequestDTO
    ): ResponseEntity<MatchResponseDTO> {
        val move = Move(
            moveId = request.moveId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString(),
            playerId = playerId,
            cardId = request.cardId,
            position = request.position
        )
        val match = matchUseCase.makeMove(matchId, move)
        return ResponseEntity.ok(toResponse(match))
    }

    @GetMapping("/{matchId}")
    @Operation(summary = "Получить состояние матча", description = "Polling endpoint состояния матча")
    fun getMatch(@PathVariable matchId: String): ResponseEntity<MatchResponseDTO> {
        val match = matchUseCase.getMatch(matchId)
        return ResponseEntity.ok(toResponse(match))
    }

    @GetMapping("/active")
    fun getActiveMatches(@Parameter(hidden = true) @RequestAttribute("userId") playerId: String): ResponseEntity<List<MatchResponseDTO>> {
        val matches = matchUseCase.getPlayerActiveMatches(playerId)
        return ResponseEntity.ok(matches.map { toResponse(it) })
    }

    @DeleteMapping("/{matchId}/cancel")
    fun cancelMatch(
        @PathVariable matchId: String,
        @RequestParam playerId: String
    ): ResponseEntity<MatchResponseDTO> {
        val match = matchUseCase.cancelMatch(matchId, playerId)
        return ResponseEntity.ok(toResponse(match))
    }

    @PostMapping("/{matchId}/result")
    @Operation(summary = "Зафиксировать результат для игрока", description = "Сохраняет server-side пересчет рейтинга и награды по завершенному матчу")
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Результат сохранен", content = [Content(schema = Schema(implementation = PersistMatchResultResponseDTO::class))]),
            ApiResponse(responseCode = "400", description = "Матч не завершен или некорректный запрос"),
            ApiResponse(responseCode = "404", description = "Матч не найден")
        ]
    )
    fun persistMatchResult(
        @PathVariable matchId: String,
        @Parameter(hidden = true) @RequestAttribute("userId") playerId: String
    ): ResponseEntity<PersistMatchResultResponseDTO> {
        val match = matchUseCase.getMatch(matchId)
        val response = matchResultPersistenceService.persistResult(match, playerId)
        return ResponseEntity.ok(response)
    }

    private fun toResponse(match: org.gobziii.matchservice.domain.model.Match): MatchResponseDTO {
        val cards = catalogCardService.resolveAll(match.moves.map { it.cardId })
        return MatchResponseDTO(
            id = match.id,
            player1Id = match.player1Id,
            player2Id = match.player2Id,
            gameMode = match.gameMode,
            modifiers = match.modifiers,
            boardElements = match.boardElements,
            status = match.status,
            currentTurn = match.currentTurn,
            moves = match.moves.map { MoveDTO.fromDomain(it, cards[it.cardId]) },
            result = match.result,
            startedAt = match.startedAt,
            turnDeadlineAt = match.turnDeadlineAt,
            finishedAt = match.finishedAt,
            createdAt = match.createdAt
        )
    }
}

@RestController
@RequestMapping("/api/v1/ws")
class WebSocketMatchController(
    private val matchUseCase: MatchUseCase,
    private val messagingTemplate: SimpMessagingTemplate
) {

    @MessageMapping("/match/{matchId}/move")
    fun handleMove(
        @DestinationVariable matchId: String,
        @Payload moveDTO: MoveDTO
    ) {
        val move = MoveDTO.toDomain(moveDTO)
        matchUseCase.makeMove(matchId, move)
    }

    @MessageMapping("/matchmaking/cancel")
    fun cancelMatchmaking(@Payload request: CancelMatchmakingRequestDTO) {
        val canceled = matchUseCase.cancelMatchmaking(request.playerId)
        messagingTemplate.convertAndSendToUser(
            request.playerId,
            "/queue/matchmaking",
            CancelMatchmakingResponseDTO(
                status = if (canceled) "CANCELED" else "NOT_IN_QUEUE",
                message = if (canceled) "Matchmaking canceled" else "Player is not in matchmaking queue"
            )
        )
    }
}