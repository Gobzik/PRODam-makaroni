package org.gobziii.matchservice.infrastructure.service

import org.gobziii.matchservice.application.port.output.MatchmakingQueue
import org.gobziii.matchservice.domain.model.MatchmakingRequest
import org.springframework.data.redis.core.HashOperations
import org.springframework.data.redis.core.RedisTemplate
import org.springframework.stereotype.Service
import tools.jackson.databind.ObjectMapper
import java.time.Duration

@Service
class RedisMatchmakingQueue(
    private val redisTemplate: RedisTemplate<String, String>,
    private val objectMapper: ObjectMapper
) : MatchmakingQueue {

    companion object {
        private const val QUEUE_KEY = "matchmaking:queue"
        private const val PLAYER_INDEX_KEY = "matchmaking:players"
        private const val MMP_RANGE = 100
    }

    override fun addToQueue(request: MatchmakingRequest) {
        // Ensure one queue record per player to avoid stale self-matches.
        removeFromQueue(request.playerId)
        val requestJson = objectMapper.writeValueAsString(request)

        // Добавляем в sorted set по MMR для быстрого поиска
        redisTemplate.opsForZSet().add(QUEUE_KEY, requestJson, request.mmr.toDouble())

        // Индексируем по playerId для быстрого удаления
        redisTemplate.opsForHash<String, String>().put(PLAYER_INDEX_KEY, request.playerId, requestJson)

        redisTemplate.expire(QUEUE_KEY, Duration.ofMinutes(5))
        redisTemplate.expire(PLAYER_INDEX_KEY, Duration.ofMinutes(5))
    }

    override fun removeFromQueue(playerId: String): Boolean {
        val ops: HashOperations<String, String, String> = redisTemplate.opsForHash()
        val requestJson = ops.get(PLAYER_INDEX_KEY, playerId)

        if (requestJson != null) {
            redisTemplate.opsForZSet().remove(QUEUE_KEY, requestJson)
            ops.delete(PLAYER_INDEX_KEY, playerId) // Wait, delete is the name in newer API? Or old? Or remove?
            return true
        }
        return false
    }

    override fun findOpponent(request: MatchmakingRequest): MatchmakingRequest? {
        val minMmr = (request.mmr - MMP_RANGE).coerceAtLeast(0)
        val maxMmr = request.mmr + MMP_RANGE

        val candidateds = redisTemplate.opsForZSet()
            .rangeByScore(QUEUE_KEY, minMmr.toDouble(), maxMmr.toDouble())

        if (candidateds.isNullOrEmpty()) {
            return null
        }

        for (candidateJson in candidateds) {
            val candidate = objectMapper
                .readValue(candidateJson, MatchmakingRequest::class.java)
            if (candidate.playerId != request.playerId) {
                return candidate
            }
        }

        return null
    }

    override fun getQueueSize(): Int {
        return redisTemplate.opsForZSet().size(QUEUE_KEY)?.toInt() ?: 0
    }

    override fun clearQueue() {
        redisTemplate.delete(QUEUE_KEY)
        redisTemplate.delete(PLAYER_INDEX_KEY)
    }

}