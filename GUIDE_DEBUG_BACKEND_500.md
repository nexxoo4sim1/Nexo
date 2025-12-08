# 🔍 Guide de Débogage : Erreur 500 Backend

## ✅ Frontend Fonctionne Parfaitement

D'après les logs, le frontend fonctionne à 100% :
- ✅ PaymentSheet s'affiche
- ✅ Paiement validé avec succès
- ✅ setupIntentId récupéré : `seti_1SZqX156MHhsen2TSR9Q3GL4`
- ✅ Requête envoyée : `{"setupIntentId":"seti_1SZqX156MHhsen2TSR9Q3GL4","type":"premium_gold"}`

**Le problème est uniquement côté backend !**

---

## ❌ Erreur Backend

Le backend retourne une erreur 500 générique :
```json
{"statusCode":500,"message":"Internal server error"}
```

Cette erreur masque le vrai problème. Il faut voir les **logs du backend** pour identifier l'erreur exacte.

---

## 🔍 Comment Voir les Logs Backend

### Si vous utilisez Railway

1. Allez dans votre projet Railway : https://railway.app/
2. Sélectionnez votre service backend
3. Cliquez sur l'onglet **"Logs"**
4. Cherchez les erreurs récentes (autour de 10:10:43 GMT)

**Cherchez des lignes avec :**
- `ERROR`
- `Error creating subscription`
- `Type de subscription invalide`
- `No such price`
- `StripeService`

### Si vous utilisez Heroku

```bash
heroku logs --tail --app votre-app-name
```

Ou via le dashboard :
1. Allez dans votre app Heroku
2. Cliquez sur **"More"** → **"View logs"**

### Si vous utilisez un serveur local

Les logs devraient s'afficher dans votre terminal où le serveur est lancé.

---

## 🔧 Améliorer les Logs Backend

Pour mieux déboguer, ajoutez ces logs dans votre backend :

### Dans `subscription.controller.ts` :

```typescript
@Post()
@UseGuards(JwtAuthGuard)
async createSubscription(
  @Request() req,
  @Body() createSubscriptionDto: CreateSubscriptionDto,
) {
  const userId = req.user.sub;
  const { type, paymentMethodId, setupIntentId } = createSubscriptionDto;

  this.logger.log(`🔔 Creating subscription for user ${userId}`);
  this.logger.log(`📋 Type: ${type}`);
  this.logger.log(`💳 PaymentMethodId: ${paymentMethodId || 'null'}`);
  this.logger.log(`🔑 SetupIntentId: ${setupIntentId || 'null'}`);

  try {
    const subscription = await this.subscriptionService.createOrUpdateSubscription(
      userId,
      type,
      paymentMethodId,
      setupIntentId,
    );

    this.logger.log(`✅ Subscription created successfully: ${subscription.id}`);
    return subscription;
  } catch (error) {
    this.logger.error(`❌ Error creating subscription: ${error.message}`, error.stack);
    throw error; // Laisser passer l'erreur pour voir le message exact
  }
}
```

### Dans `stripe.service.ts` :

```typescript
async createOrUpdateSubscription(...) {
  this.logger.log(`🔍 Creating Stripe subscription for type: ${type}`);
  
  const priceId = this.getPriceIdForSubscriptionType(type);
  this.logger.log(`💰 Using Price ID: ${priceId}`);
  
  if (!priceId) {
    this.logger.error(`❌ Price ID not found for type: ${type}`);
    throw new BadRequestException(`Type de subscription invalide: ${type}`);
  }

  try {
    // ... création de la subscription Stripe
    this.logger.log(`✅ Stripe subscription created: ${subscription.id}`);
    return subscription;
  } catch (error) {
    this.logger.error(`❌ Stripe error: ${error.message}`, error.stack);
    throw error;
  }
}

private getPriceIdForSubscriptionType(type: SubscriptionType): string | null {
  this.logger.debug(`🔍 Getting price ID for type: ${type}`);
  
  const typeMapping: Record<string, string> = {
    'free': null,
    'premium_normal': process.env.STRIPE_PRICE_PREMIUM_NORMAL || '',
    'premium_gold': process.env.STRIPE_PRICE_PREMIUM_GOLD || '',
    'premium_platinum': process.env.STRIPE_PRICE_PREMIUM_PLATINUM || '',
  };

  const priceId = typeMapping[type];
  
  this.logger.debug(`📋 Price ID for ${type}: ${priceId || 'NOT FOUND'}`);
  this.logger.debug(`🔑 Env vars loaded: NORMAL=${!!process.env.STRIPE_PRICE_PREMIUM_NORMAL}, GOLD=${!!process.env.STRIPE_PRICE_PREMIUM_GOLD}, PLATINUM=${!!process.env.STRIPE_PRICE_PREMIUM_PLATINUM}`);
  
  return priceId;
}
```

