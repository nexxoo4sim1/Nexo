# Guide de Test - Fonctionnalité de Paiement Stripe

## 📋 Prérequis

1. **Backend configuré** : Assurez-vous que les endpoints Stripe sont implémentés dans votre backend NestJS
2. **Clés Stripe** : Configurez vos clés API Stripe (test mode) dans le backend
3. **Application compilée** : Compilez et installez l'application Android

---

## 🧪 Tests à Effectuer

### 1. Test de Navigation

#### Test 1.1 : Accéder à la page de paiement
1. Ouvrez l'application
2. Naviguez vers une activité payante (avec un prix > 0)
3. Cliquez sur le bouton **"Book Now"**
4. ✅ **Résultat attendu** : La page de paiement s'affiche avec le titre de l'activité et le montant

#### Test 1.2 : Vérifier l'affichage du prix
1. Sur la page de paiement, vérifiez :
   - Le titre de l'activité en majuscules
   - Le prix affiché correctement (ex: "$340.00")
2. ✅ **Résultat attendu** : Le prix correspond au prix de l'activité

---

### 2. Test des Champs de Formulaire

#### Test 2.1 : Champ Email
1. Cliquez sur le champ "Email"
2. Tapez une adresse email (ex: "test@example.com")
3. ✅ **Résultat attendu** : 
   - Le clavier email s'affiche
   - L'email est enregistré dans l'état

#### Test 2.2 : Champ Card Number
1. Cliquez sur le champ "Card information"
2. Tapez un numéro de carte (ex: "4242424242424242")
3. ✅ **Résultat attendu** :
   - Le numéro est formaté automatiquement avec des espaces (ex: "4242 4242 4242 4242")
   - Le clavier numérique s'affiche

#### Test 2.3 : Champ Expiry Date
1. Cliquez sur le champ "MM/YY"
2. Tapez une date (ex: "1225")
3. ✅ **Résultat attendu** :
   - La date est formatée automatiquement (ex: "12/25")
   - Le format est limité à MM/YY

#### Test 2.4 : Champ CVC
1. Cliquez sur le champ "CVC"
2. Tapez un code (ex: "123")
3. ✅ **Résultat attendu** :
   - Le code est limité à 3-4 chiffres
   - Le clavier numérique s'affiche

#### Test 2.5 : Champ Cardholder Name
1. Cliquez sur le champ "Cardholder name"
2. Tapez un nom (ex: "John Doe")
3. ✅ **Résultat attendu** :
   - Le nom est enregistré
   - Le clavier texte s'affiche

#### Test 2.6 : Champ Country
1. Cliquez sur le champ "Country or region"
2. ✅ **Résultat attendu** :
   - Un dialog s'ouvre avec une liste de pays
   - Sélectionnez un pays (ex: "United States")
   - Le pays est enregistré dans le champ

---

### 3. Test de Validation

#### Test 3.1 : Bouton Pay désactivé
1. Ouvrez la page de paiement sans remplir les champs
2. ✅ **Résultat attendu** : Le bouton "Pay $XX.XX" est grisé et désactivé

#### Test 3.2 : Bouton Pay activé
1. Remplissez tous les champs :
   - Email : "test@example.com"
   - Card Number : "4242 4242 4242 4242"
   - Expiry : "12/25"
   - CVC : "123"
   - Cardholder Name : "John Doe"
   - Country : "United States"
2. ✅ **Résultat attendu** : Le bouton "Pay $XX.XX" devient actif (violet)

---

### 4. Test du Paiement Stripe

#### Test 4.1 : Paiement réussi avec carte de test
1. Remplissez tous les champs du formulaire
2. Utilisez une **carte de test Stripe réussie** :
   - **Card Number** : `4242 4242 4242 4242`
   - **Expiry** : N'importe quelle date future (ex: `12/25`)
   - **CVC** : N'importe quel code à 3 chiffres (ex: `123`)
   - **ZIP** : N'importe quel code postal (ex: `12345`)
3. Cliquez sur **"Pay $XX.XX"**
4. ✅ **Résultat attendu** :
   - Le Stripe PaymentSheet s'affiche
   - Vous pouvez compléter le paiement
   - Après succès, la page "Payment Success" s'affiche
   - Redirection automatique vers ActivityRoom après 3 secondes

#### Test 4.2 : Paiement échoué
1. Utilisez une **carte de test Stripe qui échoue** :
   - **Card Number** : `4000 0000 0000 0002`
   - **Expiry** : N'importe quelle date future
   - **CVC** : N'importe quel code à 3 chiffres
2. Cliquez sur **"Pay $XX.XX"**
3. ✅ **Résultat attendu** :
   - Le Stripe PaymentSheet s'affiche
   - Le paiement échoue avec un message d'erreur
   - Vous pouvez réessayer ou retourner en arrière

#### Test 4.3 : Annulation du paiement
1. Cliquez sur **"Pay $XX.XX"**
2. Dans le Stripe PaymentSheet, cliquez sur **"Cancel"** ou fermez la fenêtre
3. ✅ **Résultat attendu** :
   - Vous retournez à la page de paiement
   - Aucun paiement n'est effectué

---

### 5. Test du Statut Participant

#### Test 5.1 : Vérifier si déjà participant
1. Après un paiement réussi, retournez à la page Event Details
2. ✅ **Résultat attendu** :
   - Le bouton "Book Now" est **masqué**
   - L'utilisateur est maintenant un participant

