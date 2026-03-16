package org.gobziii.serservice.presentation.controller

import jakarta.validation.Valid
import org.gobziii.serservice.application.service.UserEconomyService
import org.gobziii.serservice.config.AuthProperties
import org.gobziii.serservice.domain.exception.UnauthorizedException
import org.gobziii.serservice.presentation.dto.InternalEconomyOperationRequest
import org.gobziii.serservice.presentation.dto.InternalEconomyOperationResponse
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/internal/economy")
class EconomyInternalController(
    private val userEconomyService: UserEconomyService,
    private val authProperties: AuthProperties
) {
    @PostMapping("/apply")
    fun applyOperation(
        @RequestHeader(name = "X-Internal-Token", required = false) internalToken: String?,
        @Valid @RequestBody request: InternalEconomyOperationRequest
    ): ResponseEntity<InternalEconomyOperationResponse> {
        if (internalToken != authProperties.internalAuditToken) {
            throw UnauthorizedException("Invalid internal token")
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

