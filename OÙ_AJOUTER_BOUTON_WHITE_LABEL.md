# 📍 Où ajouter le bouton "Configurer White Label Solution"

## 🔍 Problème identifié

D'après votre image, **le bouton "Configurer White Label Solution" n'apparaît pas** sur la carte Premium Platinum.

Dans le code actuel, il n'y a qu'un seul bouton qui affiche :
- **"Current Plan"** si Premium Platinum est actif
- **"Upgrade Now"** si ce n'est pas le plan actuel

---

## ✅ Solution : Ajouter le bouton dans le code

### 📄 Fichier à modifier :

`app/src/main/java/com/example/damandroid/presentation/premium/ui/PremiumSubscriptionScreen.kt`

### 📍 Emplacement exact :

**Ligne 666** (après le bouton "Current Plan" / "Upgrade Now")

### 🔧 Code à ajouter :

```kotlin
// Après le bouton "Current Plan" / "Upgrade Now" (ligne 666)
// Ajouter ce code :

if (isCurrentPlan && plan.type == "premium_platinum" && plan.features.apiAccess) {
    Spacer(modifier = Modifier.height(12.dp))
    
    Button(
        onClick = {
            // TODO: Naviguer vers la page de configuration White Label
            // Exemple: onNavigateToWhiteLabelConfiguration()
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFFFFD700) // Couleur or pour White Label
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Business,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Configurer White Label",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
```

---

## 📱 Où apparaîtra le bouton ?

Après l'ajout du code, la carte Premium Platinum ressemblera à :

```
┌─────────────────────────────┐
│  💎 Premium Platinum        │
│  29€/month                  │
│                             │
│  ✓ Unlimited activities     │
│  ✓ Advanced Analytics       │
│  ✓ Priority Support         │
│  ✓ Custom Branding          │
│  ✓ Featured Listing         │
│  ✓ White Label Solution     │
│                             │
│  ┌─────────────────────┐   │
│  │ [Current Plan]      │   │ ← Bouton existant
│  └─────────────────────┘   │
│                             │
│  ┌─────────────────────┐   │
│  │ [Configurer White   │   │ ← NOUVEAU BOUTON !
│  │  Label]             │   │
│  └─────────────────────┘   │
└─────────────────────────────┘
```

---

## 🎯 Conditions pour afficher le bouton

Le bouton s'affichera **uniquement si** :

1. ✅ `isCurrentPlan == true` (Premium Platinum est le plan actif)
2. ✅ `plan.type == "premium_platinum"` (C'est bien le plan Platinum)
3. ✅ `plan.features.apiAccess == true` (White Label est disponible)

---

## 📋 Étapes pour implémenter

### Étape 1 : Ajouter le bouton dans PremiumSubscriptionScreen.kt

1. Ouvrir le fichier : `PremiumSubscriptionScreen.kt`
2. Aller à la ligne **666** (après le bouton "Current Plan")
3. Ajouter le code ci-dessus

### Étape 2 : Ajouter la navigation

Ajouter un paramètre de callback dans la fonction :

```kotlin
@Composable
fun PremiumPlanCard(
    plan: PremiumPlanDto,
    isCurrentPlan: Boolean,
    isLoading: Boolean = false,
    onUpgrade: () -> Unit,
    onConfigureWhiteLabel: () -> Unit = {} // ← AJOUTER CE PARAMÈTRE
) {
    // ... code existant ...
    
    // Dans le bouton :
    onClick = {
        onConfigureWhiteLabel() // ← Utiliser le callback
    }
}
```

### Étape 3 : Connecter la navigation

Dans l'écran parent, ajouter la navigation :

```kotlin
PremiumPlanCard(
    plan = plan,
    isCurrentPlan = isCurrentPlan,
    onUpgrade = { /* ... */ },
    onConfigureWhiteLabel = {
        // Naviguer vers la page de configuration White Label
        navController.navigate("white_label_configuration")
    }
)
```

---

## 📍 Résumé

**Emplacement du bouton dans le code :**
- **Fichier** : `PremiumSubscriptionScreen.kt`
- **Ligne** : Après la ligne 666
- **Condition** : Si `isCurrentPlan && plan.type == "premium_platinum"`

**Emplacement visuel :**
- **Page** : Premium Subscription
- **Carte** : Premium Platinum
- **Position** : En dessous du bouton "Current Plan"

---

**Une fois le code ajouté, le bouton apparaîtra dans l'application !** 🎯

