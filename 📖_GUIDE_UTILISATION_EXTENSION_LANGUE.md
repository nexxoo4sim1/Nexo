# 📖 Guide d'Utilisation - Extension et API pour le Changement de Langue

## 🎯 Vue d'ensemble

Ce guide explique comment utiliser l'extension Kotlin et l'API helper pour changer automatiquement tous les textes de l'application selon la langue sélectionnée (Français, Anglais, Arabe).

## 🔧 Méthodes Disponibles

### 1. **Extension pour Context** (Recommandé)

```kotlin
// Dans une fonction normale (non-Composable)
val context = LocalContext.current
val welcomeText = context.getString(R.string.welcome_back)
```

### 2. **Composable Helper** (Pour Jetpack Compose)

```kotlin
// Dans un Composable
import com.example.damandroid.util.stringResource

@Composable
fun MyScreen() {
    val welcomeText = stringResource(R.string.welcome_back)
    Text(text = welcomeText)
}
```

### 3. **StringResources Object** (API directe)

```kotlin
import com.example.damandroid.util.StringResources

val context = LocalContext.current
val welcomeText = StringResources.getString(context, R.string.welcome_back)
```

## 📝 Exemples d'Utilisation

### **Exemple 1 : LoginScreen**

**Avant (texte hardcodé) :**
```kotlin
Text(text = "Welcome Back")
Text(text = "Sign in to continue your fitness journey")
```

**Après (avec extension) :**
```kotlin
val context = LocalContext.current
Text(text = context.getString(R.string.welcome_back))
Text(text = context.getString(R.string.sign_in_continue))
```

**Ou avec Composable helper :**
```kotlin
@Composable
fun LoginScreen() {
    Text(text = stringResource(R.string.welcome_back))
    Text(text = stringResource(R.string.sign_in_continue))
}
```

### **Exemple 2 : BottomNav**

**Avant :**
```kotlin
TabItem("home", Icons.Default.Home, "Home")
TabItem("chat", Icons.Default.Chat, "Chat")
```

**Après :**
```kotlin
val context = LocalContext.current
TabItem("home", Icons.Default.Home, context.getString(R.string.home))
TabItem("chat", Icons.Default.Chat, context.getString(R.string.chat))
```

### **Exemple 3 : Settings**

**Avant :**
```kotlin
Text("Premium")
Text("Language")
Text("Edit Profile")
```

**Après :**
```kotlin
@Composable
fun SettingsScreen() {
    Text(stringResource(R.string.premium))
    Text(stringResource(R.string.language))
    Text(stringResource(R.string.edit_profile))
}
```

## 🔄 Migration Progressive

### **Étape 1 : Identifier les textes hardcodés**

Rechercher dans le code :
```kotlin
// Chercher les patterns comme :
Text("Welcome Back")
Text("Sign In")
Button("Continue")
```

### **Étape 2 : Ajouter les traductions**

Ajouter dans `values-fr/strings.xml`, `values-en/strings.xml`, `values-ar/strings.xml` :
```xml
<string name="welcome_back">Welcome Back</string>
```

### **Étape 3 : Remplacer par l'extension**

Remplacer :
```kotlin
Text("Welcome Back")
```

Par :
```kotlin
Text(stringResource(R.string.welcome_back))
```

## 📋 Checklist de Migration

### **Écrans à migrer :**

- [ ] LoginScreen (`presentation/authent/ui/LoginScreen.kt`)
- [ ] SignUpPage (`presentation/authent/ui/SignUpPage.kt`)
- [ ] ResetPasswordPage (`presentation/authent/ui/ResetPasswordPage.kt`)
- [ ] BottomNav (`presentation/navigation/BottomNav.kt`)
- [ ] SettingsScreen (`presentation/settings/ui/SettingsScreen.kt`)
- [ ] HomeFeedScreen (`presentation/homefeed/ui/HomeFeedScreen.kt`)
- [ ] ProfileScreen (`presentation/profile/ui/ProfileScreen.kt`)
- [ ] ChatScreen (`presentation/chat/ui/ChatScreen.kt`)
- [ ] EventDetailsScreen (`presentation/eventdetails/ui/EventDetailsScreen.kt`)
- [ ] AICoachScreen (`presentation/ai/ui/AICoachScreen.kt`)

## 🎨 Pattern Recommandé

### **Dans les Composables :**

```kotlin
@Composable
fun MyScreen() {
    // Utiliser stringResource() - Plus simple et automatique
    Column {
        Text(text = stringResource(R.string.welcome_back))
        Button(onClick = { }) {
            Text(text = stringResource(R.string.sign_in))
        }
    }
}
```

### **Dans les fonctions non-Composables :**

```kotlin
fun myFunction(context: Context) {
    // Utiliser context.getString()
    val text = context.getString(R.string.welcome_back)
    // ...
}
```

### **Avec formatage :**

```kotlin
// Dans strings.xml
<string name="welcome_user">Welcome, %s!</string>

// Dans le code
val userName = "John"
Text(text = stringResource(R.string.welcome_user, userName))
```

## ✅ Avantages

1. **Automatique** : Change automatiquement selon la langue sélectionnée
2. **Type-safe** : Erreurs de compilation si la ressource n'existe pas
3. **Facile à maintenir** : Toutes les traductions au même endroit
4. **Support RTL** : Automatique pour l'arabe
5. **Réutilisable** : Une seule méthode pour toute l'application

## 🚀 Démarrage Rapide

1. **Importer l'extension :**
```kotlin
import com.example.damandroid.util.stringResource
```

2. **Remplacer les textes :**
```kotlin
// Avant
Text("Welcome")

// Après
Text(stringResource(R.string.welcome_back))
```

3. **Tester** : Changer la langue dans Settings → Language

---

**Note :** Tous les textes qui utilisent `stringResource()` ou `context.getString()` changeront automatiquement selon la langue sélectionnée par l'utilisateur.

