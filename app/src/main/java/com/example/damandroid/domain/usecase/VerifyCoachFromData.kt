package com.example.damandroid.domain.usecase

import com.example.damandroid.domain.model.CoachVerificationModel
import com.example.damandroid.domain.model.CoachVerificationAdditionalData
import com.example.damandroid.domain.model.VerificationApplication

/**
 * Use case pour vérifier si un utilisateur est un coach
 * en analysant les données du formulaire de vérification et les documents/images
 */
class VerifyCoachFromData {
    
    /**
     * Vérifie si un utilisateur est un coach en analysant:
     * - Les données remplies dans le formulaire
     * - Les documents/images envoyés pour vérification
     * 
     * @param verificationApplication Les données de vérification
     * @param additionalData Les données supplémentaires (about, specialization, etc.)
     * @return Le modèle de vérification avec le résultat
     */
    suspend operator fun invoke(
        verificationApplication: VerificationApplication,
        additionalData: CoachVerificationAdditionalData
    ): CoachVerificationModel {
        // Utiliser le modèle pour analyser les données
        return CoachVerificationModel.fromVerificationData(
            verificationApplication = verificationApplication,
            additionalData = additionalData
        )
    }
}

