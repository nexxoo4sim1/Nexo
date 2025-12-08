package com.example.damandroid.data.service

import android.content.Context
import android.util.Log
import com.example.damandroid.api.AICoachApiService
import com.example.damandroid.api.RetrofitClient
import com.example.damandroid.data.datasource.FitnessDataSourceManager
import com.example.damandroid.domain.model.WorkoutTip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Service pour générer des conseils personnalisés avec ChatGPT
 * et récupérer des vidéos YouTube pertinentes via le backend
 */
class AICoachAIService(
    private val context: Context,
    private val aiCoachApiService: AICoachApiService = RetrofitClient.aiCoachApiService
) {
    
    /**
     * Génère des conseils personnalisés basés sur les données Strava et de l'application
     * via le backend (qui utilise ChatGPT)
     */
    suspend fun generatePersonalizedTips(
        weeklyStats: com.example.damandroid.domain.model.WeeklyStats,
        userSportsInterests: List<String>? = null,
        userActivities: List<String>? = null
    ): List<WorkoutTip> {
        return withContext(Dispatchers.IO) {
            try {
                // Récupérer les données Strava si disponibles
                val fitnessDataSourceManager = FitnessDataSourceManager(context)
                val stravaData = if (fitnessDataSourceManager.isAnySourceConnected()) {
                    try {
                        val stats = fitnessDataSourceManager.getWeeklyStats()
                        "Strava: ${stats.workouts} workouts, ${stats.calories} calories, ${stats.minutes} minutes, ${stats.streak} day streak"
                    } catch (e: Exception) {
                        Log.w("AICoachAIService", "Error fetching Strava data", e)
                        null
                    }
                } else {
                    null
                }
                
                val request = com.example.damandroid.api.PersonalizedTipsRequest(
                    workouts = weeklyStats.workouts,
                    calories = weeklyStats.calories,
                    minutes = weeklyStats.minutes,
                    streak = weeklyStats.streak,
                    sportPreferences = userSportsInterests,
                    recentActivities = userActivities,
                    stravaData = stravaData
                )
                
                Log.d("AICoachAIService", "🤖 Calling backend API for personalized tips...")
                val response = aiCoachApiService.generatePersonalizedTips(request)
                
                if (response.isSuccessful && response.body() != null) {
                    val tipsResponse = response.body()!!
                    Log.d("AICoachAIService", "✅ Backend returned ${tipsResponse.tips.size} personalized tips")
                    
                    return@withContext tipsResponse.tips.map { tip ->
                        WorkoutTip(
                            id = tip.id,
                            title = tip.title,
                            description = tip.description,
                            icon = tip.icon,
                            category = tip.category
                        )
                    }
                } else {
                    Log.e("AICoachAIService", "❌ Backend API error: ${response.code()} - ${response.message()}")
                }
            } catch (e: Exception) {
                Log.e("AICoachAIService", "❌ Error generating tips via backend", e)
            }
            
            // Fallback: conseils par défaut
            getDefaultTips(weeklyStats)
        }
    }
    
    /**
     * Récupère des vidéos YouTube pertinentes basées sur les intérêts de l'utilisateur
     * via le backend
     */
    suspend fun getRecommendedVideos(
        userSportsInterests: List<String>? = null,
        maxResults: Int = 10
    ): List<YouTubeVideo> {
        return withContext(Dispatchers.IO) {
            try {
                Log.d("AICoachAIService", "📺 Requesting YouTube videos from backend...")
                Log.d("AICoachAIService", "📺 Parameters: sportPreferences=$userSportsInterests, maxResults=$maxResults")
                
                // S'assurer que maxResults est dans la plage valide (1-50)
                val validMaxResults = maxResults.coerceIn(1, 50)
                
                // Le backend a un problème avec maxResults=10, donc on utilise null pour la valeur par défaut
                // Le backend utilisera sa valeur par défaut (10) si maxResults est null
                val response = aiCoachApiService.getYouTubeVideos(
                    sportPreferences = userSportsInterests,
                    maxResults = if (validMaxResults == 10) null else validMaxResults
                )
                
                Log.d("AICoachAIService", "📺 YouTube API response: isSuccessful=${response.isSuccessful}, code=${response.code()}")
                
                if (response.isSuccessful && response.body() != null) {
                    val videosResponse = response.body()!!
                    Log.d("AICoachAIService", "✅ Backend returned ${videosResponse.videos.size} videos")
                    
                    return@withContext videosResponse.videos.map { video ->
                        YouTubeVideo(
                            id = video.id,
                            title = video.title,
                            description = video.description,
                            thumbnailUrl = video.thumbnailUrl,
                            channelTitle = video.channelTitle,
                            publishedAt = video.publishedAt
                        )
                    }
                } else {
                    val errorBody = response.errorBody()?.string()
                    Log.e("AICoachAIService", "❌ Backend API error: ${response.code()} - ${response.message()}")
                    Log.e("AICoachAIService", "❌ Error body: $errorBody")
                }
            } catch (e: Exception) {
                Log.e("AICoachAIService", "❌ Error fetching YouTube videos via backend", e)
                e.printStackTrace()
            }
            
            // Fallback: liste vide
            emptyList()
        }
    }
    
    /**
     * Parse la réponse JSON de ChatGPT pour extraire les conseils
     */
    private fun parseTipsFromAIResponse(aiMessage: String): List<WorkoutTip> {
        return try {
            // ChatGPT peut retourner du JSON ou du texte avec du JSON
            // On essaie d'extraire le JSON
            val jsonStart = aiMessage.indexOf('[')
            val jsonEnd = aiMessage.lastIndexOf(']') + 1
            
            if (jsonStart >= 0 && jsonEnd > jsonStart) {
                val jsonString = aiMessage.substring(jsonStart, jsonEnd)
                val gson = com.google.gson.Gson()
                val tipsArray = gson.fromJson(jsonString, Array<TipJson>::class.java)
                
                tipsArray.mapIndexed { index, tip ->
                    WorkoutTip(
                        id = tip.id ?: "ai-tip-${System.currentTimeMillis()}-$index",
                        title = tip.title ?: "Conseil personnalisé",
                        description = tip.description ?: "",
                        icon = tip.icon ?: "💡",
                        category = tip.category ?: "general"
                    )
                }
            } else {
                // Si pas de JSON, créer un conseil à partir du texte
                listOf(
                    WorkoutTip(
                        id = "ai-tip-${System.currentTimeMillis()}",
                        title = "Conseil personnalisé",
                        description = aiMessage.take(200),
                        icon = "💡",
                        category = "general"
                    )
                )
            }
        } catch (e: Exception) {
            Log.e("AICoachAIService", "Error parsing AI response", e)
            getDefaultTips(com.example.damandroid.domain.model.WeeklyStats(0, 5, 0, 0, 0))
        }
    }
    
    /**
     * Retourne des conseils par défaut basés sur les statistiques
     */
    private fun getDefaultTips(weeklyStats: com.example.damandroid.domain.model.WeeklyStats): List<WorkoutTip> {
        val tips = mutableListOf<WorkoutTip>()
        
        if (weeklyStats.workouts < weeklyStats.goal) {
            tips.add(
                WorkoutTip(
                    id = "default-1",
                    title = "Maintenez votre série",
                    description = "Vous avez une série de ${weeklyStats.streak} jour${if (weeklyStats.streak > 1) "s" else ""} ! Continuez à vous entraîner régulièrement pour maintenir cette habitude.",
                    icon = "🔥",
                    category = "motivation"
                )
            )
        }
        
        if (weeklyStats.workouts == 0) {
            tips.add(
                WorkoutTip(
                    id = "default-2",
                    title = "Augmentez progressivement",
                    description = "Cette semaine, vous avez fait ${weeklyStats.workouts} entraînement. Essayez d'en ajouter 1 ou 2 de plus la semaine prochaine.",
                    icon = "📈",
                    category = "training"
                )
            )
        }
        
        tips.add(
            WorkoutTip(
                id = "default-3",
                title = "Récupération active",
                description = "N'oubliez pas de prendre du temps pour récupérer entre les séances d'entraînement.",
                icon = "🧘",
                category = "recovery"
            )
        )
        
        return tips
    }
    
    /**
     * Structure JSON pour parser les conseils de ChatGPT
     */
    private data class TipJson(
        val id: String?,
        val title: String?,
        val description: String?,
        val icon: String?,
        val category: String?
    )
}

/**
 * Modèle pour une vidéo YouTube
 */
data class YouTubeVideo(
    val id: String,
    val title: String,
    val description: String,
    val thumbnailUrl: String,
    val channelTitle: String,
    val publishedAt: String
)

