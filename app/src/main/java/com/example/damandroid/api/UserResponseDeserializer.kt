package com.example.damandroid.api

import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import java.lang.reflect.Type

class UserResponseDeserializer : JsonDeserializer<UserResponseDto> {
    override fun deserialize(
        json: JsonElement?,
        typeOfT: Type?,
        context: JsonDeserializationContext?
    ): UserResponseDto {
        if (json == null || !json.isJsonObject) {
            throw IllegalArgumentException("Expected JSON object")
        }

        val jsonObject = json.asJsonObject

        // Helper function to safely get Int or Array size
        fun getFollowersCount(): Int? {
            val followersElement = jsonObject.get("followers")
            return when {
                followersElement == null || followersElement.isJsonNull -> null
                followersElement.isJsonArray -> {
                    // Si c'est un tableau, retourner la taille du tableau
                    followersElement.asJsonArray.size()
                }
                followersElement.isJsonPrimitive && followersElement.asJsonPrimitive.isNumber -> {
                    // Si c'est un nombre, le retourner directement
                    followersElement.asInt
                }
                else -> null
            }
        }

        fun getFollowingCount(): Int? {
            val followingElement = jsonObject.get("following")
            return when {
                followingElement == null || followingElement.isJsonNull -> null
                followingElement.isJsonArray -> {
                    // Si c'est un tableau, retourner la taille du tableau
                    followingElement.asJsonArray.size()
                }
                followingElement.isJsonPrimitive && followingElement.asJsonPrimitive.isNumber -> {
                    // Si c'est un nombre, le retourner directement
                    followingElement.asInt
                }
                else -> null
            }
        }

        // Gérer stats object
        val statsObject = jsonObject.get("stats")?.takeIf { it.isJsonObject }?.asJsonObject
        val statsFollowers = statsObject?.get("followers")?.let { element ->
            when {
                element.isJsonArray -> element.asJsonArray.size()
                element.isJsonPrimitive && element.asJsonPrimitive.isNumber -> element.asInt
                else -> null
            }
        }
        val statsFollowing = statsObject?.get("following")?.let { element ->
            when {
                element.isJsonArray -> element.asJsonArray.size()
                element.isJsonPrimitive && element.asJsonPrimitive.isNumber -> element.asInt
                else -> null
            }
        }

        // ✅ Helper function pour extraire une String en gérant JsonNull
        fun JsonElement?.getStringOrNull(): String? {
            return when {
                this == null -> null
                this.isJsonNull -> null
                this.isJsonPrimitive -> this.asString.takeIf { it.isNotBlank() && it != "null" && it != "JsonNull" }
                else -> null
            }
        }
        
        return UserResponseDto(
            id = jsonObject.get("id").getStringOrNull() ?: jsonObject.get("_id").getStringOrNull(),
            _id = jsonObject.get("_id").getStringOrNull(),
            email = jsonObject.get("email").getStringOrNull(),
            name = jsonObject.get("name").getStringOrNull(),
            location = jsonObject.get("location").getStringOrNull(),
            isEmailVerified = jsonObject.get("isEmailVerified")?.takeIf { !it.isJsonNull }?.asBoolean,
            isCoachVerified = jsonObject.get("isCoachVerified")?.takeIf { !it.isJsonNull }?.asBoolean,
            coachVerificationData = jsonObject.get("coachVerificationData")?.let { element ->
                if (element.isJsonObject) {
                    val coachData = element.asJsonObject
                    CoachVerificationDataDto(
                        coachName = coachData.get("coachName").getStringOrNull(),
                        confidenceScore = coachData.get("confidenceScore")?.takeIf { !it.isJsonNull }?.asDouble,
                        verificationReasons = coachData.get("verificationReasons")?.takeIf { it.isJsonArray }
                            ?.asJsonArray?.mapNotNull { it.getStringOrNull() }?.toList()
                    )
                } else null
            },
            phone = jsonObject.get("phone").getStringOrNull(),
            dateOfBirth = jsonObject.get("dateOfBirth").getStringOrNull(),
            about = jsonObject.get("about").getStringOrNull() ?: jsonObject.get("bio").getStringOrNull(),
            sportsInterests = jsonObject.get("sportsInterests")?.takeIf { it.isJsonArray }
                ?.asJsonArray?.mapNotNull { it.getStringOrNull() }?.toList(),
            profileImageUrl = jsonObject.get("profileImageUrl").getStringOrNull()
                ?: jsonObject.get("avatarUrl").getStringOrNull(),
            profileImageThumbnailUrl = jsonObject.get("profileImageThumbnailUrl").getStringOrNull(),
            profileImageDeleteUrl = jsonObject.get("profileImageDeleteUrl").getStringOrNull(),
            sessionsJoined = jsonObject.get("sessionsJoined")?.asInt
                ?: statsObject?.get("sessionsJoined")?.asInt,
            sessionsHosted = jsonObject.get("sessionsHosted")?.asInt
                ?: statsObject?.get("sessionsHosted")?.asInt,
            followers = getFollowersCount() ?: statsFollowers,
            following = getFollowingCount() ?: statsFollowing,
            rating = jsonObject.get("rating")?.asDouble,
            stats = statsObject?.let { stats ->
                UserStatsDto(
                    sessionsJoined = stats.get("sessionsJoined")?.asInt,
                    sessionsHosted = stats.get("sessionsHosted")?.asInt,
                    followers = statsFollowers,
                    following = statsFollowing,
                    favoriteSports = stats.get("favoriteSports")?.takeIf { it.isJsonArray }
                        ?.asJsonArray?.map { it.asString }?.toList()
                )
            }
        )
    }
}

