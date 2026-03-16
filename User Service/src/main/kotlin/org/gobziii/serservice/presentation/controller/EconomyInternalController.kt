package org.gobziii.serservice.presentation.controller

import jakarta.validation.Valid
import org.gobziii.serservice.application.service.UserEconomyService
import org.gobziii.serservice.domain.exception.UnauthorizedException
import org.gobziii.serservice.presentation.dto.InternalEconomyOperationRequest
import org.gobziii.serservice.presentation.dto.InternalEconomyOperationResponse
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestAttribute
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/internal/economy")
class EconomyInternalController(
    private val userEconomyService: UserEconomyService
) {
    @PostMapping("/apply")
    fun applyOperation(
        @RequestAttribute("userId") authenticatedUserId: String,
        @Valid @RequestBody request: InternalEconomyOperationRequest
    ): ResponseEntity<InternalEconomyOperationResponse> {
        if (request.userId != authenticatedUserId) {
            throw UnauthorizedException("Authenticated user does not match economy request userId")
        }

        return ResponseEntity.ok(
            userEconomyService.applyOperation(
                operationId = request.operationId,
                userId = request.userId,
                coinsDelta = request.coinsDelta,
                cards = request.cards,
                requestFingerprint = request.requestFingerprint
            )
        )
    }
}

