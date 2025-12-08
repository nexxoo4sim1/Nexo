# 📝 Exemple d'Utilisation - Extension pour Changement de Langue

## 🎯 Méthode Simple et Professionnelle

### **1. Extension Kotlin (StringResources.kt)**

Fichier créé : `app/src/main/java/com/example/damandroid/util/StringResources.kt`

Cette extension fournit 3 méthodes simples :

#### **A. Dans les Composables (Recommandé)**
```kotlin
import com.example.damandroid.util.stringResource

@Composable
fun MyScreen() {
    Text(text = stringResource(R.string.welcome_back))
    Button(onClick = { }) {
        Text(text = stringResource(R.string.sign_in))
    }
}
```

#### **B. Extension pour Context**
```kotlin
val context = LocalContext.current
val text = context.getString(R.string.welcome_back)
```

#### **C. API Directe**
```kotlin
import com.example.damandroid.util.StringResources

val context = LocalContext.current
val text = StringResources.getString(context, R.string.welcome_back)
```

---

## ✅ Exemples Concrets Déjà Implémentés

### **1. BottomNav.kt**
```kotlin
// AVANT
TabItem("home", Icons.Default.Home, "Home")
TabItem("chat", Icons.Default.Chat, "Chat")

// APRÈS
TabItem("home", Icons.Default.Home, stringResource(R.string.home))
TabItem("chat", Icons.Default.Chat, stringResource(R.string.chat))
```

### **2. LoginScreen.kt**
```kotlin
// AVANT
Text(text = "Welcome Back")
Text(text = "Sign In")

// APRÈS
Text(text = stringResource(R.string.welcome_back))
Text(text = stringResource(R.string.sign_in))
```

### **3. SettingsScreen.kt**
```kotlin
// AVANT
SettingsSection("Premium", ...)
SettingsSection("Language", ...)

// APRÈS
SettingsSection(stringResource(R.string.premium), ...)
SettingsSection(stringResource(R.string.language), ...)
```

---

## 🔄 Comment Migrer un Écran

### **Étape 1 : Importer l'extension**
```kotlin
import com.example.damandroid.util.stringResource
```

### **Étape 2 : Remplacer les textes hardcodés**
```kotlin
// ❌ AVANT
Text("Welcome")
Button("Sign In")

// ✅ APRÈS
Text(stringResource(R.string.welcome_back))
Button(stringResource(R.string.sign_in))
```

### **Étape 3 : Ajouter les traductions dans strings.xml**

**values/strings.xml** (par défaut - Anglais)
```xml
<string name="welcome_back">Welcome Back</string>
<string name="sign_in">Sign In</string>
```

**values-fr/strings.xml** (Français)
```xml
<string name="welcome_back">Bon retour</string>
<string name="sign_in">Se connecter</string>
```

**values-ar/strings.xml** (Arabe)
```xml
<string name="welcome_back">مرحباً بعودتك</string>
<string name="sign_in">تسجيل الدخول</string>
```

---

## 📋 Liste des Strings Déjà Disponibles

### **Authentification**
- `welcome_back` - "Welcome Back" / "Bon retour" / "مرحباً بعودتك"
- `sign_in_continue` - "Sign in to continue..." / "Connectez-vous pour continuer..." / "قم بتسجيل الدخول..."
- `email` - "Email" / "Email" / "البريد الإلكتروني"
- `password` - "Password" / "Mot de passe" / "كلمة المرور"
- `remember_me` - "Remember me" / "Se souvenir de moi" / "تذكرني"
- `forgot_password` - "Forgot password?" / "Mot de passe oublié ?" / "نسيت كلمة المرور؟"
- `sign_in` - "Sign In" / "Se connecter" / "تسجيل الدخول"
- `sign_up` - "Sign Up" / "S'inscrire" / "إنشاء حساب"
- `continue_with_google` - "Continue with Google" / "Continuer avec Google" / "المتابعة مع Google"
- `continue_with_facebook` - "Continue with Facebook" / "Continuer avec Facebook" / "المتابعة مع Facebook"
- `dont_have_account` - "Don't have an account?" / "Vous n'avez pas de compte ?" / "ليس لديك حساب؟"
- `or` - "or" / "ou" / "أو"

