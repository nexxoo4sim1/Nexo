# 🔄 Changements Frontend ET Backend Nécessaires

## 📋 Réponse Rapide

**OUI, il faut des changements dans les DEUX :**

1. **Backend** : Incrémenter le compteur `activitiesUsedThisMonth` après création de session
2. **Frontend** : Vérifier les limites et masquer le bouton si bloqué

---

## 🔧 BACKEND : Changements Nécessaires

### Problème Identifié

D'après les logs, après création d'une session :
```json
{
  "activitiesUsedThisMonth": 0,  // ❌ Devrait être 1 !
  "activitiesLimit": 1,
  "activitiesRemaining": 1,       // ❌ Devrait être 0 !
  "freeActivitiesRemaining": 0
}
```

**Le backend ne met pas à jour le compteur !**

### Solution Backend

#### 1. Vérifier que `incrementActivityCount()` est appelé

**Dans `ActivitiesService` (backend NestJS) :**

```typescript
// src/activities/activities.service.ts

async create(createActivityDto: CreateActivityDto, userId: string) {
  // Vérifier les limites AVANT création (déjà fait par le guard)
  
  // Créer l'activité
  const activity = await this.activityModel.create({
    ...createActivityDto,
    creator: userId,
  });
  
  // ✅ INCRÉMENTER LE COMPTEUR APRÈS CRÉATION
  await this.subscriptionService.incrementActivityCount(userId);
  
  return activity;
}
```

#### 2. Vérifier la méthode `incrementActivityCount()`

**Dans `SubscriptionService` (backend NestJS) :**

```typescript
// src/subscriptions/subscription.service.ts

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
  
  // Recalculer activitiesRemaining
  subscription.activitiesRemaining = Math.max(
    0,
    subscription.activitiesLimit - subscription.activitiesUsedThisMonth
  );
  
  await subscription.save();
  
  this.logger.log(
    `Activity count incremented for user ${userId}: ` +
    `${subscription.activitiesUsedThisMonth}/${subscription.activitiesLimit}`
  );
}
```

#### 3. Vérifier que le Guard est appliqué

**Dans `ActivitiesController` (backend NestJS) :**

```typescript
// src/activities/activities.controller.ts

@Controller('activities')
export class ActivitiesController {
  @Post()
  @UseGuards(JwtAuthGuard, SubscriptionLimitGuard) // ✅ Guard appliqué
  async create(
    @Body() createActivityDto: CreateActivityDto,
    @CurrentUser() user: User,
  ) {
    return this.activitiesService.create(createActivityDto, user.id);
  }
}
```

#### 4. Vérifier le Guard `SubscriptionLimitGuard`

**Dans `SubscriptionLimitGuard` (backend NestJS) :**

```typescript
// src/subscriptions/guards/subscription-limit.guard.ts

@Injectable()
export class SubscriptionLimitGuard implements CanActivate {
  constructor(private subscriptionService: SubscriptionService) {}

  async canActivate(context: ExecutionContext): Promise<boolean> {
    const request = context.switchToHttp().getRequest();
    const user = request.user;

    if (!user) {
      throw new UnauthorizedException('User not authenticated');
    }

    // Vérifier les limites
    const canCreate = await this.subscriptionService.canCreateActivity(user.id);

    if (!canCreate) {
      throw new ForbiddenException(
        `Limite mensuelle atteinte (${subscription.activitiesUsedThisMonth}/${subscription.activitiesLimit} activités)`
      );
    }

    return true;
  }
}
```

---

## 📱 FRONTEND : Changements Nécessaires

### Solution Frontend

#### 1. Vérifier les limites au chargement

**Dans `HomeFeedComponents.kt` :**

```kotlin
// Vérification des limites pour les sessions
val canCreateSession = remember {
    mutableStateOf<Boolean?>(null)
}

LaunchedEffect(Unit) {
    val user = com.example.damandroid.auth.UserSession.user
    if (user?.isCoachVerified == true) {
        try {
            val token = com.example.damandroid.auth.UserSession.token
            if (token != null) {
                val response = RetrofitClient.subscriptionApiService
                    .checkLimit("Bearer $token")
                if (response.isSuccessful && response.body() != null) {
                    canCreateSession.value = response.body()!!.canCreate
                }
            }
        } catch (e: Exception) {
            canCreateSession.value = true
        }
    } else {
        canCreateSession.value = true
    }
}
```

#### 2. Masquer le bouton si bloqué

