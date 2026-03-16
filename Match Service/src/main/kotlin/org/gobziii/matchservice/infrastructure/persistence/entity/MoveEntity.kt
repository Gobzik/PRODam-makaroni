package org.gobziii.matchservice.infrastructure.persistence.entity

import jakarta.persistence.*
import java.time.Instant

@Entity
@Table(name = "match_moves")
class MoveEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    var id: String? = null,

    @ManyToOne
    @JoinColumn(name = "match_id", nullable = false)
    var match: MatchEntity,

    @Column(name = "player_id", nullable = false)
    var playerId: String,

    @Column(name = "move_id", nullable = false)
    var moveId: String,

    @Column(name = "card_id", nullable = false)
    var cardId: String,

    @Column(nullable = false)
    var position: Int,

    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.now(),
)