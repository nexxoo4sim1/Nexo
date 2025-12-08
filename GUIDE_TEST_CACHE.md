# 🧪 Guide de Test du Système de Cache

## Vue d'ensemble

Ce guide vous montre comment tester le système de cache pour vérifier qu'il fonctionne correctement.

---

## 1. Tests Manuels

### Test 1 : Vérifier l'initialisation du cache

**Objectif** : Vérifier que le cache est bien initialisé au démarrage de l'app.

**Étapes** :
1. Ouvrir l'application
2. Vérifier les logs dans Logcat :
   ```
   Rechercher : "Cache" ou "RetrofitClient"
   ```
3. Vérifier que le répertoire de cache existe :
   ```kotlin
   // Dans Android Studio Device File Explorer
   /data/data/com.example.damandroid/cache/http_cache/
   ```

**Résultat attendu** : Le répertoire `http_cache` doit être créé.

---

### Test 2 : Test du cache mémoire (CacheManager)

**Objectif** : Vérifier que le cache mémoire fonctionne.

**Code de test à ajouter temporairement** :

```kotlin
// Dans un ViewModel ou Activity
import com.example.damandroid.util.CacheManager

// Test 1 : Mettre en cache
val testData = "Données de test"
CacheManager.put("test_key", testData, CacheManager.CacheDuration.MEDIUM)
android.util.Log.d("CacheTest", "✅ Données mises en cache")

// Test 2 : Récupérer du cache
val cached = CacheManager.get<String>("test_key")
if (cached != null) {
    android.util.Log.d("CacheTest", "✅ Cache récupéré : $cached")
} else {
    android.util.Log.e("CacheTest", "❌ Cache non trouvé")
}

// Test 3 : Vérifier l'existence
val exists = CacheManager.contains("test_key")
android.util.Log.d("CacheTest", "Cache existe : $exists")

// Test 4 : Statistiques
val stats = CacheManager.getCacheStats()
android.util.Log.d("CacheTest", "Stats: ${stats.totalEntries} entrées, ${stats.validEntries} valides")
```

**Résultat attendu** : Les logs doivent montrer que les données sont bien mises en cache et récupérées.

---

### Test 3 : Test du cache HTTP (OkHttp)

**Objectif** : Vérifier que les requêtes HTTP sont mises en cache.

**Étapes** :
1. Activer le mode avion
2. Faire une requête (ex: charger le Home Feed)
3. Désactiver le mode avion
4. Faire la même requête
5. Vérifier dans Logcat les logs HTTP

**Code pour activer les logs détaillés** :

```kotlin
// Dans RetrofitClient.kt, le logging est déjà activé
// Vérifier dans Logcat :
// - Première requête : "--> GET /api/activities"
// - Deuxième requête (si en cache) : "Cache-Control: max-age=300"
```

**Résultat attendu** :
- Première requête : Requête réseau normale
- Deuxième requête (dans les 5 minutes) : Utilisation du cache (pas de requête réseau)

---

### Test 4 : Test du mode hors ligne

**Objectif** : Vérifier que l'app fonctionne en mode hors ligne avec le cache.

**Étapes** :
1. Charger le Home Feed (en ligne)
2. Activer le mode avion
3. Recharger le Home Feed
4. Vérifier que les données s'affichent (depuis le cache)

**Résultat attendu** : Les données doivent s'afficher même sans connexion.

---

### Test 5 : Test de l'expiration du cache

**Objectif** : Vérifier que le cache expire correctement.

**Code de test** :

```kotlin
// Mettre en cache avec une durée courte
CacheManager.put(
    "test_expire",
    "Données test",
    CacheManager.CacheDuration.SHORT // 1 minute
)

// Attendre 2 minutes (ou simuler)
// Puis vérifier
val cached = CacheManager.get<String>("test_expire")
if (cached == null) {
    android.util.Log.d("CacheTest", "✅ Cache expiré correctement")
} else {
    android.util.Log.e("CacheTest", "❌ Cache devrait être expiré")
}
```

---

## 2. Tests Automatisés (Unit Tests)

### Test Unit : CacheManager

Créez un fichier de test : `CacheManagerTest.kt`

