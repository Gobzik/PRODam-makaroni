package org.gobziii.serservice.application

import com.fasterxml.jackson.databind.ObjectMapper
import org.gobziii.serservice.application.service.AuditService
import org.gobziii.serservice.application.service.AuthService
import org.gobziii.serservice.config.AuthProperties
import org.gobziii.serservice.domain.exception.ValidationException
import org.gobziii.serservice.infrastructure.persistence.entity.RefreshTokenEntity
import org.gobziii.serservice.infrastructure.persistence.entity.UserEntity
import org.gobziii.serservice.infrastructure.persistence.entity.DeckEntity
import org.gobziii.serservice.infrastructure.persistence.entity.CardOwnershipEntity
import org.gobziii.serservice.infrastructure.persistence.repository.AuditEventJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.CardOwnershipJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.DeckJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.PlayerProgressJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.RefreshTokenJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.UserJpaRepository
import org.gobziii.serservice.infrastructure.service.CatalogCardDto
import org.gobziii.serservice.infrastructure.service.CatalogClient
import org.gobziii.serservice.infrastructure.service.JwtService
import org.gobziii.serservice.presentation.dto.LoginRequest
import org.gobziii.serservice.presentation.dto.RegisterRequest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.util.Optional
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder

class AuthServiceTest {

    @Test
    fun `register creates deck named Колода 1 and unlocks starter cards`() {
        val userRepository = mock<UserJpaRepository>()
        val progressRepository = mock<PlayerProgressJpaRepository>()
        val cardsRepository = mock<CardOwnershipJpaRepository>()
        val deckRepository = mock<DeckJpaRepository>()
        val refreshRepository = mock<RefreshTokenJpaRepository>()
        val auditRepository = mock<AuditEventJpaRepository>()
        val catalogClient = mock<CatalogClient>()
        val passwordEncoder = BCryptPasswordEncoder()

        val usersByEmail = mutableMapOf<String, UserEntity>()
        val usersById = mutableMapOf<String, UserEntity>()
        val savedDecks = mutableListOf<DeckEntity>()
        val savedOwnerships = mutableListOf<CardOwnershipEntity>()

        whenever(userRepository.existsByEmailIgnoreCase(any<String>())).thenAnswer {
            usersByEmail.containsKey((it.arguments[0] as String).lowercase())
        }
        whenever(userRepository.existsByDisplayNameIgnoreCase(any<String>())).thenReturn(false)
        whenever(userRepository.save(any<UserEntity>())).thenAnswer {
            val entity = it.arguments[0] as UserEntity
            usersByEmail[entity.email.lowercase()] = entity
            usersById[entity.id] = entity
            entity
        }
        whenever(userRepository.findById(any<String>())).thenAnswer {
            Optional.ofNullable(usersById[it.arguments[0] as String])
        }

        whenever(cardsRepository.findByUserId(any<String>())).thenReturn(emptyList())
        whenever(catalogClient.fetchCardsByIds(any<List<String>>())).thenAnswer {
            (it.arguments[0] as List<String>).map { id ->
                CatalogCardDto(
                    id = id,
                    name = id,
                    rarity = "COMMON",
                    topPower = 1,
                    rightPower = 1,
                    bottomPower = 1,
                    leftPower = 1,
                    artworkUrl = null
                )
            }
        }
        whenever(cardsRepository.saveAll(any<List<CardOwnershipEntity>>())).thenAnswer {
            val list = it.arguments[0] as List<CardOwnershipEntity>
            savedOwnerships.addAll(list)
            list
        }
        whenever(deckRepository.save(any<DeckEntity>())).thenAnswer {
            val deck = it.arguments[0] as DeckEntity
            savedDecks.add(deck)
            deck
        }

        val props = AuthProperties(
            jwtSecret = "test-secret-key-at-least-32-characters-long",
            passwordMinLength = 8,
            internalAuditToken = "test"
        )

        val service = AuthService(
            userRepository = userRepository,
            progressRepository = progressRepository,
            cardOwnershipRepository = cardsRepository,
            deckRepository = deckRepository,
            refreshTokenRepository = refreshRepository,
            jwtService = JwtService(props),
            auditService = AuditService(auditRepository, ObjectMapper()),
            authProperties = props,
            passwordEncoder = passwordEncoder,
            catalogClient = catalogClient
        )

        service.register(
            RegisterRequest(
                email = "starter@example.com",
                password = "StrongPass123",
                displayName = "Starter"
            ),
            "req-starter"
        )

        assertTrue(savedDecks.any { it.name == "Колода 1" })
        assertEquals(
            setOf("CARD_GOSUSLUGI", "CARD_YANDEX", "CARD_2GIS", "CARD_WILDBERRIES", "CARD_TINKOFF"),
            savedOwnerships.map { it.cardId }.toSet()
        )
    }

