# 🔧 Guide : Configuration des Price IDs Stripe

## ❌ Erreur Actuelle

```
No such price: 'price_1SZpgJLmVQQUN11ZxHFCKryP'
```

**Cause :** Le Price ID configuré dans le backend n'existe pas dans votre compte Stripe.

---

## ✅ Solution : Créer et Configurer les Price IDs Stripe

### Étape 1 : Créer les Produits et Prices dans Stripe

1. **Allez dans votre Dashboard Stripe** : https://dashboard.stripe.com/products

2. **Créez un produit pour chaque plan premium :**

   **a) Premium Normal (9€/mois)**
   - Cliquez sur **"+ Add product"**
   - **Nom** : `Premium Normal`
   - **Description** : `5 activités par mois`
   - Cliquez sur **"Add pricing"**
   - **Prix** : `9.00 EUR`
   - **Facturation** : `Recurring` → `Monthly`
   - **Créer le prix**
   - **Copiez le Price ID** (commence par `price_`)

   **b) Premium Gold (19€/mois)**
   - Même processus
   - **Nom** : `Premium Gold`
   - **Prix** : `19.00 EUR`
   - **Facturation** : `Recurring` → `Monthly`
   - **Copiez le Price ID**

   **c) Premium Platinum (29€/mois)**
   - Même processus
   - **Nom** : `Premium Platinum`
   - **Prix** : `29.00 EUR`
   - **Facturation** : `Recurring` → `Monthly`
   - **Copiez le Price ID**

---

### Étape 2 : Configurer les Variables d'Environnement

Dans votre backend (Railway, Heroku, ou autre), ajoutez ces variables d'environnement :

```env
STRIPE_PRICE_ID_PREMIUM_NORMAL=price_xxxxx
STRIPE_PRICE_ID_PREMIUM_GOLD=price_xxxxx
STRIPE_PRICE_ID_PREMIUM_PLATINUM=price_xxxxx
```

**Remplacez `price_xxxxx`** par les vrais Price IDs que vous avez copiés depuis Stripe.

---

### Étape 3 : Vérifier le Code Backend

Dans `stripe.service.ts`, vérifiez que la fonction utilise bien ces variables :

```typescript
private getPriceIdForSubscriptionType(type: SubscriptionType): string | null {
  const typeMapping: Record<string, string> = {
    'free': null,
    'premium_normal': process.env.STRIPE_PRICE_ID_PREMIUM_NORMAL || '',
    'premium_gold': process.env.STRIPE_PRICE_ID_PREMIUM_GOLD || '',
    'premium_platinum': process.env.STRIPE_PRICE_ID_PREMIUM_PLATINUM || '',
  };

  const priceId = typeMapping[type];
  
  if (!priceId) {
    this.logger.error(`Price ID not configured for type: ${type}`);
    throw new BadRequestException(`Type de subscription invalide: ${type}. Vérifiez la configuration Stripe.`);
  }
  
  // Vérifier que le Price ID existe dans Stripe (optionnel, pour le debug)
  this.logger.debug(`Using Price ID for ${type}: ${priceId}`);
  
  return priceId;
}
```

---

### Étape 4 : Redémarrer le Backend

Après avoir configuré les variables d'environnement :
1. **Redémarrez votre backend** (Railway, Heroku, etc.)
2. **Vérifiez les logs** pour confirmer que les Price IDs sont chargés

---

## 🔍 Vérification

### Test Rapide dans Stripe Dashboard

1. Allez dans **Products** → Sélectionnez un produit
2. Vérifiez que le **Price ID** correspond à celui dans vos variables d'environnement
3. Si le Price ID est différent, mettez à jour les variables d'environnement

### Test avec l'API Stripe

Vous pouvez vérifier qu'un Price ID existe avec cette commande (nécessite votre clé secrète Stripe) :

```bash
curl https://api.stripe.com/v1/prices/price_xxxxx \
  -u sk_test_xxxxx:
```

Si le Price ID existe, vous verrez les détails du prix. Sinon, vous obtiendrez une erreur 404.

---

## ⚠️ Notes Importantes

1. **Mode Test vs Production** :
   - Les Price IDs de **test** commencent par `price_` et fonctionnent avec les clés de test
   - Les Price IDs de **production** commencent aussi par `price_` mais fonctionnent avec les clés de production
   - Assurez-vous d'utiliser les Price IDs correspondant à votre environnement

2. **Format du Price ID** :
   - Format : `price_xxxxxxxxxxxxx`
   - Exemple : `price_1SZpgJLmVQQUN11ZxHFCKryP`
   - Si vous obtenez "No such price", le Price ID n'existe pas dans votre compte Stripe

3. **Créer les Prices** :
   - Vous devez créer les Prices dans le même compte Stripe que celui utilisé par votre backend
   - Vérifiez que vous êtes connecté au bon compte Stripe (test ou production)

---

## 🎯 Checklist de Configuration

- [ ] Créer le produit "Premium Normal" dans Stripe
- [ ] Créer le prix 9€/mois et copier le Price ID
- [ ] Créer le produit "Premium Gold" dans Stripe
- [ ] Créer le prix 19€/mois et copier le Price ID
- [ ] Créer le produit "Premium Platinum" dans Stripe
- [ ] Créer le prix 29€/mois et copier le Price ID
- [ ] Ajouter les variables d'environnement dans le backend
- [ ] Redémarrer le backend
- [ ] Tester l'upgrade premium

---

## 📝 Exemple de Configuration Complète

### Variables d'Environnement (Backend)

```env
# Stripe Configuration
STRIPE_SECRET_KEY=sk_live_xxxxx
STRIPE_PUBLISHABLE_KEY=pk_live_xxxxx

# Price IDs pour les abonnements
STRIPE_PRICE_ID_PREMIUM_NORMAL=price_1SZpgJLmVQQUN11ZxHFCKryP
STRIPE_PRICE_ID_PREMIUM_GOLD=price_1SZpgJLmVQQUN11ZxHFCKryQ
STRIPE_PRICE_ID_PREMIUM_PLATINUM=price_1SZpgJLmVQQUN11ZxHFCKryR
```

**Important :** Remplacez ces Price IDs par les vrais Price IDs créés dans votre compte Stripe.

---

## 🚀 Après Configuration

Une fois les Price IDs correctement configurés :
1. ✅ Le backend reconnaîtra le type `premium_normal`
2. ✅ Le Price ID sera trouvé dans Stripe
3. ✅ L'abonnement sera créé avec succès
4. ✅ L'utilisateur verra le message de succès

---

## 🔗 Ressources

- **Stripe Dashboard** : https://dashboard.stripe.com/products
- **Documentation Stripe Prices** : https://stripe.com/docs/api/prices
- **Guide Backend** : `GUIDE_CORRECTION_ERREUR_BACKEND_SUBSCRIPTION.md`

---

**Une fois les Price IDs correctement configurés, l'intégration complète fonctionnera !** 🎉

