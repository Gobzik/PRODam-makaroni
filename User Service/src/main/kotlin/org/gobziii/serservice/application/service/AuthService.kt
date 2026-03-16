package org.gobziii.serservice.application.service

import org.gobziii.serservice.config.AuthProperties
import org.gobziii.serservice.domain.exception.ForbiddenException
import org.gobziii.serservice.domain.exception.UnauthorizedException
import org.gobziii.serservice.domain.exception.ValidationException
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
import org.gobziii.serservice.infrastructure.service.CatalogClient
import org.gobziii.serservice.infrastructure.service.JwtService
import org.gobziii.serservice.presentation.dto.LoginRequest
import org.gobziii.serservice.presentation.dto.RegisterRequest
import org.gobziii.serservice.presentation.dto.TokenResponse
import org.slf4j.LoggerFactory
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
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
    private val jwtService: JwtService,
    private val auditService: AuditService,
    private val authProperties: AuthProperties,
    private val passwordEncoder: PasswordEncoder,
    private val catalogClient: CatalogClient
) {
    companion object {
        private val log = LoggerFactory.getLogger(AuthService::class.java)

        /** ID стартовых карт из каталога. Выдаются каждому новому пользователю. */
        val STARTER_CARD_IDS = listOf(
            "CARD_GOSUSLUGI",
            "CARD_YANDEX",
            "CARD_2GIS",
            "CARD_WILDBERRIES",
            "CARD_TINKOFF"
        )
    }

    fun register(request: RegisterRequest, requestId: String): TokenResponse {
        val email = normalizeEmail(request.email)
        val rawPassword = request.password ?: throw ValidationException("Password is required")
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw ValidationException("Email is already registered")
        }
        validatePassword(rawPassword)
        val displayName = request.displayName?.trim()?.ifBlank { null } ?: defaultDisplayName(email)
        if (userRepository.existsByDisplayNameIgnoreCase(displayName)) {
            throw ValidationException("Display name is already taken")
        }

        val user = userRepository.save(
            UserEntity(
                email = email,
                passwordHash = passwordEncoder.encode(rawPassword!!) ?: throw ValidationException("Failed to encode password"),
                status = UserStatus.ACTIVE,
                displayName = displayName
            )
        )
        provisionStarterData(user.id)

        val tokenPair = issueTokenPair(user.id, user.email)
        auditService.write(user.id, requestId, "AUTH_REGISTERED", mapOf("userId" to user.id, "email" to user.email))
        return tokenResponse(tokenPair)
    }

    fun login(request: LoginRequest, requestId: String): TokenResponse {
        val email = normalizeEmail(request.email)
        val rawPassword = request.password ?: throw UnauthorizedException("Invalid email or password")
        val user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow { UnauthorizedException("Invalid email or password") }
        if (user.status == UserStatus.BLOCKED) {
            throw ForbiddenException("User is blocked")
        }
        if (!passwordMatches(rawPassword, user.passwordHash)) {
            throw UnauthorizedException("Invalid email or password")
        }

        user.lastLoginAt = Instant.now()
        userRepository.save(user)

        val tokenPair = issueTokenPair(user.id, user.email)
        auditService.write(user.id, requestId, "AUTH_LOGIN_SUCCESS", mapOf("userId" to user.id, "email" to user.email))
        return tokenResponse(tokenPair)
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

        val tokenPair = issueTokenPair(user.id, user.email)
        auditService.write(user.id, requestId, "AUTH_TOKEN_REFRESHED", mapOf("userId" to user.id))
        return tokenResponse(tokenPair)
    }

    private fun provisionStarterData(userId: String) {
        progressRepository.save(PlayerProgressEntity(userId = userId))

        val starterCards = resolveStarterCardsFromCatalog()

        // Cards placed into the initial deck must be unlocked for the user.
        unlockCardsForDeck(userId, starterCards)

        deckRepository.save(
            DeckEntity(
                userId = userId,
                name = "Колода 1",
                cardIds = starterCards.joinToString(","),
                isActive = true
            )
        )
    }

    private fun resolveStarterCardsFromCatalog(): List<String> {
        val catalogStarterIds = catalogClient.fetchCardsByIds(STARTER_CARD_IDS).map { it.id }.toSet()
        val missing = STARTER_CARD_IDS.filter { it !in catalogStarterIds }
        if (missing.isNotEmpty()) {
            log.error("Starter cards are missing in catalog: {}", missing)
            throw ValidationException("Starter cards are not configured in catalog: $missing")
        }
        return STARTER_CARD_IDS
    }

    private fun unlockCardsForDeck(userId: String, cardIds: List<String>) {
        if (cardIds.isEmpty()) return

        val ownedByCardId = cardOwnershipRepository.findByUserId(userId)
            .associateBy { it.cardId }

        val toSave = cardIds.map { cardId ->
            val existing = ownedByCardId[cardId]
            if (existing == null) {
                CardOwnershipEntity(userId = userId, cardId = cardId, quantity = 1)
            } else {
                if (existing.quantity <= 0) {
                    existing.quantity = 1
                }
                existing
            }
        }

        cardOwnershipRepository.saveAll(toSave)
    }

    private fun issueTokenPair(userId: String, email: String): TokenPair {
        val (accessToken, accessExpiresAt) = jwtService.issueAccessToken(userId, email)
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

    private fun tokenResponse(tokenPair: TokenPair): TokenResponse {
        return TokenResponse(
            accessToken = tokenPair.accessToken,
            refreshToken = tokenPair.refreshToken,
            accessTokenExpiresAt = tokenPair.accessTokenExpiresAt,
            refreshTokenExpiresAt = tokenPair.refreshTokenExpiresAt,
            userId = tokenPair.userId
        )
    }

    private fun defaultDisplayName(email: String): String {
        val raw = email.substringBefore("@").trim()
        return if (raw.length >= 2) raw.take(32) else "Player-${UUID.randomUUID().toString().take(8)}"
    }

    private fun validatePassword(password: String) {
        if (password.length < authProperties.passwordMinLength) {
            throw ValidationException("Password must be at least ${authProperties.passwordMinLength} characters")
        }
        val hasLetter = password.any { it.isLetter() }
        val hasDigit = password.any { it.isDigit() }
        if (!hasLetter || !hasDigit) {
            throw ValidationException("Password must contain letters and digits")
        }
    }

    private fun passwordMatches(rawPassword: String, encodedPassword: String): Boolean {
        return runCatching { passwordEncoder.matches(rawPassword, encodedPassword) }.getOrDefault(false)
    }
}

