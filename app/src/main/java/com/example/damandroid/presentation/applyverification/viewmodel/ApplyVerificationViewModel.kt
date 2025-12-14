package com.example.damandroid.presentation.applyverification.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.damandroid.domain.model.VerificationApplication
import com.example.damandroid.domain.model.VerificationStatus
import com.example.damandroid.domain.model.CoachVerificationAdditionalData
import com.example.damandroid.domain.usecase.GetVerificationFormOptions
import com.example.damandroid.domain.usecase.SubmitVerificationApplication
import com.example.damandroid.domain.usecase.VerifyCoachWithAI
import com.example.damandroid.domain.usecase.UpdateCoachVerificationStatus
import com.example.damandroid.api.CoachVerificationAIResponse
import com.example.damandroid.presentation.applyverification.model.ApplyVerificationUiState
import com.example.damandroid.auth.UserSession
import com.example.damandroid.data.local.CoachVerificationStore
import com.example.damandroid.api.RetrofitClient
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ApplyVerificationViewModel(
    private val getVerificationFormOptions: GetVerificationFormOptions,
    private val submitVerificationApplication: SubmitVerificationApplication,
    private val verifyCoachWithAI: VerifyCoachWithAI,
    private val updateCoachVerificationStatus: UpdateCoachVerificationStatus? = null,
    private val context: Context? = null
) : ViewModel() {
    
    private val verificationStore = context?.let { CoachVerificationStore(it) }

    private val _uiState = MutableStateFlow(ApplyVerificationUiState(isLoading = true))
    val uiState: StateFlow<ApplyVerificationUiState> = _uiState
    
    private val _verificationResult = MutableStateFlow<CoachVerificationAIResponse?>(null)
    val verificationResult: StateFlow<CoachVerificationAIResponse?> = _verificationResult
    
    // État pour indiquer si l'utilisateur est déjà vérifié
    private val _isAlreadyVerified = MutableStateFlow<CoachVerificationStore.VerificationData?>(null)
    val isAlreadyVerified: StateFlow<CoachVerificationStore.VerificationData?> = _isAlreadyVerified

    init {
        checkIfAlreadyVerified()
        loadForm()
    }
    
    /**
     * Vérifie si l'utilisateur est déjà vérifié comme coach
     * Peut être appelée publiquement pour recharger les données
     */
    fun checkIfAlreadyVerified() {
        viewModelScope.launch {
            try {
                val token = UserSession.token
                if (token == null) {
                    android.util.Log.d("ApplyVerificationViewModel", "No token available, skipping verification check")
                    return@launch
                }
                
                // D'abord vérifier le store local
                val localVerificationData = verificationStore?.getVerificationData()
                if (localVerificationData != null) {
                    android.util.Log.d("ApplyVerificationViewModel", "Found verification in local store")
                    _isAlreadyVerified.value = localVerificationData
                    return@launch
                }
                
                // Ensuite vérifier le backend
                android.util.Log.d("ApplyVerificationViewModel", "Checking verification status from backend...")
                val userApiService = RetrofitClient.userApiService
                val response = userApiService.getProfile("Bearer $token")
                
                if (response.isSuccessful) {
                    val userResponse = response.body()
                    android.util.Log.d("ApplyVerificationViewModel", "Profile response: isCoachVerified=${userResponse?.isCoachVerified}")
                    
                    if (userResponse?.isCoachVerified == true && userResponse.coachVerificationData != null) {
                        val verificationData = userResponse.coachVerificationData
                        val coachName = verificationData.coachName ?: userResponse.name ?: "Coach"
                        val confidenceScore = verificationData.confidenceScore ?: 0.0
                        val verificationReasons = verificationData.verificationReasons ?: emptyList()
                        
                        val verificationDataObj = CoachVerificationStore.VerificationData(
                            isVerified = true,
                            coachName = coachName,
                            confidenceScore = confidenceScore,
                            verificationReasons = verificationReasons
                        )
                        
                        // Sauvegarder dans le store local
                        verificationStore?.saveVerificationStatus(
                            isVerified = true,
                            coachName = coachName,
                            confidenceScore = confidenceScore,
                            verificationReasons = verificationReasons
                        )
                        
                        _isAlreadyVerified.value = verificationDataObj
                        android.util.Log.d("ApplyVerificationViewModel", "User is already verified as coach")
                    } else {
                        android.util.Log.d("ApplyVerificationViewModel", "User is not verified as coach")
                        _isAlreadyVerified.value = null
                    }
                } else {
                    android.util.Log.w("ApplyVerificationViewModel", "Failed to fetch profile: ${response.code()}")
                    _isAlreadyVerified.value = null
                }
            } catch (e: Exception) {
                android.util.Log.e("ApplyVerificationViewModel", "Error checking verification status: ${e.message}", e)
                _isAlreadyVerified.value = null
            }
        }
    }

    fun loadForm() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            runCatching { getVerificationFormOptions() }
                .onSuccess { options ->
                    val defaultUserType = options.userTypes.firstOrNull().orEmpty()
                    val defaultCountry = options.countries.firstOrNull().orEmpty()
                    val userEmail = UserSession.user?.email ?: ""
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            formOptions = options,
                            selectedUserType = defaultUserType,
                            country = defaultCountry,
                            email = userEmail // Initialiser avec l'email de l'utilisateur connecté
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = throwable.message ?: "Unable to load verification form"
                        )
                    }
                }
        }
    }
    
    /**
     * Charge les données existantes depuis le backend et pré-remplit le formulaire
     */
    fun loadExistingData() {
        viewModelScope.launch {
            try {
                val token = UserSession.token
                if (token == null) {
                    android.util.Log.w("ApplyVerificationViewModel", "No token available, cannot load existing data")
                    return@launch
                }
                
                android.util.Log.d("ApplyVerificationViewModel", "Loading existing verification data from backend...")
                val userApiService = RetrofitClient.userApiService
                val response = userApiService.getProfile("Bearer $token")
                
                // Récupérer aussi les données de vérification depuis le store local
                val localVerificationData = verificationStore?.getVerificationData()
                
                if (response.isSuccessful) {
                    val userResponse = response.body()
                    if (userResponse != null) {
                        android.util.Log.d("ApplyVerificationViewModel", "Profile loaded: name=${userResponse.name}, about=${userResponse.about}, location=${userResponse.location}")
                        
                        // Extraire les informations depuis les raisons de vérification
                        var extractedYearsOfExperience = ""
                        var extractedCertifications = ""
                        var extractedSpecialization = ""
                        
                        val allReasons = (userResponse.coachVerificationData?.verificationReasons ?: emptyList()) + 
                                       (localVerificationData?.verificationReasons ?: emptyList())
                        
                        allReasons.forEach { reason ->
                            // Extraire les années d'expérience
                            val yearsMatch = Regex("(\\d+)\\s*(?:years?|années?|ans?)", RegexOption.IGNORE_CASE).find(reason)
                            if (yearsMatch != null && extractedYearsOfExperience.isEmpty()) {
                                extractedYearsOfExperience = "${yearsMatch.groupValues[1]} years"
                            }
                            
                            // Extraire les certifications
                            if (reason.contains("certification", ignoreCase = true) || 
                                reason.contains("licence", ignoreCase = true) ||
                                reason.contains("diplôme", ignoreCase = true)) {
                                if (extractedCertifications.isEmpty()) {
                                    extractedCertifications = reason
                                } else {
                                    extractedCertifications += ", $reason"
                                }
                            }
                            
                            // Extraire la spécialisation
                            if (reason.contains("spécialisation", ignoreCase = true) || 
                                reason.contains("specialization", ignoreCase = true)) {
                                val specializationMatch = Regex("(?:spécialisation|specialization)[:：]?\\s*(.+)", RegexOption.IGNORE_CASE).find(reason)
                                if (specializationMatch != null) {
                                    extractedSpecialization = specializationMatch.groupValues[1].trim()
                                }
                            }
                        }
                        
                        // Générer un texte "about" par défaut si vide, basé sur les informations disponibles
                        val defaultAbout = if (userResponse.about.isNullOrBlank()) {
                            val parts = mutableListOf<String>()
                            userResponse.name?.let { parts.add("Je suis $it") }
                            extractedYearsOfExperience.ifEmpty { 
                                userResponse.sportsInterests?.firstOrNull()?.let { 
                                    parts.add("avec une expérience dans $it")
                                }
                            }
                            extractedSpecialization.ifEmpty {
                                userResponse.sportsInterests?.joinToString(", ")?.let {
                                    parts.add("spécialisé en $it")
                                }
                            }
                            userResponse.location?.let { parts.add("basé à $it") }
                            if (parts.isNotEmpty()) {
                                parts.joinToString(". ") + "."
                            } else {
                                "Coach passionné avec de l'expérience dans le domaine du sport et du fitness."
                            }
                        } else {
                            userResponse.about
                        }
                        
                        // Pré-remplir le formulaire avec les données existantes
                        _uiState.update { currentState ->
                            currentState.copy(
                                fullName = userResponse.name ?: currentState.fullName,
                                email = userResponse.email ?: currentState.email,
                                about = defaultAbout.ifEmpty { currentState.about },
                                location = userResponse.location ?: currentState.location,
                                // Utiliser la spécialisation extraite ou depuis sportsInterests
                                specialization = extractedSpecialization.ifEmpty { 
                                    userResponse.sportsInterests?.joinToString(", ") ?: currentState.specialization 
                                },
                                // Utiliser les années d'expérience extraites
                                yearsOfExperience = extractedYearsOfExperience.ifEmpty { currentState.yearsOfExperience },
                                // Utiliser les certifications extraites
                                certifications = extractedCertifications.ifEmpty { currentState.certifications }
                            )
                        }
                        
                        android.util.Log.d("ApplyVerificationViewModel", "Form pre-filled with existing data: years=$extractedYearsOfExperience, certs=$extractedCertifications, spec=$extractedSpecialization")
                    } else {
                        android.util.Log.w("ApplyVerificationViewModel", "Profile response body is null")
                    }
                } else {
                    android.util.Log.w("ApplyVerificationViewModel", "Failed to load profile: ${response.code()}")
                }
            } catch (e: Exception) {
                android.util.Log.e("ApplyVerificationViewModel", "Error loading existing data: ${e.message}", e)
            }
        }
    }

    fun onUserTypeSelected(type: String) {
        _uiState.update { it.copy(selectedUserType = type) }
    }

    fun onFullNameChanged(name: String) {
        _uiState.update { it.copy(fullName = name) }
    }

    fun onEmailChanged(email: String) {
        _uiState.update { it.copy(email = email) }
    }

    fun onCountrySelected(country: String) {
        _uiState.update { it.copy(country = country) }
    }

    fun onDocumentsChanged(documents: List<String>) {
        _uiState.update { it.copy(documents = documents) }
    }

    fun onAboutChanged(text: String) {
        _uiState.update { it.copy(about = text) }
    }

    fun onSpecializationChanged(value: String) {
        _uiState.update { it.copy(specialization = value) }
    }

    fun onClubNameChanged(value: String) {
        _uiState.update { it.copy(clubName = value) }
    }

    fun onSportFocusChanged(value: String) {
        _uiState.update { it.copy(sportFocus = value) }
    }

    fun onYearsOfExperienceSelected(value: String) {
        _uiState.update { it.copy(yearsOfExperience = value) }
    }

    fun onCertificationsChanged(value: String) {
        _uiState.update { it.copy(certifications = value) }
    }

    fun onLocationChanged(value: String) {
        _uiState.update { it.copy(location = value) }
    }

    fun onWebsiteChanged(value: String) {
        _uiState.update { it.copy(website = value) }
    }

    fun onNoteChanged(value: String) {
        _uiState.update { it.copy(note = value) }
    }

    fun submit() {
        val state = _uiState.value
        val options = state.formOptions ?: return
        val userType = state.selectedUserType.ifBlank { options.userTypes.firstOrNull().orEmpty() }
////*********************
        // Validation de l'email
        val email = state.email.ifBlank { UserSession.user?.email ?: "" }
        if (email.isBlank()) {
            _uiState.update { 
                it.copy(error = "L'email est requis pour la vérification") 
            }
            return
        }
        
        // Validation du format email
        val emailPattern = android.util.Patterns.EMAIL_ADDRESS
        if (!emailPattern.matcher(email).matches()) {
            _uiState.update { 
                it.copy(error = "Format d'email invalide") 
            }
            return
        }
        
        // Validation du champ "about" (requis par le backend)
        if (state.about.isBlank()) {
            _uiState.update { 
                it.copy(error = "Le champ 'À propos' est requis pour la vérification") 
            }
            return
        }
        
        // Validation du champ "fullName" (requis)
        if (state.fullName.isBlank()) {
            _uiState.update { 
                it.copy(error = "Le nom complet est requis pour la vérification") 
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            
            val verificationApplication = VerificationApplication(
                userType = userType,
                fullName = state.fullName,
                email = email,
                country = state.country,
                documents = state.documents,
                note = state.note
            )
            
            val additionalData = CoachVerificationAdditionalData(
                about = state.about,
                specialization = state.specialization,
                yearsOfExperience = state.yearsOfExperience,
                certifications = state.certifications,
                location = state.location
            )
            
            // 1. Vérifier avec l'IA d'abord
            verifyCoachWithAI(verificationApplication, additionalData)
                .onSuccess { aiResult ->
                    _verificationResult.value = aiResult
                    
                    if (aiResult.isCoach) {
                        val coachName = state.fullName.ifBlank { "Coach" }
                        
                        // Sauvegarder l'état de vérification localement
                        verificationStore?.saveVerificationStatus(
                            isVerified = true,
                            coachName = coachName,
                            confidenceScore = aiResult.confidenceScore,
                            verificationReasons = aiResult.verificationReasons
                        )
                        
                        // Mettre à jour l'état isAlreadyVerified immédiatement
                        val verificationDataObj = CoachVerificationStore.VerificationData(
                            isVerified = true,
                            coachName = coachName,
                            confidenceScore = aiResult.confidenceScore,
                            verificationReasons = aiResult.verificationReasons
                        )
                        _isAlreadyVerified.value = verificationDataObj
                        android.util.Log.d("ApplyVerificationViewModel", "Updated isAlreadyVerified with new verification data")
                        
                        // Enregistrer dans MongoDB via le backend
                        val userId = UserSession.user?.id
                        if (userId != null && updateCoachVerificationStatus != null) {
                            updateCoachVerificationStatus(
                                userId = userId,
                                isCoachVerified = true,
                                coachName = coachName,
                                confidenceScore = aiResult.confidenceScore,
                                verificationReasons = aiResult.verificationReasons
                            ).onSuccess {
                                // Recharger les données depuis le backend pour s'assurer qu'elles sont à jour
                                android.util.Log.d("ApplyVerificationViewModel", "Verification saved to MongoDB, reloading data...")
                                checkIfAlreadyVerified()
                            }.onFailure { error ->
                                android.util.Log.e("ApplyVerificationViewModel", "Failed to save verification to MongoDB: ${error.message}")
                            }
                        }
                        
                        // 2. Si vérifié, soumettre la demande
                        runCatching {
                            submitVerificationApplication(verificationApplication)
                        }.onSuccess { result ->
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    submissionResult = result,
                                    status = result.status
                                )
                            }
                        }.onFailure { throwable ->
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    error = throwable.message ?: "Failed to submit verification"
                                )
                            }
                        }
                    } else {
                        // 3. Si pas vérifié, ne pas mettre d'erreur, l'alerte sera affichée
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                error = null // Pas d'erreur, on affichera l'alerte
                            )
                        }
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = "Erreur lors de la vérification AI: ${throwable.message}"
                        )
                    }
                }
        }
    }

    fun onDismissResult() {
        _uiState.update { it.copy(submissionResult = null) }
    }
    
    fun dismissVerificationResult() {
        _verificationResult.value = null
    }
}

