package org.gobziii.eventsservice.presentation.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.Instant

@Schema(description = "Запись игрока в сезонном рейтинге")
data class SeasonLeaderboardEntry(
    @field:Schema(description = "Позиция в таблице", example = "1")
    val position: Int,
    @field:Schema(description = "ID игрока", example = "7dc8f5da-0e4f-4c80-8773-53de4ad2f8d2")
    val userId: String,
    @field:Schema(description = "Имя игрока", example = "Makar")
    val username: String,
    @field:Schema(description = "URL аватара", nullable = true)
    val avatarUrl: String?,
    @field:Schema(description = "Название ранга", example = "Gold")
    val rankTitle: String,
    @field:Schema(description = "Сезонный рейтинг", example = "1220")
    val seasonRating: Int,
    @field:Schema(description = "Победы в сезоне", example = "10")
    val seasonWins: Int,
    @field:Schema(description = "Поражения в сезоне", example = "4")
    val seasonLosses: Int
)

@Schema(description = "Текущий сезон и таблица лидеров")
data class CurrentSeasonResponse(
    @field:Schema(description = "ID сезона")
    val seasonId: String,
    @field:Schema(description = "Название сезона", example = "Сезон 1")
    val name: String,
    @field:Schema(description = "Начало сезона", example = "2026-03-01T00:00:00Z")
    val startsAt: Instant,
    @field:Schema(description = "Окончание сезона", example = "2026-03-31T23:59:59Z")
    val endsAt: Instant,
    @field:Schema(description = "Позиция текущего игрока", nullable = true, example = "15")
    val myPosition: Int?,
    @field:Schema(description = "Сезонный рейтинг текущего игрока", nullable = true, example = "1080")
    val mySeasonRating: Int?,
    @field:Schema(description = "Топ игроков сезона")
    val topPlayers: List<SeasonLeaderboardEntry>
)

@Schema(description = "Запрос админа на создание/обновление активного сезона")
data class AdminUpsertSeasonRequest(
    @field:NotBlank
    @field:Size(max = 128)
    @field:Schema(description = "Название сезона", example = "Сезон 2")
    val name: String,
    @field:Schema(description = "Начало сезона", example = "2026-04-01T00:00:00Z")
    val startsAt: Instant,
    @field:Schema(description = "Окончание сезона", example = "2026-04-30T23:59:59Z")
    val endsAt: Instant
)

@Schema(description = "Ответ админского API по сезону")
data class AdminSeasonResponse(
    val seasonId: String,
    val name: String,
    val startsAt: Instant,
    val endsAt: Instant,
    val isActive: Boolean
)

@Schema(description = "Запрос обновления статистики игрока в сезоне")
data class UpsertPlayerSeasonStatsRequest(
    @field:NotBlank
    val userId: String,
    @field:NotBlank
    @field:Size(max = 128)
    val username: String,
    val avatarUrl: String? = null,
    val seasonRating: Int,
    val seasonWins: Int,
    val seasonLosses: Int,
    val seasonMatchesPlayed: Int
)

@Schema(description = "Единый формат ошибки API")
data class ErrorResponse(
    val code: String,
    val message: String
)

