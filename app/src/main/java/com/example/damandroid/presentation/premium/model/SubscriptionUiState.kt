package com.example.damandroid.presentation.premium.model

import com.example.damandroid.api.SubscriptionPlanDto
import com.example.damandroid.api.SubscriptionResponseDto

data class SubscriptionUiState(
    val isLoading: Boolean = false,
    val plans: List<SubscriptionPlanDto> = emptyList(),
    val currentPlan: SubscriptionResponseDto? = null,
    val error: String? = null,
    val isSubscribing: Boolean = false,
    val subscriptionSuccess: Boolean = false,
    // Stripe Payment fields
    val isInitializingPayment: Boolean = false,
    val clientSecret: String? = null, // SetupIntent client secret
    val setupIntentId: String? = null,
    val selectedPlanType: String? = null // Plan sélectionné pour l'upgrade
)

