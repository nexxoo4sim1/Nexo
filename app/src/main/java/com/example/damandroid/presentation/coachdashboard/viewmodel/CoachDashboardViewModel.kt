package com.example.damandroid.presentation.coachdashboard.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.damandroid.api.RetrofitClient
import com.example.damandroid.auth.UserSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.YearMonth

data class CoachDashboardUiState(
    val isLoading: Boolean = false,
    val totalEarnings: Double = 0.0, // Total brut des gains
    val availableBalance: Double = 0.0, // Solde disponible (total - retraits)
    val earningsByDate: Map<String, Double> = emptyMap(), // Format: "YYYY-MM-DD" -> amount
    val averageRating: Double = 0.0,
    val totalReviews: Int = 0,
    val reviews: List<CoachReviewItem> = emptyList(),
    val error: String? = null,
    val withdrawMessage: String? = null,
    val isWithdrawing: Boolean = false
)

data class CoachReviewItem(
    val id: String,
    val reviewerName: String,
    val reviewerInitial: String,
    val reviewerAvatar: String?,
    val sessionName: String,
    val comment: String,
    val date: String,
    val rating: Int
)

class CoachDashboardViewModel : ViewModel() {
    
    private val _uiState = MutableStateFlow(CoachDashboardUiState(isLoading = true))
    val uiState: StateFlow<CoachDashboardUiState> = _uiState
    
    private val paymentApiService = RetrofitClient.paymentApiService
    private val reviewApiService = RetrofitClient.reviewApiService
    
    init {
        loadDashboardData()
    }
    
    fun loadDashboardData(year: Int? = null, month: Int? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            
            val token = UserSession.token
            if (token == null) {
                _uiState.update { 
                    it.copy(
                        isLoading = false,
                        error = "User not authenticated"
                    ) 
                }
                return@launch
            }
            
            val bearerToken = "Bearer $token"
            
            // Charger les earnings
            try {
                android.util.Log.d("CoachDashboardViewModel", "📊 Loading earnings for year=$year, month=$month")
                val earningsResponse = paymentApiService.getCoachEarnings(
                    bearerToken = bearerToken,
                    year = year,
                    month = month
                )
                
                android.util.Log.d("CoachDashboardViewModel", "📊 Earnings response: code=${earningsResponse.code()}, isSuccessful=${earningsResponse.isSuccessful}")
                
                if (earningsResponse.isSuccessful && earningsResponse.body() != null) {
                    val earningsData = earningsResponse.body()!!
                    android.util.Log.d("CoachDashboardViewModel", "✅ Earnings loaded: total=${earningsData.totalEarnings}, count=${earningsData.earnings.size}")
                    
                    val earningsMap = earningsData.earnings.associate { 
                        it.date to it.amount 
                    }
                    
                    // Charger le solde disponible (total - retraits)
                    var availableBalance = earningsData.totalEarnings
                    try {
                        val balanceResponse = paymentApiService.getAvailableBalance(bearerToken)
                        if (balanceResponse.isSuccessful && balanceResponse.body() != null) {
                            availableBalance = balanceResponse.body()!!.availableBalance
                            android.util.Log.d("CoachDashboardViewModel", "✅ Available balance loaded: $availableBalance")
                        } else {
                            android.util.Log.w("CoachDashboardViewModel", "⚠️ Balance endpoint not available, using total earnings")
                        }
                    } catch (e: Exception) {
                        android.util.Log.w("CoachDashboardViewModel", "⚠️ Error loading balance, using total earnings: ${e.message}")
                        // Si l'endpoint n'existe pas encore, utiliser le total brut
                    }
                    
                    _uiState.update { 
                        it.copy(
                            totalEarnings = earningsData.totalEarnings,
                            availableBalance = availableBalance,
                            earningsByDate = earningsMap
                        ) 
                    }
                } else {
                    val errorBody = earningsResponse.errorBody()?.string()
                    android.util.Log.w("CoachDashboardViewModel", "❌ Failed to load earnings: code=${earningsResponse.code()}, error=$errorBody")
                    // Si l'endpoint n'existe pas (404), on garde les valeurs par défaut
                    if (earningsResponse.code() == 404) {
                        android.util.Log.w("CoachDashboardViewModel", "⚠️ Endpoint /payments/coach/earnings not found. Backend implementation required.")
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("CoachDashboardViewModel", "❌ Error loading earnings", e)
            }
            
            // Charger les reviews
            try {
                android.util.Log.d("CoachDashboardViewModel", "⭐ Loading reviews...")
                val reviewsResponse = reviewApiService.getCoachReviews(
                    bearerToken = bearerToken,
                    limit = 50
                )
                
                android.util.Log.d("CoachDashboardViewModel", "⭐ Reviews response: code=${reviewsResponse.code()}, isSuccessful=${reviewsResponse.isSuccessful}")
                
                if (reviewsResponse.isSuccessful && reviewsResponse.body() != null) {
                    val reviewsData = reviewsResponse.body()!!
                    android.util.Log.d("CoachDashboardViewModel", "✅ Reviews loaded: count=${reviewsData.reviews.size}, avgRating=${reviewsData.averageRating}")
                    android.util.Log.d("CoachDashboardViewModel", "📋 Reviews data: ${reviewsData.reviews.map { "${it.userName} - ${it.rating} stars" }}")
                    
                    // Convertir les reviews en CoachReviewItem
                    val reviewItems = reviewsData.reviews.map { review ->
                        android.util.Log.d("CoachDashboardViewModel", "🔄 Mapping review: userName=${review.userName}, rating=${review.rating}, activityTitle=${review.activityTitle}")
                        val reviewerName = review.userName ?: "Anonymous"
                        val initial = reviewerName.take(1).uppercase()
                        
                        // Formater la date
                        val formattedDate = try {
                            val instant = java.time.Instant.parse(review.createdAt)
                            val localDate = instant.atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                            val formatter = java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy", java.util.Locale.ENGLISH)
                            localDate.format(formatter)
                        } catch (e: Exception) {
                            "Recently"
                        }
                        
                        CoachReviewItem(
                            id = review.id ?: review._id,
                            reviewerName = reviewerName,
                            reviewerInitial = initial,
                            reviewerAvatar = review.userAvatar,
                            sessionName = review.activityTitle ?: "Session",
                            comment = review.comment ?: "",
                            date = formattedDate,
                            rating = review.rating
                        )
                    }
                    
                    android.util.Log.d("CoachDashboardViewModel", "📊 Updating UI state: averageRating=${reviewsData.averageRating}, totalReviews=${reviewsData.totalReviews}, reviewItems.size=${reviewItems.size}")
                    
                    _uiState.update { 
                        it.copy(
                            averageRating = reviewsData.averageRating,
                            totalReviews = reviewsData.totalReviews,
                            reviews = reviewItems,
                            isLoading = false
                        ) 
                    }
                    
                    android.util.Log.d("CoachDashboardViewModel", "✅ UI state updated. Current reviews count: ${_uiState.value.reviews.size}")
                } else {
                    val errorBody = reviewsResponse.errorBody()?.string()
                    android.util.Log.w("CoachDashboardViewModel", "❌ Failed to load reviews: code=${reviewsResponse.code()}, error=$errorBody")
                    // Si l'endpoint n'existe pas (404), on garde les valeurs par défaut
                    if (reviewsResponse.code() == 404) {
                        android.util.Log.w("CoachDashboardViewModel", "⚠️ Endpoint /reviews/coach not found. Backend implementation required.")
                    }
                    _uiState.update { it.copy(isLoading = false) }
                }
            } catch (e: Exception) {
                android.util.Log.e("CoachDashboardViewModel", "❌ Error loading reviews", e)
                _uiState.update { 
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "Failed to load dashboard data"
                    ) 
                }
            }
        }
    }
    
