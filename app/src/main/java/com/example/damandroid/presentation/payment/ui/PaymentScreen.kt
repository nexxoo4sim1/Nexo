package com.example.damandroid.presentation.payment.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.text.KeyboardOptions
import com.example.damandroid.presentation.payment.viewmodel.PaymentViewModel
import com.stripe.android.paymentsheet.PaymentSheet
import com.stripe.android.paymentsheet.PaymentSheetResult
import com.stripe.android.paymentsheet.PaymentSheetResultCallback

@Composable
fun PaymentRoute(
    activityId: String,
    amount: Double,
    activityTitle: String,
    viewModel: PaymentViewModel,
    paymentSheet: PaymentSheet?,
    onBack: () -> Unit,
    onPaymentSuccess: (String) -> Unit, // activityId
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val mainActivity = context as? com.example.damandroid.MainActivity
    
    // Callback pour gérer le résultat du paiement
    val paymentResultCallback = remember {
        PaymentSheetResultCallback { result ->
            when (result) {
                is PaymentSheetResult.Completed -> {
                    android.util.Log.d("PaymentRoute", "✅ PaymentSheet completed, confirming payment...")
                    // Paiement réussi, confirmer avec le backend
                    uiState.paymentIntentId?.let { paymentIntentId ->
                        viewModel.confirmPayment(
                            paymentIntentId = paymentIntentId,
                            onSuccess = {
                                android.util.Log.d("PaymentRoute", "✅ Payment confirmed successfully")
                                onPaymentSuccess(activityId)
                            },
                            onError = { error ->
                                android.util.Log.e("PaymentRoute", "❌ Payment confirmation failed: $error")
                                // L'erreur sera affichée dans l'UI via uiState.error
                                viewModel.setError("Payment confirmation failed: $error")
                            }
                        )
                    } ?: run {
                        android.util.Log.e("PaymentRoute", "❌ PaymentIntentId is null, cannot confirm payment")
                        viewModel.setError("Payment initialization error: Missing Payment Intent ID.")
                    }
                }
                is PaymentSheetResult.Canceled -> {
                    android.util.Log.d("PaymentRoute", "⚠️ PaymentSheet canceled by user")
                    onBack()
                }
                is PaymentSheetResult.Failed -> {
                    val errorMsg = result.error.message ?: "Unknown error"
                    android.util.Log.e("PaymentRoute", "❌ PaymentSheet failed: $errorMsg")
                    android.util.Log.e("PaymentRoute", "❌ PaymentSheet error: ${result.error}")
                    // Mettre à jour l'état avec l'erreur pour l'afficher dans l'UI
                    viewModel.setError("Payment failed: $errorMsg")
                }
            }
        }
    }
    
    // Enregistrer le callback dans MainActivity pour qu'il soit appelé par le PaymentSheet
    LaunchedEffect(paymentResultCallback, mainActivity) {
        mainActivity?.paymentResultCallback = paymentResultCallback
        android.util.Log.d("PaymentRoute", "PaymentResultCallback registered in MainActivity")
    }
    
    // Nettoyer le callback quand on quitte PaymentRoute
    DisposableEffect(Unit) {
        onDispose {
            mainActivity?.paymentResultCallback = null
            android.util.Log.d("PaymentRoute", "PaymentResultCallback cleared from MainActivity")
        }
    }
    
    // Réinitialiser l'état quand on entre dans PaymentRoute pour forcer la création d'un nouveau PaymentIntent
    LaunchedEffect(activityId) {
        // Réinitialiser l'état pour éviter de réutiliser un PaymentIntent déjà utilisé
        viewModel.resetState()
        // Créer un nouveau PaymentIntent
        viewModel.initializePayment(activityId, amount, activityTitle)
    }
    
    PaymentScreen(
        uiState = uiState,
        onBack = onBack,
        onPaymentSuccess = { onPaymentSuccess(activityId) },
        viewModel = viewModel,
        paymentSheet = paymentSheet,
        paymentResultCallback = paymentResultCallback,
        modifier = modifier
    )
}

