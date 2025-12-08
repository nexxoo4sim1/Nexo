package com.example.damandroid.util

import android.util.Log

/**
 * Helper pour tester le système de cache facilement
 * Utilisez cette classe pour tester le cache dans l'application
 */
object CacheTestHelper {
    
    private const val TAG = "CacheTest"
    
    /**
     * Test complet du système de cache
     * Appelez cette fonction depuis n'importe quel ViewModel ou Activity
     */
    fun runFullCacheTest() {
        Log.d(TAG, "🧪 === DÉBUT DES TESTS DE CACHE ===")
        
        // Test 1 : Mise en cache
        testPutAndGet()
        
        // Test 2 : Vérification d'existence
        testContains()
        
        // Test 3 : Suppression
        testRemove()
        
        // Test 4 : Statistiques
        testStats()
        
        // Test 5 : Nettoyage
        testCleanExpired()
        
        // Test 6 : Différents types de données
        testDifferentTypes()
        
        Log.d(TAG, "✅ === FIN DES TESTS DE CACHE ===")
    }
    
    /**
     * Test 1 : Mettre en cache et récupérer
     */
    private fun testPutAndGet() {
        Log.d(TAG, "\n📦 Test 1 : Put and Get")
        
        val key = "test_put_get"
        val value = "Test Value"
        
        // Mettre en cache
        CacheManager.put(key, value, CacheManager.CacheDuration.MEDIUM)
        Log.d(TAG, "✅ Données mises en cache : $key = $value")
        
        // Récupérer
        val retrieved = CacheManager.get<String>(key)
        if (retrieved == value) {
            Log.d(TAG, "✅ Cache récupéré avec succès : $retrieved")
        } else {
            Log.e(TAG, "❌ Erreur : valeur récupérée ($retrieved) != valeur attendue ($value)")
        }
    }
    
    /**
     * Test 2 : Vérifier l'existence
     */
    private fun testContains() {
        Log.d(TAG, "\n🔍 Test 2 : Contains")
        
        val key = "test_contains"
        val value = "Test Value"
        
        CacheManager.put(key, value)
        
        if (CacheManager.contains(key)) {
            Log.d(TAG, "✅ La clé existe dans le cache")
        } else {
            Log.e(TAG, "❌ La clé n'existe pas dans le cache")
        }
        
        if (!CacheManager.contains("non_existent_key")) {
            Log.d(TAG, "✅ La clé inexistante n'est pas dans le cache (correct)")
        } else {
            Log.e(TAG, "❌ La clé inexistante est dans le cache (erreur)")
        }
    }
    
    /**
     * Test 3 : Suppression
     */
    private fun testRemove() {
        Log.d(TAG, "\n🗑️ Test 3 : Remove")
        
        val key = "test_remove"
        val value = "Test Value"
        
        CacheManager.put(key, value)
        Log.d(TAG, "✅ Données mises en cache")
        
        CacheManager.remove(key)
        Log.d(TAG, "✅ Données supprimées du cache")
        
        if (!CacheManager.contains(key)) {
            Log.d(TAG, "✅ La clé a été correctement supprimée")
        } else {
            Log.e(TAG, "❌ La clé existe encore après suppression")
        }
    }
    
    /**
     * Test 4 : Statistiques
     */
    private fun testStats() {
        Log.d(TAG, "\n📊 Test 4 : Statistics")
        
        // Ajouter quelques entrées
        CacheManager.put("key1", "value1")
        CacheManager.put("key2", "value2")
        CacheManager.put("key3", "value3")
        
        val stats = CacheManager.getCacheStats()
        val memorySize = CacheManager.getMemoryCacheSize()
        
        Log.d(TAG, "📈 Statistiques du cache :")
        Log.d(TAG, "   - Total entries: ${stats.totalEntries}")
        Log.d(TAG, "   - Valid entries: ${stats.validEntries}")
        Log.d(TAG, "   - Expired entries: ${stats.expiredEntries}")
        Log.d(TAG, "   - Memory cache size: $memorySize")
        
        if (stats.totalEntries >= 3) {
            Log.d(TAG, "✅ Les statistiques sont correctes")
        } else {
            Log.e(TAG, "❌ Les statistiques sont incorrectes")
        }
    }
    
    /**
     * Test 5 : Nettoyage des entrées expirées
     */
    private fun testCleanExpired() {
        Log.d(TAG, "\n🧹 Test 5 : Clean Expired")
        
        val beforeClean = CacheManager.getMemoryCacheSize()
        CacheManager.cleanExpired()
        val afterClean = CacheManager.getMemoryCacheSize()
        
        Log.d(TAG, "Avant nettoyage : $beforeClean entrées")
        Log.d(TAG, "Après nettoyage : $afterClean entrées")
        Log.d(TAG, "✅ Nettoyage effectué")
    }
    
