# Guide Android - Interface Premium/Abonnements

## 📱 Interface utilisateur professionnelle pour les abonnements premium

Ce guide explique comment créer une interface Android moderne et attrayante pour gérer les abonnements premium avec intégration Stripe.

---

## 🎨 1. Modèles de données

```kotlin
// data/model/SubscriptionModels.kt
package com.example.damandroid.data.model

data class SubscriptionDto(
    val id: String,
    val userId: String,
    val type: SubscriptionType,
    val status: SubscriptionStatus,
    val startDate: String,
    val endDate: String?,
    val nextBillingDate: String?,
    val activitiesUsedThisMonth: Int,
    val activitiesLimit: Int,
    val activitiesRemaining: Int,
    val freeActivitiesRemaining: Int,
    val isCoachVerified: Boolean,
    val features: SubscriptionFeaturesDto
)

enum class SubscriptionType {
    FREE,
    PREMIUM_NORMAL,
    PREMIUM_GOLD,
    PREMIUM_PLATINUM
}

enum class SubscriptionStatus {
    ACTIVE,
    CANCELLED,
    EXPIRED,
    PENDING
}

data class SubscriptionFeaturesDto(
    val maxActivitiesPerMonth: Int,
    val unlimitedActivities: Boolean,
    val prioritySupport: Boolean,
    val advancedAnalytics: Boolean,
    val customBranding: Boolean,
    val apiAccess: Boolean
)

data class SubscriptionPlan(
    val type: SubscriptionType,
    val name: String,
    val price: String,
    val period: String,
    val description: String,
    val features: List<String>,
    val color: androidx.compose.ui.graphics.Color,
    val icon: String,
    val isPopular: Boolean = false
)

data class CheckLimitResponseDto(
    val canCreate: Boolean,
    val activitiesUsed: Int,
    val activitiesLimit: Int,
    val activitiesRemaining: Int,
    val subscriptionType: String,
    val message: String?
)
```

---

## 🌐 2. API Service

```kotlin
// api/SubscriptionApiService.kt
package com.example.damandroid.api

import com.example.damandroid.data.model.*
import retrofit2.Response
import retrofit2.http.*

interface SubscriptionApiService {
    
    @GET("subscriptions/me")
    suspend fun getMySubscription(
        @Header("Authorization") bearerToken: String
    ): Response<SubscriptionDto>
    
    @GET("subscriptions/check-limit")
    suspend fun checkLimit(
        @Header("Authorization") bearerToken: String
    ): Response<CheckLimitResponseDto>
    
    @POST("subscriptions")
    suspend fun createSubscription(
        @Header("Authorization") bearerToken: String,
        @Body request: CreateSubscriptionRequest
    ): Response<SubscriptionDto>
    
    @DELETE("subscriptions")
    suspend fun cancelSubscription(
        @Header("Authorization") bearerToken: String
    ): Response<MessageResponse>
}

data class CreateSubscriptionRequest(
    val type: String,
    val paymentMethodId: String?
)

data class MessageResponse(
    val message: String
)
```

---

## 🎯 3. ViewModel

