package org.gobziii.catalogservice.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.PrePersist
import jakarta.persistence.PreUpdate
import jakarta.persistence.Table
import org.gobziii.catalogservice.domain.model.CardRarity
import org.gobziii.catalogservice.domain.model.CardStatus
import java.time.Instant

@Entity
@Table(name = "cards")
class CardEntity(
    @Id
    val id: String,
    @Column(nullable = false, unique = true)
    var code: String,
    @Column(nullable = false)
    var name: String,
    @Column(nullable = false, columnDefinition = "TEXT")
    var description: String,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var rarity: CardRarity,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: CardStatus = CardStatus.ACTIVE,
    @Column(name = "top_power", nullable = false)
    var topPower: Int,
    @Column(name = "right_power", nullable = false)
    var rightPower: Int,
    @Column(name = "bottom_power", nullable = false)
    var bottomPower: Int,
    @Column(name = "left_power", nullable = false)
    var leftPower: Int,
    @Column(name = "mana_cost", nullable = false)
    var manaCost: Int,
    @Column(name = "artwork_url")
    var artworkUrl: String? = null,
    @Column(name = "synergy_tags", nullable = false, columnDefinition = "TEXT")
    var synergyTags: String = "",
    @Column(nullable = false)
    var version: Long = 1,
    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.now(),
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now()
) {
    protected constructor() : this(
        id = "",
        code = "",
        name = "",
        description = "",
        rarity = CardRarity.COMMON,
        status = CardStatus.ACTIVE,
        topPower = 1,
        rightPower = 1,
        bottomPower = 1,
        leftPower = 1,
        manaCost = 1,
        artworkUrl = null,
        synergyTags = "",
        version = 1,
        createdAt = Instant.EPOCH,
        updatedAt = Instant.EPOCH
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

