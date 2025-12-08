# 🔍 Comment Fonctionne le Système de Permissions Coach

## 📋 Vue d'ensemble

Ce document explique en détail comment fonctionne le système de permissions pour les coachs vérifiés, depuis la vérification jusqu'à la création d'activités avec limites.

---

## 🎯 Concept Principal

**Le système permet aux coachs vérifiés de créer des activités/sessions avec des limites selon leur type d'abonnement :**
- **FREE** : 1 activité gratuite
- **PREMIUM_NORMAL** : 5 activités par mois
- **PREMIUM_GOLD** : 10 activités par mois
- **PREMIUM_PLATINUM** : Activités illimitées

---

## 🔄 Flux Complet du Système

### 1️⃣ Vérification du Coach

```
┌─────────────────────────────────────────────────────────┐
│  ÉTAPE 1 : Coach demande la vérification                 │
└─────────────────────────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────┐
│  Backend vérifie le coach (AI ou manuel)                │
│  └─ isCoachVerified = true                               │
└─────────────────────────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────┐
│  Subscription FREE créée automatiquement                 │
│  └─ freeActivitiesRemaining = 1                          │
│  └─ activitiesUsedThisMonth = 0                         │
│  └─ type = "free"                                        │
└─────────────────────────────────────────────────────────┘
```

**Code Backend :**
```typescript
// Quand un coach est vérifié, une subscription FREE est créée automatiquement
async initializeCoachSubscription(userId: string) {
  const subscription = new Subscription({
    userId,
    type: SubscriptionType.FREE,
    status: SubscriptionStatus.ACTIVE,
    isCoachVerified: true,
    freeActivitiesRemaining: 1, // 1 activité gratuite
    activitiesUsedThisMonth: 0
  });
  return subscription.save();
}
```

---

### 2️⃣ Affichage du FloatingActionButton

```
┌─────────────────────────────────────────────────────────┐
│  Android : MainHomeScreen s'affiche                     │
└─────────────────────────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────┐
│  Vérification : UserSession.user?.isCoachVerified       │
│  └─ Si true → Afficher FAB                              │
│  └─ Si false → Cacher FAB                                │
└─────────────────────────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────┐
│  FloatingActionButton visible                            │
│  └─ Icône : FitnessCenter (dumbbell)                    │
│  └─ Couleur : accentPurple                              │
└─────────────────────────────────────────────────────────┘
```

**Code Android :**
```kotlin
// Dans MainHomeScreen
LaunchedEffect(Unit) {
    val user = UserSession.user
    isCoachVerified.value = user?.isCoachVerified == true
}

if (isCoachVerified.value) {
    FloatingActionButton(
        onClick = { overlay = OverlayScreen.SubscriptionPlans },
        containerColor = appColors.accentPurple
    ) {
        Icon(Icons.Default.FitnessCenter, "Plans")
    }
}
```

---

### 3️⃣ Clic sur le FAB → Affichage des Plans

```
┌─────────────────────────────────────────────────────────┐
│  Utilisateur clique sur le FAB                          │
└─────────────────────────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────┐
│  SubscriptionPlansScreen s'affiche                       │
└─────────────────────────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────┐
│  ViewModel charge les plans                              │
│  └─ GET /subscriptions/plans                            │
└─────────────────────────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────┐
│  Backend retourne :                                      │
│  └─ plans[] : Liste de tous les plans                    │
│  └─ currentPlan : Plan actuel (si existe)              │
└─────────────────────────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────┐
│  Affichage des cartes de plans                           │
│  └─ FREE (gratuit)                                       │
│  └─ PREMIUM_NORMAL (9.99€)                               │
│  └─ PREMIUM_GOLD (19.99€) - Populaire                   │
│  └─ PREMIUM_PLATINUM (29.99€)                           │
└─────────────────────────────────────────────────────────┘
```

**Code Backend - Endpoint :**
```typescript
@Get('plans')
async getPlans(@Request() req): Promise<SubscriptionPlansResponseDto> {
  const plans = await this.subscriptionService.getAvailablePlans();
  let currentPlan: SubscriptionResponseDto | undefined;
  
  try {
    currentPlan = await this.subscriptionService.getSubscriptionResponse(req.user.userId);
  } catch (error) {
    // Pas de subscription active, c'est normal
  }

  return { plans, currentPlan };
}
```

---

### 4️⃣ Vérification des Limites Avant Création d'Activité

