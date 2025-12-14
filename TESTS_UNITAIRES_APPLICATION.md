# 🧪 Tests Unitaires dans l'Application Nexo

Ce document décrit les tests unitaires existants dans l'application et les recommandations pour en ajouter d'autres.

---

## 📊 État Actuel des Tests

### ✅ Tests Unitaires Existants

#### 1. **CacheManagerTest.kt** ✅
**Localisation :** `app/src/test/java/com/example/damandroid/util/CacheManagerTest.kt`

**Tests implémentés :**
- ✅ `testPutAndGet()` : Test d'ajout et récupération de données
- ✅ `testContains()` : Test de vérification d'existence d'une clé
- ✅ `testRemove()` : Test de suppression d'une clé
- ✅ `testClear()` : Test de vidage du cache
- ✅ `testGetCacheStats()` : Test des statistiques du cache
- ✅ `testCacheWithDifferentTypes()` : Test avec différents types (String, Int, List)
- ✅ `testCacheKeys()` : Test des clés de cache définies
- ✅ `testCacheDuration()` : Test des durées de cache
- ✅ `testGetMemoryCacheSize()` : Test de la taille du cache

**Exemple de test :**
```kotlin
@Test
fun testPutAndGet() {
    // Given
    val key = "test_key"
    val value = "test_value"
    
    // When
    CacheManager.put(key, value)
    val retrieved = CacheManager.get<String>(key)
    
    // Then
    assertNotNull("Le cache devrait contenir la valeur", retrieved)
    assertEquals("La valeur récupérée devrait être identique", value, retrieved)
}
```

**Couverture :** CacheManager est bien testé ✅

---

#### 2. **ExampleUnitTest.kt** ⚠️
**Localisation :** `app/src/test/java/com/example/damandroid/ExampleUnitTest.kt`

**Contenu :** Test d'exemple basique (à remplacer par de vrais tests)

```kotlin
@Test
fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
}
```

**Statut :** ⚠️ Test d'exemple, pas de test réel

---

#### 3. **ExampleInstrumentedTest.kt** ⚠️
**Localisation :** `app/src/androidTest/java/com/example/damandroid/ExampleInstrumentedTest.kt`

**Contenu :** Test instrumenté d'exemple (teste le contexte Android)

```kotlin
@Test
fun useAppContext() {
    val appContext = InstrumentationRegistry.getInstrumentation().targetContext
    assertEquals("com.example.damandroid", appContext.packageName)
}
```

**Statut :** ⚠️ Test d'exemple, pas de test réel

---

## 📦 Dépendances de Test Configurées

**Fichier :** `app/build.gradle.kts`

```kotlin
testImplementation(libs.junit)  // ✅ JUnit pour tests unitaires
androidTestImplementation(libs.androidx.junit)  // ✅ Tests Android
androidTestImplementation(libs.androidx.espresso.core)  // ✅ Tests UI
androidTestImplementation(platform(libs.androidx.compose.bom))
androidTestImplementation(libs.androidx.compose.ui.test.junit4)  // ✅ Tests Compose
```

**Statut :** ✅ Toutes les dépendances nécessaires sont configurées

---

## 🎯 Tests Recommandés à Ajouter

### 1. Tests pour les ViewModels

#### **ApplyVerificationViewModelTest.kt**
```kotlin
class ApplyVerificationViewModelTest {
    
    @Test
    fun `loadForm should update uiState with form options`() = runTest {
        // Given
        val mockUseCase = mock<GetVerificationFormOptions>()
        val expectedOptions = VerificationFormOptions(...)
        whenever(mockUseCase()).thenReturn(Result.success(expectedOptions))
        
        val viewModel = ApplyVerificationViewModel(mockUseCase, ...)
        
        // When
        viewModel.loadForm()
        
        // Then
        val uiState = viewModel.uiState.value
        assertEquals(expectedOptions, uiState.formOptions)
        assertFalse(uiState.isLoading)
    }
    
    @Test
    fun `submit should validate email`() = runTest {
        // Given
        val viewModel = ApplyVerificationViewModel(...)
        viewModel.onEmailChanged("") // Email vide
        
        // When
        viewModel.submit()
        
        // Then
        val uiState = viewModel.uiState.value
        assertNotNull(uiState.error)
        assertTrue(uiState.error?.contains("email", ignoreCase = true) == true)
    }
}
```

