# Configuration des Clés API pour AI Coach

Ce guide explique comment configurer les clés API nécessaires pour utiliser les fonctionnalités AI Coach avec ChatGPT et YouTube.

## 📋 Prérequis

- Un compte OpenAI (pour ChatGPT)
- Un compte Google Cloud (pour YouTube Data API)

## 🔑 1. Configuration de la Clé API OpenAI

### Étape 1 : Créer un compte OpenAI
1. Allez sur [https://platform.openai.com/](https://platform.openai.com/)
2. Créez un compte ou connectez-vous
3. Allez dans la section "API Keys" : [https://platform.openai.com/api-keys](https://platform.openai.com/api-keys)

### Étape 2 : Créer une nouvelle clé API
1. Cliquez sur "Create new secret key"
2. Donnez un nom à votre clé (ex: "Nexo AI Coach")
3. Copiez la clé API (elle ne sera affichée qu'une seule fois !)
4. ⚠️ **Important** : Sauvegardez cette clé dans un endroit sûr

### Étape 3 : Ajouter la clé dans l'application
1. Ouvrez le fichier `app/src/main/res/values/strings.xml`
2. Remplacez `YOUR_OPENAI_API_KEY_HERE` par votre clé API OpenAI :
   ```xml
   <string name="openai_api_key">sk-xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx</string>
   ```

### 💰 Coûts
- OpenAI propose un crédit gratuit au début (environ $5)
- Le modèle `gpt-3.5-turbo` utilisé coûte environ $0.002 par 1000 tokens
- Chaque génération de conseils utilise environ 500-1500 tokens
- **Estimation** : ~$0.001-0.003 par génération de conseils

## 📺 2. Configuration de la Clé API YouTube

### Étape 1 : Créer un projet Google Cloud
1. Allez sur [Google Cloud Console](https://console.cloud.google.com/)
2. Créez un nouveau projet ou sélectionnez un projet existant
3. Donnez un nom à votre projet (ex: "Nexo Sports")

### Étape 2 : Activer YouTube Data API v3
1. Dans la barre de recherche, tapez "YouTube Data API v3"
2. Cliquez sur "YouTube Data API v3"
3. Cliquez sur "Enable" pour activer l'API

### Étape 3 : Créer une clé API
1. Allez dans "APIs & Services" > "Credentials"
2. Cliquez sur "Create Credentials" > "API Key"
3. Une clé API sera générée automatiquement
4. (Optionnel) Cliquez sur "Restrict Key" pour limiter l'utilisation :
   - **Application restrictions** : Android app (ajoutez le package name de votre app)
   - **API restrictions** : Restrict to "YouTube Data API v3"
5. Copiez la clé API

### Étape 4 : Ajouter la clé dans l'application
1. Ouvrez le fichier `app/src/main/res/values/strings.xml`
2. Remplacez `YOUR_YOUTUBE_API_KEY_HERE` par votre clé API YouTube :
   ```xml
   <string name="youtube_api_key">AIzaSyxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx</string>
   ```

### 💰 Coûts
- YouTube Data API v3 offre **10,000 unités gratuites par jour**
- Chaque recherche de vidéo coûte **100 unités**
- **Estimation** : ~100 recherches par jour gratuites
- Au-delà, c'est $0.10 par 10,000 unités supplémentaires

## ✅ 3. Vérification de la Configuration

### Vérifier que les clés sont bien configurées
1. Compilez et lancez l'application
2. Allez dans la section "AI Coach" > "Tips"
3. Les conseils personnalisés devraient être générés avec ChatGPT
4. Les vidéos YouTube devraient apparaître dans la section "Workout Video Library"

### Dépannage

#### ❌ Erreur : "OpenAI API key not configured"
- Vérifiez que la clé API est bien dans `strings.xml`
- Vérifiez que la clé n'est pas vide
- Vérifiez que la clé commence par `sk-`

#### ❌ Erreur : "YouTube API key not configured"
- Vérifiez que la clé API est bien dans `strings.xml`
- Vérifiez que la clé n'est pas vide
- Vérifiez que l'API YouTube Data v3 est activée dans Google Cloud Console

#### ❌ Erreur : "401 Unauthorized" (OpenAI)
- Vérifiez que votre clé API est valide
- Vérifiez que vous avez des crédits disponibles sur votre compte OpenAI

#### ❌ Erreur : "403 Forbidden" (YouTube)
- Vérifiez que l'API YouTube Data v3 est activée
- Vérifiez que votre clé API n'a pas de restrictions trop strictes
- Vérifiez que vous n'avez pas dépassé le quota quotidien

## 🔒 4. Sécurité

### ⚠️ Important : Ne commitez jamais vos clés API dans Git !

1. Ajoutez `strings.xml` dans `.gitignore` si vous stockez les clés directement dedans
2. **OU** utilisez des variables d'environnement ou un fichier de configuration local
3. **OU** utilisez Android's BuildConfig pour injecter les clés au moment de la compilation

### Recommandation : Utiliser BuildConfig
Pour une meilleure sécurité, vous pouvez utiliser `BuildConfig` :

1. Créez un fichier `local.properties` à la racine du projet (déjà dans `.gitignore`)
2. Ajoutez vos clés :
   ```properties
   OPENAI_API_KEY=sk-xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
   YOUTUBE_API_KEY=AIzaSyxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
   ```

3. Dans `app/build.gradle.kts`, ajoutez :
   ```kotlin
   android {
       defaultConfig {
           val localProperties = java.util.Properties()
           localProperties.load(java.io.FileInputStream(rootProject.file("local.properties")))
           
           buildConfigField("String", "OPENAI_API_KEY", "\"${localProperties.getProperty("OPENAI_API_KEY")}\"")
           buildConfigField("String", "YOUTUBE_API_KEY", "\"${localProperties.getProperty("YOUTUBE_API_KEY")}\"")
       }
   }
   ```

4. Utilisez `BuildConfig.OPENAI_API_KEY` au lieu de `context.getString(R.string.openai_api_key)`

## 📝 5. Fonctionnalités

### Conseils Personnalisés (ChatGPT)
- Génère 3-5 conseils personnalisés basés sur :
  - Les statistiques de la semaine (workouts, calories, minutes, streak)
  - Les données Strava (si connecté)
  - Les sports préférés de l'utilisateur
  - Les activités récentes

### Vidéos YouTube
- Récupère jusqu'à 10 vidéos pertinentes basées sur :
  - Les sports préférés de l'utilisateur
  - La catégorie "Sports" (category ID: 17)
  - Triées par pertinence

## 🚀 6. Prochaines Étapes

1. ✅ Configurez les clés API
2. ✅ Testez la génération de conseils
3. ✅ Testez l'affichage des vidéos YouTube
4. 🔄 (Optionnel) Récupérez les intérêts sportifs depuis le profil utilisateur
5. 🔄 (Optionnel) Récupérez les activités récentes depuis l'API

## 📚 Ressources

- [OpenAI API Documentation](https://platform.openai.com/docs)
- [YouTube Data API v3 Documentation](https://developers.google.com/youtube/v3)
- [Google Cloud Console](https://console.cloud.google.com/)

