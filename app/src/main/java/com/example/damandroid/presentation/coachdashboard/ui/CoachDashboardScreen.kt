package com.example.damandroid.presentation.coachdashboard.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.platform.LocalContext
import com.example.damandroid.util.stringResource
import com.example.damandroid.util.BankAccountStore
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.*

@Composable
fun CoachDashboardRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val viewModel = remember { 
        com.example.damandroid.presentation.coachdashboard.viewmodel.CoachDashboardViewModel() 
    }
    val uiState by viewModel.uiState.collectAsState()
    
    CoachDashboardScreen(
        state = uiState,
        onBack = onBack,
        onRefresh = { year, month -> viewModel.refresh(year, month) },
        onWithdraw = { amount, bankAccount -> viewModel.requestWithdraw(amount, bankAccount) },
        onClearWithdrawMessage = { viewModel.clearWithdrawMessage() },
        modifier = modifier
    )
}

@Composable
fun CoachDashboardScreen(
    state: com.example.damandroid.presentation.coachdashboard.viewmodel.CoachDashboardUiState,
    onBack: () -> Unit,
    onRefresh: (year: Int?, month: Int?) -> Unit,
    onWithdraw: (Double, String?) -> Unit,
    onClearWithdrawMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(0) } // 0 = Income, 1 = Feedback
    var showWithdrawDialog by remember { mutableStateOf(false) }
    
    // Afficher le message de succès/erreur
    LaunchedEffect(state.withdrawMessage) {
        if (state.withdrawMessage != null) {
            // Le message sera affiché dans le dialog
        }
    }
    
    LaunchedEffect(state.error) {
        if (state.error != null && state.error.contains("withdraw", ignoreCase = true)) {
            // L'erreur sera affichée dans le dialog
        }
    }
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF3E5F5)) // Light purple background
    ) {
        // Header
        HeaderSection(
            onBack = onBack,
            modifier = Modifier.fillMaxWidth()
        )
        
        // Total Earnings Card - Afficher le solde disponible
        TotalEarningsCard(
            totalEarnings = String.format("%.2f", state.availableBalance),
            onWithdrawClick = { showWithdrawDialog = true },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        )
        
        // Tabs
        TabSection(
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        )
        
        // Content based on selected tab
        when (selectedTab) {
            0 -> IncomeTabContent(
                earningsByDate = state.earningsByDate,
                totalEarnings = state.availableBalance, // Utiliser le solde disponible pour l'affichage
                isLoading = state.isLoading,
                onRefresh = onRefresh,
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            )
            1 -> FeedbackTabContent(
                averageRating = state.averageRating,
                totalReviews = state.totalReviews,
                reviews = state.reviews,
                isLoading = state.isLoading,
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            )
        }
    }
    
    // Dialog de retrait
    if (showWithdrawDialog) {
        WithdrawDialog(
            totalEarnings = state.availableBalance, // Utiliser le solde disponible
            isWithdrawing = state.isWithdrawing,
            error = state.error,
            successMessage = state.withdrawMessage,
            onDismiss = { 
                showWithdrawDialog = false
                onClearWithdrawMessage()
            },
            onWithdraw = { amount, bankAccount ->
                onWithdraw(amount, bankAccount)
            }
        )
    }
}

@Composable
private fun HeaderSection(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = Color(0xFFF3E5F5) // Light purple background
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.Black
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = stringResource(com.example.damandroid.R.string.coach_dashboard),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.width(48.dp)) // Balance the back button
        }
    }
}

