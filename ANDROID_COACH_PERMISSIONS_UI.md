# 🎨 Guide Complet - Interface Android pour Permissions Coach

## 📋 Vue d'ensemble

Ce guide implémente une interface Android complète pour gérer les permissions/abonnements des coachs avec :
- **Page des Plans d'Abonnement** : Design professionnel avec tous les types d'accès
- **FloatingActionButton** : Accès rapide depuis l'écran principal
- **Intégration Stripe** : Paiement sécurisé pour activer les abonnements
- **Vérification des limites** : Affichage du statut actuel et des limites

---

## 🏗️ Structure Android

```
app/src/main/java/com/example/damandroid/
├── presentation/
│   └── subscription/
│       ├── ui/
│       │   ├── SubscriptionPlansScreen.kt
│       │   └── SubscriptionPlanCard.kt
│       ├── viewmodel/
│       │   └── SubscriptionViewModel.kt
│       ├── model/
│       │   └── SubscriptionModels.kt
│       └── data/
│           ├── SubscriptionRepository.kt
│           ├── SubscriptionRemoteDataSource.kt
│           └── SubscriptionApiService.kt
```

---

## 📦 1. Modèles de Données

```kotlin
// app/src/main/java/com/example/damandroid/presentation/subscription/model/SubscriptionModels.kt
package com.example.damandroid.presentation.subscription.model

data class SubscriptionPlan(
    val id: String,
    val name: String,
    val type: String,
    val price: Double,
    val currency: String,
    val interval: String,
    val activitiesLimit: Int, // -1 pour illimité
    val features: SubscriptionFeatures,
    val popular: Boolean = false,
    val stripePriceId: String,
    val description: String
)

data class SubscriptionFeatures(
    val maxActivitiesPerMonth: Int,
    val unlimitedActivities: Boolean,
    val prioritySupport: Boolean,
    val advancedAnalytics: Boolean,
    val customBranding: Boolean,
    val apiAccess: Boolean,
    val featuredListing: Boolean
)

data class SubscriptionResponse(
    val id: String,
    val userId: String,
    val type: String,
    val status: String,
    val startDate: String,
    val endDate: String?,
    val nextBillingDate: String?,
    val activitiesUsedThisMonth: Int,
    val activitiesLimit: Int,
    val activitiesRemaining: Int,
    val freeActivitiesRemaining: Int,
    val isCoachVerified: Boolean,
    val monthlyPrice: Double,
    val currency: String,
    val features: SubscriptionFeatures
)

data class SubscriptionPlansResponse(
    val plans: List<SubscriptionPlan>,
    val currentPlan: SubscriptionResponse?
)

data class CheckLimitResponse(
    val canCreate: Boolean,
    val activitiesUsed: Int,
    val activitiesLimit: Int,
    val activitiesRemaining: Int,
    val subscriptionType: String,
    val freeActivitiesRemaining: Int,
    val message: String?
)
```

---

## 🌐 2. API Service

```kotlin
// app/src/main/java/com/example/damandroid/presentation/subscription/data/SubscriptionApiService.kt
package com.example.damandroid.presentation.subscription.data

import com.example.damandroid.presentation.subscription.model.*
import retrofit2.Response
import retrofit2.http.*

interface SubscriptionApiService {
    /**
     * GET /subscriptions/plans
     * Récupère tous les plans disponibles
     */
    @GET("subscriptions/plans")
    suspend fun getPlans(
        @Header("Authorization") bearerToken: String
    ): Response<SubscriptionPlansResponse>

    /**
     * GET /subscriptions/me
     * Récupère la subscription active de l'utilisateur
     */
    @GET("subscriptions/me")
    suspend fun getMySubscription(
        @Header("Authorization") bearerToken: String
    ): Response<SubscriptionResponse>

    /**
     * GET /subscriptions/check-limit
     * Vérifie si l'utilisateur peut créer une activité
     */
    @GET("subscriptions/check-limit")
    suspend fun checkLimit(
        @Header("Authorization") bearerToken: String
    ): Response<CheckLimitResponse>

    /**
     * POST /subscriptions
     * Crée ou met à jour une subscription
     */
    @POST("subscriptions")
    suspend fun createSubscription(
        @Header("Authorization") bearerToken: String,
        @Body request: CreateSubscriptionRequest
    ): Response<SubscriptionResponse>

    /**
     * DELETE /subscriptions
     * Annule la subscription de l'utilisateur
     */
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

## 📡 3. Repository et DataSource

```kotlin
// app/src/main/java/com/example/damandroid/presentation/subscription/data/SubscriptionRemoteDataSource.kt
package com.example.damandroid.presentation.subscription.data

