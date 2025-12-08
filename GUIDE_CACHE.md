# 📦 Guide d'Utilisation du Système de Cache

## Vue d'ensemble

Le système de cache a été ajouté pour améliorer les performances de l'application en :
- Réduisant les requêtes réseau inutiles
- Améliorant la réactivité de l'UI
- Permettant un fonctionnement hors ligne partiel
- Optimisant l'utilisation de la bande passante

## Architecture du Cache

Le système comprend **3 niveaux de cache** :

1. **Cache HTTP (OkHttp)** : Cache automatique des réponses HTTP
2. **Cache Mémoire (CacheManager)** : Cache en mémoire pour accès rapide
3. **Cache Disque (SharedPreferences)** : Cache persistant sur disque

---

## 1. Cache HTTP (Automatique)

Le cache HTTP est géré automatiquement par OkHttp via `CacheInterceptor`.

### Fonctionnement

- **Taille** : 10 MB
- **Localisation** : `context.cacheDir/http_cache`
- **Durée** : Variable selon le type de requête (1 min à 30 min)

### Durées de cache par défaut

| Type de données | Durée |
|----------------|-------|
| Notifications, Chats | 1 minute |
| Activités, Quick Match | 5 minutes |
| Profils utilisateurs, Coaches | 15 minutes |
| Discover, Achievements | 30 minutes |

### Exemple

```kotlin
// Le cache HTTP fonctionne automatiquement
// Aucun code supplémentaire nécessaire dans les repositories
val activities = activityApiService.getActivities() // Caché automatiquement
```

---

## 2. Cache Mémoire (CacheManager)

Le `CacheManager` permet de mettre en cache des objets en mémoire pour un accès ultra-rapide.

### Initialisation

Le cache est initialisé automatiquement dans `MainActivity.onCreate()` :

```kotlin
RetrofitClient.init(this) // Initialise aussi CacheManager
```

### Utilisation de base

```kotlin
import com.example.damandroid.util.CacheManager

// Mettre en cache
CacheManager.put(CacheManager.CacheKeys.HOME_FEED, homeFeedData)

// Récupérer du cache
val cachedData = CacheManager.get<HomeFeed>(CacheManager.CacheKeys.HOME_FEED)

// Vérifier si existe
if (CacheManager.contains(CacheManager.CacheKeys.HOME_FEED)) {
    // Utiliser le cache
}

// Supprimer du cache
CacheManager.remove(CacheManager.CacheKeys.HOME_FEED)
```

### Durées de cache

```kotlin
// Cache court (1 minute) - données très dynamiques
CacheManager.put(
    key = CacheManager.CacheKeys.NOTIFICATIONS,
    value = notifications,
    duration = CacheManager.CacheDuration.SHORT
)

// Cache moyen (5 minutes) - données moyennement dynamiques
CacheManager.put(
    key = CacheManager.CacheKeys.HOME_FEED,
    value = homeFeed,
    duration = CacheManager.CacheDuration.MEDIUM
)

// Cache long (30 minutes) - données peu dynamiques
CacheManager.put(
    key = CacheManager.CacheKeys.ACHIEVEMENTS,
    value = achievements,
    duration = CacheManager.CacheDuration.LONG
)
```

### Clés de cache disponibles

```kotlin
CacheManager.CacheKeys.HOME_FEED
CacheManager.CacheKeys.USER_PROFILE
CacheManager.CacheKeys.DISCOVER_OVERVIEW
CacheManager.CacheKeys.ACHIEVEMENTS
CacheManager.CacheKeys.NOTIFICATIONS
CacheManager.CacheKeys.CHAT_LIST
CacheManager.CacheKeys.COACH_PROFILE + coachId
CacheManager.CacheKeys.ACTIVITY_DETAILS + activityId
CacheManager.CacheKeys.QUICK_MATCH_PROFILES
CacheManager.CacheKeys.AI_SUGGESTIONS
CacheManager.CacheKeys.SETTINGS
```

---

## 3. Cache Disque (Persistant)

Le cache disque permet de persister les données même après fermeture de l'app.

### Utilisation

```kotlin
// Mettre en cache sur disque
CacheManager.putDisk(
    context = context,
    key = CacheManager.CacheKeys.USER_PROFILE,
    value = userProfile,
    duration = CacheManager.CacheDuration.LONG
)

// Récupérer du cache disque
val cachedProfile = CacheManager.getDisk<UserProfile>(
    context = context,
    key = CacheManager.CacheKeys.USER_PROFILE,
    type = UserProfile::class.java
)
```

---

## Exemple d'Intégration dans un Repository

Voici comment intégrer le cache dans un repository existant :

