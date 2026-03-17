package org.gobziii.shopservice

import org.gobziii.shopservice.config.ShopProperties
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.runApplication

@SpringBootApplication
@EnableConfigurationProperties(ShopProperties::class)
class ShopServiceApplication

fun main(args: Array<String>) {
    runApplication<ShopServiceApplication>(*args)
}