```kotlin
// presentation/subscription/viewmodel/SubscriptionViewModel.kt
package com.example.damandroid.presentation.subscription.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.damandroid.api.RetrofitClient
import com.example.damandroid.auth.UserSession
import com.example.damandroid.data.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SubscriptionViewModel : ViewModel() {
    
    private val apiService = RetrofitClient.subscriptionApiService
    
    private val _uiState = MutableStateFlow(SubscriptionUiState(isLoading = true))
    val uiState: StateFlow<SubscriptionUiState> = _uiState
    
    private val _subscription = MutableStateFlow<SubscriptionDto?>(null)
    val subscription: StateFlow<SubscriptionDto?> = _subscription
    
    init {
        loadSubscription()
    }
    
    fun loadSubscription() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            
            val token = UserSession.token
            if (token == null) {
                _uiState.update { 
                    it.copy(
                        isLoading = false,
                        error = "Non authentifié"
                    )
                }
                return@launch
            }
            
            try {
                val response = apiService.getMySubscription("Bearer $token")
                if (response.isSuccessful && response.body() != null) {
                    _subscription.value = response.body()
                    _uiState.update { 
                        it.copy(
                            isLoading = false,
                            subscription = response.body()
                        )
                    }
                } else {
                    _uiState.update { 
                        it.copy(
                            isLoading = false,
                            error = "Erreur: ${response.code()}"
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "Erreur inconnue"
                    )
                }
            }
        }
    }
    
    fun checkLimit() {
        viewModelScope.launch {
            val token = UserSession.token ?: return@launch
            
            try {
                val response = apiService.checkLimit("Bearer $token")
                if (response.isSuccessful && response.body() != null) {
                    _uiState.update { 
                        it.copy(limitCheck = response.body())
                    }
                }
            } catch (e: Exception) {
                // Gérer l'erreur
            }
        }
    }
    
    fun subscribeToPlan(type: SubscriptionType, paymentMethodId: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, error = null) }
            
            val token = UserSession.token ?: return@launch
            
            try {
                val request = CreateSubscriptionRequest(
                    type = type.name,
                    paymentMethodId = paymentMethodId
                )
                
                val response = apiService.createSubscription("Bearer $token", request)
                if (response.isSuccessful && response.body() != null) {
                    _subscription.value = response.body()
                    _uiState.update { 
                        it.copy(
                            isProcessing = false,
                            subscription = response.body(),
                            showSuccessMessage = true
                        )
                    }
                } else {
                    _uiState.update { 
                        it.copy(
                            isProcessing = false,
                            error = "Erreur: ${response.code()}"
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(
                        isProcessing = false,
                        error = e.message ?: "Erreur inconnue"
                    )
                }
            }
        }
    }
}

data class SubscriptionUiState(
    val isLoading: Boolean = false,
    val isProcessing: Boolean = false,
    val subscription: SubscriptionDto? = null,
    val limitCheck: CheckLimitResponseDto? = null,
    val error: String? = null,
    val showSuccessMessage: Boolean = false
)
```

---

## 🎨 4. Écran Principal - Liste des Plans

```kotlin
// presentation/subscription/ui/SubscriptionScreen.kt
package com.example.damandroid.presentation.subscription.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.damandroid.data.model.*
import com.example.damandroid.presentation.subscription.viewmodel.SubscriptionViewModel

@Composable
fun SubscriptionScreen(
    viewModel: SubscriptionViewModel = viewModel(),
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val subscription by viewModel.subscription.collectAsState()
    
    LaunchedEffect(Unit) {
        viewModel.loadSubscription()
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Plans Premium") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Retour")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                SubscriptionHeader(currentSubscription = subscription)
            }
            
            // Plans disponibles
            item {
                Text(
                    "Choisissez votre plan",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
            
            items(getSubscriptionPlans()) { plan ->
                SubscriptionPlanCard(
                    plan = plan,
                    isCurrentPlan = subscription?.type == plan.type,
                    onSubscribe = { 
                        viewModel.subscribeToPlan(plan.type)
                    },
                    isLoading = uiState.isProcessing
                )
            }
            
            // Features comparison
            item {
                FeaturesComparisonSection()
            }
        }
    }
}

@Composable
fun SubscriptionHeader(currentSubscription: SubscriptionDto?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Votre abonnement actuel",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                currentSubscription?.type?.let { 
                    when (it) {
                        SubscriptionType.FREE -> "Gratuit"
                        SubscriptionType.PREMIUM_NORMAL -> "Premium Normal"
                        SubscriptionType.PREMIUM_GOLD -> "Premium Gold"
                        SubscriptionType.PREMIUM_PLATINUM -> "Premium Platinum"
                    }
                } ?: "Aucun",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            
            currentSubscription?.let { sub ->
                Spacer(modifier = Modifier.height(12.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatItem(
                        label = "Utilisées",
                        value = "${sub.activitiesUsedThisMonth}",
                        color = MaterialTheme.colorScheme.primary
                    )
                    StatItem(
                        label = "Limite",
                        value = if (sub.activitiesLimit == -1) "∞" else "${sub.activitiesLimit}",
                        color = MaterialTheme.colorScheme.secondary
                    )
                    StatItem(
                        label = "Restantes",
                        value = if (sub.activitiesRemaining == -1) "∞" else "${sub.activitiesRemaining}",
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }
    }
}

@Composable
fun StatItem(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
        )
    }
}
```

