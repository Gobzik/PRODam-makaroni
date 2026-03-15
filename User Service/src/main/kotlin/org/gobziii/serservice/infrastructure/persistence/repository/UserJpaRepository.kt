package org.gobziii.serservice.infrastructure.persistence.repository

import org.gobziii.serservice.infrastructure.persistence.entity.UserEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.util.Optional

interface UserJpaRepository : JpaRepository<UserEntity, String> {
    fun findByPhoneE164(phoneE164: String): Optional<UserEntity>
    fun findFirstByDisplayNameIgnoreCase(displayName: String): Optional<UserEntity>
    fun findByIdIn(ids: Collection<String>): List<UserEntity>
}

