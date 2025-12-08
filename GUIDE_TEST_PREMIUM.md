# 🧪 Guide de Test - Système Premium

## 📋 Vue d'Ensemble

Ce guide vous explique comment tester toutes les fonctionnalités du système premium, étape par étape.

---

## 🎯 Prérequis

### Backend
- ✅ NestJS backend démarré
- ✅ MongoDB connecté
- ✅ Stripe configuré avec clés API
- ✅ JWT authentication fonctionnelle

### Frontend
- ✅ Application Android compilée
- ✅ Backend accessible depuis l'app

---

## 📱 Tests Frontend (Android)

### 1. Navigation vers l'Écran Premium

**Test :**
1. Ouvrir l'application
2. Aller dans le profil ou les paramètres
3. Cliquer sur "Premium" ou "Upgrade"

**Résultat attendu :**
- ✅ L'écran Premium s'affiche
- ✅ Les différents plans sont visibles
- ✅ Le plan actuel est indiqué

---

### 2. Test de l'Écran Premium Subscription

**Écran :** `PremiumSubscriptionScreen`

**Tests à faire :**

#### A. Affichage des Plans
- [ ] Le plan "Free" s'affiche
- [ ] Le plan "Normal" s'affiche avec prix
- [ ] Le plan "Gold" s'affiche avec prix
- [ ] Le plan "Platinum" s'affiche avec prix

#### B. Statistiques Actuelles
- [ ] Nombre d'activités utilisées s'affiche
- [ ] Limite d'activités s'affiche
- [ ] Barre de progression fonctionne
- [ ] Activités gratuites restantes s'affichent (si applicable)

#### C. Boutons d'Accès Premium
- [ ] Bouton "Analytics" visible si plan premium actif
- [ ] Bouton "Billing" visible si plan premium actif
- [ ] Bouton "Notifications" visible si plan premium actif

**Comment tester :**

```kotlin
// Dans l'app, naviguer vers :
overlay = OverlayScreen.PremiumSubscription
```

---

### 3. Test de l'Écran Analytics

**Écran :** `PremiumAnalyticsScreen`

**Tests à faire :**

#### A. Chargement des Données
- [ ] Loading spinner s'affiche pendant le chargement
- [ ] Les données s'affichent après chargement
- [ ] Message d'erreur s'affiche en cas d'échec

#### B. Affichage des Métriques
- [ ] Total activités créées s'affiche
- [ ] Activités ce mois s'affiche
- [ ] Revenus générés s'affiche
- [ ] Taux de remplissage s'affiche

#### C. Graphiques
- [ ] Graphique des activités par mois s'affiche
- [ ] Graphique des revenus par mois s'affiche

#### D. Top Activités
- [ ] Liste des top 5 activités s'affiche
- [ ] Chaque activité montre participants et revenus

**Comment tester :**

```kotlin
// Dans l'app, naviguer vers :
overlay = OverlayScreen.PremiumAnalytics

// Ou depuis PremiumSubscription :
onNavigateToAnalytics()
```

---

### 4. Test de l'Écran Billing

**Écran :** `BillingCenterScreen`

**Tests à faire :**

#### A. Historique des Paiements
- [ ] Liste des paiements s'affiche
- [ ] Date de chaque paiement correcte
- [ ] Montant de chaque paiement correct
- [ ] Statut de chaque paiement affiché (success/failed/pending)

#### B. Résumé
- [ ] Total payé s'affiche
- [ ] Prochain paiement s'affiche (si applicable)
- [ ] Montant du prochain paiement s'affiche

#### C. Bouton Télécharger Facture
- [ ] Bouton "Download" visible pour chaque facture
- [ ] Le bouton ouvre le lien de facture (à tester avec Stripe)

**Comment tester :**

```kotlin
// Dans l'app, naviguer vers :
overlay = OverlayScreen.BillingCenter

// Ou depuis PremiumSubscription :
onNavigateToBilling()
```

---

### 5. Test de l'Écran Notifications Premium

**Écran :** `PremiumNotificationsScreen`

**Tests à faire :**
- [ ] Écran s'affiche
- [ ] Message "Coming Soon" visible
- [ ] Design cohérent avec les autres écrans

**Comment tester :**

```kotlin
// Dans l'app, naviguer vers :
overlay = OverlayScreen.PremiumNotifications

// Ou depuis PremiumSubscription :
onNavigateToNotifications()
```

---

