package org.gobziii.catalogservice.application.service

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import org.gobziii.catalogservice.config.CatalogProperties
import org.gobziii.catalogservice.presentation.dto.CardResponse
import org.springframework.beans.factory.ObjectProvider
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Service
import java.util.concurrent.TimeUnit

@Service
class CatalogCacheService(
    private val objectMapper: ObjectMapper,
    private val catalogProperties: CatalogProperties,
    private val redisTemplateProvider: ObjectProvider<StringRedisTemplate>
) {
    private val redisTemplate: StringRedisTemplate?
        get() = redisTemplateProvider.ifAvailable

    private val indexKey: String
        get() = "${catalogProperties.cache.keyPrefix}index-keys"

    fun getCard(cardId: String): CardResponse? {
        if (!isEnabled()) return null
        return runCatching {
            val key = cardKey(cardId)
            val raw = redisTemplate?.opsForValue()?.get(key) ?: return null
            objectMapper.readValue(raw, CardResponse::class.java)
        }.getOrNull()
    }

    fun putCard(card: CardResponse) {
        if (!isEnabled()) return
        runCatching {
            val key = cardKey(card.id)
            redisTemplate?.opsForValue()?.set(
                key,
                objectMapper.writeValueAsString(card),
                catalogProperties.cache.ttlSeconds,
                TimeUnit.SECONDS
            )
        }
    }

    fun getCards(cacheKey: String): List<CardResponse>? {
        if (!isEnabled()) return null
        return runCatching {
            val key = listKey(cacheKey)
            val raw = redisTemplate?.opsForValue()?.get(key) ?: return null
            objectMapper.readValue(raw, object : TypeReference<List<CardResponse>>() {})
        }.getOrNull()
    }

    fun putCards(cacheKey: String, cards: List<CardResponse>) {
        if (!isEnabled()) return
        runCatching {
            val key = listKey(cacheKey)
            redisTemplate?.opsForValue()?.set(
                key,
                objectMapper.writeValueAsString(cards),
                catalogProperties.cache.ttlSeconds,
                TimeUnit.SECONDS
            )
            redisTemplate?.opsForSet()?.add(indexKey, key)
        }
    }

    fun evictByCardId(cardId: String) {
        if (!isEnabled()) return
        runCatching {
            redisTemplate?.delete(cardKey(cardId))
            val keys = redisTemplate?.opsForSet()?.members(indexKey).orEmpty()
            if (keys.isNotEmpty()) {
                redisTemplate?.delete(keys)
            }
            redisTemplate?.delete(indexKey)
        }
    }

    private fun cardKey(cardId: String): String = "${catalogProperties.cache.keyPrefix}card:$cardId"
    private fun listKey(cacheKey: String): String = "${catalogProperties.cache.keyPrefix}list:$cacheKey"

    private fun isEnabled(): Boolean = catalogProperties.cache.enabled && redisTemplate != null
}


