package com.example.damandroid.presentation.ai.model

import com.example.damandroid.api.WeatherResponse
import com.example.damandroid.data.service.YouTubeVideo
import com.example.damandroid.domain.model.AICoachOverview

data class AICoachUiState(
    val isLoading: Boolean = false,
    val overview: AICoachOverview? = null,
    val error: String? = null,
    val selectedTab: AICoachTab = AICoachTab.OVERVIEW,
    val needsGoogleFitSync: Boolean = false,
    val weather: WeatherResponse? = null,
    val isLoadingWeather: Boolean = false,
    val youtubeVideos: List<YouTubeVideo> = emptyList(),
    val isLoadingVideos: Boolean = false
)

enum class AICoachTab {
    OVERVIEW,
    SUGGESTIONS,
    TIPS
}

