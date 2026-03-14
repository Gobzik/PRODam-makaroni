package org.gobziii.serservice.infrastructure.service

import com.fasterxml.jackson.databind.ObjectMapper
import org.gobziii.serservice.application.port.output.OtpStore
import org.gobziii.serservice.domain.model.OtpSession
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Component
import java.time.Duration

@Component
class RedisOtpStore(
    private val redisTemplate: StringRedisTemplate,
    private val objectMapper: ObjectMapper
) : OtpStore {
    override fun save(session: OtpSession, ttlSeconds: Long) {
        val key = "otp:session:${session.sessionId}"
        redisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(session), Duration.ofSeconds(ttlSeconds))
    }

    override fun find(sessionId: String): OtpSession? {
        val raw = redisTemplate.opsForValue().get("otp:session:$sessionId") ?: return null
        return objectMapper.readValue(raw, OtpSession::class.java)
    }

    override fun delete(sessionId: String) {
        redisTemplate.delete("otp:session:$sessionId")
    }
}

