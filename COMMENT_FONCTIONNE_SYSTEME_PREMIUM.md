# 📘 Comment Fonctionne le Système de Permissions Premium

## 🎯 Vue d'Ensemble

Ce guide explique **en détail** comment fonctionne le système de permissions/premium pour les coachs vérifiés dans votre application.

---

## 📋 Table des Matières

1. [Concept Général](#concept-général)
2. [Les 4 Types de Plans](#les-4-types-de-plans)
3. [Flux d'Utilisation Complet](#flux-dutilisation-complet)
4. [Architecture Technique](#architecture-technique)
5. [Comment ça marche étape par étape](#comment-ça-marche-étape-par-étape)
6. [Exemples Concrets](#exemples-concrets)

---

## 🎯 Concept Général

### Qu'est-ce que c'est ?

Le système de permissions/premium permet aux **coachs vérifiés** de créer des activités/sessions avec des limites différentes selon leur plan d'abonnement :

- **Plan GRATUIT** : 1 activité gratuite
- **Plan PREMIUM** : 5 activités par mois
- **Plan GOLD** : Activités illimitées
- **Plan PLATINUM** : Activités illimitées + avantages

### Pourquoi ce système ?

1. **Encourager la vérification** : Les coaches vérifiés reçoivent 1 activité gratuite
2. **Monétiser** : Proposer des plans payants pour plus d'activités
3. **Évolutif** : Permettre aux coaches de grandir avec différents plans

---

## 📊 Les 4 Types de Plans

### 1. FREE (Gratuit) - Plan par Défaut

**Qui peut l'avoir ?**
- ✅ Tous les coaches vérifiés automatiquement

**Ce qu'il offre :**
- ✅ 1 activité gratuite (une seule fois)
- ❌ Pas d'activités supplémentaires après

**Prix :** 0€

**Exemple :**
```
Coach vérifié → Reçoit automatiquement le plan FREE
→ Peut créer 1 activité gratuite
→ Après cette activité, doit upgrade pour en créer plus
```

---

### 2. PREMIUM_NORMAL

**Qui peut l'avoir ?**
- ✅ Coaches vérifiés qui paient

**Ce qu'il offre :**
- ✅ 5 activités par mois
- ✅ Analytics avancés
- ❌ Pas d'activités illimitées

**Prix :** 9.99€/mois

**Exemple :**
```
Coach vérifié → Passe à PREMIUM_NORMAL
→ Peut créer 5 activités ce mois-ci
→ Le compteur se remet à 0 chaque mois
→ Si limite atteinte, doit attendre le mois suivant ou upgrade
```

---

### 3. PREMIUM_GOLD ⭐ (POPULAR)

**Qui peut l'avoir ?**
- ✅ Coaches vérifiés qui paient

**Ce qu'il offre :**
- ✅ Activités **ILLIMITÉES** (∞)
- ✅ Support prioritaire
- ✅ Analytics avancés
- ✅ Branding personnalisé
- ✅ Mise en avant dans les résultats

**Prix :** 19.99€/mois

**Exemple :**
```
Coach vérifié → Passe à PREMIUM_GOLD
→ Peut créer AUTANT d'activités qu'il veut
→ Pas de limite mensuelle
→ Tous les avantages inclus
```

---

### 4. PREMIUM_PLATINUM

**Qui peut l'avoir ?**
- ✅ Coaches vérifiés qui paient

**Ce qu'il offre :**
- ✅ Tous les avantages de GOLD
- ✅ + Accès API (pour intégrations avancées)

**Prix :** 29.99€/mois

---

## 🔄 Flux d'Utilisation Complet

### Scénario 1 : Coach vérifié qui crée sa première activité

```
┌─────────────────────────────────────────────────────────┐
│ 1. Coach vérifié se connecte                           │
│    └─> Backend vérifie : isCoachVerified = true        │
└─────────────────────────────────────────────────────────┘
                        ↓
┌─────────────────────────────────────────────────────────┐
│ 2. Backend crée automatiquement une subscription FREE  │
│    └─> Type: FREE                                      │
│    └─> freeActivitiesRemaining: 1                      │
│    └─> Status: ACTIVE                                  │
└─────────────────────────────────────────────────────────┘
                        ↓
┌─────────────────────────────────────────────────────────┐
│ 3. Coach crée sa première activité                     │
│    └─> Frontend appelle: POST /activities              │
│    └─> Backend vérifie la limite (Guard)               │
│    └─> ✅ Limite OK (1 activité gratuite disponible)   │
│    └─> Activité créée                                  │
│    └─> freeActivitiesRemaining: 0 (décrementé)         │
└─────────────────────────────────────────────────────────┘
                        ↓
┌─────────────────────────────────────────────────────────┐
│ 4. Coach essaie de créer une 2ème activité             │
│    └─> Frontend appelle: POST /activities              │
│    └─> Backend vérifie la limite                       │
│    └─> ❌ Limite atteinte (0 activités restantes)      │
│    └─> Retourne erreur 403 Forbidden                   │
│    └─> Message: "Limite atteinte. Upgrade pour plus"   │
└─────────────────────────────────────────────────────────┘
                        ↓
┌─────────────────────────────────────────────────────────┐
│ 5. Frontend affiche un dialog                          │
│    └─> "Vous avez atteint votre limite"                │
│    └─> Bouton "View Plans" → Navigue vers Premium      │
└─────────────────────────────────────────────────────────┘
```

---

### Scénario 2 : Coach upgrade vers PREMIUM_NORMAL

```
┌─────────────────────────────────────────────────────────┐
│ 1. Coach ouvre l'écran Premium                         │
│    └─> Frontend appelle: GET /subscriptions/plans      │
│    └─> Reçoit tous les plans disponibles               │
│    └─> Affiche les 4 plans avec leurs prix             │
└─────────────────────────────────────────────────────────┘
                        ↓
┌─────────────────────────────────────────────────────────┐
│ 2. Coach clique "Upgrade Now" sur PREMIUM_NORMAL       │
│    └─> Frontend ouvre Stripe Payment Sheet             │
│    └─> Coach entre ses informations de carte           │
│    └─> Paiement validé par Stripe                      │
└─────────────────────────────────────────────────────────┘
                        ↓
┌─────────────────────────────────────────────────────────┐
│ 3. Frontend envoie la subscription au backend          │
│    └─> POST /subscriptions                             │
│    └─> Body: { type: "premium_normal", paymentMethodId }│
│    └─> Backend crée la subscription Stripe             │
│    └─> Met à jour la subscription dans MongoDB         │
└─────────────────────────────────────────────────────────┘
                        ↓
┌─────────────────────────────────────────────────────────┐
│ 4. Subscription activée                                │
│    └─> Type: PREMIUM_NORMAL                            │
│    └─> activitiesUsedThisMonth: 0                      │
│    └─> activitiesLimit: 5                              │
│    └─> Status: ACTIVE                                  │
└─────────────────────────────────────────────────────────┘
                        ↓
┌─────────────────────────────────────────────────────────┐
│ 5. Coach peut maintenant créer 5 activités ce mois     │
│    └─> Chaque création décrémente le compteur          │
│    └─> Quand 5/5 atteint → Limite atteinte             │
│    └─> Le 1er du mois suivant → Compteur remis à 0     │
└─────────────────────────────────────────────────────────┘
```

---

### Scénario 3 : Coach upgrade vers PREMIUM_GOLD (Illimité)

```
┌─────────────────────────────────────────────────────────┐
│ 1. Coach choisit PREMIUM_GOLD                          │
│    └─> Paiement 19.99€/mois via Stripe                 │
└─────────────────────────────────────────────────────────┘
                        ↓
┌─────────────────────────────────────────────────────────┐
│ 2. Subscription activée                                │
│    └─> Type: PREMIUM_GOLD                              │
│    └─> activitiesLimit: -1 (illimité)                  │
│    └─> Status: ACTIVE                                  │
└─────────────────────────────────────────────────────────┘
                        ↓
┌─────────────────────────────────────────────────────────┐
│ 3. Coach peut créer AUTANT d'activités qu'il veut      │
│    └─> Pas de limite mensuelle                         │
│    └─> Chaque création OK automatiquement              │
│    └─> Pas de vérification de limite nécessaire        │
└─────────────────────────────────────────────────────────┘
```

---

## 🏗️ Architecture Technique

### Backend (NestJS)

```
┌────────────────────────────────────────────────────────────┐
│                    ACTIVITY CREATION                        │
└────────────────────────────────────────────────────────────┘
                            ↓
┌────────────────────────────────────────────────────────────┐
│  POST /activities                                           │
│  └─> JwtAuthGuard (vérifie que l'utilisateur est connecté)│
│  └─> SubscriptionLimitGuard (vérifie les limites)          │
│      └─> Appelle SubscriptionService.checkActivityLimit()  │
│          └─> Récupère la subscription active               │
│          └─> Vérifie freeActivitiesRemaining               │
│          └─> Vérifie activitiesUsedThisMonth vs limit      │
│          └─> Retourne canCreate: true/false                │
│  └─> Si canCreate = true → Crée l'activité                 │
│  └─> Appelle SubscriptionService.incrementActivityCount()  │
│      └─> Décrémente freeActivitiesRemaining OU             │
│      └─> Incrémente activitiesUsedThisMonth                │
└────────────────────────────────────────────────────────────┘
```

### Frontend (Android)

```
┌────────────────────────────────────────────────────────────┐
│  CreateActivityScreen                                       │
│  └─> Utilisateur remplit le formulaire                     │
│  └─> Clique "Créer"                                        │
└────────────────────────────────────────────────────────────┘
                            ↓
┌────────────────────────────────────────────────────────────┐
│  CreateActivityViewModel                                    │
│  └─> Optionnel: Vérifie la limite d'abord (UX)            │
│      └─> GET /subscriptions/check-limit                    │
│      └─> Si canCreate = false → Affiche dialog            │
│  └─> Crée l'activité                                       │
│      └─> POST /activities                                  │
│      └─> Backend vérifie automatiquement (Guard)           │
│      └─> Si succès → Activité créée                        │
│      └─> Si erreur 403 → Affiche message d'erreur         │
└────────────────────────────────────────────────────────────┘
```

---

## 🔍 Comment ça marche étape par étape

### Étape 1 : Vérification du Coach

```typescript
// Backend vérifie si l'utilisateur est un coach vérifié
const user = await userModel.findById(userId);
if (user.isCoachVerified) {
    // Le coach est vérifié
    // Créer ou initialiser sa subscription FREE
}
```

**Où ça se passe ?**
- Au moment de la création d'activité
- Ou lors de la vérification du coach

---

### Étape 2 : Initialisation de la Subscription FREE

```typescript
// Backend crée automatiquement une subscription FREE
const subscription = new SubscriptionModel({
    userId: userId,
    type: SubscriptionType.FREE,
    status: SubscriptionStatus.ACTIVE,
    freeActivitiesRemaining: 1,  // 1 activité gratuite
    activitiesUsedThisMonth: 0,
    isCoachVerified: true
});
await subscription.save();
```

**Où ça se passe ?**
- Dans `SubscriptionService.initializeCoachSubscription()`
- Appelé automatiquement si coach vérifié n'a pas de subscription

---

### Étape 3 : Vérification de la Limite (Avant Création)

```typescript
// Backend vérifie si le coach peut créer une activité
async checkActivityLimit(userId: string) {
    // 1. Récupère la subscription active
    const subscription = await this.getUserSubscription(userId);
    
    // 2. Vérifie les activités gratuites
    if (subscription.freeActivitiesRemaining > 0) {
        return { canCreate: true, message: "Free activity available" };
    }
    
    // 3. Vérifie la limite mensuelle
    const limit = this.getActivityLimit(subscription.type);
    if (limit === -1) {
        // Illimité
        return { canCreate: true };
    }
    
    if (subscription.activitiesUsedThisMonth >= limit) {
        // Limite atteinte
        return { 
            canCreate: false, 
            message: "Monthly limit reached" 
        };
    }
    
    return { canCreate: true };
}
```

**Où ça se passe ?**
- Dans `SubscriptionLimitGuard` (automatique avant chaque création)
- Ou dans `SubscriptionService.checkActivityLimit()` (optionnel côté frontend)

---

### Étape 4 : Création de l'Activité

```typescript
// Backend crée l'activité
async createActivity(userId: string, dto: CreateActivityDto) {
    // 1. Vérifie la limite (via Guard)
    // Si canCreate = false → Erreur 403 Forbidden
    
    // 2. Crée l'activité
    const activity = await this.createActivityInDatabase(dto);
    
    // 3. Incrémente le compteur
    await this.subscriptionService.incrementActivityCount(userId);
    
    return activity;
}
```

**Incrémentation du compteur :**

```typescript
async incrementActivityCount(userId: string) {
    const subscription = await this.getUserSubscription(userId);
    
    // Priorité 1: Utiliser les activités gratuites
    if (subscription.freeActivitiesRemaining > 0) {
        subscription.freeActivitiesRemaining -= 1;
    } else {
        // Priorité 2: Utiliser le quota mensuel
        subscription.activitiesUsedThisMonth += 1;
    }
    
    await subscription.save();
}
```

---

### Étape 5 : Réinitialisation Mensuelle

```typescript
// Backend réinitialise automatiquement le compteur chaque mois
async resetMonthlyCounterIfNeeded(subscription) {
    const now = new Date();
    const lastReset = subscription.lastResetDate;
    const daysSinceReset = (now - lastReset) / (1000 * 60 * 60 * 24);
    
    if (daysSinceReset >= 30) {
        subscription.activitiesUsedThisMonth = 0;
        subscription.lastResetDate = now;
        await subscription.save();
    }
}
```

**Quand ça se passe ?**
- Automatiquement à chaque vérification de limite
- Si 30 jours ou plus se sont écoulés depuis la dernière réinitialisation

---

### Étape 6 : Upgrade vers un Plan Payant

```typescript
// Frontend → Backend
POST /subscriptions
{
    type: "premium_normal",
    paymentMethodId: "pm_xxx"  // ID Stripe
}

// Backend
async createOrUpdateSubscription(userId, type, paymentMethodId) {
    // 1. Vérifie que c'est un coach vérifié
    const user = await userModel.findById(userId);
    if (!user.isCoachVerified) {
        throw new Error("Only verified coaches can subscribe");
    }
    
    // 2. Crée la subscription Stripe
    const stripeSubscription = await stripeService.createOrUpdateSubscription(
        userId, type, paymentMethodId
    );
    
    // 3. Met à jour la subscription dans MongoDB
    subscription.type = type;
    subscription.stripeSubscriptionId = stripeSubscription.id;
    subscription.activitiesUsedThisMonth = 0;  // Reset
    subscription.status = SubscriptionStatus.ACTIVE;
    await subscription.save();
}
```

---

## 📝 Exemples Concrets

### Exemple 1 : Coach avec Plan FREE

**Jour 1 :**
```
Subscription: { type: "free", freeActivitiesRemaining: 1 }
Coach crée activité 1 → ✅ Succès
Subscription: { type: "free", freeActivitiesRemaining: 0 }
```

**Jour 2 :**
```
Coach crée activité 2 → ❌ Erreur 403
Message: "Limite atteinte. Upgrade pour plus d'activités."
```

---

### Exemple 2 : Coach avec Plan PREMIUM_NORMAL

**1er du mois :**
```
Subscription: { type: "premium_normal", activitiesUsedThisMonth: 0, limit: 5 }
Coach crée activité 1 → ✅ Succès (1/5)
Coach crée activité 2 → ✅ Succès (2/5)
Coach crée activité 3 → ✅ Succès (3/5)
Coach crée activité 4 → ✅ Succès (4/5)
Coach crée activité 5 → ✅ Succès (5/5)
Coach crée activité 6 → ❌ Erreur 403 (limite atteinte)
```

**1er du mois suivant :**
```
Subscription: { type: "premium_normal", activitiesUsedThisMonth: 0, limit: 5 }
// Compteur réinitialisé automatiquement
Coach crée activité 1 → ✅ Succès (1/5)
```

---

### Exemple 3 : Coach avec Plan PREMIUM_GOLD

**N'importe quand :**
```
Subscription: { type: "premium_gold", activitiesLimit: -1 }
Coach crée activité 1 → ✅ Succès
Coach crée activité 2 → ✅ Succès
Coach crée activité 3 → ✅ Succès
Coach crée activité 50 → ✅ Succès
Coach crée activité 100 → ✅ Succès
// Pas de limite !
```

---

## 🔐 Sécurité et Validations

### 1. Vérification Automatique (Guard)

Le `SubscriptionLimitGuard` vérifie **automatiquement** avant chaque création :

```typescript
@Post('activities')
@UseGuards(JwtAuthGuard, SubscriptionLimitGuard)  // Guard automatique
async createActivity(@Request() req, @Body() dto) {
    // Si le guard passe, on peut créer
    // Sinon, erreur 403 automatique
}
```

**Avantages :**
- ✅ Impossible de contourner la limite
- ✅ Validation côté serveur (sécurisé)
- ✅ Pas besoin de vérifier manuellement

---

### 2. Double Vérification (Optionnel Frontend)

Pour améliorer l'UX, le frontend peut vérifier **avant** de créer :

```kotlin
// Frontend vérifie d'abord (pour afficher un message)
val limitCheck = subscriptionApiService.checkActivityLimit()

if (!limitCheck.canCreate) {
    // Affiche un dialog avant même d'essayer
    showUpgradeDialog()
    return
}

// Si OK, crée l'activité (le backend vérifie aussi)
createActivity()
```

**Avantages :**
- ✅ Meilleure UX (message avant de créer)
- ✅ Évite une requête inutile
- ✅ Mais le backend vérifie quand même (sécurité)

---

## 📊 Base de Données

### Schéma Subscription (MongoDB)

```javascript
{
    _id: ObjectId("..."),
    userId: ObjectId("..."),  // Référence vers User
    type: "free" | "premium_normal" | "premium_gold" | "premium_platinum",
    status: "active" | "cancelled" | "expired",
    
    // Compteurs
    activitiesUsedThisMonth: 0,
    freeActivitiesRemaining: 1,  // Pour plan FREE
    lastResetDate: ISODate("2025-01-01"),
    
    // Stripe (si plan payant)
    stripeSubscriptionId: "sub_xxx",
    stripeCustomerId: "cus_xxx",
    monthlyPrice: 9.99,
    
    // Métadonnées
    isCoachVerified: true,
    startDate: ISODate("2025-01-01"),
    nextBillingDate: ISODate("2025-02-01")
}
```

---

## 🎨 Interface Utilisateur

### Écran Premium (Frontend)

L'écran Premium affiche :

1. **Hero Section** : Message d'accroche
2. **Current Plan Card** : Plan actuel avec statistiques
3. **Plan Cards** : 4 plans avec :
   - Gradient de couleur
   - Prix mensuel
   - Liste des features
   - Badge "POPULAR" pour GOLD
   - Bouton "Upgrade Now"

4. **Features Comparison** : Comparaison des avantages

---

## 🔄 Webhooks Stripe (Futur)

Pour gérer automatiquement :
- ✅ Paiements réussis
- ❌ Échecs de paiement
- 🔄 Renouvellements mensuels
- ❌ Annulations

Les webhooks Stripe mettront à jour automatiquement les subscriptions dans MongoDB.

---

## ✅ Résumé : Comment ça marche en 3 points

### 1. Initialisation
```
Coach vérifié → Subscription FREE créée automatiquement
→ 1 activité gratuite disponible
```

### 2. Création d'Activité
```
Coach crée activité → Backend vérifie la limite (Guard)
→ Si OK → Crée l'activité + Décrémente le compteur
→ Si KO → Erreur 403 + Message "Upgrade nécessaire"
```

### 3. Upgrade
```
Coach choisit plan → Paie via Stripe
→ Backend met à jour la subscription
→ Coach peut créer plus d'activités
```

---

## 🎯 Points Clés à Retenir

1. ✅ **Tous les coaches vérifiés** reçoivent automatiquement 1 activité gratuite
2. ✅ **Les limites sont vérifiées automatiquement** par le Guard (impossible de contourner)
3. ✅ **Le compteur mensuel se remet automatiquement** chaque mois
4. ✅ **Les activités gratuites ont la priorité** sur le quota mensuel
5. ✅ **PREMIUM_GOLD = Illimité** (pas de vérification de limite)

---

## 📚 Ressources

- `BACKEND_COACH_PERMISSIONS_PREMIUM_GUIDE.md` - Guide technique backend
- `ANDROID_PREMIUM_SUBSCRIPTION_INTEGRATION_GUIDE.md` - Guide technique Android
- `GUIDE_COMPLET_SYSTEME_PERMISSIONS_PREMIUM.md` - Vue d'ensemble

---

**Le système est maintenant expliqué ! 🎉**

