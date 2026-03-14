package org.gobziii.matchservice.presentation.controller

import org.gobziii.matchservice.application.port.output.MatchmakingQueue
import org.springframework.data.redis.core.RedisTemplate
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
    private val redisTemplate: RedisTemplate<String, String>,
    private val matchmakingQueue: MatchmakingQueue
) {

    @GetMapping
    fun health(): ResponseEntity<HealthResponse> {
        val databaseStatus = checkDatabase()
        val redisStatus = checkRedis()
        val status = if (databaseStatus && redisStatus) "UP" else "DEGRADED"

        return ResponseEntity.ok(
            HealthResponse(
                status = status,
                database = databaseStatus,
                redis = redisStatus,
                queueSize = matchmakingQueue.getQueueSize(),
                timestamp = Instant.now()
            )
        )
    }

    private fun checkDatabase(): Boolean {
        return try {
            jdbcTemplate.queryForObject("SELECT 1", Int::class.java) == 1
        } catch (e: Exception) {
            false
        }
    }

    private fun checkRedis(): Boolean {
        return try {
            redisTemplate.hasKey("health-check") == false
        } catch (e: Exception) {
            false
        }
    }
}

data class HealthResponse(
    val status: String,
    val database: Boolean,
    val redis: Boolean,
    val queueSize: Int,
    val timestamp: Instant
)