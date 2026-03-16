package org.gobziii.serservice.infrastructure.persistence.repository

import org.gobziii.serservice.infrastructure.persistence.entity.RefreshTokenEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.util.Optional

interface RefreshTokenJpaRepository : JpaRepository<RefreshTokenEntity, String> {
    fun findByTokenHash(tokenHash: String): Optional<RefreshTokenEntity>
    fun deleteByUserId(userId: String): Long
}

