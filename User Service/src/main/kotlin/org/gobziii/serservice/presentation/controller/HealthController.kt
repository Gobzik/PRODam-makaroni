package org.gobziii.serservice.presentation.controller

import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.http.ResponseEntity
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.time.Instant

@RestController
@RequestMapping("/api/v1/health")
class HealthController(
    private val jdbcTemplate: JdbcTemplate,
    private val redisTemplate: StringRedisTemplate
) {
    @GetMapping
    fun health(): ResponseEntity<Map<String, Any>> {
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
        return ResponseEntity.ok(
            mapOf(
                "status" to status,
                "database" to dbOk,
                "redis" to redisOk,
                "timestamp" to Instant.now()
            )
        )
    }
}

