package org.gobziii.shopservice.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.PrePersist
import jakarta.persistence.Table
import org.gobziii.shopservice.domain.model.BoosterPoolType
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "booster_drop_entries")
class BoosterDropEntryEntity(
    @Id
    @Column(length = 64)
    var id: String = UUID.randomUUID().toString(),
    @Column(name = "booster_id", nullable = false, length = 64)
    var boosterId: String,
    @Column(name = "card_id", nullable = false, length = 64)
    var cardId: String,
    @Enumerated(EnumType.STRING)
    @Column(name = "pool_type", nullable = false, length = 32)
    var poolType: BoosterPoolType,
    @Column(nullable = false)
    var weight: Int,
    @Column(nullable = false)
    var enabled: Boolean = true,
    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.now()
) {
    protected constructor() : this(
        boosterId = "",
        cardId = "",
        poolType = BoosterPoolType.STANDARD,
        weight = 1
    )

    @PrePersist
    fun onCreate() {
        createdAt = Instant.now()
    }
}