@Composable
private fun PaymentScreen(
    uiState: com.example.damandroid.presentation.payment.model.PaymentUiState,
    onBack: () -> Unit,
    onPaymentSuccess: () -> Unit,
    viewModel: PaymentViewModel,
    paymentSheet: PaymentSheet?,
    paymentResultCallback: PaymentSheetResultCallback,
    modifier: Modifier = Modifier
) {
    // Lambda pour afficher le PaymentSheet à la demande
    val showPaymentSheetLambda: () -> Unit = {
        android.util.Log.d("PaymentScreen", "showPaymentSheetLambda called: clientSecret=${uiState.clientSecret != null}, paymentSheet=${paymentSheet != null}")
        
        if (uiState.clientSecret != null && paymentSheet != null) {
            try {
                paymentSheet.presentWithPaymentIntent(
                    paymentIntentClientSecret = uiState.clientSecret!!,
                    configuration = PaymentSheet.Configuration(
                        merchantDisplayName = "Nexo Sports"
                    )
                )
                android.util.Log.d("PaymentScreen", "PaymentSheet presented successfully")
            } catch (e: Exception) {
                android.util.Log.e("PaymentScreen", "Error showing payment sheet: ${e.message}", e)
            }
        } else {
            android.util.Log.e("PaymentScreen", "Cannot show payment sheet: clientSecret=${uiState.clientSecret != null}, paymentSheet=${paymentSheet != null}")
        }
    }
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
    ) {
        // Header (fixed)
        PaymentHeader(
            activityTitle = uiState.activityTitle,
            onBack = onBack
        )
        
        // Content (scrollable)
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(48.dp),
                        color = Color(0xFF6366F1)
                    )
                    Text(
                        text = "Preparing payment...",
                        fontSize = 16.sp,
                        color = Color(0xFF6B7280)
                    )
                }
            }
        } else if (uiState.error != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                PaymentErrorState(
                    error = uiState.error,
                    onRetry = {
                        viewModel.initializePayment(
                            uiState.activityId,
                            uiState.amount,
                            uiState.activityTitle
                        )
                    },
                    onBack = onBack
                )
            }
            } else {
                PaymentContent(
                    amount = uiState.amount,
                    activityTitle = uiState.activityTitle,
                    email = uiState.email,
                    cardNumber = uiState.cardNumber,
                    expiryDate = uiState.expiryDate,
                    cvc = uiState.cvc,
                    cardholderName = uiState.cardholderName,
                    country = uiState.country,
                    onEmailChange = viewModel::updateEmail,
                    onCardNumberChange = viewModel::updateCardNumber,
                    onExpiryDateChange = viewModel::updateExpiryDate,
                    onCvcChange = viewModel::updateCvc,
                    onCardholderNameChange = viewModel::updateCardholderName,
                    onCountryChange = viewModel::updateCountry,
                    onPayNow = {
                        // Afficher le PaymentSheet quand l'utilisateur clique sur "Pay Now"
                        showPaymentSheetLambda()
                    },
                    isProcessing = uiState.isProcessing,
                    modifier = Modifier.weight(1f)
                )
            }
    }
}

@Composable
private fun PaymentHeader(
    activityTitle: String,
    onBack: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = Color(0xFF1F2937)
                )
            }
            
            Text(
                text = "Payment",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1F2937),
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.size(48.dp)) // Balance pour centrer le titre
        }
    }
}

