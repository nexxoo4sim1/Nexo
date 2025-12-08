# ⚡ Fix rapide : Erreur 404 Gemini Model

## ❌ Erreur

```
Error: models/gemini-pro is not found for API version v1beta
```

## ✅ Solution rapide

Dans votre fichier backend : **`src/ai-coach/ai-coach.service.ts`**

### **Trouvez cette ligne (~ligne 168) :**

```typescript
const model = this.genAI.getGenerativeModel({ model: 'gemini-pro' });
```

### **Remplacez par :**

```typescript
const model = this.genAI.getGenerativeModel({ model: 'gemini-1.5-flash' });
```

---

## 📝 Modèles disponibles

- ✅ **`gemini-1.5-flash`** - Recommandé (rapide et efficace)
- ✅ **`gemini-1.5-pro`** - Plus performant (plus lent)

**Utilisez `gemini-1.5-flash`**, c'est parfait pour votre cas d'usage.

---

## 🔄 Après correction

1. Sauvegardez le fichier
2. Redémarrez le backend
3. Testez à nouveau

L'erreur 404 devrait disparaître et Gemini générera vraiment les conseils ! ✅

