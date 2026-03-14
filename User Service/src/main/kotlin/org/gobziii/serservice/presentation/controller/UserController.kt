package org.gobziii.serservice.presentation.controller

import jakarta.validation.Valid
import org.gobziii.serservice.application.service.UserService
import org.gobziii.serservice.presentation.dto.CardOwnershipResponse
import org.gobziii.serservice.presentation.dto.DeckResponse
import org.gobziii.serservice.presentation.dto.ProfileResponse
import org.gobziii.serservice.presentation.dto.ProgressResponse
import org.gobziii.serservice.presentation.dto.UpdateProfileRequest
import org.gobziii.serservice.presentation.dto.UpsertDeckRequest
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping("/api/v1")
class UserController(
    private val userService: UserService
) {

    @GetMapping("/profile/me")
    fun getProfile(@RequestAttribute("userId") userId: String): ResponseEntity<ProfileResponse> {
        return ResponseEntity.ok(userService.getProfile(userId))
    }

    @PatchMapping("/profile/me")
    fun updateProfile(
        @RequestAttribute("userId") userId: String,
        @RequestHeader(name = "X-Request-Id", required = false) requestIdHeader: String?,
        @Valid @RequestBody request: UpdateProfileRequest
    ): ResponseEntity<ProfileResponse> {
        val requestId = requestIdHeader ?: UUID.randomUUID().toString()
        return ResponseEntity.ok(userService.updateProfile(userId, requestId, request))
    }

    @GetMapping("/cards")
    fun getCards(@RequestAttribute("userId") userId: String): ResponseEntity<List<CardOwnershipResponse>> {
        return ResponseEntity.ok(userService.getCards(userId))
    }

    @GetMapping("/progress")
    fun getProgress(@RequestAttribute("userId") userId: String): ResponseEntity<ProgressResponse> {
        return ResponseEntity.ok(userService.getProgress(userId))
    }

    @GetMapping("/decks")
    fun getDecks(@RequestAttribute("userId") userId: String): ResponseEntity<List<DeckResponse>> {
        return ResponseEntity.ok(userService.getDecks(userId))
    }

    @PostMapping("/decks")
    fun createDeck(
        @RequestAttribute("userId") userId: String,
        @RequestHeader(name = "X-Request-Id", required = false) requestIdHeader: String?,
        @Valid @RequestBody request: UpsertDeckRequest
    ): ResponseEntity<DeckResponse> {
        val requestId = requestIdHeader ?: UUID.randomUUID().toString()
        return ResponseEntity.ok(userService.createDeck(userId, requestId, request))
    }

    @PutMapping("/decks/{deckId}")
    fun updateDeck(
        @RequestAttribute("userId") userId: String,
        @PathVariable deckId: String,
        @RequestHeader(name = "X-Request-Id", required = false) requestIdHeader: String?,
        @Valid @RequestBody request: UpsertDeckRequest
    ): ResponseEntity<DeckResponse> {
        val requestId = requestIdHeader ?: UUID.randomUUID().toString()
        return ResponseEntity.ok(userService.updateDeck(userId, deckId, requestId, request))
    }

    @PostMapping("/decks/{deckId}/activate")
    fun activateDeck(
        @RequestAttribute("userId") userId: String,
        @PathVariable deckId: String,
        @RequestHeader(name = "X-Request-Id", required = false) requestIdHeader: String?
    ): ResponseEntity<DeckResponse> {
        val requestId = requestIdHeader ?: UUID.randomUUID().toString()
        return ResponseEntity.ok(userService.activateDeck(userId, deckId, requestId))
    }
}

