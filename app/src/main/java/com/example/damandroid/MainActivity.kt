package com.example.damandroid

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.example.damandroid.auth.GoogleSignInHelper
import com.example.damandroid.auth.FacebookSignInHelper
import com.example.damandroid.auth.UserSession
import com.example.damandroid.ui.theme.DamAndroidTheme
import com.example.damandroid.ui.theme.LocalThemeController
import com.example.damandroid.ui.theme.ThemeController
import com.example.damandroid.ui.theme.ThemePreferences
import com.example.damandroid.api.RetrofitClient
import com.example.damandroid.data.datasource.*
import com.example.damandroid.data.repository.*
import com.example.damandroid.domain.usecase.*
import com.example.damandroid.domain.usecase.GetUserProfileById
import com.example.damandroid.presentation.discover.ui.DiscoverRoute
import com.example.damandroid.presentation.discover.viewmodel.DiscoverViewModel
import com.example.damandroid.presentation.notifications.ui.NotificationsRoute
import com.example.damandroid.presentation.notifications.viewmodel.NotificationsViewModel
import com.example.damandroid.presentation.profile.ui.ProfileRoute
import com.example.damandroid.presentation.profile.ui.EditProfileRoute
import com.example.damandroid.presentation.profile.ui.UserProfileDetailsRoute
import com.example.damandroid.presentation.profile.viewmodel.ProfileViewModel
import com.example.damandroid.presentation.settings.ui.SettingsRoute
import com.example.damandroid.presentation.settings.ui.LanguageSelectionScreen
import com.example.damandroid.presentation.settings.viewmodel.SettingsViewModel
import com.example.damandroid.presentation.face_recognition.ui.FaceRecognitionScreen
import com.example.damandroid.presentation.chat.ui.ChatListRoute
import com.example.damandroid.presentation.chat.ui.ChatRoute
import com.example.damandroid.presentation.chat.ui.ParticipantsRoute
import com.example.damandroid.presentation.chat.ui.UserSearchRoute
import com.example.damandroid.presentation.chat.viewmodel.ChatListViewModel
import com.example.damandroid.presentation.chat.viewmodel.ChatViewModel
import com.example.damandroid.presentation.chat.viewmodel.UserSearchViewModel
import com.example.damandroid.presentation.ai.ui.AICoachRoute
import com.example.damandroid.presentation.ai.viewmodel.AICoachViewModel
import com.example.damandroid.presentation.quickmatch.ui.QuickMatchRoute
import com.example.damandroid.presentation.quickmatch.viewmodel.QuickMatchViewModel
import com.example.damandroid.presentation.homefeed.ui.HomeFeedRoute
import com.example.damandroid.presentation.homefeed.viewmodel.HomeFeedViewModel
import com.example.damandroid.presentation.createactivity.ui.CreateActivityRoute
import com.example.damandroid.presentation.createactivity.viewmodel.CreateActivityViewModel
import com.example.damandroid.presentation.createsession.ui.CreateSessionRoute
import com.example.damandroid.presentation.createsession.viewmodel.CreateSessionViewModel
import com.example.damandroid.presentation.applyverification.ui.ApplyVerificationRoute
import com.example.damandroid.presentation.applyverification.viewmodel.ApplyVerificationViewModel
import com.example.damandroid.presentation.achievements.ui.AchievementsRoute
import com.example.damandroid.presentation.achievements.viewmodel.AchievementsViewModel
import com.example.damandroid.presentation.eventdetails.ui.EventDetailsRoute
import com.example.damandroid.presentation.eventdetails.viewmodel.EventDetailsViewModel
import com.example.damandroid.presentation.aimatchmaker.ui.AIMatchmakerRoute
import com.example.damandroid.presentation.aimatchmaker.viewmodel.AIMatchmakerViewModel
import com.example.damandroid.presentation.aisuggestions.ui.AISuggestionsRoute
import com.example.damandroid.presentation.aisuggestions.viewmodel.AISuggestionsViewModel
import com.example.damandroid.presentation.coachprofile.ui.CoachProfileRoute
import com.example.damandroid.presentation.coachprofile.viewmodel.CoachProfileViewModel
import com.example.damandroid.presentation.coachdashboard.ui.CoachDashboardRoute
import com.facebook.CallbackManager
import com.google.android.gms.auth.api.signin.GoogleSignIn

import com.google.android.gms.tasks.Task
import kotlinx.coroutines.launch
import com.example.damandroid.presentation.settings.ui.ChangePasswordRoute
import com.example.damandroid.domain.model.HomeActivity
import com.example.damandroid.presentation.homefeed.ui.ActivityRoomRoute
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.stripe.android.PaymentConfiguration
import com.example.damandroid.data.mapper.toHomeActivityDto
import com.example.damandroid.data.mapper.toDomain

class MainActivity : ComponentActivity() {
    
    override fun attachBaseContext(newBase: Context) {
        val language = com.example.damandroid.util.LocaleManager.getSavedLanguage(newBase)
        val context = com.example.damandroid.util.LocaleManager.setLocale(newBase, language)
        super.attachBaseContext(context)
    }
    
    private lateinit var googleSignInHelper: GoogleSignInHelper
    private lateinit var facebookSignInHelper: FacebookSignInHelper
    private var onGoogleSignInResult: ((GoogleSignInAccount?) -> Unit)? = null
    var paymentSheet: com.stripe.android.paymentsheet.PaymentSheet? = null
        private set
    
    // Callback partagé pour gérer les résultats de paiement depuis PaymentRoute
    var paymentResultCallback: com.stripe.android.paymentsheet.PaymentSheetResultCallback? = null
        set(value) {
            field = value
            android.util.Log.d("MainActivity", "PaymentResultCallback ${if (value != null) "set" else "cleared"}")
        }

    private val googleSignInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        handleGoogleSignInResult(task)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialiser le système de cache HTTP et mémoire
        com.example.damandroid.api.RetrofitClient.init(this)
        
        enableEdgeToEdge()
        googleSignInHelper = GoogleSignInHelper(this)
        facebookSignInHelper = FacebookSignInHelper(this)
        
        // Initialiser PaymentConfiguration avec la clé publique Stripe
        val stripePublishableKey = getString(com.example.damandroid.R.string.stripe_publishable_key)
        PaymentConfiguration.init(applicationContext, stripePublishableKey)
        android.util.Log.d("MainActivity", "✅ PaymentConfiguration initialized with publishable key")
        
