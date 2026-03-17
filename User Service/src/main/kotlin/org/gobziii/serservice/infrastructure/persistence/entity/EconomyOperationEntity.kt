package org.gobziii.serservice.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.PrePersist
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "economy_operations")
class EconomyOperationEntity(
    @Id
    @Column(name = "operation_id", length = 128)
    var operationId: String,
    @Column(name = "user_id", nullable = false, length = 64)
    var userId: String,
    @Column(name = "request_fingerprint", nullable = false, length = 512)
    var requestFingerprint: String,
    @Column(name = "coins_delta", nullable = false)
    var coinsDelta: Int,
    @Column(name = "granted_cards_json", nullable = false, columnDefinition = "TEXT")
    var grantedCardsJson: String,
    @Column(name = "resulting_coins", nullable = false)
    var resultingCoins: Int,
    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.now()
) {
    protected constructor() : this(
        operationId = "",
        userId = "",
        requestFingerprint = "",
        coinsDelta = 0,
        grantedCardsJson = "[]",
        resultingCoins = 0
    )

    @PrePersist
    fun onCreate() {
        createdAt = Instant.now()
    }
}

