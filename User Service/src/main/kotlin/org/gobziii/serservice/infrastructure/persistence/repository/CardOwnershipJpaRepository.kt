package org.gobziii.serservice.infrastructure.persistence.repository

import org.gobziii.serservice.infrastructure.persistence.entity.CardOwnershipEntity
import org.springframework.data.jpa.repository.JpaRepository

interface CardOwnershipJpaRepository : JpaRepository<CardOwnershipEntity, String> {
    fun findByUserId(userId: String): List<CardOwnershipEntity>
    fun findFirstByUserIdAndCardId(userId: String, cardId: String): CardOwnershipEntity?
    fun deleteByUserId(userId: String): Long
}

