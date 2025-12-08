package com.example.damandroid.presentation.createsession.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.damandroid.domain.model.SkillLevel
import com.example.damandroid.domain.model.SportCategory
import com.example.damandroid.domain.usecase.CreateActivityUseCase
import com.example.damandroid.domain.usecase.GetSportCategories
import com.example.damandroid.presentation.createsession.model.CreateSessionUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CreateSessionViewModel(
    private val getSportCategories: GetSportCategories,
    private val createActivity: CreateActivityUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateSessionUiState(isLoading = true))
    val uiState: StateFlow<CreateSessionUiState> = _uiState

    init {
        loadSportCategories()
    }

    private fun loadSportCategories() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            runCatching { getSportCategories() }
                .onSuccess { categories ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            sportCategories = categories,
                            selectedSport = categories.firstOrNull()
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = throwable.message ?: "Unable to load categories"
                        )
                    }
                }
        }
    }

    fun onSportSelected(category: SportCategory) {
        _uiState.update { it.copy(selectedSport = category) }
    }

    fun onTitleChanged(title: String) {
        _uiState.update { it.copy(title = title) }
    }

    fun onDescriptionChanged(description: String) {
        _uiState.update { it.copy(description = description) }
    }

    fun onLocationChanged(location: String) {
        _uiState.update { it.copy(location = location) }
    }

    fun onLocationCoordinatesChanged(latitude: Double, longitude: Double) {
        _uiState.update { 
            it.copy(
                latitude = latitude,
                longitude = longitude
            )
        }
    }

    fun onDateChanged(date: String) {
        _uiState.update { it.copy(date = date) }
    }

    fun onStartTimeChanged(time: String) {
        _uiState.update { it.copy(startTime = time) }
    }

    fun onEndTimeChanged(time: String) {
        _uiState.update { it.copy(endTime = time) }
    }

    fun onParticipantsChanged(count: Int) {
        _uiState.update { it.copy(participants = count) }
    }

    fun onLevelSelected(level: SkillLevel) {
        _uiState.update { it.copy(level = level) }
    }

    fun onPriceChanged(price: String) {
        _uiState.update { it.copy(price = price) }
    }

    fun onSubmit() {
        val currentState = _uiState.value
        if (!currentState.isFormValid) {
            _uiState.update { it.copy(error = "Please fill all required fields") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            runCatching {
                // Convertir le prix de String en Double
                val priceValue = currentState.price.toDoubleOrNull()
                
                val form = com.example.damandroid.domain.model.CreateActivityForm(
                    sportType = currentState.selectedSport,
                    title = currentState.title,
                    description = currentState.description,
                    location = currentState.location,
                    latitude = currentState.latitude,
                    longitude = currentState.longitude,
                    date = currentState.date,
                    time = currentState.startTime,
                    participants = currentState.participants,
                    level = currentState.level,
                    visibility = com.example.damandroid.domain.model.ActivityVisibility.PUBLIC,
                    price = priceValue
                )
                createActivity(form)
            }.onSuccess { result ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        success = true
                    )
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = throwable.message ?: "Failed to create session"
                    )
                }
            }
        }
    }

    fun resetForm() {
        _uiState.update { 
            CreateSessionUiState(
                isLoading = false,
                sportCategories = _uiState.value.sportCategories,
                selectedSport = _uiState.value.sportCategories.firstOrNull()
            )
        }
    }
}

