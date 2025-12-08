package com.example.damandroid.presentation.premium.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.damandroid.api.SubscriptionPlanDto
import com.example.damandroid.presentation.premium.viewmodel.SubscriptionViewModel
import com.example.damandroid.util.stringResource
import com.stripe.android.paymentsheet.PaymentSheet
import com.stripe.android.paymentsheet.PaymentSheetResult
import com.stripe.android.paymentsheet.PaymentSheetResultCallback
import android.util.Log

@Composable
fun PremiumSubscriptionRoute(
    onBack: () -> Unit,
    onUpgrade: (String) -> Unit,
    onNavigateToAnalytics: (() -> Unit)? = null,
    onNavigateToBilling: (() -> Unit)? = null,
    onNavigateToNotifications: (() -> Unit)? = null,
    onConfigureWhiteLabel: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val viewModel = remember { SubscriptionViewModel() }
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val mainActivity = context as? com.example.damandroid.MainActivity
    val paymentSheet = mainActivity?.paymentSheet
    
    // Variable pour éviter d'afficher le PaymentSheet plusieurs fois
    var hasShownPaymentSheet by remember { mutableStateOf(false) }
    
    // Handler pour l'upgrade : initialiser le paiement pour les plans payants
    val handleUpgrade = { planType: String ->
        onUpgrade(planType)
        if (planType == "free") {
            // Plan gratuit, créer directement l'abonnement
            viewModel.subscribeToPlan(planType, null, null)
        } else {
            // Plan payant, initialiser le paiement Stripe
            hasShownPaymentSheet = false
            viewModel.initializePayment(planType)
        }
    }
    
    // Afficher le PaymentSheet quand le clientSecret est disponible
    LaunchedEffect(uiState.clientSecret, uiState.selectedPlanType, uiState.isInitializingPayment) {
        if (uiState.clientSecret != null && 
            uiState.selectedPlanType != null && 
            paymentSheet != null &&
            !uiState.isInitializingPayment &&
            !hasShownPaymentSheet) {
            
            try {
                hasShownPaymentSheet = true
                Log.d("PremiumSubscriptionRoute", "Showing PaymentSheet with SetupIntent")
                
                paymentSheet.presentWithSetupIntent(
                    setupIntentClientSecret = uiState.clientSecret!!,
                    configuration = PaymentSheet.Configuration(
                        merchantDisplayName = "Nexo Sports"
                    )
                )
            } catch (e: Exception) {
                Log.e("PremiumSubscriptionRoute", "Error showing payment sheet", e)
                viewModel.clearError()
                viewModel.setError("Erreur lors de l'affichage du formulaire de paiement")
                hasShownPaymentSheet = false
            }
        }
    }
    
    // Callback pour gérer le résultat du paiement Stripe
    val paymentResultCallback = remember {
        PaymentSheetResultCallback { result ->
            when (result) {
                is PaymentSheetResult.Completed -> {
                    Log.d("PremiumSubscriptionRoute", "✅ PaymentSheet completed")
                    hasShownPaymentSheet = false
                    
                    // Récupérer le setupIntentId et créer l'abonnement
                    val setupIntentId = uiState.setupIntentId
                    val planType = uiState.selectedPlanType
                    
                    if (setupIntentId != null && planType != null) {
                        Log.d("PremiumSubscriptionRoute", "Creating subscription with setupIntentId: $setupIntentId")
                        viewModel.subscribeToPlan(planType, null, setupIntentId)
                    } else {
                        Log.e("PremiumSubscriptionRoute", "Missing setupIntentId or planType")
                        viewModel.setError("Erreur : informations de paiement manquantes")
                    }
                }
                is PaymentSheetResult.Canceled -> {
                    Log.d("PremiumSubscriptionRoute", "⚠️ PaymentSheet canceled by user")
                    hasShownPaymentSheet = false
                    viewModel.resetPaymentState()
                }
                is PaymentSheetResult.Failed -> {
                    Log.e("PremiumSubscriptionRoute", "❌ PaymentSheet failed: ${result.error}")
                    hasShownPaymentSheet = false
                    val errorMsg = result.error.message ?: "Erreur inconnue"
                    viewModel.setError("Échec du paiement : $errorMsg")
                    viewModel.resetPaymentState()
                }
            }
        }
    }
    
    // Enregistrer le callback dans MainActivity
    LaunchedEffect(paymentResultCallback, mainActivity) {
        mainActivity?.paymentResultCallback = paymentResultCallback
    }
    
    // Nettoyer le callback quand on quitte
    DisposableEffect(Unit) {
        onDispose {
            mainActivity?.paymentResultCallback = null
            hasShownPaymentSheet = false
        }
    }
    
    PremiumSubscriptionScreen(
        state = uiState,
        onBack = onBack,
        onUpgrade = handleUpgrade,
        onRefresh = { 
            viewModel.loadPlans()
            viewModel.loadCurrentSubscription()
        },
        onClearError = { viewModel.clearError() },
        onClearSuccess = { viewModel.clearSuccess() },
        onNavigateToAnalytics = onNavigateToAnalytics,
        onNavigateToBilling = onNavigateToBilling,
        onNavigateToNotifications = onNavigateToNotifications,
        onConfigureWhiteLabel = onConfigureWhiteLabel,
        modifier = modifier
    )
}

