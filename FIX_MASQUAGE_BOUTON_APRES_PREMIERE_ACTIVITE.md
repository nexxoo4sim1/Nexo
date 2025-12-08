# 🔧 Fix : Masquer le Bouton Après Première Activité Gratuite

## 🐛 Problème

Après avoir créé la première activité gratuite, le bouton de création (icône athlète) ne se masque pas automatiquement. L'utilisateur peut cliquer mais reçoit une erreur 403.

## ✅ Solution

Vérifier les limites au chargement ET après chaque création d'activité pour masquer le bouton si nécessaire.

---

## 🔧 Modification dans HomeFeedComponents.kt

### Code Complet à Ajouter

```kotlin
// app/src/main/java/com/example/damandroid/presentation/homefeed/ui/components/HomeFeedComponents.kt

@Composable
fun HomeFeedContent(
    onCreateClick: (() -> Unit)?,
    onPremium: (() -> Unit)? = null, // Ajouter ce paramètre pour rediriger vers premium
    // ... autres paramètres ...
) {
    // ... code existant ...
    
    // ============================================================
    // VÉRIFICATION DES LIMITES POUR MASQUER LE BOUTON
    // ============================================================
    val canCreateActivity = remember {
        mutableStateOf<Boolean?>(null) // null = en cours de vérification
    }
    
    val isCoachVerified = remember {
        mutableStateOf(false)
    }
    
    val checkLimitMessage = remember {
        mutableStateOf<String?>(null)
    }
    
    // Fonction pour vérifier les limites
    val checkLimits = {
        val user = com.example.damandroid.auth.UserSession.user
        isCoachVerified.value = user?.isCoachVerified == true
        
        if (isCoachVerified.value) {
            try {
                val token = com.example.damandroid.auth.UserSession.token
                if (token != null) {
                    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                        try {
                            val subscriptionApiService = RetrofitClient.subscriptionApiService
                            val response = subscriptionApiService.checkLimit("Bearer $token")
                            
                            if (response.isSuccessful && response.body() != null) {
                                val checkLimit = response.body()!!
                                canCreateActivity.value = checkLimit.canCreate
                                checkLimitMessage.value = checkLimit.message
                                
                                android.util.Log.d(
                                    "HomeFeedContent", 
                                    "✅ Limit check: canCreate=${checkLimit.canCreate}, " +
                                    "used=${checkLimit.activitiesUsed}/${checkLimit.activitiesLimit}, " +
                                    "freeRemaining=${checkLimit.freeActivitiesRemaining}, " +
                                    "message=${checkLimit.message}"
                                )
                            } else {
                                canCreateActivity.value = true
                                android.util.Log.w("HomeFeedContent", "⚠️ Failed to check limit, allowing creation")
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("HomeFeedContent", "❌ Error checking limit: ${e.message}", e)
                            canCreateActivity.value = true
                        }
                    }
                } else {
                    canCreateActivity.value = true
                }
            } catch (e: Exception) {
                android.util.Log.e("HomeFeedContent", "❌ Error: ${e.message}", e)
                canCreateActivity.value = true
            }
        } else {
            // Utilisateur normal (pas coach vérifié) : toujours permettre
            canCreateActivity.value = true
        }
    }
    
    // Vérifier les limites au chargement
    LaunchedEffect(Unit) {
        checkLimits()
    }
    
    // Vérifier les limites quand l'écran devient visible (après création d'activité)
    LaunchedEffect(/* déclencheur si nécessaire */) {
        // Cette vérification se fait automatiquement au chargement
        // Mais on peut aussi la déclencher après certaines actions
    }
    
    // ============================================================
    // MODIFIER LE BOUTON DE CRÉATION
    // ============================================================
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 100.dp, end = 20.dp),
        contentAlignment = Alignment.BottomEnd
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.End
        ) {
            // Bouton Coach Dashboard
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
            
            // ============================================================
            // BOUTON DE CRÉATION : Masquer si bloqué
            // ============================================================
            if (canCreateActivity.value != false) {
                // Afficher le bouton seulement si canCreate != false
                FloatingActionButton(
                    onClick = { 
                        // Vérifier à nouveau avant de créer (sécurité supplémentaire)
                        if (canCreateActivity.value == true) {
                            onCreateClick?.invoke()
                        } else {
                            // Si bloqué, rediriger vers les plans premium
                            onPremium?.invoke()
                        }
                    },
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
            } else {
                // Si bloqué, afficher un bouton alternatif pour voir les plans premium
                FloatingActionButton(
                    onClick = { 
                        // Rediriger vers les plans premium
                        onPremium?.invoke()
                    },
                    modifier = Modifier.size(56.dp),
                    shape = CircleShape,
                    containerColor = appColors.accentPurple, // Couleur différente pour indiquer premium
                    elevation = androidx.compose.material3.FloatingActionButtonDefaults.elevation(
                        defaultElevation = 4.dp
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Star, // Icône étoile pour premium
                        contentDescription = "Upgrade to Premium",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
    
    // Afficher un message si bloqué
    if (canCreateActivity.value == false && checkLimitMessage.value != null) {
        // Afficher un Snackbar ou un message informatif
        LaunchedEffect(checkLimitMessage.value) {
            // Vous pouvez afficher un Snackbar ici
            android.util.Log.d("HomeFeedContent", "ℹ️ User is blocked: ${checkLimitMessage.value}")
        }
    }
    
    // ... reste du code ...
}
```

