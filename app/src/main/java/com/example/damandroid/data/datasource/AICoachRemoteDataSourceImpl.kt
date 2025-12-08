package com.example.damandroid.data.datasource

import android.content.Context
import android.util.Log
import com.example.damandroid.api.AchievementsApiService
import com.example.damandroid.api.AICoachApiService
import com.example.damandroid.api.AICoachSuggestionsRequest
import com.example.damandroid.api.RetrofitClient
import com.example.damandroid.data.mapper.toAICoachChallenge
import com.example.damandroid.data.mapper.toDataChallenges
import com.example.damandroid.data.model.AICoachOverviewDto
import com.example.damandroid.data.model.ChallengeDto
import com.example.damandroid.data.model.SuggestionDto
import com.example.damandroid.data.model.WeeklyStatsDto
import com.example.damandroid.data.model.WorkoutTipDto
import retrofit2.HttpException

class AICoachRemoteDataSourceImpl(
    private val context: Context? = null,
    private val achievementsApiService: AchievementsApiService = RetrofitClient.achievementsApiService,
    private val aiCoachApiService: AICoachApiService = RetrofitClient.aiCoachApiService
) : AICoachRemoteDataSource {
    
    private val fitnessDataSourceManager: FitnessDataSourceManager? = context?.let { FitnessDataSourceManager(it) }
    
    override suspend fun fetchOverview(): AICoachOverviewDto {
        // ✅ Récupérer les préférences sportives de l'utilisateur
        val sportPreferences = fetchUserSportPreferences()
        
        // Récupérer les vraies données depuis la meilleure source disponible (Strava ou autres)
        val weeklyStats = if (fitnessDataSourceManager != null) {
            try {
                val fitStats = fitnessDataSourceManager.getWeeklyStats()
                WeeklyStatsDto(
                    workouts = fitStats.workouts,
                    goal = 5, // Objectif par défaut
                    calories = fitStats.calories,
                    minutes = fitStats.minutes,
                    streak = fitStats.streak,
                    sportPreferences = sportPreferences
                )
            } catch (e: Exception) {
                android.util.Log.e("AICoachRemoteDataSource", "Error fetching fitness data", e)
                // Fallback vers données par défaut
                WeeklyStatsDto(
                    workouts = 0,
                    goal = 5,
                    calories = 0,
                    minutes = 0,
                    streak = 0,
                    sportPreferences = sportPreferences
                )
            }
        } else {
            // Pas de contexte, utiliser données par défaut
            WeeklyStatsDto(
                workouts = 0,
                goal = 5,
                calories = 0,
                minutes = 0,
                streak = 0,
                sportPreferences = sportPreferences
            )
        }
        
        // Récupérer suggestions et conseils personnalisés depuis Gemini
        val (suggestions, personalizedTips) = fetchAISuggestionsAndTips(weeklyStats)
        
        // Fusionner les conseils personnalisés de Gemini avec les tips par défaut
        val allWorkoutTips = mutableListOf<WorkoutTipDto>()
        
        // Ajouter d'abord les conseils personnalisés de Gemini (priorité)
        if (!personalizedTips.isNullOrEmpty()) {
            allWorkoutTips.addAll(personalizedTips.map { tip ->
                WorkoutTipDto(
                    id = tip.id,
                    title = tip.title,
                    description = tip.description,
                    icon = tip.icon,
                    category = tip.category
                )
            })
        }
        
        // Ajouter les tips par défaut si pas assez de conseils personnalisés
        if (allWorkoutTips.size < 3) {
            val defaultTips = listOf(
                WorkoutTipDto(
                    id = "default-1",
                    title = "Warm-up is essential",
                    description = "Spend 5-10 minutes warming up to prevent injuries and improve performance.",
                    icon = "🔥",
                    category = "Basics"
                ),
                WorkoutTipDto(
                    id = "default-2",
                    title = "Stay hydrated",
                    description = "Drink water before, during, and after your workout for optimal performance.",
                    icon = "💧",
                    category = "Health"
                ),
                WorkoutTipDto(
                    id = "default-3",
                    title = "Progressive overload",
                    description = "Gradually increase intensity to continue seeing improvements.",
                    icon = "📈",
                    category = "Training"
                )
            )
            allWorkoutTips.addAll(defaultTips.take(3 - allWorkoutTips.size))
        }
        
        return AICoachOverviewDto(
            weeklyStats = weeklyStats,
            suggestions = suggestions,
            workoutTips = allWorkoutTips.take(5), // Limiter à 5 tips
            challenges = fetchChallengesFromBackend()
        )
    }
    
    /**
     * Récupère les challenges actifs depuis le backend
     */
    private suspend fun fetchChallengesFromBackend(): List<ChallengeDto> {
        return try {
            val response = achievementsApiService.getChallenges()
            if (response.isSuccessful && response.body() != null) {
                val challengesResponse = response.body()!!
                // Utiliser le mapper existant pour convertir ChallengesResponseDto vers AchievementChallengeDto
                val achievementChallenges = challengesResponse.toDataChallenges()
                // Puis convertir chaque AchievementChallengeDto vers ChallengeDto pour AI Coach
                achievementChallenges.map { it.toAICoachChallenge() }
            } else {
                Log.w("AICoachRemoteDataSource", "Failed to fetch challenges: ${response.code()}")
                getDefaultChallenges()
            }
        } catch (e: HttpException) {
            Log.e("AICoachRemoteDataSource", "HTTP error fetching challenges", e)
            getDefaultChallenges()
        } catch (e: Exception) {
            Log.e("AICoachRemoteDataSource", "Error fetching challenges from backend", e)
            getDefaultChallenges()
        }
    }
    
    /**
     * Retourne des challenges par défaut en cas d'erreur
     */
    private fun getDefaultChallenges(): List<ChallengeDto> {
        return listOf(
            ChallengeDto(
                id = "default-1",
                title = "30-Day Running Streak",
                description = "Run at least 1 mile every day for 30 days",
                progress = 0,
                total = 30,
                reward = "🏆 Marathon Badge"
            ),
            ChallengeDto(
                id = "default-2",
                title = "Weekly Variety Challenge",
                description = "Try 3 different sports this week",
                progress = 0,
                total = 3,
                reward = "⭐ Explorer Badge"
            )
        )
    }
    
    /**
     * Récupère les suggestions d'activités ET les conseils personnalisés générés par ChatGPT
     * Retourne une Pair : (suggestions, personalizedTips)
     */
    private suspend fun fetchAISuggestionsAndTips(weeklyStats: WeeklyStatsDto): Pair<List<SuggestionDto>, List<com.example.damandroid.api.AICoachPersonalizedTipDto>?> {
        return try {
            Log.d("AICoachRemoteDataSource", "🤖 Fetching AI Coach suggestions from ChatGPT...")
            Log.d("AICoachRemoteDataSource", "📊 Weekly stats: workouts=${weeklyStats.workouts}, calories=${weeklyStats.calories}, minutes=${weeklyStats.minutes}, streak=${weeklyStats.streak}")
            
            // ✅ Récupérer les données Strava
            val stravaData = fetchStravaData()
            
            // ✅ Récupérer les données de l'application
            val appData = fetchAppData()
            
            // Construire la requête enrichie pour AI Coach (ChatGPT)
            val request = AICoachSuggestionsRequest(
                workouts = weeklyStats.workouts,
                calories = weeklyStats.calories,
                minutes = weeklyStats.minutes,
                streak = weeklyStats.streak,
                sportPreferences = weeklyStats.sportPreferences,
                stravaData = stravaData,
                recentAppActivities = appData.recentAppActivities,
                joinedActivities = appData.joinedActivities,
                createdActivities = appData.createdActivities,
                location = appData.location,
                preferredTimeOfDay = appData.preferredTimeOfDay
            )
            
            Log.d("AICoachRemoteDataSource", "📤 Calling POST /ai-coach/suggestions with ChatGPT...")
            Log.d("AICoachRemoteDataSource", "📊 Request includes: Strava=${stravaData != null}, App activities=${appData.recentAppActivities?.size ?: 0}")
            val response = aiCoachApiService.getSuggestions(request)
            Log.d("AICoachRemoteDataSource", "📥 Response received: isSuccessful=${response.isSuccessful}, code=${response.code()}")
            
            if (response.isSuccessful && response.body() != null) {
                val aiResponse = response.body()!!
                val suggestedActivities = aiResponse.suggestions
                val personalizedTips = aiResponse.personalizedTips
                
                // Log des conseils reçus
                if (!personalizedTips.isNullOrEmpty()) {
                    Log.d("AICoachRemoteDataSource", "✅ ChatGPT returned ${personalizedTips.size} personalized tips")
                    // Vérifier si ce sont des conseils ChatGPT ou des conseils par défaut (fallback)
                    personalizedTips.forEachIndexed { index, tip ->
                        val isDefaultTip = tip.id.startsWith("default-tip") || tip.id.startsWith("default-")
                        if (isDefaultTip) {
                            Log.w("AICoachRemoteDataSource", "⚠️ Tip $index est un conseil par défaut (fallback), pas généré par ChatGPT: id=${tip.id}")
                        } else {
                            Log.d("AICoachRemoteDataSource", "✅ Tip $index est un vrai conseil ChatGPT: id=${tip.id}, title=${tip.title}")
                        }
                    }
                } else {
                    Log.w("AICoachRemoteDataSource", "⚠️ Aucun conseil personnalisé retourné par le backend")
                }
                
                if (suggestedActivities.isNotEmpty()) {
                    Log.d("AICoachRemoteDataSource", "✅ ChatGPT returned ${suggestedActivities.size} suggestions")
                    
                    // Convertir les AICoachSuggestedActivityDto vers SuggestionDto
                    val suggestionsList = suggestedActivities.take(3).mapIndexed { index, activity ->
                        val description = buildString {
                            append("${activity.participants}/${activity.maxParticipants} participants")
                            if (activity.location.isNotEmpty()) {
                                append(" à ${activity.location}")
                            }
                            if (activity.level.isNotEmpty() && activity.level != "any") {
                                append(" - Niveau ${activity.level}")
                            }
                        }
                        
                        SuggestionDto(
                            id = activity.id,
                            title = activity.title,
                            description = description,
                            icon = getSportIcon(activity.sportType),
                            time = "${activity.date} ${activity.time}",
                            participants = activity.participants,
                            matchScore = activity.matchScore
                        )
                    }
                    
                    // Retourner suggestions + conseils personnalisés
                    return Pair(suggestionsList, personalizedTips)
                } else {
                    Log.w("AICoachRemoteDataSource", "No activities suggested by ChatGPT")
                    return Pair(getDefaultSuggestions(), personalizedTips)
                }
            } else {
                Log.w("AICoachRemoteDataSource", "❌ Failed to fetch AI Coach suggestions: ${response.code()} - ${response.message()}")
                Log.w("AICoachRemoteDataSource", "⚠️ Using fallback suggestions (endpoint may not exist in backend)")
                return Pair(getDefaultSuggestions(), null)
            }
        } catch (e: HttpException) {
            Log.e("AICoachRemoteDataSource", "❌ HTTP error fetching AI Coach suggestions: ${e.code()} - ${e.message()}", e)
            Log.e("AICoachRemoteDataSource", "⚠️ Check if endpoint /ai-coach/suggestions exists in backend")
            return Pair(getDefaultSuggestions(), null)
        } catch (e: Exception) {
            Log.e("AICoachRemoteDataSource", "❌ Error fetching AI Coach suggestions", e)
            return Pair(getDefaultSuggestions(), null)
        }
    }
    
    /**
     * ✅ NOUVEAU : Récupère les préférences sportives de l'utilisateur
     */
    private suspend fun fetchUserSportPreferences(): List<String>? {
        return try {
            val token = com.example.damandroid.auth.UserSession.token
            if (token == null) return null
            
            val userApiService = com.example.damandroid.api.RetrofitClient.userApiService
            val profileResponse = userApiService.getProfile("Bearer $token")
            
            if (profileResponse.isSuccessful && profileResponse.body() != null) {
                val profile = profileResponse.body()!!
                val preferences = profile.sportsInterests
                if (preferences != null && preferences.isNotEmpty()) {
                    Log.d("AICoachRemoteDataSource", "✅ User sport preferences: ${preferences.joinToString()}")
                    return preferences
                }
            }
            null
        } catch (e: Exception) {
            Log.e("AICoachRemoteDataSource", "Error fetching user sport preferences", e)
            null
        }
    }
    
    /**
     * ✅ NOUVEAU : Récupère les données Strava de l'utilisateur
     */
    private suspend fun fetchStravaData(): com.example.damandroid.api.StravaDataDto? {
        return try {
            if (fitnessDataSourceManager == null || context == null) {
                Log.d("AICoachRemoteDataSource", "No fitness data source manager or context available")
                return null
            }
            
            // Vérifier si Strava est connecté via OAuth
            val oAuthHelper = com.example.damandroid.auth.StravaOAuthHelper(context)
            if (!oAuthHelper.isConnected()) {
                Log.d("AICoachRemoteDataSource", "Strava not connected, skipping Strava data")
                return null
            }
            
            // Récupérer le token depuis StravaOAuthHelper
            val accessToken = oAuthHelper.getAccessToken()
            
            if (accessToken == null) {
                Log.w("AICoachRemoteDataSource", "No Strava access token available")
                return null
            }
            
            // Récupérer les activités des 30 derniers jours
            val thirtyDaysAgo = (System.currentTimeMillis() / 1000) - (30 * 24 * 60 * 60)
            val stravaApiService = com.example.damandroid.api.RetrofitClient.stravaApiService
            val activitiesResponse = stravaApiService.getAthleteActivities(
                accessToken = "Bearer $accessToken",
                after = thirtyDaysAgo,
                before = null,
                page = 1,
                perPage = 50
            )
            
            if (activitiesResponse.isSuccessful && activitiesResponse.body() != null) {
                val activities = activitiesResponse.body()!!
                Log.d("AICoachRemoteDataSource", "✅ Fetched ${activities.size} Strava activities")
                
                // Convertir en StravaActivityForSuggestionsDto
                val recentActivities = activities.take(10).map { activity ->
                    val distance = activity.distance.toDouble()
                    val duration = activity.moving_time
                    val averageSpeed = if (duration > 0) distance / duration else null // m/s
                    
                    com.example.damandroid.api.StravaActivityForSuggestionsDto(
                        type = activity.type ?: "Unknown",
                        distance = distance,
                        duration = duration,
                        averageSpeed = averageSpeed,
                        elevationGain = activity.total_elevation_gain.toDouble(),
                        date = activity.start_date_local ?: activity.start_date ?: ""
                    )
                }
                
                // Calculer les stats hebdomadaires
                val weekStart = (System.currentTimeMillis() / 1000) - (7 * 24 * 60 * 60)
                val weeklyActivities = activities.filter { activity ->
                    try {
                        val activityDate = activity.start_date_local ?: activity.start_date ?: ""
                        val activityTimestamp = java.time.Instant.parse(activityDate).epochSecond
                        activityTimestamp >= weekStart
                    } catch (e: Exception) {
                        false
                    }
                }
                
                val weeklyStats = com.example.damandroid.api.StravaWeeklyStatsDto(
                    totalDistance = weeklyActivities.sumOf { it.distance.toDouble() },
                    totalTime = weeklyActivities.sumOf { it.moving_time },
                    activitiesCount = weeklyActivities.size
                )
                
                // Déterminer les sports favoris (sports les plus pratiqués)
                val sportCounts = activities.groupBy { it.type ?: "Unknown" }
                    .mapValues { it.value.size }
                    .toList()
                    .sortedByDescending { it.second }
                    .take(3)
                    .map { it.first }
                
                // Déterminer la tendance de performance (simplifié)
                val performanceTrend = if (weeklyActivities.size > activities.size / 2) {
                    "improving"
                } else if (weeklyActivities.size < activities.size / 4) {
                    "declining"
                } else {
                    "stable"
                }
                
                com.example.damandroid.api.StravaDataDto(
                    recentActivities = recentActivities,
                    weeklyStats = weeklyStats,
                    favoriteSports = sportCounts,
                    performanceTrend = performanceTrend
                )
            } else {
                Log.w("AICoachRemoteDataSource", "Failed to fetch Strava activities: ${activitiesResponse.code()}")
                null
            }
        } catch (e: Exception) {
            Log.e("AICoachRemoteDataSource", "Error fetching Strava data", e)
            null
        }
    }
    
    /**
     * ✅ NOUVEAU : Récupère les données de l'application
     */
    private suspend fun fetchAppData(): AppData {
        return try {
            val activityApiService = com.example.damandroid.api.RetrofitClient.activityApiService
            val userApiService = com.example.damandroid.api.RetrofitClient.userApiService
            val token = com.example.damandroid.auth.UserSession.token
            
            if (token == null) {
                Log.w("AICoachRemoteDataSource", "No user token available")
                return AppData(emptyList(), emptyList(), emptyList(), null, null)
            }
            
            val bearerToken = "Bearer $token"
            val userId = com.example.damandroid.auth.UserSession.user?.id
            
            if (userId == null) {
                Log.w("AICoachRemoteDataSource", "No user ID available")
                return AppData(emptyList(), emptyList(), emptyList(), null, null)
            }
            
            // Récupérer les activités de l'utilisateur
            val myActivitiesResponse = activityApiService.getMyActivities()
            val myActivities = if (myActivitiesResponse.isSuccessful) {
                myActivitiesResponse.body() ?: emptyList()
            } else {
                emptyList()
            }
            
            // Récupérer le profil utilisateur pour la localisation
            val profileResponse = userApiService.getProfile(bearerToken)
            val location = if (profileResponse.isSuccessful && profileResponse.body() != null) {
                profileResponse.body()!!.location
            } else {
                null
            }
            
            // Séparer les activités créées et rejointes
            val createdActivities = myActivities
                .filter { activity ->
                    val creatorId = when (val creator = activity.creator) {
                        is Map<*, *> -> (creator["_id"] as? String) ?: (creator["id"] as? String)
                        else -> null
                    }
                    creatorId == userId
                }
                .map { it.getActivityId() }
            
            val joinedActivities = myActivities
                .filter { activity ->
                    val creatorId = when (val creator = activity.creator) {
                        is Map<*, *> -> (creator["_id"] as? String) ?: (creator["id"] as? String)
                        else -> null
                    }
                    val isParticipant = activity.participantIds?.contains(userId) == true
                    val isNotCreator = creatorId != userId
                    isParticipant && isNotCreator
                }
                .map { it.getActivityId() }
            
            // Récupérer les activités récentes consultées (simplifié - utiliser les activités publiques récentes)
            val publicActivitiesResponse = activityApiService.getActivities(visibility = "public")
            val recentAppActivities = if (publicActivitiesResponse.isSuccessful) {
                publicActivitiesResponse.body()?.take(10)?.map { it.getActivityId() } ?: emptyList()
            } else {
                emptyList()
            }
            
            AppData(
                recentAppActivities = recentAppActivities,
                joinedActivities = joinedActivities,
                createdActivities = createdActivities,
                location = location,
                preferredTimeOfDay = null // Peut être ajouté plus tard depuis les préférences utilisateur
            )
        } catch (e: Exception) {
            Log.e("AICoachRemoteDataSource", "Error fetching app data", e)
            AppData(emptyList(), emptyList(), emptyList(), null, null)
        }
    }
    
    /**
     * Données de l'application pour les suggestions
     */
    private data class AppData(
        val recentAppActivities: List<String>,
        val joinedActivities: List<String>,
        val createdActivities: List<String>,
        val location: String?,
        val preferredTimeOfDay: String?
    )
    
    /**
     * Retourne une icône emoji basée sur le type de sport
     */
    private fun getSportIcon(sportType: String): String {
        return when (sportType.lowercase()) {
            "running", "run" -> "🏃"
            "cycling", "bike", "bicycle" -> "🚴"
            "swimming", "swim" -> "🏊"
            "yoga" -> "🧘"
            "weightlifting", "gym", "strength" -> "💪"
            "hiking", "trekking" -> "🥾"
            "tennis" -> "🎾"
            "basketball" -> "🏀"
            "football", "soccer" -> "⚽"
            "volleyball" -> "🏐"
            "boxing" -> "🥊"
            "dancing", "dance" -> "💃"
            else -> "🏃" // Icône par défaut
        }
    }
    
    /**
     * Retourne des suggestions par défaut en cas d'erreur
     */
    private fun getDefaultSuggestions(): List<SuggestionDto> {
        return listOf(
            SuggestionDto(
                id = "default-1",
                title = "Try a morning swim",
                description = "4 swimmers nearby are free tomorrow 7AM",
                icon = "🏊",
                time = "Tomorrow 7AM",
                participants = 4,
                matchScore = 95
            ),
            SuggestionDto(
                id = "default-2",
                title = "Join evening yoga session",
                description = "Perfect for recovery after your runs",
                icon = "🧘",
                time = "Today 6PM",
                participants = 8,
                matchScore = 88
            ),
            SuggestionDto(
                id = "default-3",
                title = "Weekend cycling group",
                description = "Explore new routes with local cyclists",
                icon = "🚴",
                time = "Saturday 8AM",
                participants = 12,
                matchScore = 82
            )
        )
    }
}
