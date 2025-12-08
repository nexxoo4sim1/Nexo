package com.example.damandroid.presentation.premium.whitelabel.model

import com.example.damandroid.api.WhiteLabelResponseDto

/**
 * État UI pour White Label Solution
 */
data class WhiteLabelUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val success: String? = null,
    val whiteLabel: WhiteLabelResponseDto? = null,
    val previewCSS: String? = null,
    val previewHTML: String? = null,
    // Valeurs temporaires (draft) pour la configuration en cours
    val draftLogoUrl: String? = null,
    val draftPrimaryColor: String? = null,
    val draftSecondaryColor: String? = null,
    val draftAccentColor: String? = null,
    val draftFontFamily: String? = null
)

