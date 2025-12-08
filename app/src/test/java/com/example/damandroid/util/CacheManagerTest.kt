package com.example.damandroid.util

import org.junit.Before
import org.junit.Test
import org.junit.Assert.*

/**
 * Tests unitaires pour CacheManager
 */
class CacheManagerTest {
    
    @Before
    fun setup() {
        // Nettoyer le cache avant chaque test
        CacheManager.clear()
    }
    
    @Test
    fun testPutAndGet() {
        // Given
        val key = "test_key"
        val value = "test_value"
        
        // When
        CacheManager.put(key, value)
        val retrieved = CacheManager.get<String>(key)
        
        // Then
        assertNotNull("Le cache devrait contenir la valeur", retrieved)
        assertEquals("La valeur récupérée devrait être identique", value, retrieved)
    }
    
    @Test
    fun testContains() {
        // Given
        val key = "test_contains"
        val value = "test_value"
        
        // When
        CacheManager.put(key, value)
        
        // Then
        assertTrue("Le cache devrait contenir la clé", CacheManager.contains(key))
        assertFalse("Le cache ne devrait pas contenir une clé inexistante", 
            CacheManager.contains("non_existent_key"))
    }
    
    @Test
    fun testRemove() {
        // Given
        val key = "test_remove"
        val value = "test_value"
        CacheManager.put(key, value)
        assertTrue("Le cache devrait contenir la clé avant suppression", 
            CacheManager.contains(key))
        
        // When
        CacheManager.remove(key)
        
        // Then
        assertFalse("Le cache ne devrait plus contenir la clé", 
            CacheManager.contains(key))
        assertNull("La valeur devrait être null après suppression", 
            CacheManager.get<String>(key))
    }
    
    @Test
    fun testClear() {
        // Given
        CacheManager.put("key1", "value1")
        CacheManager.put("key2", "value2")
        CacheManager.put("key3", "value3")
        assertEquals("Le cache devrait contenir 3 entrées", 3, CacheManager.getMemoryCacheSize())
        
        // When
        CacheManager.clear()
        
        // Then
        assertEquals("Le cache devrait être vide", 0, CacheManager.getMemoryCacheSize())
        assertFalse("Le cache ne devrait plus contenir key1", CacheManager.contains("key1"))
        assertFalse("Le cache ne devrait plus contenir key2", CacheManager.contains("key2"))
        assertFalse("Le cache ne devrait plus contenir key3", CacheManager.contains("key3"))
    }
    
    @Test
    fun testGetCacheStats() {
        // Given
        CacheManager.clear()
        CacheManager.put("key1", "value1")
        CacheManager.put("key2", "value2")
        
        // When
        val stats = CacheManager.getCacheStats()
        
        // Then
        assertEquals("Le nombre total d'entrées devrait être 2", 2, stats.totalEntries)
        assertEquals("Le nombre d'entrées valides devrait être 2", 2, stats.validEntries)
        assertEquals("Le nombre d'entrées expirées devrait être 0", 0, stats.expiredEntries)
    }
    
    @Test
    fun testCacheWithDifferentTypes() {
        // Test avec String
        CacheManager.put("string_key", "string_value")
        val stringValue = CacheManager.get<String>("string_key")
        assertEquals("string_value", stringValue)
        
        // Test avec Int
        CacheManager.put("int_key", 42)
        val intValue = CacheManager.get<Int>("int_key")
        assertEquals(42, intValue)
        
        // Test avec List
        val list = listOf("item1", "item2", "item3")
        CacheManager.put("list_key", list)
        val cachedList = CacheManager.get<List<String>>("list_key")
        assertNotNull(cachedList)
        assertEquals(3, cachedList?.size)
    }
    
    @Test
    fun testCacheKeys() {
        // Vérifier que les clés de cache sont bien définies
        assertNotNull("HOME_FEED devrait être défini", CacheManager.CacheKeys.HOME_FEED)
        assertNotNull("USER_PROFILE devrait être défini", CacheManager.CacheKeys.USER_PROFILE)
        assertNotNull("DISCOVER_OVERVIEW devrait être défini", CacheManager.CacheKeys.DISCOVER_OVERVIEW)
    }
    
    @Test
    fun testCacheDuration() {
        // Vérifier que les durées de cache sont bien définies
        assertTrue("SHORT devrait être > 0", CacheManager.CacheDuration.SHORT.duration > 0)
        assertTrue("MEDIUM devrait être > SHORT", 
            CacheManager.CacheDuration.MEDIUM.duration > CacheManager.CacheDuration.SHORT.duration)
        assertTrue("LONG devrait être > MEDIUM", 
            CacheManager.CacheDuration.LONG.duration > CacheManager.CacheDuration.MEDIUM.duration)
    }
    
    @Test
    fun testGetMemoryCacheSize() {
        // Given
        CacheManager.clear()
        assertEquals("Le cache devrait être vide", 0, CacheManager.getMemoryCacheSize())
        
        // When
        CacheManager.put("key1", "value1")
        CacheManager.put("key2", "value2")
        
        // Then
        assertEquals("Le cache devrait contenir 2 entrées", 2, CacheManager.getMemoryCacheSize())
    }
}