@Composable
private fun TotalEarningsCard(
    totalEarnings: String,
    onWithdrawClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF4CAF50) // Green color
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Dollar icon
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF66BB6A)), // Lighter green for icon background
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                
                // Center: Text
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(com.example.damandroid.R.string.total_earnings),
                        fontSize = 14.sp,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = totalEarnings,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                
                // Right: Arrow icon
                Icon(
                    imageVector = Icons.Default.ArrowForward,
                    contentDescription = stringResource(com.example.damandroid.R.string.view_details),
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            
            // Withdraw Button
            Button(
                onClick = onWithdrawClick,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF4CAF50)
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = stringResource(com.example.damandroid.R.string.withdraw),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun TabSection(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Income Tab
        TabButton(
            text = stringResource(com.example.damandroid.R.string.income),
            isSelected = selectedTab == 0,
            onClick = { onTabSelected(0) },
            modifier = Modifier.weight(1f)
        )
        
        // Feedback Tab
        TabButton(
            text = stringResource(com.example.damandroid.R.string.feedback),
            isSelected = selectedTab == 1,
            onClick = { onTabSelected(1) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun TabButton(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) Color.White else Color.Transparent,
        shadowElevation = if (isSelected) 2.dp else 0.dp
    ) {
        Text(
            text = text,
            fontSize = 15.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isSelected) Color(0xFF8B5CF6) else Color(0xFF9CA3AF), // Purple when selected, gray when not
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp)
        )
    }
}

@Composable
private fun IncomeTabContent(
    earningsByDate: Map<String, Double>,
    totalEarnings: Double,
    isLoading: Boolean,
    onRefresh: (year: Int?, month: Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var showDaysWithEarnings by remember { mutableStateOf(true) }
    
    // Convertir les earnings en format jour -> montant pour le calendrier
    val earningsData = remember(currentMonth, earningsByDate) {
        earningsByDate.filterKeys { dateStr ->
            try {
                val date = java.time.LocalDate.parse(dateStr)
                date.year == currentMonth.year && date.monthValue == currentMonth.monthValue
            } catch (e: Exception) {
                false
            }
        }.mapKeys { (dateStr, _) ->
            try {
                val date = java.time.LocalDate.parse(dateStr)
                date.dayOfMonth
            } catch (e: Exception) {
                0
            }
        }.filterKeys { it > 0 }
    }
    
    // Calculer le total pour le mois sélectionné
    val monthTotalEarnings = earningsData.values.sum()
    
    // Recharger les données quand le mois change
    LaunchedEffect(currentMonth) {
        onRefresh(currentMonth.year, currentMonth.monthValue)
    }
    
    if (isLoading && earningsByDate.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.CircularProgressIndicator()
        }
    } else {
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFFF3E5F5)), // Light purple background
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                // Calendar Card
                CalendarCard(
                    currentMonth = currentMonth,
                    earningsData = earningsData,
                    showDaysWithEarnings = showDaysWithEarnings,
                    onMonthChange = { 
                        currentMonth = it
                        onRefresh(it.year, it.monthValue)
                    },
                    onToggleShowEarnings = { showDaysWithEarnings = !showDaysWithEarnings },
                    totalEarnings = monthTotalEarnings,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun CalendarCard(
    currentMonth: YearMonth,
    earningsData: Map<Int, Double>,
    showDaysWithEarnings: Boolean,
    onMonthChange: (YearMonth) -> Unit,
    onToggleShowEarnings: () -> Unit,
    totalEarnings: Double,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Month Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    onMonthChange(currentMonth.minusMonths(1))
                }) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = stringResource(com.example.damandroid.R.string.previous_month),
                        tint = Color.Black
                    )
                }
                
                Text(
                    text = currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                
                IconButton(onClick = {
                    onMonthChange(currentMonth.plusMonths(1))
                }) {
                    Icon(
                        imageVector = Icons.Default.ArrowForward,
                        contentDescription = stringResource(com.example.damandroid.R.string.next_month),
                        tint = Color.Black
                    )
                }
            }
            
            // Days of week header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { day ->
                    Text(
                        text = day,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF6B7280),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )
                }
            }
            
            // Calendar Grid - Nouveau calendrier comme dans l'image
            val firstDayOfMonth = currentMonth.atDay(1)
            val firstDayOfWeek = firstDayOfMonth.dayOfWeek.value % 7 // 0 = Sunday
            val daysInMonth = currentMonth.lengthOfMonth()
            
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                var currentDay = 1
                while (currentDay <= daysInMonth) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        for (weekDay in 0..6) {
                            if (currentDay == 1 && weekDay < firstDayOfWeek) {
                                // Empty cell before first day
                                Spacer(modifier = Modifier.weight(1f))
                            } else if (currentDay <= daysInMonth) {
                                val dayNumber = currentDay
                                val earnings = earningsData[dayNumber]
                                val hasEarnings = earnings != null
                                
                                // Cellule du calendrier
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .padding(3.dp)
                                ) {
                                    // Background vert arrondi SEULEMENT si showDaysWithEarnings est vrai
                                    if (hasEarnings && showDaysWithEarnings) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color(0xFFC8E6C9)) // Light green exact match
                                        )
                                    }
                                    
                                    // Contenu : numéro du jour en haut, montant en bas (TOUJOURS afficher le montant si hasEarnings)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(vertical = 0.0000001.dp, horizontal = 0.0000001.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = if (hasEarnings) Arrangement.SpaceBetween else Arrangement.Center
                                    ) {
                                        // Numéro du jour
                                        Text(
                                            text = dayNumber.toString(),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.Black,
                                            modifier = Modifier.padding(top = 1.dp)
                                        )
                                        
                                        // Montant - TOUJOURS afficher si hasEarnings (peu importe la checkbox)
                                        if (hasEarnings && earnings != null) {
                                            Text(
                                                text = "$${earnings.toInt()}",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (showDaysWithEarnings) Color(0xFF2E7D32) else Color(0xFF6B7280), // Dark green si surligné, gris sinon
                                                modifier = Modifier.padding(bottom = 1.dp)
                                            )
                                        }
                                    }
                                }
                                currentDay++
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Checkbox(
                        checked = showDaysWithEarnings,
                        onCheckedChange = { onToggleShowEarnings() },
                        colors = CheckboxDefaults.colors(
                            checkedColor = Color(0xFF4CAF50), // Green (exact match)
                            uncheckedColor = Color(0xFF9E9E9E)
                        )
                    )
                    Text(
                        text = stringResource(com.example.damandroid.R.string.days_with_earnings),
                        fontSize = 13.sp,
                        color = Color.Black,
                        fontWeight = FontWeight.Medium
                    )
                }
                
                Text(
                    text = stringResource(com.example.damandroid.R.string.total_earnings_format, totalEarnings.toInt()),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            }
        }
    }
}

