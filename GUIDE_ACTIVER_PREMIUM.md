# 🔧 Guide : Activer et Accéder au Premium

## ⚠️ PROBLÈME ACTUEL

Les écrans premium sont créés mais **pas accessibles** depuis l'application car il manque :
1. ❌ Un bouton pour ouvrir l'écran Premium
2. ❌ La connexion dans Settings ou Profile

---

## ✅ SOLUTION : Ajouter le Bouton Premium

### Option 1 : Ajouter dans Settings (Recommandé)

**Fichier :** `app/src/main/java/com/example/damandroid/presentation/settings/ui/SettingsScreen.kt`

#### Étape 1 : Ajouter le paramètre de navigation

```kotlin
@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onApplyVerification: (() -> Unit)?,
    onEditProfile: (() -> Unit)?,
    onChangePassword: (() -> Unit)?,
    onPremium: (() -> Unit)?,  // ← AJOUTER CETTE LIGNE
    onLogout: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    // ...
    SettingsScreen(
        // ...
        onPremium = onPremium,  // ← AJOUTER CETTE LIGNE
        // ...
    )
}

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    onApplyVerification: (() -> Unit)?,
    onEditProfile: (() -> Unit)?,
    onChangePassword: (() -> Unit)?,
    onPremium: (() -> Unit)?,  // ← AJOUTER CETTE LIGNE
    onLogout: (() -> Unit)?,
    onToggleChanged: (String, Boolean) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    // ...
    ContentState(
        // ...
        onPremium = onPremium,  // ← AJOUTER CETTE LIGNE
        // ...
    )
}
```

#### Étape 2 : Ajouter la section Premium dans ContentState

Trouvez la section où les sections sont créées (vers la ligne 198) et ajoutez :

```kotlin
val premiumSection = SettingsSection(
    "Premium",
    listOf(
        SettingsItem(
            id = "premium_subscription",
            label = "Premium Subscription",
            icon = "star",  // ou "workspace_premium"
            type = SettingsItemType.NAVIGATE,
            value = null,
            extra = "Upgrade your plan"
        )
    )
)

val sections = listOfNotNull(
    premiumSection,  // ← AJOUTER EN PREMIER (pour être visible en haut)
    appearanceSection,
    SettingsSection("Account", settings.accountSettings),
    // ...
)
```

#### Étape 3 : Ajouter la navigation dans onNavigate

Trouvez la fonction `onNavigate` (vers la ligne 245) et ajoutez :

```kotlin
onNavigate = { item ->
    when (item.id) {
        "premium_subscription" -> onPremium?.invoke()  // ← AJOUTER
        "edit_profile" -> onEditProfile?.invoke()
        "change_password" -> onChangePassword?.invoke()
        // ...
    }
}
```

#### Étape 4 : Ajouter l'icône Star

Ajoutez dans la fonction qui convertit les icônes (si nécessaire) :

```kotlin
fun String.toImageVector(): ImageVector {
    return when (this) {
        "star" -> Icons.Default.Star  // ← AJOUTER
        "dark_mode" -> Icons.Default.DarkMode
        // ...
        else -> Icons.Default.Settings
    }
}
```

**N'oubliez pas d'importer :**
```kotlin
import androidx.compose.material.icons.filled.Star
```

#### Étape 5 : Connecter dans MainActivity

Dans `MainActivity.kt`, trouvez `SettingsRoute` (vers la ligne 901) et modifiez :

```kotlin
OverlayScreen.Settings -> SettingsRoute(
    viewModel = settingsViewModel,
    onBack = { overlay = null },
    onApplyVerification = { overlay = OverlayScreen.ApplyVerification },
    onEditProfile = { overlay = OverlayScreen.EditProfile },
    onChangePassword = { overlay = OverlayScreen.ChangePassword },
    onPremium = { overlay = OverlayScreen.PremiumSubscription },  // ← AJOUTER
    onLogout = { 
        verificationStore.clearVerificationStatus()
        onLogout() 
    },
    modifier = Modifier.fillMaxSize()
)
```

---

### Option 2 : Ajouter dans Profile (Alternative)

Si vous préférez ajouter dans Profile, modifiez `ProfileScreen.kt` :

**Fichier :** `app/src/main/java/com/example/damandroid/presentation/profile/ui/ProfileScreen.kt`

Ajoutez un bouton Premium dans le profil :

```kotlin
// Ajouter un bouton Premium dans la section des actions
Button(
    onClick = { onPremium?.invoke() },
    modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp),
    colors = ButtonDefaults.buttonColors(
        containerColor = Color(0xFFFFD700)  // Or color
    )
) {
    Icon(Icons.Default.Star, contentDescription = null)
    Spacer(modifier = Modifier.width(8.dp))
    Text("Premium")
}
```

---

## 🧪 TEST RAPIDE

### Test 1 : Vérifier la Navigation

1. **Lancer l'app**
2. **Aller dans Settings**
3. **Vérifier que "Premium Subscription" est visible**
4. **Cliquer dessus**
5. **Vérifier que l'écran Premium s'ouvre**

### Test 2 : Vérifier les Écrans Premium