```kotlin
package com.example.damandroid.util

import org.junit.Test
import org.junit.Assert.*

class CacheManagerTest {
    
    @Test
    fun testPutAndGet() {
        // Given
        val key = "test_key"
        val value = "test_value"
        
        // When
        CacheManager.put(key, value)
        val retrieved = CacheManager.get<String>(key)
        
        // Then
        assertNotNull(retrieved)
        assertEquals(value, retrieved)
    }
    
    @Test
    fun testCacheExpiration() {
        // Given
        val key = "test_expire"
        val value = "test_value"
        
        // When - mettre en cache avec durée 0 (expire immédiatement)
        CacheManager.put(key, value, CacheManager.CacheDuration.NEVER)
        
        // Then
        val retrieved = CacheManager.get<String>(key)
        assertNull(retrieved) // Devrait être null car durée = 0
    }
    
    @Test
    fun testContains() {
        // Given
        val key = "test_contains"
        val value = "test_value"
        
        // When
        CacheManager.put(key, value)
        
        // Then
        assertTrue(CacheManager.contains(key))
        assertFalse(CacheManager.contains("non_existent_key"))
    }
    
    @Test
    fun testRemove() {
        // Given
        val key = "test_remove"
        val value = "test_value"
        CacheManager.put(key, value)
        
        // When
        CacheManager.remove(key)
        
        // Then
        assertFalse(CacheManager.contains(key))
        assertNull(CacheManager.get<String>(key))
    }
    
    @Test
    fun testClear() {
        // Given
        CacheManager.put("key1", "value1")
        CacheManager.put("key2", "value2")
        
        // When
        CacheManager.clear()
        
        // Then
        assertEquals(0, CacheManager.getMemoryCacheSize())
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
        assertEquals(2, stats.totalEntries)
        assertTrue(stats.validEntries >= 0)
    }
}
```

---

### Test d'Intégration : Repository avec Cache

Créez un fichier de test : `HomeFeedRepositoryCacheTest.kt`

```kotlin
package com.example.damandroid.data.repository

import com.example.damandroid.data.datasource.HomeFeedRemoteDataSource
import com.example.damandroid.domain.model.HomeFeed
import com.example.damandroid.util.CacheManager
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.*

class HomeFeedRepositoryCacheTest {
    
    private lateinit var remoteDataSource: HomeFeedRemoteDataSource
    private lateinit var repository: HomeFeedRepositoryImpl
    
    @Before
    fun setup() {
        remoteDataSource = mock()
        repository = HomeFeedRepositoryImpl(remoteDataSource)
        CacheManager.clear() // Nettoyer le cache avant chaque test
    }
    
    @Test
    fun testGetHomeFeed_UsesCache_WhenAvailable() = runTest {
        // Given
        val cachedFeed = HomeFeed(activities = emptyList())
        CacheManager.put(CacheManager.CacheKeys.HOME_FEED, cachedFeed)
        
        // When
        val result = repository.getHomeFeed()
        
        // Then
        assertEquals(cachedFeed, result)
        verify(remoteDataSource, never()).fetchHomeFeed() // Ne doit pas appeler l'API
    }
    
    @Test
    fun testGetHomeFeed_FetchesFromAPI_WhenCacheEmpty() = runTest {
        // Given
        val apiFeed = HomeFeed(activities = emptyList())
        whenever(remoteDataSource.fetchHomeFeed()).thenReturn(/* DTO mock */)
        
        // When
        val result = repository.getHomeFeed()
        
        // Then
        verify(remoteDataSource, times(1)).fetchHomeFeed()
        assertNotNull(result)
    }
}
```

---

## 3. Tests de Performance

### Test : Mesurer l'amélioration des performances

**Code à ajouter** :

```kotlin
// Dans un ViewModel
fun testCachePerformance() {
    val startTime = System.currentTimeMillis()
    
    // Première requête (sans cache)
    loadHomeFeed()
    val firstRequestTime = System.currentTimeMillis() - startTime
    
    val cacheStartTime = System.currentTimeMillis()
    
    // Deuxième requête (avec cache)
    loadHomeFeed()
    val cachedRequestTime = System.currentTimeMillis() - cacheStartTime
    
    android.util.Log.d("PerformanceTest", 
        "Première requête: ${firstRequestTime}ms, " +
        "Requête en cache: ${cachedRequestTime}ms, " +
        "Amélioration: ${((firstRequestTime - cachedRequestTime) * 100 / firstRequestTime)}%"
    )
}
```

**Résultat attendu** : La requête en cache devrait être **10-100x plus rapide**.

---

## 4. Tests dans l'Application

### Test Visuel : Vérifier le cache dans l'UI

**Ajoutez un écran de debug temporaire** :

```kotlin
@Composable
fun CacheDebugScreen() {
    val stats = remember { CacheManager.getCacheStats() }
    val memorySize = remember { CacheManager.getMemoryCacheSize() }
    
    Column(modifier = Modifier.padding(16.dp)) {
        Text("Cache Debug", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))
        
        Text("Total Entries: ${stats.totalEntries}")
        Text("Valid Entries: ${stats.validEntries}")
        Text("Expired Entries: ${stats.expiredEntries}")
        Text("Memory Cache Size: $memorySize")
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Button(onClick = { CacheManager.clear() }) {
            Text("Clear Cache")
        }
        
        Button(onClick = { CacheManager.cleanExpired() }) {
            Text("Clean Expired")
        }
    }
}
```

