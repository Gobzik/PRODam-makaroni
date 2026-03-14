package org.gobziii.matchservice

import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.data.redis.connection.RedisConnectionFactory

@SpringBootTest
class MatchServiceApplicationTests {

    @MockitoBean
    lateinit var redisConnectionFactory: RedisConnectionFactory

    @Test
    fun contextLoads() {
    }
}
