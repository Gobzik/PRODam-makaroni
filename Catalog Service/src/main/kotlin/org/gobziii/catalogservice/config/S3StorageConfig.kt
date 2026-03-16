package org.gobziii.catalogservice.config

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.S3Configuration
import java.net.URI

@Configuration
class S3StorageConfig {
    @Bean
    @ConditionalOnProperty(prefix = "catalog.storage", name = ["enabled"], havingValue = "true")
    fun s3Client(catalogProperties: CatalogProperties): S3Client {
        val storage = catalogProperties.storage
        require(storage.bucket.isNotBlank()) { "catalog.storage.bucket must not be blank when storage is enabled" }
        require(storage.accessKey.isNotBlank()) { "catalog.storage.access-key must not be blank when storage is enabled" }
        require(storage.secretKey.isNotBlank()) { "catalog.storage.secret-key must not be blank when storage is enabled" }

        return S3Client.builder()
            .endpointOverride(URI.create(storage.endpoint))
            .region(Region.of(storage.region))
            .credentialsProvider(
                StaticCredentialsProvider.create(
                    AwsBasicCredentials.create(storage.accessKey, storage.secretKey)
                )
            )
            .serviceConfiguration(
                S3Configuration.builder()
                    .pathStyleAccessEnabled(true)
                    .build()
            )
            .build()
    }
}