```
┌─────────────────────────────────────────────────────────┐
│  Coach veut créer une activité                          │
│  └─ POST /activities                                    │
└─────────────────────────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────┐
│  SubscriptionLimitGuard s'exécute                        │
│  └─ Vérifie si le coach peut créer                      │
└─────────────────────────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────┐
│  SubscriptionService.checkActivityLimit()                │
│                                                           │
│  1. Récupère la subscription active                     │
│  2. Vérifie si compteur mensuel doit être réinitialisé  │
│  3. Vérifie les activités gratuites restantes           │
│  4. Vérifie la limite mensuelle                         │
└─────────────────────────────────────────────────────────┘
                        │
        ┌───────────────┴───────────────┐
        │                               │
        ▼                               ▼
┌──────────────────┐          ┌──────────────────┐
│  Peut créer ?    │          │  Limite atteinte │
│  └─ true         │          │  └─ false        │
└──────────────────┘          └──────────────────┘
        │                               │
        │                               │
        ▼                               ▼
┌──────────────────┐          ┌──────────────────┐
│  Créer activité  │          │  Erreur 403      │
│  └─ Continue     │          │  └─ "Limite      │
│                   │          │     atteinte"    │
└──────────────────┘          └──────────────────┘
```

**Code Backend - Guard :**
```typescript
@Injectable()
export class SubscriptionLimitGuard implements CanActivate {
  async canActivate(context: ExecutionContext): Promise<boolean> {
    const request = context.switchToHttp().getRequest();
    const userId = request.user?.userId;

    // Vérifier les limites
    const limitCheck = await this.subscriptionService.checkActivityLimit(userId);

    if (!limitCheck.canCreate) {
      throw new ForbiddenException(limitCheck.message || 'Activity limit reached');
    }

    return true; // Autoriser la création
  }
}
```

**Code Backend - Vérification des Limites :**
```typescript
async checkActivityLimit(userId: string): Promise<CheckLimitResponseDto> {
  // 1. Récupérer la subscription
  let subscription = await this.getUserSubscription(userId);
  
  // 2. Si pas de subscription, initialiser FREE pour coach vérifié
  if (!subscription) {
    const user = await this.usersService.findById(userId);
    if (user?.isCoachVerified) {
      subscription = await this.initializeCoachSubscription(userId);
    } else {
      return { canCreate: false, message: "Aucune subscription active" };
    }
  }

  // 3. Réinitialiser le compteur mensuel si nécessaire (30 jours)
  await this.resetMonthlyCounterIfNeeded(subscription);

  // 4. Vérifier les activités gratuites (priorité)
  if (subscription.isCoachVerified && subscription.freeActivitiesRemaining > 0) {
    return {
      canCreate: true,
      freeActivitiesRemaining: subscription.freeActivitiesRemaining,
      message: `Activité gratuite disponible`
    };
  }

  // 5. Vérifier la limite mensuelle
  const limit = this.getActivityLimit(subscription.type); // 1, 5, 10, ou -1 (illimité)
  const used = subscription.activitiesUsedThisMonth;

  if (limit === -1) {
    return { canCreate: true, activitiesRemaining: -1 }; // Illimité
  }

  if (used >= limit) {
    return {
      canCreate: false,
      activitiesUsed: used,
      activitiesLimit: limit,
      message: `Limite mensuelle atteinte (${limit}/${limit} activités)`
    };
  }

  return {
    canCreate: true,
    activitiesUsed: used,
    activitiesLimit: limit,
    activitiesRemaining: limit - used
  };
}
```

---

### 5️⃣ Création d'Activité Réussie → Incrémenter le Compteur

```
┌─────────────────────────────────────────────────────────┐
│  Activité créée avec succès                              │
└─────────────────────────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────┐
│  SubscriptionService.incrementActivityCount()             │
│                                                           │
│  1. Récupère la subscription                             │
│  2. Vérifie si activité gratuite disponible             │
│  3. Si oui → Décrémente freeActivitiesRemaining         │
│  4. Si non → Incrémente activitiesUsedThisMonth        │
└─────────────────────────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────┐
│  Base de données mise à jour                            │
│  └─ freeActivitiesRemaining: 0 (si utilisé)             │
│  └─ activitiesUsedThisMonth: +1 (si pas gratuit)        │
└─────────────────────────────────────────────────────────┘
```

**Code Backend :**
```typescript
async incrementActivityCount(userId: string): Promise<void> {
  const subscription = await this.getUserSubscription(userId);
  
  // Réinitialiser le compteur mensuel si nécessaire
  await this.resetMonthlyCounterIfNeeded(subscription);

  // Priorité : Utiliser d'abord les activités gratuites
  if (subscription.isCoachVerified && subscription.freeActivitiesRemaining > 0) {
    subscription.freeActivitiesRemaining -= 1;
    this.logger.log(`Coach ${userId} used free activity. Remaining: ${subscription.freeActivitiesRemaining}`);
  } else {
    subscription.activitiesUsedThisMonth += 1;
    this.logger.log(`Coach ${userId} used monthly activity. Used: ${subscription.activitiesUsedThisMonth}`);
  }

  await subscription.save();
}
```

