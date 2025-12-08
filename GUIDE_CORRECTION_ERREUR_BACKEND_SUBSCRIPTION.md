# 🔧 Guide de Correction : Erreur Backend "Type de subscription invalide"

## ❌ Problème Identifié

Le backend retourne une erreur 500 :
```
Error: Type de subscription invalide: premium_normal
at StripeService.createOrUpdateSubscription
```

**Cause :** Le backend ne reconnaît pas le type de subscription `premium_normal` envoyé par le frontend.

---

## 🔍 Diagnostic

### Frontend envoie :
```json
{
  "type": "premium_normal",
  "setupIntentId": "seti_1SZhZd56MHhsen2ToQDoIq3z"
}
```

### Backend rejette :
```
Error: Type de subscription invalide: premium_normal
```

**Le problème est dans le StripeService qui ne reconnaît pas ce type.**

---

## ✅ Solutions

### Solution 1 : Vérifier les Types dans StripeService (Recommandé)

Dans votre backend, vérifiez le fichier `stripe.service.ts` qui contient la fonction `getPriceIdForSubscriptionType()`.

**Problème probable :** Cette fonction ne reconnaît pas les types de subscription envoyés par le frontend.

**Correction :**

```typescript
// src/stripe/stripe.service.ts

/**
 * Récupère le Price ID Stripe pour un type de subscription
 */
private getPriceIdForSubscriptionType(type: SubscriptionType): string | null {
  // Vérifier que le type correspond aux valeurs de l'enum
  const typeMapping: Record<string, string> = {
    'free': null, // Pas de Price ID pour le plan gratuit
    'premium_normal': process.env.STRIPE_PRICE_ID_PREMIUM_NORMAL || '',
    'premium_gold': process.env.STRIPE_PRICE_ID_PREMIUM_GOLD || '',
    'premium_platinum': process.env.STRIPE_PRICE_ID_PREMIUM_PLATINUM || '',
  };

  const priceId = typeMapping[type];
  
  if (priceId === null) {
    // Plan gratuit, pas besoin de Price ID
    return null;
  }
  
  if (!priceId) {
    this.logger.error(`Price ID not configured for subscription type: ${type}`);
    throw new BadRequestException(`Type de subscription invalide: ${type}`);
  }
  
  return priceId;
}
```

**OU** si vous utilisez un enum :

```typescript
// Vérifier que l'enum SubscriptionType correspond
export enum SubscriptionType {
  FREE = 'free',
  PREMIUM_NORMAL = 'premium_normal',  // ✅ Vérifier que c'est bien "premium_normal"
  PREMIUM_GOLD = 'premium_gold',
  PREMIUM_PLATINUM = 'premium_platinum'
}
```

---

### Solution 2 : Vérifier le Mapping dans createOrUpdateSubscription

Dans `stripe.service.ts`, vérifiez la fonction `createOrUpdateSubscription()` :

```typescript
async createOrUpdateSubscription(
  userId: string,
  type: SubscriptionType,
  paymentMethodId: string,
  customerEmail?: string,
  customerName?: string,
): Promise<Stripe.Subscription> {
  const priceId = this.getPriceIdForSubscriptionType(type);
  
  // ❌ Le problème est ici si priceId est null ou vide
  if (!priceId) {
    throw new BadRequestException(`Type de subscription invalide: ${type}`);
  }
  
  // ... reste du code
}
```

**Correction :** Gérer le cas où le plan est gratuit (pas de Price ID) :

```typescript
async createOrUpdateSubscription(
  userId: string,
  type: SubscriptionType,
  paymentMethodId: string,
  customerEmail?: string,
  customerName?: string,
): Promise<Stripe.Subscription> {
  // Si c'est le plan gratuit, ne pas créer d'abonnement Stripe
  if (type === SubscriptionType.FREE) {
    throw new BadRequestException('Cannot create Stripe subscription for free plan');
  }
  
  const priceId = this.getPriceIdForSubscriptionType(type);
  
  if (!priceId) {
    this.logger.error(`Price ID not found for type: ${type}`);
    throw new BadRequestException(`Type de subscription invalide: ${type}. Vérifiez la configuration Stripe.`);
  }
  
  // ... reste du code
}
```

---

### Solution 3 : Vérifier les Variables d'Environnement

Assurez-vous que les Price IDs Stripe sont configurés dans vos variables d'environnement :

```env
STRIPE_PRICE_ID_PREMIUM_NORMAL=price_xxxxx
STRIPE_PRICE_ID_PREMIUM_GOLD=price_xxxxx
STRIPE_PRICE_ID_PREMIUM_PLATINUM=price_xxxxx
```

