package org.gobziii.catalogservice.config

import io.swagger.v3.oas.annotations.OpenAPIDefinition
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType
import io.swagger.v3.oas.annotations.info.Contact
import io.swagger.v3.oas.annotations.info.Info
import io.swagger.v3.oas.annotations.security.SecurityScheme
import io.swagger.v3.oas.annotations.servers.Server
import org.springframework.context.annotation.Configuration

@Configuration
@OpenAPIDefinition(
    info = Info(
        title = "Catalog Service API",
        version = "v1",
        description = """
            Справочник карт игры **Triple Triad**.

            Карта описывается 8 полями: `id`, `name`, `rarity`, четыре стороны силы и `artworkUrl`.

            Публичные методы доступны без авторизации.
            Admin-методы требуют заголовок `X-Internal-Token`.
        """,
        contact = Contact(name = "Backend Team")
    ),
    servers = [
        Server(url = "http://localhost:8083", description = "Local")
    ]
)
@SecurityScheme(
    name = "internalToken",
    type = SecuritySchemeType.APIKEY,
    `in` = SecuritySchemeIn.HEADER,
    paramName = "X-Internal-Token",
    description = "Внутренний токен для admin-методов (POST /admin/cards, PATCH /admin/cards/{id})"
)
class OpenApiConfig