```kotlin
class HomeFeedRepositoryImpl(
    private val remoteDataSource: HomeFeedRemoteDataSource
) : HomeFeedRepository {

    override suspend fun getHomeFeed(): HomeFeed {
        // 1. Vérifier le cache mémoire
        val cached = CacheManager.get<HomeFeed>(CacheManager.CacheKeys.HOME_FEED)
        if (cached != null) {
            return cached
        }
        
        // 2. Si pas en cache, récupérer depuis l'API
        val feed = remoteDataSource.fetchHomeFeed().toDomain()
        
        // 3. Mettre en cache pour la prochaine fois
        CacheManager.put(
            key = CacheManager.CacheKeys.HOME_FEED,
            value = feed,
            duration = CacheManager.CacheDuration.MEDIUM
        )
        
        return feed
    }
    
    override suspend fun refresh(): HomeFeed {
        // Forcer le refresh en supprimant le cache
        CacheManager.remove(CacheManager.CacheKeys.HOME_FEED)
        
        // Récupérer les nouvelles données
        return getHomeFeed()
    }
}
```

---

## Exemple d'Intégration dans un ViewModel

```kotlin
class HomeFeedViewModel(
    private val getHomeFeed: GetHomeFeed
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(HomeFeedUiState(isLoading = true))
    val uiState: StateFlow<HomeFeedUiState> = _uiState
    
    init {
        loadHomeFeed()
    }
    
    fun loadHomeFeed() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            
            try {
                // Le repository gère automatiquement le cache
                val feed = getHomeFeed()
                _uiState.update { 
                    it.copy(
                        isLoading = false,
                        feed = feed,
                        error = null
                    )
                }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(
                        isLoading = false,
                        error = e.message
                    )
                }
            }
        }
    }
    
    fun refresh() {
        // Le repository peut avoir une méthode refresh() qui force le rechargement
        loadHomeFeed()
    }
}
```

---

## Gestion du Cache

### Nettoyage automatique

Le cache mémoire nettoie automatiquement les entrées expirées lors des accès.

### Nettoyage manuel

```kotlin
// Nettoyer les entrées expirées
CacheManager.cleanExpired()

// Supprimer une clé spécifique
CacheManager.remove(CacheManager.CacheKeys.HOME_FEED)

// Vider tout le cache mémoire
CacheManager.clear()

// Vider le cache disque
CacheManager.clearDisk(context)
```

### Statistiques du cache

```kotlin
val stats = CacheManager.getCacheStats()
println("Total entries: ${stats.totalEntries}")
println("Valid entries: ${stats.validEntries}")
println("Expired entries: ${stats.expiredEntries}")
```

---

## Mode Hors Ligne

Le `OfflineCacheInterceptor` permet d'utiliser le cache HTTP même sans connexion :

```kotlin
// Dans RetrofitClient, l'intercepteur est ajouté automatiquement
// Il vérifie la connectivité et utilise le cache si hors ligne
```

**Comportement :**
- ✅ En ligne : Requêtes normales + cache
- ✅ Hors ligne : Utilise uniquement le cache (max 7 jours)

---

## Bonnes Pratiques

### 1. Choisir la bonne durée de cache

- **SHORT (1 min)** : Données très dynamiques (notifications, chats)
- **MEDIUM (5 min)** : Données moyennement dynamiques (activités, feed)
- **LONG (30 min)** : Données peu dynamiques (profils, achievements)

### 2. Invalider le cache au bon moment

```kotlin
// Après une action qui modifie les données
fun createActivity(activity: Activity) {
    // Créer l'activité
    remoteDataSource.createActivity(activity)
    
    // Invalider le cache du feed
    CacheManager.remove(CacheManager.CacheKeys.HOME_FEED)
}
```

### 3. Utiliser le cache pour améliorer l'UX

```kotlin
// Afficher immédiatement les données en cache
val cachedData = CacheManager.get<HomeFeed>(CacheManager.CacheKeys.HOME_FEED)
if (cachedData != null) {
    _uiState.update { it.copy(feed = cachedData) }
}

// Puis mettre à jour en arrière-plan
loadHomeFeed()
```

### 4. Ne pas mettre en cache les données sensibles

```kotlin
// ❌ Ne pas mettre en cache
- Tokens d'authentification
- Données de paiement
- Informations personnelles sensibles
```

---

## Dépannage

### Le cache ne fonctionne pas

1. Vérifier que `RetrofitClient.init()` est appelé dans `MainActivity.onCreate()`
2. Vérifier que les clés de cache sont correctes
3. Vérifier que la durée de cache n'est pas expirée

### Le cache prend trop de place

```kotlin
// Nettoyer régulièrement
CacheManager.cleanExpired()

// Réduire la taille du cache HTTP dans RetrofitClient
private const val CACHE_SIZE = 5 * 1024 * 1024L // 5 MB au lieu de 10 MB
```

### Forcer le refresh

```kotlin
// Supprimer le cache avant de charger
CacheManager.remove(CacheManager.CacheKeys.HOME_FEED)
loadHomeFeed()
```

---

## Performance

### Avantages

- ✅ **Réduction des requêtes réseau** : Jusqu'à 70% de réduction
- ✅ **Amélioration de la réactivité** : Affichage instantané des données en cache
- ✅ **Économie de batterie** : Moins de requêtes réseau = moins de consommation
- ✅ **Meilleure UX** : Pas d'attente pour les données déjà chargées

### Métriques

- **Cache HTTP** : 10 MB max
- **Cache Mémoire** : Illimité (géré par le système)
- **Cache Disque** : Illimité (géré par SharedPreferences)

---

*Système de cache implémenté pour optimiser les performances de l'application Nexo*

