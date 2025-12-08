# 🔧 Correction du Problème de Timezone pour les Activités Passées

## 🐛 Problème Identifié

D'après la capture d'écran et les logs :

**Dans l'app mobile** (heure locale, probablement GMT+1 pour la Tunisie) :
- "test2": **12:37 AM** (00:37)
- "test1": **12:27 AM** (00:27)
- "test": **6:49 PM** (18:49)

**Dans les logs backend** (UTC) :
- "test2": `time=2025-11-30T23:37:00.000Z` (23:37 UTC)
- "test1": `time=2025-11-30T23:27:00.000Z` (23:27 UTC)
- "test": `time=2025-11-30T17:49:00.000Z` (17:49 UTC)

**Conversion timezone** :
- 23:37 UTC = **00:37 GMT+1** (minuit 37) ✅ correspond à "12:37 AM"
- 23:27 UTC = **00:27 GMT+1** (minuit 27) ✅ correspond à "12:27 AM"
- 17:49 UTC = **18:49 GMT+1** (6:49 PM) ✅ correspond à "6:49 PM"

## ❌ Le Problème

Si l'utilisateur regarde l'app à **00:03 AM** (minuit 3) en heure locale :
- **12:37 AM** (00:37) = **34 minutes dans le futur** → Ne devrait PAS être filtrée ✅
- **12:27 AM** (00:27) = **24 minutes dans le futur** → Ne devrait PAS être filtrée ✅

**MAIS** si l'utilisateur regarde l'app à **00:40 AM** (minuit 40) :
- **12:37 AM** (00:37) = **3 minutes dans le passé** → Devrait être filtrée ❌
- **12:27 AM** (00:27) = **13 minutes dans le passé** → Devrait être filtrée ❌

Le problème est que :
1. **Le backend compare en UTC** : `now = 2025-11-30T00:03:00.008Z` (UTC)
2. **Les activités sont en UTC** : `23:37 UTC` est **déjà passé** par rapport à `00:03 UTC`
3. **Mais l'utilisateur voit l'heure locale** : `00:37` (GMT+1) qui est **dans le futur**

## ✅ Solution : Comparer en Timezone Local

### Option 1 : Corriger le Frontend (RECOMMANDÉ)

Le frontend doit comparer les dates en utilisant le **timezone local** de l'utilisateur :

```kotlin
// Dans HomeFeedRemoteDataSourceImpl.kt
val now = java.time.Instant.now()
val userZoneId = java.time.ZoneId.systemDefault() // Timezone de l'utilisateur
val nowLocal = now.atZone(userZoneId)

val activeActivities = allActivities.filter { activity ->
    // Vérifier si l'activité n'est pas marquée comme terminée
    if (activity.isCompleted == true) {
        android.util.Log.d("HomeFeedRemoteDataSource", "Activity ${activity.getActivityId()} is completed, filtering out")
        return@filter false
    }
    
    // ✅ Vérifier si l'activité est passée en timezone LOCAL
    try {
        val activityDateTime = if (activity.time.isNotEmpty()) {
            java.time.Instant.parse(activity.time)
        } else if (activity.date.isNotEmpty()) {
            java.time.Instant.parse(activity.date)
        } else {
            null
        }
        
        if (activityDateTime != null) {
            // Convertir en timezone local pour la comparaison
            val activityLocal = activityDateTime.atZone(userZoneId)
            
            // Comparer en timezone local
            if (activityLocal.isBefore(nowLocal)) {
                android.util.Log.d("HomeFeedRemoteDataSource", "Activity ${activity.getActivityId()} is past (local: ${activityLocal.toLocalTime()}), filtering out")
                return@filter false
            }
        }
    } catch (e: Exception) {
        android.util.Log.w("HomeFeedRemoteDataSource", "Error parsing activity date/time: ${e.message}")
    }
    
    true
}
```

### Option 2 : Corriger le Backend Cron Job

