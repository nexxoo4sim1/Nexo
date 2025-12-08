# 🔑 Guide pour obtenir la clé API Google Gemini

## 📍 Liens directs

### Option 1 : Google AI Studio (Recommandé) ✨
**Lien direct :** https://makersuite.google.com/app/apikey

### Option 2 : Google Cloud Console
**Lien direct :** https://console.cloud.google.com/apis/credentials

---

## 📝 Étapes détaillées (Option 1 - Google AI Studio)

### Étape 1 : Accéder à Google AI Studio
1. Ouvrez votre navigateur et allez sur : **https://makersuite.google.com/app/apikey**
2. Connectez-vous avec votre compte Google

### Étape 2 : Créer une nouvelle clé API
1. Cliquez sur le bouton **"Create API Key"** (Créer une clé API)
2. Si vous n'avez pas de projet Google Cloud, un projet sera créé automatiquement
3. Vous pouvez aussi sélectionner un projet existant si vous en avez un

### Étape 3 : Copier la clé API
1. Une fois la clé générée, **copiez-la immédiatement** (vous ne pourrez plus la voir après)
2. Elle ressemble à : `AIzaSyXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXX`

### Étape 4 : Ajouter dans votre backend
Ajoutez la clé dans votre fichier `.env` :
```env
GEMINI_API_KEY=AIzaSyXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXX
```

---

## 📝 Étapes détaillées (Option 2 - Google Cloud Console)

### Étape 1 : Accéder à Google Cloud Console
1. Allez sur : **https://console.cloud.google.com/**
2. Connectez-vous avec votre compte Google

### Étape 2 : Créer ou sélectionner un projet
1. Dans le menu déroulant en haut, cliquez sur le projet
2. Cliquez sur **"New Project"** (Nouveau projet) ou sélectionnez un projet existant
3. Donnez un nom au projet (ex: "nexofitness-ai")

### Étape 3 : Activer l'API Gemini
1. Allez dans **"APIs & Services"** > **"Library"**
2. Recherchez **"Generative Language API"** ou **"Gemini API"**
3. Cliquez sur l'API et cliquez sur **"Enable"** (Activer)

### Étape 4 : Créer les identifiants
1. Allez dans **"APIs & Services"** > **"Credentials"**
2. Cliquez sur **"+ CREATE CREDENTIALS"**
3. Sélectionnez **"API Key"**
4. La clé sera générée automatiquement

### Étape 5 : Copier et sécuriser la clé
1. **Copiez la clé API** immédiatement
2. (Optionnel) Cliquez sur **"Restrict Key"** pour limiter l'utilisation
3. Ajoutez la clé dans votre fichier `.env`

---

## ⚠️ Informations importantes

### Limites gratuites Gemini
- **60 requêtes par minute** (rate limit gratuit)
- Gratuit pour un usage modéré
- Pas besoin de carte de crédit pour commencer

### Sécurité
1. **Ne partagez jamais** votre clé API publiquement
2. Ne commitez **jamais** la clé API dans Git
3. Utilisez toujours un fichier `.env` qui est dans `.gitignore`
4. Sur Railway/Heroku, ajoutez la clé dans les variables d'environnement

### Vérification
Pour tester si votre clé fonctionne, vous pouvez utiliser cette commande curl :
```bash
curl "https://generativelanguage.googleapis.com/v1beta/models/gemini-pro:generateContent?key=VOTRE_CLE_API" \
  -H 'Content-Type: application/json' \
  -d '{"contents":[{"parts":[{"text":"Hello"}]}]}'
```

---

## 🔗 Liens utiles

- **Google AI Studio :** https://makersuite.google.com/app/apikey
- **Google Cloud Console :** https://console.cloud.google.com/
- **Documentation Gemini API :** https://ai.google.dev/docs
- **Documentation NestJS Gemini :** https://ai.google.dev/tutorials/node_quickstart

---

## ✅ Checklist

- [ ] Clé API obtenue depuis Google AI Studio ou Google Cloud Console
- [ ] Clé ajoutée dans le fichier `.env` du backend : `GEMINI_API_KEY=...`
- [ ] Clé ajoutée dans les variables d'environnement Railway/Heroku (si déployé)
- [ ] Backend redémarré après ajout de la clé
- [ ] Test de l'endpoint `/ai-coach/suggestions` effectué

---

**🚀 Une fois la clé configurée, l'application utilisera automatiquement Gemini pour les suggestions AI Coach !**

