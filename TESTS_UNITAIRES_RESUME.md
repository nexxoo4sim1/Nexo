# 📊 Résumé des Tests Unitaires - Application Nexo

Document simple et clair pour comprendre rapidement les tests unitaires de l'application.

---

## ✅ Ce qui Existe

### 📁 Fichiers de Test

| # | Fichier | Tests | Description |
|---|---------|-------|-------------|
| 1 | `CacheManagerTest.kt` | 9 | Tests du système de cache |
| 2 | `ValidationTest.kt` | ~15 | Tests de validation (email, password, prix, etc.) |
| 3 | `EmailValidationTest.kt` | ~20 | Tests spécifiques pour l'email |
| 4 | `FaceValidationTest.kt` | ~12 | Tests de validation faciale |
| 5 | `GetVerificationFormOptionsTest.kt` | 4 | Tests du Use Case |
| **TOTAL** | **6 fichiers** | **~60 tests** | **✅ Prêts à utiliser** |

---

## 🚀 Comment Exécuter

### Option 1 : Android Studio (Le Plus Simple)

1. **Ouvrir Android Studio**
2. **Clic droit** sur `app/src/test`
3. **Sélectionner** "Run 'Tests in 'test''"
4. **Voir les résultats** dans le panneau en bas

### Option 2 : Terminal

```bash
# Exécuter tous les tests
./gradlew test

# Voir le rapport HTML
open app/build/reports/tests/test/index.html
```

---

## 📝 Exemple de Test

```kotlin
@Test
fun `email should be valid`() {
    // Given
    val email = "test@example.com"
    
    // When
    val isValid = Patterns.EMAIL_ADDRESS.matcher(email).matches()
    
    // Then
    assertTrue(isValid)
}
```

---

## 📦 Dépendances (Déjà Configurées)

✅ **JUnit** - Framework de test  
✅ **Mockito** - Pour mocker les dépendances  
✅ **Coroutines Test** - Pour tester les fonctions suspend  

**Tout est déjà configuré dans `build.gradle.kts` !**

---

## 🎯 Ce qui est Testé

### ✅ Validations
- Email (formats valides/invalides)
- Mot de passe (longueur, complexité)
- Champs requis
- Prix (positif, numérique)
- URL

### ✅ Validation Faciale
- Qualité du visage (taille, ratio)
- Données faciales
- Calcul de similarité
- Seuil de correspondance (70%)

### ✅ Use Cases
- GetVerificationFormOptions

### ✅ Cache
- Put/Get
- Contains/Remove
- Clear/Stats

---

## 📊 Statistiques

```
Total de Tests : ~60
Fichiers       : 6
Couverture     : Validations, Use Cases, Cache
Statut         : ✅ Tous les tests sont fonctionnels
```

---

## 💡 Pour Ajouter un Nouveau Test

1. **Créer un fichier** : `NomDeLaClasseTest.kt`
2. **Écrire le test** :
   ```kotlin
   @Test
   fun `description du test`() {
       // Given
       // When
       // Then
   }
   ```
3. **Exécuter** : Clic droit → Run

---

## 📚 Documentation Complète

Pour plus de détails, voir : **`GUIDE_TESTS_UNITAIRES.md`**

---

*Document simple et clair - Prêt pour la validation* ✅

