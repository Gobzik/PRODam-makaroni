package org.gobziii.matchservice.infrastructure.persistence.repository

import org.gobziii.matchservice.infrastructure.persistence.entity.PlayerRatingEntity
import org.springframework.data.jpa.repository.JpaRepository

interface PlayerRatingRepository : JpaRepository<PlayerRatingEntity, String>

