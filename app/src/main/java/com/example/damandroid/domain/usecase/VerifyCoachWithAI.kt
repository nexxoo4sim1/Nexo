package com.example.damandroid.domain.usecase

import com.example.damandroid.api.CoachVerificationApiService
import com.example.damandroid.api.CoachVerificationAIRequest
import com.example.damandroid.api.CoachVerificationAIResponse
import com.example.damandroid.domain.model.CoachVerificationAdditionalData
import com.example.damandroid.domain.model.VerificationApplication
import retrofit2.HttpException
import java.io.IOException

/**
 * Use case pour vérifier si un utilisateur est un coach
 * en utilisant l'IA (ChatGPT) pour analyser les données et images
 */
class VerifyCoachWithAI(
    private val apiService: CoachVerificationApiService
) {
    
    /**
     * Vérifie si un utilisateur est un coach en utilisant ChatGPT
     * pour analyser les données du formulaire et les documents/images
     * 
     * @param verificationApplication Les données de vérification
     * @param additionalData Les données supplémentaires
     * @return Le résultat de la vérification avec l'analyse AI
     */
    suspend operator fun invoke(
        verificationApplication: VerificationApplication,
        additionalData: CoachVerificationAdditionalData
    ): Result<CoachVerificationAIResponse> {
        return try {
            val request = CoachVerificationAIRequest(
                userType = verificationApplication.userType,
                fullName = verificationApplication.fullName,
                email = verificationApplication.email,
                about = additionalData.about,
                specialization = additionalData.specialization,
                yearsOfExperience = additionalData.yearsOfExperience,
                certifications = additionalData.certifications,
                location = additionalData.location,
                documents = verificationApplication.documents,
                note = verificationApplication.note
            )
            
            val response = apiService.verifyCoachWithAI(request)
            
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                val errorMessage = response.errorBody()?.string() 
                    ?: "Erreur lors de la vérification"
                Result.failure(Exception(errorMessage))
            }
        } catch (e: HttpException) {
            // Parser le message d'erreur du backend
            val errorMessage = try {
                val errorBody = e.response()?.errorBody()?.string()
                if (errorBody != null) {
                    // Essayer de parser le JSON d'erreur
                    val json = org.json.JSONObject(errorBody)
                    val messages = json.optJSONArray("message")
                    if (messages != null && messages.length() > 0) {
                        // Prendre le premier message d'erreur
                        messages.getString(0)
                    } else {
                        json.optString("message", "Erreur lors de la vérification")
                    }
                } else {
                    "Erreur HTTP: ${e.code()}"
                }
            } catch (parseError: Exception) {
                "Erreur lors de la vérification: ${e.message}"
            }
            Result.failure(Exception(errorMessage))
        } catch (e: IOException) {
            Result.failure(Exception("Erreur réseau: ${e.message}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

