package org.gobziii.serservice.infrastructure.persistence.repository

import org.gobziii.serservice.infrastructure.persistence.entity.EconomyOperationEntity
import org.springframework.data.jpa.repository.JpaRepository

interface EconomyOperationJpaRepository : JpaRepository<EconomyOperationEntity, String>