#### Test 5.2 : Vérifier l'API check-payment
1. Ouvrez Logcat et filtrez par "okhttp"
2. Naviguez vers une activité pour laquelle vous avez déjà payé
3. ✅ **Résultat attendu** :
   - Une requête `GET /payments/check-payment/{activityId}` est envoyée
   - La réponse contient `{"hasPaid": true, "isParticipant": true}`

---

## 🎯 Cartes de Test Stripe

### Cartes qui réussissent
- **4242 4242 4242 4242** : Carte Visa qui réussit toujours
- **5555 5555 5555 4444** : Carte Mastercard qui réussit toujours
- **3782 822463 10005** : Carte American Express qui réussit toujours

### Cartes qui échouent
- **4000 0000 0000 0002** : Carte refusée (générique)
- **4000 0000 0000 9995** : Carte refusée (fond insuffisant)
- **4000 0000 0000 0069** : Carte expirée

### Autres scénarios
- **4000 0025 0000 3155** : Requiert une authentification 3D Secure
- **4000 0027 6000 3184** : Requiert une authentification 3D Secure (échoue)

**Note** : Pour toutes ces cartes, utilisez :
- **Expiry** : N'importe quelle date future (ex: `12/25`)
- **CVC** : N'importe quel code à 3 chiffres (ex: `123`)
- **ZIP** : N'importe quel code postal (ex: `12345`)

---

## 🔍 Vérification des Logs

### Logs Android (Logcat)

Filtrez par les tags suivants pour déboguer :

```bash
# Voir les requêtes HTTP
adb logcat | grep "okhttp"

# Voir les logs de paiement
adb logcat | grep "PaymentScreen\|PaymentViewModel"

# Voir les logs de navigation
adb logcat | grep "MainActivity"
```

### Logs attendus

1. **Création du Payment Intent** :
   ```
   POST /payments/create-intent
   Response: {"clientSecret": "pi_xxx_secret_xxx", "paymentIntentId": "pi_xxx"}
   ```

2. **Vérification du statut** :
   ```
   GET /payments/check-payment/{activityId}
   Response: {"hasPaid": false, "isParticipant": false, "activityPrice": 340}
   ```

3. **Confirmation du paiement** :
   ```
   POST /payments/confirm
   Response: {"success": true, "message": "...", "activityId": "..."}
   ```

---

## 🐛 Dépannage

### Problème : Le bouton "Book Now" ne fait rien

**Solution** :
1. Vérifiez les logs Logcat pour voir si le callback est appelé
2. Vérifiez que `event` n'est pas null dans `MainActivity`
3. Vérifiez que le prix est correctement extrait

### Problème : Le PaymentSheet ne s'affiche pas

**Solution** :
1. Vérifiez que `clientSecret` est bien reçu du backend
2. Vérifiez que l'activité est bien une `AppCompatActivity`
3. Vérifiez les logs pour voir les erreurs Stripe

### Problème : Les champs ne sont pas éditables

**Solution** :
1. Vérifiez que les callbacks `onValueChange` sont bien passés
2. Vérifiez que le ViewModel met à jour correctement l'état
3. Vérifiez que les champs ne sont pas `readOnly = true` ou `enabled = false`

### Problème : Le bouton "Pay" reste désactivé

**Solution** :
1. Vérifiez que tous les champs sont remplis
2. Vérifiez la validation dans le code :
   - Email non vide
   - Card Number : au moins 13 chiffres
   - Expiry : format MM/YY complet
   - CVC : au moins 3 chiffres
   - Cardholder Name : non vide
   - Country : sélectionné

---

## ✅ Checklist de Test Complète

- [ ] Navigation vers la page de paiement fonctionne
- [ ] Le prix s'affiche correctement
- [ ] Tous les champs sont éditables
- [ ] Le formatage automatique fonctionne (card number, expiry)
- [ ] Le sélecteur de pays fonctionne
- [ ] Le bouton "Pay" est désactivé si les champs sont vides
- [ ] Le bouton "Pay" est activé quand tous les champs sont remplis
- [ ] Le Stripe PaymentSheet s'affiche
- [ ] Le paiement avec une carte de test réussit
- [ ] La page "Payment Success" s'affiche après paiement
- [ ] La redirection vers ActivityRoom fonctionne
- [ ] Le bouton "Book Now" est masqué après paiement réussi
- [ ] L'API check-payment fonctionne correctement

---

## 📱 Test sur Device/Emulator

1. **Installez l'application** :
   ```bash
   ./gradlew installDebug
   ```

2. **Lancez l'application** et suivez les tests ci-dessus

3. **Vérifiez les logs** en temps réel :
   ```bash
   adb logcat | grep -E "Payment|Stripe|okhttp"
   ```

---

## 🔗 Ressources

- [Documentation Stripe Test Cards](https://stripe.com/docs/testing)
- [Stripe PaymentSheet Android](https://stripe.com/docs/payments/accept-a-payment?platform=android)
- [Guide Backend Stripe](./BACKEND_STRIPE_PAYMENT_NESTJS.md)

---

## 💡 Notes Importantes

1. **Mode Test** : Assurez-vous d'utiliser les clés Stripe en mode test (commençant par `sk_test_` et `pk_test_`)
2. **Backend** : Le backend doit être configuré et accessible
3. **Network** : Vérifiez que l'appareil/émulateur a accès à Internet
4. **Permissions** : Aucune permission spéciale n'est requise pour les paiements Stripe