    fun refresh(year: Int? = null, month: Int? = null) {
        loadDashboardData(year, month)
    }
    
    /**
     * Demander un retrait des gains
     */
    fun requestWithdraw(amount: Double, bankAccount: String? = null) {
        viewModelScope.launch {
            _uiState.update { 
                it.copy(
                    isWithdrawing = true,
                    error = null,
                    withdrawMessage = null
                ) 
            }
            
            val token = UserSession.token
            if (token == null) {
                _uiState.update { 
                    it.copy(
                        isWithdrawing = false,
                        error = "User not authenticated"
                    ) 
                }
                return@launch
            }
            
            val bearerToken = "Bearer $token"
            
            try {
                android.util.Log.d("CoachDashboardViewModel", "💰 Requesting withdraw: amount=$amount")
                
                android.util.Log.d("CoachDashboardViewModel", "💰 Requesting withdraw: amount=$amount, bankAccount=${if (bankAccount != null) "provided" else "not provided"}")
                
                val withdrawResponse = paymentApiService.requestWithdraw(
                    bearerToken = bearerToken,
                    request = com.example.damandroid.api.WithdrawRequest(
                        amount = amount,
                        bankAccount = bankAccount,
                        paymentMethod = "bank_transfer", // Max 50 chars selon backend
                        currency = "usd"
                    )
                )
                
                android.util.Log.d("CoachDashboardViewModel", "💰 Withdraw response: code=${withdrawResponse.code()}, isSuccessful=${withdrawResponse.isSuccessful}")
                
                if (withdrawResponse.isSuccessful && withdrawResponse.body() != null) {
                    val response = withdrawResponse.body()!!
                    
                    // Gérer différentes structures de réponse du backend
                    val successMessage = response.message 
                        ?: response.error 
                        ?: if (response.success == true) "Withdrawal request submitted successfully" else null
                        ?: "Withdrawal request processed"
                    
                    android.util.Log.d("CoachDashboardViewModel", "✅ Withdraw request successful: $successMessage")
                    
                    // Mettre à jour immédiatement le solde disponible en soustrayant le montant retiré
                    val withdrawnAmount = response.amount ?: amount
                    val currentBalance = _uiState.value.availableBalance
                    val newBalance = (currentBalance - withdrawnAmount).coerceAtLeast(0.0)
                    
                    android.util.Log.d("CoachDashboardViewModel", "💰 Updating balance: $currentBalance - $withdrawnAmount = $newBalance")
                    
                    _uiState.update { currentState ->
                        currentState.copy(
                            isWithdrawing = false,
                            withdrawMessage = successMessage,
                            error = null,
                            availableBalance = newBalance
                        )
                    }
                    
                    // Ne PAS recharger le solde disponible depuis le backend immédiatement
                    // car le backend peut ne pas avoir mis à jour le solde si le retrait est "pending"
                    // On recharge seulement les reviews, pas les earnings/balance
                    viewModelScope.launch {
                        try {
                            val token = UserSession.token
                            if (token != null) {
                                val bearerToken = "Bearer $token"
                                val reviewsResponse = reviewApiService.getCoachReviews(
                                    bearerToken = bearerToken,
                                    limit = 50
                                )
                                
                                if (reviewsResponse.isSuccessful && reviewsResponse.body() != null) {
                                    val reviewsData = reviewsResponse.body()!!
                                    val reviewItems = reviewsData.reviews.map { review ->
                                        val reviewerName = review.userName ?: "Anonymous"
                                        val initial = reviewerName.take(1).uppercase()
                                        
                                        val formattedDate = try {
                                            val instant = java.time.Instant.parse(review.createdAt)
                                            val localDate = instant.atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                                            val formatter = java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy", java.util.Locale.ENGLISH)
                                            localDate.format(formatter)
                                        } catch (e: Exception) {
                                            "Recently"
                                        }
                                        
                                        CoachReviewItem(
                                            id = review.id ?: review._id,
                                            reviewerName = reviewerName,
                                            reviewerInitial = initial,
                                            reviewerAvatar = review.userAvatar,
                                            sessionName = review.activityTitle ?: "Session",
                                            comment = review.comment ?: "",
                                            date = formattedDate,
                                            rating = review.rating
                                        )
                                    }
                                    
                                    _uiState.update {
                                        it.copy(
                                            averageRating = reviewsData.averageRating,
                                            totalReviews = reviewsData.totalReviews,
                                            reviews = reviewItems
                                        )
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("CoachDashboardViewModel", "❌ Error reloading reviews after withdraw", e)
                        }
                    }
                } else {
                    val errorBody = withdrawResponse.errorBody()?.string()
                    android.util.Log.w("CoachDashboardViewModel", "❌ Failed to withdraw: code=${withdrawResponse.code()}, error=$errorBody")
                    
                    // Essayer de parser le message d'erreur depuis le body
                    val errorMessage = try {
                        if (errorBody != null) {
                            val errorJson = com.google.gson.Gson().fromJson(errorBody, Map::class.java)
                            // Le message peut être un tableau ou une chaîne
                            val message = errorJson["message"]
                            when (message) {
                                is List<*> -> message.firstOrNull()?.toString() ?: "Validation error"
                                is String -> message
                                else -> errorJson["error"]?.toString()
                            } ?: errorJson["error"]?.toString()
                        } else null
                    } catch (e: Exception) {
                        android.util.Log.e("CoachDashboardViewModel", "Error parsing error body: ${e.message}")
                        null
                    } ?: when (withdrawResponse.code()) {
                        400 -> "Invalid amount or insufficient balance"
                        401 -> "Unauthorized - Please login again"
                        404 -> "Withdraw endpoint not found"
                        500 -> "Server error - Please try again later"
                        else -> "Failed to process withdrawal request"
                    }
                    
                    _uiState.update { 
                        it.copy(
                            isWithdrawing = false,
                            error = errorMessage
                        ) 
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("CoachDashboardViewModel", "❌ Error requesting withdraw", e)
                _uiState.update { 
                    it.copy(
                        isWithdrawing = false,
                        error = e.message ?: "Failed to process withdrawal request"
                    ) 
                }
            }
        }
    }
    
    /**
     * Réinitialiser le message de retrait
     */
    fun clearWithdrawMessage() {
        _uiState.update { it.copy(withdrawMessage = null) }
    }
}

