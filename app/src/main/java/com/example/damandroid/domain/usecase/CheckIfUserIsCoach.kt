package com.example.damandroid.domain.usecase

import com.example.damandroid.domain.repository.CoachProfileRepository

/**
 * Use case pour vérifier si un utilisateur est un coach
 * en tentant de récupérer son profil coach.
 * 
 * @param repository Le repository pour accéder aux profils coach
 */
class CheckIfUserIsCoach(
    private val repository: CoachProfileRepository
) {
    /**
     * Vérifie si un utilisateur est un coach en tentant de récupérer son profil coach.
     * 
     * @param userId L'ID de l'utilisateur à vérifier
     * @return true si l'utilisateur a un profil coach, false sinon
     */
    suspend operator fun invoke(userId: String): Boolean {
        return try {
            // Tenter de récupérer le profil coach
            repository.getCoachProfile(userId)
            // Si on arrive ici, le profil existe, donc c'est un coach
            true
        } catch (e: Exception) {
            // Si une exception est levée (404, etc.), ce n'est pas un coach
            false
        }
    }
}