    /**
     * Test 6 : Différents types de données
     */
    private fun testDifferentTypes() {
        Log.d(TAG, "\n🔤 Test 6 : Different Types")
        
        // String
        CacheManager.put("string_key", "String Value")
        val stringValue = CacheManager.get<String>("string_key")
        Log.d(TAG, "✅ String: ${stringValue == "String Value"}")
        
        // Int
        CacheManager.put("int_key", 42)
        val intValue = CacheManager.get<Int>("int_key")
        Log.d(TAG, "✅ Int: ${intValue == 42}")
        
        // List
        val list = listOf("item1", "item2", "item3")
        CacheManager.put("list_key", list)
        val cachedList = CacheManager.get<List<String>>("list_key")
        Log.d(TAG, "✅ List: ${cachedList?.size == 3}")
    }
    
    /**
     * Test de performance : Comparer requête avec/sans cache
     */
    fun testPerformance() {
        Log.d(TAG, "\n⚡ Test de Performance")
        
        val key = "perf_test"
        val value = "Performance Test Value"
        
        // Test sans cache (simulation)
        val startTime = System.currentTimeMillis()
        // Simuler une opération coûteuse
        Thread.sleep(100) // Simule une requête réseau
        val withoutCacheTime = System.currentTimeMillis() - startTime
        
        // Mettre en cache
        CacheManager.put(key, value)
        
        // Test avec cache
        val cacheStartTime = System.currentTimeMillis()
        val cached = CacheManager.get<String>(key)
        val withCacheTime = System.currentTimeMillis() - cacheStartTime
        
        val improvement = ((withoutCacheTime - withCacheTime) * 100.0 / withoutCacheTime).toInt()
        
        Log.d(TAG, "⏱️ Temps sans cache : ${withoutCacheTime}ms")
        Log.d(TAG, "⏱️ Temps avec cache : ${withCacheTime}ms")
        Log.d(TAG, "📈 Amélioration : $improvement%")
        
        if (withCacheTime < withoutCacheTime) {
            Log.d(TAG, "✅ Le cache améliore les performances")
        } else {
            Log.w(TAG, "⚠️ Le cache ne semble pas améliorer les performances")
        }
    }
    
    /**
     * Test des clés de cache prédéfinies
     */
    fun testCacheKeys() {
        Log.d(TAG, "\n🔑 Test des Clés de Cache")
        
        val keys = listOf(
            CacheManager.CacheKeys.HOME_FEED,
            CacheManager.CacheKeys.USER_PROFILE,
            CacheManager.CacheKeys.DISCOVER_OVERVIEW,
            CacheManager.CacheKeys.ACHIEVEMENTS,
            CacheManager.CacheKeys.NOTIFICATIONS,
            CacheManager.CacheKeys.CHAT_LIST
        )
        
        keys.forEach { key ->
            CacheManager.put(key, "test_value_$key")
            val exists = CacheManager.contains(key)
            Log.d(TAG, "   $key : ${if (exists) "✅" else "❌"}")
        }
    }
    
    /**
     * Test des durées de cache
     */
    fun testCacheDurations() {
        Log.d(TAG, "\n⏰ Test des Durées de Cache")
        
        Log.d(TAG, "   SHORT: ${CacheManager.CacheDuration.SHORT.duration / 1000}s")
        Log.d(TAG, "   MEDIUM: ${CacheManager.CacheDuration.MEDIUM.duration / 1000}s")
        Log.d(TAG, "   LONG: ${CacheManager.CacheDuration.LONG.duration / 1000}s")
        Log.d(TAG, "   NEVER: ${CacheManager.CacheDuration.NEVER.duration}s")
        
        // Tester avec différentes durées
        CacheManager.put("short_key", "value", CacheManager.CacheDuration.SHORT)
        CacheManager.put("medium_key", "value", CacheManager.CacheDuration.MEDIUM)
        CacheManager.put("long_key", "value", CacheManager.CacheDuration.LONG)
        
        Log.d(TAG, "✅ Différentes durées testées")
    }
    
    /**
     * Afficher l'état actuel du cache
     */
    fun printCacheStatus() {
        Log.d(TAG, "\n📋 État Actuel du Cache")
        
        val stats = CacheManager.getCacheStats()
        val memorySize = CacheManager.getMemoryCacheSize()
        
        Log.d(TAG, "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        Log.d(TAG, "📊 Statistiques :")
        Log.d(TAG, "   Total entries: ${stats.totalEntries}")
        Log.d(TAG, "   Valid entries: ${stats.validEntries}")
        Log.d(TAG, "   Expired entries: ${stats.expiredEntries}")
        Log.d(TAG, "   Memory size: $memorySize")
        Log.d(TAG, "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
    }
}

