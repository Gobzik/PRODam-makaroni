package org.gobziii.serservice.config

import io.swagger.v3.oas.annotations.OpenAPIDefinition
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType
import io.swagger.v3.oas.annotations.info.Contact
import io.swagger.v3.oas.annotations.info.Info
import io.swagger.v3.oas.annotations.security.SecurityScheme
import org.springdoc.core.models.GroupedOpenApi
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
@OpenAPIDefinition(
    info = Info(
        title = "User Service API",
        version = "v1",
        description = "API для мобильного клиента: регистрация и вход по email, профиль, колоды, прогресс и коллекция карт.",
        contact = Contact(name = "Backend Team")
    )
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

@Configuration
class OpenApiGroupsConfig {
    @Bean
    fun authApiGroup(): GroupedOpenApi = GroupedOpenApi.builder()
        .group("01-auth")
        .pathsToMatch("/api/v1/auth/**")
        .build()

    @Bean
    fun userApiGroup(): GroupedOpenApi = GroupedOpenApi.builder()
        .group("02-user")
        .pathsToMatch(
            "/api/v1/profile/**",
            "/api/v1/cards/**",
            "/api/v1/progress/**",
            "/api/v1/decks/**"
        )
        .build()

    @Bean
    fun playersApiGroup(): GroupedOpenApi = GroupedOpenApi.builder()
        .group("03-players")
        .pathsToMatch("/api/v1/players/**")
        .build()

    @Bean
    fun internalApiGroup(): GroupedOpenApi = GroupedOpenApi.builder()
        .group("04-internal")
        .pathsToMatch("/api/v1/internal/**")
        .build()

    @Bean
    fun healthApiGroup(): GroupedOpenApi = GroupedOpenApi.builder()
        .group("05-health")
        .pathsToMatch("/api/v1/health/**")
        .build()
}

