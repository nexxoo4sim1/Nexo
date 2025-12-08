# 📱 Exemple : Vérifier si un utilisateur est Coach

## Utilisation simple

```kotlin
import com.example.damandroid.domain.usecase.CheckIfUserIsCoach
import com.example.damandroid.data.repository.CoachProfileRepositoryImpl
import com.example.damandroid.data.datasource.CoachProfileRemoteDataSourceImpl

// 1. Créer le use case
val checkIfUserIsCoach = CheckIfUserIsCoach(
    CoachProfileRepositoryImpl(
        CoachProfileRemoteDataSourceImpl()
    )
)

// 2. Vérifier si un utilisateur est coach
viewModelScope.launch {
    val isCoach = checkIfUserIsCoach(userId)
    
    if (isCoach) {
        // L'utilisateur est un coach
        println("C'est un coach!")
    } else {
        // L'utilisateur n'est pas un coach
        println("Ce n'est pas un coach")
    }
}
```

## Dans un ViewModel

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
```

## Dans un Composable

```kotlin
@Composable
fun ProfileScreen(userId: String) {
    val checkIfUserIsCoach = remember {
        CheckIfUserIsCoach(
            CoachProfileRepositoryImpl(
                CoachProfileRemoteDataSourceImpl()
            )
        )
    }
    
    var isCoach by remember { mutableStateOf<Boolean?>(null) }
    
    LaunchedEffect(userId) {
        isCoach = checkIfUserIsCoach(userId)
    }
    
    when (isCoach) {
        null -> CircularProgressIndicator()
        true -> Text("C'est un coach!")
        false -> Text("Ce n'est pas un coach")
    }
}
```

## Exemple complet avec affichage conditionnel

```kotlin
@Composable
fun UserProfileScreen(
    userId: String,
    viewModel: ProfileViewModel = viewModel()
) {
    val isCoach by viewModel.isCoach.collectAsState()
    
    LaunchedEffect(userId) {
        viewModel.checkCoachStatus(userId)
    }
    
    Column {
        when (isCoach) {
            null -> {
                // Chargement
                CircularProgressIndicator()
            }
            true -> {
                // Afficher le profil coach
                CoachProfileContent(userId = userId)
            }
            false -> {
                // Afficher le profil athlète
                AthleteProfileContent(userId = userId)
            }
        }
    }
}
```