### 6. Test de la Création d'Activité avec Limites

**Test des Permissions :**

#### A. Coach Vérifié - Plan Free
- [ ] Peut créer 1 activité gratuite
- [ ] Après 1 activité, message d'erreur s'affiche
- [ ] Message suggère l'upgrade

#### B. Plan Normal (5 activités/mois)
- [ ] Peut créer jusqu'à 5 activités par mois
- [ ] Message d'avertissement à 80% (4 activités)
- [ ] Message d'avertissement à 90% (4-5 activités)
- [ ] Blocage après 5 activités

#### C. Plan Gold/Platinum (Illimité)
- [ ] Peut créer un nombre illimité d'activités
- [ ] Aucune limite affichée

**Comment tester :**

```kotlin
// Tenter de créer une activité :
overlay = OverlayScreen.CreateActivity

// Si limite atteinte, erreur affichée
```

---

## 🔧 Tests Backend (NestJS)

### 1. Test de l'Endpoint Analytics

**Endpoint :** `GET /subscriptions/analytics`

**Test avec Postman :**

```http
GET http://localhost:3000/subscriptions/analytics
Authorization: Bearer YOUR_JWT_TOKEN
Content-Type: application/json
```

**Réponse attendue :**

```json
{
  "totalActivitiesCreated": 25,
  "activitiesThisMonth": 4,
  "activitiesLastMonth": 3,
  "averageActivitiesPerMonth": 8.3,
  "totalParticipants": 150,
  "averageParticipantsPerActivity": 6.0,
  "revenueGenerated": 1250.50,
  "averageRevenuePerActivity": 50.02,
  "fillRate": 75.5,
  "currentPlan": "premium_gold",
  "planStartDate": "2024-01-01T00:00:00.000Z",
  "daysUntilRenewal": 15,
  "chartData": {
    "activitiesByMonth": [
      { "month": "2024-01", "count": 5 },
      { "month": "2024-02", "count": 8 }
    ],
    "revenueByMonth": [
      { "month": "2024-01", "amount": 250.00 },
      { "month": "2024-02", "amount": 400.00 }
    ]
  },
  "topActivities": [
    {
      "activityId": "123",
      "title": "Yoga Session",
      "participants": 20,
      "revenue": 200.00,
      "date": "2024-02-15T10:00:00.000Z"
    }
  ]
}
```

**Tests à vérifier :**
- [ ] Status 200 si subscription active
- [ ] Status 404 si pas de subscription
- [ ] Toutes les métriques présentes
- [ ] Graphiques avec données des 6 derniers mois
- [ ] Top 5 activités retournées

---

### 2. Test de l'Endpoint Payment History

**Endpoint :** `GET /subscriptions/payment-history`

**Test avec Postman :**

```http
GET http://localhost:3000/subscriptions/payment-history
Authorization: Bearer YOUR_JWT_TOKEN
Content-Type: application/json
```

**Réponse attendue :**

```json
{
  "payments": [
    {
      "id": "in_1234567890",
      "date": "2024-01-15T10:00:00.000Z",
      "amount": 29.99,
      "currency": "EUR",
      "plan": "premium_normal",
      "status": "success",
      "invoiceUrl": "https://invoice.stripe.com/i/...",
      "stripeInvoiceId": "in_1234567890"
    }
  ],
  "totalPaid": 299.90,
  "nextPaymentDate": "2024-03-15T10:00:00.000Z",
  "nextPaymentAmount": 29.99
}
```

**Tests à vérifier :**
- [ ] Status 200
- [ ] Liste des paiements retournée
- [ ] Total payé calculé correctement
- [ ] Prochain paiement affiché si applicable
- [ ] URLs de factures valides

---

### 3. Test de l'Endpoint Check Limit

**Endpoint :** `GET /subscriptions/check-limit`

**Test avec Postman :**

```http
GET http://localhost:3000/subscriptions/check-limit
Authorization: Bearer YOUR_JWT_TOKEN
Content-Type: application/json
```

**Réponse attendue :**

```json
{
  "canCreate": true,
  "activitiesUsed": 3,
  "activitiesLimit": 5,
  "activitiesRemaining": 2,
  "subscriptionType": "premium_normal",
  "freeActivitiesRemaining": 0,
  "message": null
}
```

**Scénarios de test :**

#### A. Limite Non Atteinte
```json
{
  "canCreate": true,
  "activitiesUsed": 2,
  "activitiesLimit": 5,
  "activitiesRemaining": 3
}
```

