package com.example.damandroid.api

import okhttp3.CacheControl
import okhttp3.Interceptor
import okhttp3.Response
import java.util.concurrent.TimeUnit

/**
 * Intercepteur de cache pour OkHttp
 * Gère le cache HTTP automatiquement selon les en-têtes de réponse
 */
class CacheInterceptor : Interceptor {
    
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val url = request.url.toString()
        val startTime = System.currentTimeMillis()
        
        // Vérifier si la requête demande un cache
        val cacheControl = request.cacheControl
        
        // Exécuter la requête
        val response = chain.proceed(request)
        val duration = System.currentTimeMillis() - startTime
        
        // Si la réponse contient des en-têtes de cache, les respecter
        // Sinon, appliquer une stratégie de cache par défaut
        val cacheControlHeader = response.header("Cache-Control")
        val cacheResponse = response.cacheResponse
        val networkResponse = response.networkResponse
        
        // Log pour diagnostic
        // Un vrai cache hit = cacheResponse non-null ET networkResponse null
        // Une réponse réseau = networkResponse non-null
        // Une réponse conditionnelle (304) = les deux non-null
        when {
            cacheResponse != null && networkResponse == null -> {
                android.util.Log.d("CacheInterceptor", "✅ CACHE HIT (from disk): $url (${duration}ms)")
            }
            networkResponse != null && cacheResponse == null -> {
                android.util.Log.d("CacheInterceptor", "🌐 NETWORK (fresh): $url (${duration}ms)")
            }
            networkResponse != null && cacheResponse != null -> {
                android.util.Log.d("CacheInterceptor", "🔄 CONDITIONAL (304): $url (${duration}ms)")
            }
            else -> {
                android.util.Log.d("CacheInterceptor", "❓ UNKNOWN: $url (${duration}ms)")
            }
        }
        
        return if (cacheControlHeader == null) {
            // Appliquer un cache par défaut pour certaines requêtes GET
            if (request.method == "GET" && shouldCache(url)) {
                val maxAge = getCacheMaxAge(url)
                android.util.Log.d("CacheInterceptor", "📦 Adding cache header: max-age=$maxAge for $url")
                response.newBuilder()
                    .header(
                        "Cache-Control",
                        "public, max-age=$maxAge"
                    )
                    .removeHeader("Pragma")
                    .build()
            } else {
                response
            }
        } else {
            android.util.Log.d("CacheInterceptor", "✅ Server cache header found: $cacheControlHeader for $url")
            response
        }
    }
    
    /**
     * Détermine si une URL doit être mise en cache
     */
    private fun shouldCache(url: String): Boolean {
        // Ne pas mettre en cache les requêtes d'authentification
        if (url.contains("/auth/") || url.contains("/login") || url.contains("/register")) {
            return false
        }
        
        // Ne pas mettre en cache les requêtes POST, PUT, DELETE
        // (géré par la vérification de la méthode GET dans intercept)
        
        // Mettre en cache les requêtes de lecture
        return url.contains("/activities") ||
               url.contains("/users") ||
               url.contains("/discover") ||
               url.contains("/achievements") ||
               url.contains("/notifications") ||
               url.contains("/chats") ||
               url.contains("/coaches") ||
               url.contains("/quick-match")
    }
    
    /**
     * Détermine la durée de cache en secondes selon l'URL
     */
    private fun getCacheMaxAge(url: String): Int {
        return when {
            // Données très dynamiques - 1 minute
            url.contains("/notifications") || 
            url.contains("/chats") -> 60
            
            // Données moyennement dynamiques - 5 minutes
            url.contains("/activities") ||
            url.contains("/quick-match") -> 300
            
            // Données peu dynamiques - 15 minutes
            url.contains("/users") ||
            url.contains("/coaches") ||
            url.contains("/achievements") -> 900
            
            // Données statiques - 30 minutes
            url.contains("/discover") -> 1800
            
            // Par défaut - 5 minutes
            else -> 300
        }
    }
}

/**
 * Intercepteur pour forcer le cache (offline-first)
 * S'exécute AVANT le CacheInterceptor pour forcer l'utilisation du cache quand hors ligne
 */
class OfflineCacheInterceptor(private val context: android.content.Context) : Interceptor {
    
    override fun intercept(chain: Interceptor.Chain): Response {
        var request = chain.request()
        val url = request.url.toString()
        
        // Vérifier la connectivité
        val isOnline = isNetworkAvailable(context)
        
        if (!isOnline) {
            // Si hors ligne, utiliser uniquement le cache
            android.util.Log.d("OfflineCacheInterceptor", "📴 OFFLINE: Forcing cache for $url")
            
            request = request.newBuilder()
                .cacheControl(
                    CacheControl.Builder()
                        .onlyIfCached() // Utiliser uniquement le cache, ne pas faire de requête réseau
                        .maxStale(7, TimeUnit.DAYS) // Accepter le cache même s'il est expiré (jusqu'à 7 jours)
                        .build()
                )
                .build()
            
            try {
                val response = chain.proceed(request)
                
                // Vérifier si la réponse vient du cache
                if (response.cacheResponse != null && response.networkResponse == null) {
                    android.util.Log.d("OfflineCacheInterceptor", "✅ OFFLINE CACHE HIT: $url")
                } else {
                    android.util.Log.w("OfflineCacheInterceptor", "⚠️ OFFLINE but no cache available for $url")
                }
                
                return response
            } catch (e: Exception) {
                android.util.Log.e("OfflineCacheInterceptor", "❌ OFFLINE ERROR: No cache available for $url - ${e.message}")
                // Si aucune donnée en cache, retourner une erreur explicite
                throw java.io.IOException("No internet connection and no cached data available for $url", e)
            }
        } else {
            // En ligne : permettre les requêtes réseau mais avec cache
            android.util.Log.d("OfflineCacheInterceptor", "🌐 ONLINE: Allowing network for $url")
        }
        
        return chain.proceed(request)
    }
    
    /**
     * Vérifie si le réseau est disponible
     * Utilise la méthode moderne avec NetworkCapabilities
     */
    private fun isNetworkAvailable(context: android.content.Context): Boolean {
        val connectivityManager = context.getSystemService(
            android.content.Context.CONNECTIVITY_SERVICE
        ) as? android.net.ConnectivityManager
        
        return try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                // Méthode moderne (API 23+)
                val network = connectivityManager?.activeNetwork
                val capabilities = connectivityManager?.getNetworkCapabilities(network)
                capabilities?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) == true &&
                capabilities.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
            } else {
                // Méthode legacy (API < 23)
                @Suppress("DEPRECATION")
                connectivityManager?.activeNetworkInfo?.isConnected == true
            }
        } catch (e: Exception) {
            android.util.Log.e("OfflineCacheInterceptor", "Error checking network: ${e.message}")
            false // En cas d'erreur, considérer comme hors ligne pour utiliser le cache
        }
    }
}

