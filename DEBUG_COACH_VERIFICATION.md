# 🔍 Guide de Débogage - Vérification Coach

Ce guide vous aide à déboguer le problème de persistance de la vérification coach après déconnexion/reconnexion.

---

## 📋 Checklist de Vérification

### 1. Vérifier les Logs Android

Après avoir lancé l'application et vous être connecté, cherchez ces logs dans Logcat :

```
🚀 LaunchedEffect started - Checking coach verification...
📋 Session check: userId=..., token=...
🔍 Checking coach verification status from MongoDB...
✅ Profile response received: isCoachVerified=..., hasCoachVerificationData=...
```

**Si vous ne voyez PAS ces logs :**
- Le `LaunchedEffect` ne s'exécute pas
- Vérifiez que vous êtes bien connecté (`userId` et `token` ne sont pas null)
- Vérifiez que `overlay` est null (pas d'overlay déjà affiché)

**Si vous voyez ces logs mais `isCoachVerified=false` ou `hasCoachVerificationData=false` :**
- Le backend ne retourne pas les données de vérification dans `GET /users/profile`
- Voir section "Vérifier le Backend" ci-dessous

---

### 2. Vérifier le Backend

#### Test avec Postman/Thunder Client

**Endpoint :** `GET https://apinest-production.up.railway.app/users/profile`

**Headers :**
```
Authorization: Bearer <VOTRE_TOKEN_JWT>
```

**Réponse attendue :**
```json
{
  "_id": "...",
  "email": "...",
  "name": "...",
  "isCoachVerified": true,  // ← DOIT être présent
  "coachVerificationData": {  // ← DOIT être présent si isCoachVerified = true
    "coachName": "John Smith",
    "confidenceScore": 0.85,
    "verificationReasons": [
      "Type d'utilisateur: Coach/Trainer",
      "Spécialisation fournie: Running, Fitness",
      "Certifications fournies"
    ]
  },
  // ... autres champs
}
```

**Si `isCoachVerified` ou `coachVerificationData` sont absents :**

Le backend doit être modifié pour inclure ces champs dans la réponse de `GET /users/profile`.

Voir `BACKEND_COACH_VERIFICATION_MONGODB.md` pour l'implémentation.

---

### 3. Vérifier le Store Local

#### Vérifier si les données sont sauvegardées localement

Dans les logs Android, cherchez :
```
💾 Coach verification data saved to local store
```

**Si vous voyez ce log :**
- Les données sont sauvegardées dans `SharedPreferences`
- Vérifiez que le store local contient bien les données après redémarrage

**Pour vérifier manuellement le store local :**

1. Utilisez Android Studio Device File Explorer
2. Naviguez vers `/data/data/com.example.damandroid/shared_prefs/`
3. Ouvrez `coach_verification_prefs.xml`
4. Vérifiez que les clés suivantes existent :
   - `is_coach_verified` = `true`
   - `coach_name` = `"..."` 
   - `confidence_score` = `0.85`
   - `verification_reasons` = `["...", "..."]`

---

### 4. Scénario de Test Complet

#### Test 1 : Vérification initiale

1. Connectez-vous à l'application
2. Allez dans "Apply Verification"
3. Remplissez le formulaire et soumettez
4. Si la vérification réussit, la page "Coach Verified" doit s'afficher
5. Vérifiez les logs : `💾 Coach verification data saved to local store`

#### Test 2 : Persistance après redémarrage

1. Fermez complètement l'application (swipe away)
2. Rouvrez l'application
3. Connectez-vous avec le même compte
4. Vérifiez les logs :
   - `🔍 Checking coach verification status from MongoDB...`
   - `✅ Profile response received: isCoachVerified=true, hasCoachVerificationData=true`
   - `✅ Coach verified in MongoDB: name=..., score=..., reasons=...`
   - `🎉 Coach Verified screen displayed`

**Si la page "Coach Verified" ne s'affiche pas :**
- Vérifiez les logs pour voir où le processus échoue
- Vérifiez que le backend retourne bien les données

#### Test 3 : Persistance après déconnexion/reconnexion

1. Déconnectez-vous de l'application
2. Reconnectez-vous avec le même compte
3. La page "Coach Verified" doit s'afficher automatiquement
4. Vérifiez les logs comme dans Test 2

---

### 5. Problèmes Courants et Solutions

#### Problème : Les logs ne s'affichent pas

**Solution :**
- Vérifiez que le filtre Logcat est correct (pas de filtre par tag)
- Vérifiez que vous êtes bien connecté (`userId` et `token` ne sont pas null)
- Vérifiez que `overlay` est null au démarrage

#### Problème : `isCoachVerified=false` dans les logs

**Solution :**
- Le backend ne retourne pas les données de vérification
- Vérifiez que l'endpoint `PATCH /users/:id/coach-verification` a bien été appelé après la vérification
- Vérifiez que le backend inclut `isCoachVerified` et `coachVerificationData` dans `GET /users/profile`

#### Problème : Les données sont dans MongoDB mais pas dans le store local

**Solution :**
- Vérifiez les logs : `💾 Coach verification data saved to local store`
- Si ce log n'apparaît pas, il y a un problème avec la sauvegarde
- Vérifiez les permissions de l'application (accès au stockage)

#### Problème : Les données sont dans le store local mais la page ne s'affiche pas

**Solution :**
- Vérifiez que `overlay` est bien mis à jour : `overlay = OverlayScreen.CoachVerified(...)`
- Vérifiez que `MainHomeScreen` affiche bien l'overlay
- Vérifiez les logs : `🎉 Coach Verified screen displayed`

---

### 6. Logs à Surveiller

#### Logs de succès ✅

```
🚀 LaunchedEffect started - Checking coach verification...
📋 Session check: userId=..., token=present, overlay=null
🔍 Checking coach verification status from MongoDB...
✅ Profile response received: isCoachVerified=true, hasCoachVerificationData=true
✅ Coach verified in MongoDB: name=John Smith, score=0.85, reasons=3
💾 Coach verification data saved to local store
🎉 Coach Verified screen displayed
🏁 LaunchedEffect finished
```

#### Logs d'erreur ❌

```
🚀 LaunchedEffect started - Checking coach verification...
📋 Session check: userId=null, token=null, overlay=null
⚠️ Cannot check verification: userId=null, token=null, overlay=null
```

ou

```
🔍 Checking coach verification status from MongoDB...
❌ Profile response failed: code=401, message=Unauthorized
```

ou

```
✅ Profile response received: isCoachVerified=false, hasCoachVerificationData=false
⚠️ Not verified in MongoDB, checking local store...
❌ No verification data found (neither MongoDB nor local store)
```

---

### 7. Commandes Utiles

#### Vérifier les SharedPreferences via ADB

```bash
adb shell run-as com.example.damandroid cat /data/data/com.example.damandroid/shared_prefs/coach_verification_prefs.xml
```

#### Filtrer les logs Android

```bash
adb logcat | grep -E "MainActivity|Coach|Verification"
```

---

## 🎯 Résumé

Le problème principal est probablement que **le backend ne retourne pas `isCoachVerified` et `coachVerificationData` dans `GET /users/profile`**.

**Action requise :**
1. Vérifier que le backend inclut ces champs dans la réponse
2. Tester avec Postman/Thunder Client
3. Vérifier les logs Android pour confirmer que les données sont reçues
4. Vérifier que les données sont sauvegardées dans le store local

Une fois ces étapes complétées, la persistance devrait fonctionner correctement après déconnexion/reconnexion.

