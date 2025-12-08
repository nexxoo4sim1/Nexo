# 💳 Guide Complet : Intégration Stripe pour Abonnements Premium

## 📋 Résumé

Ce guide explique comment intégrer complètement Stripe PaymentSheet pour les abonnements premium dans l'application Android.

---

## ✅ Ce qui a été fait

1. ✅ **Backend API Service** : Ajout de l'endpoint `initializePayment()` dans `SubscriptionApiService.kt`
2. ✅ **ViewModel** : Ajout de la fonction `initializePayment()` dans `SubscriptionViewModel.kt`
3. ✅ **UI State** : Ajout des champs pour gérer le SetupIntent dans `SubscriptionUiState.kt`
4. ✅ **Guide Backend** : Création du guide `BACKEND_STRIPE_SUBSCRIPTION_PAYMENT.md`

---

## 🔧 Ce qui reste à faire

### 1. Backend : Créer l'endpoint `/subscriptions/initialize-payment`

Suivez le guide `BACKEND_STRIPE_SUBSCRIPTION_PAYMENT.md` pour créer cet endpoint dans votre backend NestJS.

**Résumé rapide :**
- Endpoint : `POST /subscriptions/initialize-payment`
- Body : `{ "planType": "premium_gold" }`
- Response : `{ "clientSecret": "...", "setupIntentId": "..." }`

### 2. Frontend : Intégrer PaymentSheet dans PremiumSubscriptionRoute

Modifier `PremiumSubscriptionRoute` pour :
1. Initialiser le paiement quand l'utilisateur clique sur "Upgrade"
2. Afficher le PaymentSheet avec le SetupIntent
3. Après succès, récupérer le paymentMethodId et créer l'abonnement

---

## 🔄 Flux Complet

### Étape 1 : Utilisateur clique sur "Upgrade"

```kotlin
onUpgrade = { planType ->
    viewModel.initializePayment(planType)
}
```

### Étape 2 : Initialiser le paiement (créer SetupIntent)

```kotlin
// Dans SubscriptionViewModel
fun initializePayment(planType: String) {
    // Appelle POST /subscriptions/initialize-payment
    // Retourne clientSecret et setupIntentId
}
```

### Étape 3 : Afficher PaymentSheet

```kotlin
// Dans PremiumSubscriptionRoute
LaunchedEffect(uiState.clientSecret) {
    if (uiState.clientSecret != null && paymentSheet != null) {
        paymentSheet?.presentWithSetupIntent(
            setupIntentClientSecret = uiState.clientSecret!!,
            configuration = PaymentSheet.Configuration(
                merchantDisplayName = "Nexo Sports"
            )
        )
    }
}
```

### Étape 4 : Gérer le résultat du paiement

```kotlin
val paymentResultCallback = PaymentSheetResultCallback { result ->
    when (result) {
        is PaymentSheetResult.Completed -> {
            // Récupérer le paymentMethodId depuis le SetupIntent
            // Créer l'abonnement avec ce paymentMethodId
            viewModel.subscribeToPlan(planType, paymentMethodId)
        }
        is PaymentSheetResult.Canceled -> {
            // L'utilisateur a annulé
            viewModel.resetPaymentState()
        }
        is PaymentSheetResult.Failed -> {
            // Afficher l'erreur
            viewModel.setError("Payment failed: ${result.error.message}")
        }
    }
}
```

### Étape 5 : Récupérer paymentMethodId

**Option A : Backend récupère automatiquement**

Modifier le backend pour accepter `setupIntentId` au lieu de `paymentMethodId` :

```typescript
// Backend
async createSubscription(@Body() body: { type: string, setupIntentId?: string }) {
    let paymentMethodId = body.paymentMethodId;
    
    if (!paymentMethodId && body.setupIntentId) {
        // Récupérer le paymentMethodId depuis le SetupIntent
        const setupIntent = await this.stripe.setupIntents.retrieve(body.setupIntentId);
        paymentMethodId = setupIntent.payment_method as string;
    }
    
    // Créer l'abonnement avec paymentMethodId
}
```

**Option B : Frontend récupère depuis le SetupIntent**

Ajouter un endpoint backend pour récupérer le paymentMethodId :

```typescript
@Get('subscriptions/setup-intent/:setupIntentId/payment-method')
async getPaymentMethodFromSetupIntent(@Param('setupIntentId') setupIntentId: string) {
    const setupIntent = await this.stripe.setupIntents.retrieve(setupIntentId);
    return { paymentMethodId: setupIntent.payment_method };
}
```

---

## 📝 Code Frontend Complet (à intégrer)

### Modifier PremiumSubscriptionRoute