@Composable
private fun FeedbackTabContent(
    averageRating: Double,
    totalReviews: Int,
    reviews: List<com.example.damandroid.presentation.coachdashboard.viewmodel.CoachReviewItem>,
    isLoading: Boolean,
    modifier: Modifier = Modifier
) {
    if (isLoading && reviews.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.CircularProgressIndicator()
        }
    } else {
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFFF3E5F5)), // Light purple background
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                // Average Rating Card
                AverageRatingCard(
                    rating = averageRating,
                    eventsCount = totalReviews,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            
            // Feedback Items
            if (reviews.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(com.example.damandroid.R.string.no_reviews_yet),
                            fontSize = 16.sp,
                            color = Color(0xFF6B7280)
                        )
                    }
                }
            } else {
                items(reviews.size) { index ->
                    FeedbackItemCard(
                        review = reviews[index],
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun AverageRatingCard(
    rating: Double,
    eventsCount: Int,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFFFF8E1) // Light yellow (exact match from image)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Stars
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeat(4) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = Color(0xFFFFB300), // Yellow (exact match)
                        modifier = Modifier.size(28.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = Color(0xFFFFB300).copy(alpha = 0.3f), // Outlined
                    modifier = Modifier.size(28.dp)
                )
            }
            
            // Rating
            Text(
                text = rating.toString(),
                fontSize = 42.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
            
            // Subtitle
            Text(
                text = stringResource(com.example.damandroid.R.string.average_rating_from_events, eventsCount),
                fontSize = 13.sp,
                color = Color(0xFF6B7280),
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun FeedbackItemCard(
    review: com.example.damandroid.presentation.coachdashboard.viewmodel.CoachReviewItem,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Avatar
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF9E9E9E)), // Gray (exact match)
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = review.reviewerInitial,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            
            // Content
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = review.reviewerName,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                Text(
                    text = review.sessionName,
                    fontSize = 11.sp,
                    color = Color(0xFF6B7280),
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (review.comment.isNotEmpty()) {
                    Text(
                        text = review.comment,
                        fontSize = 13.sp,
                        color = Color.Black,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = review.date,
                        fontSize = 11.sp,
                        color = Color(0xFF6B7280),
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = Color(0xFFFFB300), // Yellow (exact match)
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = review.rating.toString(),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WithdrawDialog(
    totalEarnings: Double,
    isWithdrawing: Boolean,
    error: String?,
    successMessage: String?,
    onDismiss: () -> Unit,
    onWithdraw: (Double, String?) -> Unit
) {
    val context = LocalContext.current
    val bankAccountStore = remember { BankAccountStore(context) }
    
    var amountText by remember { mutableStateOf("") }
    var bankAccountText by remember { mutableStateOf(bankAccountStore.getBankAccount() ?: "") }
    var showBankAccountField by remember { mutableStateOf(bankAccountText.isEmpty()) }
    
    val isValidAmount = remember(amountText, totalEarnings) {
        val amount = amountText.toDoubleOrNull() ?: 0.0
        amount > 0 && amount <= totalEarnings
    }
    
    val isValidBankAccount = remember(bankAccountText) {
        bankAccountText.isNotBlank() && bankAccountText.length >= 10
    }
    
    // Animation pour le dialog
    val alpha by animateFloatAsState(
        targetValue = if (isWithdrawing) 0.6f else 1f,
        label = "dialog_alpha"
    )
    
    Dialog(
        onDismissRequest = {
            if (!isWithdrawing) {
                onDismiss()
            }
        }
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .graphicsLayer(alpha = alpha),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            ),
            elevation = CardDefaults.cardElevation(
                defaultElevation = 8.dp
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                // Header avec icône
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF4CAF50),
                                        Color(0xFF66BB6A)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(com.example.damandroid.R.string.withdraw_funds),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1A1A2E)
                        )
                        Text(
                            text = stringResource(com.example.damandroid.R.string.available_balance, totalEarnings),
                            fontSize = 15.sp,
                            color = Color(0xFF6B7280),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                
                Divider(
                    color = Color(0xFFE5E7EB),
                    thickness = 1.dp
                )
                
                // Balance Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF0FDF4),
                    border = BorderStroke(1.dp, Color(0xFFD1FAE5))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Available Balance",
                                fontSize = 13.sp,
                                color = Color(0xFF6B7280),
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$${String.format("%.2f", totalEarnings)}",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF059669)
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.AttachMoney,
                            contentDescription = null,
                            tint = Color(0xFF059669),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                
                // Amount Input avec préfixe $
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(com.example.damandroid.R.string.withdraw_amount),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF1A1A2E)
                    )
                    
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { 
                            // Ne permettre que les nombres et un point décimal
                            if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d*$"))) {
                                amountText = it
                            }
                        },
                        placeholder = { 
                            Text(
                                text = "0.00",
                                color = Color(0xFF9CA3AF)
                            )
                        },
                        leadingIcon = {
                            Text(
                                text = "$",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF6B7280),
                                modifier = Modifier.padding(start = 16.dp)
                            )
                        },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = KeyboardType.Decimal
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        enabled = !isWithdrawing,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF4CAF50),
                            unfocusedBorderColor = Color(0xFFE5E7EB),
                            focusedTextColor = Color(0xFF1A1A2E),
                            unfocusedTextColor = Color(0xFF1A1A2E)
                        ),
                        textStyle = androidx.compose.ui.text.TextStyle(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
                
                // Bank Account Section
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(com.example.damandroid.R.string.bank_account),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF1A1A2E)
                        )
                        
                        // Bouton pour modifier le compte bancaire
                        if (!showBankAccountField && bankAccountText.isNotEmpty()) {
                            TextButton(
                                onClick = { showBankAccountField = true },
                                modifier = Modifier.padding(0.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = stringResource(com.example.damandroid.R.string.edit),
                                    tint = Color(0xFF4CAF50),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(com.example.damandroid.R.string.edit),
                                    fontSize = 13.sp,
                                    color = Color(0xFF4CAF50),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                    
                    if (showBankAccountField) {
                        OutlinedTextField(
                            value = bankAccountText,
                            onValueChange = { bankAccountText = it },
                            placeholder = { 
                                Text(
                                    text = stringResource(com.example.damandroid.R.string.enter_bank_account),
                                    color = Color(0xFF9CA3AF)
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.AccountBalance,
                                    contentDescription = null,
                                    tint = Color(0xFF6B7280),
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            enabled = !isWithdrawing,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF4CAF50),
                                unfocusedBorderColor = Color(0xFFE5E7EB),
                                focusedTextColor = Color(0xFF1A1A2E),
                                unfocusedTextColor = Color(0xFF1A1A2E)
                            ),
                            textStyle = androidx.compose.ui.text.TextStyle(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            supportingText = {
                                if (bankAccountText.isNotEmpty() && !isValidBankAccount) {
                                    Text(
                                        text = stringResource(com.example.damandroid.R.string.bank_account_min_length),
                                        color = Color(0xFFDC2626),
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        )
                    } else if (bankAccountText.isNotEmpty()) {
                        // Afficher le compte bancaire sauvegardé
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF9FAFB),
                            border = BorderStroke(1.dp, Color(0xFFE5E7EB))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalance,
                                    contentDescription = null,
                                    tint = Color(0xFF4CAF50),
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = bankAccountText,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF1A1A2E),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        // Aucun compte bancaire sauvegardé
                        Surface(
                            onClick = { showBankAccountField = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF0FDF4),
                            border = BorderStroke(1.dp, Color(0xFFD1FAE5))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalance,
                                    contentDescription = null,
                                    tint = Color(0xFF4CAF50),
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = stringResource(com.example.damandroid.R.string.add_bank_account),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF4CAF50),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
                
                // Withdraw All Button - Design amélioré
                Surface(
                    onClick = { 
                        if (!isWithdrawing) {
                            amountText = String.format("%.2f", totalEarnings)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, Color(0xFF4CAF50))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(com.example.damandroid.R.string.withdraw_all),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF4CAF50)
                        )
                    }
                }
                
                // Error Message - Design amélioré
                if (error != null && error.contains("withdraw", ignoreCase = true)) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFEF2F2),
                        border = BorderStroke(1.dp, Color(0xFFFEE2E2))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Error,
                                contentDescription = null,
                                tint = Color(0xFFDC2626),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = error,
                                color = Color(0xFFDC2626),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                
                // Success Message - Design amélioré
                if (successMessage != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF0FDF4),
                        border = BorderStroke(1.dp, Color(0xFFD1FAE5))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF059669),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = successMessage,
                                color = Color(0xFF059669),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(4.dp))
                
                // Buttons - Design amélioré
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        enabled = !isWithdrawing,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color(0xFF6B7280)
                        ),
                        border = BorderStroke(1.5.dp, Color(0xFFE5E7EB))
                    ) {
                        Text(
                            text = stringResource(com.example.damandroid.R.string.cancel),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    
                    Button(
                        onClick = {
                            val amount = amountText.toDoubleOrNull() ?: 0.0
                            if (amount > 0 && amount <= totalEarnings) {
                                // Sauvegarder le compte bancaire si fourni et valide
                                if (bankAccountText.isNotBlank() && isValidBankAccount) {
                                    bankAccountStore.saveBankAccount(bankAccountText)
                                    showBankAccountField = false
                                }
                                onWithdraw(amount, if (bankAccountText.isNotBlank() && isValidBankAccount) bankAccountText else null)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        enabled = !isWithdrawing && isValidAmount && (bankAccountText.isEmpty() || isValidBankAccount),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isValidAmount) Color(0xFF4CAF50) else Color(0xFFD1D5DB),
                            contentColor = Color.White,
                            disabledContainerColor = Color(0xFFE5E7EB),
                            disabledContentColor = Color(0xFF9CA3AF)
                        ),
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = if (isValidAmount) 4.dp else 0.dp,
                            pressedElevation = if (isValidAmount) 2.dp else 0.dp
                        )
                    ) {
                        if (isWithdrawing) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.5.dp
                                )
                                Text(
                                    text = "Processing...",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else {
                            Text(
                                text = stringResource(com.example.damandroid.R.string.withdraw),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
    
    // Fermer automatiquement après succès
    LaunchedEffect(successMessage) {
        if (successMessage != null) {
            kotlinx.coroutines.delay(2500)
            onDismiss()
        }
    }
}

