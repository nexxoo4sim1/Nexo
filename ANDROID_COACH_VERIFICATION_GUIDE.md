# 📱 Guide Android Jetpack Compose - Vérification Coach avec AI (ChatGPT)

## 🎯 Vue d'Ensemble

Ce guide explique comment implémenter la vérification de coach avec ChatGPT dans une application Android avec Jetpack Compose. Cette fonctionnalité permet de vérifier si un utilisateur est un coach professionnel en analysant les données du formulaire et les documents/images fournis.

### Fonctionnalités

- ✅ Envoi des données du formulaire de vérification
- ✅ Upload de documents/images (certifications, ID, licences)
- ✅ Analyse par ChatGPT (OpenAI)
- ✅ Affichage du résultat avec score de confiance
- ✅ Affichage des raisons de vérification
- ✅ Gestion des erreurs et mode fallback

---

## 🏗️ Architecture

### Structure des Couches

```
📁 data/
  ├── 📁 remote/
  │   ├── CoachVerificationApiService.kt      # Interface Retrofit
  │   └── CoachVerificationRemoteDataSource.kt # Data source remote
  ├── 📁 repository/
  │   └── CoachVerificationRepositoryImpl.kt   # Implémentation du repository
  └── 📁 dto/
      ├── CoachVerificationRequestDto.kt      # DTO pour la requête
      └── CoachVerificationResponseDto.kt     # DTO pour la réponse

📁 domain/
  ├── 📁 model/
  │   ├── CoachVerificationRequest.kt         # Modèle de requête
  │   └── CoachVerificationResult.kt          # Modèle de résultat
  ├── 📁 repository/
  │   └── CoachVerificationRepository.kt      # Interface repository
  └── 📁 usecase/
      └── VerifyCoachWithAIUseCase.kt

📁 presentation/
  ├── 📁 coachverification/
  │   ├── CoachVerificationViewModel.kt       # ViewModel
  │   ├── CoachVerificationScreen.kt          # Screen principal
  │   ├── VerificationForm.kt                 # Formulaire de vérification
  │   ├── DocumentUploadSection.kt            # Section upload documents
  │   └── VerificationResultDialog.kt         # Dialog de résultat
```

---

## 📦 Data Layer

### 1. DTOs (Data Transfer Objects)

Les DTOs sont déjà définis dans `CoachVerificationApiService.kt`. Voici la structure :

#### CoachVerificationAIRequest (déjà créé)

```kotlin
data class CoachVerificationAIRequest(
    val userType: String,
    val fullName: String,
    val email: String,
    val about: String,
    val specialization: String,
    val yearsOfExperience: String,
    val certifications: String,
    val location: String,
    val documents: List<String>, // URLs des images/documents
    val note: String? = null
)
```

#### CoachVerificationAIResponse (déjà créé)

```kotlin
data class CoachVerificationAIResponse(
    val isCoach: Boolean,
    val confidenceScore: Double, // 0.0 à 1.0
    val verificationReasons: List<String>,
    val aiAnalysis: String? = null,
    val documentAnalysis: DocumentAnalysisResult? = null
)

data class DocumentAnalysisResult(
    val documentsVerified: Int,
    val totalDocuments: Int,
    val documentTypes: List<String>,
    val isValid: Boolean
)
```

### 2. API Service (Retrofit)

Le service est déjà créé dans `CoachVerificationApiService.kt` :

```kotlin
interface CoachVerificationApiService {
    @POST("coach-verification/verify-with-ai")
    suspend fun verifyCoachWithAI(
        @Body request: CoachVerificationAIRequest
    ): Response<CoachVerificationAIResponse>
}
```

**Note :** L'authentification est gérée automatiquement par `AuthInterceptor` dans `RetrofitClient.kt`.

### 3. Use Case

Le use case est déjà créé dans `VerifyCoachWithAI.kt` :

```kotlin
class VerifyCoachWithAI(
    private val apiService: CoachVerificationApiService
) {
    suspend operator fun invoke(
        verificationApplication: VerificationApplication,
        additionalData: CoachVerificationAdditionalData
    ): Result<CoachVerificationAIResponse>
}
```

---

## 🎨 Presentation Layer

### 1. ViewModel

