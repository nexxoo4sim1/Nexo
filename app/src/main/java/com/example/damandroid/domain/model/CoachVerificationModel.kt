package com.example.damandroid.domain.model

/**
 * Modèle pour vérifier si un utilisateur est un coach
 * basé sur les données du formulaire de vérification et les documents/images envoyés
 */
data class CoachVerificationModel(
    // Données du formulaire
    val userType: String,
    val fullName: String,
    val about: String,
    val specialization: String,
    val yearsOfExperience: String,
    val certifications: String,
    val location: String,
    
    // Documents/images envoyés
    val documents: List<String>, // URLs ou chemins des documents/images
    
    // Résultat de la vérification
    val isCoach: Boolean,
    val confidenceScore: Double, // Score de confiance (0.0 à 1.0)
    val verificationReasons: List<String> // Raisons de la vérification
) {
    companion object {
        /**
         * Crée un modèle de vérification à partir des données de vérification
         * et analyse si l'utilisateur est un coach
         */
        fun fromVerificationData(
            verificationApplication: VerificationApplication,
            additionalData: CoachVerificationAdditionalData
        ): CoachVerificationModel {
            val userType = verificationApplication.userType.lowercase()
            val about = additionalData.about.lowercase()
            val specialization = additionalData.specialization.lowercase()
            val certifications = additionalData.certifications.lowercase()
            
            // Analyse des mots-clés pour déterminer si c'est un coach
            val coachKeywords = listOf(
                "coach", "trainer", "entraîneur", "instructeur",
                "fitness", "sport", "training", "certification",
                "nasm", "ace", "certified", "personal trainer"
            )
            
            val clubOwnerKeywords = listOf(
                "club", "owner", "propriétaire", "gym",
                "salle", "établissement", "business"
            )
            
            // Calcul du score de confiance
            var score = 0.0
            val reasons = mutableListOf<String>()
            
            // Vérification du type d'utilisateur
            val isCoachType = userType.contains("coach") || 
                             userType.contains("trainer") ||
                             userType.contains("entraîneur")
            
            if (isCoachType) {
                score += 0.3
                reasons.add("Type d'utilisateur: Coach/Trainer")
            }
            
            // Vérification de la spécialisation
            val hasSpecialization = specialization.isNotBlank()
            if (hasSpecialization) {
                score += 0.2
                reasons.add("Spécialisation fournie: $specialization")
            }
            
            // Vérification des certifications
            val hasCertifications = certifications.isNotBlank()
            if (hasCertifications) {
                score += 0.2
                reasons.add("Certifications fournies")
            }
            
            // Vérification de l'expérience
            val hasExperience = additionalData.yearsOfExperience.isNotBlank()
            if (hasExperience) {
                score += 0.1
                reasons.add("Années d'expérience: ${additionalData.yearsOfExperience}")
            }
            
            // Vérification des documents/images
            val hasDocuments = verificationApplication.documents.isNotEmpty()
            if (hasDocuments) {
                score += 0.2
                reasons.add("Documents de vérification fournis (${verificationApplication.documents.size})")
            }
            
            // Vérification du contenu de la description
            val aboutContainsCoachKeywords = coachKeywords.any { keyword ->
                about.contains(keyword) || specialization.contains(keyword)
            }
            
            if (aboutContainsCoachKeywords) {
                score += 0.1
                reasons.add("Description contient des mots-clés de coach")
            }
            
            // Vérification si c'est un propriétaire de club (pas un coach)
            val isClubOwner = clubOwnerKeywords.any { keyword ->
                userType.contains(keyword) || about.contains(keyword)
            }
            
            if (isClubOwner) {
                score -= 0.3
                reasons.add("Type détecté: Propriétaire de club (pas coach)")
            }
            
            // Normaliser le score entre 0.0 et 1.0
            val normalizedScore = score.coerceIn(0.0, 1.0)
            
            // Déterminer si c'est un coach (seuil: 0.5)
            val isCoach = normalizedScore >= 0.5 && !isClubOwner
            
            return CoachVerificationModel(
                userType = verificationApplication.userType,
                fullName = verificationApplication.fullName,
                about = additionalData.about,
                specialization = additionalData.specialization,
                yearsOfExperience = additionalData.yearsOfExperience,
                certifications = additionalData.certifications,
                location = additionalData.location,
                documents = verificationApplication.documents,
                isCoach = isCoach,
                confidenceScore = normalizedScore,
                verificationReasons = reasons
            )
        }
    }
}

/**
 * Données supplémentaires pour la vérification coach
 */
data class CoachVerificationAdditionalData(
    val about: String = "",
    val specialization: String = "",
    val yearsOfExperience: String = "",
    val certifications: String = "",
    val location: String = ""
)

