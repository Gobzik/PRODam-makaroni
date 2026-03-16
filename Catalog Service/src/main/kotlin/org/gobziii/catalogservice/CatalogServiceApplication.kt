package org.gobziii.catalogservice

import org.gobziii.catalogservice.config.CatalogProperties
import org.gobziii.catalogservice.config.JwtProperties
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.runApplication

@SpringBootApplication
@EnableConfigurationProperties(CatalogProperties::class, JwtProperties::class)
class CatalogServiceApplication

fun main(args: Array<String>) {
    runApplication<CatalogServiceApplication>(*args)
}
