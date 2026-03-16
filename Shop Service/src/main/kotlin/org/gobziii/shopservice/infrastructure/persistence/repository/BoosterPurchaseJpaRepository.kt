package org.gobziii.shopservice.infrastructure.persistence.repository

import org.gobziii.shopservice.infrastructure.persistence.entity.BoosterPurchaseEntity
import org.springframework.data.jpa.repository.JpaRepository

interface BoosterPurchaseJpaRepository : JpaRepository<BoosterPurchaseEntity, String> {
    fun findByRequestId(requestId: String): BoosterPurchaseEntity?
    fun findAllByBoosterId(boosterId: String): List<BoosterPurchaseEntity>
}

