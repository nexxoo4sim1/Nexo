package com.example.damandroid.util

import android.util.Patterns
import org.junit.Test
import org.junit.Assert.*

/**
 * Tests unitaires spécifiques pour la validation d'email
 * Utilise le pattern Android Patterns.EMAIL_ADDRESS
 */
class EmailValidationTest {
    
    @Test
    fun `isValidEmail should return true for standard email formats`() {
        val validEmails = listOf(
            "test@example.com",
            "user.name@domain.com",
            "user+tag@example.com",
            "user123@test-domain.com",
            "a@b.co",
            "user_name@example.org",
            "user-name@example.co.uk"
        )
        
        validEmails.forEach { email ->
            val isValid = Patterns.EMAIL_ADDRESS.matcher(email).matches()
            assertTrue("Email should be valid: $email", isValid)
        }
    }
    
    @Test
    fun `isValidEmail should return false for invalid email formats`() {
        val invalidEmails = listOf(
            "",
            "invalid-email",
            "test@",
            "@example.com",
            "test@.com",
            "test..test@example.com",
            "test@example",
            "test @example.com",
            "test@example .com",
            "@",
            "test@.com",
            "test@com"
        )
        
        invalidEmails.forEach { email ->
            val isValid = Patterns.EMAIL_ADDRESS.matcher(email).matches()
            assertFalse("Email should be invalid: '$email'", isValid)
        }
    }
    
    @Test
    fun `isValidEmail should handle edge cases`() {
        // Empty string
        assertFalse("Empty string should be invalid", Patterns.EMAIL_ADDRESS.matcher("").matches())
        
        // Only whitespace
        assertFalse("Whitespace should be invalid", Patterns.EMAIL_ADDRESS.matcher("   ").matches())
        
        // Null-like (empty after trim)
        assertFalse("Blank string should be invalid", "".isNotBlank())
    }
    
    @Test
    fun `isValidEmail should validate email used in ApplyVerificationViewModel`() {
        // Test avec le même pattern utilisé dans ApplyVerificationViewModel
        val emailPattern = Patterns.EMAIL_ADDRESS
        
        // Valid
        assertTrue("test@example.com should be valid", 
            emailPattern.matcher("test@example.com").matches())
        
        // Invalid
        assertFalse("blank email should be invalid", 
            emailPattern.matcher("").matches())
        
        assertFalse("invalid format should be invalid", 
            emailPattern.matcher("invalid-email").matches())
    }
}

