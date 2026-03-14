package org.gobziii.serservice.presentation.controller

import org.gobziii.serservice.application.service.AuditService
import org.gobziii.serservice.config.AuthProperties
import org.gobziii.serservice.domain.exception.ForbiddenException
import org.gobziii.serservice.presentation.dto.AuditEventResponse
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/internal/audit")
class AuditController(
    private val auditService: AuditService,
    private val authProperties: AuthProperties
) {
    @GetMapping
    fun latest(@RequestHeader("X-Internal-Token") token: String): ResponseEntity<List<AuditEventResponse>> {
        if (token != authProperties.internalAuditToken) {
            throw ForbiddenException("Invalid internal token")
        }
        return ResponseEntity.ok(auditService.latest())
    }
}