Créer ou modifier `ApplyVerificationViewModel.kt` pour intégrer la vérification AI :

```kotlin
package com.example.damandroid.presentation.applyverification.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.damandroid.domain.model.VerificationApplication
import com.example.damandroid.domain.model.CoachVerificationAdditionalData
import com.example.damandroid.domain.usecase.VerifyCoachWithAI
import com.example.damandroid.domain.usecase.SubmitVerificationApplication
import com.example.damandroid.api.CoachVerificationAIResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ApplyVerificationViewModel(
    private val verifyCoachWithAI: VerifyCoachWithAI,
    private val submitVerificationApplication: SubmitVerificationApplication
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(ApplyVerificationUiState())
    val uiState: StateFlow<ApplyVerificationUiState> = _uiState
    
    private val _verificationResult = MutableStateFlow<CoachVerificationAIResponse?>(null)
    val verificationResult: StateFlow<CoachVerificationAIResponse?> = _verificationResult
    
    fun submit() {
        val state = _uiState.value
        val options = state.formOptions ?: return
        val userType = state.selectedUserType.ifBlank { options.userTypes.firstOrNull().orEmpty() }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            
            val verificationApplication = VerificationApplication(
                userType = userType,
                fullName = state.fullName,
                email = state.email,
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
                        // 3. Si pas vérifié, afficher une erreur
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                error = "Les données ne correspondent pas à un profil coach. Score: ${(aiResult.confidenceScore * 100).toInt()}%"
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
}
```

### 2. Modifier ApplyVerificationScreen

Ajouter la navigation vers la page "Coach Verified" :

```kotlin
@Composable
fun ApplyVerificationRoute(
    viewModel: ApplyVerificationViewModel = viewModel(),
    onBack: (() -> Unit)? = null,
    onNavigateToCoachVerified: (CoachVerificationAIResponse) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val verificationResult by viewModel.verificationResult.collectAsState()
    
    // Si vérifié, naviguer vers la page Coach Verified
    LaunchedEffect(verificationResult) {
        verificationResult?.let { result ->
            if (result.isCoach && uiState.status == VerificationStatus.APPROVED) {
                onNavigateToCoachVerified(result)
            }
        }
    }
    
    ApplyVerificationScreen(
        state = uiState,
        onBack = onBack,
        onSubmit = viewModel::submit,
        onDismissResult = viewModel::onDismissResult,
        // ... autres callbacks
        modifier = modifier
    )
}
```

### 3. Page "Coach Verified"

La page est déjà créée dans `CoachVerifiedScreen.kt`. Utilisation :

```kotlin
@Composable
fun CoachVerifiedRoute(
    coachName: String,
    confidenceScore: Double,
    verificationReasons: List<String>,
    onContinue: () -> Unit
) {
    CoachVerifiedScreen(
        coachName = coachName,
        confidenceScore = confidenceScore,
        verificationReasons = verificationReasons,
        onContinue = onContinue
    )
}
```

---

## 🔧 Configuration dans MainActivity

### Ajouter le service dans RetrofitClient

Le service est déjà ajouté dans `RetrofitClient.kt` :

```kotlin
val coachVerificationApiService: CoachVerificationApiService = 
    retrofit.create(CoachVerificationApiService::class.java)
```

### Créer les instances dans MainActivity

```kotlin
// Dans MainActivity.kt
val coachVerificationApiService = RetrofitClient.coachVerificationApiService
val verifyCoachWithAI = VerifyCoachWithAI(coachVerificationApiService)

val applyVerificationViewModel = remember {
    ApplyVerificationViewModel(
        verifyCoachWithAI = verifyCoachWithAI,
        submitVerificationApplication = SubmitVerificationApplication(...)
    )
}
```

### Ajouter la navigation

```kotlin
// Dans MainActivity, dans le when (overlay)
is OverlayScreen.CoachVerified -> {
    CoachVerifiedScreen(
        coachName = currentOverlay.coachName,
        confidenceScore = currentOverlay.confidenceScore,
        verificationReasons = currentOverlay.verificationReasons,
        onContinue = { overlay = null }
    )
}

// Dans OverlayScreen sealed class
sealed class OverlayScreen {
    // ... autres écrans
    data class CoachVerified(
        val coachName: String,
        val confidenceScore: Double,
        val verificationReasons: List<String>
    ) : OverlayScreen()
}
```

