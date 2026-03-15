package org.gobziii.serservice.config

import io.swagger.v3.oas.annotations.OpenAPIDefinition
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType
import io.swagger.v3.oas.annotations.info.Contact
import io.swagger.v3.oas.annotations.info.Info
import io.swagger.v3.oas.annotations.security.SecurityScheme
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.context.annotation.Configuration

@Configuration
@OpenAPIDefinition(
    info = Info(
        title = "User Service API",
        version = "v1",
        description = "API для мобильного клиента: регистрация и вход по email, профиль, колоды, прогресс и коллекция карт.",
        contact = Contact(name = "Backend Team")
    ),
    tags = [
        Tag(name = "Auth", description = "Регистрация, вход и обновление токенов"),
        Tag(name = "Profile", description = "Профиль текущего пользователя и игрока"),
        Tag(name = "Cards", description = "Коллекции карт пользователя и игрока"),
        Tag(name = "Progress", description = "Прогресс, рейтинг и достижения"),
        Tag(name = "Decks", description = "CRUD и активация колод"),
        Tag(name = "Players", description = "Эндпоинты по игроку"),
        Tag(name = "Social", description = "Друзья и social-функции"),
        Tag(name = "Internal", description = "Внутренние endpoint-ы для сервисов"),
        Tag(name = "Health", description = "Технические endpoint-ы состояния сервиса")
    ]
)
@SecurityScheme(
    name = "bearerAuth",
    type = SecuritySchemeType.HTTP,
    scheme = "bearer",
    bearerFormat = "JWT",
    `in` = SecuritySchemeIn.HEADER,
    description = "Передавайте access token в формате: Bearer <jwt>"
)
class OpenApiConfig