---

## 5. Vérification dans Logcat

### Logs à surveiller

**Activer les logs détaillés** :

```kotlin
// Dans RetrofitClient.kt, le logging est déjà activé
// Chercher dans Logcat :
```

**Logs HTTP** :
```
--> GET /api/activities
<-- 200 OK /api/activities (1234ms)
Cache-Control: max-age=300
```

**Logs de cache** :
```
CacheTest: ✅ Données mises en cache
CacheTest: ✅ Cache récupéré : ...
CacheTest: Stats: 5 entrées, 5 valides
```

---

## 6. Checklist de Test

### Tests à effectuer

- [ ] **Initialisation** : Le cache est initialisé au démarrage
- [ ] **Cache mémoire** : Les données sont mises en cache et récupérées
- [ ] **Cache HTTP** : Les requêtes HTTP sont mises en cache
- [ ] **Expiration** : Le cache expire après la durée définie
- [ ] **Mode hors ligne** : L'app fonctionne avec le cache hors ligne
- [ ] **Nettoyage** : Les entrées expirées sont supprimées
- [ ] **Performance** : Les requêtes en cache sont plus rapides
- [ ] **Statistiques** : Les stats du cache sont correctes
- [ ] **Suppression** : Le cache peut être vidé manuellement
- [ ] **Thread-safety** : Le cache fonctionne avec plusieurs threads

---

## 7. Scénarios de Test Complets

### Scénario 1 : Utilisation normale

1. Ouvrir l'app
2. Charger le Home Feed (première fois)
3. Fermer et rouvrir l'app
4. Charger le Home Feed (devrait être plus rapide avec le cache)

**Résultat attendu** : La deuxième fois devrait être plus rapide.

---

### Scénario 2 : Mode hors ligne

1. Charger le Home Feed (en ligne)
2. Activer le mode avion
3. Recharger le Home Feed
4. Vérifier que les données s'affichent

**Résultat attendu** : Les données doivent s'afficher depuis le cache.

---

### Scénario 3 : Expiration du cache

1. Charger le Home Feed
2. Attendre 6 minutes (au-delà de la durée de cache de 5 min)
3. Recharger le Home Feed
4. Vérifier qu'une nouvelle requête est faite

**Résultat attendu** : Une nouvelle requête réseau doit être effectuée.

---

### Scénario 4 : Invalidation du cache

1. Charger le Home Feed
2. Créer une nouvelle activité
3. Recharger le Home Feed
4. Vérifier que les nouvelles données sont affichées

**Résultat attendu** : Le cache doit être invalidé et les nouvelles données affichées.

---

## 8. Outils de Debug

### Android Studio Profiler

1. Ouvrir **View > Tool Windows > Profiler**
2. Sélectionner l'app en cours d'exécution
3. Observer :
   - **Network** : Vérifier la réduction des requêtes
   - **Memory** : Vérifier l'utilisation de la mémoire du cache

### Device File Explorer

1. Ouvrir **View > Tool Windows > Device File Explorer**
2. Naviguer vers : `/data/data/com.example.damandroid/cache/`
3. Vérifier :
   - `http_cache/` : Cache HTTP
   - `app_cache/` : Cache personnalisé

---

## 9. Commandes de Test Rapides

### Test rapide dans le code

Ajoutez cette fonction dans n'importe quel ViewModel pour tester :

```kotlin
fun testCache() {
    viewModelScope.launch {
        // Test 1 : Mettre en cache
        CacheManager.put("test", "value")
        android.util.Log.d("Test", "Cache put: ${CacheManager.contains("test")}")
        
        // Test 2 : Récupérer
        val value = CacheManager.get<String>("test")
        android.util.Log.d("Test", "Cache get: $value")
        
        // Test 3 : Stats
        val stats = CacheManager.getCacheStats()
        android.util.Log.d("Test", "Cache stats: $stats")
        
        // Test 4 : Nettoyer
        CacheManager.remove("test")
        android.util.Log.d("Test", "Cache removed: ${!CacheManager.contains("test")}")
    }
}
```

---

## 10. Résultats Attendus

### Performance

- **Première requête** : 500-2000ms (réseau)
- **Requête en cache** : 1-10ms (mémoire)
- **Amélioration** : 50-200x plus rapide

### Réduction des requêtes

- **Sans cache** : 100 requêtes/jour
- **Avec cache** : 20-30 requêtes/jour
- **Réduction** : 70-80%

---

*Guide de test pour valider le système de cache de l'application Nexo*

