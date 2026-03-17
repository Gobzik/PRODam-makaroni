package org.gobziii.matchservice

import org.gobziii.matchservice.application.service.MatchDeckResolverService
import org.gobziii.matchservice.application.service.ResolvedMatchmakingContext
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@SpringBootTest
@ActiveProfiles("test")
class MatchControllerIntegrationTest {

    @Autowired
    lateinit var matchDeckResolverService: MatchDeckResolverService

    @Test
    fun `matchmaking context can be created`() {
        val context = ResolvedMatchmakingContext(
            deckId = "deck-1",
            deckCards = listOf("card-1", "card-2", "card-3", "card-4", "card-5"),
            mmr = 1234
        )
        assertNotNull(context)
        assertEquals("deck-1", context.deckId)
        assertEquals(5, context.deckCards.size)
    }

    @Test
    fun `match mmr is correctly set`() {
        val context = ResolvedMatchmakingContext(
            deckId = "deck-2",
            deckCards = listOf("card-a", "card-b", "card-c"),
            mmr = 1500
        )
        assertEquals(1500, context.mmr)
    }
}