#### B. Limite Atteinte
```json
{
  "canCreate": false,
  "activitiesUsed": 5,
  "activitiesLimit": 5,
  "activitiesRemaining": 0,
  "message": "You have reached your monthly activity limit"
}
```

#### C. Plan Illimité
```json
{
  "canCreate": true,
  "activitiesUsed": 100,
  "activitiesLimit": -1,
  "activitiesRemaining": -1
}
```

---

### 4. Test de l'Endpoint Get My Subscription

**Endpoint :** `GET /subscriptions/me`

**Test avec Postman :**

```http
GET http://localhost:3000/subscriptions/me
Authorization: Bearer YOUR_JWT_TOKEN
Content-Type: application/json
```

**Réponse attendue :**

```json
{
  "id": "sub_123",
  "userId": "user_456",
  "type": "premium_gold",
  "status": "active",
  "startDate": "2024-01-01T00:00:00.000Z",
  "endDate": null,
  "nextBillingDate": "2024-03-01T00:00:00.000Z",
  "activitiesUsedThisMonth": 10,
  "activitiesLimit": -1,
  "activitiesRemaining": -1,
  "freeActivitiesRemaining": 0,
  "isCoachVerified": true,
  "monthlyPrice": 49.99,
  "currency": "EUR",
  "features": {
    "maxActivitiesPerMonth": -1,
    "unlimitedActivities": true,
    "prioritySupport": true,
    "advancedAnalytics": true
  }
}
```

---

### 5. Test de l'Endpoint Get Available Plans

**Endpoint :** `GET /subscriptions/plans`

**Test avec Postman :**

```http
GET http://localhost:3000/subscriptions/plans
Authorization: Bearer YOUR_JWT_TOKEN
Content-Type: application/json
```

**Réponse attendue :**

```json
{
  "plans": [
    {
      "id": "free",
      "name": "Free",
      "type": "free",
      "price": 0,
      "currency": "EUR",
      "interval": "month",
      "activitiesLimit": 1,
      "features": {
        "maxActivitiesPerMonth": 1,
        "unlimitedActivities": false,
        "advancedAnalytics": false
      },
      "popular": false,
      "stripePriceId": null
    },
    {
      "id": "premium_normal",
      "name": "Premium Normal",
      "type": "premium_normal",
      "price": 9.99,
      "currency": "EUR",
      "interval": "month",
      "activitiesLimit": 5,
      "features": {
        "maxActivitiesPerMonth": 5,
        "unlimitedActivities": false,
        "advancedAnalytics": true
      },
      "popular": true,
      "stripePriceId": "price_1234567890"
    }
  ],
  "currentPlan": {
    "id": "sub_123",
    "type": "premium_gold",
    ...
  }
}
```

---

## 🔐 Tests d'Authentification

### Test avec Token Invalide

**Endpoint :** N'importe quel endpoint premium

**Test :**

```http
GET http://localhost:3000/subscriptions/analytics
Authorization: Bearer INVALID_TOKEN
```

**Résultat attendu :**
- [ ] Status 401 Unauthorized
- [ ] Message d'erreur approprié

---

### Test sans Token

**Test :**

```http
GET http://localhost:3000/subscriptions/analytics
```

**Résultat attendu :**
- [ ] Status 401 Unauthorized
- [ ] Message d'erreur approprié

---

## 🎨 Tests UI/UX

### Test de Responsivité

- [ ] Écran Premium s'adapte à différentes tailles d'écran
- [ ] Les cartes de plans sont lisibles
- [ ] Les graphiques sont visibles sur petits écrans

### Test de Thème Sombre/Clair

- [ ] Couleurs adaptées au thème
- [ ] Textes lisibles
- [ ] Contraste suffisant

### Test de Navigation

- [ ] Bouton "Back" fonctionne
- [ ] Navigation entre écrans premium fluide
- [ ] Pas de crash lors de la navigation rapide

---

## 🐛 Tests de Gestion d'Erreurs

### Test de Connexion Perdue

**Scénario :**
1. Démarrer une requête analytics
2. Couper la connexion internet
3. Observer le comportement

**Résultat attendu :**
- [ ] Message d'erreur approprié
- [ ] Bouton "Retry" disponible
- [ ] Pas de crash

### Test de Timeout

**Scénario :**
1. Simuler un timeout du backend
2. Observer le comportement