**Pour obtenir les Price IDs :**
1. Allez dans votre Dashboard Stripe : https://dashboard.stripe.com/products
2. Créez ou sélectionnez un produit
3. Créez un prix pour ce produit
4. Copiez le Price ID (commence par `price_`)

---

### Solution 4 : Vérifier le DTO et la Validation

Vérifiez que le DTO accepte bien le type `premium_normal` :

```typescript
// src/subscription/dto/create-subscription.dto.ts

import { IsEnum, IsOptional, IsString } from 'class-validator';
import { SubscriptionType } from '../subscription.schema';

export class CreateSubscriptionDto {
  @IsEnum(SubscriptionType, {
    message: 'Le type de subscription doit être: free, premium_normal, premium_gold, ou premium_platinum'
  })
  type: SubscriptionType;

  @IsOptional()
  @IsString()
  paymentMethodId?: string;

  @IsOptional()
  @IsString()
  setupIntentId?: string;
}
```

**Vérifiez aussi que l'enum correspond :**

```typescript
// src/subscription/subscription.schema.ts

export enum SubscriptionType {
  FREE = 'free',
  PREMIUM_NORMAL = 'premium_normal',  // ✅ Doit correspondre exactement
  PREMIUM_GOLD = 'premium_gold',
  PREMIUM_PLATINUM = 'premium_platinum'
}
```

---

## 🔧 Correction Rapide (Si vous n'avez pas encore configuré Stripe)

Si vous voulez tester sans configurer Stripe immédiatement, vous pouvez temporairement retourner un Price ID de test ou gérer le cas différemment :

```typescript
private getPriceIdForSubscriptionType(type: SubscriptionType): string | null {
  // Pour le développement/test, utilisez des Price IDs de test Stripe
  const testPriceIds = {
    'premium_normal': 'price_test_premium_normal',  // Remplacez par un vrai Price ID
    'premium_gold': 'price_test_premium_gold',
    'premium_platinum': 'price_test_premium_platinum',
  };
  
  return testPriceIds[type] || null;
}
```

**OU** créer une gestion temporaire dans le service :

```typescript
async createOrUpdateSubscription(...) {
  // Vérifier que le type est valide
  const validTypes = ['premium_normal', 'premium_gold', 'premium_platinum'];
  if (!validTypes.includes(type)) {
    throw new BadRequestException(`Type de subscription invalide: ${type}. Types valides: ${validTypes.join(', ')}`);
  }
  
  // Récupérer le Price ID
  const priceId = this.getPriceIdForSubscriptionType(type);
  
  if (!priceId) {
    // Log l'erreur pour le débogage
    this.logger.error(`Price ID manquant pour le type: ${type}. Vérifiez les variables d'environnement.`);
    throw new BadRequestException(`Configuration Stripe incomplète pour le type: ${type}`);
  }
  
  // ... reste du code
}
```

---

## 📋 Checklist de Vérification

- [ ] Vérifier que l'enum `SubscriptionType` contient `PREMIUM_NORMAL = 'premium_normal'`
- [ ] Vérifier que `getPriceIdForSubscriptionType()` retourne un Price ID valide pour `premium_normal`
- [ ] Vérifier que les variables d'environnement contiennent les Price IDs Stripe
- [ ] Vérifier que le DTO accepte le type `premium_normal`
- [ ] Vérifier les logs du backend pour voir exactement où l'erreur se produit
- [ ] Tester avec un autre type (ex: `premium_gold`) pour voir si le problème est général

---

## 🔍 Debug Backend

Pour mieux comprendre l'erreur, ajoutez des logs dans votre backend :

```typescript
// Dans stripe.service.ts
private getPriceIdForSubscriptionType(type: SubscriptionType): string | null {
  this.logger.debug(`Getting price ID for type: ${type}`);
  
  const priceId = // ... votre logique
  
  if (!priceId) {
    this.logger.error(`Price ID not found for type: ${type}`);
    this.logger.error(`Available types: ${Object.keys(SubscriptionType)}`);
  }
  
  return priceId;
}
```

---

## 🎯 Solution Immédiate

**Le problème le plus probable :** Le backend n'a pas de Price ID configuré pour `premium_normal` dans les variables d'environnement.

**Actions à faire :**
1. Vérifier les logs du backend pour voir l'erreur exacte
2. Vérifier que les Price IDs Stripe sont configurés
3. Vérifier que `getPriceIdForSubscriptionType()` gère bien `premium_normal`

---

Une fois corrigé, le flux devrait fonctionner correctement ! 🎉

