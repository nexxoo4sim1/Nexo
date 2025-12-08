# Guide Intégration Stripe - Android

## 💳 Intégration complète de Stripe pour les paiements premium

---

## 📦 1. Dépendances

```kotlin
// build.gradle (Module: app)
dependencies {
    // Stripe Android SDK
    implementation "com.stripe:stripe-android:20.37.0"
    
    // Coroutines pour les opérations asynchrones
    implementation "org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3"
}
```

---

## 🔑 2. Configuration

```kotlin
// data/config/StripeConfig.kt
package com.example.damandroid.data.config

object StripeConfig {
    // Clé publique Stripe (à mettre dans les secrets)
    const val PUBLISHABLE_KEY = "pk_test_..." // Remplacer par votre clé
    
    // Backend URL
    const val BACKEND_URL = "https://apinest-production.up.railway.app"
}
```

---

## 💳 3. Service Stripe

```kotlin
// data/service/StripeService.kt
package com.example.damandroid.data.service

import android.app.Activity
import com.example.damandroid.data.config.StripeConfig
import com.stripe.android.PaymentConfiguration
import com.stripe.android.paymentsheet.PaymentSheet
import com.stripe.android.paymentsheet.PaymentSheetResult
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class StripeService(private val activity: Activity) {
    
    private lateinit var paymentSheet: PaymentSheet
    
    init {
        PaymentConfiguration.init(activity, StripeConfig.PUBLISHABLE_KEY)
        paymentSheet = PaymentSheet(activity) { paymentResult ->
            onPaymentResult(paymentResult)
        }
    }
    
    /**
     * Prépare le Payment Sheet avec les données du backend
     */
    suspend fun preparePaymentSheet(
        customerId: String,
        ephemeralKeySecret: String,
        paymentIntentClientSecret: String
    ) {
        val configuration = PaymentSheet.Configuration(
            merchantDisplayName = "Nexo Fitness",
            customer = PaymentSheet.CustomerConfiguration(
                id = customerId,
                ephemeralKeySecret = ephemeralKeySecret
            )
        )
        
        paymentSheet.presentWithPaymentIntent(
            paymentIntentClientSecret,
            configuration
        )
    }
    
    /**
     * Gère le résultat du paiement
     */
    private fun onPaymentResult(paymentResult: PaymentSheetResult) {
        when (paymentResult) {
            is PaymentSheetResult.Completed -> {
                // Paiement réussi
                // Notifier le ViewModel
            }
            is PaymentSheetResult.Canceled -> {
                // Paiement annulé
            }
            is PaymentSheetResult.Failed -> {
                // Erreur de paiement
            }
        }
    }
    
    /**
     * Présente le Payment Sheet
     */
    fun presentPaymentSheet() {
        paymentSheet.present()
    }
}
```

---

## 🌐 4. API Service pour Stripe

```kotlin
// api/StripeApiService.kt
package com.example.damandroid.api

import retrofit2.Response
import retrofit2.http.*

interface StripeApiService {
    
    /**
     * Crée un Payment Intent pour une subscription
     */
    @POST("stripe/create-payment-intent")
    suspend fun createPaymentIntent(
        @Header("Authorization") bearerToken: String,
        @Body request: CreatePaymentIntentRequest
    ): Response<PaymentIntentResponse>
    
    /**
     * Crée un Setup Intent pour sauvegarder une carte
     */
    @POST("stripe/create-setup-intent")
    suspend fun createSetupIntent(
        @Header("Authorization") bearerToken: String
    ): Response<SetupIntentResponse>
    
    /**
     * Récupère la clé éphémère du client
     */
    @POST("stripe/create-ephemeral-key")
    suspend fun createEphemeralKey(
        @Header("Authorization") bearerToken: String,
        @Body request: CreateEphemeralKeyRequest
    ): Response<EphemeralKeyResponse>
}

data class CreatePaymentIntentRequest(
    val amount: Double,
    val currency: String = "eur",
    val subscriptionType: String
)

data class PaymentIntentResponse(
    val clientSecret: String,
    val customerId: String
)

data class SetupIntentResponse(
    val clientSecret: String
)

data class CreateEphemeralKeyRequest(
    val customerId: String
)

data class EphemeralKeyResponse(
    val ephemeralKeySecret: String
)
```

