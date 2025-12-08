package com.example.damandroid.api

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface OpenWeatherService {
    @GET("geo/1.0/direct")
    suspend fun searchCities(
        @Query("q") query: String,
        @Query("limit") limit: Int = 5,
        @Query("appid") apiKey: String = "c9a2402841b01ace6e45f2b61194c78a"
    ): Response<List<CityLocation>>
    
    /**
     * Récupère la météo actuelle par coordonnées GPS
     * @param lat Latitude
     * @param lon Longitude
     * @param appid Clé API OpenWeather
     * @param units Unité de température (metric pour Celsius, imperial pour Fahrenheit)
     * @param lang Langue de la réponse (fr pour français)
     */
    @GET("data/2.5/weather")
    suspend fun getCurrentWeather(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("appid") appid: String = "c9a2402841b01ace6e45f2b61194c78a",
        @Query("units") units: String = "metric",
        @Query("lang") lang: String = "fr"
    ): Response<WeatherResponse>
}

data class CityLocation(
    val name: String,
    val local_names: Map<String, String>? = null,
    val lat: Double,
    val lon: Double,
    val country: String,
    val state: String? = null
) {
    fun getDisplayName(): String {
        return if (state != null) {
            "$name, $state, $country"
        } else {
            "$name, $country"
        }
    }
}

/**
 * Réponse de l'API OpenWeather pour la météo actuelle
 */
data class WeatherResponse(
    val coord: Coordinates,
    val weather: List<WeatherCondition>,
    val main: MainWeather,
    val wind: Wind? = null,
    val clouds: Clouds? = null,
    val name: String, // Nom de la ville
    val sys: Sys? = null
) {
    fun getTemperature(): String {
        val temp = main.temp.toInt()
        return "${temp}°C"
    }
    
    fun getDescription(): String {
        val desc = weather.firstOrNull()?.description ?: return ""
        return if (desc.isNotEmpty()) {
            desc[0].uppercaseChar() + desc.substring(1)
        } else {
            desc
        }
    }
    
    fun getIconEmoji(): String {
        // Convertir l'icône OpenWeather en emoji
        val icon = weather.firstOrNull()?.icon ?: return "☀️"
        return when {
            icon.contains("01") -> "☀️" // clear sky
            icon.contains("02") -> "⛅" // few clouds
            icon.contains("03") -> "☁️" // scattered clouds
            icon.contains("04") -> "☁️" // broken clouds
            icon.contains("09") -> "🌧️" // shower rain
            icon.contains("10") -> "🌦️" // rain
            icon.contains("11") -> "⛈️" // thunderstorm
            icon.contains("13") -> "❄️" // snow
            icon.contains("50") -> "🌫️" // mist
            else -> "☀️"
        }
    }
    
    fun getFeelsLikeDescription(): String {
        val feelsLike = main.feels_like.toInt()
        val temp = main.temp.toInt()
        val diff = feelsLike - temp
        
        return when {
            diff > 3 -> "Ressenti ${feelsLike}°C — plus chaud qu'il n'y paraît"
            diff < -3 -> "Ressenti ${feelsLike}°C — plus frais qu'il n'y paraît"
            else -> "Ressenti ${feelsLike}°C"
        }
    }
    
    fun isGoodForOutdoorTraining(): Boolean {
        // Vérifier si les conditions sont bonnes pour l'entraînement en extérieur
        val condition = weather.firstOrNull()?.main?.lowercase() ?: return true
        val isBadWeather = condition in listOf("extreme", "thunderstorm", "snow")
        val temp = main.temp
        
        // Température idéale entre 10°C et 30°C
        return !isBadWeather && temp >= 10 && temp <= 30
    }
}

data class Coordinates(
    val lon: Double,
    val lat: Double
)

data class WeatherCondition(
    val id: Int,
    val main: String,
    val description: String,
    val icon: String
)

data class MainWeather(
    val temp: Double,
    val feels_like: Double,
    val temp_min: Double,
    val temp_max: Double,
    val pressure: Int,
    val humidity: Int
)

data class Wind(
    val speed: Double,
    val deg: Int? = null
)

data class Clouds(
    val all: Int
)

data class Sys(
    val country: String? = null,
    val sunrise: Long? = null,
    val sunset: Long? = null
)

