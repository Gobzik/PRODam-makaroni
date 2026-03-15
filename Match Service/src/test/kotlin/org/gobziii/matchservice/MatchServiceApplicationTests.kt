package org.gobziii.matchservice

import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.data.redis.connection.RedisConnectionFactory
import org.springframework.data.redis.connection.ReactiveRedisConnectionFactory

@SpringBootTest
@ActiveProfiles("test")
class MatchServiceApplicationTests {

    @MockitoBean
    lateinit var redisConnectionFactory: RedisConnectionFactory

    @MockitoBean
    lateinit var reactiveRedisConnectionFactory: ReactiveRedisConnectionFactory

    @Test
    fun contextLoads() {
    }
}