import android.util.Log
import com.example.damandroid.presentation.subscription.model.*
import retrofit2.HttpException

interface SubscriptionRemoteDataSource {
    suspend fun getPlans(): Result<SubscriptionPlansResponse>
    suspend fun getMySubscription(): Result<SubscriptionResponse>
    suspend fun checkLimit(): Result<CheckLimitResponse>
    suspend fun createSubscription(type: String, paymentMethodId: String?): Result<SubscriptionResponse>
    suspend fun cancelSubscription(): Result<Unit>
}

class SubscriptionRemoteDataSourceImpl(
    private val apiService: SubscriptionApiService
) : SubscriptionRemoteDataSource {
    override suspend fun getPlans(): Result<SubscriptionPlansResponse> {
        return try {
            val token = com.example.damandroid.auth.UserSession.token
                ?: return Result.failure(Exception("No authentication token"))
            
            val response = apiService.getPlans("Bearer $token")
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Failed to get plans: ${response.message()}"))
            }
        } catch (e: HttpException) {
            Log.e("SubscriptionDataSource", "HTTP error getting plans: ${e.code()}", e)
            Result.failure(e)
        } catch (e: Exception) {
            Log.e("SubscriptionDataSource", "Error getting plans", e)
            Result.failure(e)
        }
    }

    override suspend fun getMySubscription(): Result<SubscriptionResponse> {
        return try {
            val token = com.example.damandroid.auth.UserSession.token
                ?: return Result.failure(Exception("No authentication token"))
            
            val response = apiService.getMySubscription("Bearer $token")
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Failed to get subscription: ${response.message()}"))
            }
        } catch (e: Exception) {
            Log.e("SubscriptionDataSource", "Error getting subscription", e)
            Result.failure(e)
        }
    }

    override suspend fun checkLimit(): Result<CheckLimitResponse> {
        return try {
            val token = com.example.damandroid.auth.UserSession.token
                ?: return Result.failure(Exception("No authentication token"))
            
            val response = apiService.checkLimit("Bearer $token")
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Failed to check limit: ${response.message()}"))
            }
        } catch (e: Exception) {
            Log.e("SubscriptionDataSource", "Error checking limit", e)
            Result.failure(e)
        }
    }

    override suspend fun createSubscription(
        type: String,
        paymentMethodId: String?
    ): Result<SubscriptionResponse> {
        return try {
            val token = com.example.damandroid.auth.UserSession.token
                ?: return Result.failure(Exception("No authentication token"))
            
            val response = apiService.createSubscription(
                "Bearer $token",
                CreateSubscriptionRequest(type, paymentMethodId)
            )
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Failed to create subscription: ${response.message()}"))
            }
        } catch (e: Exception) {
            Log.e("SubscriptionDataSource", "Error creating subscription", e)
            Result.failure(e)
        }
    }

    override suspend fun cancelSubscription(): Result<Unit> {
        return try {
            val token = com.example.damandroid.auth.UserSession.token
                ?: return Result.failure(Exception("No authentication token"))
            
            val response = apiService.cancelSubscription("Bearer $token")
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to cancel subscription: ${response.message()}"))
            }
        } catch (e: Exception) {
            Log.e("SubscriptionDataSource", "Error canceling subscription", e)
            Result.failure(e)
        }
    }
}