**Dans `HomeFeedComponents.kt` (ligne ~524) :**

```kotlin
// Bouton Coach Dashboard (Session)
if (isCoachVerified.value && onCoachDashboardClick != null) {
    if (canCreateSession.value != false) {
        // Afficher le bouton normal
        FloatingActionButton(
            onClick = { onCoachDashboardClick.invoke() },
            // ...
        ) {
            Icon(Icons.Default.FitnessCenter, "Create Session")
        }
    } else {
        // Masquer ou afficher bouton premium
        FloatingActionButton(
            onClick = { onPremium?.invoke() },
            containerColor = appColors.accentPurple
        ) {
            Icon(Icons.Default.Star, "Upgrade to Premium")
        }
    }
}
```

#### 3. Rafraîchir après création

**Dans `CreateSessionScreen.kt` :**

```kotlin
LaunchedEffect(uiState.success) {
    if (uiState.success) {
        // Session créée → Rafraîchir les limites
        // Le HomeFeedScreen se rafraîchira automatiquement
    }
}
```

---

## 🔄 Pourquoi les Deux sont Nécessaires

### Backend (Sécurité)
- ✅ **Protège** l'API : Empêche la création même si le frontend a un bug
- ✅ **Incrémente** le compteur : Met à jour `activitiesUsedThisMonth`
- ✅ **Vérifie** les limites : Le guard bloque si limite atteinte

### Frontend (UX)
- ✅ **Masque** le bouton : Évite les clics inutiles
- ✅ **Affiche** un message : Redirige vers Premium
- ✅ **Améliore** l'expérience : L'utilisateur ne voit pas d'erreur 403

---

## 📋 Checklist Complète

### Backend
- [ ] Vérifier que `incrementActivityCount()` est appelé après création
- [ ] Vérifier que `SubscriptionLimitGuard` est appliqué sur `POST /activities`
- [ ] Tester : Créer session → Vérifier que `activitiesUsedThisMonth` s'incrémente
- [ ] Tester : Créer 2ème session → Vérifier que l'API retourne 403

### Frontend
- [ ] Ajouter vérification des limites au chargement
- [ ] Masquer le bouton session si `canCreate = false`
- [ ] Afficher bouton alternatif (étoile) pour Premium
- [ ] Rafraîchir les limites après création
- [ ] Tester : Créer session → Vérifier que le bouton se masque

---

## 🎯 Ordre d'Implémentation Recommandé

### 1. Backend d'abord (Sécurité)
1. Vérifier que `incrementActivityCount()` est appelé
2. Tester avec Postman/curl : Vérifier que le compteur s'incrémente
3. Vérifier que le guard bloque correctement

### 2. Frontend ensuite (UX)
1. Ajouter vérification des limites
2. Masquer le bouton si bloqué
3. Tester : Le bouton se masque après première session

---

## 🔍 Debug

### Vérifier Backend

**Après création de session, vérifier dans MongoDB :**
```javascript
db.subscriptions.findOne({ userId: "..." })
// Vérifier : activitiesUsedThisMonth devrait être 1
```

**Vérifier l'endpoint :**
```bash
GET /subscriptions/check-limit
# Devrait retourner : { "canCreate": false, "activitiesUsed": 1, "activitiesLimit": 1 }
```

### Vérifier Frontend

**Dans les logs Android :**
```
✅ Session limit check: canCreate=false, used=1/1, freeRemaining=0
```

**Vérifier que le bouton est masqué :**
- Le bouton Coach Dashboard (FitnessCenter) ne doit pas apparaître
- Ou le bouton étoile (Star) doit apparaître à la place

---

## ✅ Résultat Final

**Backend :**
- ✅ Compteur incrémenté : `activitiesUsedThisMonth = 1`
- ✅ Guard bloque : Retourne 403 si limite atteinte
- ✅ API sécurisée : Impossible de contourner

**Frontend :**
- ✅ Bouton masqué : Si `canCreate = false`
- ✅ Bouton alternatif : Redirige vers Premium
- ✅ Meilleure UX : Pas d'erreur 403 visible

---

## 📝 Notes Importantes

1. **Backend = Sécurité** : Même si le frontend a un bug, le backend protège
2. **Frontend = UX** : Améliore l'expérience utilisateur
3. **Les deux sont nécessaires** : Backend pour la sécurité, Frontend pour l'UX

---

**Les deux doivent être modifiés pour une solution complète ! 🎯**

