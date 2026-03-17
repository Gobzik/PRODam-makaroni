package org.gobziii.shopservice.infrastructure.persistence.repository

import org.gobziii.shopservice.infrastructure.persistence.entity.BoosterProductEntity
import org.springframework.data.jpa.repository.JpaRepository

interface BoosterProductJpaRepository : JpaRepository<BoosterProductEntity, String> {
    fun findAllByEnabledTrueOrderByDisplayOrderAscIdAsc(): List<BoosterProductEntity>
}

