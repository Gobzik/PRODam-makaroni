package org.gobziii.matchservice

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication
import org.springframework.scheduling.annotation.EnableScheduling

@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
class MatchServiceApplication

fun main(args: Array<String>) {
    runApplication<MatchServiceApplication>(*args)
}
