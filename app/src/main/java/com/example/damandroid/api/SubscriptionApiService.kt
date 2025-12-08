package com.example.damandroid.api

import retrofit2.Response
import retrofit2.http.*

/**
 * Interface Retrofit pour les endpoints de subscriptions/premium
 */
interface SubscriptionApiService {
    
    /**
     * GET /subscriptions/me
     * Récupère la subscription active de l'utilisateur
     */
    @GET("subscriptions/me")
    suspend fun getMySubscription(): Response<SubscriptionResponseDto>
    
    /**
     * GET /subscriptions/check-limit
     * Vérifie si l'utilisateur peut créer une activité
     */
    @GET("subscriptions/check-limit")
    suspend fun checkActivityLimit(): Response<CheckLimitResponseDto>
    
    /**
     * GET /subscriptions/plans
     * Récupère tous les plans disponibles avec la subscription actuelle
     */
    @GET("subscriptions/plans")
    suspend fun getAvailablePlans(): Response<SubscriptionPlansResponseDto>
    
    /**
     * GET /subscriptions/analytics
     * Récupère les statistiques détaillées pour un coach premium
     */
    @GET("subscriptions/analytics")
    suspend fun getAnalytics(): Response<SubscriptionAnalyticsDto>
    
    /**
     * GET /subscriptions/payment-history
     * Récupère l'historique complet des paiements
     */
    @GET("subscriptions/payment-history")
    suspend fun getPaymentHistory(): Response<PaymentHistoryDto>
    
    /**
     * GET /subscriptions/reports/monthly?month=11&year=2025
     * Récupère le rapport mensuel détaillé
     */
    @GET("subscriptions/reports/monthly")
    suspend fun getMonthlyReport(
        @Query("month") month: Int? = null,
        @Query("year") year: Int? = null
    ): Response<MonthlyReportDto>
    
    /**
     * GET /subscriptions/recommendations
     * Récupère les recommandations personnalisées
     */
    @GET("subscriptions/recommendations")
    suspend fun getRecommendations(): Response<SubscriptionRecommendationsDto>
    
    /**
     * GET /subscriptions/notifications
     * Récupère les notifications de subscription
     */
    @GET("subscriptions/notifications")
    suspend fun getNotifications(
        @Query("limit") limit: Int = 50
    ): Response<List<SubscriptionNotificationDto>>
    
    /**
     * PATCH /subscriptions/notifications/:id/read
     * Marque une notification comme lue
     */
    @PATCH("subscriptions/notifications/{id}/read")
    suspend fun markNotificationAsRead(
        @Path("id") notificationId: String
    ): Response<MessageResponse>
    
    /**
     * PUT /subscriptions/payment-method
     * Met à jour la méthode de paiement
     */
    @PUT("subscriptions/payment-method")
    suspend fun updatePaymentMethod(
        @Body request: UpdatePaymentMethodRequest
    ): Response<MessageResponse>
    
    /**
     * POST /subscriptions/apply-promo-code
     * Applique un code promo
     */
    @POST("subscriptions/apply-promo-code")
    suspend fun applyPromoCode(
        @Body request: ApplyPromoCodeRequest
    ): Response<PromoCodeResponseDto>
    
    /**
     * POST /subscriptions/initialize-payment
     * Initialise le paiement Stripe pour un abonnement (crée un SetupIntent)
     */
    @POST("subscriptions/initialize-payment")
    suspend fun initializePayment(
        @Body request: InitializePaymentRequest
    ): Response<InitializePaymentResponse>
    
    /**
     * POST /subscriptions
     * Crée ou met à jour une subscription
     */
    @POST("subscriptions")
    suspend fun createSubscription(
        @Body request: CreateSubscriptionRequest
    ): Response<SubscriptionResponseDto>
    
    /**
     * DELETE /subscriptions
     * Annule la subscription de l'utilisateur
     */
    @DELETE("subscriptions")
    suspend fun cancelSubscription(): Response<MessageResponse>
}

/**
 * Request pour initialiser le paiement Stripe (créer un SetupIntent)
 */
data class InitializePaymentRequest(
    val planType: String // "premium_normal", "premium_gold", "premium_platinum"
)

/**
 * Response pour l'initialisation du paiement
 */
data class InitializePaymentResponse(
    val clientSecret: String, // Client secret du SetupIntent Stripe
    val setupIntentId: String // ID du SetupIntent
)

/**
 * Request pour créer/mettre à jour une subscription
 */
data class CreateSubscriptionRequest(
    val type: String, // "free", "premium_normal", "premium_gold", "premium_platinum"
    val paymentMethodId: String? = null, // Stripe Payment Method ID (requis pour plans payants)
    val setupIntentId: String? = null // Stripe SetupIntent ID (alternative à paymentMethodId)
)

/**
 * Response pour une subscription
 */
data class SubscriptionResponseDto(
    val id: String,
    val userId: String,
    val type: String,
    val status: String,
    val startDate: String,
    val endDate: String? = null,
    val nextBillingDate: String? = null,
    val activitiesUsedThisMonth: Int,
    val activitiesLimit: Int,
    val activitiesRemaining: Int,
    val freeActivitiesRemaining: Int,
    val isCoachVerified: Boolean,
    val monthlyPrice: Double,
    val currency: String,
    val features: SubscriptionFeaturesDto
)