@Composable
fun PremiumSubscriptionScreen(
    state: com.example.damandroid.presentation.premium.model.SubscriptionUiState,
    onBack: () -> Unit,
    onUpgrade: (String) -> Unit,
    onRefresh: () -> Unit,
    onClearError: () -> Unit = {},
    onClearSuccess: () -> Unit = {},
    onNavigateToAnalytics: (() -> Unit)? = null,
    onNavigateToBilling: (() -> Unit)? = null,
    onNavigateToNotifications: (() -> Unit)? = null,
    onConfigureWhiteLabel: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    // Show error dialog
    state.error?.let { error ->
        AlertDialog(
            onDismissRequest = onClearError,
            title = { Text(stringResource(com.example.damandroid.R.string.error_title)) },
            text = { Text(error) },
            confirmButton = {
                TextButton(onClick = onClearError) {
                    Text(stringResource(com.example.damandroid.R.string.ok))
                }
            }
        )
    }
    
    // Show success dialog
    if (state.subscriptionSuccess) {
        AlertDialog(
            onDismissRequest = onClearSuccess,
            title = { Text(stringResource(com.example.damandroid.R.string.success_title)) },
            text = { Text(stringResource(com.example.damandroid.R.string.subscription_activated)) },
            confirmButton = {
                TextButton(onClick = onClearSuccess) {
                    Text(stringResource(com.example.damandroid.R.string.ok))
                }
            }
        )
    }
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1A1A2E),
                        Color(0xFF16213E),
                        Color(0xFF0F3460)
                    )
                )
            )
    ) {
        // Header
        HeaderSection(
            onBack = onBack,
            modifier = Modifier.fillMaxWidth()
        )
        
        if (state.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color.White)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Hero Section
                item {
                    HeroSection(
                        currentPlan = state.currentPlan,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                
                // Current Plan Card (if exists)
                state.currentPlan?.let { currentPlan ->
                    item {
                        CurrentPlanCard(
                            plan = currentPlan,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    
                    // Statistics Card
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        com.example.damandroid.presentation.premium.ui.components.PremiumStatisticsCard(
                            activitiesUsed = currentPlan.activitiesUsedThisMonth,
                            activitiesLimit = currentPlan.activitiesLimit,
                            freeActivitiesRemaining = currentPlan.freeActivitiesRemaining,
                            subscriptionType = currentPlan.type,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    
                    // Premium Actions Section
                    if (onNavigateToAnalytics != null || onNavigateToBilling != null || onNavigateToNotifications != null) {
                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                            PremiumActionsSection(
                                onAnalyticsClick = onNavigateToAnalytics ?: {},
                                onBillingClick = onNavigateToBilling ?: {},
                                onNotificationsClick = onNavigateToNotifications ?: {},
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                
                // Plans Grid
                item {
                    Text(
                        text = stringResource(com.example.damandroid.R.string.choose_your_plan),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
                
                // Plan Cards
                state.plans.forEach { plan ->
                    item {
                        PlanCard(
                            plan = plan,
                            isCurrentPlan = state.currentPlan?.type == plan.type,
                            onUpgrade = { onUpgrade(plan.type) },
                            isLoading = state.isSubscribing,
                            onConfigureWhiteLabel = onConfigureWhiteLabel,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                
                // Features Comparison
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    com.example.damandroid.presentation.premium.ui.components.PremiumFeatureComparison(
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                
                // Footer
                item {
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }
    }
}

@Composable
private fun HeaderSection(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = stringResource(com.example.damandroid.R.string.premium_plans),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.width(48.dp))
        }
    }
}

@Composable
private fun HeroSection(
    currentPlan: com.example.damandroid.api.SubscriptionResponseDto?,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.1f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = Color(0xFFFFD700),
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(com.example.damandroid.R.string.unlock_potential),
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(com.example.damandroid.R.string.unlimited_activities),
                fontSize = 16.sp,
                color = Color.White.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )
            
            currentPlan?.let {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(com.example.damandroid.R.string.current_plan_type, it.type.replace("_", " ").uppercase()),
                    fontSize = 14.sp,
                    color = Color(0xFF4CAF50),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun CurrentPlanCard(
    plan: com.example.damandroid.api.SubscriptionResponseDto,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF4CAF50).copy(alpha = 0.2f)
        ),
        border = androidx.compose.foundation.BorderStroke(2.dp, Color(0xFF4CAF50))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(com.example.damandroid.R.string.current_plan),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = plan.type.replace("_", " ").uppercase(),
                    fontSize = 14.sp,
                    color = Color(0xFF4CAF50),
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            
            val limitText = if (plan.activitiesLimit == -1) {
                "Unlimited"
            } else {
                "${plan.activitiesUsedThisMonth}/${plan.activitiesLimit}"
            }
            
            Text(
                text = stringResource(com.example.damandroid.R.string.activities_this_month, limitText),
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.8f)
            )
            
            if (plan.freeActivitiesRemaining > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(com.example.damandroid.R.string.free_activities_remaining, plan.freeActivitiesRemaining),
                    fontSize = 14.sp,
                    color = Color(0xFF4CAF50),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun PlanCard(
    plan: SubscriptionPlanDto,
    isCurrentPlan: Boolean,
    onUpgrade: () -> Unit,
    isLoading: Boolean,
    onConfigureWhiteLabel: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val gradientColors = when (plan.type) {
        "free" -> listOf(Color(0xFF757575), Color(0xFF9E9E9E))
        "premium_normal" -> listOf(Color(0xFF2196F3), Color(0xFF1976D2))
        "premium_gold" -> listOf(Color(0xFFFFD700), Color(0xFFFFC107))
        "premium_platinum" -> listOf(Color(0xFF9C27B0), Color(0xFF7B1FA2))
        else -> listOf(Color(0xFF757575), Color(0xFF9E9E9E))
    }
    
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .then(
                if (plan.popular == true) {
                    Modifier.border(
                        width = 3.dp,
                        color = Color(0xFFFFD700),
                        shape = RoundedCornerShape(24.dp)
                    )
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.1f)
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (plan.popular == true) 12.dp else 6.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(gradientColors)
                )
                .padding(24.dp)
        ) {
            // Popular Badge
            if (plan.popular == true) {
                Row(
                    modifier = Modifier
                        .align(Alignment.End)
                        .background(
                            Color(0xFFFFD700),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(com.example.damandroid.R.string.popular),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            
            // Plan Name
            Text(
                text = plan.name,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(8.dp))
            
            // Price
            Row(
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = if (plan.price == 0.0) "FREE" else "${plan.price.toInt()}€",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                if (plan.price > 0) {
                    Text(
                        text = "/month",
                        fontSize = 16.sp,
                        color = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            
            // Activities Limit
            val limitText = when {
                plan.activitiesLimit == -1 -> "Unlimited activities"
                plan.activitiesLimit == 1 -> "1 free activity"
                else -> "${plan.activitiesLimit} activities/month"
            }
            
            FeatureRow(
                icon = Icons.Default.CheckCircle,
                text = limitText,
                color = Color.White
            )
            
            // Features
            Spacer(modifier = Modifier.height(12.dp))
            Divider(color = Color.White.copy(alpha = 0.3f))
            Spacer(modifier = Modifier.height(12.dp))
            
            if (plan.features.advancedAnalytics) {
                FeatureRow(
                    icon = Icons.Default.BarChart,
                    text = "Advanced Analytics",
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            
            if (plan.features.prioritySupport) {
                FeatureRow(
                    icon = Icons.Default.SupportAgent,
                    text = stringResource(com.example.damandroid.R.string.priority_support),
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            
            if (plan.features.customBranding) {
                FeatureRow(
                    icon = Icons.Default.Brush,
                    text = stringResource(com.example.damandroid.R.string.custom_branding),
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            
            if (plan.features.featuredListing == true) {
                FeatureRow(
                    icon = Icons.Default.Star,
                    text = stringResource(com.example.damandroid.R.string.featured_listing),
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            
            if (plan.features.apiAccess) {
                FeatureRow(
                    icon = Icons.Default.Business,
                    text = stringResource(com.example.damandroid.R.string.white_label_solution),
                    color = Color.White
                )
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            
            // Upgrade Button
            Button(
                onClick = onUpgrade,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isCurrentPlan) {
                        Color.White.copy(alpha = 0.3f)
                    } else {
                        Color.White
                    }
                ),
                enabled = !isCurrentPlan && !isLoading,
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = Color.White
                    )
                } else {
                    Text(
                        text = if (isCurrentPlan) "Current Plan" else "Upgrade Now",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isCurrentPlan) {
                            Color.White.copy(alpha = 0.7f)
                        } else {
                            Color.Black
                        }
                    )
                }
            }
            
            // Bouton "Configurer White Label" pour Premium Platinum actif
            if (isCurrentPlan && plan.type == "premium_platinum" && plan.features.apiAccess && onConfigureWhiteLabel != null) {
                Spacer(modifier = Modifier.height(12.dp))
                
                Button(
                    onClick = { onConfigureWhiteLabel() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFFD700) // Couleur or
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Business,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(com.example.damandroid.R.string.configure_white_label),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun FeatureRow(
    icon: ImageVector,
    text: String,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = text,
            fontSize = 14.sp,
            color = color
        )
    }
}

@Composable
private fun FeaturesComparisonSection(
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.1f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = stringResource(com.example.damandroid.R.string.why_choose_premium),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            FeatureItem(
                icon = Icons.Default.TrendingUp,
                title = "Unlimited Growth",
                description = "Create as many activities as you want to grow your coaching business"
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            FeatureItem(
                icon = Icons.Default.BarChart,
                title = "Advanced Analytics",
                description = "Track your performance with detailed analytics and insights"
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            FeatureItem(
                icon = Icons.Default.SupportAgent,
                title = "Priority Support",
                description = "Get priority support from our team whenever you need help"
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            FeatureItem(
                icon = Icons.Default.Star,
                title = "Featured Listing",
                description = "Get your activities featured prominently in search results"
            )
        }
    }
}

@Composable
private fun FeatureItem(
    icon: ImageVector,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color(0xFFFFD700),
            modifier = Modifier.size(32.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun PremiumActionsSection(
    onAnalyticsClick: () -> Unit,
    onBillingClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.padding(horizontal = 0.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ActionButton(
            text = stringResource(com.example.damandroid.R.string.analytics),
            icon = Icons.Default.BarChart,
            onClick = onAnalyticsClick,
            modifier = Modifier.weight(1f)
        )
        ActionButton(
            text = stringResource(com.example.damandroid.R.string.billing),
            icon = Icons.Default.AccountBalance,
            onClick = onBillingClick,
            modifier = Modifier.weight(1f)
        )
        ActionButton(
            text = stringResource(com.example.damandroid.R.string.notifications),
            icon = Icons.Default.Notifications,
            onClick = onNotificationsClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ActionButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.White.copy(alpha = 0.2f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text, color = Color.White, fontSize = 12.sp)
    }
}

