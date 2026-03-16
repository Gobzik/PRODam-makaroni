package org.gobziii.shopservice.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.PrePersist
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "booster_purchases")
class BoosterPurchaseEntity(
    @Id
    @Column(length = 64)
    var id: String = UUID.randomUUID().toString(),
    @Column(name = "request_id", nullable = false, length = 128, unique = true)
    var requestId: String,
    @Column(name = "user_id", nullable = false, length = 64)
    var userId: String,
    @Column(name = "booster_id", nullable = false, length = 64)
    var boosterId: String,
    @Column(name = "price_coins", nullable = false)
    var priceCoins: Int,
    @Column(name = "granted_cards_json", nullable = false, columnDefinition = "TEXT")
    var grantedCardsJson: String,
    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.now()
) {
    protected constructor() : this(
        requestId = "",
        userId = "",
        boosterId = "",
        priceCoins = 0,
        grantedCardsJson = "[]"
    )

    @PrePersist
    fun onCreate() {
        createdAt = Instant.now()
    }
}

