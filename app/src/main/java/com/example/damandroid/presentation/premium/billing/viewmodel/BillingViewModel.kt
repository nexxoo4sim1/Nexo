package com.example.damandroid.presentation.premium.billing.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.damandroid.api.RetrofitClient
import com.example.damandroid.api.PaymentHistoryDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class BillingUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val paymentHistory: PaymentHistoryDto? = null,
    val currentSubscription: com.example.damandroid.api.SubscriptionResponseDto? = null
)

class BillingViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(BillingUiState())
    val uiState: StateFlow<BillingUiState> = _uiState.asStateFlow()

    init {
        loadPaymentHistory()
    }

    fun loadPaymentHistory() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            android.util.Log.d("BillingViewModel", "💳 Loading payment history...")
            
            try {
                // Charger la subscription actuelle et l'historique des paiements en parallèle
                val paymentHistoryResponse = RetrofitClient.subscriptionApiService.getPaymentHistory()
                val subscriptionResponse = RetrofitClient.subscriptionApiService.getMySubscription()
                
                android.util.Log.d("BillingViewModel", "📡 Payment history response: code=${paymentHistoryResponse.code()}, isSuccessful=${paymentHistoryResponse.isSuccessful}")
                android.util.Log.d("BillingViewModel", "📡 Subscription response: code=${subscriptionResponse.code()}, isSuccessful=${subscriptionResponse.isSuccessful}")
                
                var paymentData: PaymentHistoryDto? = null
                var subscription: com.example.damandroid.api.SubscriptionResponseDto? = null
                
                if (paymentHistoryResponse.isSuccessful && paymentHistoryResponse.body() != null) {
                    paymentData = paymentHistoryResponse.body()!!
                    android.util.Log.d("BillingViewModel", "✅ Payment history loaded successfully:")
                    android.util.Log.d("BillingViewModel", "   - Total paid: ${paymentData.totalPaid}")
                    android.util.Log.d("BillingViewModel", "   - Payments count: ${paymentData.payments.size}")
                    android.util.Log.d("BillingViewModel", "   - Next payment date: ${paymentData.nextPaymentDate}")
                    android.util.Log.d("BillingViewModel", "   - Next payment amount: ${paymentData.nextPaymentAmount}")
                    
                    paymentData.payments.forEachIndexed { index, payment ->
                        android.util.Log.d("BillingViewModel", "   - Payment $index: ${payment.plan}, ${payment.amount}€, status=${payment.status}")
                    }
                } else {
                    val errorBody = paymentHistoryResponse.errorBody()?.string()
                    android.util.Log.e("BillingViewModel", "❌ Error loading payment history: code=${paymentHistoryResponse.code()}, message=${paymentHistoryResponse.message()}, body=$errorBody")
                }
                
                if (subscriptionResponse.isSuccessful && subscriptionResponse.body() != null) {
                    subscription = subscriptionResponse.body()!!
                    android.util.Log.d("BillingViewModel", "✅ Current subscription loaded: type=${subscription.type}, monthlyPrice=${subscription.monthlyPrice}")
                } else {
                    android.util.Log.w("BillingViewModel", "⚠️ Could not load current subscription: code=${subscriptionResponse.code()}")
                }
                
                // ✅ Corriger les montants des paiements pending
                if (paymentData != null && subscription != null) {
                    val correctedPayments = paymentData.payments.map { payment ->
                        // Si le paiement est pending et a un montant de 0, utiliser le monthlyPrice
                        if (payment.status == "pending" && payment.amount == 0.0) {
                            android.util.Log.d("BillingViewModel", "🔧 Correcting pending payment amount: ${payment.id} from 0.0 to ${subscription.monthlyPrice}")
                            payment.copy(amount = subscription.monthlyPrice)
                        } else {
                            payment
                        }
                    }
                    
                    // ✅ Recalculer totalPaid
                    // Si aucun paiement "success" mais qu'il y a une subscription active,
                    // compter les paiements "pending" comme payés (solution temporaire)
                    val successPayments = correctedPayments.filter { it.status == "success" }
                    val correctedTotalPaid = if (successPayments.isEmpty() && subscription.status == "active") {
                        // ✅ Solution temporaire : Si pas de paiement "success" mais subscription active,
                        // compter les paiements "pending" comme payés
                        val pendingPayments = correctedPayments.filter { it.status == "pending" }
                        if (pendingPayments.isNotEmpty()) {
                            val pendingTotal = pendingPayments.sumOf { it.amount }
                            android.util.Log.d("BillingViewModel", "⚠️ No success payments found, counting pending payments as paid: $pendingTotal")
                            pendingTotal
                        } else {
                            0.0
                        }
                    } else {
                        // Comportement normal : compter seulement les paiements "success"
                        successPayments.sumOf { it.amount }
                    }
                    
                    android.util.Log.d("BillingViewModel", "🔧 Corrected total paid: $correctedTotalPaid (was ${paymentData.totalPaid})")
                    
                    paymentData = paymentData.copy(
                        payments = correctedPayments,
                        totalPaid = correctedTotalPaid
                    )
                }
                
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    paymentHistory = paymentData,
                    currentSubscription = subscription,
                    error = if (paymentData == null) "Failed to load payment history" else null
                )
            } catch (e: Exception) {
                android.util.Log.e("BillingViewModel", "❌ Exception loading payment history", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "An error occurred: ${e.javaClass.simpleName}"
                )
            }
        }
    }

    fun retry() {
        loadPaymentHistory()
    }
}

