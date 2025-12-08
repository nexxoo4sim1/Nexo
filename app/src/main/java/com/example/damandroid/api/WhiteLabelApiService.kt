package com.example.damandroid.api

import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.*

/**
 * Interface Retrofit pour les endpoints White Label Solution
 */
interface WhiteLabelApiService {
    
    /**
     * GET /white-label
     * Récupère la configuration White Label de l'utilisateur
     */
    @GET("white-label")
    suspend fun getMyWhiteLabel(): Response<WhiteLabelResponseDto>
    
    /**
     * POST /white-label
     * Crée ou met à jour la configuration White Label
     */
    @POST("white-label")
    suspend fun createOrUpdateWhiteLabel(
        @Body request: CreateWhiteLabelRequest
    ): Response<WhiteLabelResponseDto>
    
    /**
     * PUT /white-label
     * Met à jour la configuration White Label
     */
    @PUT("white-label")
    suspend fun updateWhiteLabel(
        @Body request: UpdateWhiteLabelRequest
    ): Response<WhiteLabelResponseDto>
    
    /**
     * PUT /white-label/toggle
     * Active ou désactive White Label
     */
    @PUT("white-label/toggle")
    suspend fun toggleWhiteLabel(
        @Body request: ToggleWhiteLabelRequest
    ): Response<WhiteLabelResponseDto>
    
    /**
     * GET /white-label/css
     * Récupère le CSS personnalisé
     */
    @GET("white-label/css")
    suspend fun getCustomCSS(): Response<CustomCSSResponse>
    
    /**
     * POST /white-label/logo
     * Upload le logo personnalisé
     */
    @Multipart
    @POST("white-label/logo")
    suspend fun uploadLogo(
        @Part logo: MultipartBody.Part
    ): Response<WhiteLabelResponseDto>
    
    /**
     * GET /white-label/preview
     * Récupère un aperçu de la configuration
     */
    @GET("white-label/preview")
    suspend fun getPreview(): Response<WhiteLabelPreviewResponse>
    
    /**
     * DELETE /white-label
     * Supprime la configuration White Label
     */
    @DELETE("white-label")
    suspend fun deleteWhiteLabel(): Response<MessageResponse>
}

/**
 * Request pour créer White Label
 */
data class CreateWhiteLabelRequest(
    val logoUrl: String? = null,
    val primaryColor: String? = null,
    val secondaryColor: String? = null,
    val accentColor: String? = null,
    val fontFamily: String? = null,
    val companyName: String? = null,
    val companyEmail: String? = null,
    val customDomain: String? = null,
    val hideNexoBranding: Boolean? = null,
    val footerText: String? = null,
    val emailFromName: String? = null,
    val emailFromAddress: String? = null
)

/**
 * Request pour mettre à jour White Label
 */
data class UpdateWhiteLabelRequest(
    val logoUrl: String? = null,
    val primaryColor: String? = null,
    val secondaryColor: String? = null,
    val accentColor: String? = null,
    val fontFamily: String? = null,
    val companyName: String? = null,
    val companyEmail: String? = null,
    val customDomain: String? = null,
    val hideNexoBranding: Boolean? = null,
    val footerText: String? = null,
    val emailFromName: String? = null,
    val emailFromAddress: String? = null,
    val enabled: Boolean? = null
)

/**
 * Request pour activer/désactiver White Label
 */
data class ToggleWhiteLabelRequest(
    val enabled: Boolean
)

/**
 * Response White Label
 */
data class WhiteLabelResponseDto(
    val id: String,
    val userId: String,
    val enabled: Boolean,
    val logoUrl: String? = null,
    val primaryColor: String,
    val secondaryColor: String,
    val accentColor: String,
    val fontFamily: String,
    val companyName: String? = null,
    val companyEmail: String? = null,
    val customDomain: String? = null,
    val hideNexoBranding: Boolean,
    val footerText: String? = null,
    val emailFromName: String? = null,
    val emailFromAddress: String? = null,
    val activatedAt: String? = null,
    val expiresAt: String? = null,
    val createdAt: String,
    val updatedAt: String
)

/**
 * Response CSS personnalisé
 */
data class CustomCSSResponse(
    val css: String
)

/**
 * Response Preview
 */
data class WhiteLabelPreviewResponse(
    val whiteLabel: WhiteLabelResponseDto? = null,
    val previewCSS: String,
    val previewHTML: String
)

