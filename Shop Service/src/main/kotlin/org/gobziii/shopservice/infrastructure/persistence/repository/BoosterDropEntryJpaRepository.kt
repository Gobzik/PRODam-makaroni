package org.gobziii.shopservice.infrastructure.persistence.repository

import org.gobziii.shopservice.infrastructure.persistence.entity.BoosterDropEntryEntity
import org.springframework.data.jpa.repository.JpaRepository

interface BoosterDropEntryJpaRepository : JpaRepository<BoosterDropEntryEntity, String> {
    fun findAllByBoosterIdOrderByPoolTypeAscCardIdAsc(boosterId: String): List<BoosterDropEntryEntity>
    fun deleteAllByBoosterId(boosterId: String)
}

