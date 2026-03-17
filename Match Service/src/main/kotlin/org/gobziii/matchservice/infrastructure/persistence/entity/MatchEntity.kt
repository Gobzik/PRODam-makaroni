package org.gobziii.matchservice.infrastructure.persistence.entity

import jakarta.persistence.*
import org.gobziii.matchservice.domain.model.BotDifficulty
import org.gobziii.matchservice.domain.model.MatchGameMode
import org.gobziii.matchservice.domain.model.MatchStatus
import org.gobziii.matchservice.domain.model.MatchResult
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "matches")
class MatchEntity(
    @Id
    val id: String = UUID.randomUUID().toString(),

    @Column(name = "player1_id", nullable = false)
    val player1Id: String,

    @Column(name = "player2_id", nullable = false)
    val player2Id: String,

    @ElementCollection
    @CollectionTable(name = "match_player1_deck", joinColumns = [JoinColumn(name = "match_id")])
    @Column(name = "card_id")
    val player1Deck: List<String>,

    @ElementCollection
    @CollectionTable(name = "match_player2_deck", joinColumns = [JoinColumn(name = "match_id")])
    val player2Deck: List<String>,

    @Enumerated(EnumType.STRING)
    @Column(name = "bot_difficulty")
    var botDifficulty: BotDifficulty? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "game_mode", nullable = false)
    var gameMode: MatchGameMode = MatchGameMode.MATCHMAKING,

    @ElementCollection
    @CollectionTable(name = "match_modifiers", joinColumns = [JoinColumn(name = "match_id")])
    @Column(name = "modifier")
    var modifiers: List<String> = emptyList(),

    @ElementCollection
    @CollectionTable(name = "match_board_elements", joinColumns = [JoinColumn(name = "match_id")])
    @MapKeyColumn(name = "position")
    @Column(name = "element")
    var boardElements: Map<Int, String> = emptyMap(),

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: MatchStatus,

    @Column(name = "current_turn")
    var currentTurn: String?,

    @OneToMany(mappedBy = "match", cascade = [CascadeType.ALL], fetch = FetchType.EAGER, orphanRemoval = true)
    var moves: MutableList<MoveEntity> = mutableListOf(),

    @Enumerated(EnumType.STRING)
    @Column(name = "result")
    var result: MatchResult? = null,

    @Column(name = "started_at")
    var startedAt: Instant?,

    @Column(name = "turn_deadline_at")
    var turnDeadlineAt: Instant?,

    @Column(name = "finished_at")
    var finishedAt: Instant?,

    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.now(),
)
