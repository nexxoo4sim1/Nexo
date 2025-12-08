# 🚫 Guide : Cacher le Bouton de Création si Bloqué

## 📋 Vue d'ensemble

Ce guide explique comment cacher le bouton de création de session/activité (FloatingActionButton avec icône Add) si l'utilisateur est bloqué (limite atteinte).

---

## 🎯 Objectif

**Si l'utilisateur est bloqué (limite atteinte), le bouton de création ne doit pas apparaître.**

---

## 🔧 Modification dans HomeFeedComponents.kt

### Étape 1 : Ajouter la vérification des limites

```kotlin
// app/src/main/java/com/example/damandroid/presentation/homefeed/ui/components/HomeFeedComponents.kt

@Composable
fun HomeFeedContent(
    // ... paramètres existants ...
    onCreateClick: (() -> Unit)?,
    // ... autres paramètres ...
) {
    // ... code existant ...
    
    // Vérifier si l'utilisateur peut créer une activité
    val canCreateActivity = remember {
        mutableStateOf<Boolean?>(null) // null = en cours de vérification
    }
    
    // Vérifier les limites pour les coaches vérifiés
    val isCoachVerified = remember {
        mutableStateOf(false)
    }
    
    LaunchedEffect(Unit) {
        val user = com.example.damandroid.auth.UserSession.user
        isCoachVerified.value = user?.isCoachVerified == true
        
        // Si c'est un coach vérifié, vérifier les limites
        if (isCoachVerified.value) {
            try {
                val token = com.example.damandroid.auth.UserSession.token
                if (token != null) {
                    // Utiliser l'API Subscription pour vérifier les limites
                    val subscriptionApiService = com.example.damandroid.api.RetrofitClient.subscriptionApiService
                    val response = subscriptionApiService.checkLimit("Bearer $token")
                    
                    if (response.isSuccessful && response.body() != null) {
                        val checkLimit = response.body()!!
                        canCreateActivity.value = checkLimit.canCreate
                    } else {
                        // En cas d'erreur, permettre la création (ne pas bloquer)
                        canCreateActivity.value = true
                    }
                } else {
                    canCreateActivity.value = true
                }
            } catch (e: Exception) {
                android.util.Log.e("HomeFeedContent", "Error checking limit: ${e.message}", e)
                // En cas d'erreur, permettre la création
                canCreateActivity.value = true
            }
        } else {
            // Si ce n'est pas un coach vérifié, toujours permettre la création
            canCreateActivity.value = true
        }
    }
    
    // ... code existant pour la liste des activités ...
    
    // Floating Action Buttons
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(end = 16.dp, bottom = 80.dp),
        contentAlignment = Alignment.BottomEnd
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.End
        ) {
            // Floating Action Button for Coach Dashboard (only for verified coaches) - Top button
            if (isCoachVerified.value && onCoachDashboardClick != null) {
                FloatingActionButton(
                    onClick = { onCoachDashboardClick.invoke() },
                    modifier = Modifier.size(56.dp),
                    shape = CircleShape,
                    containerColor = Color.White,
                    elevation = androidx.compose.material3.FloatingActionButtonDefaults.elevation(
                        defaultElevation = 4.dp
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.FitnessCenter,
                        contentDescription = "Coach Dashboard",
                        tint = Color.Black,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            
            // Floating Action Button for creating activity - Bottom button
            // Afficher seulement si canCreateActivity est true (ou null pendant le chargement)
            // Cacher si canCreateActivity est false (bloqué)
            if (canCreateActivity.value != false) {
                FloatingActionButton(
                    onClick = { onCreateClick?.invoke() },
                    modifier = Modifier.size(56.dp),
                    shape = CircleShape,
                    containerColor = Color(0xFFF5F5F5), // Light grey/off-white
                    elevation = androidx.compose.material3.FloatingActionButtonDefaults.elevation(
                        defaultElevation = 4.dp
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Create Activity",
                        tint = Color.Black,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
    
    // ... reste du code ...
}
```