Depuis l'écran Premium, tester :
- [ ] Bouton "Analytics" (si plan premium actif)
- [ ] Bouton "Billing" (si plan premium actif)
- [ ] Bouton "Notifications" (si plan premium actif)
- [ ] Navigation vers chaque écran fonctionne

---

## 🐛 DÉBOGAGE

### Problème : Le bouton n'apparaît pas

**Solution :**
1. Vérifier que `premiumSection` est dans la liste `sections`
2. Vérifier que l'icône est correctement importée
3. Vérifier que `SettingsItemType.NAVIGATE` est utilisé

### Problème : Rien ne se passe au clic

**Solution :**
1. Vérifier que `onPremium` est passé dans tous les composants
2. Vérifier que `onPremium?.invoke()` est appelé dans `onNavigate`
3. Vérifier que `overlay = OverlayScreen.PremiumSubscription` est dans MainActivity

### Problème : L'écran Premium ne s'affiche pas

**Solution :**
1. Vérifier que `OverlayScreen.PremiumSubscription` est dans le `when` de MainActivity
2. Vérifier que `PremiumSubscriptionRoute` est importé
3. Vérifier les logs pour les erreurs

---

## 📋 CHECKLIST COMPLÈTE

### Dans SettingsScreen.kt
- [ ] Ajouter `onPremium: (() -> Unit)?` dans `SettingsRoute`
- [ ] Ajouter `onPremium: (() -> Unit)?` dans `SettingsScreen`
- [ ] Créer `premiumSection` avec SettingsItem
- [ ] Ajouter `premiumSection` dans la liste `sections`
- [ ] Ajouter le cas "premium_subscription" dans `onNavigate`
- [ ] Importer `Icons.Default.Star`

### Dans MainActivity.kt
- [ ] Ajouter `onPremium = { overlay = OverlayScreen.PremiumSubscription }` dans `SettingsRoute`

### Vérifications
- [ ] L'app compile sans erreur
- [ ] Le bouton Premium apparaît dans Settings
- [ ] Le clic ouvre l'écran Premium
- [ ] La navigation fonctionne

---

## 🚀 CODE COMPLET À COPIER

### SettingsRoute - Modifier la signature

```kotlin
@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onApplyVerification: (() -> Unit)?,
    onEditProfile: (() -> Unit)?,
    onChangePassword: (() -> Unit)?,
    onPremium: (() -> Unit)?,  // AJOUTER
    onLogout: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    SettingsScreen(
        state = uiState,
        onBack = onBack,
        onApplyVerification = onApplyVerification,
        onEditProfile = onEditProfile,
        onChangePassword = onChangePassword,
        onPremium = onPremium,  // AJOUTER
        onLogout = onLogout,
        onToggleChanged = viewModel::onToggleChanged,
        onRefresh = viewModel::refresh,
        modifier = modifier
    )
}
```

### SettingsScreen - Ajouter le paramètre et la section

```kotlin
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    onApplyVerification: (() -> Unit)?,
    onEditProfile: (() -> Unit)?,
    onChangePassword: (() -> Unit)?,
    onPremium: (() -> Unit)?,  // AJOUTER
    onLogout: (() -> Unit)?,
    onToggleChanged: (String, Boolean) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    // ... existing code ...
    
    val premiumSection = SettingsSection(
        "Premium",
        listOf(
            SettingsItem(
                id = "premium_subscription",
                label = "Premium Subscription",
                icon = "star",
                type = SettingsItemType.NAVIGATE,
                value = null,
                extra = "Upgrade your plan"
            )
        )
    )

    val sections = listOfNotNull(
        premiumSection,  // AJOUTER EN PREMIER
        appearanceSection,
        SettingsSection("Account", settings.accountSettings),
        // ... rest of sections
    )
    
    // ... dans onNavigate, ajouter :
    onNavigate = { item ->
        when (item.id) {
            "premium_subscription" -> onPremium?.invoke()  // AJOUTER
            "edit_profile" -> onEditProfile?.invoke()
            // ... rest
        }
    }
}
```

### MainActivity - Connecter la navigation

```kotlin
OverlayScreen.Settings -> SettingsRoute(
    viewModel = settingsViewModel,
    onBack = { overlay = null },
    onApplyVerification = { overlay = OverlayScreen.ApplyVerification },
    onEditProfile = { overlay = OverlayScreen.EditProfile },
    onChangePassword = { overlay = OverlayScreen.ChangePassword },
    onPremium = { overlay = OverlayScreen.PremiumSubscription },  // AJOUTER
    onLogout = { 
        verificationStore.clearVerificationStatus()
        onLogout() 
    },
    modifier = Modifier.fillMaxSize()
)
```

---

## ✅ Après avoir fait ces modifications

1. **Recompiler l'app**
2. **Ouvrir Settings**
3. **Voir "Premium Subscription" en haut**
4. **Cliquer dessus**
5. **Voir l'écran Premium s'ouvrir !**

---

## 🎯 PROCHAINE ÉTAPE

Une fois que la navigation fonctionne :
1. ✅ Tester l'accès à Analytics
2. ✅ Tester l'accès à Billing
3. ✅ Tester l'accès à Notifications
4. ✅ Tester la création d'activité avec limites

---

**Suivez ces étapes et le Premium sera accessible ! 🚀**

