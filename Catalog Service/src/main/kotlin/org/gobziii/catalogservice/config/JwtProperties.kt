package org.gobziii.catalogservice.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "catalog.jwt")
data class JwtProperties(
    val secret: String = "replace-this-with-at-least-32-characters-secret"
)