Le cron job backend doit aussi comparer en timezone local (ou utiliser le timezone de l'activité) :

```typescript
// Dans activities-cron.service.ts
@Cron(CronExpression.EVERY_MINUTE)
async checkAndCompletePastActivities() {
  const now = new Date();
  const nowUTC = now.toISOString();
  
  // Récupérer toutes les activités non complétées
  const activities = await this.activityModel.find({
    isCompleted: { $ne: true }
  }).populate('creator', 'name').exec();

  for (const activity of activities) {
    try {
      const activityDateTime = new Date(activity.time);
      
      // ✅ Comparer en UTC (car les dates sont stockées en UTC)
      // Si l'activité est passée en UTC, elle est passée partout
      if (activityDateTime < now) {
        // Marquer comme complétée
        activity.isCompleted = true;
        await activity.save();
        // ... envoyer notifications
      }
    } catch (e) {
      this.logger.error(`Error processing activity ${activity._id}: ${e.message}`);
    }
  }
}
```

## 🎯 Explication du Problème

**Scénario** : Il est **00:40 AM** (minuit 40) en heure locale (GMT+1)

1. **Backend (UTC)** :
   - `now = 2025-11-29T23:40:00.000Z` (23:40 UTC = 00:40 GMT+1)
   - `activity.time = 2025-11-30T23:37:00.000Z` (23:37 UTC)
   - Comparaison : `23:37 UTC < 23:40 UTC` ? **NON** (23:37 est dans le futur)
   - ❌ Le backend ne marque PAS l'activité comme passée

2. **Frontend (GMT+1)** :
   - `now = 00:40` (GMT+1)
   - `activity.time = 23:37 UTC = 00:37 GMT+1`
   - Comparaison : `00:37 < 00:40` ? **OUI** (00:37 est dans le passé)
   - ✅ Le frontend devrait filtrer l'activité

**Le problème** : Le frontend compare en UTC au lieu de comparer en timezone local !

## ✅ Correction à Appliquer

### Dans `HomeFeedRemoteDataSourceImpl.kt` :

```kotlin
// ✅ CORRIGER : Utiliser le timezone local pour la comparaison
val now = java.time.Instant.now()
val userZoneId = java.time.ZoneId.systemDefault()
val nowLocal = now.atZone(userZoneId)

val activeActivities = allActivities.filter { activity ->
    if (activity.isCompleted == true) return@filter false
    
    try {
        val activityDateTime = if (activity.time.isNotEmpty()) {
            java.time.Instant.parse(activity.time)
        } else if (activity.date.isNotEmpty()) {
            java.time.Instant.parse(activity.date)
        } else {
            null
        }
        
        if (activityDateTime != null) {
            // ✅ Convertir en timezone local
            val activityLocal = activityDateTime.atZone(userZoneId)
            
            // ✅ Comparer en timezone local
            if (activityLocal.isBefore(nowLocal)) {
                android.util.Log.d("HomeFeedRemoteDataSource", 
                    "Activity ${activity.getActivityId()} is past (local: ${activityLocal.toLocalTime()}, now: ${nowLocal.toLocalTime()}), filtering out")
                return@filter false
            }
        }
    } catch (e: Exception) {
        android.util.Log.w("HomeFeedRemoteDataSource", "Error parsing activity date/time: ${e.message}")
    }
    
    true
}
```

## 🧪 Test

1. **Créer une activité avec une heure passée** (ex: 00:30 AM si on est à 00:40 AM)
2. **Vérifier que le frontend la filtre** correctement
3. **Vérifier que le backend la marque comme complétée** au prochain cycle du cron job

## 📝 Notes Importantes

1. **Les dates sont stockées en UTC** dans MongoDB (correct)
2. **L'affichage utilise le timezone local** (correct)
3. **La comparaison doit aussi utiliser le timezone local** (à corriger)

## ✅ Checklist

- [ ] Corriger `HomeFeedRemoteDataSourceImpl.kt` pour comparer en timezone local
- [ ] Tester avec une activité passée
- [ ] Vérifier que les activités passées sont filtrées correctement
- [ ] Vérifier que le backend marque les activités passées comme complétées