        // Créer le PaymentSheet dans onCreate (avant que l'activité soit RESUMED)
        try {
            paymentSheet = com.stripe.android.paymentsheet.PaymentSheet(
                activity = this,
                callback = com.stripe.android.paymentsheet.PaymentSheetResultCallback { result ->
                    // Déléguer au callback défini par PaymentRoute s'il existe
                    paymentResultCallback?.onPaymentSheetResult(result)
                    
                    // Logging pour le débogage
                    when (result) {
                        is com.stripe.android.paymentsheet.PaymentSheetResult.Completed -> {
                            android.util.Log.d("MainActivity", "✅ PaymentSheet result: Completed")
                        }
                        is com.stripe.android.paymentsheet.PaymentSheetResult.Canceled -> {
                            android.util.Log.d("MainActivity", "⚠️ PaymentSheet result: Canceled")
                        }
                        is com.stripe.android.paymentsheet.PaymentSheetResult.Failed -> {
                            android.util.Log.e("MainActivity", "❌ PaymentSheet result: Failed - ${result.error.message}", result.error)
                            android.util.Log.e("MainActivity", "❌ PaymentSheet error: ${result.error}")
                        }
                    }
                }
            )
            android.util.Log.d("MainActivity", "✅ PaymentSheet created successfully in onCreate")
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "❌ Error creating PaymentSheet in onCreate: ${e.message}", e)
        }
        
        // Gérer le callback OAuth Strava si l'app est lancée depuis un deep link
        handleStravaOAuthCallback(intent)

        setContent {
            // Appliquer la langue sauvegardée au démarrage
            val savedLanguage = com.example.damandroid.util.LocaleManager.getSavedLanguage(this)
            com.example.damandroid.util.LocaleManager.updateAppLocale(this, savedLanguage)
            
            val themePreferences = remember { ThemePreferences(applicationContext) }
            val systemDark = isSystemInDarkTheme()
            var isDarkMode by remember { mutableStateOf(themePreferences.getSavedDarkMode() ?: systemDark) }

            LaunchedEffect(isDarkMode) {
                themePreferences.saveDarkMode(isDarkMode)
            }

            CompositionLocalProvider(
                LocalThemeController provides ThemeController(
                    isDarkMode = isDarkMode,
                    setDarkMode = { isDarkMode = it }
                )
            ) {
                DamAndroidTheme(darkTheme = isDarkMode) {
                    MainApp(
                        onGoogleSignInRequest = { callback ->
                            onGoogleSignInResult = callback
                            val signInIntent = googleSignInHelper.getSignInClient().signInIntent
                            googleSignInLauncher.launch(signInIntent)
                        },
                        facebookSignInHelper = facebookSignInHelper
                    )
                }
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        facebookSignInHelper.getCallbackManager().onActivityResult(requestCode, resultCode, data)
    }
    
    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Gérer le callback OAuth Strava si l'app est relancée depuis un deep link
        intent?.let { handleStravaOAuthCallback(it) }
    }
    
    /**
     * Gère le callback OAuth Strava depuis le deep link
     */
    private fun handleStravaOAuthCallback(intent: Intent) {
        val data = intent.data
        if (data != null && data.scheme == "nexofitness" && data.host == "strava") {
            android.util.Log.d("MainActivity", "✅ Strava OAuth callback received: $data")
            android.util.Log.d("MainActivity", "   Scheme: ${data.scheme}, Host: ${data.host}, Path: ${data.path}")
            
            val oAuthHelper = com.example.damandroid.auth.StravaOAuthHelper(this)
            val code = oAuthHelper.handleCallback(data)
            
            if (code != null) {
                android.util.Log.d("MainActivity", "✅ Authorization code extracted: $code")
                // Échanger le code contre un token d'accès
                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
                    try {
                        android.util.Log.d("MainActivity", "🔄 Exchanging authorization code for access token...")
                        val result = oAuthHelper.exchangeCodeForToken(code)
                        when (result) {
                            is com.example.damandroid.auth.StravaTokenResult.Success -> {
                                android.util.Log.d("MainActivity", "✅✅✅ Strava OAuth success! Token received (length: ${result.accessToken.length})")
                                // La synchronisation est maintenant réussie
                                val syncManager = com.example.damandroid.data.datasource.FitnessSyncManager(this@MainActivity)
                                syncManager.markAsSynced()
                                android.util.Log.d("MainActivity", "✅ Strava marked as synced. Last sync time: ${syncManager.getLastSyncTime()}")
                            }
                            is com.example.damandroid.auth.StravaTokenResult.Error -> {
                                android.util.Log.e("MainActivity", "❌ Strava OAuth error: ${result.message}")
                            }
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("MainActivity", "❌ Error exchanging Strava OAuth code", e)
                    }
                }
            } else {
                android.util.Log.w("MainActivity", "⚠️ No authorization code found in callback URI")
            }
        } else {
            if (data != null) {
                android.util.Log.d("MainActivity", "Ignoring non-Strava deep link: $data")
            }
        }
    }

    private fun handleGoogleSignInResult(task: Task<GoogleSignInAccount>) {
        val callback = onGoogleSignInResult
        onGoogleSignInResult = null

        if (callback != null) {
            try {
                val account = task.getResult(com.google.android.gms.common.api.ApiException::class.java)
                callback(account)
            } catch (e: com.google.android.gms.common.api.ApiException) {
                val errorMessage = when (e.statusCode) {
                    10 -> {
                        "DEVELOPER_ERROR: Please check Google Sign-In configuration:\n" +
                        "1. Verify SHA-1 fingerprint is added in Google Cloud Console\n" +
                        "2. Verify package name matches: com.example.damandroid\n" +
                        "3. Wait 5-10 minutes after adding SHA-1 for changes to propagate"
                    }
                    12501 -> "Sign-in cancelled by user"
                    7 -> "Network error. Please check your internet connection"
                    8 -> "Internal error. Please try again"
                    else -> "Google Sign-In failed (Error ${e.statusCode})"
                }
                android.util.Log.e("MainActivity", "Google Sign-In failed: ${e.statusCode} - $errorMessage", e)
                callback(null)
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun MainApp(
    onGoogleSignInRequest: ((GoogleSignInAccount?) -> Unit) -> Unit = {},
    facebookSignInHelper: FacebookSignInHelper? = null
) {
    val context = LocalContext.current
    var showSplash by remember { mutableStateOf(true) }
    var showOnboarding by remember { mutableStateOf(false) }
    var isLoggedIn by remember { mutableStateOf(false) }
    var showSignUp by remember { mutableStateOf(false) }
    var showResetPassword by remember { mutableStateOf(false) }
    var loginOverlay by remember { mutableStateOf<OverlayScreen?>(null) }

    val googleSignInHelper = remember { GoogleSignInHelper(context) }

    // Gérer l'overlay de détection faciale pendant le login
    when (val currentOverlay = loginOverlay) {
        is OverlayScreen.FaceRecognition -> FaceRecognitionScreen(
            isRegistration = currentOverlay.isRegistration,
            onSuccess = { 
                loginOverlay = null
                isLoggedIn = true
            },
            onBack = { loginOverlay = null },
            modifier = Modifier.fillMaxSize()
        )
        null, is OverlayScreen.QuickMatch, is OverlayScreen.AIMatchmaker, is OverlayScreen.AICoach,
        is OverlayScreen.Achievements, is OverlayScreen.CoachProfile, is OverlayScreen.EventDetails,
        is OverlayScreen.Discover, is OverlayScreen.CreateActivity, is OverlayScreen.Settings,
        is OverlayScreen.ApplyVerification, is OverlayScreen.CoachVerified, is OverlayScreen.EditProfile,
        is OverlayScreen.ChangePassword, is OverlayScreen.ActivityRoom, is OverlayScreen.Chat,
        is OverlayScreen.ChatParticipants, is OverlayScreen.UserSearch, is OverlayScreen.UserProfileDetails,
        is OverlayScreen.CoachDashboard, is OverlayScreen.CreateSession, is OverlayScreen.Payment,
        is OverlayScreen.PaymentSuccess, is OverlayScreen.Review, is OverlayScreen.PremiumSubscription,
        is OverlayScreen.PremiumAnalytics, is OverlayScreen.BillingCenter, is OverlayScreen.PremiumNotifications,
        is OverlayScreen.MonthlyReport, is OverlayScreen.WhiteLabelConfiguration, is OverlayScreen.UploadLogo,
        is OverlayScreen.ColorPicker, is OverlayScreen.WhiteLabelPreview, is OverlayScreen.LanguageSelection -> {
            when {
                showSplash -> SplashScreen(
                    onComplete = {
                        showSplash = false
                        showOnboarding = true
                    },
                    logoResId = R.drawable.nexo_logo
                )
                showOnboarding -> OnboardingScreens(onComplete = { showOnboarding = false })
                showResetPassword -> ResetPasswordPage(onBackToLogin = { showResetPassword = false })
                showSignUp -> SignUpPage(
                    onSignUp = {
                        showSignUp = false
                        isLoggedIn = true
                    },
                    onLoginClick = { showSignUp = false },
                    onGoogleSignInRequest = onGoogleSignInRequest,
                    googleSignInHelper = googleSignInHelper,
                    facebookSignInHelper = facebookSignInHelper
                )
                !isLoggedIn -> LoginScreen(
                    onLogin = { isLoggedIn = true },
                    onSignUpClick = { showSignUp = true },
                    onForgotPasswordClick = { showResetPassword = true },
                    logoResId = R.drawable.nexo_logo,
                    onGoogleSignInRequest = onGoogleSignInRequest,
                    googleSignInHelper = googleSignInHelper,
                    facebookSignInHelper = facebookSignInHelper,
                    onFaceRecognitionClick = { loginOverlay = OverlayScreen.FaceRecognition(isRegistration = false) }
                )
                else -> MainHomeScreen(onLogout = {
                    UserSession.clear()
                    // L'état de vérification sera effacé dans MainHomeScreen si nécessaire
                    isLoggedIn = false
                })
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun MainHomeScreen(
    onLogout: () -> Unit = {}
) {
    var activeTab by remember { mutableStateOf("home") }
    var overlay by remember { mutableStateOf<OverlayScreen?>(null) }
    val context = LocalContext.current
    val verificationStore = remember(context) { com.example.damandroid.data.local.CoachVerificationStore(context) }

    val discoverViewModel = remember {
        DiscoverViewModel(GetDiscoverOverview(DiscoverRepositoryImpl(DiscoverRemoteDataSourceImpl())))
    }
    val notificationsRepository = remember { NotificationsRepositoryImpl(NotificationsRemoteDataSourceImpl()) }
    val notificationsViewModel = remember {
        NotificationsViewModel(
            getNotifications = GetNotifications(notificationsRepository),
            markNotificationAsRead = MarkNotificationAsRead(notificationsRepository),
            markAllNotificationsAsRead = MarkAllNotificationsAsRead(notificationsRepository),
            notificationsRepository = notificationsRepository
        )
    }
    val profileViewModel = remember {
        val profileRepository = ProfileRepositoryImpl(ProfileRemoteDataSourceImpl())
        ProfileViewModel(
            getCurrentUserProfile = GetCurrentUserProfile(profileRepository),
            updateUserProfile = UpdateUserProfile(profileRepository),
            uploadProfileImage = UploadProfileImage(profileRepository),
            changeUserPassword = ChangeUserPassword(profileRepository)
        )
    }
    val settingsRepository = remember { SettingsRepositoryImpl(SettingsRemoteDataSourceImpl()) }
    val settingsViewModel = remember {
        SettingsViewModel(
            getUserSettings = GetUserSettings(settingsRepository),
            updateSettingsToggle = UpdateSettingsToggle(settingsRepository)
        )
    }
    val homeFeedViewModel = remember {
        val remoteDataSource = HomeFeedRemoteDataSourceImpl()
        val repository = HomeFeedRepositoryImpl(remoteDataSource)
        HomeFeedViewModel(
            getHomeFeed = GetHomeFeed(repository),
            getMyActivities = GetMyActivities(repository),
            toggleActivitySaved = ToggleActivitySaved(repository)
        )
    }
    val chatRepository = remember { 
        ChatRepositoryImpl(
            ChatRemoteDataSourceImpl(RetrofitClient.chatApiService)
        ) 
    }
    val userSearchViewModel = remember { UserSearchViewModel(chatRepository) }
    val chatListViewModel = remember {
        ChatListViewModel(
            getChatPreviews = GetChatPreviews(chatRepository),
            searchChats = SearchChats(chatRepository)
        )
    }
    val aiCoachContext = LocalContext.current
    val aiCoachViewModel = remember(aiCoachContext) {
        AICoachViewModel(
            getAICoachOverview = GetAICoachOverview(
                AICoachRepositoryImpl(
                    AICoachRemoteDataSourceImpl(context = aiCoachContext)
                )
            ),
            context = aiCoachContext
        )
    }
    val quickMatchRepository = remember { QuickMatchRepositoryImpl(QuickMatchRemoteDataSourceImpl()) }
    val quickMatchContext = LocalContext.current
    val excludedProfilesStore = remember { 
        com.example.damandroid.presentation.quickmatch.data.ExcludedProfilesStore(quickMatchContext)
    }
    val quickMatchViewModel = remember {
        QuickMatchViewModel(
            getQuickMatchProfiles = GetQuickMatchProfiles(quickMatchRepository),
            likeProfileUseCase = LikeProfile(quickMatchRepository),
            passProfileUseCase = PassProfile(quickMatchRepository),
            excludedProfilesStore = excludedProfilesStore
        )
    }
    val createActivityRepository = remember { 
        CreateActivityRepositoryImpl(
            CreateActivityRemoteDataSourceImpl(RetrofitClient.activityApiService)
        ) 
    }
    val createActivityViewModel = remember {
        CreateActivityViewModel(
            getSportCategories = GetSportCategories(createActivityRepository),
            createActivity = CreateActivityUseCase(createActivityRepository)
        )
    }
    val verificationRepository = remember { VerificationRepositoryImpl(VerificationRemoteDataSourceImpl()) }
    val profileRepository = remember { ProfileRepositoryImpl(ProfileRemoteDataSourceImpl()) }
    val applyVerificationViewModel = remember(context) {
        val verifyCoachWithAI = com.example.damandroid.domain.usecase.VerifyCoachWithAI(RetrofitClient.coachVerificationApiService)
        val updateCoachVerificationStatus = com.example.damandroid.domain.usecase.UpdateCoachVerificationStatus(profileRepository)
        ApplyVerificationViewModel(
            getVerificationFormOptions = GetVerificationFormOptions(verificationRepository),
            submitVerificationApplication = SubmitVerificationApplication(verificationRepository),
            verifyCoachWithAI = verifyCoachWithAI,
            updateCoachVerificationStatus = updateCoachVerificationStatus,
            context = context
        )
    }
    val achievementsViewModel = remember {
        val achievementsRepository = AchievementsRepositoryImpl(AchievementsRemoteDataSourceImpl())
        AchievementsViewModel(
            getAchievementsOverview = GetAchievementsOverview(achievementsRepository),
            repository = achievementsRepository
        )
    }
    val eventDetailsViewModel = remember {
        EventDetailsViewModel(
            getEventDetails = GetEventDetails(EventDetailsRepositoryImpl(EventDetailsRemoteDataSourceImpl())),
            chatRepository = chatRepository,
            paymentApiService = RetrofitClient.paymentApiService
        )
    }
    val paymentViewModel = remember {
        com.example.damandroid.presentation.payment.viewmodel.PaymentViewModel(
            paymentApiService = RetrofitClient.paymentApiService
        )
    }
    
    // ViewModel partagé pour White Label (créé une seule fois)
    val whiteLabelViewModel = remember {
        com.example.damandroid.presentation.premium.whitelabel.viewmodel.WhiteLabelViewModel()
    }
    
    // Charger White Label au démarrage
    LaunchedEffect(Unit) {
        whiteLabelViewModel.loadWhiteLabel()
    }
    
    // Observer les changements de White Label et mettre à jour le manager global
    val whiteLabelUiState by whiteLabelViewModel.uiState.collectAsState()
    androidx.compose.runtime.LaunchedEffect(whiteLabelUiState.whiteLabel) {
        whiteLabelUiState.whiteLabel?.let { config ->
            android.util.Log.d("MainActivity", "🔍 White Label Config loaded: enabled=${config.enabled}, companyName=${config.companyName}")
            android.util.Log.d("MainActivity", "🔍 Colors: primary=${config.primaryColor}, accent=${config.accentColor}")
            if (config.enabled) {
                com.example.damandroid.ui.theme.WhiteLabelManager.updateConfig(config)
                android.util.Log.d("MainActivity", "✅ White Label APPLIED: ${config.companyName}")
                android.util.Log.d("MainActivity", "✅ Colors will be: primary=${config.primaryColor}, accent=${config.accentColor}")
            } else {
                com.example.damandroid.ui.theme.WhiteLabelManager.updateConfig(null)
                android.util.Log.d("MainActivity", "❌ White Label DISABLED")
            }
        } ?: run {
            com.example.damandroid.ui.theme.WhiteLabelManager.updateConfig(null)
            android.util.Log.d("MainActivity", "❌ No White Label config found")
        }
    }
    
    // Utiliser le PaymentSheet créé dans onCreate de MainActivity
    val paymentSheetState = remember { mutableStateOf<com.stripe.android.paymentsheet.PaymentSheet?>(null) }
    
    // Récupérer le PaymentSheet depuis MainActivity
    LaunchedEffect(Unit) {
        val activity = context as? MainActivity
        if (activity != null) {
            paymentSheetState.value = activity.paymentSheet
            android.util.Log.d("MainHomeScreen", "PaymentSheet from MainActivity: ${activity.paymentSheet != null}")
        }
    }
    
    // Observer le uiState du paymentViewModel et afficher automatiquement le PaymentSheet
    val paymentUiState by paymentViewModel.uiState.collectAsState()
    val mainActivity = context as? MainActivity
    var hasShownPaymentSheet by remember { mutableStateOf(false) }
    
    // Créer le callback pour gérer le résultat du paiement
    val paymentResultCallback = remember {
        com.stripe.android.paymentsheet.PaymentSheetResultCallback { result ->
            when (result) {
                is com.stripe.android.paymentsheet.PaymentSheetResult.Completed -> {
                    android.util.Log.d("MainHomeScreen", "✅ PaymentSheet completed, confirming payment...")
                    paymentUiState.paymentIntentId?.let { paymentIntentId ->
                        paymentViewModel.confirmPayment(
                            paymentIntentId = paymentIntentId,
                            onSuccess = {
                                android.util.Log.d("MainHomeScreen", "✅ Payment confirmed successfully")
                                // Naviguer vers PaymentSuccess
                                val currentEvent = eventDetailsViewModel.uiState.value.event
                                if (currentEvent != null) {
                                    overlay = OverlayScreen.PaymentSuccess(
                                        activityId = currentEvent.id,
                                        activityTitle = currentEvent.title
                                    )
                                }
                                // Réinitialiser pour permettre un nouveau paiement
                                hasShownPaymentSheet = false
                                paymentViewModel.resetState()
                            },
                            onError = { error ->
                                android.util.Log.e("MainHomeScreen", "❌ Payment confirmation failed: $error")
                                paymentViewModel.setError("Payment confirmation failed: $error")
                                hasShownPaymentSheet = false
                            }
                        )
                    } ?: run {
                        android.util.Log.e("MainHomeScreen", "❌ PaymentIntentId is null, cannot confirm payment")
                        paymentViewModel.setError("Payment initialization error: Missing Payment Intent ID.")
                        hasShownPaymentSheet = false
                    }
                }
                is com.stripe.android.paymentsheet.PaymentSheetResult.Canceled -> {
                    android.util.Log.d("MainHomeScreen", "⚠️ PaymentSheet canceled by user")
                    // Réinitialiser l'état du paiement
                    hasShownPaymentSheet = false
                    paymentViewModel.resetState()
                }
                is com.stripe.android.paymentsheet.PaymentSheetResult.Failed -> {
                    val errorMsg = result.error.message ?: "Unknown error"
                    android.util.Log.e("MainHomeScreen", "❌ PaymentSheet failed: $errorMsg")
                    paymentViewModel.setError("Payment failed: $errorMsg")
                    hasShownPaymentSheet = false
                }
            }
        }
    }
    
    // Enregistrer le callback dans MainActivity
    LaunchedEffect(paymentResultCallback, mainActivity) {
        mainActivity?.paymentResultCallback = paymentResultCallback
    }
    
    // Afficher automatiquement le PaymentSheet quand le clientSecret est disponible
    LaunchedEffect(paymentUiState.clientSecret, paymentSheetState.value, paymentUiState.isLoading) {
        if (paymentUiState.clientSecret != null && 
            paymentSheetState.value != null && 
            !paymentUiState.isLoading && 
            !hasShownPaymentSheet) {
            android.util.Log.d("MainHomeScreen", "✅ ClientSecret available, showing PaymentSheet directly")
            hasShownPaymentSheet = true
            try {
                paymentSheetState.value?.presentWithPaymentIntent(
                    paymentIntentClientSecret = paymentUiState.clientSecret!!,
                    configuration = com.stripe.android.paymentsheet.PaymentSheet.Configuration(
                        merchantDisplayName = "Nexo Sports"
                    )
                )
                android.util.Log.d("MainHomeScreen", "✅ PaymentSheet presented successfully")
            } catch (e: Exception) {
                android.util.Log.e("MainHomeScreen", "❌ Error showing PaymentSheet: ${e.message}", e)
                hasShownPaymentSheet = false
            }
        }
    }
    val aiMatchmakerRepository = remember { com.example.damandroid.api.AIMatchmakerRepository() }
    val matchmakerViewModel = remember {
        AIMatchmakerViewModel(
            getRecommendations = GetMatchmakerRecommendations(AIMatchmakerRepositoryImpl(AIMatchmakerRemoteDataSourceImpl())),
            aiMatchmakerRepository = aiMatchmakerRepository
        )
    }
    val sessionsViewModel = remember {
        AISuggestionsViewModel(
            getSessionsRecommendation = GetSessionsRecommendation(AISuggestionsRepositoryImpl(AISuggestionsRemoteDataSourceImpl()))
        )
    }
    val coachProfileViewModel = remember {
        CoachProfileViewModel(
            getCoachProfile = GetCoachProfile(CoachProfileRepositoryImpl(CoachProfileRemoteDataSourceImpl())),
            chatRepository = chatRepository
        )
    }
    
    // Vérifier au démarrage si l'utilisateur est un coach vérifié
    LaunchedEffect(Unit) {
        android.util.Log.d("MainActivity", "🚀 LaunchedEffect started - Checking coach verification...")
        var userId = com.example.damandroid.auth.UserSession.user?.id
        val token = com.example.damandroid.auth.UserSession.token
        val sessionUser = com.example.damandroid.auth.UserSession.user
        
        android.util.Log.d("MainActivity", "📋 Session check: userId=${userId?.take(10)}..., token=${if (token != null) "present (${token.take(20)}...)" else "null"}, overlay=${overlay}, sessionUser=${sessionUser != null}")
        
        // Si userId est null mais qu'on a un token, essayer de l'extraire du JWT
        if (userId == null && token != null) {
            try {
                val jwtPayload = token.split(".").getOrNull(1)
                if (jwtPayload != null) {
                    val decoded = String(android.util.Base64.decode(jwtPayload, android.util.Base64.URL_SAFE), Charsets.UTF_8)
                    val json = org.json.JSONObject(decoded)
                    userId = json.optString("sub", null).takeIf { it.isNotEmpty() }
                    android.util.Log.d("MainActivity", "🔑 Extracted userId from JWT: ${userId?.take(10)}...")
                }
            } catch (e: Exception) {
                android.util.Log.w("MainActivity", "⚠️ Could not extract userId from JWT: ${e.message}")
            }
        }
        
        // Si on a un token, on peut quand même vérifier (même sans userId au préalable)
        if (token != null && overlay == null) {
            // D'abord vérifier dans MongoDB (backend)
            try {
                android.util.Log.d("MainActivity", "🔍 Checking coach verification status from MongoDB...")
                
                // Récupérer les données de vérification depuis le backend directement
                val userApiService = com.example.damandroid.api.RetrofitClient.userApiService
                val response = userApiService.getProfile("Bearer $token")
                
                if (response.isSuccessful) {
                    val userResponse = response.body()
                    android.util.Log.d("MainActivity", "✅ Profile response received: isCoachVerified=${userResponse?.isCoachVerified}, hasCoachVerificationData=${userResponse?.coachVerificationData != null}")
                    
                    // Mettre à jour UserSession avec les données complètes du profil (y compris l'id)
                    if (userResponse != null) {
                        val userId = userResponse.id ?: userResponse._id ?: ""
                        if (userId.isNotEmpty()) {
                            val completeUser = com.example.damandroid.api.UserDto(
                                id = userId,
                                email = userResponse.email ?: com.example.damandroid.auth.UserSession.user?.email ?: "",
                                name = userResponse.name ?: com.example.damandroid.auth.UserSession.user?.name ?: "",
                                location = userResponse.location ?: com.example.damandroid.auth.UserSession.user?.location ?: ""
                            )
                            com.example.damandroid.auth.UserSession.update(token, completeUser)
                            android.util.Log.d("MainActivity", "✅ UserSession updated with complete user data (id: ${userId.take(10)}...)")
                        }
                    }
                    
                    // Si l'utilisateur est vérifié comme coach dans MongoDB
                    if (userResponse?.isCoachVerified == true && userResponse.coachVerificationData != null) {
                        val verificationData = userResponse.coachVerificationData
                        val coachName = verificationData.coachName ?: userResponse.name ?: "Coach"
                        val confidenceScore = verificationData.confidenceScore ?: 0.0
                        val verificationReasons = verificationData.verificationReasons ?: emptyList()
                        
                        android.util.Log.d("MainActivity", "✅ Coach verified in MongoDB: name=$coachName, score=$confidenceScore, reasons=${verificationReasons.size}")
                        
                        // Sauvegarder dans le store local pour persistance (sans afficher la page automatiquement)
                        verificationStore.saveVerificationStatus(
                            isVerified = true,
                            coachName = coachName,
                            confidenceScore = confidenceScore,
                            verificationReasons = verificationReasons
                        )
                        android.util.Log.d("MainActivity", "💾 Coach verification data saved to local store (no auto-display)")
                        
                        // NE PAS afficher automatiquement la page "Coach Verified" après login
                        // L'utilisateur peut y accéder via la page de vérification s'il le souhaite
                    } else {
                        android.util.Log.d("MainActivity", "⚠️ Not verified in MongoDB")
                        // Ne pas vérifier le store local non plus pour éviter l'affichage automatique
                    }
                } else {
                    android.util.Log.e("MainActivity", "❌ Profile response failed: code=${response.code()}, message=${response.message()}")
                    // Ne pas afficher la page automatiquement même en cas d'erreur
                }
            } catch (e: Exception) {
                android.util.Log.e("MainActivity", "❌ Error fetching profile: ${e.message}", e)
                // Ne pas afficher la page automatiquement même en cas d'erreur
            }
        } else {
            if (token == null) {
                android.util.Log.d("MainActivity", "⚠️ Cannot check verification: no token available")
            } else if (overlay != null) {
                android.util.Log.d("MainActivity", "⚠️ Overlay already set, skipping verification check")
            }
        }
        android.util.Log.d("MainActivity", "🏁 LaunchedEffect finished")
    }
    
    Box(modifier = Modifier.fillMaxSize()) {
        when (val currentOverlay = overlay) {
            OverlayScreen.CreateActivity -> CreateActivityRoute(
                viewModel = createActivityViewModel,
                achievementsViewModel = achievementsViewModel,
                onBack = { overlay = null },
                onSuccess = {
                    overlay = null
                    activeTab = "home"
                    // Recharger le feed pour afficher la nouvelle activité
                    homeFeedViewModel.loadFeed()
                    // Afficher le message de succès sur la page home
                    homeFeedViewModel.showSuccessMessage("Activity created successfully!")
                },
                onPremium = { overlay = OverlayScreen.PremiumSubscription },
                modifier = Modifier.fillMaxSize()
            )
            OverlayScreen.Discover -> DiscoverRoute(
                viewModel = discoverViewModel,
                onBack = { overlay = null },
                onCoachClick = { coachId -> overlay = OverlayScreen.CoachProfile(coachId) },
                onChatClick = { chatId, chatName, chatAvatar, isGroup ->
                    overlay = OverlayScreen.Chat(chatId, chatName, chatAvatar, isGroup)
                },
                modifier = Modifier.fillMaxSize()
            )
            is OverlayScreen.CoachProfile -> CoachProfileRoute(
                coachId = currentOverlay.coachId,
                viewModel = coachProfileViewModel,
                onBack = { overlay = null },
                onMessage = { 
                    // Créer un chat avec le coach et naviguer vers l'écran de chat
                    coachProfileViewModel.createChatWithCoach(
                        coachId = currentOverlay.coachId,
                        onSuccess = { chatId, chatName, chatAvatar ->
                            overlay = OverlayScreen.Chat(
                                chatId = chatId,
                                chatName = chatName,
                                chatAvatar = chatAvatar,
                                isGroup = false
                            )
                        },
                        onError = { error ->
                            android.util.Log.e("MainActivity", "Failed to create chat: $error")
                            // L'erreur sera affichée dans le ViewModel
                        }
                    )
                },
                onBookSession = { overlay = OverlayScreen.CreateActivity },
                modifier = Modifier.fillMaxSize()
            )
            is OverlayScreen.EventDetails -> {
                val context = LocalContext.current
                EventDetailsRoute(
                    eventId = currentOverlay.eventId,
                    viewModel = eventDetailsViewModel,
                    onBack = { overlay = null },
                    onJoin = {
                        // Afficher directement le popup PaymentSheet
                        android.util.Log.d("MainActivity", "Book Now clicked - Opening PaymentSheet directly")
                        
                        // Récupérer l'événement actuel
                        val currentEvent = eventDetailsViewModel.uiState.value.event
                        
                        if (currentEvent != null) {
                            // Extraire le montant du prix formaté
                            val priceString = currentEvent.price
                            val amount = when {
                                priceString.startsWith("$") -> {
                                    priceString.substring(1).replace(",", "").trim().toDoubleOrNull() ?: 0.0
                                }
                                priceString.equals("Free", ignoreCase = true) -> 0.0
                                else -> {
                                    priceString.replace(",", "").replace("$", "").trim().toDoubleOrNull() ?: 0.0
                                }
                            }
                            
                            android.util.Log.d("MainActivity", "Initializing payment - activityId: ${currentEvent.id}, amount: $amount, title: ${currentEvent.title}")
                            
                            // Réinitialiser l'état du paiement et initialiser le paiement
                            paymentViewModel.resetState()
                            paymentViewModel.initializePayment(currentEvent.id, amount, currentEvent.title)
                        } else {
                            android.util.Log.e("MainActivity", "Event is null, cannot proceed with payment")
                        }
                    },
                    onCoachProfile = { coachId ->
                        overlay = OverlayScreen.CoachProfile(coachId)
                    },
                    onMessageCoach = {
                        val currentEvent = eventDetailsViewModel.uiState.value.event
                        if (currentEvent != null && currentEvent.hostId != null) {
                            eventDetailsViewModel.createChatWithCoach(
                                coachId = currentEvent.hostId,
                                coachName = currentEvent.host.name,
                                coachAvatar = currentEvent.host.avatarUrl,
                                onSuccess = { chatId, chatName, chatAvatar, isGroup ->
                                    overlay = OverlayScreen.Chat(chatId, chatName, chatAvatar, isGroup)
                                },
                                onError = { errorMessage ->
                                    android.util.Log.e("MainActivity", "Failed to create chat: $errorMessage")
                                }
                            )
                        }
                    },
                    onShare = { title, sportType, location, date, time ->
                        shareActivity(context, title, sportType, location, date, time)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            is OverlayScreen.Payment -> com.example.damandroid.presentation.payment.ui.PaymentRoute(
                activityId = currentOverlay.activityId,
                amount = currentOverlay.amount,
                activityTitle = currentOverlay.activityTitle,
                viewModel = paymentViewModel,
                paymentSheet = paymentSheetState.value,
                onBack = { overlay = null },
                onPaymentSuccess = { activityId ->
                    overlay = OverlayScreen.PaymentSuccess(
                        activityId = activityId,
                        activityTitle = currentOverlay.activityTitle
                    )
                },
                modifier = Modifier.fillMaxSize()
            )
            is OverlayScreen.PaymentSuccess -> {
                val activityRepository = remember { com.example.damandroid.api.ActivityRoomRepository() }
                val coroutineScope = rememberCoroutineScope()
                
                com.example.damandroid.presentation.payment.ui.PaymentSuccessRoute(
                    activityId = currentOverlay.activityId,
                    activityTitle = currentOverlay.activityTitle,
                    onContinue = {
                        // Charger l'activité depuis l'API et naviguer vers ActivityRoom
                        // Le backend a déjà ajouté l'utilisateur comme participant lors de confirmPayment
                        coroutineScope.launch {
                            android.util.Log.d("MainActivity", "🔄 Loading activity ${currentOverlay.activityId} to navigate to ActivityRoom...")
                            when (val result = activityRepository.getActivity(currentOverlay.activityId)) {
                                is com.example.damandroid.api.ActivityRoomRepository.ActivityRoomResult.Success -> {
                                    val activityResponse = result.data
                                    
                                    // Convertir ActivityResponse en HomeActivity
                                    val homeActivityDto = activityResponse.toHomeActivityDto()
                                    val homeActivity = homeActivityDto.toDomain()
                                    
                                    android.util.Log.d("MainActivity", "✅ Activity loaded, navigating to ActivityRoom")
                                    // Naviguer vers ActivityRoom
                                    overlay = OverlayScreen.ActivityRoom(homeActivity)
                                }
                                is com.example.damandroid.api.ActivityRoomRepository.ActivityRoomResult.Error -> {
                                    android.util.Log.e("MainActivity", "❌ Error loading activity: ${result.message}")
                                    // En cas d'erreur, on peut quand même naviguer vers ActivityRoom avec les données minimales
                                    val homeActivity = com.example.damandroid.domain.model.HomeActivity(
                                        id = currentOverlay.activityId,
                                        title = currentOverlay.activityTitle,
                                        sportType = "",
                                        sportIcon = "🏃",
                                        hostName = "",
                                        hostAvatar = null,
                                        hostId = null,
                                        date = "",
                                        time = "",
                                        location = "",
                                        distance = "",
                                        spotsTotal = 0,
                                        spotsTaken = 0,
                                        level = "",
                                        isSaved = false,
                                        price = 0.0
                                    )
                                    overlay = OverlayScreen.ActivityRoom(homeActivity)
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            is OverlayScreen.Review -> {
                val reviewViewModel = remember {
                    com.example.damandroid.presentation.review.viewmodel.ReviewViewModel(
                        reviewApiService = RetrofitClient.reviewApiService
                    )
                }
                val reviewUiState by reviewViewModel.uiState.collectAsState()
                
                // Afficher le dialog de review
                if (reviewUiState.success) {
                    // Review soumis avec succès, fermer le dialog
                    LaunchedEffect(Unit) {
                        kotlinx.coroutines.delay(1000)
                        overlay = null
                        reviewViewModel.resetState()
                    }
                }
                
                com.example.damandroid.presentation.review.ui.ReviewDialog(
                    activityTitle = currentOverlay.activityTitle,
                    activityId = currentOverlay.activityId,
                    onDismiss = {
                        overlay = null
                        reviewViewModel.resetState()
                    },
                    onSubmit = { rating, comment ->
                        reviewViewModel.submitReview(
                            activityId = currentOverlay.activityId,
                            rating = rating,
                            comment = comment
                        )
                    }
                )
            }
            OverlayScreen.Achievements -> AchievementsRoute(
                viewModel = achievementsViewModel,
                onBack = { overlay = null },
                modifier = Modifier.fillMaxSize()
            )
            OverlayScreen.AICoach -> AICoachRoute(
                viewModel = aiCoachViewModel,
                onBack = { overlay = null },
                onStartChallenge = { overlay = OverlayScreen.Achievements },
                onFindPartner = { overlay = OverlayScreen.AIMatchmaker },
                modifier = Modifier.fillMaxSize()
            )
            OverlayScreen.AIMatchmaker -> AIMatchmakerRoute(
                viewModel = matchmakerViewModel,
                onBack = { overlay = null },
                modifier = Modifier.fillMaxSize()
            )
            OverlayScreen.QuickMatch -> QuickMatchRoute(
                viewModel = quickMatchViewModel,
                onBack = { overlay = null },
                modifier = Modifier.fillMaxSize()
            )
            is OverlayScreen.ActivityRoom -> ActivityRoomRoute(
                activity = currentOverlay.activity,
                achievementsViewModel = achievementsViewModel,
                onBack = { overlay = null },
                onLeave = { overlay = null },
                onMarkComplete = { overlay = null },
                modifier = Modifier.fillMaxSize()
            )
            OverlayScreen.EditProfile -> EditProfileRoute(
                viewModel = profileViewModel,
                onBack = { overlay = null },
                onSave = { overlay = null },
                modifier = Modifier.fillMaxSize()
            )
            OverlayScreen.ChangePassword -> ChangePasswordRoute(
                viewModel = profileViewModel,
                onBack = { overlay = null },
                modifier = Modifier.fillMaxSize()
            )
            OverlayScreen.Settings -> SettingsRoute(
                viewModel = settingsViewModel,
                onBack = { overlay = null },
                onApplyVerification = { overlay = OverlayScreen.ApplyVerification },
                onEditProfile = { overlay = OverlayScreen.EditProfile },
                onChangePassword = { overlay = OverlayScreen.ChangePassword },
                onPremium = { overlay = OverlayScreen.PremiumSubscription },
                onLanguage = { overlay = OverlayScreen.LanguageSelection },
                onFaceRecognition = { overlay = OverlayScreen.FaceRecognition(isRegistration = true) },
                onLogout = { 
                    verificationStore.clearVerificationStatus() // Effacer l'état de vérification au logout
                    onLogout() 
                },
                modifier = Modifier.fillMaxSize()
            )
            OverlayScreen.LanguageSelection -> {
                val activity = LocalContext.current as? MainActivity
                LanguageSelectionScreen(
                    onBack = { overlay = OverlayScreen.Settings },
                    onLanguageChanged = {
                        // Appliquer la nouvelle langue et redémarrer l'activité
                        // pour que tous les textes de l'application changent
                        if (activity != null) {
                            val newLanguage = com.example.damandroid.util.LocaleManager.getSavedLanguage(activity)
                            com.example.damandroid.util.LocaleManager.updateAppLocale(activity, newLanguage)
                            // Redémarrer l'activité pour appliquer la nouvelle langue partout
                            activity.recreate()
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            is OverlayScreen.FaceRecognition -> FaceRecognitionScreen(
                isRegistration = currentOverlay.isRegistration,
                onSuccess = { overlay = null },
                onBack = { overlay = null },
                modifier = Modifier.fillMaxSize()
            )
            OverlayScreen.ApplyVerification -> ApplyVerificationRoute(
                viewModel = applyVerificationViewModel,
                onBack = { overlay = null },
                onNavigateToCoachVerified = { coachName, confidenceScore, reasons ->
                    overlay = OverlayScreen.CoachVerified(
                        coachName = coachName,
                        confidenceScore = confidenceScore,
                        verificationReasons = reasons
                    )
                },
                modifier = Modifier.fillMaxSize()
            )
            is OverlayScreen.CoachVerified -> {
                com.example.damandroid.presentation.coachverified.ui.CoachVerifiedScreen(
                    coachName = currentOverlay.coachName,
                    confidenceScore = currentOverlay.confidenceScore,
                    verificationReasons = currentOverlay.verificationReasons,
                    onContinue = { overlay = null },
                    modifier = Modifier.fillMaxSize()
                )
            }
            OverlayScreen.CoachDashboard -> CoachDashboardRoute(
                onBack = { overlay = null },
                modifier = Modifier.fillMaxSize()
            )
            OverlayScreen.CreateSession -> {
                val createSessionViewModel = remember {
                    CreateSessionViewModel(
                        getSportCategories = GetSportCategories(createActivityRepository),
                        createActivity = CreateActivityUseCase(createActivityRepository)
                    )
                }
                CreateSessionRoute(
                    viewModel = createSessionViewModel,
                    onBack = { overlay = null },
                    onSuccess = {
                        overlay = null
                        activeTab = "home"
                        homeFeedViewModel.loadFeed()
                        homeFeedViewModel.showSuccessMessage("Session created successfully!")
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            is OverlayScreen.Chat -> {
                val chatViewModel = remember(currentOverlay.chatId) {
                    ChatViewModel(chatRepository, currentOverlay.chatId)
                }
                ChatRoute(
                    viewModel = chatViewModel,
                    chatName = currentOverlay.chatName,
                    chatAvatar = currentOverlay.chatAvatar,
                    chatId = currentOverlay.chatId,
                    isGroup = currentOverlay.isGroup,
                    onBack = { overlay = null },
                    onViewParticipants = {
                        overlay = OverlayScreen.ChatParticipants(
                            chatId = currentOverlay.chatId,
                            chatName = currentOverlay.chatName
                        )
                    },
                    onLeaveGroup = {
                        // Quitter le groupe et revenir à la liste des chats
                        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
                            try {
                                chatRepository.leaveGroup(currentOverlay.chatId)
                                // Rafraîchir la liste des chats
                                chatListViewModel.refresh()
                                // Revenir à la liste des chats
                                overlay = null
                            } catch (e: Exception) {
                                android.util.Log.e("MainActivity", "Error leaving group: ${e.message}", e)
                                // Afficher une erreur ou un message à l'utilisateur
                            }
                        }
                    },
                    onViewProfile = { userId ->
                        overlay = OverlayScreen.UserProfileDetails(userId)
                    },
                    onGetParticipants = { chatId ->
                        try {
                            chatRepository.getParticipants(chatId)
                        } catch (e: Exception) {
                            null
                        }
                    },
                    chatRepository = chatRepository,
                    modifier = Modifier.fillMaxSize()
                )
            }
            is OverlayScreen.ChatParticipants -> {
                var activityId by remember { mutableStateOf<String?>(null) }
                
                // Récupérer l'activityId depuis le chat
                LaunchedEffect(currentOverlay.chatId) {
                    try {
                        val chat = chatRepository.getChat(currentOverlay.chatId)
                        activityId = chat.activityId
                    } catch (e: Exception) {
                        // En cas d'erreur, on continue sans activityId
                        activityId = null
                    }
                }
                
                ParticipantsRoute(
                    chatId = currentOverlay.chatId,
                    chatName = currentOverlay.chatName,
                    onGetParticipants = chatRepository::getParticipants,
                    activityId = activityId,
                    onBack = { overlay = null },
                    modifier = Modifier.fillMaxSize()
                )
            }
            is OverlayScreen.UserProfileDetails -> {
                val profileRepository = remember { ProfileRepositoryImpl(ProfileRemoteDataSourceImpl()) }
                val getUserProfileById = remember {
                    GetUserProfileById(profileRepository)
                }
                UserProfileDetailsRoute(
                    userId = currentOverlay.userId,
                    getUserProfileById = getUserProfileById::invoke,
                    onBack = { overlay = null },
                    modifier = Modifier.fillMaxSize()
                )
            }
            OverlayScreen.UserSearch -> {
                val userSearchViewModel = remember {
                    UserSearchViewModel(chatRepository)
                }
                UserSearchRoute(
                    viewModel = userSearchViewModel,
                    onBack = { overlay = null },
                    onChatCreated = { chatId ->
                        // Find the chat to get its details
                        overlay = null
                        activeTab = "chat"
                        // Optionally navigate to the chat
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            OverlayScreen.PremiumSubscription -> {
                com.example.damandroid.presentation.premium.ui.PremiumSubscriptionRoute(
                    onBack = { overlay = null },
                    onUpgrade = { planType ->
                        // Handle subscription upgrade
                        // Stripe payment will be handled here when implemented
                        android.util.Log.d("MainActivity", "Upgrading to plan: $planType")
                    },
                    onNavigateToAnalytics = { overlay = OverlayScreen.PremiumAnalytics },
                    onNavigateToBilling = { overlay = OverlayScreen.BillingCenter },
                    onNavigateToNotifications = { overlay = OverlayScreen.PremiumNotifications },
                    onConfigureWhiteLabel = { overlay = OverlayScreen.WhiteLabelConfiguration },
                    modifier = Modifier.fillMaxSize()
                )
            }
            OverlayScreen.WhiteLabelConfiguration -> {
                com.example.damandroid.presentation.premium.whitelabel.ui.WhiteLabelConfigurationRoute(
                    viewModel = whiteLabelViewModel,
                    onBack = { overlay = null },
                    onUploadLogo = { overlay = OverlayScreen.UploadLogo },
                    onPickColor = { colorType ->
                        overlay = OverlayScreen.ColorPicker(colorType)
                    },
                    onPreview = { overlay = OverlayScreen.WhiteLabelPreview },
                    modifier = Modifier.fillMaxSize()
                )
            }
            OverlayScreen.UploadLogo -> {
                val currentLogoUrl = whiteLabelViewModel.getCurrentLogoUrl()
                com.example.damandroid.presentation.premium.whitelabel.ui.UploadLogoScreen(
                    currentLogoUrl = currentLogoUrl,
                    onLogoSelected = { logoUriString ->
                        // Stocker simplement l'URI - l'upload se fera lors de la sauvegarde
                        whiteLabelViewModel.updateDraftLogoUrl(logoUriString)
                        overlay = OverlayScreen.WhiteLabelConfiguration
                    },
                    onBack = { overlay = OverlayScreen.WhiteLabelConfiguration },
                    isLoading = false,
                    modifier = Modifier.fillMaxSize()
                )
            }
            is OverlayScreen.ColorPicker -> {
                val currentColor = whiteLabelViewModel.getCurrentColor(currentOverlay.colorType)
                com.example.damandroid.presentation.premium.whitelabel.ui.ColorPickerScreen(
                    currentColor = currentColor,
                    colorType = currentOverlay.colorType,
                    onColorSelected = { color ->
                        whiteLabelViewModel.updateDraftColor(currentOverlay.colorType, color)
                        overlay = OverlayScreen.WhiteLabelConfiguration
                    },
                    onBack = { overlay = OverlayScreen.WhiteLabelConfiguration },
                    modifier = Modifier.fillMaxSize()
                )
            }
            OverlayScreen.WhiteLabelPreview -> {
                whiteLabelViewModel.loadPreview()
                com.example.damandroid.presentation.premium.whitelabel.ui.WhiteLabelPreviewScreen(
                    viewModel = whiteLabelViewModel,
                    onBack = { overlay = OverlayScreen.WhiteLabelConfiguration }
                )
            }
            OverlayScreen.PremiumAnalytics -> {
                val analyticsViewModel = remember {
                    com.example.damandroid.presentation.premium.analytics.viewmodel.PremiumAnalyticsViewModel()
                }
                com.example.damandroid.presentation.premium.analytics.ui.PremiumAnalyticsScreen(
                    onBack = { overlay = OverlayScreen.PremiumSubscription },
                    viewModel = analyticsViewModel
                )
            }
            OverlayScreen.BillingCenter -> {
                val billingViewModel = remember {
                    com.example.damandroid.presentation.premium.billing.viewmodel.BillingViewModel()
                }
                com.example.damandroid.presentation.premium.billing.ui.BillingCenterScreen(
                    onBack = { overlay = OverlayScreen.PremiumSubscription },
                    viewModel = billingViewModel
                )
            }
            OverlayScreen.PremiumNotifications -> {
                val premiumNotificationsViewModel = remember {
                    com.example.damandroid.presentation.premium.notifications.viewmodel.PremiumNotificationsViewModel()
                }
                com.example.damandroid.presentation.premium.notifications.ui.PremiumNotificationsScreen(
                    onBack = { overlay = OverlayScreen.PremiumSubscription },
                    viewModel = premiumNotificationsViewModel,
                    modifier = Modifier.fillMaxSize()
                )
            }
            OverlayScreen.MonthlyReport -> {
                com.example.damandroid.presentation.premium.reports.ui.MonthlyReportScreen(
                    onBack = { overlay = null },
                    modifier = Modifier.fillMaxSize()
                )
            }
            null -> when (activeTab) {
                "home" -> HomeFeedRoute(
                    viewModel = homeFeedViewModel,
                    achievementsViewModel = achievementsViewModel,
                    onActivityClick = { activity -> overlay = OverlayScreen.ActivityRoom(activity) },
                    onSearchClick = { overlay = OverlayScreen.Discover },
                    onAISuggestionsClick = { activeTab = "map" },
                    onQuickMatchClick = { overlay = OverlayScreen.QuickMatch },
                    onAIMatchmakerClick = { overlay = OverlayScreen.AIMatchmaker },
                    onEventDetailsClick = { eventId -> overlay = OverlayScreen.EventDetails(eventId) },
                    onCreateClick = { overlay = OverlayScreen.CreateActivity },
                    onNotificationsClick = { activeTab = "notifications" },
                    onChatClick = { chatId, chatName, chatAvatar, isGroup ->
                        // Naviguer directement vers le chat de groupe avec les informations fournies
                        overlay = OverlayScreen.Chat(
                            chatId = chatId,
                            chatName = chatName,
                            chatAvatar = chatAvatar,
                            isGroup = isGroup
                        )
                        // Rafraîchir la liste des chats en arrière-plan pour qu'elle soit à jour
                        chatListViewModel.refresh()
                    },
                    onCoachDashboardClick = { overlay = OverlayScreen.CreateSession },
                    onPremiumClick = { overlay = OverlayScreen.PremiumSubscription },
                    modifier = Modifier.fillMaxSize()
                )
                "map" -> AISuggestionsRoute(
                    viewModel = sessionsViewModel,
                    onBack = { activeTab = "home" },
                    modifier = Modifier.fillMaxSize()
                )
                "chat" -> ChatListRoute(
                    viewModel = chatListViewModel,
                    onChatSelected = { chat ->
                        overlay = OverlayScreen.Chat(
                            chatId = chat.id,
                            chatName = chat.name,
                            chatAvatar = chat.avatarUrl,
                            isGroup = chat.isGroup
                        )
                    },
                    onNewChatClick = {
                        overlay = OverlayScreen.UserSearch
                    },
                    modifier = Modifier.fillMaxSize()
                )
                "notifications" -> NotificationsRoute(
                    viewModel = notificationsViewModel,
                    onBack = { activeTab = "home" },
                    isVisible = activeTab == "notifications", // L'écran est visible quand l'onglet est actif
                    onStartChat = { userId, userName ->
                        // Créer un chat avec l'utilisateur et naviguer vers l'écran de chat
                        // Utiliser LaunchedEffect pour gérer la création du chat de manière asynchrone
                        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
                            try {
                                val chatId = chatRepository.createChat(
                                    com.example.damandroid.api.CreateChatRequest(
                                        participantIds = listOf(userId)
                                    )
                                )
                                overlay = OverlayScreen.Chat(
                                    chatId = chatId,
                                    chatName = userName,
                                    chatAvatar = null,
                                    isGroup = false
                                )
                            } catch (e: Exception) {
                                android.util.Log.e("MainActivity", "Error creating chat: ${e.message}", e)
                            }
                        }
                    },
                    onReviewRequest = { activityId, activityTitle ->
                        overlay = OverlayScreen.Review(
                            activityId = activityId,
                            activityTitle = activityTitle
                        )
                    },
                    modifier = Modifier.fillMaxSize()
                )
                "profile" -> ProfileRoute(
                    viewModel = profileViewModel,
                    onSettingsClick = { overlay = OverlayScreen.Settings },
                    onAchievementsClick = { overlay = OverlayScreen.Achievements },
                    onLogoutClick = { onLogout() },
                    onCoachDashboardClick = {
                        overlay = OverlayScreen.CoachDashboard
                    },
                    modifier = Modifier.fillMaxSize()
                )
                else -> Unit
            }
        }

        if (overlay == null) {
            BottomNav(
                activeTab = activeTab,
                onTabChange = { activeTab = it },
                onAICoachClick = {
                    // Ouvrir AI Coach - la vérification de synchronisation Strava se fera dans le ViewModel
                    // Si Strava n'est pas synchronisé, l'écran de synchronisation s'affichera automatiquement
                    overlay = OverlayScreen.AICoach
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

private sealed interface OverlayScreen {
    data object QuickMatch : OverlayScreen
    data object AIMatchmaker : OverlayScreen
    data object AICoach : OverlayScreen
    data object Achievements : OverlayScreen
    data class CoachProfile(val coachId: String) : OverlayScreen
    data class EventDetails(val eventId: String) : OverlayScreen
    data object Discover : OverlayScreen
    data object CreateActivity : OverlayScreen
    data object Settings : OverlayScreen
    data object ApplyVerification : OverlayScreen
    data class CoachVerified(
        val coachName: String,
        val confidenceScore: Double,
        val verificationReasons: List<String>
    ) : OverlayScreen
    data object EditProfile : OverlayScreen
    data object ChangePassword : OverlayScreen
    data class ActivityRoom(val activity: HomeActivity) : OverlayScreen
    data class Chat(
        val chatId: String,
        val chatName: String,
        val chatAvatar: String?,
        val isGroup: Boolean = false
    ) : OverlayScreen
    data class ChatParticipants(
        val chatId: String,
        val chatName: String
    ) : OverlayScreen
    data object UserSearch : OverlayScreen
    data class UserProfileDetails(val userId: String) : OverlayScreen
    data object CoachDashboard : OverlayScreen
    data object CreateSession : OverlayScreen
    data class Payment(
        val activityId: String,
        val amount: Double,
        val activityTitle: String
    ) : OverlayScreen
    data class PaymentSuccess(
        val activityId: String,
        val activityTitle: String
    ) : OverlayScreen
    data class Review(
        val activityId: String,
        val activityTitle: String
    ) : OverlayScreen
    data object PremiumSubscription : OverlayScreen
    data object PremiumAnalytics : OverlayScreen
    data object BillingCenter : OverlayScreen
    data object PremiumNotifications : OverlayScreen
    data object MonthlyReport : OverlayScreen
    data object WhiteLabelConfiguration : OverlayScreen
    data object UploadLogo : OverlayScreen
    data class ColorPicker(val colorType: String) : OverlayScreen // "primary", "secondary", "accent"
    data object WhiteLabelPreview : OverlayScreen
    data object LanguageSelection : OverlayScreen
    data class FaceRecognition(val isRegistration: Boolean = false) : OverlayScreen
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    DamAndroidTheme {
        Greeting("Android")
    }
}

/**
 * Fonction pour partager une activité via Android Share Intent
 */
private fun shareActivity(
    context: Context,
    title: String,
    sportType: String,
    location: String,
    date: String,
    time: String
) {
    val shareText = buildString {
        append("🏃 Rejoignez-moi pour cette activité sportive !\n\n")
        append("📌 $title\n")
        append("⚽ Sport: $sportType\n")
        append("📍 Lieu: $location\n")
        append("📅 Date: $date\n")
        append("🕐 Heure: $time\n\n")
        append("Téléchargez Nexo Sports pour rejoindre cette activité et bien plus encore !")
    }
    
    val shareIntent = Intent().apply {
        action = Intent.ACTION_SEND
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, shareText)
        putExtra(Intent.EXTRA_SUBJECT, "Activité sportive: $title")
    }
    
    val chooserIntent = Intent.createChooser(shareIntent, "Partager l'activité")
    chooserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    
    try {
        context.startActivity(chooserIntent)
        android.util.Log.d("MainActivity", "✅ Share intent launched successfully")
    } catch (e: Exception) {
        android.util.Log.e("MainActivity", "❌ Error sharing activity: ${e.message}", e)
    }
}

