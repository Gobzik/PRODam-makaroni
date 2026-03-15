package org.gobziii.catalogservice.infrastructure.persistence.repository

import org.gobziii.catalogservice.infrastructure.persistence.entity.BalancePatchEntity
import org.springframework.data.jpa.repository.JpaRepository

interface BalancePatchJpaRepository : JpaRepository<BalancePatchEntity, Long>

