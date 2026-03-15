package org.gobziii.matchservice.config

import io.swagger.v3.oas.annotations.OpenAPIDefinition
import io.swagger.v3.oas.annotations.info.Contact
import io.swagger.v3.oas.annotations.info.Info
import io.swagger.v3.oas.annotations.servers.Server
import org.springframework.context.annotation.Configuration

@Configuration
@OpenAPIDefinition(
    info = Info(
        title = "Match Service API",
        version = "v1",
        description = "API матчмейкинга и хода матча: find/get/move/cancel/result.",
        contact = Contact(name = "Backend Team")
    ),
    servers = [
        Server(url = "http://localhost:8080", description = "Local")
    ]
)
class OpenApiConfig

