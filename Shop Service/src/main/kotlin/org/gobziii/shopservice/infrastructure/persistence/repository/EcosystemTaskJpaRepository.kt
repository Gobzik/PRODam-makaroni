package org.gobziii.shopservice.infrastructure.persistence.repository

import org.gobziii.shopservice.infrastructure.persistence.entity.EcosystemTaskEntity
import org.springframework.data.jpa.repository.JpaRepository

interface EcosystemTaskJpaRepository : JpaRepository<EcosystemTaskEntity, String> {
    fun findAllByEnabledTrueOrderByDisplayOrderAscIdAsc(): List<EcosystemTaskEntity>
}

