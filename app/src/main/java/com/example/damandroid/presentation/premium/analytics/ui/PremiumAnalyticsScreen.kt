package com.example.damandroid.presentation.premium.analytics.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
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
import com.example.damandroid.presentation.premium.analytics.viewmodel.PremiumAnalyticsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PremiumAnalyticsScreen(
    onBack: () -> Unit,
    viewModel: PremiumAnalyticsViewModel
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Premium Analytics", color = Color.White) },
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
                    android.util.Log.e("PremiumAnalyticsScreen", "❌ Error state: $errorMessage")
                    ErrorView(
                        error = errorMessage ?: "Unknown error",
                        onRetry = { viewModel.retry() },
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                uiState.analytics != null -> {
                    val analyticsData = uiState.analytics
                    if (analyticsData != null) {
                        android.util.Log.d("PremiumAnalyticsScreen", "✅ Displaying analytics data")
                        AnalyticsContent(
                            analytics = analyticsData,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        android.util.Log.w("PremiumAnalyticsScreen", "⚠️ Analytics data is null")
                        ErrorView(
                            error = "No analytics data available",
                            onRetry = { viewModel.retry() },
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
                else -> {
                    android.util.Log.w("PremiumAnalyticsScreen", "⚠️ No state: isLoading=${uiState.isLoading}, error=${uiState.error}, analytics=${uiState.analytics != null}")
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

