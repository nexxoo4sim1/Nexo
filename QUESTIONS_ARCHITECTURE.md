# 🏗️ Questions sur l'Architecture - Validation du Projet Nexo

Ce document contient toutes les questions possibles sur l'architecture que le professeur pourrait poser lors de la validation, avec des réponses détaillées et des exemples de code.

---

## 📋 Table des Matières

1. [Contenu des Fichiers MVVM](#0-contenu-des-fichiers-mvvm)
2. [Questions Générales sur l'Architecture](#1-questions-générales-sur-larchitecture)
3. [Questions sur MVVM](#2-questions-sur-mvvm)
4. [Questions sur Clean Architecture](#3-questions-sur-clean-architecture)
5. [Questions sur les Couches](#4-questions-sur-les-couches)
6. [Questions sur la Gestion d'État](#5-questions-sur-la-gestion-détat)
7. [Questions sur les Patterns](#6-questions-sur-les-patterns)
8. [Questions sur la Scalabilité](#7-questions-sur-la-scalabilité)

---

## 0. Contenu des Fichiers MVVM

### 📄 **Qu'est-ce que contient le fichier Model (UiState) ?**

**Réponse :**
Le fichier **Model (UiState)** contient la **structure de données de l'état UI**.

**Contenu typique :**
- ✅ **data class** : Structure immuable pour l'état
- ✅ **Propriétés de l'état** : Toutes les données affichées dans l'UI
- ✅ **Valeurs par défaut** : Initialisation avec valeurs par défaut
- ✅ **Types simples** : String, Boolean, List, etc.

**Exemple concret : `ApplyVerificationUiState.kt`**
```kotlin
data class ApplyVerificationUiState(
    // États de chargement
    val isLoading: Boolean = false,
    
    // Données du formulaire
    val formOptions: VerificationFormOptions? = null,
    val selectedUserType: String = "",
    val fullName: String = "",
    val email: String = "",
    val about: String = "",
    val specialization: String = "",
    val yearsOfExperience: String = "",
    val certifications: String = "",
    val location: String = "",
    val website: String = "",
    val clubName: String = "",
    val sportFocus: String = "",
    val country: String = "",
    val documents: List<String> = emptyList(),
    val note: String = "",
    
    // Résultats
    val status: VerificationStatus = VerificationStatus.NONE,
    val submissionResult: VerificationSubmissionResult? = null,
    
    // Erreurs
    val error: String? = null
)
```

**Autre exemple : `AICoachUiState.kt`**
```kotlin
data class AICoachUiState(
    val isLoading: Boolean = false,
    val overview: AICoachOverview? = null,
    val error: String? = null,
    val selectedTab: AICoachTab = AICoachTab.OVERVIEW,
    val needsGoogleFitSync: Boolean = false,
    val weather: WeatherResponse? = null,
    val isLoadingWeather: Boolean = false,
    val youtubeVideos: List<YouTubeVideo> = emptyList(),
    val isLoadingVideos: Boolean = false
)
```

**Règles importantes :**
- ✅ **Immuable** : `data class` (pas de `var`, seulement `val`)
- ✅ **Valeurs par défaut** : Toutes les propriétés ont des valeurs par défaut
- ✅ **Types simples** : Pas de logique métier, seulement des données
- ✅ **Un seul fichier** : Un UiState par écran/fonctionnalité

---

### 🎨 **Qu'est-ce que contient le fichier UI (Screen/Composable) ?**

**Réponse :**
Le fichier **UI (Screen)** contient l'**interface utilisateur déclarative** avec Jetpack Compose.

**Contenu typique :**
- ✅ **Fonctions `@Composable`** : Composants UI déclaratifs
- ✅ **Observation de l'état** : `collectAsState()` pour observer le ViewModel
- ✅ **Composants Material** : TextField, Button, Card, etc.
- ✅ **Gestion des événements** : Appels aux fonctions du ViewModel
- ✅ **Layout et style** : Modifiers, couleurs, espacements

**Exemple concret : `ApplyVerificationScreen.kt`**
```kotlin
@Composable
fun ApplyVerificationRoute(
    viewModel: ApplyVerificationViewModel,
    onBack: (() -> Unit)? = null
) {
    // 1. Observer l'état du ViewModel
    val uiState by viewModel.uiState.collectAsState()
    val theme = rememberAppThemeColors(themeController.isDarkMode)
    
    // 2. Structure UI
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.backgroundGradient)
    ) {
        // 3. Affichage conditionnel selon l'état
        if (uiState.isLoading) {
            CircularProgressIndicator()
        } else {
            // 4. Formulaire
            OutlinedTextField(
                value = uiState.fullName,
                onValueChange = { viewModel.onFullNameChanged(it) }, // Appel ViewModel
                label = { Text("Nom complet") }
            )
            
            OutlinedTextField(
                value = uiState.email,
                onValueChange = { viewModel.onEmailChanged(it) },
                label = { Text("Email") }
            )
            
            // 5. Bouton avec action
            Button(
                onClick = { viewModel.submit() } // Appel ViewModel
            ) {
                Text("Soumettre")
            }
            
            // 6. Affichage des erreurs
            uiState.error?.let { error ->
                Text(
                    text = error,
                    color = Color.Red
                )
            }
        }
    }
}
```

**Structure typique d'un écran :**
1. **Observation de l'état** : `val uiState by viewModel.uiState.collectAsState()`
2. **Layout principal** : Column, Row, LazyColumn, etc.
3. **Composants UI** : TextField, Button, Card, etc.
4. **Appels ViewModel** : `viewModel.onEmailChanged()`, `viewModel.submit()`
5. **Affichage conditionnel** : `if (uiState.isLoading) { ... }`
6. **Gestion des erreurs** : `uiState.error?.let { ... }`

**Règles importantes :**
- ✅ **Pas de logique métier** : Seulement affichage et interaction
- ✅ **Appels ViewModel** : Toute action passe par le ViewModel
- ✅ **Réactif** : UI se met à jour automatiquement quand l'état change
- ✅ **Composable** : Fonctions marquées `@Composable`

---

### 🧠 **Qu'est-ce que contient le fichier ViewModel ?**

**Réponse :**
Le fichier **ViewModel** contient la **logique de présentation** et la **gestion de l'état**.

**Contenu typique :**
- ✅ **StateFlow** : Gestion de l'état UI (`MutableStateFlow` + `StateFlow`)
- ✅ **Use Cases** : Injection des Use Cases (logique métier)
- ✅ **Fonctions publiques** : Actions appelées par l'UI
- ✅ **Fonctions privées** : Logique interne
- ✅ **viewModelScope** : Coroutines pour opérations asynchrones
- ✅ **init {}** : Initialisation au démarrage

**Exemple concret : `ApplyVerificationViewModel.kt`**
```kotlin
class ApplyVerificationViewModel(
    // 1. Injection des Use Cases (Dependency Injection)
    private val getVerificationFormOptions: GetVerificationFormOptions,
    private val submitVerificationApplication: SubmitVerificationApplication,
    private val verifyCoachWithAI: VerifyCoachWithAI,
    private val updateCoachVerificationStatus: UpdateCoachVerificationStatus? = null,
    private val context: Context? = null
) : ViewModel() {
    
    // 2. État UI (StateFlow)
    private val _uiState = MutableStateFlow(ApplyVerificationUiState(isLoading = true))
    val uiState: StateFlow<ApplyVerificationUiState> = _uiState
    
    // 3. Autres StateFlow si nécessaire
    private val _verificationResult = MutableStateFlow<CoachVerificationAIResponse?>(null)
    val verificationResult: StateFlow<CoachVerificationAIResponse?> = _verificationResult
    
    // 4. Initialisation
    init {
        checkIfAlreadyVerified()
        loadForm()
    }
    
    // 5. Fonctions publiques (appelées par l'UI)
    fun onFullNameChanged(name: String) {
        _uiState.update { it.copy(fullName = name) }
    }
    
    fun onEmailChanged(email: String) {
        _uiState.update { it.copy(email = email) }
    }
    
    fun submit() {
        val state = _uiState.value
        
        // Validation
        if (state.email.isBlank()) {
            _uiState.update { it.copy(error = "Email requis") }
            return
        }
        
        // Appel Use Case
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            
            verifyCoachWithAI(application, additionalData)
                .onSuccess { result ->
                    _verificationResult.value = result
                    _uiState.update { it.copy(isLoading = false) }
                }
                .onFailure { error ->
                    _uiState.update { 
                        it.copy(isLoading = false, error = error.message) 
                    }
                }
        }
    }
    
    // 6. Fonctions privées (logique interne)
    private fun loadForm() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            runCatching { getVerificationFormOptions() }
                .onSuccess { options ->
                    _uiState.update { 
                        it.copy(isLoading = false, formOptions = options) 
                    }
                }
                .onFailure { error ->
                    _uiState.update { 
                        it.copy(isLoading = false, error = error.message) 
                    }
                }
        }
    }
    
    // 7. Nettoyage (optionnel)
    override fun onCleared() {
        super.onCleared()
        // Libérer les ressources si nécessaire
    }
}
```

**Structure typique d'un ViewModel :**
1. **Constructeur** : Injection des Use Cases et dépendances
2. **StateFlow** : `private val _uiState` + `val uiState` (public)
3. **init {}** : Initialisation (chargement initial)
4. **Fonctions publiques** : Appelées par l'UI (`onEmailChanged`, `submit`)
5. **Fonctions privées** : Logique interne (`loadForm`, `validate`)
6. **viewModelScope.launch** : Opérations asynchrones
7. **Mise à jour d'état** : `_uiState.update { it.copy(...) }`

**Règles importantes :**
- ✅ **Pas d'accès direct à l'UI** : ViewModel ne connaît pas Compose
- ✅ **StateFlow immuable** : `_uiState` privé, `uiState` public
- ✅ **Use Cases** : Toute logique métier via Use Cases
- ✅ **viewModelScope** : Coroutines automatiquement annulées
- ✅ **Validation** : Validation des données avant appels API

---

### 🔄 **Comment les 3 fichiers communiquent-ils ?**

**Réponse :**
**Flux de communication :**

```
┌─────────────────┐
│   UI (Screen)   │
│  Compose        │
└────────┬────────┘
         │ observe (collectAsState)
         │ appelle (viewModel.function())
         ↓
┌─────────────────┐
│   ViewModel     │
│  StateFlow      │
└────────┬────────┘
         │ utilise
         │ appelle (useCase.invoke())
         ↓
┌─────────────────┐
│   Use Case      │
│  Logique métier │
└────────┬────────┘
         │ utilise
         │ appelle (repository.getData())
         ↓
┌─────────────────┐
│   Repository    │
│  API/DB         │
└─────────────────┘
```

**Exemple concret :**

1. **UI observe l'état** :
```kotlin
val uiState by viewModel.uiState.collectAsState()
```

2. **UI appelle ViewModel** :
```kotlin
TextField(
    value = uiState.email,
    onValueChange = { viewModel.onEmailChanged(it) }
)
```

3. **ViewModel met à jour l'état** :
```kotlin
fun onEmailChanged(email: String) {
    _uiState.update { it.copy(email = email) }
}
```

4. **UI se met à jour automatiquement** (StateFlow réactif)

5. **ViewModel appelle Use Case** :
```kotlin
fun submit() {
    viewModelScope.launch {
        submitVerificationApplication(application)
            .onSuccess { /* ... */ }
    }
}
```

---

### 📊 **Résumé : Contenu de chaque fichier**

| Fichier | Contenu | Responsabilité |
|---------|---------|----------------|
| **Model (UiState)** | `data class` avec propriétés | Structure de données de l'état UI |
| **UI (Screen)** | Fonctions `@Composable` | Affichage et interaction utilisateur |
| **ViewModel** | Classe avec StateFlow et fonctions | Gestion de l'état et logique de présentation |

**Règles de séparation :**
- ✅ **Model** : Seulement des données (pas de logique)
- ✅ **UI** : Seulement affichage (pas de logique métier)
- ✅ **ViewModel** : Logique de présentation (pas d'affichage)

---

## 1. Questions Générales sur l'Architecture

### Q1 : **Quelle architecture avez-vous utilisée et pourquoi ?**

**Réponse :**
J'ai utilisé l'architecture **MVVM (Model-View-ViewModel)** combinée avec les principes de **Clean Architecture** :

**Structure en 3 couches :**
1. **Presentation Layer** : Jetpack Compose UI + ViewModels
2. **Domain Layer** : Use Cases + Domain Models (logique métier pure)
3. **Data Layer** : Repositories + Data Sources + API Services

**Avantages :**
- ✅ Séparation claire des responsabilités
- ✅ Testabilité (chaque couche peut être testée indépendamment)
- ✅ Maintenabilité (modifications isolées)
- ✅ Réutilisabilité (Use Cases réutilisables)
- ✅ Respect du principe SOLID

**Exemple concret :**
```
View (Compose) → observe → ViewModel (StateFlow) → calls → Repository → uses → DataSource (API)
```

**Fichiers clés :**
- `ApplyVerificationViewModel.kt` : Exemple de ViewModel
- `ApplyVerificationScreen.kt` : Exemple d'écran Compose
- `GetVerificationFormOptions.kt` : Exemple de Use Case
- `ChatRepository.kt` : Exemple de Repository

---

### Q2 : **Pourquoi avez-vous choisi MVVM plutôt que MVP ou MVC ?**

**Réponse :**
**MVVM est le standard Android moderne** pour plusieurs raisons :

1. **Intégration native** : ViewModel fait partie de Jetpack (AndroidX)
2. **Cycle de vie** : Gestion automatique du cycle de vie (survit aux rotations)
3. **StateFlow/LiveData** : Communication réactive entre ViewModel et UI
4. **Testabilité** : ViewModel peut être testé sans UI
5. **Jetpack Compose** : MVVM est recommandé par Google pour Compose

**Comparaison :**
- **MVC** : Trop couplé, difficile à tester
- **MVP** : Plus de code boilerplate, pas de gestion automatique du cycle de vie
- **MVVM** : ✅ Moderne, testable, intégré à Android

**Exemple :**
```kotlin
// ViewModel survit aux rotations d'écran
class ApplyVerificationViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ApplyVerificationUiState())
    val uiState: StateFlow<ApplyVerificationUiState> = _uiState
    // État préservé automatiquement
}
```

---

### Q3 : **Comment avez-vous organisé votre code en modules/packages ?**

**Réponse :**
**Structure par couches (Clean Architecture) :**

```
app/src/main/java/com/example/damandroid/
├── presentation/          # Presentation Layer
│   ├── applyverification/
│   │   ├── ui/           # Écrans Compose
│   │   ├── viewmodel/    # ViewModels
│   │   └── model/        # UI State Models
│   ├── chat/
│   ├── profile/
│   └── ...
├── domain/               # Domain Layer
│   ├── model/           # Domain Models (entités métier)
│   ├── usecase/         # Use Cases (logique métier)
│   └── repository/      # Interfaces Repository
├── data/                # Data Layer
│   ├── repository/      # Implémentations Repository
│   ├── datasource/      # API Services, Local DB
│   └── mapper/          # Mappers (API → Domain)
└── api/                 # Services API (Retrofit)
    ├── RetrofitClient.kt
    └── *ApiService.kt
```

**Avantages :**
- ✅ Séparation claire des responsabilités
- ✅ Facile de trouver le code (par fonctionnalité)
- ✅ Réutilisabilité (Use Cases partagés)
- ✅ Testabilité (chaque couche isolée)

---

## 2. Questions sur MVVM

### Q4 : **Comment fonctionne la communication entre View et ViewModel ?**

**Réponse :**
**Communication via StateFlow (réactive) :**

```kotlin
// Dans le ViewModel
class ApplyVerificationViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ApplyVerificationUiState(isLoading = true))
    val uiState: StateFlow<ApplyVerificationUiState> = _uiState
    
    fun submit() {
        _uiState.update { it.copy(isLoading = true) }
        // ... logique
        _uiState.update { it.copy(isLoading = false, error = null) }
    }
}

// Dans le UI (Compose)
@Composable
fun ApplyVerificationScreen(viewModel: ApplyVerificationViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    
    // UI se met à jour automatiquement quand uiState change
    if (uiState.isLoading) {
        CircularProgressIndicator()
    } else {
        // Afficher le contenu
    }
}
```

**Flux de données :**
```
User Action → UI → ViewModel.function() → Use Case → Repository → API
                                                              ↓
UI ← StateFlow ← ViewModel ← Use Case ← Repository ← API Response
```

**Avantages de StateFlow :**
- ✅ Réactif (UI se met à jour automatiquement)
- ✅ Thread-safe (coroutines)
- ✅ Survit aux rotations d'écran
- ✅ Pas de fuites mémoire (collectAsState avec lifecycle)

---

### Q5 : **Comment gérez-vous le cycle de vie dans MVVM ?**

**Réponse :**
**ViewModel gère automatiquement le cycle de vie :**

```kotlin
class ApplyVerificationViewModel : ViewModel() {
    init {
        // Exécuté une seule fois (même après rotation)
        loadForm()
    }
    
    override fun onCleared() {
        // Nettoyage quand le ViewModel est détruit
        super.onCleared()
        // Libérer les ressources (WebSocket, etc.)
    }
}
```

**viewModelScope :**
```kotlin
fun submit() {
    viewModelScope.launch {
        // Coroutine automatiquement annulée si ViewModel détruit
        val result = repository.getData()
        _uiState.update { it.copy(data = result) }
    }
}
```

**Avantages :**
- ✅ Survit aux rotations d'écran (état préservé)
- ✅ Pas de fuites mémoire (viewModelScope annulé automatiquement)
- ✅ Pas besoin de gérer manuellement le cycle de vie

---

### Q6 : **Montrez-moi un exemple concret de MVVM dans votre code**

**Réponse :**
**Exemple : ApplyVerificationViewModel**

```kotlin
// 1. ViewModel (ApplyVerificationViewModel.kt)
class ApplyVerificationViewModel(
    private val getVerificationFormOptions: GetVerificationFormOptions,
    private val submitVerificationApplication: SubmitVerificationApplication
) : ViewModel() {
    
    // État UI
    private val _uiState = MutableStateFlow(ApplyVerificationUiState(isLoading = true))
    val uiState: StateFlow<ApplyVerificationUiState> = _uiState
    
    init {
        loadForm() // Chargement initial
    }
    
    fun loadForm() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            runCatching { getVerificationFormOptions() }
                .onSuccess { options ->
                    _uiState.update { 
                        it.copy(isLoading = false, formOptions = options) 
                    }
                }
                .onFailure { error ->
                    _uiState.update { 
                        it.copy(isLoading = false, error = error.message) 
                    }
                }
        }
    }
    
    fun submit() {
        viewModelScope.launch {
            // Validation
            if (state.email.isBlank()) {
                _uiState.update { it.copy(error = "Email requis") }
                return@launch
            }
            
            // Appel Use Case
            submitVerificationApplication(application)
                .onSuccess { /* Succès */ }
                .onFailure { /* Erreur */ }
        }
    }
}

// 2. UI (ApplyVerificationScreen.kt)
@Composable
fun ApplyVerificationScreen(viewModel: ApplyVerificationViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    
    Column {
        if (uiState.isLoading) {
            CircularProgressIndicator()
        } else {
            // Formulaire
            TextField(
                value = uiState.email,
                onValueChange = { viewModel.onEmailChanged(it) }
            )
            
            Button(onClick = { viewModel.submit() }) {
                Text("Soumettre")
            }
            
            uiState.error?.let { error ->
                Text(error, color = Color.Red)
            }
        }
    }
}
```

**Flux complet :**
1. UI observe `uiState` via `collectAsState()`
2. User clique sur bouton → `viewModel.submit()`
3. ViewModel appelle Use Case → Repository → API
4. ViewModel met à jour `_uiState`
5. UI se recompose automatiquement (StateFlow)

---

## 3. Questions sur Clean Architecture

### Q7 : **Expliquez-moi les 3 couches de Clean Architecture**

**Réponse :**
**1. Presentation Layer (UI)**
- **Responsabilité** : Affichage et interaction utilisateur
- **Technologies** : Jetpack Compose, ViewModels
- **Dépendances** : Dépend uniquement de Domain Layer
- **Exemple** : `ApplyVerificationScreen.kt`, `ChatViewModel.kt`

**2. Domain Layer (Logique Métier)**
- **Responsabilité** : Logique métier pure (sans dépendances externes)
- **Contenu** : Use Cases, Domain Models, Interfaces Repository
- **Dépendances** : Aucune (couche la plus pure)
- **Exemple** : `GetVerificationFormOptions.kt`, `SubmitVerificationApplication.kt`

**3. Data Layer (Données)**
- **Responsabilité** : Accès aux données (API, Base de données locale)
- **Contenu** : Repositories (implémentations), Data Sources, Mappers
- **Dépendances** : Dépend de Domain Layer (implémente les interfaces)
- **Exemple** : `ChatRepository.kt`, `RetrofitClient.kt`

**Règle de dépendance :**
```
Presentation → Domain ← Data
     ↓            ↑
     └────────────┘
```
Les dépendances pointent toujours vers Domain (couche la plus pure).

---

### Q8 : **Pourquoi séparer en 3 couches ? Quels sont les avantages ?**

**Réponse :**
**Avantages de la séparation :**

1. **Testabilité** :
   - Domain Layer peut être testé sans UI ni API
   - Chaque couche testable indépendamment

2. **Maintenabilité** :
   - Changer l'UI n'affecte pas la logique métier
   - Changer l'API n'affecte pas la logique métier

3. **Réutilisabilité** :
   - Use Cases réutilisables dans différentes UIs
   - Domain Models partagés

4. **Indépendance** :
   - Domain Layer ne dépend de rien (pur Kotlin)
   - Facile de changer de framework UI ou API

**Exemple concret :**
```kotlin
// Domain Layer (pur Kotlin, testable sans Android)
class GetVerificationFormOptions(
    private val repository: VerificationRepository
) {
    suspend operator fun invoke(): VerificationFormOptions {
        return repository.getFormOptions()
    }
}

// Peut être testé avec JUnit (sans Android)
@Test
fun `getFormOptions should return options`() {
    val mockRepository = mock<VerificationRepository>()
    val useCase = GetVerificationFormOptions(mockRepository)
    // Test unitaire pur
}
```

---

### Q9 : **Comment les couches communiquent-elles entre elles ?**

**Réponse :**
**Communication via interfaces (Dependency Inversion) :**

```kotlin
// 1. Domain Layer : Interface (abstraction)
interface ChatRepository {
    suspend fun getMessages(chatId: String): List<ChatMessage>
    suspend fun sendMessage(message: ChatMessage): Result<ChatMessage>
}

// 2. Data Layer : Implémentation
class ChatRepositoryImpl(
    private val apiService: ChatApiService,
    private val localDataSource: ChatLocalDataSource
) : ChatRepository {
    override suspend fun getMessages(chatId: String): List<ChatMessage> {
        // Implémentation concrète
        return apiService.getMessages(chatId)
    }
}

// 3. Presentation Layer : Utilise l'interface
class ChatViewModel(
    private val repository: ChatRepository // Interface, pas l'implémentation
) : ViewModel() {
    fun loadMessages() {
        viewModelScope.launch {
            val messages = repository.getMessages(chatId)
            // ...
        }
    }
}
```

**Avantages :**
- ✅ Domain Layer ne connaît pas l'implémentation
- ✅ Facile de changer l'implémentation (mock pour tests)
- ✅ Respect du principe SOLID (Dependency Inversion)

---

## 4. Questions sur les Couches

### Q10 : **Qu'est-ce qu'un Use Case et pourquoi l'utiliser ?**

**Réponse :**
**Use Case = Cas d'usage métier (une action utilisateur)**

**Caractéristiques :**
- Une classe = Une action utilisateur
- Contient la logique métier pure
- Réutilisable dans différents contextes
- Testable indépendamment

**Exemple :**
```kotlin
// Use Case : Soumettre une demande de vérification
class SubmitVerificationApplication(
    private val repository: VerificationRepository
) {
    suspend operator fun invoke(
        application: VerificationApplication
    ): Result<VerificationStatus> {
        // 1. Validation métier
        if (application.email.isBlank()) {
            return Result.failure(IllegalArgumentException("Email requis"))
        }
        
        // 2. Appel repository
        return repository.submitApplication(application)
    }
}
```

**Utilisation dans ViewModel :**
```kotlin
class ApplyVerificationViewModel(
    private val submitVerificationApplication: SubmitVerificationApplication
) : ViewModel() {
    fun submit() {
        viewModelScope.launch {
            submitVerificationApplication(application)
                .onSuccess { /* Succès */ }
                .onFailure { /* Erreur */ }
        }
    }
}
```

**Avantages :**
- ✅ Logique métier centralisée
- ✅ Réutilisable (même Use Case pour UI et tests)
- ✅ Testable (mock du repository)
- ✅ Lisible (nom explicite : `SubmitVerificationApplication`)

---

### Q11 : **Quel est le rôle d'un Repository ?**

**Réponse :**
**Repository = Point d'accès unique aux données**

**Responsabilités :**
1. Abstraire la source de données (API, DB locale, cache)
2. Gérer la stratégie de cache
3. Mapper les données (API → Domain)
4. Gérer les erreurs réseau

**Exemple :**
```kotlin
class ChatRepositoryImpl(
    private val apiService: ChatApiService,
    private val localDataSource: ChatLocalDataSource
) : ChatRepository {
    
    override suspend fun getMessages(chatId: String): List<ChatMessage> {
        return try {
            // 1. Essayer API
            val apiMessages = apiService.getMessages(chatId)
            
            // 2. Sauvegarder en cache local
            localDataSource.saveMessages(chatId, apiMessages)
            
            // 3. Mapper vers Domain
            apiMessages.map { it.toDomain() }
        } catch (e: Exception) {
            // 4. Fallback sur cache local si erreur réseau
            localDataSource.getMessages(chatId).map { it.toDomain() }
        }
    }
}
```

**Avantages :**
- ✅ UI ne connaît pas la source de données (API ou DB)
- ✅ Facile de changer de stratégie (cache, offline)
- ✅ Logique centralisée (pas de duplication)

---

### Q12 : **Comment gérez-vous les mappers entre les couches ?**

**Réponse :**
**Mappers = Conversion entre modèles de différentes couches**

**Structure :**
```kotlin
// 1. API Model (Data Layer)
data class ApiChatMessage(
    val id: String,
    val text: String,
    val createdAt: String
)

// 2. Domain Model (Domain Layer)
data class ChatMessage(
    val id: String,
    val text: String,
    val createdAt: DateTime
)

// 3. Mapper (Data Layer)
fun ApiChatMessage.toDomain(): ChatMessage {
    return ChatMessage(
        id = this.id,
        text = this.text,
        createdAt = DateTime.parse(this.createdAt)
    )
}

// 4. Utilisation dans Repository
class ChatRepositoryImpl {
    suspend fun getMessages(): List<ChatMessage> {
        val apiMessages = apiService.getMessages()
        return apiMessages.map { it.toDomain() } // Mapping
    }
}
```

**Avantages :**
- ✅ Séparation claire (API Model ≠ Domain Model)
- ✅ Domain Layer reste pur (pas de dépendances API)
- ✅ Facile de changer l'API (seul le mapper change)

---

## 5. Questions sur la Gestion d'État

### Q13 : **Pourquoi utilisez-vous StateFlow plutôt que LiveData ?**

**Réponse :**
**StateFlow est moderne et plus puissant :**

**Avantages de StateFlow :**
1. **Coroutines natives** : Intégré avec Kotlin Coroutines
2. **Type-safe** : Compile-time safety
3. **Compose-friendly** : `collectAsState()` intégré
4. **Plus de contrôle** : `update {}` pour modifications atomiques
5. **Valeur initiale** : Toujours une valeur (pas nullable)

**Comparaison :**
```kotlin
// LiveData (ancien)
private val _uiState = MutableLiveData<UiState>()
val uiState: LiveData<UiState> = _uiState

// StateFlow (moderne)
private val _uiState = MutableStateFlow(UiState())
val uiState: StateFlow<UiState> = _uiState
```

**Utilisation dans Compose :**
```kotlin
// StateFlow
val uiState by viewModel.uiState.collectAsState() // ✅ Simple

// LiveData (nécessite observeAsState())
val uiState by viewModel.uiState.observeAsState() // Plus verbeux
```

---

### Q14 : **Comment gérez-vous plusieurs StateFlow dans un ViewModel ?**

**Réponse :**
**Plusieurs StateFlow pour séparer les préoccupations :**

```kotlin
class AchievementsViewModel : ViewModel() {
    
    // État principal (rétrocompatibilité)
    private val _uiState = MutableStateFlow(AchievementsUiState())
    val uiState: StateFlow<AchievementsUiState> = _uiState
    
    // États séparés par endpoint (nouveau système)
    private val _summaryState = MutableStateFlow<UiState<AchievementsOverview>>(UiState.Idle)
    val summaryState: StateFlow<UiState<AchievementsOverview>> = _summaryState.asStateFlow()
    
    private val _badgesState = MutableStateFlow<UiState<List<AchievementBadge>>>(UiState.Idle)
    val badgesState: StateFlow<UiState<List<AchievementBadge>>> = _badgesState.asStateFlow()
    
    private val _challengesState = MutableStateFlow<UiState<List<AchievementChallenge>>>(UiState.Idle)
    val challengesState: StateFlow<UiState<List<AchievementChallenge>>> = _challengesState.asStateFlow()
}
```

**Avantages :**
- ✅ Chargement indépendant de chaque endpoint
- ✅ Meilleure gestion des erreurs par endpoint
- ✅ Possibilité de rafraîchir seulement un endpoint spécifique

---

### Q15 : **Comment gérez-vous les erreurs dans votre architecture ?**

**Réponse :**
**Gestion d'erreurs multi-niveaux :**

```kotlin
// 1. Repository : Gestion des erreurs réseau
class ChatRepositoryImpl {
    suspend fun getMessages(): Result<List<ChatMessage>> {
        return try {
            val messages = apiService.getMessages()
            Result.success(messages.map { it.toDomain() })
        } catch (e: IOException) {
            Result.failure(NetworkException("Pas de connexion"))
        } catch (e: HttpException) {
            Result.failure(ServerException("Erreur serveur: ${e.code()}"))
        }
    }
}

// 2. ViewModel : Affichage des erreurs dans l'état UI
class ChatViewModel {
    fun loadMessages() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            
            repository.getMessages()
                .onSuccess { messages ->
                    _uiState.update { 
                        it.copy(isLoading = false, messages = messages) 
                    }
                }
                .onFailure { error ->
                    _uiState.update { 
                        it.copy(isLoading = false, error = error.message) 
                    }
                }
        }
    }
}

// 3. UI : Affichage visuel de l'erreur
@Composable
fun ChatScreen(viewModel: ChatViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    
    uiState.error?.let { error ->
        Surface(color = Color.Red) {
            Text(error, color = Color.White)
        }
    }
}
```

**Types d'erreurs gérées :**
- ✅ Erreurs réseau (timeout, pas de connexion)
- ✅ Erreurs serveur (500, 404, etc.)
- ✅ Erreurs de validation (champs invalides)
- ✅ Erreurs métier (utilisateur non autorisé)

---

## 6. Questions sur les Patterns

### Q16 : **Quels design patterns utilisez-vous ?**

**Réponse :**
**Patterns utilisés dans l'application :**

1. **MVVM (Model-View-ViewModel)**
   - Séparation UI / Logique
   - ViewModels pour gérer l'état

2. **Repository Pattern**
   - Point d'accès unique aux données
   - Abstraction de la source de données

3. **Use Case Pattern**
   - Une classe = Une action utilisateur
   - Logique métier centralisée

4. **Dependency Injection (Manuel)**
   - Injection via constructeur
   - Facilite les tests (mock)

5. **Observer Pattern**
   - StateFlow observe les changements
   - UI réactive aux mises à jour

6. **Singleton Pattern**
   - `UserSession` : Gestion de session
   - `RetrofitClient` : Client API unique

**Exemple Dependency Injection :**
```kotlin
// Injection via constructeur
class ApplyVerificationViewModel(
    private val getVerificationFormOptions: GetVerificationFormOptions,
    private val submitVerificationApplication: SubmitVerificationApplication
) : ViewModel() {
    // Facile de mock pour les tests
}

// Dans les tests
val mockUseCase = mock<GetVerificationFormOptions>()
val viewModel = ApplyVerificationViewModel(mockUseCase, ...)
```

---

### Q17 : **Comment gérez-vous la dépendance entre les couches ?**

**Réponse :**
**Dependency Inversion Principle (SOLID) :**

```kotlin
// 1. Domain Layer : Interface (abstraction)
interface ChatRepository {
    suspend fun getMessages(): List<ChatMessage>
}

// 2. Data Layer : Implémentation
class ChatRepositoryImpl : ChatRepository {
    override suspend fun getMessages(): List<ChatMessage> {
        // Implémentation
    }
}

// 3. Presentation Layer : Utilise l'interface
class ChatViewModel(
    private val repository: ChatRepository // Interface, pas l'implémentation
) : ViewModel()

// 4. Injection (création)
val repository: ChatRepository = ChatRepositoryImpl(apiService)
val viewModel = ChatViewModel(repository)
```

**Règle :**
- ✅ Domain Layer définit les interfaces
- ✅ Data Layer implémente les interfaces
- ✅ Presentation Layer utilise les interfaces
- ✅ Les dépendances pointent vers Domain (couche la plus pure)

---

## 7. Questions sur la Scalabilité

### Q18 : **Comment votre architecture supporte-t-elle la scalabilité ?**

**Réponse :**
**Architecture scalable à plusieurs niveaux :**

**1. Code scalable :**
- ✅ Modularité (couches séparées)
- ✅ Réutilisabilité (Use Cases partagés)
- ✅ Testabilité (tests unitaires faciles)

**2. Performance scalable :**
- ✅ Pagination pour les listes
- ✅ Cache local (évite les appels API répétés)
- ✅ Lazy loading des images
- ✅ Debouncing pour les recherches

**3. Backend scalable :**
- ✅ API REST stateless (facilement scalable horizontalement)
- ✅ WebSocket peut utiliser Redis pub/sub
- ✅ Base de données peut être répliquée

**Exemple pagination :**
```kotlin
class ChatViewModel {
    fun loadMoreMessages() {
        viewModelScope.launch {
            val nextPage = currentPage + 1
            val messages = repository.getMessages(chatId, page = nextPage)
            _uiState.update { 
                it.copy(messages = it.messages + messages) 
            }
        }
    }
}
```

---

### Q19 : **Comment ajouteriez-vous une nouvelle fonctionnalité ?**

**Réponse :**
**Processus structuré en 4 étapes :**

**1. Domain Layer (logique métier) :**
```kotlin
// Créer le Domain Model
data class NewFeatureData(...)

// Créer l'interface Repository
interface NewFeatureRepository {
    suspend fun getData(): NewFeatureData
}

// Créer le Use Case
class GetNewFeatureData(
    private val repository: NewFeatureRepository
) {
    suspend operator fun invoke(): Result<NewFeatureData> {
        return repository.getData()
    }
}
```

**2. Data Layer (implémentation) :**
```kotlin
// Implémenter le Repository
class NewFeatureRepositoryImpl(
    private val apiService: NewFeatureApiService
) : NewFeatureRepository {
    override suspend fun getData(): NewFeatureData {
        val apiData = apiService.getData()
        return apiData.toDomain() // Mapper
    }
}
```

**3. Presentation Layer (UI) :**
```kotlin
// Créer le ViewModel
class NewFeatureViewModel(
    private val getNewFeatureData: GetNewFeatureData
) : ViewModel() {
    private val _uiState = MutableStateFlow(NewFeatureUiState())
    val uiState: StateFlow<NewFeatureUiState> = _uiState
    
    fun loadData() {
        viewModelScope.launch {
            getNewFeatureData()
                .onSuccess { /* ... */ }
                .onFailure { /* ... */ }
        }
    }
}

// Créer l'écran Compose
@Composable
fun NewFeatureScreen(viewModel: NewFeatureViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    // UI
}
```

**4. Navigation :**
```kotlin
// Ajouter la route
sealed class Screen {
    object NewFeature : Screen()
}

// Ajouter dans le NavHost
composable("newFeature") {
    NewFeatureScreen(viewModel)
}
```

**Avantages :**
- ✅ Suit l'architecture existante
- ✅ Réutilisable (Use Case peut être utilisé ailleurs)
- ✅ Testable (chaque couche testable indépendamment)

---

## 📝 Checklist de Préparation

Avant la validation, assurez-vous de pouvoir :

- [ ] Expliquer les 3 couches de Clean Architecture
- [ ] Montrer un exemple concret de MVVM dans votre code
- [ ] Expliquer pourquoi StateFlow plutôt que LiveData
- [ ] Décrire le rôle d'un Use Case
- [ ] Expliquer comment les couches communiquent (interfaces)
- [ ] Justifier les choix architecturaux (MVVM, Clean Architecture)
- [ ] Montrer comment gérer les erreurs dans l'architecture
- [ ] Expliquer la scalabilité de l'architecture
- [ ] Décrire comment ajouter une nouvelle fonctionnalité

---

## 🎯 Points Clés à Retenir

1. ✅ **MVVM + Clean Architecture** : Architecture moderne et scalable
2. ✅ **3 couches** : Presentation → Domain ← Data
3. ✅ **StateFlow** : Gestion d'état réactive
4. ✅ **Use Cases** : Logique métier centralisée
5. ✅ **Repository Pattern** : Abstraction des données
6. ✅ **Dependency Inversion** : Domain Layer ne dépend de rien
7. ✅ **Testabilité** : Chaque couche testable indépendamment

---

*Document préparé pour la validation du projet Nexo - Questions sur l'Architecture*

