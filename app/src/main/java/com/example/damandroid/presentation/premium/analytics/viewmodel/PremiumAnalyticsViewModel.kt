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
            android.util.Log.d("PremiumAnalyticsViewModel", "📊 Loading analytics data...")
            
            try {
                val response = RetrofitClient.subscriptionApiService.getAnalytics()
                android.util.Log.d("PremiumAnalyticsViewModel", "📡 Analytics response: code=${response.code()}, isSuccessful=${response.isSuccessful}")
                
                if (response.isSuccessful && response.body() != null) {
                    val analyticsData = response.body()!!
                    android.util.Log.d("PremiumAnalyticsViewModel", "✅ Analytics loaded successfully:")
                    android.util.Log.d("PremiumAnalyticsViewModel", "   - Total activities: ${analyticsData.totalActivitiesCreated}")
                    android.util.Log.d("PremiumAnalyticsViewModel", "   - This month: ${analyticsData.activitiesThisMonth}")
                    android.util.Log.d("PremiumAnalyticsViewModel", "   - Revenue: ${analyticsData.revenueGenerated}")
                    android.util.Log.d("PremiumAnalyticsViewModel", "   - Fill rate: ${analyticsData.fillRate}")
                    
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        analytics = analyticsData
                    )
                } else {
                    val errorBody = response.errorBody()?.string()
                    android.util.Log.e("PremiumAnalyticsViewModel", "❌ Error loading analytics: code=${response.code()}, message=${response.message()}, body=$errorBody")
                    
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Failed to load analytics: ${response.code()} - ${errorBody ?: response.message()}"
                    )
                }
            } catch (e: Exception) {
                android.util.Log.e("PremiumAnalyticsViewModel", "❌ Exception loading analytics", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "An error occurred: ${e.javaClass.simpleName}"
                )
            }
        }
    }

    fun retry() {
        loadAnalytics()
    }
}