---

### 6️⃣ Abonnement à un Plan Premium

```
┌─────────────────────────────────────────────────────────┐
│  Coach clique sur "S'abonner" sur un plan premium       │
└─────────────────────────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────┐
│  Android : Créer PaymentMethod avec Stripe              │
│  └─ Stripe PaymentSheet s'affiche                      │
└─────────────────────────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────┐
│  Utilisateur entre ses informations de paiement         │
│  └─ Carte bancaire                                      │
└─────────────────────────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────┐
│  Stripe retourne paymentMethodId                         │
└─────────────────────────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────┐
│  POST /subscriptions                                     │
│  Body: {                                                 │
│    "type": "premium_gold",                               │
│    "paymentMethodId": "pm_xxx"                           │
│  }                                                       │
└─────────────────────────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────┐
│  Backend : SubscriptionService.createOrUpdateSubscription│
│                                                           │
│  1. Vérifie que l'utilisateur est coach vérifié          │
│  2. Crée/met à jour la subscription Stripe               │
│  3. Met à jour la subscription dans MongoDB              │
│  4. Retourne la nouvelle subscription                    │
└─────────────────────────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────┐
│  Subscription mise à jour                                │
│  └─ type: "premium_gold"                                 │
│  └─ activitiesLimit: 10                                  │
│  └─ activitiesUsedThisMonth: 0 (réinitialisé)          │
│  └─ stripeSubscriptionId: "sub_xxx"                     │
└─────────────────────────────────────────────────────────┘
```

**Code Backend :**
```typescript
async createOrUpdateSubscription(
  userId: string,
  type: SubscriptionType,
  paymentMethodId?: string,
): Promise<SubscriptionDocument> {
  // Vérifier que l'utilisateur est un coach vérifié
  const user = await this.usersService.findById(userId);
  if (!user?.isCoachVerified && type !== SubscriptionType.FREE) {
    throw new BadRequestException('Only verified coaches can subscribe');
  }

  // Récupérer ou créer la subscription
  let subscription = await this.subscriptionModel.findOne({ userId }).exec();

  if (subscription) {
    // Mettre à jour
    subscription.type = type;
    subscription.status = SubscriptionStatus.ACTIVE;
    
    if (type !== SubscriptionType.FREE) {
      // Créer la subscription Stripe
      const stripeSubscription = await this.stripeService.createOrUpdateSubscription(
        userId, type, paymentMethodId, user.email, user.name
      );
      
      subscription.stripeSubscriptionId = stripeSubscription.id;
      subscription.stripeCustomerId = stripeSubscription.customer as string;
      subscription.nextBillingDate = new Date(stripeSubscription.current_period_end * 1000);
      subscription.monthlyPrice = this.getMonthlyPrice(type);
    }
    
    return subscription.save();
  }

  // Créer nouvelle subscription
  // ... (code similaire)
}
```

---

## 📊 Exemples Concrets

### Exemple 1 : Coach Vérifié avec Plan FREE

**État initial :**
```json
{
  "type": "free",
  "isCoachVerified": true,
  "freeActivitiesRemaining": 1,
  "activitiesUsedThisMonth": 0
}
```

**Tentative de création d'activité 1 :**
- ✅ `checkActivityLimit()` → `canCreate: true` (activité gratuite disponible)
- ✅ Activité créée
- ✅ `incrementActivityCount()` → `freeActivitiesRemaining: 0`

