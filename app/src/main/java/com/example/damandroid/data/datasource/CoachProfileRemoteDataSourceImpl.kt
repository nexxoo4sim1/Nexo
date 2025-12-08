package com.example.damandroid.data.datasource

import com.example.damandroid.api.RetrofitClient
import com.example.damandroid.auth.UserSession
import com.example.damandroid.data.model.CertificationDto
import com.example.damandroid.data.model.CoachProfileDto
import com.example.damandroid.data.model.CoachReviewDto
import com.example.damandroid.data.model.CoachSessionDto
import com.example.damandroid.api.CoachReviewDto as ApiCoachReviewDto
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class CoachProfileRemoteDataSourceImpl : CoachProfileRemoteDataSource {
    
    private val userApiService = RetrofitClient.userApiService
    private val activityApiService = RetrofitClient.activityApiService
    private val reviewApiService = RetrofitClient.reviewApiService
    
    override suspend fun fetchCoachProfile(coachId: String): CoachProfileDto {
        val token = UserSession.token
        if (token == null) {
            throw Exception("User not authenticated")
        }
        
        // Vérifier si c'est le profil de l'utilisateur connecté
        // Comparer les IDs en gérant les deux formats (id et _id)
        val currentUserId = UserSession.user?.id
        val isOwnProfile = currentUserId != null && currentUserId == coachId
        
        // Récupérer le profil utilisateur
        // Si c'est le profil de l'utilisateur connecté, utiliser getProfile() qui retourne plus de données
        val userProfile = if (isOwnProfile) {
            android.util.Log.d("CoachProfileDataSource", "📋 Fetching own profile (should include coachVerificationData)")
            val ownProfileResponse = userApiService.getProfile("Bearer $token")
            if (!ownProfileResponse.isSuccessful || ownProfileResponse.body() == null) {
                throw Exception("Failed to fetch own profile: ${ownProfileResponse.code()}")
            }
            ownProfileResponse.body()!!
        } else {
            android.util.Log.d("CoachProfileDataSource", "📋 Fetching other user profile")
            val userProfileResponse = userApiService.getUserProfileById(
                bearerToken = "Bearer $token",
                userId = coachId
            )
            
            if (!userProfileResponse.isSuccessful || userProfileResponse.body() == null) {
                throw Exception("Failed to fetch coach profile: ${userProfileResponse.code()}")
            }
            userProfileResponse.body()!!
        }
        
        // Log pour déboguer
        android.util.Log.d("CoachProfileDataSource", "📋 UserProfile received for coach $coachId")
        android.util.Log.d("CoachProfileDataSource", "   - isOwnProfile: $isOwnProfile")
        android.util.Log.d("CoachProfileDataSource", "   - isCoachVerified: ${userProfile.isCoachVerified}")
        android.util.Log.d("CoachProfileDataSource", "   - coachVerificationData: ${userProfile.coachVerificationData}")
        if (userProfile.coachVerificationData != null) {
            android.util.Log.d("CoachProfileDataSource", "   - verificationReasons: ${userProfile.coachVerificationData.verificationReasons?.size ?: 0} items")
            userProfile.coachVerificationData.verificationReasons?.forEachIndexed { index, reason ->
                android.util.Log.d("CoachProfileDataSource", "     [$index]: '$reason'")
            }
        }
        android.util.Log.d("CoachProfileDataSource", "   - about: ${userProfile.about?.take(50)}...")
        
        // Récupérer les sessions (activités avec prix) créées par ce coach
        val sessionsResponse = activityApiService.getActivities(
            visibility = "public",
            creatorId = coachId
        )
        
        val sessions = if (sessionsResponse.isSuccessful && sessionsResponse.body() != null) {
            sessionsResponse.body()!!
                .filter { it.price != null && it.price > 0 } // Seulement les sessions payantes
                .map { activity ->
                    // Formater la date
                    val formattedDate = try {
                        if (activity.date.isNotEmpty()) {
                            val instant = Instant.parse(activity.date)
                            val localDate = instant.atZone(ZoneId.systemDefault()).toLocalDate()
                            val today = java.time.LocalDate.now()
                            when {
                                localDate == today -> "Today"
                                localDate == today.plusDays(1) -> "Tomorrow"
                                else -> localDate.format(DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH))
                            }
                        } else {
                            "TBD"
                        }
                    } catch (e: Exception) {
                        activity.date
                    }
                    
                    // Formater l'heure
                    val formattedTime = try {
                        if (activity.time.isNotEmpty()) {
                            val instant = Instant.parse(activity.time)
                            val localTime = instant.atZone(ZoneId.systemDefault()).toLocalTime()
                            localTime.format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH))
                        } else {
                            "TBD"
                        }
                    } catch (e: Exception) {
                        activity.time
                    }
                    
                    // Obtenir l'icône du sport
                    val sportIcon = when (activity.sportType.lowercase()) {
                        "football" -> "⚽"
                        "basketball" -> "🏀"
                        "running" -> "🏃"
                        "cycling" -> "🚴"
                        "tennis" -> "🎾"
                        "swimming" -> "🏊"
                        "yoga" -> "🧘"
                        "volleyball" -> "🏐"
                        "hiit" -> "🔥"
                        "strength training" -> "🏋️"
                        else -> "🏃"
                    }
                    
            CoachSessionDto(
                        id = activity.getActivityId(),
                        title = activity.title,
                        sportIcon = sportIcon,
                        date = formattedDate,
                        time = formattedTime,
                        location = activity.location,
                        price = activity.price?.toInt() ?: 0,
                        spotsAvailable = activity.participants - (activity.participantIds?.size ?: 0)
                    )
                }
        } else {
            emptyList()
        }
        
        // Calculer les années d'expérience depuis coachVerificationData si disponible
        val experienceYears = userProfile.coachVerificationData?.let { verificationData ->
            android.util.Log.d("CoachProfileDataSource", "🔍 Extracting experience from coachVerificationData")
            android.util.Log.d("CoachProfileDataSource", "   - yearsOfExperience: '${verificationData.yearsOfExperience}'")
            android.util.Log.d("CoachProfileDataSource", "   - verificationReasons: ${verificationData.verificationReasons?.size ?: 0} items")
            android.util.Log.d("CoachProfileDataSource", "   - coachName: '${verificationData.coachName}'")
            
            // PRIORITÉ 0: Si yearsOfExperience est stocké directement, l'utiliser
            if (!verificationData.yearsOfExperience.isNullOrBlank()) {
                val yearsValue = verificationData.yearsOfExperience.trim()
                android.util.Log.d("CoachProfileDataSource", "✅ Found yearsOfExperience directly: '$yearsValue'")
                
                // Vérifier si c'est déjà au format "X years" ou juste un nombre
                val numberMatch = Regex("(\\d+)").find(yearsValue)
                if (numberMatch != null) {
                    val num = numberMatch.groupValues[1].toIntOrNull()
                    if (num != null && num > 0 && num < 50) {
                        val result = if (yearsValue.contains("year", ignoreCase = true)) {
                            yearsValue // Garder le format original si "years" est déjà présent
                        } else {
                            "$num years" // Ajouter "years" si c'est juste un nombre
                        }
                        android.util.Log.d("CoachProfileDataSource", "✅ Using experience from yearsOfExperience: '$result'")
                        return@let result
                    }
                }
                // Si le format est valide, le retourner tel quel
                if (yearsValue.matches(Regex("\\d+\\s*(?:years?|années?|ans?)", RegexOption.IGNORE_CASE))) {
                    android.util.Log.d("CoachProfileDataSource", "✅ Using experience (valid format): '$yearsValue'")
                    return@let yearsValue
                }
            } else {
                android.util.Log.d("CoachProfileDataSource", "⚠️ yearsOfExperience is null or blank, trying verificationReasons")
            }
            
            // Log des verificationReasons pour déboguer
            verificationData.verificationReasons?.forEachIndexed { index, reason ->
                android.util.Log.d("CoachProfileDataSource", "   - Reason[$index]: '$reason'")
            }
            
            // Essayer plusieurs méthodes pour extraire l'expérience depuis verificationReasons
            var years: Int? = null
            var yearsString: String? = null
            
            // PRIORITÉ 1: Chercher le pattern spécifique "Années d'expérience:" ou "Years of experience:" dans verificationReasons
            verificationData.verificationReasons?.forEach { reason ->
                if (years == null) {
                    android.util.Log.d("CoachProfileDataSource", "   Checking reason: '$reason'")
                    
                    // Pattern spécifique pour "Années d'expérience: X" (format exact utilisé par le backend)
                    // Le backend stocke: "Années d'expérience: ${additionalData.yearsOfExperience}"
                    val exactPattern = Regex("années?\\s*d['']?expérience[:：]\\s*(.+)", RegexOption.IGNORE_CASE)
                    val exactMatch = exactPattern.find(reason)
                    if (exactMatch != null) {
                        val experienceValue = exactMatch.groupValues[1].trim()
                        android.util.Log.d("CoachProfileDataSource", "   Found 'Années d'expérience:' with value: '$experienceValue'")
                        
                        // Extraire le nombre de l'expérience
                        val numberMatch = Regex("(\\d+)").find(experienceValue)
                        if (numberMatch != null) {
                            val num = numberMatch.groupValues[1].toIntOrNull()
                            if (num != null && num > 0 && num < 50) {
                                years = num
                                // Garder le format original si "years" est présent, sinon ajouter "years"
                                yearsString = if (experienceValue.contains("year", ignoreCase = true) || 
                                                  experienceValue.contains("année", ignoreCase = true) ||
                                                  experienceValue.contains("ans", ignoreCase = true)) {
                                    experienceValue
                                } else {
                                    "$num years"
                                }
                                android.util.Log.d("CoachProfileDataSource", "✅ Extracted experience from 'Années d'expérience:': '$yearsString'")
                                return@forEach // Sortir de la boucle
                            }
                        } else {
                            // Si pas de nombre trouvé, utiliser la valeur telle quelle si elle contient "year" ou similaire
                            if (experienceValue.contains("year", ignoreCase = true) || 
                                experienceValue.contains("année", ignoreCase = true) ||
                                experienceValue.contains("ans", ignoreCase = true)) {
                                yearsString = experienceValue
                                android.util.Log.d("CoachProfileDataSource", "✅ Using experience value as-is: '$yearsString'")
                                return@forEach
                            }
                        }
                    }
                    
                    // Patterns génériques pour d'autres formats
                    val specificPatterns = listOf(
                        Regex("(?:années?|years?)\\s*d['']?expérience[:：]?\\s*(\\d+)\\s*(?:years?|années?|ans?)", RegexOption.IGNORE_CASE),
                        Regex("(?:années?|years?)\\s*d['']?expérience[:：]?\\s*(\\d+)", RegexOption.IGNORE_CASE),
                        Regex("years?\\s*of\\s*experience[:：]?\\s*(\\d+)\\s*(?:years?|années?|ans?)", RegexOption.IGNORE_CASE),
                        Regex("years?\\s*of\\s*experience[:：]?\\s*(\\d+)", RegexOption.IGNORE_CASE),
                        Regex("expérience[:：]?\\s*(\\d+)\\s*(?:years?|années?|ans?)", RegexOption.IGNORE_CASE),
                        Regex("experience[:：]?\\s*(\\d+)\\s*(?:years?|années?|ans?)", RegexOption.IGNORE_CASE)
                    )
                    
                    for (pattern in specificPatterns) {
                        val match = pattern.find(reason)
                        if (match != null) {
                            val extractedNum = match.groupValues[1].toIntOrNull()
                            if (extractedNum != null && extractedNum > 0 && extractedNum < 50) {
                                years = extractedNum
                                yearsString = "${years} years"
                                android.util.Log.d("CoachProfileDataSource", "✅ Found experience in reason: '$yearsString' (pattern matched)")
                                break
                            }
                        }
                    }
                }
            }
            
            // PRIORITÉ 2: Chercher dans verificationReasons avec différents patterns génériques
            if (years == null) {
                verificationData.verificationReasons?.forEach { reason ->
                    if (years == null) {
                        // Pattern 1: "X years", "X year", "X+ years"
                        val patterns = listOf(
                            Regex("(\\d+)\\s*\\+?\\s*(?:years?|années?|ans?)", RegexOption.IGNORE_CASE),
                            Regex("(\\d+)\\s*\\+?\\s*(?:years?|années?|ans?)\\s*of\\s*experience", RegexOption.IGNORE_CASE),
                            Regex("experience.*?(\\d+)\\s*\\+?\\s*(?:years?|années?|ans?)", RegexOption.IGNORE_CASE),
                            Regex("(\\d+)\\s*\\+?\\s*(?:years?|années?|ans?)\\s*d['']?expérience", RegexOption.IGNORE_CASE),
                            Regex("(\\d+)\\s*\\+?\\s*(?:years?|années?|ans?)\\s*de\\s*expérience", RegexOption.IGNORE_CASE)
                        )
                        
                        for (pattern in patterns) {
                            val match = pattern.find(reason)
                            if (match != null) {
                                val num = match.groupValues[1].toIntOrNull()
                                if (num != null && num > 0 && num < 50) {
                                    years = num
                                    yearsString = "${years} years"
                                    break
                                }
                            }
                        }
                        
                        // Pattern 2: Chercher des formats comme "8+ years"
                        if (years == null) {
                            val plusPattern = Regex("(\\d+)\\s*\\+", RegexOption.IGNORE_CASE).find(reason)
                            if (plusPattern != null) {
                                val num = plusPattern.groupValues[1].toIntOrNull()
                                if (num != null && num > 0 && num < 50) {
                                    years = num
                                    yearsString = "${years}+ years"
                                }
                            }
                        }
                    }
                }
            }
            
            // PRIORITÉ 3: Si pas trouvé, chercher dans coachName
            if (years == null && verificationData.coachName != null) {
                val nameMatch = Regex("(\\d+)\\s*\\+?\\s*(?:years?|années?|ans?)").find(verificationData.coachName)
                val num = nameMatch?.groupValues?.get(1)?.toIntOrNull()
                if (num != null && num > 0 && num < 50) {
                    years = num
                    yearsString = "${years} years"
                }
            }
            
            // PRIORITÉ 4: Si toujours pas trouvé, chercher dans about
            if (years == null) {
                val aboutText = userProfile.about ?: ""
                if (aboutText.isNotEmpty()) {
                    val aboutPatterns = listOf(
                        Regex("(\\d+)\\s*\\+?\\s*(?:years?|années?|ans?)\\s*(?:of\\s*)?experience", RegexOption.IGNORE_CASE),
                        Regex("(\\d+)\\s*\\+?\\s*(?:years?|années?|ans?)\\s*d['']?expérience", RegexOption.IGNORE_CASE),
                        Regex("(\\d+)\\s*\\+?\\s*(?:years?|années?|ans?)", RegexOption.IGNORE_CASE),
                        Regex("experience.*?(\\d+)\\s*\\+?\\s*(?:years?|années?|ans?)", RegexOption.IGNORE_CASE)
                    )
                    
                    for (pattern in aboutPatterns) {
                        val aboutMatch = pattern.find(aboutText)
                        if (aboutMatch != null) {
                            val num = aboutMatch.groupValues[1].toIntOrNull()
                            if (num != null && num > 0 && num < 50) {
                                years = num
                                yearsString = "$num years"
                                break
                            }
                        }
                    }
                }
            }
            
            // PRIORITÉ 5: Si toujours pas trouvé, chercher dans tous les verificationReasons combinés
            if (years == null && verificationData.verificationReasons != null) {
                val allReasonsText = verificationData.verificationReasons.joinToString(" ")
                val combinedMatch = Regex("(\\d+)\\s*\\+?\\s*(?:years?|années?|ans?)", RegexOption.IGNORE_CASE).find(allReasonsText)
                if (combinedMatch != null) {
                    val num = combinedMatch.groupValues[1].toIntOrNull()
                    if (num != null && num > 0 && num < 50) {
                        years = num
                        yearsString = "$num years"
                    }
                }
            }
            
            // Retourner le résultat formaté
            val finalResult = yearsString ?: "N/A"
            if (finalResult != "N/A") {
                android.util.Log.d("CoachProfileDataSource", "✅ Experience extracted from verification: '$finalResult'")
            } else {
                android.util.Log.w("CoachProfileDataSource", "⚠️ Could not extract experience from verification data")
                android.util.Log.w("CoachProfileDataSource", "   Attempted extraction from:")
                android.util.Log.w("CoachProfileDataSource", "   - yearsOfExperience: ${verificationData.yearsOfExperience}")
                android.util.Log.w("CoachProfileDataSource", "   - verificationReasons: ${verificationData.verificationReasons?.size ?: 0} items")
                android.util.Log.w("CoachProfileDataSource", "   - coachName: ${verificationData.coachName}")
                android.util.Log.w("CoachProfileDataSource", "   - about: ${userProfile.about?.take(50)}...")
            }
            finalResult
        } ?: run {
            android.util.Log.w("CoachProfileDataSource", "⚠️ No coachVerificationData available for coach $coachId")
            android.util.Log.w("CoachProfileDataSource", "   - isOwnProfile: $isOwnProfile")
            android.util.Log.w("CoachProfileDataSource", "   - currentUserId: $currentUserId")
            android.util.Log.w("CoachProfileDataSource", "   - coachId: $coachId")
            android.util.Log.w("CoachProfileDataSource", "   - isCoachVerified: ${userProfile.isCoachVerified}")
            android.util.Log.w("CoachProfileDataSource", "   - coachVerificationData: ${userProfile.coachVerificationData}")
            android.util.Log.w("CoachProfileDataSource", "   - Note: Backend endpoint /users/{id}/profile does not return coachVerificationData for other users")
            // Essayer d'extraire depuis about si pas de verificationData
            val aboutText = userProfile.about ?: ""
            if (aboutText.isNotEmpty()) {
                android.util.Log.d("CoachProfileDataSource", "   Trying to extract from about: '${aboutText.take(100)}...'")
                val aboutPatterns = listOf(
                    Regex("(\\d+)\\s*\\+?\\s*(?:years?|années?|ans?)\\s*(?:of\\s*)?experience", RegexOption.IGNORE_CASE),
                    Regex("(\\d+)\\s*\\+?\\s*(?:years?|années?|ans?)\\s*d['']?expérience", RegexOption.IGNORE_CASE),
                    Regex("(\\d+)\\s*\\+?\\s*(?:years?|années?|ans?)", RegexOption.IGNORE_CASE),
                    Regex("experience.*?(\\d+)\\s*\\+?\\s*(?:years?|années?|ans?)", RegexOption.IGNORE_CASE)
                )
                
                for (pattern in aboutPatterns) {
                    val aboutMatch = pattern.find(aboutText)
                    if (aboutMatch != null) {
                        val num = aboutMatch.groupValues[1].toIntOrNull()
                        if (num != null && num > 0 && num < 50) {
                            val result = "$num years"
                            android.util.Log.d("CoachProfileDataSource", "✅ Found experience in about: '$result'")
                            return@run result
                        }
                    }
                }
            }
            "N/A"
        }
        
        // Récupérer le nombre de followers depuis stats.followers ou directement depuis followers
        val followersCount = (userProfile.stats?.followers ?: userProfile.followers) ?: 0
        
        // ✅ Récupérer les reviews en utilisant getCoachReviews() qui utilise le fallback qui fonctionne
        // Cette méthode récupère les reviews du coach connecté, donc on l'utilise seulement si coachId correspond à l'utilisateur connecté
        val allReviewsWithDates = mutableListOf<Pair<CoachReviewDto, Instant>>()
        var totalRating = 0.0
        var reviewCount = 0
        
        try {
            val currentUserId = UserSession.user?.id
            val isOwnProfile = currentUserId == coachId
            
            if (isOwnProfile) {
                // ✅ Si c'est le profil du coach connecté, utiliser getCoachReviews() qui utilise le fallback
                android.util.Log.d("CoachProfileDataSource", "Fetching reviews for own profile using getCoachReviews()")
                val coachReviewsResponse = reviewApiService.getCoachReviews(
                    bearerToken = "Bearer $token",
                    limit = 100 // Récupérer plus de reviews pour le profil
                )
                
                if (coachReviewsResponse.isSuccessful && coachReviewsResponse.body() != null) {
                    val apiCoachReviews: List<ApiCoachReviewDto> = coachReviewsResponse.body()!!.reviews
                    android.util.Log.d("CoachProfileDataSource", "✅ getCoachReviews() returned ${apiCoachReviews.size} reviews")
                    
                    apiCoachReviews.forEach { apiCoachReview ->
                        // Parser la date originale pour le tri
                        val createdAtInstant = try {
                            if (apiCoachReview.createdAt.isNotEmpty()) {
                                Instant.parse(apiCoachReview.createdAt)
                            } else {
                                Instant.now()
                            }
                        } catch (e: Exception) {
                            Instant.now()
                        }
                        
                        // Formater la date pour l'affichage
                        val formattedDate = try {
                            val localDate = createdAtInstant.atZone(ZoneId.systemDefault()).toLocalDate()
                            val today = java.time.LocalDate.now()
                            val daysAgo = java.time.temporal.ChronoUnit.DAYS.between(localDate, today)
                            when {
                                daysAgo == 0L -> "Today"
                                daysAgo == 1L -> "Yesterday"
                                daysAgo < 7L -> "$daysAgo days ago"
                                daysAgo < 30L -> "${daysAgo / 7} weeks ago"
                                daysAgo < 365L -> "${daysAgo / 30} months ago"
                                else -> "${daysAgo / 365} years ago"
                            }
                        } catch (e: Exception) {
                            "Recently"
                        }
                        
                        // ✅ Mapper ApiCoachReviewDto vers CoachReviewDto (data model)
                        allReviewsWithDates.add(
                            CoachReviewDto(
                                id = apiCoachReview.getReviewId(),
                                reviewerName = apiCoachReview.userName ?: "Anonymous",
                                reviewerAvatar = apiCoachReview.userAvatar ?: "",
                                rating = apiCoachReview.rating,
                                comment = apiCoachReview.comment ?: "",
                                date = formattedDate
                            ) to createdAtInstant
                        )
                        
                        totalRating += apiCoachReview.rating
                        reviewCount++
                    }
                } else {
                    android.util.Log.w("CoachProfileDataSource", "getCoachReviews() failed: ${coachReviewsResponse.code()}")
                }
            } else {
                // ✅ Si c'est le profil d'un autre coach, utiliser le fallback : récupérer tous les reviews et vérifier chaque activité
                android.util.Log.d("CoachProfileDataSource", "Fetching reviews for other coach using fallback method")
                
                // Récupérer toutes les activités publiques et vérifier si elles sont créées par ce coach
                val allActivitiesResponse = activityApiService.getActivities(visibility = "public")
                
                if (allActivitiesResponse.isSuccessful && allActivitiesResponse.body() != null) {
                    val coachActivities = allActivitiesResponse.body()!!
                        .filter { activity ->
                            // Vérifier si l'activité est créée par ce coach
                            val activityCreatorId = activity.getCreatorId()
                            activityCreatorId == coachId && 
                            activity.isCompleted == true && 
                            activity.price != null && 
                            activity.price > 0
                        }
                    
                    android.util.Log.d("CoachProfileDataSource", "Found ${coachActivities.size} completed coach activities for coach $coachId")
                    
                    // Pour chaque activité, récupérer les reviews
                    for (activity in coachActivities) {
                        try {
                            val activityId = activity.getActivityId()
                            val reviewsResponse = reviewApiService.getActivityReviews(
                                bearerToken = "Bearer $token",
                                activityId = activityId
                            )
                            
                            if (reviewsResponse.isSuccessful && reviewsResponse.body() != null) {
                                val activityReviews = reviewsResponse.body()!!.reviews
                                
                                activityReviews.forEach { reviewWithUser ->
                                    val createdAtInstant = try {
                                        if (reviewWithUser.createdAt.isNotEmpty()) {
                                            Instant.parse(reviewWithUser.createdAt)
                                        } else {
                                            Instant.now()
                                        }
                                    } catch (e: Exception) {
                                        Instant.now()
                                    }
                                    
                                    val formattedDate = try {
                                        val localDate = createdAtInstant.atZone(ZoneId.systemDefault()).toLocalDate()
                                        val today = java.time.LocalDate.now()
                                        val daysAgo = java.time.temporal.ChronoUnit.DAYS.between(localDate, today)
                                        when {
                                            daysAgo == 0L -> "Today"
                                            daysAgo == 1L -> "Yesterday"
                                            daysAgo < 7L -> "$daysAgo days ago"
                                            daysAgo < 30L -> "${daysAgo / 7} weeks ago"
                                            daysAgo < 365L -> "${daysAgo / 30} months ago"
                                            else -> "${daysAgo / 365} years ago"
                                        }
                                    } catch (e: Exception) {
                                        "Recently"
                                    }
                                    
                                    val userName = reviewWithUser.userId.name
                                    val userAvatar = reviewWithUser.userId.profileImageUrl ?: ""
                                    
                                    allReviewsWithDates.add(
                                        CoachReviewDto(
                                            id = reviewWithUser.getReviewId(),
                                            reviewerName = userName,
                                            reviewerAvatar = userAvatar,
                                            rating = reviewWithUser.rating,
                                            comment = reviewWithUser.comment ?: "",
                                            date = formattedDate
                                        ) to createdAtInstant
                                    )
                                    
                                    totalRating += reviewWithUser.rating
                                    reviewCount++
                                }
                            }
                        } catch (e: Exception) {
                            android.util.Log.w("CoachProfileDataSource", "Failed to fetch reviews for activity ${activity.getActivityId()}: ${e.message}")
                        }
                    }
                }
            }
        } catch (e: Exception) {
            android.util.Log.w("CoachProfileDataSource", "Failed to fetch reviews: ${e.message}")
        }
        
        // Calculer le rating moyen
        val averageRating = if (reviewCount > 0) totalRating / reviewCount else 0.0
        
        // Trier les reviews par date (plus récentes en premier) en utilisant la date originale
        val sortedReviews = allReviewsWithDates
            .sortedByDescending { it.second } // Trier par date décroissante (plus récentes en premier)
            .map { it.first } // Extraire seulement les CoachReviewDto
        
        return CoachProfileDto(
            id = userProfile.id ?: userProfile._id ?: coachId,
            name = userProfile.name ?: "Unknown",
            avatarUrl = userProfile.profileImageUrl ?: "",
            coverImageUrl = userProfile.profileImageThumbnailUrl ?: "",
            isVerified = userProfile.isCoachVerified ?: false,
            rating = averageRating,
            reviewsCount = reviewCount,
            location = userProfile.location ?: "Unknown",
            sessionsCount = sessions.size,
            followersCount = followersCount,
            experience = experienceYears,
            bio = userProfile.about ?: userProfile.coachVerificationData?.coachName ?: "No bio available",
            specializations = userProfile.sportsInterests ?: emptyList(),
            certifications = emptyList(), // TODO: Récupérer depuis l'API si disponible
            sessions = sessions,
            reviews = sortedReviews
        )
    }
}
