package com.example.damandroid.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * Interface Retrofit pour la vérification coach avec AI (ChatGPT)
 */
interface CoachVerificationApiService {
    
    /**
     * Vérifie si un utilisateur est un coach en utilisant l'IA
     * pour analyser les données du formulaire et les images/documents
     * POST /coach-verification/verify-with-ai
     * 
     * Nécessite authentification JWT
     */
    @POST("coach-verification/verify-with-ai")
    suspend fun verifyCoachWithAI(
        @Body request: CoachVerificationAIRequest
    ): Response<CoachVerificationAIResponse>
}

/**
 * Requête pour la vérification coach avec AI
 */
data class CoachVerificationAIRequest(
    val userType: String,
    val fullName: String,
    val email: String,
    val about: String,
    val specialization: String,
    val yearsOfExperience: String,
    val certifications: String,
    val location: String,
    val documents: List<String>, // URLs des images/documents
    val note: String? = null
)

/**
 * Réponse de la vérification AI
 */
data class CoachVerificationAIResponse(
    val isCoach: Boolean,
    val confidenceScore: Double, // 0.0 à 1.0
    val verificationReasons: List<String>,
    val aiAnalysis: String? = null, // Analyse détaillée de l'IA
    val documentAnalysis: DocumentAnalysisResult? = null
)

/**
 * Résultat de l'analyse des documents/images
 */
data class DocumentAnalysisResult(
    val documentsVerified: Int,
    val totalDocuments: Int,
    val documentTypes: List<String>, // "certification", "id", "license", etc.
    val isValid: Boolean
)

