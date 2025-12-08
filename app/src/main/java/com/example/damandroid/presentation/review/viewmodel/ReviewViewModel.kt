package com.example.damandroid.presentation.review.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.damandroid.api.ReviewApiService
import com.example.damandroid.auth.UserSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReviewUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val success: Boolean = false
)

class ReviewViewModel(
    private val reviewApiService: ReviewApiService
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(ReviewUiState())
    val uiState: StateFlow<ReviewUiState> = _uiState
    
    fun submitReview(activityId: String, rating: Int, comment: String?) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, success = false) }
            
            try {
                val token = UserSession.token
                if (token == null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = "User not authenticated"
                        )
                    }
                    return@launch
                }
                
                val response = reviewApiService.createReview(
                    bearerToken = "Bearer $token",
                    request = com.example.damandroid.api.CreateReviewRequest(
                        activityId = activityId,
                        rating = rating,
                        comment = comment
                    )
                )
                
                // ✅ Gérer les erreurs selon le guide
                when (response.code()) {
                    201 -> {
                        // Review créé avec succès
                        val reviewResponse = response.body()
                        if (reviewResponse?.success == true) {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    success = true,
                                    error = null
                                )
                            }
                        } else {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    error = reviewResponse?.message ?: "Failed to submit review"
                                )
                            }
                        }
                    }
                    400 -> {
                        // Invalid request (rating must be 1-5)
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                error = "Invalid rating. Please select a rating between 1 and 5."
                            )
                        }
                    }
                    401 -> {
                        // Unauthorized
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                error = "You must be logged in to submit a review."
                            )
                        }
                    }
                    404 -> {
                        // Activity not found
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                error = "Activity not found."
                            )
                        }
                    }
                    409 -> {
                        // ✅ Review already exists (selon le guide)
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                error = "You have already submitted a review for this activity."
                            )
                        }
                    }
                    else -> {
                        // Autres erreurs
                        val errorMessage = try {
                            response.errorBody()?.string() ?: "Failed to submit review"
                        } catch (e: Exception) {
                            "Failed to submit review (${response.code()})"
                        }
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                error = errorMessage
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "An error occurred"
                    )
                }
            }
        }
    }
    
    fun resetState() {
        _uiState.value = ReviewUiState()
    }
}