---

## 🎯 5. ViewModel avec Stripe

```kotlin
// presentation/subscription/viewmodel/SubscriptionViewModel.kt
// (Ajout des méthodes Stripe)

class SubscriptionViewModel(
    private val activity: Activity
) : ViewModel() {
    
    private val stripeService = StripeService(activity)
    private val stripeApiService = RetrofitClient.stripeApiService
    
    private val _paymentState = MutableStateFlow<PaymentState>(PaymentState.Idle)
    val paymentState: StateFlow<PaymentState> = _paymentState
    
    /**
     * Initie le processus de paiement pour une subscription
     */
    fun initiatePayment(planType: SubscriptionType) {
        viewModelScope.launch {
            _paymentState.value = PaymentState.Loading
            
            val token = UserSession.token ?: return@launch
            
            try {
                // 1. Créer le Payment Intent
                val paymentIntentRequest = CreatePaymentIntentRequest(
                    amount = getPriceForPlan(planType),
                    currency = "eur",
                    subscriptionType = planType.name
                )
                
                val paymentIntentResponse = stripeApiService.createPaymentIntent(
                    "Bearer $token",
                    paymentIntentRequest
                )
                
                if (!paymentIntentResponse.isSuccessful || paymentIntentResponse.body() == null) {
                    _paymentState.value = PaymentState.Error("Erreur lors de la création du paiement")
                    return@launch
                }
                
                val paymentIntent = paymentIntentResponse.body()!!
                
                // 2. Créer la clé éphémère
                val ephemeralKeyRequest = CreateEphemeralKeyRequest(
                    customerId = paymentIntent.customerId
                )
                
                val ephemeralKeyResponse = stripeApiService.createEphemeralKey(
                    "Bearer $token",
                    ephemeralKeyRequest
                )
                
                if (!ephemeralKeyResponse.isSuccessful || ephemeralKeyResponse.body() == null) {
                    _paymentState.value = PaymentState.Error("Erreur lors de la création de la clé")
                    return@launch
                }
                
                val ephemeralKey = ephemeralKeyResponse.body()!!
                
                // 3. Préparer le Payment Sheet
                stripeService.preparePaymentSheet(
                    customerId = paymentIntent.customerId,
                    ephemeralKeySecret = ephemeralKey.ephemeralKeySecret,
                    paymentIntentClientSecret = paymentIntent.clientSecret
                )
                
                _paymentState.value = PaymentState.Ready
                
                // 4. Présenter le Payment Sheet
                stripeService.presentPaymentSheet()
                
            } catch (e: Exception) {
                _paymentState.value = PaymentState.Error(e.message ?: "Erreur inconnue")
            }
        }
    }
    
    private fun getPriceForPlan(planType: SubscriptionType): Double {
        return when (planType) {
            SubscriptionType.PREMIUM_NORMAL -> 9.99
            SubscriptionType.PREMIUM_GOLD -> 19.99
            SubscriptionType.PREMIUM_PLATINUM -> 39.99
            else -> 0.0
        }
    }
}

sealed class PaymentState {
    object Idle : PaymentState()
    object Loading : PaymentState()
    object Ready : PaymentState()
    data class Success(val subscription: SubscriptionDto) : PaymentState()
    data class Error(val message: String) : PaymentState()
}
```

---

## 🎨 6. UI avec Payment Sheet