// app/src/main/java/com/example/damandroid/presentation/subscription/data/SubscriptionRepository.kt
package com.example.damandroid.presentation.subscription.data

import com.example.damandroid.presentation.subscription.model.*

class SubscriptionRepository(
    private val remoteDataSource: SubscriptionRemoteDataSource
) {
    suspend fun getPlans(): Result<SubscriptionPlansResponse> = remoteDataSource.getPlans()
    suspend fun getMySubscription(): Result<SubscriptionResponse> = remoteDataSource.getMySubscription()
    suspend fun checkLimit(): Result<CheckLimitResponse> = remoteDataSource.checkLimit()
    suspend fun createSubscription(type: String, paymentMethodId: String?): Result<SubscriptionResponse> =
        remoteDataSource.createSubscription(type, paymentMethodId)
    suspend fun cancelSubscription(): Result<Unit> = remoteDataSource.cancelSubscription()
}
```

---

## 🎯 4. ViewModel

```kotlin
// app/src/main/java/com/example/damandroid/presentation/subscription/viewmodel/SubscriptionViewModel.kt
package com.example.damandroid.presentation.subscription.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.damandroid.presentation.subscription.data.SubscriptionRepository
import com.example.damandroid.presentation.subscription.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SubscriptionUiState(
    val isLoading: Boolean = false,
    val plans: List<SubscriptionPlan> = emptyList(),
    val currentPlan: SubscriptionResponse? = null,
    val checkLimit: CheckLimitResponse? = null,
    val error: String? = null,
    val isSubscribing: Boolean = false
)

class SubscriptionViewModel(
    private val repository: SubscriptionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SubscriptionUiState())
    val uiState: StateFlow<SubscriptionUiState> = _uiState.asStateFlow()

    init {
        loadPlans()
        loadCurrentSubscription()
    }

    fun loadPlans() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            repository.getPlans().fold(
                onSuccess = { response ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        plans = response.plans,
                        currentPlan = response.currentPlan
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: "Failed to load plans"
                    )
                }
            )
        }
    }

    fun loadCurrentSubscription() {
        viewModelScope.launch {
            repository.getMySubscription().fold(
                onSuccess = { subscription ->
                    _uiState.value = _uiState.value.copy(currentPlan = subscription)
                },
                onFailure = { /* Ignore if no subscription */ }
            )
        }
    }

    fun checkLimit() {
        viewModelScope.launch {
            repository.checkLimit().fold(
                onSuccess = { checkLimit ->
                    _uiState.value = _uiState.value.copy(checkLimit = checkLimit)
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        error = error.message ?: "Failed to check limit"
                    )
                }
            )
        }
    }

    fun subscribeToPlan(type: String, paymentMethodId: String? = null) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSubscribing = true, error = null)
            repository.createSubscription(type, paymentMethodId).fold(
                onSuccess = { subscription ->
                    _uiState.value = _uiState.value.copy(
                        isSubscribing = false,
                        currentPlan = subscription
                    )
                    // Recharger les plans pour mettre à jour le statut
                    loadPlans()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isSubscribing = false,
                        error = error.message ?: "Failed to subscribe"
                    )
                }
            )
        }
    }

    fun cancelSubscription() {
        viewModelScope.launch {
            repository.cancelSubscription().fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(currentPlan = null)
                    loadPlans()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        error = error.message ?: "Failed to cancel subscription"
                    )
                }
            )
        }
    }
}
```

---

## 🎨 5. Interface Utilisateur - Écran Principal

```kotlin
// app/src/main/java/com/example/damandroid/presentation/subscription/ui/SubscriptionPlansScreen.kt
package com.example.damandroid.presentation.subscription.ui

