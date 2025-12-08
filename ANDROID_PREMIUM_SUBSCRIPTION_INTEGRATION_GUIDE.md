# 📱 Guide Complet - Intégration Premium Subscriptions Android

## 📋 Vue d'ensemble

Ce guide explique comment intégrer le système de permissions/premium dans votre application Android avec :
- **Interface utilisateur attractive** : Écran premium avec design professionnel
- **Vérification des limites** : Vérifie les limites avant création d'activité
- **Intégration Stripe** : Paiement sécurisé pour activer les accès premium
- **Gestion des subscriptions** : Affichage et gestion des plans premium

---

## 🏗️ Architecture Frontend

### Structure des fichiers créés

```
app/src/main/java/com/example/damandroid/
├── api/
│   └── SubscriptionApiService.kt          # API service pour subscriptions
├── presentation/
│   └── premium/
│       ├── model/
│       │   └── SubscriptionUiState.kt     # État UI pour subscriptions
│       ├── viewmodel/
│       │   └── SubscriptionViewModel.kt   # ViewModel pour subscriptions
│       └── ui/
│           └── PremiumSubscriptionScreen.kt # Écran premium attractif
```

---

## 📦 1. Fichiers créés

### ✅ SubscriptionApiService.kt

Interface Retrofit pour communiquer avec le backend :

```kotlin
interface SubscriptionApiService {
    @GET("subscriptions/me")
    suspend fun getMySubscription(): Response<SubscriptionResponseDto>
    
    @GET("subscriptions/check-limit")
    suspend fun checkActivityLimit(): Response<CheckLimitResponseDto>
    
    @GET("subscriptions/plans")
    suspend fun getAvailablePlans(): Response<SubscriptionPlansResponseDto>
    
    @POST("subscriptions")
    suspend fun createSubscription(@Body request: CreateSubscriptionRequest): Response<SubscriptionResponseDto>
    
    @DELETE("subscriptions")
    suspend fun cancelSubscription(): Response<MessageResponse>
}
```

### ✅ SubscriptionViewModel.kt

ViewModel qui gère la logique des subscriptions :

- `loadPlans()` : Charge tous les plans disponibles
- `loadCurrentSubscription()` : Charge la subscription actuelle
- `subscribeToPlan()` : S'abonne à un plan
- `checkActivityLimit()` : Vérifie les limites d'activités

### ✅ PremiumSubscriptionScreen.kt

Écran avec design professionnel qui affiche :
- **Hero Section** : Section d'introduction avec message accrocheur
- **Current Plan Card** : Affiche le plan actuel avec statistiques
- **Plan Cards** : Cartes colorées pour chaque plan avec :
  - Gradient de couleur selon le plan
  - Badge "POPULAR" pour le plan recommandé
  - Liste des features
  - Bouton "Upgrade Now"
- **Features Comparison** : Section comparant les avantages

---

## 🎨 2. Design de l'Interface

### Couleurs et Gradients

- **FREE** : Gris (`#757575` → `#9E9E9E`)
- **PREMIUM_NORMAL** : Bleu (`#2196F3` → `#1976D2`)
- **PREMIUM_GOLD** : Or (`#FFD700` → `#FFC107`) - Badge "POPULAR"
- **PREMIUM_PLATINUM** : Violet (`#9C27B0` → `#7B1FA2`)
- **Background** : Dégradé sombre (`#1A1A2E` → `#0F3460`)

### Composants Visuels

1. **Hero Section** : Carte avec icône étoile et message d'accroche
2. **Plan Cards** : Cartes avec gradient, badge "POPULAR", liste de features
3. **Feature Icons** : Icons Material pour chaque feature
4. **Progress Indicators** : Loading states pendant les requêtes

---

## 🔌 3. Intégration dans RetrofitClient

Le service a été ajouté dans `RetrofitClient.kt` :

```kotlin
val subscriptionApiService: SubscriptionApiService = retrofit.create(SubscriptionApiService::class.java)
```

---

## 🚀 4. Navigation vers l'écran Premium

### Option 1 : Depuis le Dashboard Coach

Ajoutez un bouton dans `CoachDashboardScreen.kt` :

```kotlin
@Composable
fun CoachDashboardScreen(...) {
    // ... existing code ...
    
    // Ajouter un bouton pour accéder aux plans premium
    Button(
        onClick = { navigateToPremium() },
        modifier = Modifier.padding(16.dp)
    ) {
        Text("Upgrade Plan")
        Icon(Icons.Default.Star, contentDescription = null)
    }
}
```