/**
 * Features d'une subscription
 */
data class SubscriptionFeaturesDto(
    val maxActivitiesPerMonth: Int,
    val unlimitedActivities: Boolean,
    val prioritySupport: Boolean,
    val advancedAnalytics: Boolean,
    val customBranding: Boolean,
    val apiAccess: Boolean, // White Label Solution (nom backend pour compatibilité)
    val featuredListing: Boolean? = false
)

/**
 * Response pour vérifier la limite d'activités
 */
data class CheckLimitResponseDto(
    val canCreate: Boolean,
    val activitiesUsed: Int,
    val activitiesLimit: Int,
    val activitiesRemaining: Int,
    val subscriptionType: String,
    val freeActivitiesRemaining: Int,
    val message: String? = null
)

/**
 * Plan de subscription
 */
data class SubscriptionPlanDto(
    val id: String,
    val name: String,
    val type: String,
    val price: Double,
    val currency: String,
    val interval: String,
    val activitiesLimit: Int,
    val features: SubscriptionFeaturesDto,
    val popular: Boolean? = false,
    val stripePriceId: String
)

/**
 * Response avec tous les plans et la subscription actuelle
 */
data class SubscriptionPlansResponseDto(
    val plans: List<SubscriptionPlanDto>,
    val currentPlan: SubscriptionResponseDto? = null
)

/**
 * Analytics détaillées
 */
data class SubscriptionAnalyticsDto(
    val totalActivitiesCreated: Int,
    val activitiesThisMonth: Int,
    val activitiesLastMonth: Int,
    val averageActivitiesPerMonth: Double,
    val totalParticipants: Int,
    val averageParticipantsPerActivity: Double,
    val revenueGenerated: Double,
    val averageRevenuePerActivity: Double,
    val fillRate: Double,
    val currentPlan: String,
    val planStartDate: String,
    val daysUntilRenewal: Int? = null,
    val chartData: ChartDataDto,
    val topActivities: List<TopActivityDto>
)

data class ChartDataDto(
    val activitiesByMonth: List<ChartDataPointDto>,
    val revenueByMonth: List<RevenueChartDataPointDto>,
    val participantsByMonth: List<ChartDataPointDto>
)

data class ChartDataPointDto(
    val month: String,
    val count: Int
)

data class RevenueChartDataPointDto(
    val month: String,
    val amount: Double
)

data class TopActivityDto(
    val activityId: String,
    val title: String,
    val participants: Int,
    val revenue: Double,
    val date: String
)

/**
 * Historique des paiements
 */
data class PaymentHistoryDto(
    val payments: List<PaymentDto>,
    val totalPaid: Double,
    val nextPaymentDate: String? = null,
    val nextPaymentAmount: Double? = null
)

data class PaymentDto(
    val id: String,
    val date: String,
    val amount: Double,
    val currency: String,
    val plan: String,
    val status: String, // "success", "failed", "pending", "refunded"
    val invoiceUrl: String? = null,
    val stripeInvoiceId: String? = null
)

/**
 * Rapport mensuel
 */
data class MonthlyReportDto(
    val month: String,
    val year: Int,
    val summary: MonthlyReportSummaryDto,
    val activities: List<ActivityReportDto>,
    val chartData: WeeklyChartDataDto,
    val insights: List<String>,
    val recommendations: List<String>
)

data class MonthlyReportSummaryDto(
    val activitiesCreated: Int,
    val totalParticipants: Int,
    val totalRevenue: Double,
    val averageRating: Double,
    val fillRate: Double
)

data class ActivityReportDto(
    val id: String,
    val title: String,
    val date: String,
    val participants: Int,
    val revenue: Double,
    val rating: Double? = null
)

data class WeeklyChartDataDto(
    val activitiesByWeek: List<ChartDataPointDto>,
    val revenueByWeek: List<RevenueChartDataPointDto>
)

/**
 * Recommandations
 */
data class SubscriptionRecommendationsDto(
    val recommendedPlan: String? = null,
    val reason: String,
    val upgradeBenefits: List<String>,
    val currentUsage: CurrentUsageDto,
    val marketInsights: MarketInsightsDto? = null
)

data class CurrentUsageDto(
    val activitiesUsed: Int,
    val activitiesLimit: Int,
    val percentage: Int
)

data class MarketInsightsDto(
    val averagePrice: Double,
    val yourAveragePrice: Double,
    val recommendation: String // "increase", "decrease", "ok"
)

/**
 * Notifications
 */
data class SubscriptionNotificationDto(
    val id: String,
    val type: String,
    val title: String,
    val message: String,
    val isRead: Boolean,
    val actionUrl: String? = null,
    val createdAt: String
)

/**
 * Update Payment Method Request
 */
data class UpdatePaymentMethodRequest(
    val paymentMethodId: String
)

/**
 * Apply Promo Code Request
 */
data class ApplyPromoCodeRequest(
    val code: String
)

/**
 * Promo Code Response
 */
data class PromoCodeResponseDto(
    val valid: Boolean,
    val discount: Double,
    val newPrice: Double,
    val message: String? = null
)