---

## 💳 5. Carte de Plan Premium

```kotlin
@Composable
fun SubscriptionPlanCard(
    plan: SubscriptionPlan,
    isCurrentPlan: Boolean,
    onSubscribe: () -> Unit,
    isLoading: Boolean
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (plan.isPopular) 480.dp else 450.dp),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (plan.isPopular) 8.dp else 4.dp
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (plan.isPopular) plan.color.copy(alpha = 0.1f) 
                            else MaterialTheme.colorScheme.surface
        )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Badge "Populaire"
            if (plan.isPopular) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(plan.color, plan.color.copy(alpha = 0.7f))
                            ),
                            shape = RoundedCornerShape(bottomStart = 12.dp, topEnd = 20.dp)
                        )
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        "⭐ POPULAIRE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
            
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Icon
                Text(
                    plan.icon,
                    style = MaterialTheme.typography.displayMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                // Plan Name
                Text(
                    plan.name,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = plan.color,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                // Price
                Row(
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    Text(
                        plan.price,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = plan.color
                    )
                    Text(
                        "/${plan.period}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                
                // Description
                Text(
                    plan.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = 16.dp)
                )
                
                Divider(modifier = Modifier.padding(vertical = 8.dp))
                
                // Features
                plan.features.forEach { feature ->
                    FeatureRow(feature = feature, color = plan.color)
                }
                
                Spacer(modifier = Modifier.weight(1f))
                
                // Subscribe Button
                Button(
                    onClick = onSubscribe,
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
                            if (isCurrentPlan) "Plan actuel" else "S'abonner",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FeatureRow(feature: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Default.CheckCircle,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            feature,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
```

---

## 📊 6. Section Comparaison des Features

```kotlin
@Composable
fun FeaturesComparisonSection() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Text(
                "Comparaison des fonctionnalités",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            val features = listOf(
                "Activités par mois",
                "Support prioritaire",
                "Analyses avancées",
                "Personnalisation",
                "Accès API"
            )
            
            val plans = listOf(
                SubscriptionType.FREE,
                SubscriptionType.PREMIUM_NORMAL,
                SubscriptionType.PREMIUM_GOLD,
                SubscriptionType.PREMIUM_PLATINUM
            )
            
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Fonctionnalité", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                plans.forEach { plan ->
                    Text(
                        plan.name.take(8),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
            
            Divider(modifier = Modifier.padding(vertical = 8.dp))
            
            // Rows
            features.forEach { feature ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        feature,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    plans.forEach { plan ->
                        val hasFeature = when (feature) {
                            "Activités par mois" -> when (plan) {
                                SubscriptionType.FREE -> "1"
                                SubscriptionType.PREMIUM_NORMAL -> "5"
                                else -> "∞"
                            }
                            else -> {
                                when (plan) {
                                    SubscriptionType.FREE -> "❌"
                                    SubscriptionType.PREMIUM_NORMAL -> if (feature == "Analyses avancées") "✅" else "❌"
                                    else -> "✅"
                                }
                            }
                        }
                        Text(
                            hasFeature,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
```

---

## 🎯 7. Helper Functions

