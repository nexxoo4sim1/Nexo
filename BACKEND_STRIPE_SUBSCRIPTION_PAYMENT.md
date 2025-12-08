# 💳 Guide Backend : Intégration Stripe pour Paiement d'Abonnement Premium

## 📋 Vue d'ensemble

Ce guide explique comment créer l'endpoint backend pour initialiser le paiement Stripe lors de l'upgrade vers un plan premium.

---

## 🎯 Endpoint à Créer

### POST `/subscriptions/initialize-payment`

Cet endpoint crée un **SetupIntent** Stripe pour collecter la méthode de paiement de l'utilisateur.

**Pourquoi SetupIntent ?**
- SetupIntent est idéal pour les abonnements récurrents
- Il permet de collecter et sauvegarder la méthode de paiement
- Pas de paiement immédiat (le paiement sera fait lors de la création de l'abonnement Stripe)

---

## 📦 1. Ajouter l'Endpoint dans le Controller

```typescript
// src/subscription/subscription.controller.ts

import { Controller, Post, Body, UseGuards, Request } from '@nestjs/common';
import { JwtAuthGuard } from '../auth/jwt-auth.guard';

@Controller('subscriptions')
export class SubscriptionController {
  constructor(
    private readonly subscriptionService: SubscriptionService,
    private readonly stripeService: StripeService,
  ) {}

  /**
   * POST /subscriptions/initialize-payment
   * Crée un SetupIntent Stripe pour collecter la méthode de paiement
   */
  @Post('initialize-payment')
  @UseGuards(JwtAuthGuard)
  async initializePayment(
    @Request() req,
    @Body() body: { planType: string },
  ) {
    const userId = req.user.sub;
    const { planType } = body;

    // Vérifier que l'utilisateur est un coach vérifié
    const user = await this.usersService.findById(userId);
    if (!user || !user.isCoachVerified) {
      throw new BadRequestException('Only verified coaches can subscribe to premium plans');
    }

    // Récupérer ou créer le client Stripe
    const customer = await this.stripeService.getOrCreateCustomer(
      userId,
      user.email,
      user.name || user.email,
    );

    // Créer un SetupIntent pour collecter la méthode de paiement
    const setupIntent = await this.stripeService.stripe.setupIntents.create({
      customer: customer.id,
      payment_method_types: ['card'],
      usage: 'off_session', // Pour les paiements récurrents
      metadata: {
        userId,
        planType,
      },
    });

    return {
      clientSecret: setupIntent.client_secret,
      setupIntentId: setupIntent.id,
    };
  }

  // ... autres endpoints existants
}
```

---

## 📦 2. Ajouter la Fonction dans StripeService

```typescript
// src/stripe/stripe.service.ts

/**
 * Crée un SetupIntent pour collecter une méthode de paiement
 */
async createSetupIntent(
  userId: string,
  customerEmail: string,
  customerName: string,
  planType: string,
): Promise<Stripe.SetupIntent> {
  // Récupérer ou créer le client Stripe
  const customer = await this.getOrCreateCustomer(
    userId,
    customerEmail,
    customerName,
  );

  // Créer le SetupIntent
  const setupIntent = await this.stripe.setupIntents.create({
    customer: customer.id,
    payment_method_types: ['card'],
    usage: 'off_session',
    metadata: {
      userId,
      planType,
    },
  });

  this.logger.log(`SetupIntent created for user ${userId}: ${setupIntent.id}`);
  return setupIntent;
}
```

---

## 📦 3. DTO pour la Requête

```typescript
// src/subscription/dto/initialize-payment.dto.ts

import { IsString, IsNotEmpty } from 'class-validator';

export class InitializePaymentDto {
  @IsString()
  @IsNotEmpty()
  planType: string; // "premium_normal", "premium_gold", "premium_platinum"
}
```

---

## 📦 4. DTO pour la Réponse

```typescript
// src/subscription/dto/initialize-payment-response.dto.ts

export class InitializePaymentResponseDto {
  clientSecret: string; // Client secret du SetupIntent
  setupIntentId: string; // ID du SetupIntent
}
```

---

## 🔄 5. Flux Complet

### Frontend → Backend :

**1. Initialiser le paiement :**
```
POST /subscriptions/initialize-payment
Body: { "planType": "premium_gold" }
Response: { "clientSecret": "...", "setupIntentId": "..." }
```

**2. Utiliser PaymentSheet avec le clientSecret**

**3. Après succès, récupérer le paymentMethodId depuis le SetupIntent**

**4. Créer l'abonnement :**
```
POST /subscriptions
Body: { 
  "type": "premium_gold", 
  "paymentMethodId": "pm_..." 
}
```

---

## 📝 Exemple d'Implémentation Complète

### Controller Complet :

```typescript
// src/subscription/subscription.controller.ts

import { Controller, Post, Body, UseGuards, Request, BadRequestException } from '@nestjs/common';
import { JwtAuthGuard } from '../auth/jwt-auth.guard';
import { SubscriptionService } from './subscription.service';
import { StripeService } from '../stripe/stripe.service';
import { UsersService } from '../users/users.service';
import { InitializePaymentDto } from './dto/initialize-payment.dto';

@Controller('subscriptions')
export class SubscriptionController {
  constructor(
    private readonly subscriptionService: SubscriptionService,
    private readonly stripeService: StripeService,
    private readonly usersService: UsersService,
  ) {}

  /**
   * POST /subscriptions/initialize-payment
   * Crée un SetupIntent Stripe pour collecter la méthode de paiement
   */
  @Post('initialize-payment')
  @UseGuards(JwtAuthGuard)
  async initializePayment(
    @Request() req,
    @Body() body: InitializePaymentDto,
  ) {
    const userId = req.user.sub;
    const { planType } = body;

    // Vérifier que l'utilisateur est un coach vérifié
    const user = await this.usersService.findById(userId);
    if (!user) {
      throw new BadRequestException('User not found');
    }

    if (!user.isCoachVerified && planType !== 'free') {
      throw new BadRequestException('Only verified coaches can subscribe to premium plans');
    }

    // Créer le SetupIntent
    const setupIntent = await this.stripeService.createSetupIntent(
      userId,
      user.email,
      user.name || user.email,
      planType,
    );

    return {
      clientSecret: setupIntent.client_secret,
      setupIntentId: setupIntent.id,
    };
  }

  // ... autres endpoints existants (POST /subscriptions, etc.)
}
```

---

## ⚠️ Notes Importantes

1. **SetupIntent vs PaymentIntent** :
   - **SetupIntent** : Pour collecter la méthode de paiement (recommandé pour abonnements)
   - **PaymentIntent** : Pour un paiement immédiat unique

2. **Récupérer le paymentMethodId** :
   - Après le succès du SetupIntent, récupérer le `payment_method` depuis le SetupIntent
   - Ou utiliser le callback du PaymentSheet qui retourne le paymentMethodId

3. **Sécurité** :
   - Le SetupIntent doit être créé côté backend (jamais côté client)
   - Le clientSecret peut être envoyé au frontend (il est sécurisé)

---

## ✅ Checklist Backend

- [ ] Ajouter la fonction `createSetupIntent()` dans `StripeService`
- [ ] Créer le DTO `InitializePaymentDto`
- [ ] Créer le DTO `InitializePaymentResponseDto`
- [ ] Ajouter l'endpoint `POST /subscriptions/initialize-payment` dans le controller
- [ ] Protéger l'endpoint avec `@UseGuards(JwtAuthGuard)`
- [ ] Vérifier que l'utilisateur est un coach vérifié
- [ ] Tester l'endpoint avec Postman

---

## 🧪 Test avec Postman

```http
POST https://apinest-production.up.railway.app/subscriptions/initialize-payment
Authorization: Bearer YOUR_JWT_TOKEN
Content-Type: application/json

{
  "planType": "premium_gold"
}
```

**Réponse attendue :**
```json
{
  "clientSecret": "seti_xxxxx_secret_xxxxx",
  "setupIntentId": "seti_xxxxx"
}
```

---

Une fois cet endpoint créé dans le backend, le frontend pourra l'utiliser pour initialiser le paiement Stripe avant de créer l'abonnement.

