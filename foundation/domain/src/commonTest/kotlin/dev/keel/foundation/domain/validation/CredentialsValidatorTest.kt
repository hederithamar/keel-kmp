package dev.keel.foundation.domain.validation

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CredentialsValidatorTest {
    @Test
    fun acceptsValidEmail() = assertTrue(CredentialsValidator.isValidEmail("ana@keel.dev"))

    @Test
    fun rejectsInvalidEmail() {
        assertFalse(CredentialsValidator.isValidEmail("ana@"))
        assertFalse(CredentialsValidator.isValidEmail("ana.keel.dev"))
    }

    @Test
    fun passwordNeedsMinimumLength() {
        assertFalse(CredentialsValidator.isValidPassword("123"))
        assertTrue(CredentialsValidator.isValidPassword("123456"))
    }
}
