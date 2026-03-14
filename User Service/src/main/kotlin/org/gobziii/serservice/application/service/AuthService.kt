package org.gobziii.serservice.application.service

import org.gobziii.serservice.application.port.output.OtpStore
import org.gobziii.serservice.application.port.output.RateLimitStore
import org.gobziii.serservice.config.AuthProperties
import org.gobziii.serservice.domain.exception.ForbiddenException
import org.gobziii.serservice.domain.exception.NotFoundException
import org.gobziii.serservice.domain.exception.TooManyRequestsException
import org.gobziii.serservice.domain.exception.UnauthorizedException
import org.gobziii.serservice.domain.model.OtpSession
import org.gobziii.serservice.domain.model.TokenPair
import org.gobziii.serservice.domain.model.UserStatus
import org.gobziii.serservice.infrastructure.persistence.entity.CardOwnershipEntity
import org.gobziii.serservice.infrastructure.persistence.entity.DeckEntity
import org.gobziii.serservice.infrastructure.persistence.entity.PlayerProgressEntity
import org.gobziii.serservice.infrastructure.persistence.entity.RefreshTokenEntity
import org.gobziii.serservice.infrastructure.persistence.entity.UserEntity
import org.gobziii.serservice.infrastructure.persistence.repository.CardOwnershipJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.DeckJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.PlayerProgressJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.RefreshTokenJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.UserJpaRepository
import org.gobziii.serservice.infrastructure.service.JwtService
import org.gobziii.serservice.presentation.dto.RequestOtpResponse
import org.gobziii.serservice.presentation.dto.TokenResponse
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.SecureRandom
import java.time.Instant
import java.util.UUID

