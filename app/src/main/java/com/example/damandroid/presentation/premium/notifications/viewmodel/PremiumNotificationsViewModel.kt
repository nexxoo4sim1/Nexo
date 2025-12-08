package com.example.damandroid.presentation.premium.notifications.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.damandroid.api.RetrofitClient
import com.example.damandroid.api.SubscriptionNotificationDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PremiumNotificationsUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val notifications: List<SubscriptionNotificationDto> = emptyList(),
    val unreadCount: Int = 0
)

class PremiumNotificationsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(PremiumNotificationsUiState())
    val uiState: StateFlow<PremiumNotificationsUiState> = _uiState.asStateFlow()

    init {
        loadNotifications()
    }

    fun loadNotifications() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            android.util.Log.d("PremiumNotificationsViewModel", "🔔 Loading premium notifications...")
            
            try {
                val response = RetrofitClient.subscriptionApiService.getNotifications(limit = 50)
                android.util.Log.d("PremiumNotificationsViewModel", "📡 Notifications response: code=${response.code()}, isSuccessful=${response.isSuccessful}")
                
                if (response.isSuccessful && response.body() != null) {
                    val notifications = response.body()!!
                    val unreadCount = notifications.count { !it.isRead }
                    
                    android.util.Log.d("PremiumNotificationsViewModel", "✅ Notifications loaded successfully:")
                    android.util.Log.d("PremiumNotificationsViewModel", "   - Total notifications: ${notifications.size}")
                    android.util.Log.d("PremiumNotificationsViewModel", "   - Unread count: $unreadCount")
                    
                    notifications.forEachIndexed { index, notification ->
                        android.util.Log.d("PremiumNotificationsViewModel", "   - Notification $index: ${notification.title}, isRead=${notification.isRead}")
                    }
                    
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        notifications = notifications,
                        unreadCount = unreadCount,
                        error = null
                    )
                } else {
                    val errorBody = response.errorBody()?.string()
                    android.util.Log.e("PremiumNotificationsViewModel", "❌ Error loading notifications: code=${response.code()}, message=${response.message()}, body=$errorBody")
                    
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Failed to load notifications: ${response.code()} - ${errorBody ?: response.message()}"
                    )
                }
            } catch (e: Exception) {
                android.util.Log.e("PremiumNotificationsViewModel", "❌ Exception loading notifications", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "An error occurred: ${e.javaClass.simpleName}"
                )
            }
        }
    }

    fun markAsRead(notificationId: String) {
        viewModelScope.launch {
            try {
                android.util.Log.d("PremiumNotificationsViewModel", "📝 Marking notification as read: $notificationId")
                val response = RetrofitClient.subscriptionApiService.markNotificationAsRead(notificationId)
                
                if (response.isSuccessful) {
                    android.util.Log.d("PremiumNotificationsViewModel", "✅ Notification marked as read")
                    // Recharger les notifications pour mettre à jour l'état
                    loadNotifications()
                } else {
                    android.util.Log.e("PremiumNotificationsViewModel", "❌ Error marking notification as read: ${response.code()}")
                }
            } catch (e: Exception) {
                android.util.Log.e("PremiumNotificationsViewModel", "❌ Exception marking notification as read", e)
            }
        }
    }

    fun retry() {
        loadNotifications()
    }
}

