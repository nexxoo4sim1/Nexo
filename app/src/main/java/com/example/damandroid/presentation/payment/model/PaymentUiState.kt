package com.example.damandroid.presentation.payment.model

data class PaymentUiState(
    val isLoading: Boolean = false,
    val isProcessing: Boolean = false,
    val clientSecret: String? = null,
    val paymentIntentId: String? = null,
    val error: String? = null,
    val paymentSuccess: Boolean = false,
    val activityId: String = "",
    val amount: Double = 0.0,
    val activityTitle: String = "",
    // Form fields
    val email: String = "",
    val cardNumber: String = "",
    val expiryDate: String = "",
    val cvc: String = "",
    val cardholderName: String = "",
    val country: String = ""
)