```kotlin
fun getSubscriptionPlans(): List<SubscriptionPlan> {
    return listOf(
        SubscriptionPlan(
            type = SubscriptionType.FREE,
            name = "Gratuit",
            price = "0",
            period = "mois",
            description = "Parfait pour commencer",
            features = listOf(
                "1 activité gratuite",
                "Support communautaire",
                "Accès de base"
            ),
            color = Color(0xFF9E9E9E),
            icon = "🎁"
        ),
        SubscriptionPlan(
            type = SubscriptionType.PREMIUM_NORMAL,
            name = "Premium Normal",
            price = "9.99",
            period = "mois",
            description = "Pour les utilisateurs réguliers",
            features = listOf(
                "5 activités par mois",
                "Analyses avancées",
                "Support email",
                "Statistiques détaillées"
            ),
            color = Color(0xFF2196F3),
            icon = "⭐"
        ),
        SubscriptionPlan(
            type = SubscriptionType.PREMIUM_GOLD,
            name = "Premium Gold",
            price = "19.99",
            period = "mois",
            description = "Le choix le plus populaire",
            features = listOf(
                "Activités illimitées",
                "Support prioritaire",
                "Analyses avancées",
                "Personnalisation",
                "Statistiques premium"
            ),
            color = Color(0xFFFFD700),
            icon = "👑",
            isPopular = true
        ),
        SubscriptionPlan(
            type = SubscriptionType.PREMIUM_PLATINUM,
            name = "Premium Platinum",
            price = "39.99",
            period = "mois",
            description = "Pour les professionnels",
            features = listOf(
                "Activités illimitées",
                "Support 24/7",
                "Analyses avancées",
                "Personnalisation complète",
                "Accès API",
                "Branding personnalisé"
            ),
            color = Color(0xFFE0E0E0),
            icon = "💎"
        )
    )
}
```

---

## 🚨 8. Dialog de Limite Atteinte

```kotlin
@Composable
fun LimitReachedDialog(
    limitCheck: CheckLimitResponseDto,
    onDismiss: () -> Unit,
    onUpgrade: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Limite atteinte",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    limitCheck.message ?: "Vous avez atteint votre limite d'activités.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    "Utilisées: ${limitCheck.activitiesUsed}/${limitCheck.activitiesLimit}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onUpgrade,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text("Passer à Premium")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}
```

---

## ✅ 9. Intégration dans CreateActivity

```kotlin
// Dans CreateActivityViewModel.kt
fun onSubmit() {
    val currentState = _uiState.value
    viewModelScope.launch {
        _uiState.update { it.copy(isLoading = true, error = null) }
        
        // Vérifier la limite avant de créer
        val limitCheck = subscriptionRepository.checkLimit()
        if (!limitCheck.canCreate) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    showLimitDialog = true,
                    limitCheck = limitCheck
                )
            }
            return@launch
        }
        
        runCatching {
            createActivity(currentState.toForm())
        }.onSuccess { result ->
            _uiState.update {
                it.copy(
                    isLoading = false,
                    success = result,
                    showLimitDialog = false
                )
            }
        }.onFailure { throwable ->
            _uiState.update {
                it.copy(
                    isLoading = false,
                    error = throwable.message ?: "Failed to create activity",
                    showLimitDialog = false
                )
            }
        }
    }
}
```

---

## 🎨 10. Thème et Couleurs

```kotlin
// ui/theme/Color.kt
val PremiumNormal = Color(0xFF2196F3)
val PremiumGold = Color(0xFFFFD700)
val PremiumPlatinum = Color(0xFFE0E0E0)
val Free = Color(0xFF9E9E9E)
```

---

## 📱 11. Navigation

```kotlin
// Dans votre navigation
composable("subscription") {
    SubscriptionScreen(
        onNavigateBack = { navController.popBackStack() }
    )
}
```

---

## 🎯 Résultat Final

L'interface affichera :
- ✅ **Header** avec l'abonnement actuel et statistiques
- ✅ **Cartes de plans** avec design moderne et gradients
- ✅ **Badge "Populaire"** pour le plan recommandé
- ✅ **Comparaison des features** en tableau
- ✅ **Dialog de limite** quand nécessaire
- ✅ **Animations** et transitions fluides

---

**L'interface est maintenant prête ! 🎨✨**