import androidx.compose.animation.*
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.damandroid.presentation.subscription.viewmodel.SubscriptionViewModel
import com.example.damandroid.presentation.subscription.model.SubscriptionPlan
import com.example.damandroid.ui.theme.rememberAppThemeColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionPlansScreen(
    viewModel: SubscriptionViewModel,
    onBack: () -> Unit,
    onSubscribe: (String, String?) -> Unit // (planType, paymentMethodId)
) {
    val uiState by viewModel.uiState.collectAsState()
    val themeController = com.example.damandroid.ui.theme.LocalThemeController.current
    val appColors = rememberAppThemeColors(themeController.isDarkMode)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Plans d'Abonnement",
                        fontWeight = FontWeight.Bold,
                        color = appColors.primaryText
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Retour",
                            tint = appColors.primaryText
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = appColors.surface,
                    titleContentColor = appColors.primaryText
                )
            )
        },
        containerColor = appColors.background
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (uiState.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = appColors.accentPurple
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // En-tête avec statut actuel
                    item {
                        CurrentSubscriptionCard(
                            currentPlan = uiState.currentPlan,
                            checkLimit = uiState.checkLimit,
                            appColors = appColors,
                            onCheckLimit = { viewModel.checkLimit() }
                        )
                    }

                    // Liste des plans
                    items(uiState.plans) { plan ->
                        SubscriptionPlanCard(
                            plan = plan,
                            isCurrentPlan = uiState.currentPlan?.type == plan.type,
                            appColors = appColors,
                            onSubscribe = { planType ->
                                if (planType == "free") {
                                    viewModel.subscribeToPlan(planType)
                                } else {
                                    // Pour les plans payants, on appelle onSubscribe qui gérera Stripe
                                    onSubscribe(planType, plan.stripePriceId)
                                }
                            }
                        )
                    }
                }
            }

            // Message d'erreur
            uiState.error?.let { error ->
                Snackbar(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp),
                    action = {
                        TextButton(onClick = { viewModel.loadPlans() }) {
                            Text("Réessayer", color = Color.White)
                        }
                    }
                ) {
                    Text(error, color = Color.White)
                }
            }
        }
    }
}

@Composable
fun CurrentSubscriptionCard(
    currentPlan: com.example.damandroid.presentation.subscription.model.SubscriptionResponse?,
    checkLimit: com.example.damandroid.presentation.subscription.model.CheckLimitResponse?,
    appColors: com.example.damandroid.ui.theme.AppThemeColors,
    onCheckLimit: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = appColors.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Votre Abonnement Actuel",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = appColors.primaryText
            )

            if (currentPlan != null) {
                Text(
                    text = "Plan: ${currentPlan.type.replace("_", " ").uppercase()}",
                    fontSize = 16.sp,
                    color = appColors.secondaryText
                )

                val activitiesText = if (currentPlan.activitiesLimit == -1) {
                    "Illimité"
                } else {
                    "${currentPlan.activitiesUsedThisMonth}/${currentPlan.activitiesLimit}"
                }

                Text(
                    text = "Activités ce mois: $activitiesText",
                    fontSize = 14.sp,
                    color = appColors.secondaryText
                )

                if (currentPlan.freeActivitiesRemaining > 0) {
                    Text(
                        text = "Activités gratuites restantes: ${currentPlan.freeActivitiesRemaining}",
                        fontSize = 14.sp,
                        color = appColors.accentPurple,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Text(
                    text = "Aucun abonnement actif",
                    fontSize = 14.sp,
                    color = appColors.secondaryText
                )
            }

            Button(
                onClick = onCheckLimit,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = appColors.accentPurple
                )
            ) {
                Text("Vérifier les limites")
            }
        }
    }
}