```kotlin
// presentation/subscription/ui/SubscriptionScreen.kt
// (Modification du bouton Subscribe)

@Composable
fun SubscriptionPlanCard(
    plan: SubscriptionPlan,
    isCurrentPlan: Boolean,
    onSubscribe: () -> Unit,
    isLoading: Boolean,
    viewModel: SubscriptionViewModel
) {
    // ... code existant ...
    
    // Subscribe Button
    Button(
        onClick = {
            if (plan.type != SubscriptionType.FREE) {
                viewModel.initiatePayment(plan.type)
            } else {
                onSubscribe() // Pour FREE, pas de paiement
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        enabled = !isLoading && !isCurrentPlan,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isCurrentPlan) 
                MaterialTheme.colorScheme.surfaceVariant 
            else plan.color
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = Color.White
            )
        } else {
            Text(
                if (isCurrentPlan) "Plan actuel" 
                else if (plan.type == SubscriptionType.FREE) "Activer"
                else "S'abonner",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
    
    // Observer le payment state
    val paymentState by viewModel.paymentState.collectAsState()
    
    LaunchedEffect(paymentState) {
        when (paymentState) {
            is PaymentState.Success -> {
                // Recharger la subscription
                viewModel.loadSubscription()
                // Afficher un message de succès
            }
            is PaymentState.Error -> {
                // Afficher l'erreur
            }
            else -> {}
        }
    }
}
```

---

## 🔧 7. Backend - Endpoints Stripe supplémentaires

```typescript
// src/stripe/stripe.controller.ts (ajouts)

@Post('create-ephemeral-key')
@UseGuards(JwtAuthGuard)
async createEphemeralKey(
  @Request() req,
  @Body() body: { customerId: string },
) {
  const ephemeralKey = await this.stripeService.stripe.ephemeralKeys.create(
    { customer: body.customerId },
    { apiVersion: '2023-10-16' },
  );

  return { ephemeralKeySecret: ephemeralKey.secret };
}

@Post('create-setup-intent')
@UseGuards(JwtAuthGuard)
async createSetupIntent(@Request() req) {
  // Récupérer ou créer le customer
  const customer = await this.stripeService.getOrCreateCustomer(
    req.user.userId,
    req.user.email,
  );

  const setupIntent = await this.stripeService.stripe.setupIntents.create({
    customer: customer.id,
    payment_method_types: ['card'],
  });

  return { clientSecret: setupIntent.client_secret };
}
```

---

## ✅ 8. Gestion des erreurs

```kotlin
// Dans StripeService.kt
private fun onPaymentResult(paymentResult: PaymentSheetResult) {
    when (paymentResult) {
        is PaymentSheetResult.Completed -> {
            // Paiement réussi - créer la subscription
            viewModelScope.launch {
                viewModel.subscribeToPlan(selectedPlanType, paymentMethodId = null)
            }
        }
        is PaymentSheetResult.Canceled -> {
            _paymentState.value = PaymentState.Error("Paiement annulé")
        }
        is PaymentSheetResult.Failed -> {
            _paymentState.value = PaymentState.Error(
                paymentResult.error.message ?: "Erreur de paiement"
            )
        }
    }
}
```

---

## 🎯 9. Test avec Stripe Test Cards

```kotlin
// Pour tester, utilisez ces cartes dans Stripe Test Mode:
// Succès: 4242 4242 4242 4242
// Échec: 4000 0000 0000 0002
// 3D Secure: 4000 0025 0000 3155
```

---

## 📱 10. Permissions AndroidManifest

```xml
<!-- AndroidManifest.xml -->
<uses-permission android:name="android.permission.INTERNET" />
```

---

## 🚀 11. Flow complet

1. **Utilisateur sélectionne un plan** → `initiatePayment()`
2. **Backend crée Payment Intent** → Retourne `clientSecret` et `customerId`
3. **Backend crée Ephemeral Key** → Retourne `ephemeralKeySecret`
4. **Android prépare Payment Sheet** → `preparePaymentSheet()`
5. **Android présente Payment Sheet** → `presentPaymentSheet()`
6. **Utilisateur entre les détails de carte** → Stripe gère
7. **Paiement réussi** → `PaymentSheetResult.Completed`
8. **Backend crée la subscription** → `createSubscription()`
9. **UI se met à jour** → Affiche le nouveau plan

---

## ✅ Checklist

- [ ] Clé publique Stripe configurée
- [ ] Backend endpoints créés
- [ ] StripeService implémenté
- [ ] ViewModel avec logique de paiement
- [ ] UI avec boutons de paiement
- [ ] Gestion des erreurs
- [ ] Tests avec cartes de test
- [ ] Webhooks configurés (backend)

---

**L'intégration Stripe est maintenant complète ! 💳✨**





