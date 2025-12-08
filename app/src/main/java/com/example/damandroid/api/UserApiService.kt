package com.example.damandroid.api

import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path

interface UserApiService {
    @GET("users/profile")
    suspend fun getProfile(
        @Header("Authorization") bearerToken: String
    ): Response<UserResponseDto>

    @GET("users/{id}/profile")
    suspend fun getUserProfileById(
        @Header("Authorization") bearerToken: String,
        @Path("id") userId: String
    ): Response<UserResponseDto>

    @PATCH("users/{id}")
    suspend fun updateProfile(
        @Header("Authorization") bearerToken: String,
        @Path("id") userId: String,
        @Body body: UpdateProfileRequestDto
    ): Response<UserResponseDto>

    @Multipart
    @PATCH("users/{id}/profile-image")
    suspend fun uploadProfileImage(
        @Header("Authorization") bearerToken: String,
        @Path("id") userId: String,
        @Part image: MultipartBody.Part
    ): Response<UserResponseDto>

    @PATCH("users/{id}/change-password")
    suspend fun changePassword(
        @Header("Authorization") bearerToken: String,
        @Path("id") userId: String,
        @Body body: ChangePasswordRequestDto
    ): Response<MessageResponse>
    
    @PATCH("users/{id}/coach-verification")
    suspend fun updateCoachVerificationStatus(
        @Header("Authorization") bearerToken: String,
        @Path("id") userId: String,
        @Body body: CoachVerificationStatusDto
    ): Response<UserResponseDto>
    
    @POST("users/{id}/follow")
    suspend fun followUser(
        @Header("Authorization") bearerToken: String,
        @Path("id") userId: String
    ): Response<MessageResponse>
    
    @POST("users/{id}/unfollow")
    suspend fun unfollowUser(
        @Header("Authorization") bearerToken: String,
        @Path("id") userId: String
    ): Response<MessageResponse>
    
    @GET("users/{id}/is-following")
    suspend fun isFollowing(
        @Header("Authorization") bearerToken: String,
        @Path("id") userId: String
    ): Response<IsFollowingResponse>
}

data class UpdateProfileRequestDto(
    val name: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val dateOfBirth: String? = null,
    val location: String? = null,
    val about: String? = null,
    val sportsInterests: List<String>? = null,
    val profileImageUrl: String? = null
)

data class UserResponseDto(
    val id: String? = null,
    val _id: String? = null,
    val email: String? = null,
    val name: String? = null,
    val location: String? = null,
    val isEmailVerified: Boolean? = null,
    val isCoachVerified: Boolean? = null,
    val coachVerificationData: CoachVerificationDataDto? = null,
    val phone: String? = null,
    val dateOfBirth: String? = null,
    val about: String? = null,
    val sportsInterests: List<String>? = null,
    val profileImageUrl: String? = null,
    val profileImageThumbnailUrl: String? = null,
    val profileImageDeleteUrl: String? = null,
    // Statistics from backend (can be in stats object or directly)
    val sessionsJoined: Int? = null,
    val sessionsHosted: Int? = null,
    val followers: Int? = null,
    val following: Int? = null,
    val rating: Double? = null,
    // Stats object from backend (nested structure)
    val stats: UserStatsDto? = null
)

data class UserStatsDto(
    val sessionsJoined: Int? = null,
    val sessionsHosted: Int? = null,
    val followers: Int? = null,
    val following: Int? = null,
    val favoriteSports: List<String>? = null
)

data class CoachVerificationStatusDto(
    val isCoachVerified: Boolean,
    val coachName: String? = null,
    val confidenceScore: Double? = null,
    val verificationReasons: List<String>? = null
)

data class CoachVerificationDataDto(
    val coachName: String? = null,
    val confidenceScore: Double? = null,
    val verificationReasons: List<String>? = null,
    val yearsOfExperience: String? = null // Années d'expérience stockées directement
)

data class ChangePasswordRequestDto(
    val currentPassword: String,
    val newPassword: String
)

data class IsFollowingResponse(
    val isFollowing: Boolean
)
