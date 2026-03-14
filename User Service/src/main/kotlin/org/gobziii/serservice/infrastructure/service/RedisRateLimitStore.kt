package org.gobziii.serservice.infrastructure.service

import org.gobziii.serservice.application.port.output.RateLimitStore
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Component
import java.time.Duration

@Component
class RedisRateLimitStore(
    private val redisTemplate: StringRedisTemplate
) : RateLimitStore {
    override fun increment(key: String, windowSeconds: Long): Long {
        val current = redisTemplate.opsForValue().increment(key) ?: 0
        if (current == 1L) {
            redisTemplate.expire(key, Duration.ofSeconds(windowSeconds))
        }
        return current
    }
}

