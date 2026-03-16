package org.gobziii.catalogservice.application.service

import org.gobziii.catalogservice.config.CatalogProperties
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import java.util.*

@Service
class CardPresignedUrlService(
    private val catalogProperties: CatalogProperties
) {
    
    /**
     * Extracts the object key from a full URL or relative path.
     *
     * Examples:
     * - "https://storage.yandexcloud.net/prodam-makaroni/cards/2gis/xxx.png" → "cards/2gis/xxx.png"
     * - "cards/2gis/xxx.png" → "cards/2gis/xxx.png"
     * - null → null
     */
    fun extractObjectKey(artworkUrl: String?): String? {
        if (artworkUrl.isNullOrBlank()) return null
        val url = artworkUrl.trim()
        val storage = catalogProperties.storage

        val prefix = "${storage.publicBaseUrl.trimEnd('/')}/"
        return when {
            url.startsWith(prefix) -> url.removePrefix(prefix)
            url.startsWith("${storage.endpoint.trimEnd('/')}/${storage.bucket}/") -> {
                url.removePrefix("${storage.endpoint.trimEnd('/')}/${storage.bucket}/")
            }
            url.startsWith("${storage.cardsPrefix}/") -> url
            else -> null
        }
    }

    /**
     * Generates a pre-signed GET URL for the given object key using AWS Signature v4.
     *
     * @param objectKey S3 object key (e.g., "cards/2gis/xxx.png")
     * @param expiryMinutes Expiry time in minutes (default: 60)
     * @return Pre-signed URL with AWS Signature v4, or null if generation fails
     */
    fun generatePresignedUrl(objectKey: String?, expiryMinutes: Long? = null): String? {
        if (objectKey.isNullOrBlank()) return null

        val storage = catalogProperties.storage
        if (!storage.enabled || storage.bucket.isBlank() || storage.accessKey.isBlank() || storage.secretKey.isBlank()) {
            return null
        }

        return try {
            val expiry = expiryMinutes ?: storage.presignedExpiryMinutes
            val expirySeconds = (expiry * 60).toInt()
            
            // Current timestamp
            val now = Instant.now()
            val amzDateFull = formatAmzDate(now)
            val amzDateShort = amzDateFull.substring(0, 8)
            
            // Build credential scope
            val credentialScope = "$amzDateShort/${storage.region}/s3/aws4_request"
            
            // Build canonical request (simplified for GET with presigned parameters)
            val host = extractHostFromEndpoint(storage.endpoint)
            val canonicalUri = "/${storage.bucket}/$objectKey"
            
            val canonicalQueryParams = listOf(
                "X-Amz-Algorithm" to "AWS4-HMAC-SHA256",
                "X-Amz-Credential" to "${storage.accessKey}/$credentialScope",
                "X-Amz-Date" to amzDateFull,
                "X-Amz-Expires" to expirySeconds.toString(),
                "X-Amz-SignedHeaders" to "host"
            ).sortedBy { it.first }
                .joinToString("&") { (k, v) -> "$k=${urlEncode(v)}" }
            
            val canonicalRequest = "GET\n$canonicalUri\n$canonicalQueryParams\nhost:$host\n\nhost\nUNSIGNED-PAYLOAD"
            
            // Create string to sign
            val stringToSign = "AWS4-HMAC-SHA256\n$amzDateFull\n$credentialScope\n${sha256Hex(canonicalRequest)}"
            
            // Calculate signature
            val signature = calculateSignature(storage.secretKey, amzDateShort, storage.region, stringToSign)
            
            // Build presigned URL
            val presignedUrl = "${storage.endpoint}$canonicalUri?$canonicalQueryParams&X-Amz-Signature=${urlEncode(signature)}"
            presignedUrl
        } catch (e: Exception) {
            log.warn("Failed to generate presigned URL for key '{}': {}", objectKey, e.message, e)
            null
        }
    }

    /**
     * Converts a public URL to a pre-signed URL if storage is enabled.
     *
     * @param artworkUrl Public URL or object key
     * @return Pre-signed URL if storage is enabled and URL is not null, otherwise returns the original URL
     */
    fun toPresignedUrlIfEnabled(artworkUrl: String?): String? {
        if (!catalogProperties.storage.enabled || artworkUrl.isNullOrBlank()) return artworkUrl

        val objectKey = extractObjectKey(artworkUrl) ?: return artworkUrl
        return generatePresignedUrl(objectKey) ?: artworkUrl
    }

    private fun formatAmzDate(instant: Instant): String {
        val formatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")
            .withZone(ZoneId.of("UTC"))
        return formatter.format(instant)
    }

    private fun extractHostFromEndpoint(endpoint: String): String {
        val uri = java.net.URI(endpoint)
        val port = if (uri.port != -1) ":${uri.port}" else ""
        return "${uri.host}$port"
    }

    private fun urlEncode(value: String): String {
        return URLEncoder.encode(value, StandardCharsets.UTF_8.name())
            .replace("+", "%20")
            .replace("*", "%2A")
            .replace("%7E", "~")
    }

    private fun sha256Hex(input: String): String {
        val bytes = input.toByteArray(StandardCharsets.UTF_8)
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(bytes)
        return hash.joinToString("") { "%02x".format(it) }
    }

    private fun calculateSignature(secretKey: String, dateStamp: String, region: String, stringToSign: String): String {
        val kDate = hmacSha256("AWS4$secretKey".toByteArray(StandardCharsets.UTF_8), dateStamp)
        val kRegion = hmacSha256(kDate, region)
        val kService = hmacSha256(kRegion, "s3")
        val kSigning = hmacSha256(kService, "aws4_request")
        val signature = hmacSha256(kSigning, stringToSign)
        return signature.joinToString("") { "%02x".format(it) }
    }

    private fun hmacSha256(key: ByteArray, data: String): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, 0, key.size, "HmacSHA256"))
        return mac.doFinal(data.toByteArray(StandardCharsets.UTF_8))
    }

    companion object {
        private val log = LoggerFactory.getLogger(CardPresignedUrlService::class.java)
    }
}