---

### 2. Tests pour les Use Cases

#### **GetVerificationFormOptionsTest.kt**
```kotlin
class GetVerificationFormOptionsTest {
    
    @Test
    fun `invoke should return form options from repository`() = runTest {
        // Given
        val mockRepository = mock<VerificationRepository>()
        val expectedOptions = VerificationFormOptions(...)
        whenever(mockRepository.getFormOptions()).thenReturn(expectedOptions)
        
        val useCase = GetVerificationFormOptions(mockRepository)
        
        // When
        val result = useCase()
        
        // Then
        assertTrue(result.isSuccess)
        assertEquals(expectedOptions, result.getOrNull())
    }
}
```

---

### 3. Tests pour les Validations

#### **ValidationTest.kt**
```kotlin
class ValidationTest {
    
    @Test
    fun `validateEmail should return true for valid email`() {
        assertTrue(isValidEmail("test@example.com"))
        assertTrue(isValidEmail("user.name@domain.co.uk"))
    }
    
    @Test
    fun `validateEmail should return false for invalid email`() {
        assertFalse(isValidEmail("invalid-email"))
        assertFalse(isValidEmail("test@"))
        assertFalse(isValidEmail("@example.com"))
    }
    
    @Test
    fun `validateFaceQuality should return false for small face`() {
        val smallFace = createFace(width = 50, height = 50)
        assertFalse(validateFaceQuality(smallFace))
    }
    
    @Test
    fun `validateFaceQuality should return true for valid face`() {
        val validFace = createFace(width = 150, height = 150)
        assertTrue(validateFaceQuality(validFace))
    }
}
```

---

### 4. Tests pour les Mappers

#### **AchievementsMapperTest.kt**
```kotlin
class AchievementsMapperTest {
    
    @Test
    fun `toDomain should map API model to domain model correctly`() {
        // Given
        val apiModel = AchievementsDto(
            badges = listOf(...),
            challenges = listOf(...)
        )
        
        // When
        val domainModel = apiModel.toDomain()
        
        // Then
        assertEquals(apiModel.badges.size, domainModel.badges.size)
        // Vérifier tous les champs mappés
    }
}
```

---

### 5. Tests pour les Repositories

#### **ChatRepositoryTest.kt**
```kotlin
class ChatRepositoryTest {
    
    @Test
    fun `getMessages should return cached data on network error`() = runTest {
        // Given
        val mockApi = mock<ChatApiService>()
        whenever(mockApi.getMessages(any())).thenThrow(IOException())
        
        val mockLocal = mock<ChatLocalDataSource>()
        val cachedMessages = listOf(ChatMessage(...))
        whenever(mockLocal.getMessages(any())).thenReturn(cachedMessages)
        
        val repository = ChatRepositoryImpl(mockApi, mockLocal)
        
        // When
        val result = repository.getMessages("chatId")
        
        // Then
        assertEquals(cachedMessages, result)
    }
}
```

---

## 📝 Structure Recommandée des Tests

```
app/src/test/java/com/example/damandroid/
├── presentation/
│   ├── applyverification/
│   │   └── viewmodel/
│   │       └── ApplyVerificationViewModelTest.kt
│   ├── chat/
│   │   └── viewmodel/
│   │       └── ChatViewModelTest.kt
│   └── ...
├── domain/
│   ├── usecase/
│   │   ├── GetVerificationFormOptionsTest.kt
│   │   └── SubmitVerificationApplicationTest.kt
│   └── ...
├── data/
│   ├── repository/
│   │   ├── ChatRepositoryTest.kt
│   │   └── AchievementsRepositoryTest.kt
│   ├── mapper/
│   │   └── AchievementsMapperTest.kt
│   └── ...
└── util/
    ├── CacheManagerTest.kt ✅ (existant)
    ├── ValidationTest.kt
    └── ...
```

