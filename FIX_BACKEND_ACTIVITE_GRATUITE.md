# 🔧 Fix Backend : Activités Normales Toujours Gratuites

## 🐛 Problème

Le backend bloque **toutes** les créations d'activités, même les activités normales (gratuites).

**Logs :**
```
403 - "Vous avez utilisé votre activité gratuite. Passez à Premium pour créer plus d'activités."
```

**Comportement attendu :**
- ✅ **Activités normales** (`price = null`) : Toujours gratuites, pas de limite
- ❌ **Sessions** (`price != null`) : Limitées (1 gratuite, puis Premium)

---

## ✅ Solution Backend

### Le Guard doit différencier Activités vs Sessions

**Dans `SubscriptionLimitGuard` (backend NestJS) :**

```typescript
// src/subscriptions/guards/subscription-limit.guard.ts

@Injectable()
export class SubscriptionLimitGuard implements CanActivate {
  constructor(private subscriptionService: SubscriptionService) {}

  async canActivate(context: ExecutionContext): Promise<boolean> {
    const request = context.switchToHttp().getRequest();
    const user = request.user;
    const body = request.body; // Le body de la requête POST

    if (!user) {
      throw new UnauthorizedException('User not authenticated');
    }

    // ✅ DIFFÉRENCIER : Activité normale vs Session
    const price = body?.price;
    
    // Si price est null ou 0 → Activité normale (gratuite, pas de limite)
    if (price == null || price === 0) {
      // Activité normale : Toujours autorisée
      return true;
    }
    
    // Si price > 0 → Session (avec limite)
    // Vérifier les limites seulement pour les sessions
    const canCreate = await this.subscriptionService.canCreateActivity(user.id);

    if (!canCreate) {
      const subscription = await this.subscriptionService.getUserSubscription(user.id);
      throw new ForbiddenException(
        `Limite mensuelle atteinte (${subscription.activitiesUsedThisMonth}/${subscription.activitiesLimit} activités). ` +
        `Passez à Premium pour créer plus de sessions.`
      );
    }

    return true;
  }
}
```

### Alternative : Vérifier dans le Service

**Dans `ActivitiesService` (backend NestJS) :**

```typescript
// src/activities/activities.service.ts

async create(createActivityDto: CreateActivityDto, userId: string) {
  // ✅ DIFFÉRENCIER : Activité normale vs Session
  const isSession = createActivityDto.price != null && createActivityDto.price > 0;
  
  if (isSession) {
    // Session : Vérifier les limites AVANT création
    const canCreate = await this.subscriptionService.canCreateActivity(userId);
    if (!canCreate) {
      const subscription = await this.subscriptionService.getUserSubscription(userId);
      throw new ForbiddenException(
        `Limite mensuelle atteinte (${subscription.activitiesUsedThisMonth}/${subscription.activitiesLimit} sessions). ` +
        `Passez à Premium pour créer plus de sessions.`
      );
    }
  }
  
  // Créer l'activité
  const activity = await this.activityModel.create({
    ...createActivityDto,
    creator: userId,
  });
  
  // ✅ INCRÉMENTER LE COMPTEUR SEULEMENT POUR LES SESSIONS
  if (isSession) {
    await this.subscriptionService.incrementActivityCount(userId);
  }
  
  return activity;
}
```

---

## 🔄 Solution Frontend (Alternative)

Si vous ne pouvez pas modifier le backend immédiatement, le frontend peut différencier :

**Dans `CreateActivityScreen.kt` :**

```kotlin
// Les activités normales n'ont pas de price
// Donc on ne vérifie pas les limites pour les activités normales

// Dans CreateActivityViewModel.kt
fun onSubmit() {
    val currentState = _uiState.value
    
    // ✅ Activité normale : price = null → Pas de vérification de limite
    // ✅ Session : price != null → Vérification de limite (déjà fait par le backend)
    
    viewModelScope.launch {
        _uiState.update { it.copy(isLoading = true, error = null) }
        runCatching {
            createActivity(currentState.toForm())
        }.onSuccess { result ->
            // ...
        }.onFailure { throwable ->
            // ...
        }
    }
}
```

**Mais le problème est dans le backend !** Le guard bloque tout.

---

## 📋 Checklist Backend

- [ ] Modifier `SubscriptionLimitGuard` pour vérifier `price`
- [ ] Si `price == null` → Autoriser (activité normale)
- [ ] Si `price > 0` → Vérifier les limites (session)
- [ ] Modifier `incrementActivityCount()` pour ne s'appliquer qu'aux sessions
- [ ] Tester : Créer activité normale (`price = null`) → Devrait réussir
- [ ] Tester : Créer session (`price > 0`) → Devrait vérifier les limites

---

## 🎯 Résultat Attendu

**Avant :**
- ❌ Toutes les créations sont bloquées (même activités normales)

**Après :**
- ✅ Activités normales (`price = null`) : Toujours autorisées
- ✅ Sessions (`price > 0`) : Limitées selon le plan

---

## 📝 Notes

1. **Différenciation** : `price == null` = Activité normale, `price > 0` = Session
2. **Backend** : Le guard doit vérifier `price` avant de bloquer
3. **Frontend** : Pas de changement nécessaire si le backend est corrigé

---

**Le backend doit être modifié pour autoriser les activités normales ! 🔧**