---

## 🧪 Tester avec setupIntentId

Le backend doit récupérer le `paymentMethodId` depuis le `setupIntentId`. Vérifiez que votre backend fait cela :

### Dans `subscription.service.ts` :

```typescript
async createOrUpdateSubscription(
  userId: string,
  type: SubscriptionType,
  paymentMethodId?: string,
  setupIntentId?: string,
): Promise<SubscriptionDocument> {
  let finalPaymentMethodId = paymentMethodId;

  // Si setupIntentId est fourni, récupérer le paymentMethodId depuis Stripe
  if (setupIntentId && !paymentMethodId) {
    this.logger.log(`🔍 Retrieving payment method from setup intent: ${setupIntentId}`);
    
    try {
      const setupIntent = await this.stripeService.stripe.setupIntents.retrieve(setupIntentId);
      finalPaymentMethodId = setupIntent.payment_method as string;
      
      if (!finalPaymentMethodId) {
        throw new BadRequestException('Payment method not found in setup intent');
      }
      
      this.logger.log(`✅ Payment method retrieved: ${finalPaymentMethodId.substring(0, 10)}...`);
    } catch (error) {
      this.logger.error(`❌ Error retrieving setup intent: ${error.message}`);
      throw new BadRequestException(`Erreur lors de la récupération de la méthode de paiement: ${error.message}`);
    }
  }

  if (!finalPaymentMethodId && type !== SubscriptionType.FREE) {
    throw new BadRequestException('Payment method ID or SetupIntent ID is required for paid subscriptions');
  }

  // Créer la subscription Stripe avec le paymentMethodId
  const stripeSubscription = await this.stripeService.createOrUpdateSubscription(
    userId,
    type,
    finalPaymentMethodId,
    // ... autres paramètres
  );

  // ... reste du code
}
```

---

## 📋 Checklist de Débogage

- [ ] Voir les logs du backend pour identifier l'erreur exacte
- [ ] Vérifier que le backend récupère le paymentMethodId depuis setupIntentId
- [ ] Vérifier que les Price IDs sont bien chargés depuis les variables d'environnement
- [ ] Vérifier que le type `premium_gold` est reconnu
- [ ] Vérifier que le Price ID pour `premium_gold` existe dans Stripe

---

## 🔍 Erreurs Possibles

D'après les logs précédents, voici les erreurs possibles :

1. **"Type de subscription invalide: premium_gold"**
   - Le type n'est pas reconnu dans `getPriceIdForSubscriptionType()`

2. **"No such price: price_..."**
   - Le Price ID n'existe pas dans Stripe
   - Ou le Price ID est dans un autre mode (Test vs Live)

3. **"Payment method ID or SetupIntent ID is required"**
   - Le backend ne récupère pas le paymentMethodId depuis setupIntentId

4. **Erreur Stripe lors de la création de l'abonnement**
   - Problème avec la clé secrète Stripe
   - Problème avec le customer Stripe

---

## 🎯 Actions Immédiates

1. **Voir les logs du backend** pour identifier l'erreur exacte
2. **Vérifier que le backend récupère le paymentMethodId** depuis setupIntentId
3. **Vérifier que les variables d'environnement** sont chargées
4. **Ajouter les logs** suggérés ci-dessus pour mieux déboguer

---

## 📚 Documentation

- **`GUIDE_CORRECTION_ERREUR_BACKEND_SUBSCRIPTION.md`** : Guide de correction backend
- **`GUIDE_VÉRIFICATION_BACKEND_PRICE_IDS.md`** : Guide de vérification

---

**Le frontend fonctionne parfaitement ! Il faut maintenant identifier l'erreur exacte dans les logs du backend.** 🔍

