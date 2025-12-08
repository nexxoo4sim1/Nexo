# 📘 Guide Backend NestJS - Filtrer les Activités par Prix

## 🎯 Vue d'Ensemble

Ce guide explique comment ajouter des endpoints backend pour filtrer les activités directement depuis MongoDB, au lieu de filtrer côté client Android.

---

## 🏗️ Avantages

- ✅ **Performance** : Moins de données transférées sur le réseau
- ✅ **Efficacité** : Filtrage au niveau de la base de données
- ✅ **Scalabilité** : Meilleure gestion avec beaucoup d'activités
- ✅ **Sécurité** : Logique métier centralisée côté serveur

---

## 📋 Modifications Backend

### 1️⃣ Modifier le Service (`activities.service.ts`)

Ajoutez des méthodes pour filtrer par prix :

```typescript
// Dans activities.service.ts

/**
 * Récupérer uniquement les sessions de coach (avec prix)
 */
async findCoachSessions(visibility?: string): Promise<Activity[]> {
  const query: any = {
    price: { $exists: true, $gt: 0 },
    isCompleted: false
  };
  
  if (visibility) {
    query.visibility = visibility;
  }
  
  return this.activityModel
    .find(query)
    .populate('creator', 'name email profileImageUrl')
    .sort({ createdAt: -1 })
    .exec();
}

/**
 * Récupérer uniquement les activités individuelles (sans prix)
 */
async findIndividualActivities(visibility?: string): Promise<Activity[]> {
  const query: any = {
    $or: [
      { price: { $exists: false } },
      { price: null },
      { price: 0 }
    ],
    isCompleted: false
  };
  
  if (visibility) {
    query.visibility = visibility;
  }
  
  return this.activityModel
    .find(query)
    .populate('creator', 'name email profileImageUrl')
    .sort({ createdAt: -1 })
    .exec();
}
```

### 2️⃣ Modifier le Contrôleur (`activities.controller.ts`)

Ajoutez les nouveaux endpoints :

```typescript
// Dans activities.controller.ts

/**
 * GET /activities/coach-sessions
 * Récupère uniquement les sessions de coach (avec prix)
 */
@Get('coach-sessions')
async getCoachSessions(
  @Query('visibility') visibility?: string
): Promise<Activity[]> {
  return this.activitiesService.findCoachSessions(visibility);
}

/**
 * GET /activities/individual
 * Récupère uniquement les activités individuelles (sans prix)
 */
@Get('individual')
async getIndividualActivities(
  @Query('visibility') visibility?: string
): Promise<Activity[]> {
  return this.activitiesService.findIndividualActivities(visibility);
}
```

### 3️⃣ Exemple de Requêtes

#### Récupérer toutes les sessions de coach publiques :
```http
GET /activities/coach-sessions?visibility=public
```

#### Récupérer toutes les activités individuelles publiques :
```http
GET /activities/individual?visibility=public
```

---

## 📱 Modifications Android

### Modifier `ActivityApiService.kt`

```kotlin
/**
 * Récupérer uniquement les sessions de coach (avec prix)
 * GET /activities/coach-sessions?visibility=public
 */
@GET("activities/coach-sessions")
suspend fun getCoachSessions(
    @Query("visibility") visibility: String? = null
): Response<List<ActivityResponse>>

/**
 * Récupérer uniquement les activités individuelles (sans prix)
 * GET /activities/individual?visibility=public
 */
@GET("activities/individual")
suspend fun getIndividualActivities(
    @Query("visibility") visibility: String? = null
): Response<List<ActivityResponse>>
```

### Modifier `HomeFeedRemoteDataSourceImpl.kt`

```kotlin
override suspend fun fetchHomeFeed(): HomeFeedDto {
    return try {
        // Récupérer les activités publiques (toutes)
        val publicResponse = activityApiService.getActivities(visibility = "public")
        
        // ... code existant ...
    } catch (e: Exception) {
        throw e
    }
}

/**
 * Nouvelle méthode pour récupérer uniquement les sessions de coach
 */
suspend fun fetchCoachSessions(): HomeFeedDto {
    return try {
        val response = activityApiService.getCoachSessions(visibility = "public")
        
        if (response.isSuccessful) {
            val activities = response.body()?.map { it.toHomeActivityDto() } ?: emptyList()
            HomeFeedDto(
                activities = activities,
                sportCategories = getSportCategories()
            )
        } else {
            throw Exception("Failed to fetch coach sessions: ${response.code()}")
        }
    } catch (e: Exception) {
        throw e
    }
}

/**
 * Nouvelle méthode pour récupérer uniquement les activités individuelles
 */
suspend fun fetchIndividualActivities(): HomeFeedDto {
    return try {
        val response = activityApiService.getIndividualActivities(visibility = "public")
        
        if (response.isSuccessful) {
            val activities = response.body()?.map { it.toHomeActivityDto() } ?: emptyList()
            HomeFeedDto(
                activities = activities,
                sportCategories = getSportCategories()
            )
        } else {
            throw Exception("Failed to fetch individual activities: ${response.code()}")
        }
    } catch (e: Exception) {
        throw e
    }
}
```

### Modifier `HomeFeedComponents.kt`

Au lieu de filtrer côté client, utilisez directement les endpoints :

```kotlin
// Pour l'onglet "Coach"
when (state.activityTypeFilter) {
    ActivityTypeFilter.COACH -> {
        // Appeler fetchCoachSessions() au lieu de filtrer
        // Les données sont déjà filtrées depuis MongoDB
    }
    ActivityTypeFilter.INDIVIDUAL -> {
        // Appeler fetchIndividualActivities() au lieu de filtrer
        // Les données sont déjà filtrées depuis MongoDB
    }
}
```

---

## 🔍 Requêtes MongoDB

### Sessions de Coach (avec prix)
```javascript
db.activities.find({
  price: { $exists: true, $gt: 0 },
  visibility: "public",
  isCompleted: false
})
```

### Activités Individuelles (sans prix)
```javascript
db.activities.find({
  $or: [
    { price: { $exists: false } },
    { price: null },
    { price: 0 }
  ],
  visibility: "public",
  isCompleted: false
})
```

---

## ✅ Avantages de cette Approche

1. **Performance** : Moins de données transférées
2. **Efficacité** : Filtrage au niveau MongoDB (index possible)
3. **Scalabilité** : Fonctionne bien avec beaucoup d'activités
4. **Maintenabilité** : Logique centralisée côté serveur

---

## 📝 Notes

- Les activités sont toujours stockées dans MongoDB avec le champ `price`
- Le filtrage peut se faire côté backend OU côté client
- L'approche backend est recommandée pour de meilleures performances

