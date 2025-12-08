# 🔍 Guide : Vérifier si un utilisateur est Coach avec le modèle CoachProfile

Ce guide explique comment vérifier si un utilisateur est un coach en utilisant le modèle `CoachProfile` existant, sans modifier les modèles de données.

---

## 📋 Principe

Au lieu d'ajouter un champ `userType` partout, on utilise le modèle `CoachProfile` existant :
- **Si un utilisateur a un profil coach** → C'est un coach
- **Si la récupération du profil coach échoue** → Ce n'est pas un coach

---

## 🔧 Implémentation Frontend (Jetpack Compose)

### 1. Use Case créé

Le use case `CheckIfUserIsCoach` a été créé :

```kotlin
// app/src/main/java/com/example/damandroid/domain/usecase/CheckIfUserIsCoach.kt

class CheckIfUserIsCoach(
    private val repository: CoachProfileRepository
) {
    suspend operator fun invoke(userId: String): Boolean {
        return try {
            repository.getCoachProfile(userId)
            true
        } catch (e: Exception) {
            false
        }
    }
}
```

### 2. Utilisation dans un ViewModel

```kotlin
import com.example.damandroid.domain.usecase.CheckIfUserIsCoach
import com.example.damandroid.domain.usecase.GetCoachProfile

class ProfileViewModel(
    private val checkIfUserIsCoach: CheckIfUserIsCoach,
    private val getProfile: GetUserProfile
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState

    fun checkCoachStatus(userId: String) {
        viewModelScope.launch {
            val isCoach = checkIfUserIsCoach(userId)
            _uiState.update { 
                it.copy(
                    isCoach = isCoach
                )
            }
        }
    }
}

data class ProfileUiState(
    val profile: UserProfile? = null,
    val isCoach: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null
)
```

### 3. Utilisation dans un Composable

```kotlin
@Composable
fun ProfileScreen(
    userId: String,
    viewModel: ProfileViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    
    LaunchedEffect(userId) {
        viewModel.checkCoachStatus(userId)
    }
    
    Column {
        if (uiState.isCoach) {
            // Afficher les fonctionnalités coach
            CoachBadge()
            CoachFeatures()
        } else {
            // Afficher les fonctionnalités athlète
            AthleteFeatures()
        }
    }
}
```

---

## 🔧 Implémentation Backend (NestJS)

### Option 1 : Endpoint pour vérifier si un utilisateur est coach

```typescript
// coaches.controller.ts
import { Controller, Get, Param, UseGuards, Request } from '@nestjs/common';
import { JwtAuthGuard } from '../auth/jwt-auth.guard';
import { CoachesService } from './coaches.service';

@Controller('coaches')
@UseGuards(JwtAuthGuard)
export class CoachesController {
  constructor(private readonly coachesService: CoachesService) {}

  @Get(':userId/exists')
  async checkIfCoachExists(@Param('userId') userId: string) {
    const coach = await this.coachesService.findByUserId(userId);
    return {
      userId,
      isCoach: coach !== null,
      coachId: coach?._id || null
    };
  }
}
```

### Option 2 : Utiliser l'endpoint existant avec gestion d'erreur

Si vous avez déjà un endpoint `GET /coaches/:coachId`, le frontend peut simplement :
- Essayer de récupérer le profil coach avec l'userId
- Si ça réussit (200) → C'est un coach
- Si ça échoue (404) → Ce n'est pas un coach

---

## 📱 Exemple complet

### Dans MainActivity ou votre navigation

```kotlin
// Créer l'instance du use case
val coachProfileRepository = CoachProfileRepositoryImpl(
    CoachProfileRemoteDataSourceImpl()
)
val checkIfUserIsCoach = CheckIfUserIsCoach(coachProfileRepository)

// Utiliser dans un ViewModel
class UserProfileViewModel(
    private val checkIfUserIsCoach: CheckIfUserIsCoach
) : ViewModel() {
    
    fun checkUserType(userId: String) {
        viewModelScope.launch {
            val isCoach = checkIfUserIsCoach(userId)
            // Utiliser isCoach pour conditionner l'affichage
        }
    }
}
```

### Exemple avec StateFlow

```kotlin
class ProfileViewModel(
    private val checkIfUserIsCoach: CheckIfUserIsCoach
) : ViewModel() {
    
    private val _isCoach = MutableStateFlow<Boolean?>(null)
    val isCoach: StateFlow<Boolean?> = _isCoach.asStateFlow()
    
    fun checkCoachStatus(userId: String) {
        viewModelScope.launch {
            _isCoach.value = checkIfUserIsCoach(userId)
        }
    }
}

@Composable
fun ProfileScreen(
    userId: String,
    viewModel: ProfileViewModel = viewModel()
) {
    val isCoach by viewModel.isCoach.collectAsState()
    
    when (isCoach) {
        null -> CircularProgressIndicator()
        true -> CoachProfileContent()
        false -> AthleteProfileContent()
    }
}
```

---

## 🎯 Avantages de cette approche

✅ **Pas de modification des modèles existants**  
✅ **Utilise l'architecture existante** (CoachProfile)  
✅ **Simple et clair**  
✅ **Pas besoin d'ajouter un champ userType partout**  

---

## ⚠️ Points à considérer

1. **Performance** : Chaque vérification fait un appel API. Vous pouvez mettre en cache le résultat.

2. **Backend** : Assurez-vous que l'endpoint `GET /coaches/:coachId` retourne :
   - **200 OK** si le coach existe
   - **404 Not Found** si le coach n'existe pas

3. **Caching** : Pour éviter les appels répétés, vous pouvez mettre en cache le résultat :

```kotlin
class CheckIfUserIsCoach(
    private val repository: CoachProfileRepository
) {
    private val cache = mutableMapOf<String, Boolean>()
    
    suspend operator fun invoke(userId: String): Boolean {
        // Vérifier le cache
        cache[userId]?.let { return it }
        
        return try {
            repository.getCoachProfile(userId)
            cache[userId] = true
            true
        } catch (e: Exception) {
            cache[userId] = false
            false
        }
    }
}
```

---

## ✅ Checklist

- [x] Use case `CheckIfUserIsCoach` créé
- [ ] Utiliser dans les ViewModels qui en ont besoin
- [ ] Backend : S'assurer que l'endpoint coach retourne 404 si le coach n'existe pas
- [ ] (Optionnel) Ajouter un cache pour éviter les appels répétés
- [ ] Tester avec différents utilisateurs (coach et non-coach)

---

## 🚀 Résumé

Pour vérifier si un utilisateur est un coach :

1. **Créer le use case** : `CheckIfUserIsCoach`
2. **L'utiliser** : `val isCoach = checkIfUserIsCoach(userId)`
3. **Conditionner l'affichage** : Afficher des fonctionnalités spécifiques selon `isCoach`

Cette approche utilise le modèle `CoachProfile` existant sans modifier les autres modèles ! 🎉

