package org.gobziii.catalogservice.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "catalog")
data class CatalogProperties(
    val cache: Cache = Cache(),
    val storage: Storage = Storage()
) {
    data class Cache(
        val enabled: Boolean = true,
        val ttlSeconds: Long = 180,
        val keyPrefix: String = "catalog:cards:"
    )

    data class Storage(
        val enabled: Boolean = false,
        val endpoint: String = "https://storage.yandexcloud.net",
        val region: String = "ru-central1",
        val bucket: String = "",
        val accessKey: String = "",
        val secretKey: String = "",
        val publicBaseUrl: String = "",
        val cardsPrefix: String = "cards",
        val maxFileSizeBytes: Long = 5L * 1024L * 1024L,
        val allowedContentTypes: List<String> = listOf("image/png", "image/jpeg", "image/webp"),
        val presignedExpiryMinutes: Long = 60L
    ) {
        fun toPublicUrl(objectKey: String): String {
            val cleanKey = objectKey.trimStart('/')
            val base = if (publicBaseUrl.isNotBlank()) {
                publicBaseUrl.trimEnd('/')
            } else {
                "${endpoint.trimEnd('/')}/${bucket.trim()}"
            }
            return "$base/$cleanKey"
        }
    }
}
