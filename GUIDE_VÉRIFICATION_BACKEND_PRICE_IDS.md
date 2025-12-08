# ✅ Guide de Vérification : Configuration Backend Price IDs

## 📋 Variables d'Environnement Configurées

D'après votre configuration, vous avez :
- `STRIPE_PRICE_PREMIUM_NORMAL` = `price_1SZpgJLmVQQUN11ZxHFCKryP`
- `STRIPE_PRICE_PREMIUM_GOLD` = `price_1SZpnuLmVQQUN11ZsRvJigS9`
- `STRIPE_PRICE_PREMIUM_PLATINUM` = `price_1SZppPLmVQQUN11ZCrwKg1gK`

---

## ⚠️ Important : Vérifier les Noms de Variables

Le backend doit utiliser **exactement** ces noms de variables. Vérifiez dans votre code backend :

### Dans `stripe.service.ts` :

```typescript
private getPriceIdForSubscriptionType(type: SubscriptionType): string | null {
  const typeMapping: Record<string, string> = {
    'free': null,
    'premium_normal': process.env.STRIPE_PRICE_PREMIUM_NORMAL || '',  // ✅ Vérifier ce nom
    'premium_gold': process.env.STRIPE_PRICE_PREMIUM_GOLD || '',      // ✅ Vérifier ce nom
    'premium_platinum': process.env.STRIPE_PRICE_PREMIUM_PLATINUM || '', // ✅ Vérifier ce nom
  };

  const priceId = typeMapping[type];
  
  if (!priceId) {
    this.logger.error(`Price ID not configured for type: ${type}`);
    throw new BadRequestException(`Type de subscription invalide: ${type}`);
  }
  
  this.logger.debug(`Using Price ID for ${type}: ${priceId}`);
  return priceId;
}
```

**Les noms doivent correspondre exactement :**
- ✅ `process.env.STRIPE_PRICE_PREMIUM_NORMAL` (pas `STRIPE_PRICE_ID_PREMIUM_NORMAL`)
- ✅ `process.env.STRIPE_PRICE_PREMIUM_GOLD` (pas `STRIPE_PRICE_ID_PREMIUM_GOLD`)
- ✅ `process.env.STRIPE_PRICE_PREMIUM_PLATINUM` (pas `STRIPE_PRICE_ID_PREMIUM_PLATINUM`)

---

## 🔍 Vérification des Price IDs dans Stripe

### Étape 1 : Vérifier que les Price IDs existent

1. **Allez dans Stripe Dashboard** : https://dashboard.stripe.com/prices
2. **Recherchez chaque Price ID** :
   - `price_1SZpgJLmVQQUN11ZxHFCKryP` (Premium Normal)
   - `price_1SZpnuLmVQQUN11ZsRvJigS9` (Premium Gold)
   - `price_1SZppPLmVQQUN11ZCrwKg1gK` (Premium Platinum)

3. **Vérifiez que** :
   - Le Price ID existe
   - Le montant correspond (9€, 19€, 29€)
   - La facturation est "Recurring" et "Monthly"
   - Le Price ID est dans le bon mode (Test ou Live)

---

### Étape 2 : Vérifier le Mode Stripe

**Important :** Assurez-vous que :
- Les Price IDs sont dans le **même mode** que votre `STRIPE_SECRET_KEY`
- Si vous utilisez `sk_live_xxxxx`, les Price IDs doivent être en mode **Live**
- Si vous utilisez `sk_test_xxxxx`, les Price IDs doivent être en mode **Test**

**Comment vérifier :**
- Dans Stripe Dashboard, regardez l'en-tête : "Test mode" ou "Live mode"
- Les Price IDs de test commencent par `price_` mais sont dans le mode test
- Les Price IDs de production sont dans le mode live

---

## 🔧 Correction du Backend (Si Nécessaire)

### Option 1 : Si les Noms de Variables sont Différents

Si votre backend utilise `STRIPE_PRICE_ID_PREMIUM_NORMAL` au lieu de `STRIPE_PRICE_PREMIUM_NORMAL`, vous avez deux options :

**A) Modifier le Backend** (Recommandé) :
```typescript
// Utiliser les noms que vous avez configurés
'premium_normal': process.env.STRIPE_PRICE_PREMIUM_NORMAL || '',
'premium_gold': process.env.STRIPE_PRICE_PREMIUM_GOLD || '',
'premium_platinum': process.env.STRIPE_PRICE_PREMIUM_PLATINUM || '',
```

