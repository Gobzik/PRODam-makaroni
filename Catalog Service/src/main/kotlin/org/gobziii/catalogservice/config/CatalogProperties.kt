package org.gobziii.catalogservice.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "catalog")
data class CatalogProperties(
    val cache: Cache = Cache()
) {
    data class Cache(
        val enabled: Boolean = true,
        val ttlSeconds: Long = 180,
        val keyPrefix: String = "catalog:cards:"
    )
}