**Tentative de création d'activité 2 :**
- ❌ `checkActivityLimit()` → `canCreate: false` (plus d'activités gratuites)
- ❌ Erreur 403 : "Limite atteinte. Passez à Premium pour créer plus d'activités."

---

### Exemple 2 : Coach avec Plan PREMIUM_NORMAL

**État initial :**
```json
{
  "type": "premium_normal",
  "isCoachVerified": true,
  "freeActivitiesRemaining": 0,
  "activitiesUsedThisMonth": 0,
  "activitiesLimit": 5
}
```

**Création d'activités 1 à 5 :**
- ✅ Chaque création réussit
- ✅ `activitiesUsedThisMonth` : 0 → 1 → 2 → 3 → 4 → 5

**Tentative de création d'activité 6 :**
- ❌ `checkActivityLimit()` → `canCreate: false`
- ❌ Erreur 403 : "Limite mensuelle atteinte (5/5 activités). Passez à Premium Gold (10 activités) ou Platinum (illimité)."

**Après 30 jours (réinitialisation automatique) :**
- ✅ `lastResetDate` mis à jour
- ✅ `activitiesUsedThisMonth` : 5 → 0
- ✅ Peut créer 5 nouvelles activités

---

### Exemple 3 : Coach avec Plan PREMIUM_PLATINUM

**État initial :**
```json
{
  "type": "premium_platinum",
  "isCoachVerified": true,
  "activitiesLimit": -1  // -1 = illimité
}
```

**Création d'activités :**
- ✅ Peut créer un nombre illimité d'activités
- ✅ `checkActivityLimit()` → toujours `canCreate: true`
- ✅ `activitiesRemaining: -1` (illimité)

---

## 🔄 Réinitialisation Mensuelle Automatique

```
┌─────────────────────────────────────────────────────────┐
│  checkActivityLimit() est appelé                         │
└─────────────────────────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────┐
│  resetMonthlyCounterIfNeeded()                          │
│                                                           │
│  1. Calculer jours depuis lastResetDate                │
│  2. Si >= 30 jours :                                    │
│     └─ activitiesUsedThisMonth = 0                       │
│     └─ lastResetDate = maintenant                       │
└─────────────────────────────────────────────────────────┘
```

**Code :**
```typescript
private async resetMonthlyCounterIfNeeded(subscription: SubscriptionDocument): Promise<void> {
  const now = new Date();
  const lastReset = subscription.lastResetDate || subscription.startDate;
  const daysSinceReset = Math.floor((now.getTime() - lastReset.getTime()) / (1000 * 60 * 60 * 24));

  if (daysSinceReset >= 30) {
    subscription.activitiesUsedThisMonth = 0;
    subscription.lastResetDate = now;
    await subscription.save();
    this.logger.log(`Monthly counter reset for subscription ${subscription._id}`);
  }
}
```

---

## 🎨 Interface Utilisateur

### Affichage des Plans

```
┌─────────────────────────────────────────────────────────┐
│  SubscriptionPlansScreen                               │
│                                                           │
│  ┌─────────────────────────────────────────────────┐   │
│  │  Votre Abonnement Actuel                        │   │
│  │  Plan: FREE                                     │   │
│  │  Activités ce mois: 0/1                         │   │
│  │  [Vérifier les limites]                        │   │
│  └─────────────────────────────────────────────────┘   │
│                                                           │
│  ┌─────────────────────────────────────────────────┐   │
│  │  FREE                    [POPULAIRE]            │   │
│  │  0 EUR/mois                                       │   │
│  │  1 activité gratuite                              │   │
│  │  ✓ Analytics avancés                              │   │
│  │  [Activer]                                        │   │
│  └─────────────────────────────────────────────────┘   │
│                                                           │
│  ┌─────────────────────────────────────────────────┐   │
│  │  PREMIUM NORMAL                                  │   │
│  │  9.99 EUR/mois                                    │   │
│  │  5 activités par mois                             │   │
│  │  ✓ Analytics avancés                              │   │
│  │  [S'abonner]                                      │   │
│  └─────────────────────────────────────────────────┘   │
│                                                           │
│  ┌─────────────────────────────────────────────────┐   │
│  │  PREMIUM GOLD         [POPULAIRE]                │   │
│  │  19.99 EUR/mois                                   │   │
│  │  10 activités par mois                            │   │
│  │  ✓ Support prioritaire                            │   │
│  │  ✓ Branding personnalisé                          │   │
│  │  [S'abonner]                                      │   │
│  └─────────────────────────────────────────────────┘   │
│                                                           │
│  ┌─────────────────────────────────────────────────┐   │
│  │  PREMIUM PLATINUM                                │   │
│  │  29.99 EUR/mois                                   │   │
│  │  Activités illimitées                             │   │
│  │  ✓ Tous les avantages                             │   │
│  │  [S'abonner]                                      │   │
│  └─────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────┘
```

---

## 🔐 Sécurité

1. **Authentification JWT** : Tous les endpoints nécessitent un token valide
2. **Vérification Coach** : Seuls les coaches vérifiés peuvent s'abonner
3. **Guard de Limite** : Vérifie automatiquement avant chaque création
4. **Stripe** : Paiements sécurisés pour les plans premium

---

## 📝 Résumé

**Le système fonctionne en 4 étapes principales :**

1. **Initialisation** : Coach vérifié → Subscription FREE créée automatiquement
2. **Vérification** : Avant chaque création d'activité, les limites sont vérifiées
3. **Comptage** : Après création réussie, le compteur est incrémenté
4. **Réinitialisation** : Tous les 30 jours, le compteur mensuel est réinitialisé

**L'interface Android permet :**
- Voir tous les plans disponibles
- Voir le plan actuel et les limites
- S'abonner à un plan premium via Stripe
- Vérifier les limites en temps réel

---

**Le système est maintenant clair ! 🎉**

