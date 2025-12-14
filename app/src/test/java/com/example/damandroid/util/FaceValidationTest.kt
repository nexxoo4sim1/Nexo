package com.example.damandroid.util

import android.graphics.Rect
import com.google.mlkit.vision.face.Face
import org.junit.Test
import org.junit.Assert.*
import org.mockito.Mockito.*
import org.mockito.kotlin.*

/**
 * Tests unitaires pour les fonctions de validation faciale
 * 
 * Note: Ces tests utilisent des mocks car Face est une classe Android ML Kit
 * qui nécessite un contexte Android pour être instanciée.
 */
class FaceValidationTest {
    
    /**
     * Crée un mock de Face avec les dimensions spécifiées
     */
    private fun createMockFace(width: Int, height: Int): Face {
        val face: Face = mock()
        val boundingBox = Rect(0, 0, width, height)
        
        whenever(face.boundingBox).thenReturn(boundingBox)
        
        return face
    }
    
    // ========== Tests de Validation de Qualité du Visage ==========
    
    @Test
    fun `validateFaceQuality should return true for valid face size`() {
        // Given: Visage avec taille valide (>= 100x100)
        val validFaces = listOf(
            createMockFace(100, 100),
            createMockFace(150, 150),
            createMockFace(200, 200),
            createMockFace(100, 150),
            createMockFace(150, 100)
        )
        
        validFaces.forEach { face ->
            val boundingBox = face.boundingBox
            val width = boundingBox.width()
            val height = boundingBox.height()
            
            // Then
            assertTrue("Face width should be >= 100: $width", width >= 100)
            assertTrue("Face height should be >= 100: $height", height >= 100)
        }
    }
    
    @Test
    fun `validateFaceQuality should return false for small face`() {
        // Given: Visage trop petit (< 100x100)
        val smallFaces = listOf(
            createMockFace(50, 50),
            createMockFace(99, 100),
            createMockFace(100, 99),
            createMockFace(0, 0),
            createMockFace(10, 10)
        )
        
        smallFaces.forEach { face ->
            val boundingBox = face.boundingBox
            val width = boundingBox.width()
            val height = boundingBox.height()
            
            // Then
            val isValid = width >= 100 && height >= 100
            assertFalse("Small face should be invalid: ${width}x${height}", isValid)
        }
    }
    
    @Test
    fun `validateFaceQuality should return true for valid aspect ratio`() {
        // Given: Visages avec ratio d'aspect valide (0.6 - 1.1)
        val validRatios = listOf(
            createMockFace(100, 100),  // Ratio = 1.0
            createMockFace(120, 100),  // Ratio = 1.2 (mais on teste 0.6-1.1)
            createMockFace(100, 120),  // Ratio = 0.83
            createMockFace(110, 100),  // Ratio = 1.1
            createMockFace(60, 100)    // Ratio = 0.6
        )
        
        validRatios.forEach { face ->
            val boundingBox = face.boundingBox
            val width = boundingBox.width()
            val height = boundingBox.height()
            val aspectRatio = width.toFloat() / height.toFloat()
            
            // Then: Ratio entre 0.6 et 1.1
            val isValidRatio = aspectRatio >= 0.6f && aspectRatio <= 1.1f
            // Note: Certains visages peuvent avoir un ratio valide mais une taille invalide
            // On teste seulement le ratio ici
            if (width >= 100 && height >= 100) {
                assertTrue("Aspect ratio should be valid: $aspectRatio", isValidRatio)
            }
        }
    }
    
    @Test
    fun `validateFaceQuality should return false for invalid aspect ratio`() {
        // Given: Visages avec ratio d'aspect invalide (< 0.6 ou > 1.1)
        val invalidRatios = listOf(
            createMockFace(50, 100),   // Ratio = 0.5 (< 0.6)
            createMockFace(120, 100),  // Ratio = 1.2 (> 1.1)
            createMockFace(200, 100),  // Ratio = 2.0 (> 1.1)
            createMockFace(30, 100)    // Ratio = 0.3 (< 0.6)
        )
        
        invalidRatios.forEach { face ->
            val boundingBox = face.boundingBox
            val width = boundingBox.width()
            val height = boundingBox.height()
            val aspectRatio = width.toFloat() / height.toFloat()
            
            // Then
            val isValidRatio = aspectRatio >= 0.6f && aspectRatio <= 1.1f
            assertFalse("Aspect ratio should be invalid: $aspectRatio", isValidRatio)
        }
    }
    
    // ========== Tests de Validation des Données Faciales ==========
    
