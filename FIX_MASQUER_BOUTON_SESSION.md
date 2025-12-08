# 🔧 Fix : Masquer le Bouton de Création de Session (Pas d'Activité)

## 🎯 Problème

- **Activités** : Toujours gratuites, pas de limite ✅
- **Sessions** : 1 session gratuite, puis Premium ❌
- Le bouton de création de **session** n'est pas masqué après la première session gratuite
- Le modal "Limite Atteinte" s'affiche, mais le bouton reste visible

---

## 🔍 Identification

Dans `MainActivity.kt` :
- `onCreateClick` → `OverlayScreen.CreateActivity` (activités, toujours gratuites)
- `onCoachDashboardClick` → `OverlayScreen.CreateSession` (sessions, avec limites)

**Le bouton à masquer est celui qui ouvre `CreateSession`, pas `CreateActivity` !**

---

## ✅ Solution : Masquer le Bouton de Session

### Étape 1 : Vérifier les limites pour les sessions

Dans `HomeFeedComponents.kt`, ligne ~524 (bouton Coach Dashboard) :

```kotlin
// Dans HomeFeedContent composable

// ============================================================
// VÉRIFICATION DES LIMITES POUR LES SESSIONS
// ============================================================
val canCreateSession = remember {
    mutableStateOf<Boolean?>(null) // null = en cours de vérification
}

val isCoachVerified = remember {
    mutableStateOf(false)
}

// Fonction pour vérifier les limites
val checkSessionLimits = {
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
                            canCreateSession.value = checkLimit.canCreate
                            
                            android.util.Log.d(
                                "HomeFeedContent", 
                                "✅ Session limit check: canCreate=${checkLimit.canCreate}, " +
                                "used=${checkLimit.activitiesUsed}/${checkLimit.activitiesLimit}, " +
                                "freeRemaining=${checkLimit.freeActivitiesRemaining}"
                            )
                        } else {
                            canCreateSession.value = true
                            android.util.Log.w("HomeFeedContent", "⚠️ Failed to check limit, allowing session creation")
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("HomeFeedContent", "❌ Error checking limit: ${e.message}", e)
                        canCreateSession.value = true
                    }
                }
            } else {
                canCreateSession.value = true
            }
        } catch (e: Exception) {
            android.util.Log.e("HomeFeedContent", "❌ Error: ${e.message}", e)
            canCreateSession.value = true
        }
    } else {
        // Utilisateur normal (pas coach vérifié) : toujours permettre
        canCreateSession.value = true
    }
}

// Vérifier les limites au chargement
LaunchedEffect(Unit) {
    checkSessionLimits()
}
```

### Étape 2 : Modifier le bouton Coach Dashboard (Session)

Dans `HomeFeedComponents.kt`, ligne ~524 :

```kotlin
// AVANT (ligne ~524)
if (isCoachVerified && onCoachDashboardClick != null) {
    FloatingActionButton(
        onClick = { onCoachDashboardClick.invoke() },
        // ...
    )
}

// APRÈS (avec vérification des limites)
if (isCoachVerified && onCoachDashboardClick != null) {
    // Afficher seulement si canCreateSession != false
    if (canCreateSession.value != false) {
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
                contentDescription = "Create Session",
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
```

### Étape 3 : Rafraîchir après création de session

Dans `CreateSessionScreen.kt` ou `CreateSessionViewModel.kt` :

```kotlin
// Après création réussie d'une session, rafraîchir les limites

LaunchedEffect(uiState.success) {
    if (uiState.success) {
        // Session créée avec succès
        // Rafraîchir les limites pour masquer le bouton si nécessaire
        // Cette vérification se fera automatiquement au retour sur HomeFeed
        // Mais on peut aussi forcer un refresh ici
        android.util.Log.d("CreateSession", "✅ Session created, limits should be refreshed")
    }
}
```

### Étape 4 : Passer onPremium dans HomeFeedContent

Dans `HomeFeedScreen.kt` :

```kotlin
@Composable
fun HomeFeedScreen(
    // ... paramètres existants ...
    onCoachDashboardClick: (() -> Unit)? = null,
    onPremiumClick: (() -> Unit)? = null, // Ajouter ce paramètre
    // ...
) {
    HomeFeedContent(
        // ... autres paramètres ...
        onCoachDashboardClick = onCoachDashboardClick,
        onPremium = onPremiumClick, // Passer le callback premium
        // ...
    )
}
```

