# 🔗 Intégration : Vérification Coach avec AI

Ce guide montre comment intégrer la vérification AI dans votre application Android.

---

## 📱 Utilisation dans le ViewModel

### Modifier ApplyVerificationViewModel

```kotlin
import com.example.damandroid.domain.usecase.VerifyCoachWithAI
import com.example.damandroid.api.CoachVerificationAIResponse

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
            
            // 1. Vérifier avec l'IA d'abord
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
            
            // Vérifier avec l'IA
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

---

## 🎨 Afficher la page "Coach Verified"

### Dans ApplyVerificationScreen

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

### Dans MainActivity

```kotlin
// Ajouter la navigation vers CoachVerifiedScreen
when (val currentOverlay = overlay) {
    // ... autres écrans
    
    is OverlayScreen.CoachVerified -> {
        CoachVerifiedScreen(
            coachName = currentOverlay.coachName,
            confidenceScore = currentOverlay.confidenceScore,
            verificationReasons = currentOverlay.verificationReasons,
            onContinue = { overlay = null }
        )
    }
}

// Dans OverlayScreen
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

## 🔧 Configuration dans MainActivity

```kotlin
// Créer l'instance du use case
val coachVerificationApiService = RetrofitClient.coachVerificationApiService
val verifyCoachWithAI = VerifyCoachWithAI(coachVerificationApiService)

// Dans le ViewModel
val applyVerificationViewModel = remember {
    ApplyVerificationViewModel(
        verifyCoachWithAI = verifyCoachWithAI,
        submitVerificationApplication = SubmitVerificationApplication(...)
    )
}
```

---

## ✅ Résumé

1. **Vérification AI** : Utilise `VerifyCoachWithAI` pour analyser les données
2. **Si vérifié** : Soumet la demande et affiche la page "Coach Verified"
3. **Si non vérifié** : Affiche une erreur avec le score de confiance

La page "Coach Verified" s'affichera automatiquement quand un coach est vérifié avec succès ! 🎉

