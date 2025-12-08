package com.example.damandroid.data.local

import android.content.Context
import android.content.SharedPreferences

/**
 * Store pour persister l'état de vérification du coach
 */
class CoachVerificationStore(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(
        "coach_verification_prefs",
        Context.MODE_PRIVATE
    )

    companion object {
        private const val KEY_IS_VERIFIED = "is_coach_verified"
        private const val KEY_COACH_NAME = "coach_name"
        private const val KEY_CONFIDENCE_SCORE = "confidence_score"
        private const val KEY_VERIFICATION_REASONS = "verification_reasons"
    }

    /**
     * Sauvegarde l'état de vérification du coach
     */
    fun saveVerificationStatus(
        isVerified: Boolean,
        coachName: String,
        confidenceScore: Double,
        verificationReasons: List<String>
    ) {
        prefs.edit().apply {
            putBoolean(KEY_IS_VERIFIED, isVerified)
            putString(KEY_COACH_NAME, coachName)
            putFloat(KEY_CONFIDENCE_SCORE, confidenceScore.toFloat())
            putStringSet(KEY_VERIFICATION_REASONS, verificationReasons.toSet())
            apply()
        }
    }

    /**
     * Récupère l'état de vérification
     */
    fun isCoachVerified(): Boolean {
        return prefs.getBoolean(KEY_IS_VERIFIED, false)
    }

    /**
     * Récupère le nom du coach
     */
    fun getCoachName(): String {
        return prefs.getString(KEY_COACH_NAME, "") ?: ""
    }

    /**
     * Récupère le score de confiance
     */
    fun getConfidenceScore(): Double {
        return prefs.getFloat(KEY_CONFIDENCE_SCORE, 0f).toDouble()
    }

    /**
     * Récupère les raisons de vérification
     */
    fun getVerificationReasons(): List<String> {
        val reasonsSet = prefs.getStringSet(KEY_VERIFICATION_REASONS, emptySet())
        return reasonsSet?.toList() ?: emptyList()
    }

    /**
     * Récupère toutes les données de vérification
     */
    data class VerificationData(
        val isVerified: Boolean,
        val coachName: String,
        val confidenceScore: Double,
        val verificationReasons: List<String>
    )

    fun getVerificationData(): VerificationData? {
        return if (isCoachVerified()) {
            VerificationData(
                isVerified = true,
                coachName = getCoachName(),
                confidenceScore = getConfidenceScore(),
                verificationReasons = getVerificationReasons()
            )
        } else {
            null
        }
    }

    /**
     * Efface l'état de vérification (pour logout ou reset)
     */
    fun clearVerificationStatus() {
        prefs.edit().apply {
            remove(KEY_IS_VERIFIED)
            remove(KEY_COACH_NAME)
            remove(KEY_CONFIDENCE_SCORE)
            remove(KEY_VERIFICATION_REASONS)
            apply()
        }
    }
}

