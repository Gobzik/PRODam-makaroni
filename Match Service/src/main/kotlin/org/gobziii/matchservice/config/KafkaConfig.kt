package org.gobziii.matchservice.config

import org.apache.kafka.clients.admin.NewTopic
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.kafka.config.TopicBuilder

@Configuration
class KafkaConfig {

    @Bean
    fun matchEventsTopic(): NewTopic {
        return TopicBuilder.name("match-events")
            .partitions(3)
            .replicas(1)
            .build()
    }

    @Bean
    fun matchResultsTopic(): NewTopic {
        return TopicBuilder.name("match-results")
            .partitions(3)
            .replicas(1)
            .build()
    }

    @Bean
    fun matchmakingEventsTopic(): NewTopic {
        return TopicBuilder.name("matchmaking-events")
            .partitions(3)
            .replicas(1)
            .build()
    }
}