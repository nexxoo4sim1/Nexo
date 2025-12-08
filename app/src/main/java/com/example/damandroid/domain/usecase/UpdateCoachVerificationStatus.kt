package com.example.damandroid.domain.usecase

import com.example.damandroid.domain.repository.ProfileRepository

/**
 * Use case pour mettre à jour le statut de vérification coach dans MongoDB
 */
class UpdateCoachVerificationStatus(
    private val repository: ProfileRepository
) {
    suspend operator fun invoke(
        userId: String,
        isCoachVerified: Boolean,
        coachName: String,
        confidenceScore: Double,
        verificationReasons: List<String>
    ): Result<Unit> {
        return try {
            repository.updateCoachVerificationStatus(
                userId = userId,
                isCoachVerified = isCoachVerified,
                coachName = coachName,
                confidenceScore = confidenceScore,
                verificationReasons = verificationReasons
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

