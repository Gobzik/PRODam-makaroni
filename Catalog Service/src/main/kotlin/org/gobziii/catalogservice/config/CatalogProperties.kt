package org.gobziii.catalogservice.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "catalog")
data class CatalogProperties(
    val admin: Admin = Admin(),
    val cache: Cache = Cache()
) {
    data class Admin(
        val internalToken: String = "catalog-internal-token"
    )

    data class Cache(
        val enabled: Boolean = true,
        val ttlSeconds: Long = 180,
        val keyPrefix: String = "catalog:cards:"
    )
}