---

## 🔄 Rafraîchir Après Création d'Activité

### Dans CreateActivityScreen.kt ou HomeFeedScreen.kt

```kotlin
// Après création réussie d'une activité, rafraîchir les limites

LaunchedEffect(uiState.success) {
    uiState.success?.let {
        // Activité créée avec succès
        // Rafraîchir les limites pour masquer le bouton si nécessaire
        checkLimits() // Appeler la fonction de vérification
    }
}
```

---

## 🎯 Solution Alternative : Vérifier dans MainActivity

### Modifier MainHomeScreen dans MainActivity.kt

```kotlin
@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun MainHomeScreen(
    onLogout: () -> Unit = {}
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
    
    // Passer canCreate à HomeFeedScreen
    HomeFeedScreen(
        // ... autres paramètres ...
        onCreateClick = if (canCreate) onCreateClick else null, // Passer null si bloqué
        onPremiumClick = { overlay = OverlayScreen.SubscriptionPlans }, // Rediriger vers premium
        // ...
    )
}
```

---

## 📝 Modification dans HomeFeedScreen.kt

### Passer canCreate et onPremium

```kotlin
@Composable
fun HomeFeedScreen(
    // ... paramètres existants ...
    onCreateClick: (() -> Unit)?,
    onPremiumClick: (() -> Unit)? = null, // Ajouter ce paramètre
    // ...
) {
    HomeFeedContent(
        // ... autres paramètres ...
        onCreateClick = onCreateClick,
        onPremium = onPremiumClick, // Passer le callback premium
        // ...
    )
}
```

---

## 🎨 Option : Afficher un Message au Lieu de Masquer

### Si vous préférez afficher un message au lieu de masquer complètement

```kotlin
// Afficher le bouton mais avec un état différent
FloatingActionButton(
    onClick = { 
        if (canCreateActivity.value == false) {
            // Afficher un dialog ou rediriger vers premium
            onPremium?.invoke()
        } else {
            onCreateClick?.invoke()
        }
    },
    modifier = Modifier.size(56.dp),
    containerColor = if (canCreateActivity.value == false) {
        appColors.accentPurple // Couleur différente si bloqué
    } else {
        Color(0xFFF5F5F5) // Couleur normale
    }
) {
    Icon(
        imageVector = if (canCreateActivity.value == false) {
            Icons.Default.Star // Icône étoile si bloqué
        } else {
            Icons.Default.Add // Icône normale
        },
        contentDescription = if (canCreateActivity.value == false) {
            "Upgrade to Premium"
        } else {
            "Create Activity"
        },
        tint = if (canCreateActivity.value == false) {
            Color.White
        } else {
            Color.Black
        },
        modifier = Modifier.size(24.dp)
    )
}
```

---

## ✅ Checklist

- [ ] Ajouter la vérification des limites dans HomeFeedComponents
- [ ] Masquer le bouton si `canCreate = false`
- [ ] Ajouter un bouton alternatif pour rediriger vers premium
- [ ] Rafraîchir les limites après création d'activité
- [ ] Tester : Créer première activité → Vérifier que le bouton se masque
- [ ] Tester : Redirection vers les plans premium si bloqué

---

## 🎯 Résultat Attendu

**Avant :**
- Bouton toujours visible
- Clic → Erreur 403

**Après :**
- Bouton masqué si `canCreate = false`
- Ou bouton alternatif (étoile) qui redirige vers premium
- Meilleure UX

---

**Le bouton sera maintenant masqué après la première activité gratuite ! 🎉**

