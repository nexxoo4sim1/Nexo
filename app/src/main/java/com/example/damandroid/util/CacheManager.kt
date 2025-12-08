package com.example.damandroid.util

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Gestionnaire de cache centralisé pour l'application
 * Gère le cache en mémoire et sur disque
 */
object CacheManager {
    private const val CACHE_PREFS_NAME = "app_cache_prefs"
    private const val CACHE_DIR_NAME = "app_cache"
    
    // Cache en mémoire pour accès rapide
    private val memoryCache = ConcurrentHashMap<String, CacheEntry<Any>>()
    
    // Durées de cache par défaut (en millisecondes)
    private const val DEFAULT_CACHE_DURATION = 5 * 60 * 1000L // 5 minutes
    private const val SHORT_CACHE_DURATION = 1 * 60 * 1000L // 1 minute
    private const val LONG_CACHE_DURATION = 30 * 60 * 1000L // 30 minutes
    
    /**
     * Durées de cache pour différents types de données
     */
    enum class CacheDuration(val duration: Long) {
        SHORT(SHORT_CACHE_DURATION),      // 1 minute - données très dynamiques
        MEDIUM(DEFAULT_CACHE_DURATION),   // 5 minutes - données moyennement dynamiques
        LONG(LONG_CACHE_DURATION),        // 30 minutes - données peu dynamiques
        NEVER(0L)                         // Pas de cache
    }
    
    /**
     * Clés de cache pour différents types de données
     */
    object CacheKeys {
        const val HOME_FEED = "home_feed"
        const val USER_PROFILE = "user_profile"
        const val DISCOVER_OVERVIEW = "discover_overview"
        const val ACHIEVEMENTS = "achievements"
        const val NOTIFICATIONS = "notifications"
        const val CHAT_LIST = "chat_list"
        const val COACH_PROFILE = "coach_profile_"
        const val ACTIVITY_DETAILS = "activity_details_"
        const val QUICK_MATCH_PROFILES = "quick_match_profiles"
        const val AI_SUGGESTIONS = "ai_suggestions"
        const val SETTINGS = "settings"
    }
    
    /**
     * Entrée de cache avec timestamp
     */
    private data class CacheEntry<T>(
        val data: T,
        val timestamp: Long,
        val duration: Long
    ) {
        fun isValid(): Boolean {
            return System.currentTimeMillis() - timestamp < duration
        }
    }
    
    /**
     * Initialise le cache manager avec le contexte
     */
    fun init(context: Context) {
        // Créer le répertoire de cache si nécessaire
        val cacheDir = File(context.cacheDir, CACHE_DIR_NAME)
        if (!cacheDir.exists()) {
            cacheDir.mkdirs()
        }
    }
    
    /**
     * Met en cache une valeur en mémoire
     */
    fun <T> put(key: String, value: T, duration: CacheDuration = CacheDuration.MEDIUM) {
        memoryCache[key] = CacheEntry(
            data = value as Any,
            timestamp = System.currentTimeMillis(),
            duration = duration.duration
        )
    }
    
    /**
     * Récupère une valeur du cache mémoire
     */
    @Suppress("UNCHECKED_CAST")
    fun <T> get(key: String): T? {
        val entry = memoryCache[key] ?: return null
        
        return if (entry.isValid()) {
            entry.data as? T
        } else {
            // Supprimer l'entrée expirée
            memoryCache.remove(key)
            null
        }
    }
    
    /**
     * Vérifie si une clé existe dans le cache et est valide
     */
    fun contains(key: String): Boolean {
        val entry = memoryCache[key] ?: return false
        return if (entry.isValid()) {
            true
        } else {
            memoryCache.remove(key)
            false
        }
    }
    
    /**
     * Supprime une entrée du cache
     */
    fun remove(key: String) {
        memoryCache.remove(key)
    }
    
    /**
     * Supprime toutes les entrées du cache
     */
    fun clear() {
        memoryCache.clear()
    }
    
    /**
     * Nettoie les entrées expirées du cache
     */
    fun cleanExpired() {
        val now = System.currentTimeMillis()
        memoryCache.entries.removeAll { (_, entry) ->
            now - entry.timestamp >= entry.duration
        }
    }
    
    /**
     * Met en cache une valeur sur disque (SharedPreferences)
     */
    suspend fun <T> putDisk(
        context: Context,
        key: String,
        value: T,
        duration: CacheDuration = CacheDuration.MEDIUM
    ) = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(CACHE_PREFS_NAME, Context.MODE_PRIVATE)
        val gson = Gson()
        
        val cacheData = CacheData(
            data = gson.toJson(value),
            timestamp = System.currentTimeMillis(),
            duration = duration.duration
        )
        
        prefs.edit()
            .putString(key, gson.toJson(cacheData))
            .apply()
    }
    
    /**
     * Récupère une valeur du cache disque
     */
    suspend fun <T> getDisk(
        context: Context,
        key: String,
        type: Class<T>
    ): T? = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(CACHE_PREFS_NAME, Context.MODE_PRIVATE)
        val json = prefs.getString(key, null) ?: return@withContext null
        
        val gson = Gson()
        val cacheData = gson.fromJson(json, CacheData::class.java) ?: return@withContext null
        
        // Vérifier si le cache est valide
        if (System.currentTimeMillis() - cacheData.timestamp >= cacheData.duration) {
            prefs.edit().remove(key).apply()
            return@withContext null
        }
        
        gson.fromJson(cacheData.data, type)
    }
    
    /**
     * Supprime une entrée du cache disque
     */
    suspend fun removeDisk(context: Context, key: String) = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(CACHE_PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove(key).apply()
    }
    
    /**
     * Nettoie tout le cache disque
     */
    suspend fun clearDisk(context: Context) = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(CACHE_PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
    }
    
    /**
     * Structure pour le cache disque
     */
    private data class CacheData(
        val data: String,
        val timestamp: Long,
        val duration: Long
    )
    
    /**
     * Obtient la taille du cache mémoire
     */
    fun getMemoryCacheSize(): Int = memoryCache.size
    
    /**
     * Obtient les statistiques du cache
     */
    fun getCacheStats(): CacheStats {
        val now = System.currentTimeMillis()
        val validEntries = memoryCache.values.count { 
            now - it.timestamp < it.duration 
        }
        val expiredEntries = memoryCache.size - validEntries
        
        return CacheStats(
            totalEntries = memoryCache.size,
            validEntries = validEntries,
            expiredEntries = expiredEntries
        )
    }
    
    data class CacheStats(
        val totalEntries: Int,
        val validEntries: Int,
        val expiredEntries: Int
    )
}

