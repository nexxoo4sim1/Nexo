package com.example.damandroid.data.datasource

import com.example.damandroid.api.RetrofitClient
import com.example.damandroid.auth.UserSession
import com.example.damandroid.data.model.EventAgendaItemDto
import com.example.damandroid.data.model.EventAttendeeDto
import com.example.damandroid.data.model.EventDetailsDto
import com.example.damandroid.data.model.EventFaqDto
import com.example.damandroid.data.model.EventHostDto
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class EventDetailsRemoteDataSourceImpl : EventDetailsRemoteDataSource {
    
    private val activityApiService = RetrofitClient.activityApiService
    private val userApiService = RetrofitClient.userApiService
    
    override suspend fun fetchEventDetails(eventId: String): EventDetailsDto {
        // Récupérer l'activité depuis l'API
        val activityResponse = activityApiService.getActivity(eventId)
        
        if (!activityResponse.isSuccessful || activityResponse.body() == null) {
            throw Exception("Failed to fetch activity: ${activityResponse.code()}")
        }
        
        val activity = activityResponse.body()!!
        val creator = activity.getCreator()
        
        // Récupérer les informations complètes du coach (créateur)
        var coachName = creator?.name ?: "Unknown"
        var coachAvatar = creator?.profileImageUrl ?: ""
        var coachRating = 0.0
        var coachReviewsCount = 0
        var isCoachVerified = false
        
        val creatorId = creator?.getCreatorId()
        if (creatorId != null && creatorId.isNotEmpty()) {
            try {
                val token = UserSession.token
                if (token != null) {
                    val userProfileResponse = userApiService.getUserProfileById(
                        bearerToken = "Bearer $token",
                        userId = creatorId
                    )
                    
                    if (userProfileResponse.isSuccessful && userProfileResponse.body() != null) {
                        val userProfile = userProfileResponse.body()!!
                        coachName = userProfile.name ?: coachName
                        coachAvatar = userProfile.profileImageUrl ?: coachAvatar
                        coachRating = userProfile.rating ?: 0.0
                        isCoachVerified = userProfile.isCoachVerified ?: false
                        // Pour reviewsCount, on peut utiliser une valeur par défaut ou calculer depuis les données
                        coachReviewsCount = 0 // TODO: Récupérer depuis l'API si disponible
                    }
                }
            } catch (e: Exception) {
                android.util.Log.w("EventDetailsDataSource", "Failed to fetch coach profile: ${e.message}")
                // Continuer avec les données de base de l'activité
            }
        }
        
        // Formater la date
        val formattedDate = try {
            if (activity.date.isNotEmpty()) {
                val instant = Instant.parse(activity.date)
                val localDate = instant.atZone(ZoneId.systemDefault()).toLocalDate()
                val today = LocalDate.now()
                when {
                    localDate == today -> "Today"
                    localDate == today.plusDays(1) -> "Tomorrow"
                    else -> localDate.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH))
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
        
        // Formater le prix
        val formattedPrice = when {
            activity.price == null || activity.price == 0.0 -> "Free"
            else -> String.format(Locale.ENGLISH, "$%.2f", activity.price)
        }
        
        // ✅ Récupérer les participants en utilisant getActivityParticipants() puis enrichir avec les noms si nécessaire
        val attendees = mutableListOf<EventAttendeeDto>()
        try {
            val token = UserSession.token
            if (token != null) {
                val participantsResponse = activityApiService.getActivityParticipants(eventId)
                
                if (participantsResponse.isSuccessful && participantsResponse.body() != null) {
                    val participants = participantsResponse.body()!!.participants
                    android.util.Log.d("EventDetailsDataSource", "✅ getActivityParticipants() returned ${participants.size} participants")
                    
                    // ✅ Vérifier si les participants ont des noms, sinon les récupérer un par un
                    val participantsWithoutNames = participants.filter { it.name.isNullOrBlank() }
                    val participantsWithNames = participants.filter { !it.name.isNullOrBlank() }
                    
                    // Ajouter les participants qui ont déjà des noms
                    participantsWithNames.forEach { participant ->
                        attendees.add(
                            EventAttendeeDto(
                                id = participant.getParticipantId(),
                                name = participant.name!!,
                                avatarUrl = participant.profileImageUrl ?: ""
                            )
                        )
                    }
                    
                    // ✅ Récupérer les noms pour les participants qui n'en ont pas
                    if (participantsWithoutNames.isNotEmpty()) {
                        android.util.Log.d("EventDetailsDataSource", "Fetching names for ${participantsWithoutNames.size} participants without names")
                        for (participant in participantsWithoutNames) {
                            val participantId = participant.getParticipantId()
                            try {
                                val userProfileResponse = userApiService.getUserProfileById(
                                    bearerToken = "Bearer $token",
                                    userId = participantId
                                )
                                
                                if (userProfileResponse.isSuccessful && userProfileResponse.body() != null) {
                                    val userProfile = userProfileResponse.body()!!
                                    attendees.add(
                                        EventAttendeeDto(
                                            id = participantId,
                                            name = userProfile.name ?: "Participant ${participantId.takeLast(4)}",
                                            avatarUrl = userProfile.profileImageUrl ?: participant.profileImageUrl ?: ""
                                        )
                                    )
                                } else {
                                    // Si la récupération échoue, utiliser l'ID comme fallback
                                    attendees.add(
                                        EventAttendeeDto(
                                            id = participantId,
                                            name = if (participantId.length >= 4) "Participant ${participantId.takeLast(4)}" else "Participant",
                                            avatarUrl = participant.profileImageUrl ?: ""
                                        )
                                    )
                                }
                            } catch (e: Exception) {
                                android.util.Log.w("EventDetailsDataSource", "Failed to fetch name for participant $participantId: ${e.message}")
                                // Utiliser l'ID comme fallback
                                attendees.add(
                                    EventAttendeeDto(
                                        id = participantId,
                                        name = if (participantId.length >= 4) "Participant ${participantId.takeLast(4)}" else "Participant",
                                        avatarUrl = participant.profileImageUrl ?: ""
                                    )
                                )
                            }
                        }
                    }
                } else {
                    android.util.Log.w("EventDetailsDataSource", "getActivityParticipants() failed: ${participantsResponse.code()}")
                    // Fallback : utiliser participantIds si getActivityParticipants échoue
                    if (activity.participantIds != null && activity.participantIds.isNotEmpty()) {
                        android.util.Log.d("EventDetailsDataSource", "Using fallback: fetching participants one by one")
                        for (participantId in activity.participantIds.take(10)) {
                            try {
                                val participantResponse = userApiService.getUserProfileById(
                                    bearerToken = "Bearer $token",
                                    userId = participantId
                                )
                                
                                if (participantResponse.isSuccessful && participantResponse.body() != null) {
                                    val participant = participantResponse.body()!!
                                    attendees.add(
                                        EventAttendeeDto(
                                            id = participant.id ?: participant._id ?: participantId,
                                            name = participant.name ?: "Participant ${participantId.takeLast(4)}",
                                            avatarUrl = participant.profileImageUrl ?: ""
                                        )
                                    )
                                }
                            } catch (e: Exception) {
                                android.util.Log.w("EventDetailsDataSource", "Failed to fetch participant $participantId: ${e.message}")
                                // Utiliser un nom basé sur l'ID au lieu de "Unknown"
                                attendees.add(
                                    EventAttendeeDto(
                                        id = participantId,
                                        name = if (participantId.length >= 4) "Participant ${participantId.takeLast(4)}" else "Participant",
                                        avatarUrl = ""
                                    )
                                )
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            android.util.Log.w("EventDetailsDataSource", "Failed to fetch participants: ${e.message}")
            // En cas d'erreur, ne pas ajouter de participants "Unknown"
        }
        
        // Si aucun participant n'a été récupéré, utiliser une liste vide
        // (le design affichera "No participants yet" ou similaire)
        
        return EventDetailsDto(
            id = activity.getActivityId(),
            title = activity.title,
            description = activity.description ?: "Join us for an exciting session!",
            location = activity.location,
            date = formattedDate,
            time = formattedTime,
            price = formattedPrice,
            host = EventHostDto(
                name = coachName,
                avatarUrl = coachAvatar,
                rating = coachRating,
                reviewsCount = coachReviewsCount,
                isCoachVerified = isCoachVerified
            ),
            hostId = creatorId, // ID du créateur/coach
            sportType = activity.sportType,
            participants = activity.participants,
            level = activity.level,
            highlights = emptyList(), // TODO: Récupérer depuis l'API si disponible
            agenda = emptyList(), // TODO: Récupérer depuis l'API si disponible
            attendees = attendees,
            faqs = emptyList() // TODO: Récupérer depuis l'API si disponible
        )
    }
}

