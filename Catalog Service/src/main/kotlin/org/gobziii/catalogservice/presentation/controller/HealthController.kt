package org.gobziii.catalogservice.presentation.controller

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import org.gobziii.catalogservice.presentation.dto.HealthResponse
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.http.ResponseEntity
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.time.Instant

@RestController
@RequestMapping("/api/v1/health")
@Tag(name = "Health", description = "Технические endpoint-ы состояния Catalog Service")
class HealthController(
    private val jdbcTemplate: JdbcTemplate,
    private val redisTemplate: StringRedisTemplate
) {

    @GetMapping
    @Operation(
        summary = "Проверка состояния Catalog Service",
        description = "Пингует PostgreSQL и Redis. Возвращает UP, если обе зависимости доступны, иначе DEGRADED."
    )
    @ApiResponses(
        value = [
            ApiResponse(
                responseCode = "200",
                description = "Статус сервиса",
                content = [Content(schema = Schema(implementation = HealthResponse::class))]
            )
        ]
    )
    fun health(): ResponseEntity<HealthResponse> {
        val dbOk = try {
            jdbcTemplate.queryForObject("select 1", Int::class.java) == 1
        } catch (_: Exception) {
            false
        }

        val redisOk = try {
            redisTemplate.opsForValue().set("health:ping", "1")
            redisTemplate.delete("health:ping")
            true
        } catch (_: Exception) {
            false
        }

        val status = if (dbOk && redisOk) "UP" else "DEGRADED"
        return ResponseEntity.ok(HealthResponse(status, dbOk, redisOk, Instant.now()))
    }
}