**Résultat attendu :**
- [ ] Message d'erreur après timeout
- [ ] Bouton "Retry" disponible

### Test de Données Manquantes

**Scénario :**
1. Backend retourne des données partielles
2. Observer le comportement

**Résultat attendu :**
- [ ] L'app ne crash pas
- [ ] Valeurs par défaut affichées si nécessaire

---

## 📊 Checklist de Test Complète

### Frontend
- [ ] Navigation vers Premium fonctionne
- [ ] Affichage des plans correct
- [ ] Statistiques actuelles affichées
- [ ] Boutons Analytics/Billing/Notifications visibles
- [ ] Analytics Screen charge les données
- [ ] Billing Screen affiche l'historique
- [ ] Notifications Screen s'affiche
- [ ] Vérification des limites avant création d'activité
- [ ] Messages d'erreur appropriés

### Backend
- [ ] GET /subscriptions/analytics retourne les données
- [ ] GET /subscriptions/payment-history fonctionne
- [ ] GET /subscriptions/check-limit fonctionne
- [ ] GET /subscriptions/me retourne la subscription
- [ ] GET /subscriptions/plans retourne tous les plans
- [ ] Authentification requise pour tous les endpoints
- [ ] Gestion des erreurs appropriée

### Intégration
- [ ] Frontend communique avec backend
- [ ] Les données s'affichent correctement
- [ ] Les erreurs sont gérées proprement
- [ ] Le loading state fonctionne

---

## 🧪 Scénarios de Test Complets

### Scénario 1 : Coach Vérifié - Première Activité Gratuite

1. ✅ Se connecter en tant que coach vérifié
2. ✅ Vérifier que le plan "Free" est actif
3. ✅ Créer une première activité → **SUCCESS**
4. ✅ Tenter de créer une deuxième activité → **ERROR**
5. ✅ Vérifier que l'upgrade est suggéré

### Scénario 2 : Upgrade vers Premium Normal

1. ✅ Naviguer vers Premium Subscription
2. ✅ Cliquer sur "Upgrade" pour Plan Normal
3. ✅ Processus de paiement Stripe (test mode)
4. ✅ Vérifier que la subscription est mise à jour
5. ✅ Vérifier que 5 activités peuvent être créées

### Scénario 3 : Utilisation des Analytics

1. ✅ Créer plusieurs activités (coach premium)
2. ✅ Naviguer vers Analytics
3. ✅ Vérifier que toutes les métriques s'affichent
4. ✅ Vérifier que les graphiques sont visibles
5. ✅ Vérifier que les top activités s'affichent

### Scénario 4 : Consultation du Billing

1. ✅ Naviguer vers Billing Center
2. ✅ Vérifier que l'historique des paiements s'affiche
3. ✅ Vérifier que le total payé est correct
4. ✅ Vérifier que le prochain paiement s'affiche
5. ✅ Tester le téléchargement d'une facture

---

## 🛠️ Outils de Test

### Postman Collection

Créer une collection Postman avec :

1. **Variables d'Environnement :**
   ```
   baseUrl: http://localhost:3000
   token: YOUR_JWT_TOKEN
   ```

2. **Requests :**
   - GET Analytics
   - GET Payment History
   - GET Check Limit
   - GET My Subscription
   - GET Available Plans

### Tests Automatisés (Optionnel)

```kotlin
// Exemple de test unitaire
@Test
fun testCheckLimitEndpoint() {
    // Mock response
    // Test logic
}
```

---

## ✅ Validation Finale

### Checklist de Validation

- [ ] Tous les écrans s'affichent correctement
- [ ] Tous les endpoints backend fonctionnent
- [ ] Les données sont correctes
- [ ] Les erreurs sont gérées
- [ ] La navigation est fluide
- [ ] Les limites sont respectées
- [ ] Les paiements fonctionnent (test mode)

---

## 📝 Notes Importantes

1. **Mode Test Stripe :** Utiliser les cartes de test Stripe
2. **Données de Test :** Créer des activités de test pour les analytics
3. **Logs :** Vérifier les logs backend pour les erreurs
4. **Network :** Vérifier la connexion réseau

---

## 🎯 Prochaines Étapes

Après avoir testé :

1. ✅ Corriger les bugs trouvés
2. ✅ Optimiser les performances
3. ✅ Améliorer l'UX si nécessaire
4. ✅ Ajouter plus de tests

---

**Bon test ! 🚀**

