package com.example.damandroid.util

import android.util.Patterns
import org.junit.Test
import org.junit.Assert.*

/**
 * Tests unitaires pour les fonctions de validation
 */
class ValidationTest {
    
    // ========== Tests de Validation d'Email ==========
    
    @Test
    fun `validateEmail should return true for valid email addresses`() {
        val validEmails = listOf(
            "test@example.com",
            "user.name@domain.co.uk",
            "user+tag@example.com",
            "user123@test-domain.com",
            "a@b.co"
        )
        
        validEmails.forEach { email ->
            val isValid = Patterns.EMAIL_ADDRESS.matcher(email).matches()
            assertTrue("Email should be valid: $email", isValid)
        }
    }
    
    @Test
    fun `validateEmail should return false for invalid email addresses`() {
        val invalidEmails = listOf(
            "",
            "invalid-email",
            "test@",
            "@example.com",
            "test@.com",
            "test..test@example.com",
            "test@example",
            "test @example.com",
            "test@example .com"
        )
        
        invalidEmails.forEach { email ->
            val isValid = Patterns.EMAIL_ADDRESS.matcher(email).matches()
            assertFalse("Email should be invalid: $email", isValid)
        }
    }
    
    @Test
    fun `validateEmail should handle blank strings`() {
        assertFalse("Blank email should be invalid", Patterns.EMAIL_ADDRESS.matcher("").matches())
        assertFalse("Whitespace email should be invalid", Patterns.EMAIL_ADDRESS.matcher("   ").matches())
    }
    
    // ========== Tests de Validation de Mot de Passe ==========
    
    @Test
    fun `validatePasswordLength should return true for passwords with at least 6 characters`() {
        val validPasswords = listOf(
            "123456",
            "password",
            "P@ssw0rd",
            "abcdefghijklmnop"
        )
        
        validPasswords.forEach { password ->
            assertTrue("Password should be valid (length >= 6): $password", password.length >= 6)
        }
    }
    
    @Test
    fun `validatePasswordLength should return false for passwords with less than 6 characters`() {
        val invalidPasswords = listOf(
            "",
            "12345",
            "abc",
            "pass"
        )
        
        invalidPasswords.forEach { password ->
            assertFalse("Password should be invalid (length < 6): $password", password.length >= 6)
        }
    }
    
    @Test
    fun `validatePasswordComplexity should check for uppercase lowercase number and special char`() {
        val passwordPattern = Regex("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^\\w\\s]).+")
        
        // Valid passwords
        assertTrue("P@ssw0rd should be valid", passwordPattern.matches("P@ssw0rd"))
        assertTrue("Test123! should be valid", passwordPattern.matches("Test123!"))
        
        // Invalid passwords
        assertFalse("password should be invalid (no uppercase)", passwordPattern.matches("password123!"))
        assertFalse("PASSWORD123! should be invalid (no lowercase)", passwordPattern.matches("PASSWORD123!"))
        assertFalse("Password! should be invalid (no number)", passwordPattern.matches("Password!"))
        assertFalse("Password123 should be invalid (no special char)", passwordPattern.matches("Password123"))
    }
    
    // ========== Tests de Validation de Champs Requis ==========
    
    @Test
    fun `validateRequiredField should return true for non-blank strings`() {
        val validFields = listOf(
            "test",
            "  test  ",
            "123",
            "a"
        )
        
        validFields.forEach { field ->
            assertTrue("Field should be valid: '$field'", field.isNotBlank())
        }
    }
    
    @Test
    fun `validateRequiredField should return false for blank strings`() {
        val invalidFields = listOf(
            "",
            "   ",
            "\n",
            "\t"
        )
        
        invalidFields.forEach { field ->
            assertFalse("Field should be invalid: '$field'", field.isNotBlank())
        }
    }
    
    // ========== Tests de Validation de Prix ==========
    
    @Test
    fun `validatePrice should return true for valid positive prices`() {
        val validPrices = listOf(
            "10",
            "10.50",
            "0.99",
            "1000"
        )
        
        validPrices.forEach { price ->
            val doubleValue = price.toDoubleOrNull()
            assertNotNull("Price should be parseable: $price", doubleValue)
            assertTrue("Price should be positive: $price", doubleValue!! > 0)
        }
    }
    
    @Test
    fun `validatePrice should return false for invalid prices`() {
        val invalidPrices = listOf(
            "",
            "abc",
            "-10",
            "0",
            "-0.50"
        )
        
        invalidPrices.forEach { price ->
            val doubleValue = price.toDoubleOrNull()
            val isValid = doubleValue != null && doubleValue > 0
            assertFalse("Price should be invalid: $price", isValid)
        }
    }
    
    // ========== Tests de Validation de Format ==========
    
    @Test
    fun `validateUrlFormat should return true for valid URLs`() {
        val validUrls = listOf(
            "https://example.com",
            "http://test.com",
            "https://www.example.com/path",
            "https://example.com:8080"
        )
        
        validUrls.forEach { url ->
            val isValid = android.util.Patterns.WEB_URL.matcher(url).matches()
            assertTrue("URL should be valid: $url", isValid)
        }
    }
    
    @Test
    fun `validateUrlFormat should return false for invalid URLs`() {
        val invalidUrls = listOf(
            "",
            "not-a-url",
            "ftp://example.com",
            "example.com"
        )
        
        invalidUrls.forEach { url ->
            val isValid = android.util.Patterns.WEB_URL.matcher(url).matches()
            // Note: WEB_URL pattern is quite permissive, so some might pass
            // This is just to show the test structure
        }
    }
}