### **Navigation**
- `home` - "Home" / "Accueil" / "الرئيسية"
- `sessions` - "Sessions" / "Sessions" / "الجلسات"
- `chat` - "Chat" / "Chat" / "الدردشة"
- `dashboard` - "Dashboard" / "Tableau de bord" / "لوحة التحكم"
- `profile` - "Profile" / "Profil" / "الملف الشخصي"
- `ai_coach` - "AI Coach" / "Coach IA" / "المدرب الذكي"

### **Paramètres**
- `settings` - "Settings" / "Paramètres" / "الإعدادات"
- `premium` - "Premium" / "Premium" / "بريميوم"
- `premium_subscription` - "Premium Subscription" / "Abonnement Premium" / "اشتراك بريميوم"
- `upgrade_your_plan` - "Upgrade your plan" / "Améliorez votre plan" / "قم بترقية خطتك"
- `appearance` - "Appearance" / "Apparence" / "المظهر"
- `night_mode` - "Night Mode" / "Mode sombre" / "الوضع الليلي"
- `language` - "Language" / "Langue" / "اللغة"
- `account` - "Account" / "Compte" / "الحساب"
- `edit_profile` - "Edit Profile" / "Modifier le profil" / "تعديل الملف الشخصي"
- `change_password` - "Change Password" / "Changer le mot de passe" / "تغيير كلمة المرور"
- `get_verified` - "Get verified" / "Vérification" / "الحصول على التحقق"
- `unlock_verified_badge` - "Unlock the verified badge..." / "Débloquez le badge vérifié..." / "افتح شارة التحقق..."
- `apply_now` - "Apply now" / "Postuler maintenant" / "تقدم الآن"

### **Home Feed**
- `search_activities` - "Search activities…" / "Rechercher des activités…" / "البحث عن الأنشطة…"
- `filter` - "Filter" / "Filtrer" / "تصفية"
- `ai_matchmaker` - "AI Matchmaker" / "Matchmaker IA" / "مطابق الذكي"
- `quick_match` - "Quick Match" / "Match rapide" / "مطابقة سريعة"
- `explore_more` - "Explore More" / "Explorer plus" / "استكشف المزيد"
- `individual` - "Individual" / "Individuel" / "فردي"
- `coach` - "Coach" / "Coach" / "مدرب"
- `mine` - "Mine" / "Moi" / "خاص بي"
- `chat_now` - "Chat Now" / "Chat maintenant" / "دردشة الآن"
- `join` - "Join" / "Rejoindre" / "انضم"
- `spots_remaining` - "spots remaining" / "places restantes" / "أماكن متبقية"

### **Profil**
- `no_description` - "No description" / "Aucune description" / "لا يوجد وصف"
- `rating` - "Rating" / "Note" / "التقييم"
- `hosted` - "Hosted" / "Organisées" / "استضاف"
- `joined` - "Joined" / "Rejointes" / "انضم"
- `coach_dashboard` - "Coach Dashboard" / "Tableau de bord Coach" / "لوحة تحكم المدرب"
- `achievements` - "Achievements" / "Réalisations" / "الإنجازات"
- `medals` - "Medals" / "Médailles" / "الميداليات"
- `activities` - "Activities" / "Activités" / "الأنشطة"
- `about` - "About" / "À propos" / "حول"
- `interests` - "Interests" / "Intérêts" / "الاهتمامات"

---

## 🚀 Avantages de cette Méthode

1. ✅ **Automatique** : Change selon la langue sélectionnée
2. ✅ **Type-safe** : Erreurs de compilation si ressource manquante
3. ✅ **Facile** : Une seule ligne de code
4. ✅ **Maintenable** : Toutes les traductions au même endroit
5. ✅ **RTL Support** : Automatique pour l'arabe
6. ✅ **Réutilisable** : Même méthode partout

---

## 📖 Guide Complet

Voir le fichier `📖_GUIDE_UTILISATION_EXTENSION_LANGUE.md` pour plus de détails.

