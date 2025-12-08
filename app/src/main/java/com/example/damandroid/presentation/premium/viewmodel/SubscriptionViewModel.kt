package com.example.damandroid.presentation.premium.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.damandroid.api.RetrofitClient
import com.example.damandroid.api.SubscriptionPlanDto
import com.example.damandroid.api.SubscriptionResponseDto
import com.example.damandroid.presentation.premium.model.SubscriptionUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.HttpException
import java.io.IOException

class SubscriptionViewModel : ViewModel() {
    private val apiService = RetrofitClient.subscriptionApiService
    
    private val _uiState = MutableStateFlow(SubscriptionUiState())
    val uiState: StateFlow<SubscriptionUiState> = _uiState.asStateFlow()
    
    init {
        loadPlans()
        loadCurrentSubscription()
    }
    
    fun loadPlans() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val response = apiService.getAvailablePlans()
                if (response.isSuccessful) {
                    val plansResponse = response.body()
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        plans = plansResponse?.plans ?: emptyList(),
                        currentPlan = plansResponse?.currentPlan
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Failed to load plans: ${response.message()}"
                    )
                }
            } catch (e: Exception) {
                Log.e("SubscriptionViewModel", "Error loading plans", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "Network error: ${e.message}"
                )
            }
        }
    }
    
    fun loadCurrentSubscription() {
        viewModelScope.launch {
            try {
                val response = apiService.getMySubscription()
                if (response.isSuccessful) {
                    _uiState.value = _uiState.value.copy(currentPlan = response.body())
                }
            } catch (e: Exception) {
                Log.e("SubscriptionViewModel", "Error loading subscription", e)
            }
        }
    }
    
    /**
     * Initialise le paiement Stripe pour un plan premium
     * Crée un SetupIntent pour collecter la méthode de paiement
     */
    fun initializePayment(planType: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isInitializingPayment = true,
                error = null,
                selectedPlanType = planType,
                clientSecret = null,
                setupIntentId = null
            )
            
            try {
                val request = com.example.damandroid.api.InitializePaymentRequest(planType = planType)
                val response = apiService.initializePayment(request)
                
                if (response.isSuccessful && response.body() != null) {
                    val paymentResponse = response.body()!!
                    _uiState.value = _uiState.value.copy(
                        isInitializingPayment = false,
                        clientSecret = paymentResponse.clientSecret,
                        setupIntentId = paymentResponse.setupIntentId
                    )
                    Log.d("SubscriptionViewModel", "Payment initialized successfully: setupIntentId=${paymentResponse.setupIntentId}")
                } else {
                    val errorBody = response.errorBody()?.string()
                    val errorMessage = extractErrorMessage(errorBody, response.code())
                    Log.e("SubscriptionViewModel", "Error initializing payment: ${response.code()} - $errorBody")
                    _uiState.value = _uiState.value.copy(
                        isInitializingPayment = false,
                        error = errorMessage,
                        selectedPlanType = null
                    )
                }
            } catch (e: HttpException) {
                val errorBody = e.response()?.errorBody()?.string()
                val errorMessage = extractErrorMessage(errorBody, e.code())
                Log.e("SubscriptionViewModel", "HttpException initializing payment: ${e.code()} - $errorBody")
                _uiState.value = _uiState.value.copy(
                    isInitializingPayment = false,
                    error = errorMessage,
                    selectedPlanType = null
                )
            } catch (e: IOException) {
                Log.e("SubscriptionViewModel", "IOException initializing payment", e)
                _uiState.value = _uiState.value.copy(
                    isInitializingPayment = false,
                    error = "Erreur de connexion. Vérifiez votre connexion internet.",
                    selectedPlanType = null
                )
            } catch (e: Exception) {
                Log.e("SubscriptionViewModel", "Error initializing payment", e)
                _uiState.value = _uiState.value.copy(
                    isInitializingPayment = false,
                    error = "Erreur inattendue: ${e.message ?: "Une erreur s'est produite"}",
                    selectedPlanType = null
                )
            }
        }
    }
    
    /**
     * Crée l'abonnement avec le paymentMethodId ou setupIntentId après succès du paiement Stripe
     */
    fun subscribeToPlan(planType: String, paymentMethodId: String? = null, setupIntentId: String? = null) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSubscribing = true, error = null)
            try {
                val request = com.example.damandroid.api.CreateSubscriptionRequest(
                    type = planType,
                    paymentMethodId = paymentMethodId,
                    setupIntentId = setupIntentId
                )
                val response = apiService.createSubscription(request)
                if (response.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        isSubscribing = false,
                        subscriptionSuccess = true,
                        currentPlan = response.body(),
                        // Réinitialiser les champs de paiement
                        clientSecret = null,
                        setupIntentId = null,
                        selectedPlanType = null
                    )
                    // Reload plans to refresh UI
                    loadPlans()
                } else {
                    val errorBody = response.errorBody()?.string()
                    val errorMessage = extractErrorMessage(errorBody, response.code())
                    Log.e("SubscriptionViewModel", "Error subscribing: ${response.code()} - $errorBody")
                    _uiState.value = _uiState.value.copy(
                        isSubscribing = false,
                        error = errorMessage
                    )
                }
            } catch (e: HttpException) {
                val errorBody = e.response()?.errorBody()?.string()
                val errorMessage = extractErrorMessage(errorBody, e.code())
                Log.e("SubscriptionViewModel", "HttpException subscribing: ${e.code()} - $errorBody")
                _uiState.value = _uiState.value.copy(
                    isSubscribing = false,
                    error = errorMessage
                )
            } catch (e: IOException) {
                Log.e("SubscriptionViewModel", "IOException subscribing", e)
                _uiState.value = _uiState.value.copy(
                    isSubscribing = false,
                    error = "Erreur de connexion. Vérifiez votre connexion internet."
                )
            } catch (e: Exception) {
                Log.e("SubscriptionViewModel", "Error subscribing", e)
                _uiState.value = _uiState.value.copy(
                    isSubscribing = false,
                    error = "Erreur inattendue: ${e.message ?: "Une erreur s'est produite"}"
                )
            }
        }
    }
    
    /**
     * Réinitialise l'état de paiement
     */
    fun resetPaymentState() {
        _uiState.value = _uiState.value.copy(
            clientSecret = null,
            setupIntentId = null,
            selectedPlanType = null,
            isInitializingPayment = false
        )
    }
    
    fun checkActivityLimit() {
        viewModelScope.launch {
            try {
                val response = apiService.checkActivityLimit()
                if (response.isSuccessful) {
                    val limit = response.body()
                    Log.d("SubscriptionViewModel", "Activity limit: $limit")
                }
            } catch (e: Exception) {
                Log.e("SubscriptionViewModel", "Error checking limit", e)
            }
        }
    }
    
    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
    
    fun setError(errorMessage: String) {
        _uiState.value = _uiState.value.copy(error = errorMessage)
    }
    
    fun clearSuccess() {
        _uiState.value = _uiState.value.copy(subscriptionSuccess = false)
    }
    
    /**
     * Extrait le message d'erreur depuis le JSON de réponse
     */
    private fun extractErrorMessage(errorBody: String?, statusCode: Int): String {
        if (errorBody == null) {
            return when (statusCode) {
                400 -> "Requête invalide. Veuillez vérifier vos informations."
                401 -> "Session expirée. Veuillez vous reconnecter."
                403 -> "Accès refusé."
                404 -> "Service non trouvé."
                500 -> "Erreur serveur. Veuillez réessayer plus tard."
                else -> "Erreur lors de l'abonnement. Code: $statusCode"
            }
        }
        
        return try {
            val json = JSONObject(errorBody)
            
            // Essayer d'extraire le message (peut être un string ou un array)
            val messageValue = json.opt("message")
            val errorMessage = when (messageValue) {
                is String -> messageValue
                is JSONArray -> {
                    // Si c'est un array, prendre le premier élément
                    if (messageValue.length() > 0) {
                        messageValue.getString(0)
                    } else {
                        null
                    }
                }
                else -> null
            }
            
            // Vérifier aussi l'erreur dans les logs backend (peut être dans un champ "error")
            val errorField = json.optString("error", "")
            
            // Construire le message final
            val finalMessage = when {
                errorMessage != null && errorMessage.isNotEmpty() -> errorMessage
                errorField.isNotEmpty() && errorField != "Internal server error" -> errorField
                else -> null
            }
            
            // Messages spécifiques pour les erreurs courantes
            when {
                finalMessage?.contains("No such price", ignoreCase = true) == true -> {
                    "Erreur de configuration Stripe : Le Price ID configuré n'existe pas. Veuillez contacter le support."
                }
                finalMessage?.contains("Type de subscription invalide", ignoreCase = true) == true -> {
                    "Erreur de configuration backend : Type d'abonnement non reconnu. Veuillez contacter le support."
                }
                finalMessage?.contains("paymentMethodId", ignoreCase = true) == true -> {
                    "Méthode de paiement requise. Veuillez configurer votre méthode de paiement."
                }
                finalMessage?.contains("must be a string", ignoreCase = true) == true -> {
                    "Méthode de paiement requise. Veuillez configurer votre méthode de paiement."
                }
                finalMessage?.contains("setupIntentId", ignoreCase = true) == true -> {
                    "Erreur lors de la configuration du paiement. Veuillez réessayer."
                }
                finalMessage?.contains("Internal server error", ignoreCase = true) == true -> {
                    "Erreur serveur. Le problème a été signalé à l'équipe technique."
                }
                finalMessage != null && finalMessage.isNotEmpty() -> finalMessage
                else -> {
                    // Si pas de message spécifique, utiliser un message par défaut
                    when (statusCode) {
                        400 -> "Requête invalide. Veuillez vérifier vos informations."
                        401 -> "Session expirée. Veuillez vous reconnecter."
                        403 -> "Accès refusé."
                        404 -> "Service non trouvé."
                        500 -> "Erreur serveur. Veuillez réessayer plus tard ou contacter le support."
                        else -> "Erreur lors de l'abonnement. Code: $statusCode"
                    }
                }
            }
        } catch (e: Exception) {
            Log.w("SubscriptionViewModel", "Failed to parse error JSON: ${e.message}")
            Log.w("SubscriptionViewModel", "Error body: $errorBody")
            
            // Si le parsing JSON échoue, essayer de retourner le message brut
            val rawMessage = errorBody.take(200)
            when (statusCode) {
                500 -> {
                    if (rawMessage.contains("Type de subscription invalide", ignoreCase = true)) {
                        "Erreur de configuration backend : Type d'abonnement non reconnu. Veuillez contacter le support."
                    } else {
                        "Erreur serveur. Détails: ${rawMessage.take(100)}"
                    }
                }
                400 -> "Requête invalide. Veuillez vérifier vos informations."
                401 -> "Session expirée. Veuillez vous reconnecter."
                403 -> "Accès refusé."
                404 -> "Service non trouvé."
                else -> "Erreur lors de l'abonnement: ${rawMessage.take(100)}"
            }
        }
    }
}