---

## 🔄 Alternative : Utiliser le SubscriptionViewModel

### Option plus propre avec ViewModel

```kotlin
// Dans HomeFeedScreen.kt ou MainActivity.kt

@Composable
fun HomeFeedScreen(
    // ... paramètres existants ...
    onCreateClick: (() -> Unit)?,
    // ... autres paramètres ...
) {
    // ... code existant ...
    
    // Ajouter SubscriptionViewModel
    val subscriptionRepository = remember {
        SubscriptionRepository(
            SubscriptionRemoteDataSourceImpl(
                RetrofitClient.subscriptionApiService
            )
        )
    }
    val subscriptionViewModel = remember {
        SubscriptionViewModel(subscriptionRepository)
    }
    
    // Vérifier les limites au démarrage
    LaunchedEffect(Unit) {
        val user = com.example.damandroid.auth.UserSession.user
        if (user?.isCoachVerified == true) {
            subscriptionViewModel.checkLimit()
        }
    }
    
    val checkLimitState by subscriptionViewModel.uiState.collectAsState()
    val canCreate = checkLimitState.checkLimit?.canCreate ?: true
    
    HomeFeedContent(
        // ... autres paramètres ...
        onCreateClick = if (canCreate) onCreateClick else null, // Passer null si bloqué
        // ... autres paramètres ...
    )
}
```

---

## 📝 Modification Complète dans HomeFeedComponents.kt

Voici la modification complète à apporter :

```kotlin
// app/src/main/java/com/example/damandroid/presentation/homefeed/ui/components/HomeFeedComponents.kt

// Ajouter ces imports
import com.example.damandroid.presentation.subscription.data.SubscriptionApiService
import com.example.damandroid.api.RetrofitClient

@Composable
fun HomeFeedContent(
    // ... tous les paramètres existants ...
    onCreateClick: (() -> Unit)?,
    // ... autres paramètres ...
) {
    // ... code existant jusqu'aux FloatingActionButtons ...
    
    // Vérifier si l'utilisateur peut créer une activité
    val canCreateActivity = remember {
        mutableStateOf<Boolean?>(null)
    }
    
    val isCoachVerified = remember {
        mutableStateOf(false)
    }
    
    // Vérifier les limites pour les coaches vérifiés
    LaunchedEffect(Unit) {
        val user = com.example.damandroid.auth.UserSession.user
        isCoachVerified.value = user?.isCoachVerified == true
        
        if (isCoachVerified.value) {
            try {
                val token = com.example.damandroid.auth.UserSession.token
                if (token != null) {
                    val subscriptionApiService = RetrofitClient.subscriptionApiService
                    val response = subscriptionApiService.checkLimit("Bearer $token")
                    
                    if (response.isSuccessful && response.body() != null) {
                        val checkLimit = response.body()!!
                        canCreateActivity.value = checkLimit.canCreate
                        android.util.Log.d("HomeFeedContent", "Can create activity: ${checkLimit.canCreate}, message: ${checkLimit.message}")
                    } else {
                        // En cas d'erreur, permettre la création
                        canCreateActivity.value = true
                    }
                } else {
                    canCreateActivity.value = true
                }
            } catch (e: Exception) {
                android.util.Log.e("HomeFeedContent", "Error checking limit: ${e.message}", e)
                canCreateActivity.value = true
            }
        } else {
            // Utilisateur normal (pas coach vérifié) : toujours permettre
            canCreateActivity.value = true
        }
    }
    
    // Floating Action Buttons
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(end = 16.dp, bottom = 80.dp),
        contentAlignment = Alignment.BottomEnd
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.End
        ) {
            // Floating Action Button for Coach Dashboard
            if (isCoachVerified.value && onCoachDashboardClick != null) {
                FloatingActionButton(
                    onClick = { onCoachDashboardClick.invoke() },
                    modifier = Modifier.size(56.dp),
                    shape = CircleShape,
                    containerColor = Color.White,
                    elevation = androidx.compose.material3.FloatingActionButtonDefaults.elevation(
                        defaultElevation = 4.dp
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.FitnessCenter,
                        contentDescription = "Coach Dashboard",
                        tint = Color.Black,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            
            // Floating Action Button for creating activity
            // Afficher seulement si canCreateActivity n'est pas false
            // Si null (chargement) ou true, afficher le bouton
            // Si false (bloqué), cacher le bouton
            if (canCreateActivity.value != false) {
                FloatingActionButton(
                    onClick = { onCreateClick?.invoke() },
                    modifier = Modifier.size(56.dp),
                    shape = CircleShape,
                    containerColor = Color(0xFFF5F5F5),
                    elevation = androidx.compose.material3.FloatingActionButtonDefaults.elevation(
                        defaultElevation = 4.dp
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Create Activity",
                        tint = Color.Black,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
    
    // ... reste du code ...
}
```

