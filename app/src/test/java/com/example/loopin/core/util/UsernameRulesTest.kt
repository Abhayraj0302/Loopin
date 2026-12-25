package com.example.loopin.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UsernameRulesTest {

    @Test
    fun acceptsLettersNumbersDotsAndUnderscores() {
        assertTrue(UsernameRules.isValid("abc"))
        assertTrue(UsernameRules.isValid("john.doe_99"))
        assertTrue(UsernameRules.isValid("9lives"))
        assertTrue(UsernameRules.isValid("a".repeat(20)))
    }

    @Test
    fun ignoresCaseAndSurroundingSpaces() {
        assertTrue(UsernameRules.isValid("  JohnDoe "))
        assertEquals("johndoe", UsernameRules.normalize("  JohnDoe "))
    }

    @Test
    fun rejectsBadLengthsAndCharacters() {
        assertFalse(UsernameRules.isValid(""))
        assertFalse(UsernameRules.isValid("ab"))
        assertFalse(UsernameRules.isValid("a".repeat(21)))
        assertFalse(UsernameRules.isValid(".abc"))
        assertFalse(UsernameRules.isValid("_abc"))
        assertFalse(UsernameRules.isValid("john doe"))
        assertFalse(UsernameRules.isValid("john/doe"))
        assertFalse(UsernameRules.isValid("@john"))
    }
}
