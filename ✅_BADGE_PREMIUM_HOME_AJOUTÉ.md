# ✅ Badge Premium Ajouté dans la Page Home

## 📋 Modifications Effectuées

Un **indicateur de plan premium** a été ajouté dans la page Home pour afficher le type d'abonnement actuel de l'utilisateur.

---

## 🎯 Fonctionnalités

### Badge Premium Plan
- ✅ **Affichage automatique** : Le badge s'affiche uniquement si l'utilisateur a un plan premium (pas "free")
- ✅ **Couleurs distinctes** :
  - **Premium Normal** : Violet (`#8B5CF6`)
  - **Premium Gold** : Or (`#FFB800`)
  - **Premium Platinum** : Indigo (`#6366F1`)
- ✅ **Icône** : Icône `WorkspacePremium` pour identifier visuellement
- ✅ **Cliquable** : Le badge est cliquable et redirige vers la page Premium Subscription
- ✅ **Position** : Affiché à côté de "Near You" dans le header

---

## 📍 Emplacement

Le badge apparaît dans la page **Home** (Discover), à côté du texte "Near You" :

```
Discover
Near You [Premium] ← Badge ici
```

---

## 🔧 Code Ajouté

### 1. Composant PremiumPlanBadge

Ajouté dans `HomeFeedComponents.kt` :

```kotlin
@Composable
private fun PremiumPlanBadge(
    onPremiumClick: (() -> Unit)?,
    appColors: AppThemeColors,
    cardSurface: Color,
    cardBorder: Color,
    accentPurple: Color,
    titleColor: Color
) {
    var currentPlanType by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    
    // Charger le plan premium actuel depuis l'API
    LaunchedEffect(Unit) {
        try {
            val token = UserSession.token
            if (token != null) {
                val subscriptionApiService = RetrofitClient.subscriptionApiService
                val response = subscriptionApiService.getMySubscription()
                if (response.isSuccessful && response.body() != null) {
                    currentPlanType = response.body()?.type
                }
            }
        } catch (e: Exception) {
            Log.e("PremiumPlanBadge", "Error loading subscription: ${e.message}")
        } finally {
            isLoading = false
        }
    }
    
    // Afficher uniquement si l'utilisateur a un plan premium (pas free)
    if (!isLoading && currentPlanType != null && currentPlanType != "free") {
        val planDisplayName = when (currentPlanType) {
            "premium_normal" -> "Premium"
            "premium_gold" -> "Gold"
            "premium_platinum" -> "Platinum"
            else -> null
        }
        
        val planColor = when (currentPlanType) {
            "premium_normal" -> Color(0xFF8B5CF6) // Purple
            "premium_gold" -> Color(0xFFFFB800) // Gold
            "premium_platinum" -> Color(0xFF6366F1) // Indigo
            else -> accentPurple
        }
        
        if (planDisplayName != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = planColor.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, planColor.copy(alpha = 0.3f)),
                modifier = Modifier
                    .height(22.dp)
                    .clickable(enabled = onPremiumClick != null) {
                        onPremiumClick?.invoke()
                    }
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .wrapContentHeight(Alignment.CenterVertically),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.WorkspacePremium,
                        contentDescription = null,
                        tint = planColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = planDisplayName,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = planColor,
                        letterSpacing = 0.2.sp
                    )
                }
            }
        }
    }
}
```

### 2. Intégration dans HomeFeedContent

Le badge est affiché dans le header, à côté de "Near You" :

```kotlin
Row(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    Text(
        text = "Near You",
        fontSize = 14.sp,
        color = Color(0xFF9CA3AF)
    )
    // Badge Premium Plan
    PremiumPlanBadge(
        onPremiumClick = onPremiumClick,
        appColors = appColors,
        cardSurface = cardSurface,
        cardBorder = cardBorder,
        accentPurple = accentPurple,
        titleColor = titleText
    )
}
```

### 3. Navigation

Le callback `onPremiumClick` a été ajouté dans :
- ✅ `HomeFeedRoute`
- ✅ `HomeFeedScreen`
- ✅ `HomeFeedContent`
- ✅ `MainActivity` (navigation vers `OverlayScreen.PremiumSubscription`)

---

## 🎨 Design

Le badge utilise un style cohérent avec le reste de l'application :
- **Fond** : Couleur du plan avec 15% d'opacité
- **Bordure** : Couleur du plan avec 30% d'opacité
- **Icône** : `WorkspacePremium` de Material Icons
- **Texte** : Nom du plan en gras
- **Taille** : 22dp de hauteur, adapté pour être affiché à côté de "Near You"

---

## 📱 Comportement

1. **Chargement** : Le badge charge automatiquement le plan premium de l'utilisateur au démarrage
2. **Affichage conditionnel** : 
   - ✅ Affiche si plan = `premium_normal`, `premium_gold`, ou `premium_platinum`
   - ❌ N'affiche pas si plan = `free` ou `null`
3. **Interaction** : 
   - Clic sur le badge → Ouvre la page Premium Subscription
   - Permet de gérer l'abonnement, voir les détails, etc.

---

## 🧪 Test

Pour tester :
1. ✅ Ouvrir la page Home
2. ✅ Vérifier que le badge s'affiche si vous avez un plan premium
3. ✅ Vérifier que le badge n'apparaît pas si vous avez le plan "free"
4. ✅ Cliquer sur le badge et vérifier la navigation vers Premium Subscription

---

## ✅ Résultat

Un badge élégant et discret qui affiche le plan premium actuel, permettant à l'utilisateur de :
- ✅ Voir rapidement son type d'abonnement
- ✅ Accéder facilement à la page Premium pour gérer son abonnement
- ✅ Avoir une indication visuelle de son statut premium

---

**Le badge premium est maintenant fonctionnel dans la page Home !** 🎉