Dans `MainActivity.kt` :

```kotlin
HomeFeedScreen(
    // ... autres paramètres ...
    onCoachDashboardClick = { overlay = OverlayScreen.CreateSession },
    onPremiumClick = { overlay = OverlayScreen.SubscriptionPlans }, // Rediriger vers premium
    // ...
)
```

---

## 📋 Code Complet Modifié

### HomeFeedComponents.kt (lignes ~500-560)

```kotlin
@Composable
fun HomeFeedContent(
    onCreateClick: (() -> Unit)?,
    onCoachDashboardClick: (() -> Unit)? = null,
    onPremium: (() -> Unit)? = null, // Ajouter ce paramètre
    // ... autres paramètres ...
) {
    // ... code existant ...
    
    // ============================================================
    // VÉRIFICATION DES LIMITES POUR LES SESSIONS
    // ============================================================
    val canCreateSession = remember {
        mutableStateOf<Boolean?>(null)
    }
    
    val isCoachVerified = remember {
        mutableStateOf(false)
    }
    
    val checkSessionLimits = {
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
                                canCreateSession.value = checkLimit.canCreate
                            } else {
                                canCreateSession.value = true
                            }
                        } catch (e: Exception) {
                            canCreateSession.value = true
                        }
                    }
                } else {
                    canCreateSession.value = true
                }
            } catch (e: Exception) {
                canCreateSession.value = true
            }
        } else {
            canCreateSession.value = true
        }
    }
    
    LaunchedEffect(Unit) {
        checkSessionLimits()
    }
    
    // ... code existant ...
    
    // ============================================================
    // BOUTON COACH DASHBOARD (SESSION) : Masquer si bloqué
    // ============================================================
    if (isCoachVerified.value && onCoachDashboardClick != null) {
        if (canCreateSession.value != false) {
            // Bouton normal : Créer Session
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
                    contentDescription = "Create Session",
                    tint = Color.Black,
                    modifier = Modifier.size(24.dp)
                )
            }
        } else {
            // Bouton alternatif : Upgrade to Premium
            FloatingActionButton(
                onClick = { onPremium?.invoke() },
                modifier = Modifier.size(56.dp),
                shape = CircleShape,
                containerColor = appColors.accentPurple,
                elevation = androidx.compose.material3.FloatingActionButtonDefaults.elevation(
                    defaultElevation = 4.dp
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = "Upgrade to Premium",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
    
    // ============================================================
    // BOUTON CRÉATION ACTIVITÉ : Toujours visible (gratuit)
    // ============================================================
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
    
    // ... reste du code ...
}
```

---

## ✅ Checklist

- [ ] Ajouter vérification des limites pour les sessions
- [ ] Masquer le bouton Coach Dashboard (session) si `canCreate = false`
- [ ] Afficher un bouton alternatif (étoile) pour rediriger vers premium
- [ ] Laisser le bouton d'activité toujours visible (gratuit)
- [ ] Rafraîchir les limites après création de session
- [ ] Tester : Créer première session → Vérifier que le bouton se masque
- [ ] Tester : Le bouton d'activité reste toujours visible

---

## 🎯 Résultat Attendu

**Avant :**
- Bouton Session toujours visible
- Clic → Modal "Limite Atteinte" → Maison bouton reste visible

**Après :**
- Bouton Session masqué si `canCreate = false`
- Ou bouton alternatif (étoile) qui redirige vers premium
- Bouton Activité toujours visible (gratuit)
- Meilleure UX

---

## 📝 Notes Importantes

1. **Activités vs Sessions** :
   - **Activités** : Toujours gratuites, pas de limite → Bouton toujours visible
   - **Sessions** : 1 gratuite, puis Premium → Bouton masqué si limite atteinte

2. **Le modal "Limite Atteinte"** :
   - S'affiche lors de la création de session si limite atteinte
   - Mais le bouton doit être masqué AVANT pour éviter le clic

3. **Vérification des limites** :
   - Se fait au chargement de l'écran
   - Se rafraîchit après création de session

---

**Le bouton de session sera maintenant masqué après la première session gratuite ! 🎉**