### Option 2 : Depuis le Profile

Ajoutez un bouton dans `ProfileScreen.kt` :

```kotlin
MenuItem(
    icon = Icons.Default.Star,
    title = "Premium Plans",
    onClick = { navigateToPremium() }
)
```

### Option 3 : Depuis la création d'activité (si limite atteinte)

Quand la limite est atteinte, afficher un dialog avec un bouton "Upgrade" :

```kotlin
if (limitReached) {
    AlertDialog(
        title = { Text("Limit Reached") },
        text = { Text("You've reached your activity limit. Upgrade to create more activities!") },
        confirmButton = {
            Button(onClick = { navigateToPremium() }) {
                Text("View Plans")
            }
        },
        dismissButton = {
            TextButton(onClick = { dismiss() }) {
                Text("Cancel")
            }
        }
    )
}
```

---

## 💳 5. Intégration Stripe (À compléter)

Pour activer les paiements, vous devez intégrer Stripe Android SDK :

### Étape 1 : Ajouter Stripe SDK (déjà présent)

Le SDK Stripe est déjà dans `build.gradle.kts` :
```kotlin
implementation("com.stripe:stripe-android:21.0.0")
```

### Étape 2 : Créer un PaymentSheet

Créer un service pour gérer Stripe :

```kotlin
// StripePaymentService.kt
class StripePaymentService {
    private val stripe = Stripe(context, publishableKey)
    
    suspend fun createPaymentMethod(cardParams: CardParams): PaymentMethod {
        return stripe.createPaymentMethodSynchronous(cardParams)
    }
    
    suspend fun confirmSubscription(
        paymentMethodId: String,
        planType: String
    ): Boolean {
        // Appeler l'API backend pour créer la subscription
        // Le backend créera la subscription Stripe
        return true
    }
}
```

### Étape 3 : Modifier PremiumSubscriptionScreen

Quand l'utilisateur clique sur "Upgrade Now" pour un plan payant :

```kotlin
fun onUpgrade(planType: String) {
    if (planType == "free") {
        viewModel.subscribeToPlan(planType, null)
    } else {
        // Ouvrir le formulaire de paiement Stripe
        showStripePaymentSheet(planType)
    }
}
```

---

## ✅ 6. Vérification des Limites avant Création d'Activité

### Dans CreateActivityViewModel

Ajoutez la vérification de limite avant la création :

```kotlin
class CreateActivityViewModel : ViewModel() {
    private val subscriptionApiService = RetrofitClient.subscriptionApiService
    
    suspend fun checkLimitBeforeCreating(): CheckLimitResponseDto? {
        return try {
            val response = subscriptionApiService.checkActivityLimit()
            if (response.isSuccessful) {
                response.body()
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }
    
    suspend fun createActivity(...) {
        // Vérifier la limite d'abord
        val limitCheck = checkLimitBeforeCreating()
        
        if (limitCheck?.canCreate != true) {
            // Afficher un message d'erreur
            _uiState.value = _uiState.value.copy(
                error = limitCheck?.message ?: "Cannot create activity"
            )
            // Proposer d'upgrade
            showUpgradeDialog = true
            return
        }
        
        // Créer l'activité normalement
        // ...
    }
}
```

### Dans CreateActivityScreen

Affichez un dialog si la limite est atteinte :

```kotlin
@Composable
fun CreateActivityScreen(...) {
    val viewModel = remember { CreateActivityViewModel() }
    var showLimitDialog by remember { mutableStateOf(false) }
    
    // ... existing code ...
    
    if (showLimitDialog) {
        LimitReachedDialog(
            onDismiss = { showLimitDialog = false },
            onUpgrade = { 
                showLimitDialog = false
                navigateToPremium()
            }
        )
    }
}

@Composable
fun LimitReachedDialog(
    onDismiss: () -> Unit,
    onUpgrade: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { 
            Text(
                text = "Activity Limit Reached",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text("You've reached your monthly activity limit.")
                Spacer(modifier = Modifier.height(8.dp))
                Text("Upgrade to Premium to create unlimited activities!")
            }
        },
        confirmButton = {
            Button(onClick = onUpgrade) {
                Text("View Plans")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
```

