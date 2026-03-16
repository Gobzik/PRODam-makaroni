package org.gobziii.shopservice.config

import io.swagger.v3.oas.annotations.OpenAPIDefinition
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType
import io.swagger.v3.oas.annotations.info.Contact
import io.swagger.v3.oas.annotations.info.Info
import io.swagger.v3.oas.annotations.security.SecurityScheme
import org.springframework.context.annotation.Configuration

@Configuration
@OpenAPIDefinition(
    info = Info(
        title = "Shop Service API",
        version = "v1",
        description = """
            Магазин и экосистемные задания для Triple Triad.

            Публично доступна витрина `GET /api/v1/shop/storefront`.
            Пользовательские операции покупки и работы с заданиями требуют Bearer JWT.
            Админские операции требуют заголовок `X-Internal-Token`.
        """,
        contact = Contact(name = "Backend Team")
    )
)
@SecurityScheme(
    name = "bearerAuth",
    type = SecuritySchemeType.HTTP,
    scheme = "bearer",
    bearerFormat = "JWT",
    `in` = SecuritySchemeIn.HEADER,
    description = "Передайте access token в формате: Bearer <jwt>"
)
class OpenApiConfig

