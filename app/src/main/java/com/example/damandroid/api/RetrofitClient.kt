package com.example.damandroid.api

import android.content.Context
import com.google.gson.GsonBuilder
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit

object RetrofitClient {
    // URL de l'API Railway
    private const val BASE_URL = "https://apinest-production.up.railway.app/"
    
    // Taille du cache HTTP (10 MB)
    private const val CACHE_SIZE = 10 * 1024 * 1024L
    
    private var cache: Cache? = null
    private var appContext: Context? = null
    
    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }
    
    private val responseBodyInterceptor = ResponseBodyInterceptor()
    private val authInterceptor = AuthInterceptor()
    private val cacheInterceptor = CacheInterceptor()
    
    /**
     * Initialise le client Retrofit avec le cache
     */
    fun init(context: Context) {
        // Stocker le contexte de l'application pour l'utiliser dans les intercepteurs
        appContext = context.applicationContext
        
        // Créer le répertoire de cache
        val cacheDir = File(context.cacheDir, "http_cache")
        if (!cacheDir.exists()) {
            cacheDir.mkdirs()
        }
        
        // Initialiser le cache HTTP
        cache = Cache(cacheDir, CACHE_SIZE)
        
        // Initialiser le CacheManager
        com.example.damandroid.util.CacheManager.init(context)
        
        android.util.Log.d("RetrofitClient", "✅ Cache initialized: ${cacheDir.absolutePath}")
    }
    
    private fun createOkHttpClient(): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .addInterceptor(authInterceptor) // Ajouter le token JWT automatiquement
            // IMPORTANT: OfflineCacheInterceptor doit être AVANT cacheInterceptor
            // pour forcer l'utilisation du cache quand hors ligne
            .apply {
                appContext?.let {
                    addInterceptor(OfflineCacheInterceptor(it))
                    android.util.Log.d("RetrofitClient", "✅ OfflineCacheInterceptor added")
                } ?: run {
                    android.util.Log.w("RetrofitClient", "⚠️ appContext is null - offline cache will not work")
                }
            }
            .addInterceptor(cacheInterceptor) // Gestion du cache HTTP
            .addInterceptor(responseBodyInterceptor) // Add before logging to capture body
            .addInterceptor(loggingInterceptor)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
        
        // Ajouter le cache HTTP si disponible
        cache?.let {
            builder.cache(it)
            android.util.Log.d("RetrofitClient", "✅ HTTP Cache added to OkHttpClient")
        } ?: run {
            android.util.Log.w("RetrofitClient", "⚠️ HTTP Cache is null")
        }
        
        return builder.build()
    }
    
    // Client OkHttp avec cache (initialisé après init())
    private var okHttpClient: OkHttpClient? = null
    
    private fun getOkHttpClient(): OkHttpClient {
        if (okHttpClient == null) {
            okHttpClient = createOkHttpClient()
        }
        return okHttpClient!!
    }
    
    private val gson = GsonBuilder()
        .setLenient()
        .registerTypeAdapter(ActivityResponse::class.java, ActivityResponseDeserializer())
        .registerTypeAdapter(Chat::class.java, ChatDeserializer())
        .registerTypeAdapter(ChatMessage::class.java, ChatMessageDeserializer())
        .registerTypeAdapter(ChatListItem::class.java, ChatListItemDeserializer())
        .registerTypeAdapter(UserResponseDto::class.java, UserResponseDeserializer())
        .registerTypeAdapter(com.example.damandroid.api.PersonalizedTipDto::class.java, com.example.damandroid.api.PersonalizedTipDeserializer())
        .create()
    
    // Retrofit instances (initialisés après init())
    private var retrofit: Retrofit? = null
    private var stravaRetrofit: Retrofit? = null
    private var openWeatherRetrofit: Retrofit? = null
    
    private fun getRetrofit(): Retrofit {
        if (retrofit == null) {
            retrofit = Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(getOkHttpClient())
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build()
        }
        return retrofit!!
    }
    
    // API Services (initialisés après init())
    val apiService: ApiService get() = getRetrofit().create(ApiService::class.java)
    val userApiService: UserApiService get() = getRetrofit().create(UserApiService::class.java)
    val chatApiService: ChatApiService get() = getRetrofit().create(ChatApiService::class.java)
    val activityApiService: ActivityApiService get() = getRetrofit().create(ActivityApiService::class.java)
    val quickMatchApiService: QuickMatchApiService get() = getRetrofit().create(QuickMatchApiService::class.java)
    val aiMatchmakerApiService: AIMatchmakerApiService get() = getRetrofit().create(AIMatchmakerApiService::class.java)
    val aiCoachApiService: AICoachApiService get() = getRetrofit().create(AICoachApiService::class.java)
    val coachVerificationApiService: CoachVerificationApiService get() = getRetrofit().create(CoachVerificationApiService::class.java)
    val fileUploadApiService: FileUploadApiService get() = getRetrofit().create(FileUploadApiService::class.java)
    val achievementsApiService: AchievementsApiService get() = getRetrofit().create(AchievementsApiService::class.java)
    val paymentApiService: PaymentApiService get() = getRetrofit().create(PaymentApiService::class.java)
    val reviewApiService: ReviewApiService get() = getRetrofit().create(ReviewApiService::class.java)
    val subscriptionApiService: SubscriptionApiService get() = getRetrofit().create(SubscriptionApiService::class.java)
    val whiteLabelApiService: WhiteLabelApiService get() = getRetrofit().create(WhiteLabelApiService::class.java)
    
    // Strava API client (base URL différente)
    private fun getStravaRetrofit(): Retrofit {
        if (stravaRetrofit == null) {
            stravaRetrofit = Retrofit.Builder()
                .baseUrl("https://www.strava.com/api/v3/")
                .client(getOkHttpClient())
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build()
        }
        return stravaRetrofit!!
    }
    
    val stravaApiService: StravaApiService get() = getStravaRetrofit().create(StravaApiService::class.java)
    
    // OpenWeather API client
    private fun getOpenWeatherRetrofit(): Retrofit {
        if (openWeatherRetrofit == null) {
            openWeatherRetrofit = Retrofit.Builder()
                .baseUrl("https://api.openweathermap.org/")
                .client(getOkHttpClient())
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build()
        }
        return openWeatherRetrofit!!
    }
    
    val openWeatherService: OpenWeatherService get() = getOpenWeatherRetrofit().create(OpenWeatherService::class.java)
}

