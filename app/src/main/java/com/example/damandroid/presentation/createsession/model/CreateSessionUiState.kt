package com.example.damandroid.presentation.createsession.model

import com.example.damandroid.domain.model.SkillLevel
import com.example.damandroid.domain.model.SportCategory

data class CreateSessionUiState(
    val isLoading: Boolean = false,
    val sportCategories: List<SportCategory> = emptyList(),
    val selectedSport: SportCategory? = null,
    val title: String = "",
    val description: String = "",
    val location: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val date: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val participants: Int = 5,
    val level: SkillLevel? = null,
    val price: String = "",
    val error: String? = null,
    val success: Boolean = false
) {
    val isFormValid: Boolean
        get() = selectedSport != null &&
                title.isNotBlank() &&
                location.isNotBlank() &&
                date.isNotBlank() &&
                startTime.isNotBlank() &&
                level != null &&
                price.isNotBlank() &&
                price.toDoubleOrNull() != null &&
                price.toDoubleOrNull()!! > 0
}