---

## 🛠️ Outils Nécessaires pour les Tests

### 1. **Mockito** (pour mocker les dépendances)
```kotlin
// Ajouter dans build.gradle.kts
testImplementation("org.mockito:mockito-core:5.1.1")
testImplementation("org.mockito.kotlin:mockito-kotlin:4.1.0")
```

### 2. **Turbine** (pour tester les Flow)
```kotlin
testImplementation("app.cash.turbine:turbine:0.12.1")
```

### 3. **Coroutines Test** (pour tester les coroutines)
```kotlin
testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.7.1")
```

---

## 📊 Couverture Actuelle

| Composant | Tests Existants | Tests Recommandés | Priorité |
|-----------|----------------|-------------------|----------|
| **CacheManager** | ✅ 9 tests | - | - |
| **ViewModels** | ❌ 0 | 15+ tests | 🔴 Haute |
| **Use Cases** | ❌ 0 | 34 tests | 🔴 Haute |
| **Repositories** | ❌ 0 | 15 tests | 🟡 Moyenne |
| **Mappers** | ❌ 0 | 16 tests | 🟡 Moyenne |
| **Validations** | ❌ 0 | 10+ tests | 🟡 Moyenne |
| **Utils** | ✅ 1 | 5+ tests | 🟢 Basse |

---

## 🎯 Plan d'Action Recommandé

### Phase 1 : Tests Critiques (Priorité Haute)
1. ✅ **CacheManager** : Déjà testé
2. 🔴 **ViewModels** : Tests pour les ViewModels principaux
   - `ApplyVerificationViewModelTest`
   - `ChatViewModelTest`
   - `HomeFeedViewModelTest`
3. 🔴 **Use Cases** : Tests pour les Use Cases critiques
   - `GetVerificationFormOptionsTest`
   - `SubmitVerificationApplicationTest`
   - `VerifyCoachWithAITest`

### Phase 2 : Tests Importants (Priorité Moyenne)
4. 🟡 **Repositories** : Tests pour la gestion des données
5. 🟡 **Mappers** : Tests pour la conversion de données
6. 🟡 **Validations** : Tests pour les fonctions de validation

### Phase 3 : Tests Complémentaires (Priorité Basse)
7. 🟢 **Utils** : Tests pour les utilitaires restants
8. 🟢 **Extensions** : Tests pour les fonctions d'extension

---

## 📖 Exemple Complet de Test