    @Test
    fun `register-login-refresh flow works`() {
        val userRepository = mock<UserJpaRepository>()
        val progressRepository = mock<PlayerProgressJpaRepository>()
        val cardsRepository = mock<CardOwnershipJpaRepository>()
        val deckRepository = mock<DeckJpaRepository>()
        val refreshRepository = mock<RefreshTokenJpaRepository>()
        val auditRepository = mock<AuditEventJpaRepository>()
        val catalogClient = mock<CatalogClient>().also {
            whenever(it.fetchCards(any())).thenReturn(emptyList())
            whenever(it.fetchCardsByIds(any<List<String>>())).thenAnswer { call ->
                (call.arguments[0] as List<String>).map { id ->
                    CatalogCardDto(
                        id = id,
                        name = id,
                        rarity = "COMMON",
                        topPower = 1,
                        rightPower = 1,
                        bottomPower = 1,
                        leftPower = 1,
                        artworkUrl = null
                    )
                }
            }
        }
        val passwordEncoder = BCryptPasswordEncoder()

        val usersByEmail = mutableMapOf<String, UserEntity>()
        val usersById = mutableMapOf<String, UserEntity>()
        val refreshTokens = mutableMapOf<String, RefreshTokenEntity>()

        whenever(userRepository.existsByEmailIgnoreCase(any<String>())).thenAnswer {
            usersByEmail.containsKey((it.arguments[0] as String).lowercase())
        }
        whenever(userRepository.existsByDisplayNameIgnoreCase(any<String>())).thenReturn(false)
        whenever(userRepository.findByEmailIgnoreCase(any<String>())).thenAnswer {
            Optional.ofNullable(usersByEmail[(it.arguments[0] as String).lowercase()])
        }
        whenever(userRepository.save(any<UserEntity>())).thenAnswer {
            val entity = it.arguments[0] as UserEntity
            usersByEmail[entity.email.lowercase()] = entity
            usersById[entity.id] = entity
            entity
        }
        whenever(userRepository.findById(any<String>())).thenAnswer {
            Optional.ofNullable(usersById[it.arguments[0] as String])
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
            passwordMinLength = 8,
            internalAuditToken = "test"
        )

        val service = AuthService(
            userRepository = userRepository,
            progressRepository = progressRepository,
            cardOwnershipRepository = cardsRepository,
            deckRepository = deckRepository,
            refreshTokenRepository = refreshRepository,
            jwtService = JwtService(props),
            auditService = AuditService(auditRepository, ObjectMapper()),
            authProperties = props,
            passwordEncoder = passwordEncoder,
            catalogClient = catalogClient
        )

        val registered = service.register(
            RegisterRequest(
                email = "makar@example.com",
                password = "StrongPass123",
                displayName = "Makar"
            ),
            "req-1"
        )
        assertNotNull(registered.accessToken)

        val token = service.login(
            LoginRequest(
                email = "makar@example.com",
                password = "StrongPass123"
            ),
            "req-2"
        )
        assertTrue(token.accessToken.isNotBlank())
        assertTrue(token.refreshToken.isNotBlank())

        val refreshed = service.refresh(token.refreshToken, "req-3")
        assertNotEquals(token.refreshToken, refreshed.refreshToken)
        assertEquals(token.userId, refreshed.userId)
    }

    @Test
    fun `register rejects weak password`() {
        val userRepository = mock<UserJpaRepository>()
        val progressRepository = mock<PlayerProgressJpaRepository>()
        val cardsRepository = mock<CardOwnershipJpaRepository>()
        val deckRepository = mock<DeckJpaRepository>()
        val refreshRepository = mock<RefreshTokenJpaRepository>()
        val auditRepository = mock<AuditEventJpaRepository>()
        val catalogClient = mock<CatalogClient>().also { whenever(it.fetchCards(any())).thenReturn(emptyList()) }
        val passwordEncoder = BCryptPasswordEncoder()

        whenever(userRepository.existsByEmailIgnoreCase(any<String>())).thenReturn(false)
        whenever(userRepository.existsByDisplayNameIgnoreCase(any<String>())).thenReturn(false)

        val props = AuthProperties(
            jwtSecret = "test-secret-key-at-least-32-characters-long",
            passwordMinLength = 8,
            internalAuditToken = "test"
        )

        val service = AuthService(
            userRepository = userRepository,
            progressRepository = progressRepository,
            cardOwnershipRepository = cardsRepository,
            deckRepository = deckRepository,
            refreshTokenRepository = refreshRepository,
            jwtService = JwtService(props),
            auditService = AuditService(auditRepository, ObjectMapper()),
            authProperties = props,
            passwordEncoder = passwordEncoder,
            catalogClient = catalogClient
        )

        assertThrows<ValidationException> {
            service.register(
                RegisterRequest(
                    email = "makar@example.com",
                    password = "weakpass",
                    displayName = "Makar"
                ),
                "req-1"
            )
        }
    }

    @Test
    fun `register rejects duplicate display name`() {
        val userRepository = mock<UserJpaRepository>()
        val progressRepository = mock<PlayerProgressJpaRepository>()
        val cardsRepository = mock<CardOwnershipJpaRepository>()
        val deckRepository = mock<DeckJpaRepository>()
        val refreshRepository = mock<RefreshTokenJpaRepository>()
        val auditRepository = mock<AuditEventJpaRepository>()
        val catalogClient = mock<CatalogClient>()
        val passwordEncoder = BCryptPasswordEncoder()

        whenever(userRepository.existsByEmailIgnoreCase(any<String>())).thenReturn(false)
        whenever(userRepository.existsByDisplayNameIgnoreCase(any<String>())).thenReturn(true)

        val props = AuthProperties(
            jwtSecret = "test-secret-key-at-least-32-characters-long",
            passwordMinLength = 8,
            internalAuditToken = "test"
        )

        val service = AuthService(
            userRepository = userRepository,
            progressRepository = progressRepository,
            cardOwnershipRepository = cardsRepository,
            deckRepository = deckRepository,
            refreshTokenRepository = refreshRepository,
            jwtService = JwtService(props),
            auditService = AuditService(auditRepository, ObjectMapper()),
            authProperties = props,
            passwordEncoder = passwordEncoder,
            catalogClient = catalogClient
        )

        val ex = assertThrows<ValidationException> {
            service.register(
                RegisterRequest(
                    email = "new@example.com",
                    password = "StrongPass123",
                    displayName = "Makar"
                ),
                "req-duplicate-display-name"
            )
        }

        assertEquals("Display name is already taken", ex.message)
    }
}


