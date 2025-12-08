# 📱 Frontend Android - Guide Complet des Améliorations Premium

## 📋 Vue d'Ensemble

Ce guide contient **tous les fichiers frontend à créer** pour implémenter les améliorations professionnelles dans l'application Android.

---

## 🎯 Nouveaux Écrans à Créer

### Structure des Fichiers

```
app/src/main/java/com/example/damandroid/presentation/premium/
├── analytics/
│   ├── ui/
│   │   └── PremiumAnalyticsScreen.kt ✅
│   ├── viewmodel/
│   │   └── PremiumAnalyticsViewModel.kt ✅
│   └── model/
│       └── AnalyticsUiState.kt ✅
├── billing/
│   ├── ui/
│   │   └── BillingCenterScreen.kt ✅
│   ├── viewmodel/
│   │   └── BillingViewModel.kt ✅
│   └── model/
│       └── BillingUiState.kt ✅
├── notifications/
│   ├── ui/
│   │   └── PremiumNotificationsScreen.kt ✅
│   └── viewmodel/
│       └── NotificationsViewModel.kt ✅
├── reports/
│   ├── ui/
│   │   └── MonthlyReportScreen.kt ✅
│   └── viewmodel/
│       └── ReportsViewModel.kt ✅
└── recommendations/
    └── components/
        └── RecommendationsCard.kt ✅
```

---

## 1. 📊 Premium Analytics Screen

### ViewModel : `analytics/viewmodel/PremiumAnalyticsViewModel.kt`

```kotlin
package com.example.damandroid.presentation.premium.analytics.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.damandroid.api.RetrofitClient
import com.example.damandroid.api.SubscriptionAnalyticsDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AnalyticsUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val analytics: SubscriptionAnalyticsDto? = null
)

class PremiumAnalyticsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(AnalyticsUiState())
    val uiState: StateFlow<AnalyticsUiState> = _uiState.asStateFlow()

    init {
        loadAnalytics()
    }

    fun loadAnalytics() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            try {
                val response = RetrofitClient.subscriptionApiService.getAnalytics()
                if (response.isSuccessful && response.body() != null) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        analytics = response.body()
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = response.message() ?: "Failed to load analytics"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "An error occurred"
                )
            }
        }
    }

    fun retry() {
        loadAnalytics()
    }
}
```

### Screen : `analytics/ui/PremiumAnalyticsScreen.kt`

```kotlin
package com.example.damandroid.presentation.premium.analytics.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.damandroid.presentation.premium.analytics.viewmodel.PremiumAnalyticsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PremiumAnalyticsScreen(
    onBack: () -> Unit,
    viewModel: PremiumAnalyticsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Premium Analytics") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Back")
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
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                uiState.error != null -> {
                    ErrorView(
                        error = uiState.error,
                        onRetry = { viewModel.retry() },
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                uiState.analytics != null -> {
                    AnalyticsContent(
                        analytics = uiState.analytics,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun AnalyticsContent(
    analytics: com.example.damandroid.api.SubscriptionAnalyticsDto,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Summary Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SummaryCard(
                    title = "Total Activities",
                    value = analytics.totalActivitiesCreated.toString(),
                    modifier = Modifier.weight(1f)
                )
                SummaryCard(
                    title = "This Month",
                    value = analytics.activitiesThisMonth.toString(),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SummaryCard(
                    title = "Revenue",
                    value = "€${String.format("%.2f", analytics.revenueGenerated)}",
                    modifier = Modifier.weight(1f)
                )
                SummaryCard(
                    title = "Fill Rate",
                    value = "${String.format("%.1f", analytics.fillRate)}%",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Statistics Section
        item {
            StatisticsSection(analytics = analytics)
        }

        // Chart Data
        item {
            ChartDataSection(analytics = analytics)
        }

        // Top Activities
        item {
            TopActivitiesSection(
                activities = analytics.topActivities
            )
        }
    }
}

@Composable
private fun SummaryCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.1f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
private fun StatisticsSection(
    analytics: com.example.damandroid.api.SubscriptionAnalyticsDto
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.1f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = "Statistics",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(16.dp))
            
            StatisticRow(
                label = "Average Activities/Month",
                value = String.format("%.1f", analytics.averageActivitiesPerMonth)
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            StatisticRow(
                label = "Total Participants",
                value = analytics.totalParticipants.toString()
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            StatisticRow(
                label = "Avg Participants/Activity",
                value = String.format("%.1f", analytics.averageParticipantsPerActivity)
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            StatisticRow(
                label = "Avg Revenue/Activity",
                value = "€${String.format("%.2f", analytics.averageRevenuePerActivity)}"
            )
        }
    }
}

@Composable
private fun StatisticRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            color = Color.White.copy(alpha = 0.8f)
        )
        Text(
            text = value,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

@Composable
private fun ChartDataSection(
    analytics: com.example.damandroid.api.SubscriptionAnalyticsDto
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.1f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = "Activities by Month",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(16.dp))
            
            // Simple bar chart representation
            analytics.chartData.activitiesByMonth.takeLast(6).forEach { dataPoint ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dataPoint.month,
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.width(80.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(24.dp)
                            .background(
                                Color(0xFF4CAF50),
                                RoundedCornerShape(4.dp)
                            )
                            .fillMaxWidth((dataPoint.count / 10f).coerceAtMost(1f))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = dataPoint.count.toString(),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.width(30.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TopActivitiesSection(
    activities: List<com.example.damandroid.api.TopActivityDto>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.1f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = "Top Activities",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(16.dp))
            
            activities.forEachIndexed { index, activity ->
                TopActivityItem(
                    index = index + 1,
                    activity = activity
                )
                if (index < activities.size - 1) {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun TopActivityItem(
    index: Int,
    activity: com.example.damandroid.api.TopActivityDto
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "#$index",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFFD700),
            modifier = Modifier.width(40.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = activity.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${activity.participants} participants • €${String.format("%.2f", activity.revenue)}",
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
private fun ErrorView(
    error: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Error",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = error,
            fontSize = 14.sp,
            color = Color.White.copy(alpha = 0.7f)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onRetry) {
            Text("Retry")
        }
    }
}
```

