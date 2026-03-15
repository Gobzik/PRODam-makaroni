package org.gobziii.catalogservice.infrastructure.persistence.repository

import org.gobziii.catalogservice.infrastructure.persistence.entity.CardVersionEntity
import org.springframework.data.jpa.repository.JpaRepository

interface CardVersionJpaRepository : JpaRepository<CardVersionEntity, Long>

