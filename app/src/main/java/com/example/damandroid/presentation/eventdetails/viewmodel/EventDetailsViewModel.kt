package com.example.damandroid.presentation.eventdetails.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.damandroid.api.*
import com.example.damandroid.auth.UserSession
import com.example.damandroid.domain.repository.ChatRepository
import com.example.damandroid.domain.usecase.GetEventDetails
import com.example.damandroid.presentation.eventdetails.model.EventDetailsUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class EventDetailsViewModel(
    private val getEventDetails: GetEventDetails,
    private val chatRepository: ChatRepository,
    private val paymentApiService: PaymentApiService
) : ViewModel() {

    private val _uiState = MutableStateFlow(EventDetailsUiState(isLoading = true))
    val uiState: StateFlow<EventDetailsUiState> = _uiState
    
    private var _isParticipant = MutableStateFlow<Boolean?>(null)
    val isParticipant: StateFlow<Boolean?> = _isParticipant

    fun load(eventId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            runCatching { getEventDetails(eventId) }
                .onSuccess { details ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            event = details,
                            error = null
                        )
                    }
                    // Vérifier si l'utilisateur est déjà participant
                    checkIfParticipant(eventId)
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = throwable.message ?: "Unable to load event details"
                        )
                    }
                }
        }
    }
    
    /**
     * Vérifier si l'utilisateur actuel est déjà participant de l'activité
     */
    private fun checkIfParticipant(activityId: String) {
        viewModelScope.launch {
            try {
                val token = UserSession.token
                if (token == null) {
                    _isParticipant.value = false
                    return@launch
                }
                
                val response = paymentApiService.checkPayment(
                    bearerToken = "Bearer $token",
                    activityId = activityId
                )
                
                if (response.isSuccessful && response.body() != null) {
                    val checkResponse = response.body()!!
                    _isParticipant.value = checkResponse.isParticipant
                } else {
                    _isParticipant.value = false
                }
            } catch (e: Exception) {
                android.util.Log.e("EventDetailsViewModel", "Error checking participant status: ${e.message}")
                _isParticipant.value = false
            }
        }
    }
    
    /**
     * Créer un chat avec le coach/hôte de l'événement
     */
    fun createChatWithCoach(
        coachId: String,
        coachName: String,
        coachAvatar: String?,
        onSuccess: (String, String, String?, Boolean) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                // Créer le chat avec le coach
                val chatId = chatRepository.createChat(
                    CreateChatRequest(participantIds = listOf(coachId))
                )
                
                _uiState.update { it.copy(error = null) }
                onSuccess(chatId, coachName, coachAvatar, false) // false = chat 1-on-1, pas un groupe
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(
                        error = e.message ?: "Failed to create chat"
                    ) 
                }
                onError(e.message ?: "Failed to create chat")
            }
        }
    }
}

