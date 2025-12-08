# 🤖 Guide : Modèle de Vérification Coach basé sur les Données et Images

Ce guide explique comment utiliser le modèle `CoachVerificationModel` pour vérifier si un utilisateur est un coach en analysant :
1. **Les données remplies** dans le formulaire de vérification
2. **Les images/documents** envoyés pour vérification

---

## 📋 Le Modèle : `CoachVerificationModel`

Le modèle analyse plusieurs critères pour déterminer si un utilisateur est un coach :

### Critères analysés :

1. **Type d'utilisateur** (30% du score)
   - Vérifie si `userType` contient "coach", "trainer", "entraîneur"

2. **Spécialisation** (20% du score)
   - Vérifie si une spécialisation est fournie

3. **Certifications** (20% du score)
   - Vérifie si des certifications sont mentionnées

4. **Documents/Images** (20% du score)
   - Vérifie si des documents de vérification sont envoyés

5. **Expérience** (10% du score)
   - Vérifie si des années d'expérience sont fournies

6. **Description** (10% du score)
   - Analyse le contenu de la description pour des mots-clés de coach

### Structure du modèle :

```kotlin
data class CoachVerificationModel(
    // Données du formulaire
    val userType: String,
    val fullName: String,
    val about: String,
    val specialization: String,
    val yearsOfExperience: String,
    val certifications: String,
    val location: String,
    
    // Documents/images envoyés
    val documents: List<String>,
    
    // Résultat de la vérification
    val isCoach: Boolean,                    // true si c'est un coach
    val confidenceScore: Double,            // Score 0.0 à 1.0
    val verificationReasons: List<String>   // Raisons de la vérification
)
```

---

## 🔧 Utilisation

### 1. Dans un ViewModel

```kotlin
import com.example.damandroid.domain.usecase.VerifyCoachFromData
import com.example.damandroid.domain.model.VerificationApplication
import com.example.damandroid.domain.model.CoachVerificationAdditionalData

class ApplyVerificationViewModel(
    private val verifyCoachFromData: VerifyCoachFromData
) : ViewModel() {
    
    fun verifyCoach(
        verificationApplication: VerificationApplication,
        about: String,
        specialization: String,
        yearsOfExperience: String,
        certifications: String,
        location: String
    ) {
        viewModelScope.launch {
            val additionalData = CoachVerificationAdditionalData(
                about = about,
                specialization = specialization,
                yearsOfExperience = yearsOfExperience,
                certifications = certifications,
                location = location
            )
            
            val verificationResult = verifyCoachFromData(
                verificationApplication,
                additionalData
            )
            
            // Utiliser le résultat
            if (verificationResult.isCoach) {
                println("✅ C'est un coach! Score: ${verificationResult.confidenceScore}")
                verificationResult.verificationReasons.forEach { reason ->
                    println("  - $reason")
                }
            } else {
                println("❌ Ce n'est pas un coach. Score: ${verificationResult.confidenceScore}")
            }
        }
    }
}
```

### 2. Dans le formulaire de vérification

```kotlin
@Composable
fun ApplyVerificationScreen(
    viewModel: ApplyVerificationViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    
    // Quand l'utilisateur soumet le formulaire
    Button(
        onClick = {
            val verificationApplication = VerificationApplication(
                userType = uiState.selectedUserType,
                fullName = uiState.fullName,
                email = uiState.email,
                country = uiState.country,
                documents = uiState.documents, // URLs des images/documents
                note = uiState.note
            )
            
            val additionalData = CoachVerificationAdditionalData(
                about = uiState.about,
                specialization = uiState.specialization,
                yearsOfExperience = uiState.yearsOfExperience,
                certifications = uiState.certifications,
                location = uiState.location
            )
            
            // Vérifier si c'est un coach
            viewModel.verifyCoach(verificationApplication, additionalData)
        }
    ) {
        Text("Soumettre")
    }
}
```

### 3. Affichage du résultat