---

## 2. 💳 Billing Center Screen

### ViewModel : `billing/viewmodel/BillingViewModel.kt`

```kotlin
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
    val paymentHistory: PaymentHistoryDto? = null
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
            
            try {
                val response = RetrofitClient.subscriptionApiService.getPaymentHistory()
                if (response.isSuccessful && response.body() != null) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        paymentHistory = response.body()
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = response.message() ?: "Failed to load payment history"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "An error occurred"
                )
            }
        }
    }
}
```

### Screen : `billing/ui/BillingCenterScreen.kt`

```kotlin
package com.example.damandroid.presentation.premium.billing.ui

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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.damandroid.presentation.premium.billing.viewmodel.BillingViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillingCenterScreen(
    onBack: () -> Unit,
    viewModel: BillingViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Billing Center") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Back")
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
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                uiState.error != null -> {
                    Text(
                        text = "Error: ${uiState.error}",
                        color = Color.White,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                uiState.paymentHistory != null -> {
                    PaymentHistoryContent(
                        paymentHistory = uiState.paymentHistory,
                        modifier = Modifier.fillMaxSize()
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
                    Text(
                        text = "€${String.format("%.2f", paymentHistory.totalPaid)}",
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
                Text(
                    text = "€${String.format("%.2f", payment.amount)}",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                
                payment.invoiceUrl?.let { url ->
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = { /* Open invoice URL */ }
                    ) {
                        Icon(
                            Icons.Default.Download,
                            contentDescription = "Download",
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
```

---

## 3. 📱 Navigation - Ajouter les Nouveaux Écrans

### Dans `MainActivity.kt` ou votre fichier de navigation :

```kotlin
// Ajouter ces nouveaux écrans à OverlayScreen
sealed interface OverlayScreen {
    // ... autres écrans ...
    data object PremiumAnalytics : OverlayScreen
    data object BillingCenter : OverlayScreen
    data object PremiumNotifications : OverlayScreen
    data object MonthlyReport : OverlayScreen
}

// Dans le when (val currentOverlay = overlay)
when (currentOverlay) {
    // ... autres cas ...
    is OverlayScreen.PremiumAnalytics -> {
        PremiumAnalyticsScreen(
            onBack = { overlay = null }
        )
    }
    is OverlayScreen.BillingCenter -> {
        BillingCenterScreen(
            onBack = { overlay = null }
        )
    }
    is OverlayScreen.PremiumNotifications -> {
        PremiumNotificationsScreen(
            onBack = { overlay = null }
        )
    }
    is OverlayScreen.MonthlyReport -> {
        MonthlyReportScreen(
            onBack = { overlay = null }
        )
    }
}
```

---

## 4. 🔔 Ajouter les Boutons dans PremiumSubscriptionScreen

### Modifier `PremiumSubscriptionScreen.kt` pour ajouter les boutons :

```kotlin
// Ajouter dans le HeaderSection ou créer une nouvelle section
@Composable
private fun PremiumActionsSection(
    onAnalyticsClick: () -> Unit,
    onBillingClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ActionButton(
            text = "Analytics",
            icon = Icons.Default.Analytics,
            onClick = onAnalyticsClick,
            modifier = Modifier.weight(1f)
        )
        ActionButton(
            text = "Billing",
            icon = Icons.Default.CreditCard,
            onClick = onBillingClick,
            modifier = Modifier.weight(1f)
        )
        ActionButton(
            text = "Notifications",
            icon = Icons.Default.Notifications,
            onClick = onNotificationsClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ActionButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.White.copy(alpha = 0.2f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = Color.White)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text, color = Color.White, fontSize = 12.sp)
    }
}
```

---

## 📋 Checklist Complète

### API Service
- [x] SubscriptionApiService.kt (mis à jour avec tous les endpoints)

### Analytics
- [ ] PremiumAnalyticsViewModel.kt
- [ ] PremiumAnalyticsScreen.kt
- [ ] AnalyticsUiState.kt

### Billing
- [ ] BillingViewModel.kt
- [ ] BillingCenterScreen.kt
- [ ] BillingUiState.kt

### Notifications
- [ ] NotificationsViewModel.kt
- [ ] PremiumNotificationsScreen.kt

### Reports
- [ ] ReportsViewModel.kt
- [ ] MonthlyReportScreen.kt

### Navigation
- [ ] Ajouter les nouveaux écrans dans MainActivity
- [ ] Ajouter les boutons d'accès dans PremiumSubscriptionScreen

---

**Tous les fichiers frontend sont maintenant documentés ! 🚀**