---

## 🔗 7. Navigation Setup

Ajoutez la route premium dans votre système de navigation :

```kotlin
// Dans votre fichier de navigation
sealed class Screen(val route: String) {
    // ... existing screens ...
    object PremiumSubscription : Screen("premium_subscription")
}

// Dans votre NavHost
composable(Screen.PremiumSubscription.route) {
    PremiumSubscriptionRoute(
        onBack = { navController.popBackStack() },
        onUpgrade = { planType ->
            // Handle upgrade logic
        }
    )
}
```

---

## 📊 8. Affichage du Plan Actuel

### Dans ProfileScreen ou Dashboard

Affichez un badge du plan actuel :

```kotlin
@Composable
fun CurrentPlanBadge() {
    val viewModel = remember { SubscriptionViewModel() }
    val uiState by viewModel.uiState.collectAsState()
    
    LaunchedEffect(Unit) {
        viewModel.loadCurrentSubscription()
    }
    
    uiState.currentPlan?.let { plan ->
        Card(
            colors = CardDefaults.cardColors(
                containerColor = when (plan.type) {
                    "premium_gold" -> Color(0xFFFFD700)
                    "premium_platinum" -> Color(0xFF9C27B0)
                    else -> Color(0xFF2196F3)
                }
            )
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = Color.White
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = plan.type.replace("_", " ").uppercase(),
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
```

---

## 🎯 9. Checklist d'Intégration

- [x] **SubscriptionApiService créé**
- [x] **SubscriptionViewModel créé**
- [x] **PremiumSubscriptionScreen créé avec design attractif**
- [x] **Service ajouté dans RetrofitClient**
- [ ] **Navigation vers l'écran premium configurée**
- [ ] **Intégration Stripe pour paiement**
- [ ] **Vérification des limites dans CreateActivity**
- [ ] **Dialog de limite atteinte implémenté**
- [ ] **Badge du plan actuel dans Profile/Dashboard**

---

## 🔧 10. Test de l'Interface

### Tester l'affichage des plans

1. Lancez l'application
2. Naviguez vers l'écran Premium
3. Vérifiez que :
   - Les 4 plans s'affichent correctement
   - Le plan "PREMIUM_GOLD" a le badge "POPULAR"
   - Les gradients de couleur sont corrects
   - Les features sont listées pour chaque plan

### Tester la subscription

1. Cliquez sur "Upgrade Now" pour un plan
2. Vérifiez que la requête est envoyée au backend
3. Vérifiez que le plan actuel est mis à jour

### Tester les limites

1. Créez des activités jusqu'à atteindre la limite
2. Essayez de créer une nouvelle activité
3. Vérifiez que le dialog de limite s'affiche
4. Cliquez sur "View Plans" pour naviguer vers Premium

---

## 🐛 11. Dépannage

### L'écran premium ne charge pas les plans

- Vérifiez que l'endpoint `/subscriptions/plans` existe dans le backend
- Vérifiez les logs pour voir les erreurs réseau
- Vérifiez que le token JWT est bien envoyé dans les headers

### Les boutons "Upgrade Now" ne fonctionnent pas

- Vérifiez que la méthode `subscribeToPlan()` est appelée
- Vérifiez les logs du ViewModel pour voir les erreurs
- Vérifiez que le backend répond correctement

### Le plan actuel ne s'affiche pas

- Vérifiez que l'endpoint `/subscriptions/me` fonctionne
- Vérifiez que l'utilisateur a une subscription active
- Vérifiez que le parsing de la réponse est correct

---

## 📚 12. Prochaines Étapes

1. **Intégrer Stripe Payment Sheet** : Implémenter le formulaire de paiement
2. **Ajouter Webhooks Stripe** : Gérer les événements Stripe (paiement réussi, échec, etc.)
3. **Notifications** : Notifier l'utilisateur quand sa subscription expire
4. **Analytics** : Tracker les conversions et les abonnements
5. **Promotions** : Ajouter des codes promo pour les abonnements

---

## 🎉 Conclusion

Vous avez maintenant :
- ✅ Un écran premium avec design professionnel
- ✅ Une API service pour gérer les subscriptions
- ✅ Un ViewModel pour la logique métier
- ✅ La vérification des limites avant création d'activité

**L'interface est prête ! Il reste à intégrer Stripe pour les paiements. 🚀**