---

## ✅ Ajouter l'API Service dans RetrofitClient

Assurez-vous que `subscriptionApiService` est disponible dans RetrofitClient :

```kotlin
// app/src/main/java/com/example/damandroid/api/RetrofitClient.kt

object RetrofitClient {
    // ... code existant ...
    
    val subscriptionApiService: SubscriptionApiService = retrofit.create(SubscriptionApiService::class.java)
}
```

---

## 🔄 Rafraîchir après Création d'Activité

Pour rafraîchir la vérification après qu'une activité soit créée :

```kotlin
// Dans HomeFeedScreen.kt, après création réussie

LaunchedEffect(/* déclencheur de création réussie */) {
    // Rafraîchir la vérification des limites
    if (isCoachVerified.value) {
        try {
            val token = com.example.damandroid.auth.UserSession.token
            if (token != null) {
                val subscriptionApiService = RetrofitClient.subscriptionApiService
                val response = subscriptionApiService.checkLimit("Bearer $token")
                
                if (response.isSuccessful && response.body() != null) {
                    val checkLimit = response.body()!!
                    canCreateActivity.value = checkLimit.canCreate
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("HomeFeedScreen", "Error refreshing limit: ${e.message}", e)
        }
    }
}
```

---

## 📊 Logique de Vérification

```
┌─────────────────────────────────────────────────────────┐
│  Utilisateur ouvre HomeFeedScreen                       │
└─────────────────────────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────┐
│  Vérifier : isCoachVerified ?                          │
└─────────────────────────────────────────────────────────┘
        │                           │
        │ Oui                       │ Non
        ▼                           ▼
┌──────────────────┐        ┌──────────────────┐
│  Appeler         │        │  canCreate = true │
│  checkLimit()    │        │  (toujours afficher)│
└──────────────────┘        └──────────────────┘
        │
        ▼
┌─────────────────────────────────────────────────────────┐
│  Réponse : canCreate ?                                  │
└─────────────────────────────────────────────────────────┘
        │                           │
        │ true                      │ false
        ▼                           ▼
┌──────────────────┐        ┌──────────────────┐
│  Afficher bouton  │        │  Cacher bouton    │
│  de création     │        │  (bloqué)         │
└──────────────────┘        └──────────────────┘
```

---

## 🎯 Résultat

**Avant :**
- Le bouton de création apparaît toujours, même si l'utilisateur est bloqué
- L'utilisateur clique → Erreur 403

**Après :**
- Le bouton de création n'apparaît pas si l'utilisateur est bloqué
- L'utilisateur ne peut pas essayer de créer une activité
- Meilleure expérience utilisateur

---

## ✅ Checklist

- [ ] Ajouter la vérification des limites dans HomeFeedComponents
- [ ] Ajouter subscriptionApiService dans RetrofitClient
- [ ] Tester avec un coach vérifié avec limite atteinte
- [ ] Tester avec un coach vérifié avec limite disponible
- [ ] Tester avec un utilisateur normal (non coach)
- [ ] Rafraîchir la vérification après création d'activité

---

**Le bouton sera maintenant caché si l'utilisateur est bloqué ! 🎉**

