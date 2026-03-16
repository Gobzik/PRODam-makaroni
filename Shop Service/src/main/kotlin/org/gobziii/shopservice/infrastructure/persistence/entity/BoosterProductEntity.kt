package org.gobziii.shopservice.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.PrePersist
import jakarta.persistence.PreUpdate
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "booster_products")
class BoosterProductEntity(
    @Id
    @Column(length = 64)
    var id: String,
    @Column(nullable = false, length = 128)
    var name: String,
    @Column(nullable = true, length = 512)
    var description: String? = null,
    @Column(name = "price_coins", nullable = false)
    var priceCoins: Int,
    @Column(name = "cards_per_pack", nullable = false)
    var cardsPerPack: Int,
    @Column(name = "guaranteed_cards", nullable = false)
    var guaranteedCards: Int = 0,
    @Column(nullable = false)
    var enabled: Boolean = true,
    @Column(name = "display_order", nullable = false)
    var displayOrder: Int = 0,
    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.now(),
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now()
) {
    protected constructor() : this(
        id = "",
        name = "",
        description = null,
        priceCoins = 0,
        cardsPerPack = 1
    )

    @PrePersist
    fun onCreate() {
        val now = Instant.now()
        createdAt = now
        updatedAt = now
    }

    @PreUpdate
    fun onUpdate() {
        updatedAt = Instant.now()
    }
}

