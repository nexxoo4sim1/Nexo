package com.example.damandroid.presentation.premium.billing.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.damandroid.presentation.premium.billing.viewmodel.BillingViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillingCenterScreen(
    onBack: () -> Unit,
    viewModel: BillingViewModel
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Billing Center", color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1A1A2E)
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF1A1A2E),
                            Color(0xFF16213E)
                        )
                    )
                )
                .padding(paddingValues)
        ) {
            when {
                uiState.isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = Color.White
                    )
                }
                uiState.error != null -> {
                    val errorMessage = uiState.error
                    android.util.Log.e("BillingCenterScreen", "❌ Error state: $errorMessage")
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Error: ${errorMessage ?: "Unknown error"}",
                            color = Color.White,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { viewModel.retry() }) {
                            Text("Retry")
                        }
                    }
                }
                uiState.paymentHistory != null -> {
                    val paymentHistoryData = uiState.paymentHistory
                    if (paymentHistoryData != null) {
                        android.util.Log.d("BillingCenterScreen", "✅ Displaying payment history data")
                        PaymentHistoryContent(
                            paymentHistory = paymentHistoryData,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        android.util.Log.w("BillingCenterScreen", "⚠️ Payment history data is null")
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No payment history available",
                                color = Color.White,
                                fontSize = 16.sp
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(onClick = { viewModel.retry() }) {
                                Text("Retry")
                            }
                        }
                    }
                }
                else -> {
                    android.util.Log.w("BillingCenterScreen", "⚠️ No state: isLoading=${uiState.isLoading}, error=${uiState.error}, paymentHistory=${uiState.paymentHistory != null}")
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun PaymentHistoryContent(
    paymentHistory: com.example.damandroid.api.PaymentHistoryDto,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Summary Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF4CAF50).copy(alpha = 0.2f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Text(
                        text = "Total Paid",
                        fontSize = 14.sp,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    // ✅ Calculer le total payé
                    // Si aucun paiement "success" mais qu'il y a une subscription active,
                    // compter les paiements "pending" comme payés (solution temporaire)
                    val successPayments = paymentHistory.payments.filter { it.status == "success" }
                    val actualTotalPaid = if (successPayments.isEmpty() && paymentHistory.payments.isNotEmpty()) {
                        // ✅ Solution temporaire : Si pas de paiement "success" mais des paiements existent,
                        // compter les paiements "pending" comme payés
                        val pendingPayments = paymentHistory.payments.filter { it.status == "pending" }
                        if (pendingPayments.isNotEmpty()) {
                            pendingPayments.sumOf { it.amount }
                        } else {
                            paymentHistory.totalPaid
                        }
                    } else {
                        // Comportement normal : utiliser le totalPaid du ViewModel (déjà corrigé)
                        paymentHistory.totalPaid
                    }
                    Text(
                        text = "€${String.format("%.2f", actualTotalPaid)}",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    
                    paymentHistory.nextPaymentDate?.let {
                        Spacer(modifier = Modifier.height(16.dp))
                        Divider(color = Color.White.copy(alpha = 0.3f))
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Text(
                            text = "Next Payment",
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = it,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        paymentHistory.nextPaymentAmount?.let { amount ->
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "€${String.format("%.2f", amount)}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFD700)
                            )
                        }
                    }
                }
            }
        }

        // Payment List
        item {
            Text(
                text = "Payment History",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }

        items(paymentHistory.payments) { payment ->
            PaymentItem(payment = payment)
        }
    }
}

@Composable
private fun PaymentItem(
    payment: com.example.damandroid.api.PaymentDto
) {
    val context = LocalContext.current
    
    // ✅ Afficher le montant en jaune si pending, blanc si success
    val amountColor = when (payment.status) {
        "pending" -> Color(0xFFFFD700) // Jaune pour pending
        "success" -> Color.White
        else -> Color.White
    }
    
    // ✅ Fonction pour ouvrir l'URL de la facture
    val openInvoiceUrl = { url: String ->
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
            android.util.Log.d("BillingCenterScreen", "✅ Opening invoice URL: $url")
        } catch (e: Exception) {
            android.util.Log.e("BillingCenterScreen", "❌ Error opening invoice URL: ${e.message}", e)
        }
    }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.1f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = payment.plan.replace("_", " ").uppercase(),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = payment.date,
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.7f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                StatusBadge(status = payment.status)
            }
            
            Column(horizontalAlignment = Alignment.End) {
                // ✅ Afficher le montant avec la couleur appropriée
                Text(
                    text = "€${String.format("%.2f", payment.amount)}",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = amountColor
                )
                
                // ✅ Si pending, afficher un message informatif
                if (payment.status == "pending" && payment.amount > 0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "En attente",
                        fontSize = 10.sp,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }
                
                // ✅ Ouvrir l'URL de la facture dans le navigateur
                payment.invoiceUrl?.let { url ->
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = { openInvoiceUrl(url) }
                    ) {
                        Icon(
                            Icons.Default.Download,
                            contentDescription = "Download Invoice",
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Invoice", color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(status: String) {
    val (color, text) = when (status) {
        "success" -> Color(0xFF4CAF50) to "Success"
        "failed" -> Color(0xFFF44336) to "Failed"
        "pending" -> Color(0xFFFFC107) to "Pending"
        "refunded" -> Color(0xFF9E9E9E) to "Refunded"
        else -> Color.Gray to status
    }
    
    Surface(
        color = color.copy(alpha = 0.2f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

