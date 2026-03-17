package org.gobziii.catalogservice.presentation.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import org.gobziii.catalogservice.domain.model.CardRarity
import java.time.Instant

@Schema(description = "Карта каталога")
data class CardResponse(
    @field:Schema(description = "Уникальный идентификатор карты", example = "CARD_001")
    val id: String,
    @field:Schema(description = "Название карты", example = "City Sprinter")
    val name: String,
    @field:Schema(description = "Редкость: COMMON, RARE, EPIC, LEGENDARY", example = "COMMON")
    val rarity: CardRarity,
    @field:Schema(description = "Сила верхней стороны (1–10)", example = "5")
    val topPower: Int,
    @field:Schema(description = "Сила правой стороны (1–10)", example = "6")
    val rightPower: Int,
    @field:Schema(description = "Сила нижней стороны (1–10)", example = "3")
    val bottomPower: Int,
    @field:Schema(description = "Сила левой стороны (1–10)", example = "4")
    val leftPower: Int,
    @field:Schema(description = "URL изображения карты (может быть null)", nullable = true, example = "https://cdn.example.com/cards/city_sprinter.png")
    val artworkUrl: String?,
    @field:Schema(description = "Стихия карты: FIRE, ICE, WIND, EARTH, THUNDER, WATER, HOLY, POISON или null", nullable = true, example = "ICE")
    val element: String? = null
)

@Schema(description = "Запрос на создание новой карты (только для admins)")
data class CreateCardRequest(
    @field:NotBlank
    @field:Size(max = 64)
    @field:Schema(description = "Уникальный идентификатор карты, задаётся вручную", example = "CARD_011")
    val id: String,
    @field:NotBlank
    @field:Size(max = 128)
    @field:Schema(description = "Название карты", example = "Arena Tactician")
    val name: String,
    @field:Schema(description = "Редкость карты: COMMON, RARE, EPIC, LEGENDARY", example = "RARE")
    val rarity: CardRarity,
    @field:Min(1) @field:Max(10)
    @field:Schema(description = "Сила верхней стороны (1–10)", example = "7")
    val topPower: Int,
    @field:Min(1) @field:Max(10)
    @field:Schema(description = "Сила правой стороны (1–10)", example = "6")
    val rightPower: Int,
    @field:Min(1) @field:Max(10)
    @field:Schema(description = "Сила нижней стороны (1–10)", example = "7")
    val bottomPower: Int,
    @field:Min(1) @field:Max(10)
    @field:Schema(description = "Сила левой стороны (1–10)", example = "6")
    val leftPower: Int,
    @field:Size(max = 512)
    @field:Schema(description = "URL изображения карты (опционально)", nullable = true, example = "https://cdn.example.com/cards/arena_tactician.png")
    val artworkUrl: String? = null,
    @field:Size(max = 32)
    @field:Schema(description = "Стихия карты (опционально): FIRE, ICE, WIND, EARTH, THUNDER, WATER, HOLY, POISON", nullable = true, example = "FIRE")
    val element: String? = null
)

@Schema(description = "Запрос на балансный патч карты (только для admins). Передавайте только изменяемые поля.")
data class PatchCardRequest(
    @field:Size(max = 128)
    @field:Schema(description = "Новое название карты", nullable = true, example = "Arena Tactician v2")
    val name: String? = null,
    @field:Schema(description = "Новая редкость карты", nullable = true, example = "EPIC")
    val rarity: CardRarity? = null,
    @field:Min(1) @field:Max(10)
    @field:Schema(description = "Новая сила верхней стороны (1–10)", nullable = true, example = "8")
    val topPower: Int? = null,
    @field:Min(1) @field:Max(10)
    @field:Schema(description = "Новая сила правой стороны (1–10)", nullable = true, example = "7")
    val rightPower: Int? = null,
    @field:Min(1) @field:Max(10)
    @field:Schema(description = "Новая сила нижней стороны (1–10)", nullable = true, example = "6")
    val bottomPower: Int? = null,
    @field:Min(1) @field:Max(10)
    @field:Schema(description = "Новая сила левой стороны (1–10)", nullable = true, example = "5")
    val leftPower: Int? = null,
    @field:Size(max = 512)
    @field:Schema(description = "Новый URL изображения", nullable = true, example = "https://cdn.example.com/cards/new.png")
    val artworkUrl: String? = null,
    @field:Size(max = 32)
    @field:Schema(description = "Новая стихия карты (опционально, пустая строка — убрать стихию)", nullable = true, example = "FIRE")
    val element: String? = null,
    @field:NotBlank @field:Size(max = 256)
    @field:Schema(description = "Причина патча — обязательна для аудита", example = "Снижаем rightPower: карта слишком доминировала в мете")
    val reason: String,
    @field:NotBlank @field:Size(max = 64)
    @field:Schema(description = "ID автора патча", example = "admin-balance-team")
    val authorId: String
)

@Schema(description = "Стандартный ответ при ошибке")
data class ErrorResponse(
    @field:Schema(description = "Код ошибки", example = "NOT_FOUND")
    val code: String,
    @field:Schema(description = "Читаемое сообщение", example = "Card CARD_999 not found")
    val message: String,
    @field:Schema(description = "Время ошибки (UTC)", example = "2026-03-15T16:00:00Z")
    val timestamp: Instant = Instant.now()
)

@Schema(description = "Состояние Catalog Service")
data class HealthResponse(
    @field:Schema(description = "Общий статус сервиса", example = "UP")
    val status: String,
    @field:Schema(description = "Доступность PostgreSQL", example = "true")
    val database: Boolean,
    @field:Schema(description = "Доступность Redis", example = "true")
    val redis: Boolean,
    @field:Schema(description = "Время проверки", example = "2026-03-16T00:00:00Z")
    val timestamp: Instant
)

