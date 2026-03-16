package org.gobziii.serservice.infrastructure.persistence.repository

import org.gobziii.serservice.infrastructure.persistence.entity.DeckEntity
import org.springframework.data.jpa.repository.JpaRepository

interface DeckJpaRepository : JpaRepository<DeckEntity, String> {
    fun findByUserId(userId: String): List<DeckEntity>
    fun deleteByUserId(userId: String): Long
}

