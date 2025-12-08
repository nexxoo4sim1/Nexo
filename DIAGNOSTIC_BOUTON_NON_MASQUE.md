# 🔍 Diagnostic : Bouton Non Masqué Après Première Activité

## 🐛 Problème Identifié

D'après les logs :
```json
{
  "activitiesUsedThisMonth": 0,  // ❌ Devrait être 1 !
  "activitiesLimit": 1,
  "activitiesRemaining": 1,      // ❌ Devrait être 0 !
  "freeActivitiesRemaining": 0
}
```

**Le backend ne met pas à jour le compteur après création d'activité !**

---

## 🔍 Causes Possibles

### 1. Backend : L'incrémentation ne se fait pas

Le backend devrait incrémenter `activitiesUsedThisMonth` dans le `SubscriptionService` après création d'activité.

**Vérifier dans le backend :**
- Le `SubscriptionLimitGuard` est-il bien appliqué sur l'endpoint `POST /activities` ?
- Le `ActivitiesService` appelle-t-il `subscriptionService.incrementActivityCount()` après création ?

### 2. Frontend : Pas de vérification des limites

Le frontend ne vérifie pas les limites pour masquer le bouton.

**Solution :** Ajouter la vérification des limites dans le frontend.

---

## ✅ Solution Immédiate : Frontend

Même si le backend a un bug, le frontend peut masquer le bouton en vérifiant les limites.

### Étape 1 : Vérifier les limites au chargement

```kotlin
// Dans HomeFeedComponents.kt ou HomeFeedScreen.kt

val canCreateActivity = remember { mutableStateOf<Boolean?>(null) }

LaunchedEffect(Unit) {
    val user = com.example.damandroid.auth.UserSession.user
    if (user?.isCoachVerified == true) {
        try {
            val token = com.example.damandroid.auth.UserSession.token
            if (token != null) {
                val response = RetrofitClient.subscriptionApiService
                    .checkLimit("Bearer $token")
                if (response.isSuccessful && response.body() != null) {
                    canCreateActivity.value = response.body()!!.canCreate
                }
            }
        } catch (e: Exception) {
            canCreateActivity.value = true // Par défaut, permettre
        }
    } else {
        canCreateActivity.value = true // Non-coach : toujours permettre
    }
}
```

### Étape 2 : Masquer le bouton si bloqué

```kotlin
// Dans le composable où le bouton est affiché

if (canCreateActivity.value != false) {
    FloatingActionButton(
        onClick = { onCreateClick?.invoke() },
        // ... style ...
    ) {
        Icon(Icons.Default.Add, "Create Activity")
    }
} else {
    // Bouton masqué ou bouton premium
    FloatingActionButton(
        onClick = { onPremium?.invoke() },
        containerColor = appColors.accentPurple
    ) {
        Icon(Icons.Default.Star, "Upgrade to Premium")
    }
}
```

### Étape 3 : Rafraîchir après création

```kotlin
// Dans CreateActivityScreen.kt ou après création réussie

LaunchedEffect(uiState.success) {
    uiState.success?.let {
        // Rafraîchir les limites
        val token = com.example.damandroid.auth.UserSession.token
        if (token != null) {
            val response = RetrofitClient.subscriptionApiService
                .checkLimit("Bearer $token")
            if (response.isSuccessful && response.body() != null) {
                canCreateActivity.value = response.body()!!.canCreate
            }
        }
    }
}
```

---

## 🔧 Correction Backend (NestJS)

### Vérifier que l'incrémentation se fait

**Dans `ActivitiesService` (backend) :**

```typescript
async create(createActivityDto: CreateActivityDto, userId: string) {
  // ... création de l'activité ...
  
  const activity = await this.activityModel.create({
    ...createActivityDto,
    creator: userId,
  });
  
  // ✅ INCRÉMENTER LE COMPTEUR APRÈS CRÉATION
  await this.subscriptionService.incrementActivityCount(userId);
  
  return activity;
}
```

**Dans `SubscriptionService` (backend) :**

```typescript
async incrementActivityCount(userId: string): Promise<void> {
  const subscription = await this.subscriptionModel.findOne({ userId });
  
  if (!subscription) {
    throw new Error('Subscription not found');
  }
  
  // Incrémenter le compteur
  subscription.activitiesUsedThisMonth += 1;
  
  // Si c'est une activité gratuite, décrémenter freeActivitiesRemaining
  if (subscription.type === 'free' && subscription.freeActivitiesRemaining > 0) {
    subscription.freeActivitiesRemaining -= 1;
  }
  
  await subscription.save();
}
```

---

## 🎯 Solution Complète : Frontend + Backend

### Frontend : Vérifier les limites

1. **Au chargement** : Vérifier `/subscriptions/check-limit`
2. **Après création** : Re-vérifier les limites
3. **Masquer le bouton** : Si `canCreate = false`

### Backend : Incrémenter le compteur

1. **Après création d'activité** : Appeler `incrementActivityCount()`
2. **Dans le guard** : Vérifier les limites avant création

---

## 📋 Checklist

### Frontend
- [ ] Ajouter vérification des limites au chargement
- [ ] Masquer le bouton si `canCreate = false`
- [ ] Rafraîchir les limites après création
- [ ] Tester : Créer activité → Vérifier que le bouton se masque

### Backend
- [ ] Vérifier que `incrementActivityCount()` est appelé après création
- [ ] Vérifier que le `SubscriptionLimitGuard` est appliqué
- [ ] Tester : Créer activité → Vérifier que `activitiesUsedThisMonth` s'incrémente

---

## 🔍 Debug

### Vérifier dans les logs backend

Après création d'activité, vérifier :
```json
{
  "activitiesUsedThisMonth": 1,  // ✅ Devrait être 1
  "activitiesRemaining": 0,      // ✅ Devrait être 0
  "freeActivitiesRemaining": 0
}
```

### Vérifier dans les logs frontend

Vérifier que `checkLimit` est appelé :
```
✅ Limit check: canCreate=false, used=1/1, freeRemaining=0
```

---

## 🎯 Résultat Attendu

**Avant :**
- `activitiesUsedThisMonth: 0` (bug backend)
- Bouton toujours visible (bug frontend)

**Après :**
- `activitiesUsedThisMonth: 1` (backend corrigé)
- Bouton masqué si `canCreate = false` (frontend corrigé)

---

**Le problème vient des deux côtés : backend (compteur) et frontend (masquage). Corrigez les deux ! 🎯**

