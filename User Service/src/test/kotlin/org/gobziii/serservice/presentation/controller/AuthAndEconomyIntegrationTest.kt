package org.gobziii.serservice.presentation.controller

import org.gobziii.serservice.application.service.AuthService
import org.gobziii.serservice.infrastructure.persistence.entity.PlayerProgressEntity
import org.gobziii.serservice.infrastructure.persistence.entity.UserEntity
import org.gobziii.serservice.infrastructure.persistence.repository.DeckJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.PlayerProgressJpaRepository
import org.gobziii.serservice.infrastructure.persistence.repository.UserJpaRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import kotlin.test.assertEquals

@SpringBootTest
@ActiveProfiles("test")
class AuthAndEconomyIntegrationTest {

    @Autowired
    lateinit var userRepository: UserJpaRepository

    @Autowired
    lateinit var progressRepository: PlayerProgressJpaRepository

    @Autowired
    lateinit var deckRepository: DeckJpaRepository

    @BeforeEach
    fun setUp() {
        deckRepository.deleteAll()
        progressRepository.deleteAll()
        userRepository.deleteAll()
    }

    @Test
    fun `user is created and saved`() {
        val user = UserEntity(
            email = "test@example.com",
            passwordHash = "hash",
            displayName = "TestUser"
        )
        val saved = userRepository.save(user)

        val retrieved = userRepository.findById(saved.id)
        assertEquals(true, retrieved.isPresent)
        assertEquals("test@example.com", retrieved.get().email)
    }

    @Test
    fun `player progress is created for user`() {
        val user = userRepository.save(
            UserEntity(
                email = "progress@example.com",
                passwordHash = "hash",
                displayName = "ProgressUser"
            )
        )

        val progress = progressRepository.save(PlayerProgressEntity(userId = user.id, coins = 100))

        val retrieved = progressRepository.findById(user.id)
        assertEquals(true, retrieved.isPresent)
        assertEquals(100, retrieved.get().coins)
        assertEquals(user.id, retrieved.get().userId)
    }

    @Test
    fun `user can have multiple progress records`() {
        val user1 = userRepository.save(
            UserEntity(
                email = "user1@example.com",
                passwordHash = "hash",
                displayName = "User1"
            )
        )
        val user2 = userRepository.save(
            UserEntity(
                email = "user2@example.com",
                passwordHash = "hash",
                displayName = "User2"
            )
        )
        
        progressRepository.save(PlayerProgressEntity(userId = user1.id, coins = 100))
        progressRepository.save(PlayerProgressEntity(userId = user2.id, coins = 200))
        
        val allProgress = progressRepository.findAll()
        assertEquals(2, allProgress.size)
    }
}



