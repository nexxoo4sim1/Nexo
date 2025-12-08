# ⚠️ Status : Correction Backend Nécessaire

## 📊 Situation actuelle

D'après les logs Android, le backend retourne toujours des **conseils par défaut (fallback)** au lieu de conseils générés par Gemini :

```
⚠️ Tip 0 est un conseil par défaut (fallback), pas généré par Gemini: id=default-tip-1
⚠️ Tip 1 est un conseil par défaut (fallback), pas généré par Gemini: id=default-tip-2
⚠️ Tip 2 est un conseil par défaut (fallback), pas généré par Gemini: id=default-tip-3
```

## 🔍 Diagnostic

**Cause probable :** L'erreur Gemini 404 (`models/gemini-pro is not found`) fait que le backend utilise le fallback au lieu de générer de vrais conseils.

**Preuve :** Les IDs retournés commencent par `"default-tip-"` ce qui indique que c'est le code de fallback qui s'exécute.

---

## ✅ Solution

### **1. Corriger le nom du modèle Gemini**

**Fichier : `src/ai-coach/ai-coach.service.ts`**

**Cherchez cette ligne :**
```typescript
const model = this.genAI.getGenerativeModel({ model: 'gemini-pro' });
```

**Remplacez par :**
```typescript
const model = this.genAI.getGenerativeModel({ model: 'gemini-1.5-flash' });
```

### **2. Vérifier la clé API Gemini**

Assurez-vous que la variable d'environnement `GEMINI_API_KEY` est bien configurée dans votre backend.

---

## 🔄 Après correction

1. **Redémarrer le backend**
2. **Tester l'endpoint** `/ai-coach/suggestions`
3. **Vérifier les logs backend** - il ne devrait plus y avoir d'erreur 404
4. **Vérifier les logs Android** - les IDs ne devraient plus commencer par `"default-tip-"`

---

## 📋 Résultat attendu

**Avant (actuel) :**
```json
{
  "personalizedTips": [
    {"id": "default-tip-1", "title": "Maintenez votre série", ...},
    {"id": "default-tip-2", "title": "Augmentez progressivement", ...},
    {"id": "default-tip-3", "title": "Récupération active", ...}
  ]
}
```

**Après (attendu) :**
```json
{
  "personalizedTips": [
    {"id": "tip-streak-motivation", "title": "...", ...}, // ID unique généré par Gemini
    {"id": "tip-progressive-overload", "title": "...", ...},
    {"id": "tip-recovery", "title": "...", ...}
  ]
}
```

---

## 📝 Guides disponibles

- ✅ `QUICK_FIX_GEMINI_MODEL.md` - Guide rapide pour corriger le modèle
- ✅ `FIX_GEMINI_MODEL_NAME.md` - Guide détaillé avec explications

**Action requise :** Suivez le guide `QUICK_FIX_GEMINI_MODEL.md` pour corriger le backend maintenant.

---

## ⚠️ Important

Le frontend est **déjà prêt** à recevoir les vrais conseils Gemini. Le problème est uniquement dans le backend qui :
1. Utilise un modèle obsolète (`gemini-pro`)
2. Tombe en fallback à cause de l'erreur 404
3. Retourne des conseils génériques au lieu de conseils personnalisés

Une fois le modèle corrigé, Gemini générera vraiment des conseils personnalisés basés sur les données Strava de l'utilisateur ! 🚀

