package com.example.damandroid.domain.usecase

import com.example.damandroid.domain.model.VerificationFormOptions
import com.example.damandroid.domain.repository.VerificationRepository
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.*

/**
 * Tests unitaires pour GetVerificationFormOptions Use Case
 */
class GetVerificationFormOptionsTest {
    
    @Mock
    private lateinit var mockRepository: VerificationRepository
    
    private lateinit var useCase: GetVerificationFormOptions
    
    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        useCase = GetVerificationFormOptions(mockRepository)
    }
    
    @Test
    fun `invoke should return form options from repository`() = runTest {
        // Given
        val expectedOptions = VerificationFormOptions(
            userTypes = listOf("Coach", "Trainer", "Club Owner"),
            countries = listOf("France", "Morocco", "USA")
        )
        whenever(mockRepository.getFormOptions()).thenReturn(expectedOptions)
        
        // When
        val result = useCase()
        
        // Then
        assertEquals("Form options should match", expectedOptions, result)
        assertEquals("User types should match", expectedOptions.userTypes, result.userTypes)
        assertEquals("Countries should match", expectedOptions.countries, result.countries)
        verify(mockRepository, times(1)).getFormOptions()
    }
    
    @Test
    fun `invoke should call repository exactly once`() = runTest {
        // Given
        val expectedOptions = VerificationFormOptions(
            userTypes = listOf("Coach"),
            countries = listOf("France")
        )
        whenever(mockRepository.getFormOptions()).thenReturn(expectedOptions)
        
        // When
        useCase()
        
        // Then
        verify(mockRepository, times(1)).getFormOptions()
        verifyNoMoreInteractions(mockRepository)
    }
    
    @Test
    fun `invoke should return empty lists when repository returns empty options`() = runTest {
        // Given
        val emptyOptions = VerificationFormOptions(
            userTypes = emptyList(),
            countries = emptyList()
        )
        whenever(mockRepository.getFormOptions()).thenReturn(emptyOptions)
        
        // When
        val result = useCase()
        
        // Then
        assertTrue("User types should be empty", result.userTypes.isEmpty())
        assertTrue("Countries should be empty", result.countries.isEmpty())
    }
    
    @Test
    fun `invoke should propagate exception from repository`() = runTest {
        // Given
        val exception = Exception("Network error")
        whenever(mockRepository.getFormOptions()).thenThrow(exception)
        
        // When & Then
        try {
            useCase()
            fail("Should throw exception")
        } catch (e: Exception) {
            assertEquals("Exception should be propagated", exception, e)
        }
    }
}

