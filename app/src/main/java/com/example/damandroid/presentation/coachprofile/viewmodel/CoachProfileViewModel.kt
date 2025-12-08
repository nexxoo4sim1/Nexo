package com.example.damandroid.presentation.coachprofile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.damandroid.api.CreateChatRequest
import com.example.damandroid.api.RetrofitClient
import com.example.damandroid.auth.UserSession
import com.example.damandroid.domain.repository.ChatRepository
import com.example.damandroid.domain.usecase.GetCoachProfile
import com.example.damandroid.presentation.coachprofile.model.CoachProfileUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CoachProfileViewModel(
    private val getCoachProfile: GetCoachProfile,
    private val chatRepository: ChatRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CoachProfileUiState(isLoading = true))
    val uiState: StateFlow<CoachProfileUiState> = _uiState
    
    private val userApiService = RetrofitClient.userApiService

    fun load(coachId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            
            // Vérifier si c'est le profil de l'utilisateur connecté
            val currentUserId = com.example.damandroid.auth.UserSession.user?.id
            val isOwnProfile = currentUserId != null && currentUserId == coachId
            
            runCatching { getCoachProfile(coachId) }
                .onSuccess { profile ->
                    // Vérifier si l'utilisateur suit déjà ce coach (seulement si ce n'est pas son propre profil)
                    val isFollowing = if (!isOwnProfile) {
                        checkIfFollowing(coachId)
                    } else {
                        false
                    }
                    
                    _uiState.update { 
                        it.copy(
                            isLoading = false, 
                            profile = profile,
                            isFollowing = isFollowing,
                            isOwnProfile = isOwnProfile
                        ) 
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = throwable.message ?: "Unable to load coach profile"
                        )
                    }
                }
        }
    }
    
    private suspend fun checkIfFollowing(coachId: String): Boolean {
        return try {
            val token = UserSession.token
            if (token == null) return false
            
            val response = userApiService.isFollowing(
                bearerToken = "Bearer $token",
                userId = coachId
            )
            
            if (response.isSuccessful && response.body() != null) {
                response.body()!!.isFollowing
            } else {
                false
            }
        } catch (e: Exception) {
            android.util.Log.w("CoachProfileViewModel", "Failed to check follow status: ${e.message}")
            false
        }
    }
    
    fun toggleFollow(coachId: String) {
        viewModelScope.launch {
            val currentState = _uiState.value
            
            // Vérifier si c'est le profil de l'utilisateur connecté
            val currentUserId = UserSession.user?.id
            if (currentUserId == coachId) {
                _uiState.update { 
                    it.copy(error = "Cannot follow yourself") 
                }
                return@launch
            }
            
            val isCurrentlyFollowing = currentState.isFollowing
            
            _uiState.update { it.copy(isUpdatingFollow = true, error = null) }
            
            try {
                val token = UserSession.token
                if (token == null) {
                    _uiState.update { it.copy(isUpdatingFollow = false, error = "User not authenticated") }
                    return@launch
                }
                
                val response = if (isCurrentlyFollowing) {
                    userApiService.unfollowUser(
                        bearerToken = "Bearer $token",
                        userId = coachId
                    )
                } else {
                    userApiService.followUser(
                        bearerToken = "Bearer $token",
                        userId = coachId
                    )
                }
                
                if (response.isSuccessful) {
                    // Mettre à jour le statut de follow
                    val newFollowingStatus = !isCurrentlyFollowing
                    _uiState.update { 
                        it.copy(
                            isFollowing = newFollowingStatus,
                            isUpdatingFollow = false,
                            // Mettre à jour le nombre de followers
                            profile = currentState.profile?.copy(
                                followersCount = if (newFollowingStatus) {
                                    currentState.profile.followersCount + 1
                                } else {
                                    maxOf(0, currentState.profile.followersCount - 1)
                                }
                            )
                        ) 
                    }
                } else {
                    // Extraire le message d'erreur depuis la réponse
                    val errorBody = response.errorBody()?.string()
                    val errorMessage = try {
                        // Essayer de parser le JSON d'erreur
                        val errorJson = org.json.JSONObject(errorBody ?: "{}")
                        errorJson.getString("message") ?: "Failed to ${if (isCurrentlyFollowing) "unfollow" else "follow"} user"
                    } catch (e: Exception) {
                        "Failed to ${if (isCurrentlyFollowing) "unfollow" else "follow"} user"
                    }
                    
                    _uiState.update { 
                        it.copy(
                            isUpdatingFollow = false, 
                            error = errorMessage
                        ) 
                    }
                }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(
                        isUpdatingFollow = false, 
                        error = e.message ?: "An error occurred"
                    ) 
                }
            }
        }
    }
    
    /**
     * Créer un chat avec le coach et retourner l'ID du chat
     */
    fun createChatWithCoach(coachId: String, onSuccess: (String, String, String?) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingFollow = true, error = null) }
            
            try {
                // Créer le chat avec le coach
                val chatId = chatRepository.createChat(
                    CreateChatRequest(participantIds = listOf(coachId))
                )
                
                // Récupérer les informations du coach pour le nom et l'avatar
                val coachName = _uiState.value.profile?.name ?: "Coach"
                val coachAvatar = _uiState.value.profile?.avatarUrl
                
                _uiState.update { it.copy(isUpdatingFollow = false) }
                onSuccess(chatId, coachName, coachAvatar)
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(
                        isUpdatingFollow = false,
                        error = e.message ?: "Failed to create chat"
                    ) 
                }
                onError(e.message ?: "Failed to create chat")
            }
        }
    }
}
