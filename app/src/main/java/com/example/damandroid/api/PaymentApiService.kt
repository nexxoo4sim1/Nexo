package com.example.damandroid.api

import retrofit2.Response
import retrofit2.http.*

/**
 * Service API pour gérer les paiements Stripe
 */
interface PaymentApiService {
    
    /**
     * Créer un Payment Intent pour une activité
     * POST /payments/create-intent
     */
    @POST("payments/create-intent")
    suspend fun createPaymentIntent(
        @Header("Authorization") bearerToken: String,
        @Body request: CreatePaymentIntentRequest
    ): Response<PaymentIntentResponse>
    
    /**
     * Confirmer un paiement réussi
     * POST /payments/confirm
     */
    @POST("payments/confirm")
    suspend fun confirmPayment(
        @Header("Authorization") bearerToken: String,
        @Body request: ConfirmPaymentRequest
    ): Response<ConfirmPaymentResponse>
    
    /**
     * Vérifier si l'utilisateur a déjà payé pour une activité
     * GET /payments/check-payment/:activityId
     */
    @GET("payments/check-payment/{activityId}")
    suspend fun checkPayment(
        @Header("Authorization") bearerToken: String,
        @Path("activityId") activityId: String
    ): Response<CheckPaymentResponse>
    
    /**
     * Récupérer les paiements reçus par le coach (earnings)
     * GET /payments/coach/earnings?year=2025&month=11
     */
    @GET("payments/coach/earnings")
    suspend fun getCoachEarnings(
        @Header("Authorization") bearerToken: String,
        @Query("year") year: Int? = null,
        @Query("month") month: Int? = null
    ): Response<CoachEarningsResponse>
    
    /**
     * Demander un retrait (withdraw) des gains
     * POST /payments/coach/withdraw
     */
    @POST("payments/coach/withdraw")
    suspend fun requestWithdraw(
        @Header("Authorization") bearerToken: String,
        @Body request: WithdrawRequest
    ): Response<WithdrawResponse>
    
    /**
     * Récupérer le solde disponible (total earnings - retraits effectués)
     * GET /payments/coach/withdraw/balance
     */
    @GET("payments/coach/withdraw/balance")
    suspend fun getAvailableBalance(
        @Header("Authorization") bearerToken: String
    ): Response<AvailableBalanceResponse>
}

/**
 * Requête pour créer un Payment Intent
 */
data class CreatePaymentIntentRequest(
    val activityId: String,
    val amount: Double, // Montant en dollars (ex: 25.00)
    val currency: String = "usd"
)

/**
 * Réponse contenant le client secret Stripe
 */
data class PaymentIntentResponse(
    val clientSecret: String,
    val paymentIntentId: String
)

/**
 * Requête pour confirmer un paiement
 */
data class ConfirmPaymentRequest(
    val paymentIntentId: String,
    val activityId: String
)

/**
 * Réponse de confirmation de paiement
 */
data class ConfirmPaymentResponse(
    val success: Boolean,
    val message: String,
    val activityId: String
)

/**
 * Réponse pour vérifier le statut de paiement
 */
data class CheckPaymentResponse(
    val hasPaid: Boolean,
    val isParticipant: Boolean,
    val paymentDate: String? = null
)

/**
 * Réponse pour les earnings du coach
 */
data class CoachEarningsResponse(
    val totalEarnings: Double,
    val earnings: List<DailyEarning>
)

/**
 * Earnings pour un jour spécifique
 */
data class DailyEarning(
    val date: String, // Format: "YYYY-MM-DD"
    val amount: Double,
    val activityId: String? = null,
    val activityTitle: String? = null
)

/**
 * Requête pour demander un retrait
 * Structure flexible pour s'adapter aux changements du backend
 */
data class WithdrawRequest(
    val amount: Double,
    val bankAccount: String? = null, // Numéro de compte bancaire
    val paymentMethod: String = "bank_transfer", // bank_transfer, paypal, etc.
    // Champs additionnels pour compatibilité avec le backend
    val currency: String? = "usd",
    val description: String? = null
)

/**
 * Réponse pour un retrait
 * Structure flexible pour s'adapter aux changements du backend
 */
data class WithdrawResponse(
    val success: Boolean? = null, // Peut être null si le backend utilise un autre champ
    val message: String? = null, // Peut être null
    val withdrawId: String? = null,
    val amount: Double? = null,
    val status: String? = null, // pending, processing, completed, failed
    // Champs additionnels pour compatibilité
    val id: String? = null, // Alternative à withdrawId
    val error: String? = null, // Message d'erreur alternatif
    val data: Any? = null // Pour les réponses avec structure imbriquée
)

/**
 * Réponse pour le solde disponible
 */
data class AvailableBalanceResponse(
    val availableBalance: Double,
    val currency: String? = "usd"
)