```kotlin
@Composable
fun PremiumSubscriptionRoute(
    onBack: () -> Unit,
    onUpgrade: (String) -> Unit,
    // ... autres paramètres
) {
    val viewModel = remember { SubscriptionViewModel() }
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val mainActivity = context as? MainActivity
    val paymentSheet = mainActivity?.paymentSheet
    
    // Initialiser le paiement quand l'utilisateur clique sur Upgrade
    val handleUpgrade = { planType: String ->
        if (planType == "free") {
            viewModel.subscribeToPlan(planType, null)
        } else {
            // Pour les plans payants, initialiser le paiement
            viewModel.initializePayment(planType)
        }
    }
    
    // Afficher PaymentSheet quand clientSecret est disponible
    LaunchedEffect(uiState.clientSecret, uiState.selectedPlanType) {
        if (uiState.clientSecret != null && 
            uiState.selectedPlanType != null && 
            paymentSheet != null &&
            !uiState.isInitializingPayment) {
            try {
                paymentSheet.presentWithSetupIntent(
                    setupIntentClientSecret = uiState.clientSecret!!,
                    configuration = PaymentSheet.Configuration(
                        merchantDisplayName = "Nexo Sports"
                    )
                )
            } catch (e: Exception) {
                android.util.Log.e("PremiumSubscription", "Error showing payment sheet", e)
                viewModel.setError("Erreur lors de l'affichage du formulaire de paiement")
            }
        }
    }
    
    // Callback pour gérer le résultat du paiement
    val paymentResultCallback = remember {
        PaymentSheetResultCallback { result ->
            when (result) {
                is PaymentSheetResult.Completed -> {
                    // Récupérer le paymentMethodId et créer l'abonnement
                    uiState.setupIntentId?.let { setupIntentId ->
                        // Option 1 : Backend récupère automatiquement
                        viewModel.subscribeToPlan(
                            uiState.selectedPlanType ?: "",
                            null, // Backend utilisera setupIntentId
                            setupIntentId
                        )
                    } ?: run {
                        viewModel.setError("Erreur : SetupIntent ID manquant")
                    }
                }
                is PaymentSheetResult.Canceled -> {
                    android.util.Log.d("PremiumSubscription", "Payment canceled")
                    viewModel.resetPaymentState()
                }
                is PaymentSheetResult.Failed -> {
                    android.util.Log.e("PremiumSubscription", "Payment failed: ${result.error}")
                    viewModel.setError("Échec du paiement : ${result.error.message}")
                }
            }
        }
    }
    
    // Enregistrer le callback dans MainActivity
    LaunchedEffect(paymentResultCallback, mainActivity) {
        mainActivity?.paymentResultCallback = paymentResultCallback
    }
    
    DisposableEffect(Unit) {
        onDispose {
            mainActivity?.paymentResultCallback = null
        }
    }
    
    PremiumSubscriptionScreen(
        state = uiState,
        onBack = onBack,
        onUpgrade = handleUpgrade,
        // ... autres callbacks
    )
}
```

---

## ⚠️ Notes Importantes

1. **SetupIntent vs PaymentIntent** :
   - **SetupIntent** : Pour collecter la méthode de paiement (recommandé pour abonnements)
   - **PaymentIntent** : Pour un paiement immédiat unique

2. **Récupérer paymentMethodId** :
   - Le backend doit récupérer le paymentMethodId depuis le SetupIntent
   - Ou créer un endpoint pour que le frontend récupère le paymentMethodId

3. **Alternative Simplifiée** :
   - Au lieu d'utiliser SetupIntent, vous pouvez utiliser PaymentIntent pour le premier paiement
   - Puis créer l'abonnement Stripe avec le paymentMethodId récupéré

---

## 🚀 Prochaines Étapes

1. **Backend** : Créer l'endpoint `/subscriptions/initialize-payment` (voir `BACKEND_STRIPE_SUBSCRIPTION_PAYMENT.md`)
2. **Backend** : Modifier l'endpoint `/subscriptions` pour accepter `setupIntentId` en option
3. **Frontend** : Intégrer le PaymentSheet dans `PremiumSubscriptionRoute` (code ci-dessus)
4. **Frontend** : Modifier `SubscriptionViewModel.subscribeToPlan()` pour accepter `setupIntentId`
5. **Tester** : Tester le flux complet d'upgrade premium

---

## 📚 Références

- Guide Backend : `BACKEND_STRIPE_SUBSCRIPTION_PAYMENT.md`
- Stripe SetupIntent Docs : https://stripe.com/docs/payments/setup-intents
- PaymentSheet Android : https://stripe.com/docs/payments/accept-a-payment?platform=android

---

Une fois le backend configuré, l'intégration frontend sera complète et fonctionnelle ! 🎉

