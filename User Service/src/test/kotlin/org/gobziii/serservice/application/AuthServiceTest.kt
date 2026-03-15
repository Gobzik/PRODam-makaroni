package org.gobziii.serservice.application

import com.fasterxml.jackson.databind.ObjectMapper
import org.gobziii.serservice.application.port.output.OtpStore
import org.gobziii.serservice.application.port.output.RateLimitStore
import org.gobziii.serservice.application.service.AuditService
import org.gobziii.serservice.application.service.AuthService
import org.gobziii.serservice.config.AuthProperties
import org.gobziii.serservice.domain.exception.TooManyRequestsException
import org.gobziii.serservice.domain.model.OtpSession
import org.gobziii.serservice.infrastructure.persistence.entity.RefreshTokenEntity
import org.gobziii.serservice.infrastructure.persistence.entity.UserEntity
import org.gobziii.serservice.infrastructure.persistence.repository.AuditEventJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.CardOwnershipJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.DeckJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.PlayerProgressJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.RefreshTokenJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.UserJpaRepository
import org.gobziii.serservice.infrastructure.service.JwtService
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.time.Instant
import java.util.Optional

class AuthServiceTest {

    @Test
    fun `request-verify-refresh flow works`() {
        val userRepository = mock<UserJpaRepository>()
        val progressRepository = mock<PlayerProgressJpaRepository>()
        val cardsRepository = mock<CardOwnershipJpaRepository>()
        val deckRepository = mock<DeckJpaRepository>()
        val refreshRepository = mock<RefreshTokenJpaRepository>()
        val auditRepository = mock<AuditEventJpaRepository>()

        val users = mutableMapOf<String, UserEntity>()
        val refreshTokens = mutableMapOf<String, RefreshTokenEntity>()

        whenever(userRepository.findByPhoneE164("+79991234567")).thenReturn(Optional.empty())
        whenever(userRepository.save(any<UserEntity>())).thenAnswer {
            val entity = it.arguments[0] as UserEntity
            users[entity.id] = entity
            entity
        }
        whenever(userRepository.findById(any<String>())).thenAnswer {
            Optional.ofNullable(users[it.arguments[0] as String])
        }
        whenever(refreshRepository.save(any<RefreshTokenEntity>())).thenAnswer {
            val entity = it.arguments[0] as RefreshTokenEntity
            refreshTokens[entity.tokenHash] = entity
            entity
        }
        whenever(refreshRepository.findByTokenHash(any<String>())).thenAnswer {
            Optional.ofNullable(refreshTokens[it.arguments[0] as String])
        }

        val props = AuthProperties(
            jwtSecret = "test-secret-key-at-least-32-characters-long",
            otpRequestsPerPhonePerHour = 20,
            otpRequestsPerIpPerHour = 20,
            returnDebugOtp = true,
            internalAuditToken = "test"
        )

        val service = AuthService(
            userRepository = userRepository,
            progressRepository = progressRepository,
            cardOwnershipRepository = cardsRepository,
            deckRepository = deckRepository,
            refreshTokenRepository = refreshRepository,
            otpStore = InMemoryOtpStore(),
            rateLimitStore = InMemoryRateLimitStore(),
            jwtService = JwtService(props),
            auditService = AuditService(auditRepository, ObjectMapper()),
            authProperties = props
        )

        val otp = service.requestOtp("+79991234567", "device-1", "127.0.0.1", "req-1")
        assertNotNull(otp.debugOtpCode)

        val token = service.verifyOtp(otp.otpSessionId, "+79991234567", otp.debugOtpCode!!, "req-2")
        assertTrue(token.accessToken.isNotBlank())
        assertTrue(token.refreshToken.isNotBlank())

        val refreshed = service.refresh(token.refreshToken, "req-3")
        assertNotEquals(token.refreshToken, refreshed.refreshToken)
        assertEquals(token.userId, refreshed.userId)
    }

    @Test
    fun `rate limit works for otp requests`() {
        val userRepository = mock<UserJpaRepository>()
        val progressRepository = mock<PlayerProgressJpaRepository>()
        val cardsRepository = mock<CardOwnershipJpaRepository>()
        val deckRepository = mock<DeckJpaRepository>()
        val refreshRepository = mock<RefreshTokenJpaRepository>()
        val auditRepository = mock<AuditEventJpaRepository>()

        val props = AuthProperties(
            jwtSecret = "test-secret-key-at-least-32-characters-long",
            otpRequestsPerPhonePerHour = 1,
            otpRequestsPerIpPerHour = 20,
            returnDebugOtp = true,
            internalAuditToken = "test"
        )

        val service = AuthService(
            userRepository = userRepository,
            progressRepository = progressRepository,
            cardOwnershipRepository = cardsRepository,
            deckRepository = deckRepository,
            refreshTokenRepository = refreshRepository,
            otpStore = InMemoryOtpStore(),
            rateLimitStore = InMemoryRateLimitStore(),
            jwtService = JwtService(props),
            auditService = AuditService(auditRepository, ObjectMapper()),
            authProperties = props
        )

        service.requestOtp("+79991234567", null, "127.0.0.1", "req-1")
        assertThrows<TooManyRequestsException> {
            service.requestOtp("+79991234567", null, "127.0.0.1", "req-2")
        }
    }

    private class InMemoryOtpStore : OtpStore {
        private val sessions = mutableMapOf<String, OtpSession>()

        override fun save(session: OtpSession, ttlSeconds: Long) {
            sessions[session.sessionId] = session.copy(expiresAt = Instant.now().plusSeconds(ttlSeconds))
        }

        override fun find(sessionId: String): OtpSession? = sessions[sessionId]

        override fun delete(sessionId: String) {
            sessions.remove(sessionId)
        }
    }

    private class InMemoryRateLimitStore : RateLimitStore {
        private val counters = mutableMapOf<String, Long>()
        override fun increment(key: String, windowSeconds: Long): Long {
            val next = (counters[key] ?: 0) + 1
            counters[key] = next
            return next
        }
    }
}



