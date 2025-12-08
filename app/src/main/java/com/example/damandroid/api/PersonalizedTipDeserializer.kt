package com.example.damandroid.api

import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.JsonParseException
import java.lang.reflect.Type

/**
 * Deserializer personnalisé pour PersonalizedTipDto
 * Gère le cas où l'ID peut être un nombre ou une string
 */
class PersonalizedTipDeserializer : JsonDeserializer<PersonalizedTipDto> {
    override fun deserialize(
        json: JsonElement?,
        typeOfT: Type?,
        context: JsonDeserializationContext?
    ): PersonalizedTipDto {
        val jsonObject = json?.asJsonObject ?: throw JsonParseException("Invalid JSON for PersonalizedTipDto")

        // Gérer l'ID qui peut être un nombre ou une string
        val id = when {
            jsonObject["id"].isJsonPrimitive -> {
                val idElement = jsonObject["id"]
                if (idElement.asJsonPrimitive.isNumber) {
                    idElement.asInt.toString()
                } else {
                    idElement.asString
                }
            }
            else -> throw JsonParseException("Invalid id format in PersonalizedTipDto")
        }

        val title = jsonObject["title"]?.asString ?: ""
        val description = jsonObject["description"]?.asString ?: ""
        val icon = jsonObject["icon"]?.asString ?: "💡"
        val category = jsonObject["category"]?.asString ?: "general"
        val priority = jsonObject["priority"]?.asString

        return PersonalizedTipDto(
            id = id,
            title = title,
            description = description,
            icon = icon,
            category = category,
            priority = priority
        )
    }
}

