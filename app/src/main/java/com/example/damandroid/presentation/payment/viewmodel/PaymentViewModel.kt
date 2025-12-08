package com.example.damandroid.presentation.payment.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.damandroid.api.*
import com.example.damandroid.auth.UserSession
import com.example.damandroid.presentation.payment.model.PaymentUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PaymentViewModel(
    private val paymentApiService: PaymentApiService
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(PaymentUiState())
    val uiState: StateFlow<PaymentUiState> = _uiState
    
    /**
     * Initialiser le paiement pour une activité
     */
    fun initializePayment(activityId: String, amount: Double, activityTitle: String) {
        viewModelScope.launch {
            _uiState.update { 
                it.copy(
                    isLoading = true,
                    error = null,
                    activityId = activityId,
                    amount = amount,
                    activityTitle = activityTitle
                )
            }
            
            try {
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
                
                val response = paymentApiService.createPaymentIntent(
                    bearerToken = "Bearer $token",
                    request = CreatePaymentIntentRequest(
                        activityId = activityId,
                        amount = amount,
                        currency = "usd"
                    )
                )
                
                if (response.isSuccessful && response.body() != null) {
                    val paymentIntent = response.body()!!
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            clientSecret = paymentIntent.clientSecret,
                            paymentIntentId = paymentIntent.paymentIntentId,
                            error = null
                        )
                    }
                } else {
                    val errorMessage = response.errorBody()?.string() ?: "Failed to create payment intent"
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = errorMessage
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "An error occurred"
                    )
                }
            }
        }
    }
    
    /**
     * Confirmer le paiement après succès Stripe
     */
    fun confirmPayment(paymentIntentId: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, error = null) }
            
            try {
                val token = UserSession.token
                if (token == null) {
                    _uiState.update { it.copy(isProcessing = false, error = "User not authenticated") }
                    onError("User not authenticated")
                    return@launch
                }
                
                val response = paymentApiService.confirmPayment(
                    bearerToken = "Bearer $token",
                    request = ConfirmPaymentRequest(
                        paymentIntentId = paymentIntentId,
                        activityId = _uiState.value.activityId
                    )
                )
                
                if (response.isSuccessful && response.body() != null) {
                    val confirmResponse = response.body()!!
                    if (confirmResponse.success) {
                        _uiState.update {
                            it.copy(
                                isProcessing = false,
                                paymentSuccess = true,
                                error = null
                            )
                        }
                        onSuccess()
                    } else {
                        val errorMsg = confirmResponse.message
                        _uiState.update {
                            it.copy(
                                isProcessing = false,
                                error = errorMsg
                            )
                        }
                        onError(errorMsg)
                    }
                } else {
                    val errorMessage = response.errorBody()?.string() ?: "Failed to confirm payment"
                    _uiState.update {
                        it.copy(
                            isProcessing = false,
                            error = errorMessage
                        )
                    }
                    onError(errorMessage)
                }
            } catch (e: Exception) {
                val errorMsg = e.message ?: "An error occurred"
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        error = errorMsg
                    )
                }
                onError(errorMsg)
            }
        }
    }
    
    /**
     * Vérifier si l'utilisateur a déjà payé pour cette activité
     */
    fun checkPaymentStatus(activityId: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                val token = UserSession.token
                if (token == null) {
                    onResult(false)
                    return@launch
                }
                
                val response = paymentApiService.checkPayment(
                    bearerToken = "Bearer $token",
                    activityId = activityId
                )
                
                if (response.isSuccessful && response.body() != null) {
                    val checkResponse = response.body()!!
                    onResult(checkResponse.hasPaid && checkResponse.isParticipant)
                } else {
                    onResult(false)
                }
            } catch (e: Exception) {
                android.util.Log.e("PaymentViewModel", "Error checking payment status: ${e.message}")
                onResult(false)
            }
        }
    }
    
    fun updateEmail(email: String) {
        _uiState.update { it.copy(email = email) }
    }
    
    fun updateCardNumber(cardNumber: String) {
        // Formater le numéro de carte avec des espaces tous les 4 chiffres
        val formatted = cardNumber.replace(" ", "").chunked(4).joinToString(" ")
        _uiState.update { it.copy(cardNumber = formatted) }
    }
    
    fun updateExpiryDate(expiryDate: String) {
        // Formater la date d'expiration MM/YY
        var formatted = expiryDate.replace("/", "").replace(" ", "")
        if (formatted.length > 2) {
            formatted = formatted.substring(0, 2) + "/" + formatted.substring(2)
        }
        if (formatted.length > 5) {
            formatted = formatted.substring(0, 5)
        }
        _uiState.update { it.copy(expiryDate = formatted) }
    }
    
    fun updateCvc(cvc: String) {
        // Limiter à 3-4 chiffres
        val formatted = cvc.take(4)
        _uiState.update { it.copy(cvc = formatted) }
    }
    
    fun updateCardholderName(name: String) {
        _uiState.update { it.copy(cardholderName = name) }
    }
    
    fun updateCountry(country: String) {
        _uiState.update { it.copy(country = country) }
    }
    
    fun resetState() {
        _uiState.value = PaymentUiState(
            // Conserver l'activityId, amount, et activityTitle si on veut
            // Mais réinitialiser clientSecret et paymentIntentId pour forcer la création d'un nouveau PaymentIntent
        )
    }
    
    /**
     * Définir une erreur dans l'état UI
     */
    fun setError(errorMessage: String) {
        _uiState.update { it.copy(error = errorMessage) }
    }
}