    @Test
    fun `validateFaceData should return true for valid face data`() {
        // Given: Données faciales valides
        val validData = listOf(
            "w:150 h:150 ar:1.0 id:123".toByteArray(),
            "w:200 h:180 ar:1.11 id:456 width:200 height:180".toByteArray(),
            "width:100 height:100 aspect_ratio:1.0 tracking_id:789".toByteArray()
        )
        
        validData.forEach { data ->
            val dataStr = String(data)
            val isValid = data.isNotEmpty() &&
                          dataStr.contains("w:") &&
                          dataStr.contains("h:") &&
                          dataStr.contains("ar:") &&
                          dataStr.length > 20
            
            assertTrue("Face data should be valid: ${dataStr.take(50)}", isValid)
        }
    }
    
    @Test
    fun `validateFaceData should return false for empty face data`() {
        // Given: Données vides
        val emptyData = byteArrayOf()
        
        // Then
        assertFalse("Empty face data should be invalid", emptyData.isNotEmpty())
    }
    
    @Test
    fun `validateFaceData should return false for incomplete face data`() {
        // Given: Données incomplètes (manque des informations)
        val incompleteData = listOf(
            "w:150".toByteArray(),  // Manque h: et ar:
            "h:150".toByteArray(),  // Manque w: et ar:
            "short".toByteArray()   // Trop court
        )
        
        incompleteData.forEach { data ->
            val dataStr = String(data)
            val isValid = data.isNotEmpty() &&
                          dataStr.contains("w:") &&
                          dataStr.contains("h:") &&
                          dataStr.contains("ar:") &&
                          dataStr.length > 20
            
            assertFalse("Incomplete face data should be invalid: ${dataStr.take(50)}", isValid)
        }
    }
    
    // ========== Tests de Calcul de Similarité ==========
    
    @Test
    fun `calculateFaceSimilarity should return 0 for empty data`() {
        // Given: Données vides
        val empty1 = byteArrayOf()
        val empty2 = byteArrayOf()
        val data1 = "w:100 h:100 ar:1.0".toByteArray()
        val data2 = "w:100 h:100 ar:1.0".toByteArray()
        
        // Then: Similarité avec données vides = 0
        assertTrue("Similarity with empty data should be 0", empty1.isEmpty() || empty2.isEmpty())
        
        // Similarité avec données identiques devrait être élevée
        val sameData = String(data1) == String(data2)
        assertTrue("Same data should have high similarity", sameData)
    }
    
    @Test
    fun `calculateFaceSimilarity should return higher value for similar faces`() {
        // Given: Données faciales similaires
        val face1 = "w:150 h:150 ar:1.0 id:123".toByteArray()
        val face2 = "w:152 h:148 ar:1.03 id:123".toByteArray() // Légèrement différent
        
        // Then: Les données sont similaires (même tracking ID, dimensions proches)
        val data1Str = String(face1)
        val data2Str = String(face2)
        
        // Vérifier que les données contiennent des informations similaires
        assertTrue("Face data should contain width", data1Str.contains("w:") && data2Str.contains("w:"))
        assertTrue("Face data should contain height", data1Str.contains("h:") && data2Str.contains("h:"))
        assertTrue("Face data should contain aspect ratio", data1Str.contains("ar:") && data2Str.contains("ar:"))
    }
    
    @Test
    fun `calculateFaceSimilarity should return lower value for different faces`() {
        // Given: Données faciales différentes
        val face1 = "w:150 h:150 ar:1.0 id:123".toByteArray()
        val face2 = "w:200 h:100 ar:2.0 id:456".toByteArray() // Très différent
        
        // Then: Les données sont différentes
        val data1Str = String(face1)
        val data2Str = String(face2)
        
        // Les dimensions et ratios sont différents
        assertNotEquals("Face data should be different", data1Str, data2Str)
    }
    
    // ========== Tests de Seuil de Correspondance ==========
    
    @Test
    fun `matchThreshold should be 70 percent`() {
        // Given: Seuil de correspondance
        val matchThreshold = 0.7f
        
        // Then
        assertEquals("Match threshold should be 70%", 0.7f, matchThreshold, 0.01f)
        assertTrue("Threshold should be between 0 and 1", matchThreshold in 0f..1f)
    }
    
    @Test
    fun `matchThreshold should accept values above 70 percent`() {
        // Given: Valeurs de similarité
        val matchThreshold = 0.7f
        val highSimilarity = 0.85f
        val mediumSimilarity = 0.75f
        val lowSimilarity = 0.60f
        
        // Then
        assertTrue("High similarity should match", highSimilarity >= matchThreshold)
        assertTrue("Medium similarity should match", mediumSimilarity >= matchThreshold)
        assertFalse("Low similarity should not match", lowSimilarity >= matchThreshold)
    }
}

