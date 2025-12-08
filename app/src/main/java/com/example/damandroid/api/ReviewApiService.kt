package com.example.damandroid.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Service API pour gérer les reviews d'activités
 */
interface ReviewApiService {
    
    /**
     * Créer un review pour une activité
     * POST /reviews
     */
    @POST("reviews")
    suspend fun createReview(
        @Header("Authorization") bearerToken: String,
        @Body request: CreateReviewRequest
    ): Response<ReviewResponse>
    
    /**
     * Récupérer les reviews d'une activité
     * GET /reviews/activity/:activityId
     */
    @GET("reviews/activity/{activityId}")
    suspend fun getActivityReviews(
        @Header("Authorization") bearerToken: String,
        @Path("activityId") activityId: String
    ): Response<ActivityReviewsResponse>
    
    /**
     * Récupérer les reviews reçus par le coach
     * GET /reviews/coach?limit=50
     */
    @GET("reviews/coach")
    suspend fun getCoachReviews(
        @Header("Authorization") bearerToken: String,
        @Query("limit") limit: Int = 50
    ): Response<CoachReviewsResponse>
}

/**
 * Requête pour créer un review
 */
data class CreateReviewRequest(
    val activityId: String,
    val rating: Int, // 1-5 étoiles
    val comment: String? = null // Commentaire optionnel
)

/**
 * Réponse de création de review
 */
data class ReviewResponse(
    val success: Boolean,
    val message: String,
    val review: ReviewDto?
)

/**
 * DTO pour un review (version simple)
 */
data class ReviewDto(
    val _id: String,
    val id: String? = null,
    val activityId: String,
    val userId: String,
    val userName: String? = null,
    val userAvatar: String? = null,
    val rating: Int,
    val comment: String? = null,
    val createdAt: String
) {
    fun getReviewId(): String = id ?: _id
}

/**
 * Info utilisateur dans un review
 */
data class ReviewUserInfo(
    val _id: String,
    val id: String? = null,
    val name: String,
    val profileImageUrl: String? = null
) {
    fun getUserId(): String = id ?: _id
}

/**
 * Review avec informations utilisateur complètes (pour ActivityReviewsResponse)
 */
data class ReviewWithUser(
    val _id: String,
    val id: String? = null,
    val activityId: String,
    val userId: ReviewUserInfo, // ✅ Objet UserInfo selon le guide
    val rating: Int,
    val comment: String? = null,
    val createdAt: String
) {
    fun getReviewId(): String = id ?: _id
}

/**
 * Réponse pour les reviews d'une activité
 * ✅ Selon le guide : reviews contient ReviewWithUser avec userId comme objet
 */
data class ActivityReviewsResponse(
    val reviews: List<ReviewWithUser>,
    val averageRating: Double,
    val totalReviews: Int
)

/**
 * ✅ Compatibilité : ReviewDto peut aussi être utilisé pour les cas simples
 * (lorsque userId est une string au lieu d'un objet)
 */

/**
 * Réponse pour les reviews du coach
 */
data class CoachReviewsResponse(
    val reviews: List<CoachReviewDto>,
    val averageRating: Double,
    val totalReviews: Int
)

/**
 * DTO pour un review de coach (avec info activité)
 */
data class CoachReviewDto(
    val _id: String,
    val id: String? = null,
    val activityId: String,
    val activityTitle: String? = null,
    val userId: String,
    val userName: String? = null,
    val userAvatar: String? = null,
    val rating: Int,
    val comment: String? = null,
    val createdAt: String
) {
    fun getReviewId(): String = id ?: _id
}

