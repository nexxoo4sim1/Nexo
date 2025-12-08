package com.example.damandroid.presentation.premium.whitelabel.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.damandroid.api.RetrofitClient
import com.example.damandroid.api.WhiteLabelResponseDto
import com.example.damandroid.presentation.premium.whitelabel.model.WhiteLabelUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

class WhiteLabelViewModel : ViewModel() {
    
    private val _uiState = MutableStateFlow(WhiteLabelUiState())
    val uiState: StateFlow<WhiteLabelUiState> = _uiState.asStateFlow()
    
    init {
        loadWhiteLabel()
    }
    
    /**
     * Charge la configuration White Label de l'utilisateur
     */
    fun loadWhiteLabel() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val response = RetrofitClient.whiteLabelApiService.getMyWhiteLabel()
                if (response.isSuccessful) {
                    val savedConfig = response.body()
                    android.util.Log.d("WhiteLabelViewModel", "✅ Config loaded: ${savedConfig?.companyName}, ${savedConfig?.companyEmail}")
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        whiteLabel = savedConfig
                    )
                } else {
                    // Gérer le cas 404 - pas encore de configuration (c'est normal)
                    if (response.code() == 404) {
                        android.util.Log.d("WhiteLabelViewModel", "ℹ️ No White Label config found (404)")
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            whiteLabel = null // Pas d'erreur, juste pas encore de configuration
                        )
                    } else {
                        val errorMessage = extractErrorMessageSafely(response)
                        android.util.Log.e("WhiteLabelViewModel", "❌ Error loading White Label: $errorMessage")
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            error = errorMessage
                        )
                    }
                }
            } catch (e: java.io.EOFException) {
                // Le serveur retourne une réponse vide (body vide) - c'est normal s'il n'y a pas de configuration
                android.util.Log.d("WhiteLabelViewModel", "ℹ️ Empty response body - no White Label config yet")
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    whiteLabel = null // Pas d'erreur, juste pas encore de configuration
                )
            } catch (e: com.google.gson.JsonSyntaxException) {
                // Erreur de parsing JSON (probablement body vide aussi)
                android.util.Log.d("WhiteLabelViewModel", "ℹ️ JSON parsing error (likely empty body) - no White Label config yet")
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    whiteLabel = null // Pas d'erreur, juste pas encore de configuration
                )
            } catch (e: Exception) {
                android.util.Log.e("WhiteLabelViewModel", "❌ Error loading White Label: ${e.message}", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = extractUserFriendlyError(e)
                )
            }
        }
    }
    
    /**
     * Crée ou met à jour la configuration White Label
     */
    fun createOrUpdateWhiteLabel(
        logoUrl: String? = null,
        primaryColor: String? = null,
        secondaryColor: String? = null,
        accentColor: String? = null,
        fontFamily: String? = null,
        companyName: String? = null,
        companyEmail: String? = null,
        customDomain: String? = null,
        hideNexoBranding: Boolean? = null,
        footerText: String? = null,
        emailFromName: String? = null,
        emailFromAddress: String? = null,
        context: android.content.Context? = null
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null, success = null)
            try {
                // Fusionner les valeurs draft avec les valeurs existantes et les nouvelles valeurs
                val currentConfig = _uiState.value.whiteLabel
                
                // Utiliser les valeurs draft si disponibles, sinon les nouvelles valeurs, sinon les valeurs existantes
                var finalLogoUrl = _uiState.value.draftLogoUrl ?: (logoUrl ?: currentConfig?.logoUrl)
                
                // Si finalLogoUrl est une URI locale, uploader l'image d'abord
                if (finalLogoUrl != null && context != null && 
                    (finalLogoUrl.startsWith("content://") || finalLogoUrl.startsWith("file://"))) {
                    try {
                        val uri = android.net.Uri.parse(finalLogoUrl)
                        val userId = com.example.damandroid.auth.UserSession.user?.id
                            ?: throw IllegalStateException("User ID not found")
                        
                        val resolver = context.contentResolver
                        val mimeType = resolver.getType(uri) ?: "image/jpeg"
                        val extension = mimeType.substringAfter('/', "jpg")
                        val fileName = "logo_${System.currentTimeMillis()}.$extension"
                        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                            ?: throw IllegalArgumentException("Unable to read selected image")
                        
                        // Utiliser l'endpoint de profil pour uploader l'image
                        val token = com.example.damandroid.auth.UserSession.token
                            ?: throw IllegalStateException("Cannot upload logo without authentication token")
                        
                        val requestBody = bytes.toRequestBody(mimeType.toMediaType())
                        val multipart = MultipartBody.Part.createFormData("image", fileName, requestBody)
                        
                        // Upload via l'endpoint de profil
                        val uploadResponse = RetrofitClient.userApiService.uploadProfileImage(
                            bearerToken = "Bearer $token",
                            userId = userId,
                            image = multipart
                        )
                        
                        if (uploadResponse.isSuccessful) {
                            val updatedProfile = uploadResponse.body()
                            finalLogoUrl = updatedProfile?.profileImageUrl
                            if (finalLogoUrl == null || finalLogoUrl.isBlank()) {
                                android.util.Log.e("WhiteLabelViewModel", "❌ Logo uploaded but profileImageUrl is null or empty")
                                _uiState.value = _uiState.value.copy(
                                    isLoading = false,
                                    error = "L'image a été uploadée mais l'URL n'a pas été récupérée. Veuillez réessayer."
                                )
                                return@launch
                            }
                            android.util.Log.d("WhiteLabelViewModel", "✅ Logo uploaded successfully: $finalLogoUrl")
                        } else {
                            val errorMessage = extractErrorMessageSafely(uploadResponse)
                            android.util.Log.e("WhiteLabelViewModel", "❌ Error uploading logo: $errorMessage")
                            _uiState.value = _uiState.value.copy(
                                isLoading = false,
                                error = "Erreur lors de l'upload du logo: $errorMessage"
                            )
                            return@launch
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("WhiteLabelViewModel", "Error uploading logo: ${e.message}", e)
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            error = "Erreur lors de l'upload du logo: ${extractUserFriendlyError(e)}"
                        )
                        return@launch
                    }
                }
                val finalPrimaryColor = _uiState.value.draftPrimaryColor ?: (primaryColor ?: currentConfig?.primaryColor)
                val finalSecondaryColor = _uiState.value.draftSecondaryColor ?: (secondaryColor ?: currentConfig?.secondaryColor)
                val finalAccentColor = _uiState.value.draftAccentColor ?: (accentColor ?: currentConfig?.accentColor)
                val finalFontFamily = _uiState.value.draftFontFamily ?: (fontFamily ?: currentConfig?.fontFamily)
                
                // Pour les autres champs, utiliser les nouvelles valeurs ou les valeurs existantes
                val finalCompanyName = companyName ?: currentConfig?.companyName
                val finalCompanyEmail = companyEmail ?: currentConfig?.companyEmail
                val finalCustomDomain = customDomain ?: currentConfig?.customDomain
                val finalHideNexoBranding = hideNexoBranding ?: currentConfig?.hideNexoBranding
                val finalFooterText = footerText ?: currentConfig?.footerText
                val finalEmailFromName = emailFromName ?: currentConfig?.emailFromName
                val finalEmailFromAddress = emailFromAddress ?: currentConfig?.emailFromAddress
                
                // Validation des valeurs requises
                if (finalPrimaryColor == null || finalSecondaryColor == null || finalAccentColor == null) {
                    android.util.Log.e("WhiteLabelViewModel", "❌ Missing required colors")
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Veuillez définir toutes les couleurs (primaire, secondaire, accent) avant de sauvegarder."
                    )
                    return@launch
                }
                
                android.util.Log.d("WhiteLabelViewModel", "Saving White Label with values:")
                android.util.Log.d("WhiteLabelViewModel", "  logoUrl: $finalLogoUrl")
                android.util.Log.d("WhiteLabelViewModel", "  primaryColor: $finalPrimaryColor")
                android.util.Log.d("WhiteLabelViewModel", "  secondaryColor: $finalSecondaryColor")
                android.util.Log.d("WhiteLabelViewModel", "  accentColor: $finalAccentColor")
                android.util.Log.d("WhiteLabelViewModel", "  fontFamily: $finalFontFamily")
                android.util.Log.d("WhiteLabelViewModel", "  companyName: $finalCompanyName")
                android.util.Log.d("WhiteLabelViewModel", "  companyEmail: $finalCompanyEmail")
                
                val request = com.example.damandroid.api.CreateWhiteLabelRequest(
                    logoUrl = finalLogoUrl,
                    primaryColor = finalPrimaryColor,
                    secondaryColor = finalSecondaryColor,
                    accentColor = finalAccentColor,
                    fontFamily = finalFontFamily,
                    companyName = finalCompanyName,
                    companyEmail = finalCompanyEmail,
                    customDomain = finalCustomDomain,
                    hideNexoBranding = finalHideNexoBranding,
                    footerText = finalFooterText,
                    emailFromName = finalEmailFromName,
                    emailFromAddress = finalEmailFromAddress
                )
                
                try {
                    android.util.Log.d("WhiteLabelViewModel", "📤 Sending POST /white-label request...")
                    val response = RetrofitClient.whiteLabelApiService.createOrUpdateWhiteLabel(request)
                    android.util.Log.d("WhiteLabelViewModel", "📥 Response received: code=${response.code()}, isSuccessful=${response.isSuccessful}")
                    
                    if (response.isSuccessful) {
                        val savedConfig = response.body()
                        if (savedConfig == null) {
                            val rawBody = try {
                                response.errorBody()?.string() ?: "No error body"
                            } catch (e: Exception) {
                                "Error reading response: ${e.message}"
                            }
                            android.util.Log.e("WhiteLabelViewModel", "❌ White Label saved but response body is null. Response code: ${response.code()}, Raw body: $rawBody")
                            _uiState.value = _uiState.value.copy(
                                isLoading = false,
                                error = "Réponse invalide du serveur. Veuillez réessayer."
                            )
                            return@launch
                        }
                        
                        android.util.Log.d("WhiteLabelViewModel", "✅ White Label saved successfully: id=${savedConfig.id}, logoUrl=${savedConfig.logoUrl}")
                        
                        // Mettre à jour avec la configuration sauvegardée et effacer les valeurs draft
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            whiteLabel = savedConfig,
                            success = "White Label configuration saved successfully!",
                            draftLogoUrl = null,
                            draftPrimaryColor = null,
                            draftSecondaryColor = null,
                            draftAccentColor = null,
                            draftFontFamily = null
                        )
                        
                        // Recharger la configuration après un court délai pour s'assurer que tout est synchronisé
                        kotlinx.coroutines.delay(500)
                        loadWhiteLabel()
                    } else {
                        val errorMessage = extractErrorMessageSafely(response)
                        val rawBody = try {
                            response.errorBody()?.string() ?: "No error body"
                        } catch (e: Exception) {
                            "Error reading error body: ${e.message}"
                        }
                        android.util.Log.e("WhiteLabelViewModel", "❌ Error saving White Label: code=${response.code()}, message=$errorMessage, rawBody=$rawBody")
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            error = errorMessage
                        )
                    }
                } catch (e: Exception) {
                    android.util.Log.e("WhiteLabelViewModel", "❌ Exception while saving White Label: ${e.javaClass.simpleName}: ${e.message}", e)
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = extractUserFriendlyError(e)
                    )
                }
            } catch (e: Exception) {
                android.util.Log.e("WhiteLabelViewModel", "Error creating/updating White Label: ${e.message}", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = extractUserFriendlyError(e)
                )
            }
        }
    }
    
    /**
     * Active ou désactive White Label
     */
    fun toggleWhiteLabel(enabled: Boolean) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null, success = null)
            try {
                val request = com.example.damandroid.api.ToggleWhiteLabelRequest(enabled = enabled)
                val response = RetrofitClient.whiteLabelApiService.toggleWhiteLabel(request)
                if (response.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        whiteLabel = response.body(),
                        success = if (enabled) "White Label activated!" else "White Label deactivated!"
                    )
                } else {
                    val errorMessage = extractErrorMessageSafely(response)
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = errorMessage
                    )
                }
            } catch (e: Exception) {
                android.util.Log.e("WhiteLabelViewModel", "Error toggling White Label: ${e.message}", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = extractUserFriendlyError(e)
                )
            }
        }
    }
    
    /**
     * Charge la prévisualisation
     */
    fun loadPreview() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val response = RetrofitClient.whiteLabelApiService.getPreview()
                if (response.isSuccessful) {
                    val preview = response.body()
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        whiteLabel = preview?.whiteLabel,
                        previewCSS = preview?.previewCSS,
                        previewHTML = preview?.previewHTML
                    )
                } else {
                    val errorMessage = extractErrorMessageSafely(response)
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = errorMessage
                    )
                }
            } catch (e: Exception) {
                android.util.Log.e("WhiteLabelViewModel", "Error loading preview: ${e.message}", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = extractUserFriendlyError(e)
                )
            }
        }
    }
    
    /**
     * Efface les messages d'erreur
     */
    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
    
    /**
     * Efface les messages de succès
     */
    fun clearSuccess() {
        _uiState.value = _uiState.value.copy(success = null)
    }
    
    /**
     * Met à jour temporairement une couleur (draft) avant sauvegarde
     */
    fun updateDraftColor(colorType: String, color: String) {
        _uiState.value = when (colorType) {
            "primary" -> _uiState.value.copy(draftPrimaryColor = color)
            "secondary" -> _uiState.value.copy(draftSecondaryColor = color)
            "accent" -> _uiState.value.copy(draftAccentColor = color)
            else -> _uiState.value
        }
        android.util.Log.d("WhiteLabelViewModel", "Updated draft $colorType: $color")
    }
    
    /**
     * Upload le logo et met à jour le draft logo URL
     * Stocke simplement l'URI locale - l'upload se fera lors de la sauvegarde
     */
    fun uploadLogo(uri: android.net.Uri, context: android.content.Context) {
        // Stocker simplement l'URI locale - l'upload se fera lors de la sauvegarde
        val uriString = uri.toString()
        _uiState.value = _uiState.value.copy(draftLogoUrl = uriString)
        android.util.Log.d("WhiteLabelViewModel", "Logo URI stored: $uriString")
    }
    
    /**
     * Met à jour temporairement le logo URL (draft) avant sauvegarde
     */
    fun updateDraftLogoUrl(logoUrl: String?) {
        _uiState.value = _uiState.value.copy(draftLogoUrl = logoUrl)
        android.util.Log.d("WhiteLabelViewModel", "Updated draft logoUrl: $logoUrl")
    }
    
    /**
     * Efface les valeurs temporaires (draft)
     */
    fun clearDraftValues() {
        _uiState.value = _uiState.value.copy(
            draftLogoUrl = null,
            draftPrimaryColor = null,
            draftSecondaryColor = null,
            draftAccentColor = null,
            draftFontFamily = null
        )
    }
    
    /**
     * Récupère la valeur actuelle d'une couleur (draft ou depuis whiteLabel)
     */
    fun getCurrentColor(colorType: String): String {
        val draft = when (colorType) {
            "primary" -> _uiState.value.draftPrimaryColor
            "secondary" -> _uiState.value.draftSecondaryColor
            "accent" -> _uiState.value.draftAccentColor
            else -> null
        }
        if (draft != null) return draft
        
        return when (colorType) {
            "primary" -> _uiState.value.whiteLabel?.primaryColor ?: "#1A1A2E"
            "secondary" -> _uiState.value.whiteLabel?.secondaryColor ?: "#FFFFFF"
            "accent" -> _uiState.value.whiteLabel?.accentColor ?: "#FFD700"
            else -> "#000000"
        }
    }
    
    /**
     * Récupère l'URL du logo actuel (draft ou depuis whiteLabel)
     */
    fun getCurrentLogoUrl(): String? {
        return _uiState.value.draftLogoUrl ?: _uiState.value.whiteLabel?.logoUrl
    }
    
    /**
     * Extrait un message d'erreur lisible depuis le body de la réponse de manière sécurisée
     */
    private fun extractErrorMessageSafely(response: retrofit2.Response<*>): String {
        return try {
            val errorBody = response.errorBody()
            if (errorBody == null) {
                return getDefaultErrorMessage(response.code())
            }
            
            val errorBodyString = try {
                errorBody.string()
            } catch (e: Exception) {
                android.util.Log.e("WhiteLabelViewModel", "Error reading error body: ${e.message}")
                return getDefaultErrorMessage(response.code())
            }
            
            if (errorBodyString.isBlank()) {
                return getDefaultErrorMessage(response.code())
            }
            
            // Essayer d'extraire le message depuis le JSON
            if (errorBodyString.contains("\"message\"")) {
                val messageMatch = Regex("\"message\"\\s*:\\s*\"([^\"]+)\"").find(errorBodyString)
                messageMatch?.groupValues?.get(1) ?: errorBodyString
            } else {
                errorBodyString
            }
        } catch (e: Exception) {
            android.util.Log.e("WhiteLabelViewModel", "Error extracting error message: ${e.message}")
            getDefaultErrorMessage(response.code())
        }
    }
    
    /**
     * Extrait un message d'erreur depuis une String (pour compatibilité)
     */
    private fun extractErrorMessage(errorBody: String?): String {
        if (errorBody.isNullOrBlank()) return "Une erreur est survenue"
        
        return try {
            // Essayer d'extraire le message depuis le JSON
            if (errorBody.contains("\"message\"")) {
                val messageMatch = Regex("\"message\"\\s*:\\s*\"([^\"]+)\"").find(errorBody)
                messageMatch?.groupValues?.get(1) ?: errorBody
            } else {
                errorBody
            }
        } catch (e: Exception) {
            android.util.Log.e("WhiteLabelViewModel", "Error parsing error message: ${e.message}")
            "Une erreur est survenue"
        }
    }
    
    /**
     * Retourne un message d'erreur par défaut selon le code HTTP
     */
    private fun getDefaultErrorMessage(code: Int): String {
        return when (code) {
            401 -> "Vous n'êtes pas autorisé à accéder à cette fonctionnalité"
            403 -> "Accès refusé. Vérifiez votre abonnement Premium Platinum"
            404 -> "Configuration non trouvée"
            500 -> "Erreur serveur. Veuillez réessayer plus tard"
            else -> "Une erreur est survenue (Code: $code)"
        }
    }
    
    /**
     * Extrait un message d'erreur convivial depuis une Exception
     */
    private fun extractUserFriendlyError(e: Exception): String {
        return when {
            e.message?.contains("Unable to resolve host") == true -> 
                "Problème de connexion. Vérifiez votre connexion internet"
            e.message?.contains("timeout") == true -> 
                "La requête a expiré. Veuillez réessayer"
            e.message?.contains("End of input") == true -> 
                "Réponse invalide du serveur. Veuillez réessayer"
            else -> e.message ?: "Une erreur est survenue"
        }
    }
}

