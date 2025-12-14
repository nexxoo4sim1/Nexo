# 🧪 Guide Complet des Tests Unitaires - Application Nexo

Ce guide explique tous les tests unitaires de l'application, comment les exécuter, et comment en ajouter de nouveaux.

---

## 📋 Table des Matières

1. [Vue d'Ensemble](#1-vue-densemble)
2. [Tests Disponibles](#2-tests-disponibles)
3. [Comment Exécuter les Tests](#3-comment-exécuter-les-tests)
4. [Structure des Tests](#4-structure-des-tests)
5. [Ajouter de Nouveaux Tests](#5-ajouter-de-nouveaux-tests)
6. [Exemples de Tests](#6-exemples-de-tests)

---

## 1. Vue d'Ensemble

### ✅ État Actuel

L'application contient **~60 tests unitaires** répartis dans **6 fichiers de test** :

| Fichier | Nombre de Tests | Description |
|---------|----------------|-------------|
| `CacheManagerTest.kt` | 9 | Tests du système de cache |
| `ValidationTest.kt` | ~15 | Tests de validation générale |
| `EmailValidationTest.kt` | ~20 | Tests spécifiques pour l'email |
| `FaceValidationTest.kt` | ~12 | Tests de validation faciale |
| `GetVerificationFormOptionsTest.kt` | 4 | Tests du Use Case |
| **TOTAL** | **~60** | **6 fichiers** |

### 📦 Dépendances

Les dépendances suivantes sont configurées dans `app/build.gradle.kts` :

```kotlin
// JUnit (déjà présent)
testImplementation(libs.junit)

// Mockito pour mocker les dépendances
testImplementation("org.mockito:mockito-core:5.1.1")
testImplementation("org.mockito.kotlin:mockito-kotlin:4.1.0")

// Coroutines Test pour tester les fonctions suspend
testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.7.3")
```

---

## 2. Tests Disponibles

### 📄 1. CacheManagerTest.kt

**Localisation :** `app/src/test/java/com/example/damandroid/util/CacheManagerTest.kt`

**Tests :**
- ✅ `testPutAndGet()` : Ajout et récupération de données
- ✅ `testContains()` : Vérification d'existence d'une clé
- ✅ `testRemove()` : Suppression d'une clé
- ✅ `testClear()` : Vidage du cache
- ✅ `testGetCacheStats()` : Statistiques du cache
- ✅ `testCacheWithDifferentTypes()` : Test avec différents types
- ✅ `testCacheKeys()` : Validation des clés de cache
- ✅ `testCacheDuration()` : Validation des durées
- ✅ `testGetMemoryCacheSize()` : Taille du cache

**Exemple :**
```kotlin
@Test
fun testPutAndGet() {
    val key = "test_key"
    val value = "test_value"
    
    CacheManager.put(key, value)
    val retrieved = CacheManager.get<String>(key)
    
    assertNotNull(retrieved)
    assertEquals(value, retrieved)
}
```

---

### 📄 2. ValidationTest.kt

**Localisation :** `app/src/test/java/com/example/damandroid/util/ValidationTest.kt`

**Tests de validation :**
- ✅ Validation d'email (valides/invalides)
- ✅ Validation de mot de passe (longueur, complexité)
- ✅ Validation de champs requis
- ✅ Validation de prix
- ✅ Validation d'URL

**Exemple :**
```kotlin
@Test
fun `validateEmail should return true for valid email addresses`() {
    val validEmails = listOf(
        "test@example.com",
        "user.name@domain.co.uk"
    )
    
    validEmails.forEach { email ->
        val isValid = Patterns.EMAIL_ADDRESS.matcher(email).matches()
        assertTrue("Email should be valid: $email", isValid)
    }
}
```

---

### 📄 3. EmailValidationTest.kt

**Localisation :** `app/src/test/java/com/example/damandroid/util/EmailValidationTest.kt`

**Tests spécifiques pour l'email :**
- ✅ Formats standards valides
- ✅ Formats invalides
- ✅ Cas limites (chaînes vides, espaces)
- ✅ Validation avec le pattern utilisé dans `ApplyVerificationViewModel`

**Exemple :**
```kotlin
@Test
fun `isValidEmail should return true for standard email formats`() {
    val validEmails = listOf(
        "test@example.com",
        "user.name@domain.com"
    )
    
    validEmails.forEach { email ->
        val isValid = Patterns.EMAIL_ADDRESS.matcher(email).matches()
        assertTrue("Email should be valid: $email", isValid)
    }
}
```

---

### 📄 4. FaceValidationTest.kt

**Localisation :** `app/src/test/java/com/example/damandroid/util/FaceValidationTest.kt`

**Tests de validation faciale :**
- ✅ Qualité du visage (taille minimale 100x100)
- ✅ Ratio d'aspect (0.6 - 1.1)
- ✅ Validation des données faciales
- ✅ Calcul de similarité
- ✅ Seuil de correspondance (70%)

**Exemple :**
```kotlin
@Test
fun `validateFaceQuality should return true for valid face size`() {
    val validFaces = listOf(
        createMockFace(100, 100),
        createMockFace(150, 150)
    )
    
    validFaces.forEach { face ->
        val boundingBox = face.boundingBox
        assertTrue("Face width should be >= 100", 
            boundingBox.width() >= 100)
    }
}
```

---

### 📄 5. GetVerificationFormOptionsTest.kt

**Localisation :** `app/src/test/java/com/example/damandroid/domain/usecase/GetVerificationFormOptionsTest.kt`

**Tests du Use Case :**
- ✅ Retour des options depuis le repository
- ✅ Appel unique du repository
- ✅ Gestion des listes vides
- ✅ Propagation des exceptions

**Exemple :**
```kotlin
@Test
fun `invoke should return form options from repository`() = runTest {
    // Given
    val expectedOptions = VerificationFormOptions(...)
    whenever(mockRepository.getFormOptions()).thenReturn(expectedOptions)
    
    // When
    val result = useCase()
    
    // Then
    assertEquals(expectedOptions, result)
    verify(mockRepository, times(1)).getFormOptions()
}
```

---

## 3. Comment Exécuter les Tests

### 🖥️ Méthode 1 : Android Studio (Recommandé)

#### Exécuter tous les tests
1. Ouvrir Android Studio
2. Clic droit sur le dossier `app/src/test`
3. Sélectionner **"Run 'Tests in 'test''"**

#### Exécuter un fichier spécifique
1. Ouvrir le fichier de test (ex: `ValidationTest.kt`)
2. Clic droit sur le nom de la classe
3. Sélectionner **"Run 'ValidationTest'"**

#### Exécuter un test spécifique
1. Ouvrir le fichier de test
2. Clic sur l'icône ▶️ à côté du nom de la fonction `@Test`
3. Sélectionner **"Run 'testFunctionName'"**

---

### 💻 Méthode 2 : Terminal (Gradle)

#### Exécuter tous les tests
```bash
./gradlew test
```

#### Exécuter un fichier spécifique
```bash
./gradlew test --tests "com.example.damandroid.util.ValidationTest"
```

#### Exécuter un test spécifique
```bash
./gradlew test --tests "com.example.damandroid.util.ValidationTest.validateEmail should return true for valid email addresses"
```

#### Voir les résultats détaillés
```bash
./gradlew test --info
```

---

### 📊 Voir les Résultats

#### Dans Android Studio
- Les résultats s'affichent dans le panneau **"Run"** en bas
- ✅ Vert = Test réussi
- ❌ Rouge = Test échoué
- ⚠️ Jaune = Test ignoré

#### Dans le Terminal
- Les résultats s'affichent dans la console
- Fichier de rapport : `app/build/reports/tests/test/index.html`

#### Ouvrir le rapport HTML
```bash
# Sur macOS
open app/build/reports/tests/test/index.html

# Sur Linux
xdg-open app/build/reports/tests/test/index.html

# Sur Windows
start app/build/reports/tests/test/index.html
```

---

## 4. Structure des Tests

### 📁 Organisation des Fichiers

```
app/src/test/java/com/example/damandroid/
├── util/
│   ├── CacheManagerTest.kt          ✅ 9 tests
│   ├── ValidationTest.kt              ✅ ~15 tests
│   ├── EmailValidationTest.kt         ✅ ~20 tests
│   └── FaceValidationTest.kt          ✅ ~12 tests
├── domain/
│   └── usecase/
│       └── GetVerificationFormOptionsTest.kt  ✅ 4 tests
└── ExampleUnitTest.kt                 ⚠️ Exemple
```

### 🏗️ Structure d'un Test

```kotlin
package com.example.damandroid.util

import org.junit.Before
import org.junit.Test
import org.junit.Assert.*

class MonTest {
    
    @Before
    fun setup() {
        // Initialisation avant chaque test
    }
    
    @Test
    fun `nom du test descriptif`() {
        // Given (Arrange)
        val input = "test"
        
        // When (Act)
        val result = functionToTest(input)
        
        // Then (Assert)
        assertEquals("expected", result)
    }
}
```

### 📝 Convention de Nommage

- **Nom de classe** : `NomDeLaClasseTest.kt`
- **Nom de fonction** : `testFunctionName()` ou `` `description du test`() ``
- **Structure** : Given-When-Then (Arrange-Act-Assert)

---

## 5. Ajouter de Nouveaux Tests

### 🎯 Étape 1 : Créer le Fichier de Test

1. Créer un nouveau fichier dans `app/src/test/java/com/example/damandroid/`
2. Suivre la structure du package (ex: `presentation/viewmodel/` pour tester un ViewModel)
3. Nommer le fichier : `NomDeLaClasseTest.kt`

**Exemple :**
```kotlin
package com.example.damandroid.presentation.applyverification.viewmodel

import org.junit.Test
import org.junit.Assert.*

class ApplyVerificationViewModelTest {
    // Tests ici
}
```

---

### 🎯 Étape 2 : Écrire les Tests

#### Test Simple (sans mocks)
```kotlin
@Test
fun `test should validate email format`() {
    // Given
    val email = "test@example.com"
    
    // When
    val isValid = Patterns.EMAIL_ADDRESS.matcher(email).matches()
    
    // Then
    assertTrue(isValid)
}
```

#### Test avec Mocks
```kotlin
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.*

class MonTest {
    
    @Mock
    private lateinit var mockRepository: MonRepository
    
    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
    }
    
    @Test
    fun `test should call repository`() = runTest {
        // Given
        whenever(mockRepository.getData()).thenReturn(expectedData)
        
        // When
        val result = useCase()
        
        // Then
        assertEquals(expectedData, result)
        verify(mockRepository, times(1)).getData()
    }
}
```

#### Test avec Coroutines
```kotlin
import kotlinx.coroutines.test.runTest

@Test
fun `test suspend function`() = runTest {
    // Given
    val input = "test"
    
    // When
    val result = suspendFunction(input)
    
    // Then
    assertEquals("expected", result)
}
```

---

### 🎯 Étape 3 : Exécuter le Test

1. Clic droit sur le fichier → **"Run 'NomDuTest'"**
2. Vérifier que tous les tests passent ✅

---

## 6. Exemples de Tests

### 📝 Exemple 1 : Test de Validation Simple

```kotlin
package com.example.damandroid.util

import android.util.Patterns
import org.junit.Test
import org.junit.Assert.*

class EmailValidationTest {
    
    @Test
    fun `should validate correct email format`() {
        // Given
        val email = "test@example.com"
        
        // When
        val isValid = Patterns.EMAIL_ADDRESS.matcher(email).matches()
        
        // Then
        assertTrue("Email should be valid", isValid)
    }
    
    @Test
    fun `should reject invalid email format`() {
        // Given
        val email = "invalid-email"
        
        // When
        val isValid = Patterns.EMAIL_ADDRESS.matcher(email).matches()
        
        // Then
        assertFalse("Email should be invalid", isValid)
    }
}
```

---

### 📝 Exemple 2 : Test avec Mock

```kotlin
package com.example.damandroid.domain.usecase

import com.example.damandroid.domain.repository.VerificationRepository
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.*

class GetVerificationFormOptionsTest {
    
    @Mock
    private lateinit var mockRepository: VerificationRepository
    
    private lateinit var useCase: GetVerificationFormOptions
    
    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        useCase = GetVerificationFormOptions(mockRepository)
    }
    
    @Test
    fun `should return form options from repository`() = runTest {
        // Given
        val expectedOptions = VerificationFormOptions(...)
        whenever(mockRepository.getFormOptions()).thenReturn(expectedOptions)
        
        // When
        val result = useCase()
        
        // Then
        assertEquals(expectedOptions, result)
        verify(mockRepository, times(1)).getFormOptions()
    }
}
```

---

### 📝 Exemple 3 : Test avec Plusieurs Cas

```kotlin
@Test
fun `should validate multiple email formats`() {
    val validEmails = listOf(
        "test@example.com",
        "user.name@domain.co.uk",
        "user+tag@example.com"
    )
    
    val invalidEmails = listOf(
        "",
        "invalid-email",
        "test@"
    )
    
    // Test valid emails
    validEmails.forEach { email ->
        val isValid = Patterns.EMAIL_ADDRESS.matcher(email).matches()
        assertTrue("Email should be valid: $email", isValid)
    }
    
    // Test invalid emails
    invalidEmails.forEach { email ->
        val isValid = Patterns.EMAIL_ADDRESS.matcher(email).matches()
        assertFalse("Email should be invalid: $email", isValid)
    }
}
```

---

## 📊 Résumé

### ✅ Tests Disponibles

- **CacheManager** : 9 tests ✅
- **Validation** : ~15 tests ✅
- **Email Validation** : ~20 tests ✅
- **Face Validation** : ~12 tests ✅
- **Use Cases** : 4 tests ✅
- **TOTAL** : **~60 tests** ✅

### 🛠️ Outils

- **JUnit** : Framework de test
- **Mockito** : Pour mocker les dépendances
- **Coroutines Test** : Pour tester les fonctions suspend

### 📚 Ressources

- **Documentation JUnit** : https://junit.org/junit4/
- **Documentation Mockito** : https://site.mockito.org/
- **Documentation Coroutines Test** : https://kotlin.github.io/kotlinx.coroutines/kotlinx-coroutines-test/

---

## ✅ Checklist

Avant de soumettre votre code :

- [ ] Tous les tests passent ✅
- [ ] Les nouveaux tests suivent la convention de nommage
- [ ] Les tests sont organisés par package
- [ ] Les tests utilisent Given-When-Then
- [ ] Les mocks sont utilisés correctement
- [ ] Les tests sont documentés avec des messages clairs

---

*Guide créé pour faciliter l'utilisation et l'ajout de tests unitaires dans l'application Nexo*

