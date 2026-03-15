package org.gobziii.serservice.application

import org.gobziii.serservice.application.service.normalizePhone
import org.gobziii.serservice.domain.exception.ValidationException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class PhoneNormalizerTest {

    @Test
    fun `normalizes phone by adding plus`() {
        assertEquals("+79991234567", normalizePhone("79991234567"))
    }

    @Test
    fun `throws on invalid phone`() {
        assertThrows<ValidationException> { normalizePhone("123") }
    }
}