@Composable
fun SubscriptionPlanCard(
    plan: SubscriptionPlan,
    isCurrentPlan: Boolean,
    appColors: com.example.damandroid.ui.theme.AppThemeColors,
    onSubscribe: (String) -> Unit
) {
    val gradientColors = when (plan.type) {
        "free" -> listOf(Color(0xFF6B7280), Color(0xFF4B5563))
        "premium_normal" -> listOf(Color(0xFF3B82F6), Color(0xFF2563EB))
        "premium_gold" -> listOf(Color(0xFFF59E0B), Color(0xFFD97706))
        "premium_platinum" -> listOf(Color(0xFF8B5CF6), Color(0xFF7C3AED))
        else -> listOf(appColors.accentPurple, appColors.accentPurple)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 400.dp),
        colors = CardDefaults.cardColors(
            containerColor = appColors.surface,
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (plan.popular) 8.dp else 4.dp
        ),
        border = if (plan.popular) {
            androidx.compose.foundation.BorderStroke(
                2.dp,
                appColors.accentPurple
            )
        } else null
    ) {
        Box {
            // Badge "Populaire" si applicable
            if (plan.popular) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .background(
                            brush = Brush.horizontalGradient(gradientColors),
                            shape = RoundedCornerShape(bottomStart = 12.dp)
                        )
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "POPULAIRE",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // En-tête avec nom et prix
                Column {
                    Text(
                        text = plan.name,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = appColors.primaryText
                    )
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${plan.price}",
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = appColors.accentPurple
                        )
                        Text(
                            text = "${plan.currency}/${plan.interval}",
                            fontSize = 16.sp,
                            color = appColors.secondaryText
                        )
                    }
                }

                // Description
                Text(
                    text = plan.description,
                    fontSize = 14.sp,
                    color = appColors.secondaryText,
                    lineHeight = 20.sp
                )

                // Limite d'activités
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.FitnessCenter,
                        contentDescription = null,
                        tint = appColors.accentPurple,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (plan.activitiesLimit == -1) {
                            "Activités illimitées"
                        } else {
                            "${plan.activitiesLimit} activités par mois"
                        },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = appColors.primaryText
                    )
                }

                Divider(color = appColors.cardBorder)

                // Liste des fonctionnalités
                Text(
                    text = "Fonctionnalités incluses:",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = appColors.primaryText
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FeatureItem(
                        text = "Analytics avancés",
                        enabled = plan.features.advancedAnalytics,
                        appColors = appColors
                    )
                    FeatureItem(
                        text = "Support prioritaire",
                        enabled = plan.features.prioritySupport,
                        appColors = appColors
                    )
                    FeatureItem(
                        text = "Branding personnalisé",
                        enabled = plan.features.customBranding,
                        appColors = appColors
                    )
                    FeatureItem(
                        text = "Mise en avant",
                        enabled = plan.features.featuredListing,
                        appColors = appColors
                    )
                    FeatureItem(
                        text = "Accès API",
                        enabled = plan.features.apiAccess,
                        appColors = appColors
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                // Bouton d'abonnement
                Button(
                    onClick = { onSubscribe(plan.type) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isCurrentPlan && !plan.type.equals("free", ignoreCase = true) || plan.type.equals("free", ignoreCase = true),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isCurrentPlan) {
                            appColors.mutedText
                        } else {
                            appColors.accentPurple
                        }
                    )
                ) {
                    Text(
                        text = if (isCurrentPlan) {
                            "Plan actuel"
                        } else if (plan.type.equals("free", ignoreCase = true)) {
                            "Activer"
                        } else {
                            "S'abonner"
                        },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun FeatureItem(
    text: String,
    enabled: Boolean,
    appColors: com.example.damandroid.ui.theme.AppThemeColors
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            if (enabled) Icons.Default.CheckCircle else Icons.Default.Cancel,
            contentDescription = null,
            tint = if (enabled) appColors.accentPurple else appColors.mutedText,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = text,
            fontSize = 14.sp,
            color = if (enabled) appColors.primaryText else appColors.mutedText
        )
    }
}
```

---

## 🎯 6. Ajout du FloatingActionButton dans MainHomeScreen

```kotlin
// Dans MainActivity.kt - Modifier MainHomeScreen

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun MainHomeScreen(
    onLogout: () -> Unit = {}
) {
    // ... code existant ...
    
    // Ajouter le ViewModel pour les subscriptions
    val subscriptionRepository = remember {
        SubscriptionRepository(
            SubscriptionRemoteDataSourceImpl(
                RetrofitClient.subscriptionApiService // À ajouter dans RetrofitClient
            )
        )
    }
    val subscriptionViewModel = remember {
        SubscriptionViewModel(subscriptionRepository)
    }
    
    // ... code existant ...
    
    Scaffold(
        // ... paramètres existants ...
        floatingActionButton = {
            // Afficher le FAB seulement si l'utilisateur est un coach vérifié
            val isCoachVerified = remember {
                mutableStateOf(false)
            }
            
            LaunchedEffect(Unit) {
                // Vérifier si l'utilisateur est un coach vérifié
                val user = com.example.damandroid.auth.UserSession.user
                isCoachVerified.value = user?.isCoachVerified == true
            }
            
            if (isCoachVerified.value) {
                FloatingActionButton(
                    onClick = {
                        overlay = OverlayScreen.SubscriptionPlans
                    },
                    containerColor = appColors.accentPurple,
                    contentColor = Color.White
                ) {
                    Icon(
                        imageVector = Icons.Default.FitnessCenter,
                        contentDescription = "Plans d'abonnement"
                    )
                }
            }
        }
    ) { paddingValues ->
        // ... contenu existant ...
        
        // Gérer l'overlay pour la page des subscriptions
        when (overlay) {
            is OverlayScreen.SubscriptionPlans -> {
                SubscriptionPlansScreen(
                    viewModel = subscriptionViewModel,
                    onBack = { overlay = null },
                    onSubscribe = { planType, paymentMethodId ->
                        // Gérer l'abonnement avec Stripe si nécessaire
                        if (paymentMethodId != null) {
                            // Intégrer avec Stripe PaymentSheet
                            // Voir section suivante
                        } else {
                            subscriptionViewModel.subscribeToPlan(planType)
                        }
                    }
                )
            }
            // ... autres overlays ...
        }
    }
}

// Ajouter dans OverlayScreen sealed class
sealed class OverlayScreen {
    // ... autres overlays existants ...
    object SubscriptionPlans : OverlayScreen()
}
```

---

## 💳 7. Intégration Stripe

```kotlin
// Ajouter dans RetrofitClient.kt
val subscriptionApiService: SubscriptionApiService = retrofit.create(SubscriptionApiService::class.java)

// Dans SubscriptionPlansScreen, modifier onSubscribe pour gérer Stripe
@Composable
fun SubscriptionPlansScreen(
    viewModel: SubscriptionViewModel,
    onBack: () -> Unit,
    onSubscribe: (String, String?) -> Unit,
    paymentSheet: PaymentSheet? = null // Ajouter depuis MainActivity
) {
    // ... code existant ...
    
    // Dans SubscriptionPlanCard, modifier le bouton
    Button(
        onClick = {
            if (plan.type == "free") {
                viewModel.subscribeToPlan(plan.type)
            } else {
                // Pour les plans payants, utiliser Stripe
                // Créer un PaymentMethod et appeler onSubscribe
                // Voir la documentation Stripe pour Android
            }
        },
        // ... reste du code ...
    )
}
```

---

## ✅ 8. Configuration RetrofitClient

```kotlin
// Dans RetrofitClient.kt, ajouter:
val subscriptionApiService: SubscriptionApiService = retrofit.create(SubscriptionApiService::class.java)
```

---

## 🚀 Étapes d'Implémentation

1. **Créer tous les fichiers** mentionnés ci-dessus
2. **Ajouter l'API Service** dans RetrofitClient
3. **Ajouter le FAB** dans MainHomeScreen
4. **Tester l'interface** avec les différents plans
5. **Intégrer Stripe** pour les paiements

---

**L'interface Android est maintenant prête ! 🎉**

