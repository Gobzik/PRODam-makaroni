package org.gobziii.eventsservice

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@SpringBootApplication
@ConfigurationPropertiesScan
class EventsServiceApplication

fun main(args: Array<String>) {
    runApplication<EventsServiceApplication>(*args)
}
