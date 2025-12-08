package com.example.damandroid.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * Interface Retrofit pour les endpoints AI Coach
 */
interface AICoachApiService {
    
    /**
     * Récupère des suggestions personnalisées basées sur les données Strava
     * POST /ai-coach/suggestions
     * 
     * Nécessite authentification JWT
     */
    @POST("ai-coach/suggestions")
    suspend fun getSuggestions(
        @Body request: AICoachSuggestionsRequest
    ): Response<AICoachSuggestionsResponse>
    
    /**
     * Génère des conseils personnalisés avec ChatGPT
     * POST /ai-coach/personalized-tips
     * 
     * Nécessite authentification JWT
     */
    @POST("ai-coach/personalized-tips")
    suspend fun generatePersonalizedTips(
        @Body request: PersonalizedTipsRequest
    ): Response<PersonalizedTipsResponse>
    
    /**
     * Récupère des vidéos YouTube pertinentes
     * GET /ai-coach/youtube-videos
     * 
     * Nécessite authentification JWT
     */
    @GET("ai-coach/youtube-videos")
    suspend fun getYouTubeVideos(
        @Query("sportPreferences") sportPreferences: List<String>? = null,
        @Query("maxResults") maxResults: Int? = null
    ): Response<YouTubeVideosResponse>
}

/**
 * Requête pour obtenir des suggestions AI Coach
 */
data class AICoachSuggestionsRequest(
    val workouts: Int,
    val calories: Int,
    val minutes: Int,
    val streak: Int,
    val sportPreferences: List<String>? = null,
    // ✅ NOUVEAU : Données Strava
    val stravaData: StravaDataDto? = null,
    // ✅ NOUVEAU : Données de l'application
    val recentAppActivities: List<String>? = null,
    val joinedActivities: List<String>? = null,
    val createdActivities: List<String>? = null,
    val location: String? = null,
    val preferredTimeOfDay: String? = null
)

/**
 * Données Strava pour les suggestions
 */
data class StravaDataDto(
    val recentActivities: List<StravaActivityForSuggestionsDto>? = null,
    val weeklyStats: StravaWeeklyStatsDto? = null,
    val favoriteSports: List<String>? = null,
    val performanceTrend: String? = null
)

/**
 * Activité Strava pour les suggestions (version simplifiée de StravaActivityDto)
 */
data class StravaActivityForSuggestionsDto(
    val type: String,
    val distance: Double, // en mètres
    val duration: Int, // en secondes
    val averageSpeed: Double? = null,
    val elevationGain: Double? = null,
    val date: String
)

/**
 * Statistiques hebdomadaires Strava
 */
data class StravaWeeklyStatsDto(
    val totalDistance: Double,
    val totalTime: Int,
    val activitiesCount: Int
)

/**
 * Réponse avec les suggestions d'activités et conseils personnalisés
 */
data class AICoachSuggestionsResponse(
    val suggestions: List<AICoachSuggestedActivityDto>,
    val personalizedTips: List<AICoachPersonalizedTipDto>? = null // Conseils personnalisés générés par Gemini
)

/**
 * Conseil personnalisé généré par Gemini basé sur les données de l'utilisateur
 */
data class AICoachPersonalizedTipDto(
    val id: String,
    val title: String,
    val description: String,
    val icon: String,
    val category: String, // "training", "nutrition", "recovery", "motivation", etc.
    val priority: String? = null // "high", "medium", "low"
)

/**
 * Activité suggérée par AI Coach (Gemini)
 */
data class AICoachSuggestedActivityDto(
    val id: String,
    val title: String,
    val sportType: String,
    val location: String,
    val date: String,
    val time: String,
    val participants: Int,
    val maxParticipants: Int,
    val level: String,
    val matchScore: Int
)

/**
 * Requête pour générer des conseils personnalisés avec ChatGPT
 */
data class PersonalizedTipsRequest(
    val workouts: Int,
    val calories: Int,
    val minutes: Int,
    val streak: Int,
    val sportPreferences: List<String>? = null,
    val recentActivities: List<String>? = null,
    val stravaData: String? = null
)

/**
 * Réponse avec les conseils personnalisés générés par ChatGPT
 */
data class PersonalizedTipsResponse(
    val tips: List<PersonalizedTipDto>
)

/**
 * Conseil personnalisé généré par ChatGPT
 */
data class PersonalizedTipDto(
    val id: String,
    val title: String,
    val description: String,
    val icon: String,
    val category: String,
    val priority: String? = null
)

/**
 * Réponse avec les vidéos YouTube
 */
data class YouTubeVideosResponse(
    val videos: List<YouTubeVideoDto>
)

/**
 * Vidéo YouTube
 */
data class YouTubeVideoDto(
    val id: String,
    val title: String,
    val description: String,
    val thumbnailUrl: String,
    val channelTitle: String,
    val publishedAt: String,
    val duration: String? = null,
    val viewCount: String? = null
)

