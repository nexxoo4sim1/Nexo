// ============================================================
// MODIFICATION À APPORTER DANS HomeFeedComponents.kt
// ============================================================
// Fichier: app/src/main/java/com/example/damandroid/presentation/homefeed/ui/components/HomeFeedComponents.kt
// 
// Objectif: Cacher le bouton de création (FloatingActionButton avec icône Add)
//           si l'utilisateur est bloqué (limite atteinte)
// ============================================================

// 1. AJOUTER CES IMPORTS EN HAUT DU FICHIER
import com.example.damandroid.presentation.subscription.data.SubscriptionApiService
import com.example.damandroid.api.RetrofitClient
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf

// 2. DANS LA FONCTION HomeFeedContent, AVANT LES FLOATING ACTION BUTTONS
//    Ajouter cette vérification :

@Composable
fun HomeFeedContent(
    // ... tous les paramètres existants ...
    onCreateClick: (() -> Unit)?,
    // ... autres paramètres ...
) {
    // ... code existant ...
    
    // ============================================================
    // AJOUTER CETTE SECTION : Vérification des limites
    // ============================================================
    
    // État pour savoir si l'utilisateur peut créer une activité
    val canCreateActivity = remember {
        mutableStateOf<Boolean?>(null) // null = en cours de vérification
    }
    
    // Vérifier si l'utilisateur est un coach vérifié
    val isCoachVerified = remember {
        mutableStateOf(false)
    }
    
    // Vérifier les limites pour les coaches vérifiés
    LaunchedEffect(Unit) {
        val user = com.example.damandroid.auth.UserSession.user
        isCoachVerified.value = user?.isCoachVerified == true
        
        if (isCoachVerified.value) {
            // Coach vérifié : vérifier les limites
            try {
                val token = com.example.damandroid.auth.UserSession.token
                if (token != null) {
                    val subscriptionApiService = RetrofitClient.subscriptionApiService
                    val response = subscriptionApiService.checkLimit("Bearer $token")
                    
                    if (response.isSuccessful && response.body() != null) {
                        val checkLimit = response.body()!!
                        canCreateActivity.value = checkLimit.canCreate
                        android.util.Log.d(
                            "HomeFeedContent", 
                            "✅ Limit check: canCreate=${checkLimit.canCreate}, " +
                            "used=${checkLimit.activitiesUsed}/${checkLimit.activitiesLimit}, " +
                            "message=${checkLimit.message}"
                        )
                    } else {
                        // En cas d'erreur, permettre la création (ne pas bloquer)
                        canCreateActivity.value = true
                        android.util.Log.w("HomeFeedContent", "⚠️ Failed to check limit, allowing creation")
                    }
                } else {
                    canCreateActivity.value = true
                }
            } catch (e: Exception) {
                android.util.Log.e("HomeFeedContent", "❌ Error checking limit: ${e.message}", e)
                // En cas d'erreur, permettre la création
                canCreateActivity.value = true
            }
        } else {
            // Utilisateur normal (pas coach vérifié) : toujours permettre la création
            canCreateActivity.value = true
            android.util.Log.d("HomeFeedContent", "ℹ️ User is not a verified coach, allowing creation")
        }
    }
    
    // ============================================================
    // MODIFIER LA SECTION DES FLOATING ACTION BUTTONS
    // ============================================================
    
    // Floating Action Buttons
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
            
            // ============================================================
            // MODIFIER CE BOUTON : Ajouter la condition canCreateActivity
            // ============================================================
            
            // Floating Action Button for creating activity - Bottom button
            // Afficher seulement si canCreateActivity n'est pas false
            // Si null (chargement) ou true, afficher le bouton
            // Si false (bloqué), cacher le bouton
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
            // Si canCreateActivity.value == false, le bouton ne s'affiche pas
        }
    }
    
    // ... reste du code existant ...
}

// ============================================================
// 3. ASSURER QUE subscriptionApiService EXISTE DANS RetrofitClient
// ============================================================
// Fichier: app/src/main/java/com/example/damandroid/api/RetrofitClient.kt
//
// Ajouter cette ligne dans l'object RetrofitClient :
//
// val subscriptionApiService: SubscriptionApiService = 
//     retrofit.create(SubscriptionApiService::class.java)
// ============================================================

// ============================================================
// 4. OPTIONNEL : Rafraîchir après création d'activité
// ============================================================
// Si vous voulez rafraîchir la vérification après qu'une activité
// soit créée, ajoutez ce LaunchedEffect dans HomeFeedScreen.kt :
//
// LaunchedEffect(/* déclencheur de création réussie */) {
//     if (isCoachVerified.value) {
//         try {
//             val token = com.example.damandroid.auth.UserSession.token
//             if (token != null) {
//                 val subscriptionApiService = RetrofitClient.subscriptionApiService
//                 val response = subscriptionApiService.checkLimit("Bearer $token")
//                 
//                 if (response.isSuccessful && response.body() != null) {
//                     val checkLimit = response.body()!!
//                     canCreateActivity.value = checkLimit.canCreate
//                 }
//             }
//         } catch (e: Exception) {
//             android.util.Log.e("HomeFeedScreen", "Error refreshing limit: ${e.message}", e)
//         }
//     }
// }
// ============================================================