```kotlin
@Composable
fun VerificationResult(
    verificationModel: CoachVerificationModel
) {
    Column {
        if (verificationModel.isCoach) {
            // Afficher le badge coach
            CoachBadge()
            
            Text(
                text = "Score de confiance: ${(verificationModel.confidenceScore * 100).toInt()}%",
                style = MaterialTheme.typography.bodyMedium
            )
            
            // Afficher les raisons
            Text("Raisons de la vérification:")
            verificationModel.verificationReasons.forEach { reason ->
                Text("• $reason")
            }
        } else {
            Text("Ce profil ne correspond pas à un coach")
        }
    }
}
```

---

## 🎯 Exemple complet

```kotlin
class ApplyVerificationViewModel(
    private val verifyCoachFromData: VerifyCoachFromData
) : ViewModel() {
    
    private val _verificationResult = MutableStateFlow<CoachVerificationModel?>(null)
    val verificationResult: StateFlow<CoachVerificationModel?> = _verificationResult
    
    fun submitVerification(uiState: ApplyVerificationUiState) {
        viewModelScope.launch {
            val verificationApplication = VerificationApplication(
                userType = uiState.selectedUserType,
                fullName = uiState.fullName,
                email = uiState.email,
                country = uiState.country,
                documents = uiState.documents, // Images/documents uploadés
                note = uiState.note
            )
            
            val additionalData = CoachVerificationAdditionalData(
                about = uiState.about,
                specialization = uiState.specialization,
                yearsOfExperience = uiState.yearsOfExperience,
                certifications = uiState.certifications,
                location = uiState.location
            )
            
            // Vérifier avec le modèle
            val result = verifyCoachFromData(verificationApplication, additionalData)
            _verificationResult.value = result
            
            // Si c'est un coach, continuer avec la soumission
            if (result.isCoach) {
                // Soumettre la demande de vérification
                submitVerificationApplication(verificationApplication)
            } else {
                // Afficher un message d'erreur
                _uiState.update { 
                    it.copy(error = "Les données ne correspondent pas à un profil coach")
                }
            }
        }
    }
}
```

---

## 📊 Score de Confiance

Le modèle calcule un score de confiance entre 0.0 et 1.0 :

- **≥ 0.5** : C'est un coach ✅
- **< 0.5** : Ce n'est pas un coach ❌

### Calcul du score :

```
Score = 
  + 0.3 si userType = "coach/trainer"
  + 0.2 si spécialisation fournie
  + 0.2 si certifications fournies
  + 0.2 si documents/images envoyés
  + 0.1 si expérience fournie
  + 0.1 si description contient mots-clés coach
  - 0.3 si détecté comme propriétaire de club
```

---

## 🔍 Analyse des Documents/Images

Pour analyser les images/documents envoyés, vous pouvez :

1. **Vérifier le type de fichier** :
   - PDF de certification
   - Image de carte d'identité
   - Image de licence

2. **Analyser le contenu** (avec OCR ou ML) :
   - Extraire le texte des documents
   - Détecter des mots-clés (certification, license, etc.)
   - Vérifier la validité des documents

### Exemple d'extension pour analyser les images :

```kotlin
suspend fun analyzeDocuments(documents: List<String>): DocumentAnalysisResult {
    // Analyser chaque document/image
    // Utiliser OCR ou ML pour extraire des informations
    // Retourner un résultat d'analyse
}
```

---

## ✅ Checklist

- [x] Modèle `CoachVerificationModel` créé
- [x] Use case `VerifyCoachFromData` créé
- [ ] Intégrer dans le ViewModel de vérification
- [ ] Afficher le résultat dans l'UI
- [ ] (Optionnel) Ajouter l'analyse des images avec OCR/ML
- [ ] Tester avec différents profils

---

## 🚀 Résumé

Le modèle `CoachVerificationModel` analyse :
- ✅ Les données du formulaire (type, spécialisation, certifications, etc.)
- ✅ Les documents/images envoyés
- ✅ Calcule un score de confiance
- ✅ Détermine si c'est un coach ou non

Utilisez `VerifyCoachFromData` pour vérifier automatiquement si un utilisateur est un coach ! 🎉

