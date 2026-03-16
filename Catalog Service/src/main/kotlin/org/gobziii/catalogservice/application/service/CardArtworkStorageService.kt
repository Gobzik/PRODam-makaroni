package org.gobziii.catalogservice.application.service

import org.gobziii.catalogservice.config.CatalogProperties
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.ObjectProvider
import org.springframework.stereotype.Service
import org.springframework.web.multipart.MultipartFile
import software.amazon.awssdk.core.sync.RequestBody
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest
import software.amazon.awssdk.services.s3.model.PutObjectRequest
import java.util.Locale
import java.util.UUID

@Service
class CardArtworkStorageService(
    private val catalogProperties: CatalogProperties,
    private val s3ClientProvider: ObjectProvider<S3Client>
) {
    fun upload(cardId: String, file: MultipartFile): UploadedArtwork {
        val storage = catalogProperties.storage
        ensureStorageEnabled(storage)

        if (file.isEmpty) {
            throw IllegalArgumentException("Artwork file is empty")
        }
        if (file.size > storage.maxFileSizeBytes) {
            throw IllegalArgumentException("Artwork file is too large. Max allowed: ${storage.maxFileSizeBytes} bytes")
        }

        val contentType = file.contentType?.lowercase(Locale.ROOT)
            ?: throw IllegalArgumentException("Artwork content type is required")
        if (contentType !in storage.allowedContentTypes.map { it.lowercase(Locale.ROOT) }) {
            throw IllegalArgumentException("Unsupported artwork content type: $contentType")
        }

        val extension = resolveExtension(file.originalFilename, contentType)
        val objectKey = buildObjectKey(storage.cardsPrefix, cardId, extension)
        val request = PutObjectRequest.builder()
            .bucket(storage.bucket)
            .key(objectKey)
            .contentType(contentType)
            .build()

        val bytes = file.bytes
        s3Client().putObject(request, RequestBody.fromBytes(bytes))
        return UploadedArtwork(
            objectKey = objectKey,
            publicUrl = storage.toPublicUrl(objectKey)
        )
    }

    fun delete(objectKey: String?) {
        val key = objectKey?.trim().orEmpty()
        if (key.isBlank()) return

        val storage = catalogProperties.storage
        if (!storage.enabled || storage.bucket.isBlank()) return

        runCatching {
            s3Client().deleteObject(
                DeleteObjectRequest.builder()
                    .bucket(storage.bucket)
                    .key(key)
                    .build()
            )
        }.onFailure {
            log.warn("Failed to delete artwork object '{}' from bucket '{}': {}", key, storage.bucket, it.message)
        }
    }

    private fun s3Client(): S3Client = s3ClientProvider.ifAvailable
        ?: throw IllegalStateException("S3 client is not configured")

    private fun ensureStorageEnabled(storage: CatalogProperties.Storage) {
        if (!storage.enabled) {
            throw IllegalStateException("Catalog storage is disabled")
        }
    }

    private fun buildObjectKey(prefix: String, cardId: String, extension: String): String {
        val safePrefix = prefix.trim('/').ifBlank { "cards" }
        val safeCardId = cardId.trim().replace(" ", "_")
        return "$safePrefix/$safeCardId/${UUID.randomUUID()}.$extension"
    }

    private fun resolveExtension(originalFilename: String?, contentType: String): String {
        val extensionFromName = originalFilename
            ?.substringAfterLast('.', "")
            ?.trim()
            ?.lowercase(Locale.ROOT)
            ?.takeIf { it.matches(Regex("^[a-z0-9]{2,8}$")) }

        if (!extensionFromName.isNullOrBlank()) {
            return extensionFromName
        }

        return when (contentType) {
            "image/png" -> "png"
            "image/jpeg" -> "jpg"
            "image/webp" -> "webp"
            else -> "bin"
        }
    }

    data class UploadedArtwork(
        val objectKey: String,
        val publicUrl: String
    )

    companion object {
        private val log = LoggerFactory.getLogger(CardArtworkStorageService::class.java)
    }
}

