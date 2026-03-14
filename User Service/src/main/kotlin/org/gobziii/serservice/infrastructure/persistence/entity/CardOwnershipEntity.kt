package org.gobziii.serservice.infrastructure.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.util.UUID

@Entity
@Table(name = "card_ownership")
class CardOwnershipEntity(
    @Id
    val id: String = UUID.randomUUID().toString(),
    @Column(name = "user_id", nullable = false)
    var userId: String,
    @Column(name = "card_id", nullable = false)
    var cardId: String,
    @Column(nullable = false)
    var quantity: Int = 1
) {
    protected constructor() : this(
        userId = "",
        cardId = "",
        quantity = 1
    )
}

