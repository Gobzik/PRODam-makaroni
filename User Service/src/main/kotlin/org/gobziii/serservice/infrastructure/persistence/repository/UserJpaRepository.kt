package org.gobziii.serservice.infrastructure.persistence.repository

import org.gobziii.serservice.infrastructure.persistence.entity.UserEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.util.Optional

interface UserJpaRepository : JpaRepository<UserEntity, String> {
    fun findByEmailIgnoreCase(email: String): Optional<UserEntity>
    fun existsByEmailIgnoreCase(email: String): Boolean
    fun findFirstByDisplayNameIgnoreCase(displayName: String): Optional<UserEntity>
    fun existsByDisplayNameIgnoreCase(displayName: String): Boolean
    fun existsByDisplayNameIgnoreCaseAndIdNot(displayName: String, id: String): Boolean
    fun findByIdIn(ids: Collection<String>): List<UserEntity>
}