---

## 📝 Utilisation Complète

### Exemple d'intégration

```kotlin
// 1. Dans votre navigation
composable("apply-verification") {
    ApplyVerificationRoute(
        viewModel = applyVerificationViewModel,
        onBack = { navController.popBackStack() },
        onNavigateToCoachVerified = { result ->
            navController.navigate("coach-verified") {
                // Passer les données
            }
        }
    )
}

// 2. Écran Coach Verified
composable("coach-verified") {
    val result = // Récupérer depuis les arguments
    CoachVerifiedRoute(
        coachName = result.fullName,
        confidenceScore = result.confidenceScore,
        verificationReasons = result.verificationReasons,
        onContinue = { navController.popBackStack() }
    )
}
```

---

## 🔐 Authentification

L'authentification est gérée automatiquement par `AuthInterceptor` dans `RetrofitClient.kt`. Le token JWT est ajouté automatiquement à chaque requête.

Si vous devez récupérer le token manuellement :

```kotlin
import com.example.damandroid.auth.UserSession

val token = UserSession.token
```

---

## 🎨 Améliorations Possibles

### 1. Upload de fichiers réels

Pour uploader de vrais fichiers (images, PDFs) :

1. Créer un endpoint d'upload dans le backend
2. Utiliser un File Picker dans Android
3. Uploader les fichiers vers un service de stockage (AWS S3, Cloudinary, etc.)
4. Récupérer les URLs et les passer à l'endpoint de vérification

### 2. Gestion d'images avec Coil

```kotlin
// Ajouter dans build.gradle.kts
implementation("io.coil-kt:coil-compose:2.5.0")

// Dans votre composable
AsyncImage(
    model = documentUrl,
    contentDescription = "Document",
    modifier = Modifier.size(100.dp)
)
```

### 3. Validation des champs

```kotlin
fun validateForm(): ValidationResult {
    return when {
        email.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
            ValidationResult.Error("Email invalide")
        }
        fullName.isBlank() -> {
            ValidationResult.Error("Le nom est requis")
        }
        // ... autres validations
        else -> ValidationResult.Success
    }
}
```

---

## 🐛 Gestion des Erreurs

Le service gère automatiquement les erreurs. Dans votre ViewModel :

```kotlin
.onFailure { error ->
    val errorMessage = when {
        error.message?.contains("401") == true -> "Non autorisé. Veuillez vous reconnecter."
        error.message?.contains("400") == true -> "Données invalides. Vérifiez vos informations."
        error.message?.contains("500") == true -> "Erreur serveur. Réessayez plus tard."
        else -> error.message ?: "Une erreur est survenue"
    }
    _uiState.update { it.copy(error = errorMessage) }
}
```

---

## ✅ Test

Pour tester :

1. Connectez-vous et récupérez le token JWT
2. Remplissez le formulaire avec des données de test
3. Ajoutez des URLs de documents (ou laissez vide)
4. Cliquez sur "Soumettre"
5. Si vérifié, la page "Coach Verified" s'affichera automatiquement

---

## 📚 Structure des Fichiers Existants

Vos fichiers existants :
- ✅ `CoachVerificationApiService.kt` - Service API
- ✅ `VerifyCoachWithAI.kt` - Use case
- ✅ `CoachVerifiedScreen.kt` - Page de résultat
- ✅ `CoachVerificationModel.kt` - Modèle de vérification

Fichiers à créer/modifier :
- 📝 `ApplyVerificationViewModel.kt` - Ajouter la vérification AI
- 📝 `ApplyVerificationScreen.kt` - Ajouter la navigation
- 📝 `MainActivity.kt` - Ajouter les instances et navigation

---

## 🎉 Résumé

Vous avez maintenant une implémentation complète de la vérification de coach avec ChatGPT dans votre application Android avec Jetpack Compose ! 

L'endpoint utilise **ChatGPT (OpenAI)** pour analyser les données et déterminer si un utilisateur est un coach professionnel, avec un score de confiance et des raisons détaillées.

Une fois le backend implémenté (voir `BACKEND_COACH_VERIFICATION_AI.md`), tout fonctionnera automatiquement ! 🚀

