# 🔑 Configuration de la Clé Publique Stripe

## 🎯 Objectif

Ce guide explique comment obtenir et configurer votre clé publique Stripe (Publishable Key) pour l'application Android.

## 📋 Étapes

### 1. Obtenir votre Clé Publique Stripe

1. **Connectez-vous à votre compte Stripe** : https://dashboard.stripe.com/
2. **Allez dans "Developers"** → **"API keys"** (dans le menu de gauche)
3. **Trouvez la section "Publishable key"**
4. **Copiez la clé publique** (elle commence par `pk_test_` pour le mode test ou `pk_live_` pour le mode production)

   **Exemple de clé de test :**
   ```
   pk_test_51SYcLW56MHhsen2T0xK8vJ5qY3Z4N6m7P8Q9R0S1T2U3V4W5X6Y7Z8A9B0C1D2E3F4G5H6I7J8K9L0M1N2O3P4Q5R6S7T8U9V0W1X2Y3Z4
   ```

### 2. Configurer la Clé dans l'Application

1. **Ouvrez le fichier** : `app/src/main/res/values/strings.xml`
2. **Trouvez la ligne** : `<string name="stripe_publishable_key">...</string>`
3. **Remplacez la valeur** par votre vraie clé publique Stripe :

   ```xml
   <string name="stripe_publishable_key">pk_test_VOTRE_CLE_PUBLIQUE_ICI</string>
   ```

### 3. Vérifier la Configuration

1. **Recompilez l'application** : `./gradlew clean assembleDebug`
2. **Installez l'application** sur votre appareil
3. **Testez le paiement** en cliquant sur "Book Now" pour une activité payante

## ⚠️ Important

- **Ne partagez JAMAIS votre clé secrète** (Secret Key) dans le code Android
- **Utilisez uniquement la clé publique** (Publishable Key) dans l'application Android
- **La clé secrète** doit rester sur le serveur backend uniquement
- **Pour le développement**, utilisez les clés de test (`pk_test_...`)
- **Pour la production**, utilisez les clés de production (`pk_live_...`)

## 🔍 Vérification

Après avoir configuré la clé, vous devriez voir dans les logs :

```
✅ PaymentConfiguration initialized with publishable key
✅ PaymentSheet created successfully in onCreate
```

Si vous voyez ces messages, la configuration est correcte !

## 🐛 Dépannage

Si vous rencontrez l'erreur `PaymentConfiguration was not initialized` :

1. Vérifiez que la clé publique est correctement ajoutée dans `strings.xml`
2. Vérifiez que la clé commence par `pk_test_` ou `pk_live_`
3. Vérifiez que `PaymentConfiguration.init()` est appelé dans `MainActivity.onCreate()`
4. Nettoyez et reconstruisez l'application : `./gradlew clean assembleDebug`

