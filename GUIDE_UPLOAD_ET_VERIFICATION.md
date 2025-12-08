# 📤 Guide : Upload de Documents et Vérification AI

Ce guide explique comment fonctionne l'upload de documents et la vérification AI dans l'application.

---

## 🎯 Fonctionnalités Implémentées

### 1. Upload de Documents

Quand l'utilisateur clique sur la zone "Upload Verification Documents" :

1. **Sélection de fichier** : Un file picker s'ouvre pour sélectionner une image (JPG, PNG) ou un PDF
2. **Upload automatique** : Le fichier est uploadé vers le backend via `POST /files/upload`
3. **Récupération de l'URL** : L'URL du fichier uploadé est récupérée
4. **Affichage** : L'URL est ajoutée à la liste des documents et affichée dans une chip

### 2. Vérification AI au Submit

Quand l'utilisateur clique sur "Submit Application" :

1. **Vérification AI** : Les données sont envoyées à ChatGPT pour analyse
2. **Analyse** : ChatGPT analyse :
   - Le type d'utilisateur
   - La description (about)
   - La spécialisation
   - Les certifications
   - L'expérience
   - Les documents uploadés
3. **Score de confiance** : Un score entre 0.0 et 1.0 est calculé
4. **Décision** :
   - Si score ≥ 0.5 → Coach vérifié ✅
   - Si score < 0.5 → Pas un coach ❌
5. **Soumission** : Si vérifié, la demande est soumise

---

## 📁 Fichiers Créés/Modifiés

### Fichiers Créés

1. **`FileUploadApiService.kt`** - Service API pour uploader des fichiers
2. **`UploadVerificationDocument.kt`** - Use case pour uploader un document
3. **`DocumentUploadSection.kt`** - Composable pour la section d'upload

### Fichiers Modifiés

1. **`ApplyVerificationViewModel.kt`** - Ajout de la vérification AI
2. **`ApplyVerificationScreen.kt`** - Utilisation de `DocumentUploadSection`
3. **`RetrofitClient.kt`** - Ajout de `fileUploadApiService`
4. **`MainActivity.kt`** - Création de l'instance `VerifyCoachWithAI`

---

## 🔧 Backend Requis

### Endpoint 1 : Upload de Fichier

```
POST /files/upload
```

**Headers :**
- `Authorization: Bearer <token>`
- `Content-Type: multipart/form-data`

**Body :**
- `file`: Fichier (image ou PDF)

**Réponse :**
```json
{
  "url": "https://example.com/files/document.pdf",
  "fileName": "document.pdf",
  "fileType": "application/pdf",
  "fileSize": 123456
}
```

### Endpoint 2 : Vérification AI

```
POST /coach-verification/verify-with-ai
```

**Headers :**
- `Authorization: Bearer <token>`
- `Content-Type: application/json`

**Body :**
```json
{
  "userType": "Coach / Trainer",
  "fullName": "John Doe",
  "email": "john@example.com",
  "about": "Certified personal trainer...",
  "specialization": "Running, Fitness",
  "yearsOfExperience": "5",
  "certifications": "NASM CPT",
  "location": "Paris, France",
  "documents": ["https://example.com/files/cert.pdf"],
  "note": "Optional note"
}
```

**Réponse :**
```json
{
  "isCoach": true,
  "confidenceScore": 0.85,
  "verificationReasons": [
    "Type d'utilisateur: Coach/Trainer",
    "Spécialisation fournie: Running, Fitness",
    "Certifications fournies",
    "1 document(s) de vérification fourni(s)"
  ],
  "aiAnalysis": "Analyse détaillée...",
  "documentAnalysis": {
    "documentsVerified": 1,
    "totalDocuments": 1,
    "documentTypes": ["certification"],
    "isValid": true
  }
}
```

---

## 🎨 Utilisation dans l'UI

### DocumentUploadSection

Le composable `DocumentUploadSection` gère :
- ✅ L'affichage de la zone d'upload
- ✅ L'ouverture du file picker
- ✅ L'upload du fichier
- ✅ L'affichage des documents uploadés
- ✅ La suppression d'un document

### Flow Complet

```
1. Utilisateur clique sur "Upload"
   ↓
2. File picker s'ouvre
   ↓
3. Utilisateur sélectionne image/PDF
   ↓
4. Fichier uploadé automatiquement
   ↓
5. URL récupérée et ajoutée à la liste
   ↓
6. Document affiché dans une chip
   ↓
7. Utilisateur clique sur "Submit Application"
   ↓
8. Vérification AI avec ChatGPT
   ↓
9. Si vérifié → Soumission de la demande
   ↓
10. Affichage du résultat (succès ou erreur)
```

---

## ✅ Checklist Backend

- [ ] Créer l'endpoint `POST /files/upload` pour uploader les fichiers
- [ ] Stocker les fichiers (AWS S3, Cloudinary, ou système de fichiers)
- [ ] Retourner l'URL du fichier uploadé
- [ ] Créer l'endpoint `POST /coach-verification/verify-with-ai`
- [ ] Intégrer ChatGPT (OpenAI) pour l'analyse
- [ ] Analyser les documents uploadés
- [ ] Retourner le résultat avec score et raisons

---

## 🚀 Résumé

L'application permet maintenant :
1. ✅ **Upload de documents** (images/PDFs) avec file picker
2. ✅ **Vérification AI** automatique au submit
3. ✅ **Score de confiance** calculé par ChatGPT
4. ✅ **Décision automatique** si c'est un coach ou non

Une fois les endpoints backend implémentés, tout fonctionnera automatiquement ! 🎉