@Service
@Transactional
class AuthService(
    private val userRepository: UserJpaRepository,
    private val progressRepository: PlayerProgressJpaRepository,
    private val cardOwnershipRepository: CardOwnershipJpaRepository,
    private val deckRepository: DeckJpaRepository,
    private val refreshTokenRepository: RefreshTokenJpaRepository,
    private val otpStore: OtpStore,
    private val rateLimitStore: RateLimitStore,
    private val jwtService: JwtService,
    private val auditService: AuditService,
    private val authProperties: AuthProperties
) {
    private val logger = LoggerFactory.getLogger(javaClass)
    private val random = SecureRandom()

    fun requestOtp(phoneRaw: String, deviceId: String?, ip: String, requestId: String): RequestOtpResponse {
        val phone = normalizePhone(phoneRaw)

        val phoneWindowCount = rateLimitStore.increment("otp:limit:phone:$phone", 3600)
        if (phoneWindowCount > authProperties.otpRequestsPerPhonePerHour) {
            throw TooManyRequestsException("OTP limit exceeded for phone")
        }

        val ipWindowCount = rateLimitStore.increment("otp:limit:ip:$ip", 3600)
        if (ipWindowCount > authProperties.otpRequestsPerIpPerHour) {
            throw TooManyRequestsException("OTP limit exceeded for ip")
        }

        val otp = (100000 + random.nextInt(900000)).toString()
        val session = OtpSession(
            sessionId = UUID.randomUUID().toString(),
            phone = phone,
            otpHash = sha256(otp),
            expiresAt = Instant.now().plusSeconds(authProperties.otpTtlSeconds),
            attemptsLeft = authProperties.otpAttempts
        )

        otpStore.save(session, authProperties.otpTtlSeconds)
        auditService.write(null, requestId, "AUTH_OTP_REQUESTED", mapOf("phone" to phone, "deviceId" to deviceId, "ip" to ip))

        logger.info("OTP requested for phone {}", phone)
        return RequestOtpResponse(
            otpSessionId = session.sessionId,
            expiresAt = session.expiresAt,
            debugOtpCode = otp.takeIf { authProperties.returnDebugOtp }
        )
    }

    fun verifyOtp(sessionId: String, phoneRaw: String, otpCode: String, requestId: String): TokenResponse {
        val phone = normalizePhone(phoneRaw)
        val session = otpStore.find(sessionId) ?: throw NotFoundException("OTP session not found or expired")

        if (session.phone != phone) {
            throw UnauthorizedException("Phone does not match OTP session")
        }
        if (session.expiresAt.isBefore(Instant.now())) {
            otpStore.delete(sessionId)
            throw UnauthorizedException("OTP expired")
        }

        if (session.otpHash != sha256(otpCode)) {
            val attemptsLeft = session.attemptsLeft - 1
            if (attemptsLeft <= 0) {
                otpStore.delete(sessionId)
            } else {
                otpStore.save(session.copy(attemptsLeft = attemptsLeft), authProperties.otpTtlSeconds)
            }
            throw UnauthorizedException("Invalid OTP code")
        }

        otpStore.delete(sessionId)

        val user = upsertVerifiedUser(phone)
        if (user.status == UserStatus.BLOCKED) {
            throw ForbiddenException("User is blocked")
        }

        user.lastLoginAt = Instant.now()
        userRepository.save(user)

        val tokenPair = issueTokenPair(user.id, user.phoneE164)
        auditService.write(user.id, requestId, "AUTH_OTP_VERIFIED", mapOf("userId" to user.id, "phone" to user.phoneE164))

        return TokenResponse(
            accessToken = tokenPair.accessToken,
            refreshToken = tokenPair.refreshToken,
            accessTokenExpiresAt = tokenPair.accessTokenExpiresAt,
            refreshTokenExpiresAt = tokenPair.refreshTokenExpiresAt,
            userId = tokenPair.userId
        )
    }

    fun refresh(refreshToken: String, requestId: String): TokenResponse {
        val tokenHash = sha256(refreshToken)
        val stored = refreshTokenRepository.findByTokenHash(tokenHash)
            .orElseThrow { UnauthorizedException("Refresh token is invalid") }

        if (stored.revokedAt != null || stored.expiresAt.isBefore(Instant.now())) {
            throw UnauthorizedException("Refresh token is expired or revoked")
        }

        stored.revokedAt = Instant.now()
        refreshTokenRepository.save(stored)

        val user = userRepository.findById(stored.userId)
            .orElseThrow { UnauthorizedException("User for token is not found") }

        val tokenPair = issueTokenPair(user.id, user.phoneE164)
        auditService.write(user.id, requestId, "AUTH_TOKEN_REFRESHED", mapOf("userId" to user.id))

        return TokenResponse(
            accessToken = tokenPair.accessToken,
            refreshToken = tokenPair.refreshToken,
            accessTokenExpiresAt = tokenPair.accessTokenExpiresAt,
            refreshTokenExpiresAt = tokenPair.refreshTokenExpiresAt,
            userId = tokenPair.userId
        )
    }

    private fun upsertVerifiedUser(phone: String): UserEntity {
        val existing = userRepository.findByPhoneE164(phone).orElse(null)
        if (existing != null) {
            if (existing.status == UserStatus.PENDING_VERIFICATION) {
                existing.status = UserStatus.ACTIVE
            }
            return existing
        }

        val user = userRepository.save(
            UserEntity(
                phoneE164 = phone,
                status = UserStatus.ACTIVE,
                displayName = "Player-${phone.takeLast(4)}"
            )
        )

        progressRepository.save(PlayerProgressEntity(userId = user.id))

        val starterCards = listOf("CARD_001", "CARD_002", "CARD_003", "CARD_004", "CARD_005")
        cardOwnershipRepository.saveAll(starterCards.map { CardOwnershipEntity(userId = user.id, cardId = it, quantity = 1) })

        deckRepository.save(
            DeckEntity(
                userId = user.id,
                name = "Starter Deck",
                cardIds = starterCards.joinToString(","),
                isActive = true
            )
        )

        return user
    }

    private fun issueTokenPair(userId: String, phone: String): TokenPair {
        val (accessToken, accessExpiresAt) = jwtService.issueAccessToken(userId, phone)
        val refreshToken = UUID.randomUUID().toString() + UUID.randomUUID().toString()
        val refreshExpiresAt = Instant.now().plusSeconds(authProperties.refreshTtlSeconds)

        refreshTokenRepository.save(
            RefreshTokenEntity(
                userId = userId,
                tokenHash = sha256(refreshToken),
                expiresAt = refreshExpiresAt
            )
        )

        return TokenPair(
            accessToken = accessToken,
            refreshToken = refreshToken,
            accessTokenExpiresAt = accessExpiresAt,
            refreshTokenExpiresAt = refreshExpiresAt,
            userId = userId
        )
    }
}