@Composable
private fun PaymentContent(
    amount: Double,
    activityTitle: String,
    email: String,
    cardNumber: String,
    expiryDate: String,
    cvc: String,
    cardholderName: String,
    country: String,
    onEmailChange: (String) -> Unit,
    onCardNumberChange: (String) -> Unit,
    onExpiryDateChange: (String) -> Unit,
    onCvcChange: (String) -> Unit,
    onCardholderNameChange: (String) -> Unit,
    onCountryChange: (String) -> Unit,
    onPayNow: () -> Unit,
    isProcessing: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Item Title and Price (centered, like Stripe)
        Spacer(modifier = Modifier.height(32.dp))
        
        Text(
            text = activityTitle.uppercase(),
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF1F2937),
            letterSpacing = 0.5.sp
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Text(
            text = String.format("$%.2f", amount),
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1F2937)
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        // Express Payment Options (Apple Pay, Stripe Link)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Apple Pay Button
            Button(
                onClick = { /* TODO: Implement Apple Pay */ },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Black
                )
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "􀣺",
                        fontSize = 18.sp
                    )
                    Text(
                        text = "Pay",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
            
            // Stripe Link Button
            Button(
                onClick = { /* TODO: Implement Stripe Link */ },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF635BFF)
                )
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "→",
                        fontSize = 18.sp,
                        color = Color.White
                    )
                    Text(
                        text = "link",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }
        
        // OR Separator
        Spacer(modifier = Modifier.height(24.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = Color(0xFFE5E7EB),
                thickness = 1.dp
            )
            Text(
                text = "OR",
                fontSize = 14.sp,
                color = Color(0xFF6B7280),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = Color(0xFFE5E7EB),
                thickness = 1.dp
            )
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Form Fields
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Email Field
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Email",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF1F2937)
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = onEmailChange,
                    placeholder = {
                        Text(
                            text = "email@example.com",
                            color = Color(0xFF9CA3AF)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF635BFF),
                        unfocusedBorderColor = Color(0xFFE5E7EB),
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    ),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email
                    )
                )
            }
            
            // Payment Method Section
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = "Payment method",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1F2937)
                )
                
                // Card Information
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Card information",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF1F2937)
                    )
                    
                    // Card Number Field with Card Icons
                    OutlinedTextField(
                        value = cardNumber,
                        onValueChange = onCardNumberChange,
                        placeholder = {
                            Text(
                                text = "1234 1234 1234 1234",
                                color = Color(0xFF9CA3AF)
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF635BFF),
                            unfocusedBorderColor = Color(0xFFE5E7EB),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        ),
                        trailingIcon = {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(end = 8.dp)
                            ) {
                                // Card brand icons (simplified as text)
                                Text("VISA", fontSize = 8.sp, color = Color(0xFF6B7280), fontWeight = FontWeight.Medium)
                                Text("MC", fontSize = 8.sp, color = Color(0xFF6B7280), fontWeight = FontWeight.Medium)
                                Text("AMEX", fontSize = 8.sp, color = Color(0xFF6B7280), fontWeight = FontWeight.Medium)
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number
                        )
                    )
                    
                    // Expiry and CVC Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = expiryDate,
                            onValueChange = onExpiryDateChange,
                            placeholder = {
                                Text(
                                    text = "MM/YY",
                                    color = Color(0xFF9CA3AF)
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF635BFF),
                                unfocusedBorderColor = Color(0xFFE5E7EB),
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White
                            ),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number
                            )
                        )
                        
                        OutlinedTextField(
                            value = cvc,
                            onValueChange = onCvcChange,
                            placeholder = {
                                Text(
                                    text = "CVC",
                                    color = Color(0xFF9CA3AF)
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF635BFF),
                                unfocusedBorderColor = Color(0xFFE5E7EB),
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White
                            ),
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = "CVC location",
                                    modifier = Modifier.size(16.dp),
                                    tint = Color(0xFF9CA3AF)
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number
                            )
                        )
                    }
                }
                
                // Cardholder Name
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Cardholder name",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF1F2937)
                    )
                    OutlinedTextField(
                        value = cardholderName,
                        onValueChange = onCardholderNameChange,
                        placeholder = {
                            Text(
                                text = "Full name on card",
                                color = Color(0xFF9CA3AF)
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF635BFF),
                            unfocusedBorderColor = Color(0xFFE5E7EB),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text
                        )
                    )
                }
                
                    // Country or Region
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Country or region",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF1F2937)
                    )
                    var showCountryPicker by remember { mutableStateOf(false) }
                    val countries = listOf("United States", "Canada", "United Kingdom", "France", "Germany", "Spain", "Italy", "Tunisia", "Morocco", "Algeria")
                    
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showCountryPicker = true }
                    ) {
                        OutlinedTextField(
                            value = country,
                            onValueChange = { },
                            placeholder = {
                                Text(
                                    text = "Select country",
                                    color = Color(0xFF9CA3AF)
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF635BFF),
                                unfocusedBorderColor = Color(0xFFE5E7EB),
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White
                            ),
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    tint = Color(0xFF9CA3AF)
                                )
                            },
                            readOnly = true,
                            enabled = false
                        )
                    }
                    
                    if (showCountryPicker) {
                        androidx.compose.material3.AlertDialog(
                            onDismissRequest = { showCountryPicker = false },
                            title = { Text("Select Country") },
                            text = {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(300.dp)
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    countries.forEach { countryName ->
                                        TextButton(
                                            onClick = {
                                                onCountryChange(countryName)
                                                showCountryPicker = false
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = countryName,
                                                modifier = Modifier.fillMaxWidth(),
                                                textAlign = TextAlign.Start
                                            )
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { showCountryPicker = false }) {
                                    Text("Cancel")
                                }
                            }
                        )
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(32.dp))
        
        // Pay Button
        Button(
            onClick = onPayNow,
            enabled = !isProcessing && email.isNotBlank() && cardNumber.replace(" ", "").length >= 13 && expiryDate.length >= 5 && cvc.length >= 3 && cardholderName.isNotBlank() && country.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(48.dp),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF635BFF),
                disabledContainerColor = Color(0xFFE5E7EB)
            )
        ) {
            if (isProcessing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = Color.White
                )
            } else {
                Text(
                    text = "Pay $${String.format("%.2f", amount)}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (email.isNotBlank() && cardNumber.replace(" ", "").length >= 13 && expiryDate.length >= 5 && cvc.length >= 3 && cardholderName.isNotBlank() && country.isNotBlank()) Color.White else Color(0xFF9CA3AF)
                )
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Security Info
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = Color(0xFF10B981),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Your payment is secure and encrypted",
                fontSize = 12.sp,
                color = Color(0xFF6B7280)
            )
        }
    }
}

@Composable
private fun PaymentErrorState(
    error: String,
    onRetry: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Error,
            contentDescription = null,
            tint = Color(0xFFEF4444),
            modifier = Modifier.size(64.dp)
        )
        
        Text(
            text = "Payment Error",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1F2937)
        )
        
        Text(
            text = error,
            fontSize = 14.sp,
            color = Color(0xFF6B7280),
            textAlign = TextAlign.Center
        )
        
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.weight(1f)
            ) {
                Text("Go Back")
            }
            
            Button(
                onClick = onRetry,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF6366F1)
                )
            ) {
                Text("Retry")
            }
        }
    }
}