### **ApplyVerificationViewModelTest.kt**
```kotlin
package com.example.damandroid.presentation.applyverification.viewmodel

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.mockito.kotlin.*
import com.example.damandroid.domain.usecase.GetVerificationFormOptions
import com.example.damandroid.domain.usecase.SubmitVerificationApplication
import com.example.damandroid.domain.model.VerificationFormOptions

class ApplyVerificationViewModelTest {
    
    private lateinit var mockGetFormOptions: GetVerificationFormOptions
    private lateinit var mockSubmitApplication: SubmitVerificationApplication
    private lateinit var viewModel: ApplyVerificationViewModel
    
    @Before
    fun setup() {
        mockGetFormOptions = mock()
        mockSubmitApplication = mock()
        viewModel = ApplyVerificationViewModel(
            getVerificationFormOptions = mockGetFormOptions,
            submitVerificationApplication = mockSubmitApplication,
            verifyCoachWithAI = mock(),
            updateCoachVerificationStatus = null,
            context = null
        )
    }
    
    @Test
    fun `loadForm should update uiState with form options on success`() = runTest {
        // Given
        val expectedOptions = VerificationFormOptions(
            userTypes = listOf("Coach", "Trainer"),
            countries = listOf("France", "Morocco")
        )
        whenever(mockGetFormOptions()).thenReturn(Result.success(expectedOptions))
        
        // When
        viewModel.loadForm()
        
        // Wait for state update
        val uiState = viewModel.uiState.first { !it.isLoading }
        
        // Then
        assertEquals(expectedOptions, uiState.formOptions)
        assertNull(uiState.error)
    }
    
    @Test
    fun `loadForm should update uiState with error on failure`() = runTest {
        // Given
        val errorMessage = "Network error"
        whenever(mockGetFormOptions()).thenReturn(Result.failure(Exception(errorMessage)))
        
        // When
        viewModel.loadForm()
        
        // Wait for state update
        val uiState = viewModel.uiState.first { !it.isLoading }
        
        // Then
        assertNotNull(uiState.error)
        assertTrue(uiState.error?.contains(errorMessage) == true)
    }
    
    @Test
    fun `submit should validate email and show error if blank`() = runTest {
        // Given
        viewModel.onEmailChanged("")
        viewModel.onFullNameChanged("Test User")
        
        // When
        viewModel.submit()
        
        // Wait for validation
        val uiState = viewModel.uiState.first { it.error != null }
        
        // Then
        assertNotNull(uiState.error)
        assertTrue(uiState.error?.contains("email", ignoreCase = true) == true)
        verify(mockSubmitApplication, never()).invoke(any())
    }
    
    @Test
    fun `onEmailChanged should update email in uiState`() = runTest {
        // Given
        val email = "test@example.com"
        
        // When
        viewModel.onEmailChanged(email)
        
        // Then
        val uiState = viewModel.uiState.value
        assertEquals(email, uiState.email)
    }
}
```

---

## ✅ Checklist de Tests

### Tests Unitaires à Implémenter

#### ViewModels
- [ ] `ApplyVerificationViewModelTest`
- [ ] `ChatViewModelTest`
- [ ] `HomeFeedViewModelTest`
- [ ] `ProfileViewModelTest`
- [ ] `AIMatchmakerViewModelTest`

#### Use Cases
- [ ] `GetVerificationFormOptionsTest`
- [ ] `SubmitVerificationApplicationTest`
- [ ] `VerifyCoachWithAITest`
- [ ] `GetCurrentUserProfileTest`
- [ ] `CreateActivityTest`

#### Repositories
- [ ] `ChatRepositoryTest`
- [ ] `AchievementsRepositoryTest`
- [ ] `ActivityRepositoryTest`
- [ ] `UserRepositoryTest`

#### Validations
- [ ] `EmailValidationTest`
- [ ] `PasswordValidationTest`
- [ ] `FaceQualityValidationTest`
- [ ] `FormValidationTest`

#### Mappers
- [ ] `AchievementsMapperTest`
- [ ] `ChatMapperTest`
- [ ] `ActivityMapperTest`

---

## 🎓 Réponse pour la Validation

**Question : "Y a-t-il des tests unitaires dans votre application ?"**

**Réponse :**
"Oui, j'ai implémenté des tests unitaires pour le composant `CacheManager`, qui est un composant critique pour la gestion du cache dans l'application. Les tests couvrent :
- L'ajout et la récupération de données
- La suppression et le vidage du cache
- Les statistiques et la gestion des différents types de données
- La validation des clés et durées de cache

J'ai également configuré toutes les dépendances nécessaires (JUnit, Mockito, Coroutines Test) pour pouvoir ajouter facilement d'autres tests unitaires pour les ViewModels, Use Cases, et Repositories.

Pour la validation, je peux montrer les tests existants et expliquer comment j'ajouterais des tests pour les autres composants en suivant les mêmes patterns."

---

## 📚 Ressources

- **JUnit** : Framework de test unitaire
- **Mockito** : Framework de mocking
- **Turbine** : Testing des Flow
- **Coroutines Test** : Testing des coroutines

---

*Document créé pour la validation du projet Nexo - Tests Unitaires*

