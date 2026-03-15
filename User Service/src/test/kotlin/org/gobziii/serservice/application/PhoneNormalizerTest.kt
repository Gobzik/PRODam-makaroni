package org.gobziii.serservice.application

import org.gobziii.serservice.application.service.normalizeEmail
import org.gobziii.serservice.domain.exception.ValidationException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class EmailNormalizerTest {

    @Test
    fun `normalizes email to lowercase and trims spaces`() {
        assertEquals("makar@example.com", normalizeEmail("  Makar@Example.COM "))
    }

    @Test
    fun `throws on invalid email`() {
        assertThrows<ValidationException> { normalizeEmail("not-an-email") }
    }
}

