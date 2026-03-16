package org.gobziii.shopservice.presentation.controller

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.gobziii.shopservice.presentation.dto.HealthResponse
import org.springframework.http.ResponseEntity
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.time.Instant

@RestController
@RequestMapping("/api/v1/health")
@Tag(name = "Health", description = "Технические endpoint-ы состояния Shop Service")
class HealthController(
    private val jdbcTemplate: JdbcTemplate
) {
    @GetMapping
    @Operation(summary = "Проверка состояния сервиса")
    fun health(): ResponseEntity<HealthResponse> {
        val databaseUp = runCatching { jdbcTemplate.queryForObject("select 1", Int::class.java) == 1 }.getOrDefault(false)
        return ResponseEntity.ok(
            HealthResponse(
                status = if (databaseUp) "UP" else "DEGRADED",
                database = databaseUp,
                timestamp = Instant.now()
            )
        )
    }
}