**B) Modifier les Variables d'Environnement** :
Renommez les variables pour correspondre au code backend :
- `STRIPE_PRICE_PREMIUM_NORMAL` → `STRIPE_PRICE_ID_PREMIUM_NORMAL`
- `STRIPE_PRICE_PREMIUM_GOLD` → `STRIPE_PRICE_ID_PREMIUM_GOLD`
- `STRIPE_PRICE_PREMIUM_PLATINUM` → `STRIPE_PRICE_ID_PREMIUM_PLATINUM`

---

### Option 2 : Ajouter des Logs pour Déboguer

Ajoutez des logs dans le backend pour voir quels Price IDs sont utilisés :

```typescript
private getPriceIdForSubscriptionType(type: SubscriptionType): string | null {
  this.logger.debug(`Getting price ID for type: ${type}`);
  
  const typeMapping: Record<string, string> = {
    'free': null,
    'premium_normal': process.env.STRIPE_PRICE_PREMIUM_NORMAL || '',
    'premium_gold': process.env.STRIPE_PRICE_PREMIUM_GOLD || '',
    'premium_platinum': process.env.STRIPE_PRICE_PREMIUM_PLATINUM || '',
  };

  const priceId = typeMapping[type];
  
  this.logger.debug(`Price ID for ${type}: ${priceId || 'NOT FOUND'}`);
  
  if (!priceId) {
    this.logger.error(`Price ID not configured for type: ${type}`);
    this.logger.error(`Available env vars: STRIPE_PRICE_PREMIUM_NORMAL=${process.env.STRIPE_PRICE_PREMIUM_NORMAL}`);
    throw new BadRequestException(`Type de subscription invalide: ${type}`);
  }
  
  return priceId;
}
```

---

## 🧪 Test des Price IDs

### Test avec l'API Stripe

Vous pouvez tester si un Price ID existe avec cette commande :

```bash
# Remplacez sk_test_xxxxx par votre clé secrète Stripe
curl https://api.stripe.com/v1/prices/price_1SZpgJLmVQQUN11ZxHFCKryP \
  -u sk_test_xxxxx:
```

**Si le Price ID existe**, vous verrez :
```json
{
  "id": "price_1SZpgJLmVQQUN11ZxHFCKryP",
  "object": "price",
  "active": true,
  "currency": "eur",
  "unit_amount": 900,
  ...
}
```

**Si le Price ID n'existe pas**, vous verrez :
```json
{
  "error": {
    "type": "invalid_request_error",
    "message": "No such price: 'price_1SZpgJLmVQQUN11ZxHFCKryP'"
  }
}
```

---

## 📋 Checklist de Vérification

- [ ] Vérifier que les Price IDs existent dans Stripe Dashboard
- [ ] Vérifier que les Price IDs sont dans le bon mode (Test/Live)
- [ ] Vérifier que les noms de variables correspondent au code backend
- [ ] Vérifier que les variables d'environnement sont chargées (redémarrer le backend)
- [ ] Vérifier les logs du backend pour voir quels Price IDs sont utilisés
- [ ] Tester avec l'API Stripe pour confirmer que les Price IDs existent

---

## 🔍 Diagnostic de l'Erreur "No such price"

Si vous obtenez toujours "No such price", vérifiez :

1. **Le Price ID existe-t-il ?**
   - Vérifiez dans Stripe Dashboard
   - Testez avec l'API Stripe

2. **Le Price ID est-il dans le bon mode ?**
   - Test mode vs Live mode
   - Correspond à votre `STRIPE_SECRET_KEY`

3. **Le backend utilise-t-il la bonne variable ?**
   - Vérifiez les logs du backend
   - Vérifiez que `process.env.STRIPE_PRICE_PREMIUM_NORMAL` retourne bien le Price ID

4. **Les variables sont-elles chargées ?**
   - Redémarrez le backend après avoir configuré les variables
   - Vérifiez les logs au démarrage

---

## 🎯 Prochaines Étapes

1. **Vérifier les Price IDs** dans Stripe Dashboard
2. **Vérifier les noms de variables** dans le code backend
3. **Redémarrer le backend** pour charger les variables
4. **Tester à nouveau** l'upgrade premium

---

**Une fois ces vérifications faites, l'intégration devrait fonctionner complètement !** 🚀

