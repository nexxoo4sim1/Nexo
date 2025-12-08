# Backend NestJS - Intégration Stripe Payment

## Vue d'ensemble

Ce guide explique comment implémenter l'intégration Stripe pour les paiements d'activités dans votre backend NestJS.

## Prérequis

1. Compte Stripe (https://stripe.com)
2. Clés API Stripe (publishable key et secret key)
3. Package `stripe` pour NestJS

## Installation

```bash
npm install stripe
npm install --save-dev @types/stripe
```

## Configuration

### 1. Variables d'environnement

Ajoutez dans votre `.env` :

```env
STRIPE_SECRET_KEY=sk_test_... # Clé secrète Stripe
STRIPE_PUBLISHABLE_KEY=pk_test_... # Clé publique Stripe (pour le frontend)
```

### 2. Module Stripe

Créez `src/stripe/stripe.module.ts` :

```typescript
import { Module } from '@nestjs/common';
import { StripeService } from './stripe.service';

@Module({
  providers: [StripeService],
  exports: [StripeService],
})
export class StripeModule {}
```

### 3. Service Stripe

Créez `src/stripe/stripe.service.ts` :

```typescript
import { Injectable } from '@nestjs/common';
import Stripe from 'stripe';

@Injectable()
export class StripeService {
  private stripe: Stripe;

  constructor() {
    this.stripe = new Stripe(process.env.STRIPE_SECRET_KEY, {
      apiVersion: '2023-10-16',
    });
  }

  async createPaymentIntent(amount: number, currency: string = 'usd', metadata?: Record<string, string>) {
    const paymentIntent = await this.stripe.paymentIntents.create({
      amount: Math.round(amount * 100), // Convertir en cents
      currency,
      metadata,
    });

    return {
      clientSecret: paymentIntent.client_secret,
      paymentIntentId: paymentIntent.id,
    };
  }

  async confirmPayment(paymentIntentId: string) {
    const paymentIntent = await this.stripe.paymentIntents.retrieve(paymentIntentId);
    
    if (paymentIntent.status === 'succeeded') {
      return {
        success: true,
        paymentIntent,
      };
    }

    return {
      success: false,
      status: paymentIntent.status,
    };
  }
}
```

## Endpoints API

### 1. Créer un Payment Intent

**POST /payments/create-intent**

**Body:**
```json
{
  "activityId": "activity_id_here",
  "amount": 25.00,
  "currency": "usd"
}
```

**Réponse:**
```json
{
  "clientSecret": "pi_xxx_secret_xxx",
  "paymentIntentId": "pi_xxx"
}
```

**Controller (`src/payments/payments.controller.ts`):**

```typescript
import { Controller, Post, Body, UseGuards, Request } from '@nestjs/common';
import { JwtAuthGuard } from '../auth/jwt-auth.guard';
import { PaymentsService } from './payments.service';
import { CreatePaymentIntentDto } from './dto/create-payment-intent.dto';

@Controller('payments')
@UseGuards(JwtAuthGuard)
export class PaymentsController {
  constructor(private readonly paymentsService: PaymentsService) {}

  @Post('create-intent')
  async createPaymentIntent(
    @Body() createPaymentIntentDto: CreatePaymentIntentDto,
    @Request() req,
  ) {
    return this.paymentsService.createPaymentIntent(
      createPaymentIntentDto,
      req.user.userId,
    );
  }

  @Post('confirm')
  async confirmPayment(@Body() confirmPaymentDto: ConfirmPaymentDto, @Request() req) {
    return this.paymentsService.confirmPayment(
      confirmPaymentDto,
      req.user.userId,
    );
  }

  @Get('check-payment/:activityId')
  async checkPayment(@Param('activityId') activityId: string, @Request() req) {
    return this.paymentsService.checkPayment(activityId, req.user.userId);
  }
}
```

### 2. Service Payments

**`src/payments/payments.service.ts`:**

```typescript
import { Injectable, NotFoundException } from '@nestjs/common';
import { InjectModel } from '@nestjs/mongoose';
import { Model } from 'mongoose';
import { StripeService } from '../stripe/stripe.service';
import { Activity } from '../activities/schemas/activity.schema';
import { User } from '../users/schemas/user.schema';

@Injectable()
export class PaymentsService {
  constructor(
    @InjectModel(Activity.name) private activityModel: Model<Activity>,
    @InjectModel(User.name) private userModel: Model<User>,
    private stripeService: StripeService,
  ) {}

  async createPaymentIntent(
    dto: CreatePaymentIntentDto,
    userId: string,
  ) {
    // Vérifier que l'activité existe et a un prix
    const activity = await this.activityModel.findById(dto.activityId);
    if (!activity) {
      throw new NotFoundException('Activity not found');
    }

    if (!activity.price || activity.price <= 0) {
      throw new BadRequestException('Activity is free, no payment required');
    }

    // Vérifier que l'utilisateur n'a pas déjà payé
    const hasPaid = await this.checkIfUserPaid(dto.activityId, userId);
    if (hasPaid) {
      throw new BadRequestException('User has already paid for this activity');
    }

    // Créer le Payment Intent
    const paymentIntent = await this.stripeService.createPaymentIntent(
      dto.amount,
      dto.currency,
      {
        activityId: dto.activityId,
        userId,
      },
    );

    return paymentIntent;
  }

  async confirmPayment(dto: ConfirmPaymentDto, userId: string) {
    // Vérifier le paiement avec Stripe
    const paymentResult = await this.stripeService.confirmPayment(
      dto.paymentIntentId,
    );

    if (!paymentResult.success) {
      throw new BadRequestException('Payment not confirmed');
    }

    // Ajouter l'utilisateur comme participant
    const activity = await this.activityModel.findById(dto.activityId);
    if (!activity) {
      throw new NotFoundException('Activity not found');
    }

    // Vérifier si l'utilisateur est déjà participant
    if (activity.participantIds?.includes(userId)) {
      return {
        success: true,
        message: 'User is already a participant',
        activityId: dto.activityId,
      };
    }

    // Ajouter l'utilisateur comme participant
    if (!activity.participantIds) {
      activity.participantIds = [];
    }
    activity.participantIds.push(userId);
    await activity.save();

    // Enregistrer le paiement (optionnel - créer un modèle Payment si nécessaire)
    // await this.savePaymentRecord(dto.activityId, userId, dto.paymentIntentId);

    return {
      success: true,
      message: 'Payment confirmed and user added as participant',
      activityId: dto.activityId,
    };
  }

  async checkPayment(activityId: string, userId: string) {
    const activity = await this.activityModel.findById(activityId);
    if (!activity) {
      throw new NotFoundException('Activity not found');
    }

    const isParticipant = activity.participantIds?.includes(userId) || false;
    
    // Vérifier si un paiement a été enregistré (si vous avez un modèle Payment)
    // const payment = await this.paymentModel.findOne({ activityId, userId });
    // const hasPaid = payment != null;

    // Pour l'instant, on considère que si l'utilisateur est participant, il a payé
    const hasPaid = isParticipant && activity.price > 0;

    return {
      hasPaid,
      isParticipant,
      paymentDate: null, // Récupérer depuis le modèle Payment si disponible
    };
  }

  private async checkIfUserPaid(activityId: string, userId: string): Promise<boolean> {
    const activity = await this.activityModel.findById(activityId);
    return activity?.participantIds?.includes(userId) || false;
  }
}
```

### 3. DTOs

**`src/payments/dto/create-payment-intent.dto.ts`:**

```typescript
import { IsString, IsNumber, IsOptional, Min } from 'class-validator';

export class CreatePaymentIntentDto {
  @IsString()
  activityId: string;

  @IsNumber()
  @Min(0.01)
  amount: number;

  @IsString()
  @IsOptional()
  currency?: string = 'usd';
}
```

**`src/payments/dto/confirm-payment.dto.ts`:**

```typescript
import { IsString } from 'class-validator';

export class ConfirmPaymentDto {
  @IsString()
  paymentIntentId: string;

  @IsString()
  activityId: string;
}
```

## Schéma Activity (mise à jour)

Assurez-vous que votre schéma Activity inclut `participantIds` :

```typescript
@Schema({ timestamps: true })
export class Activity extends Document {
  // ... autres champs
  
  @Prop({ type: [String], default: [] })
  participantIds: string[];
  
  @Prop({ type: Number, min: 0, required: false })
  price?: number;
}
```

## Tests

### Test de création de Payment Intent

```bash
curl -X POST http://localhost:3000/payments/create-intent \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "activityId": "activity_id",
    "amount": 25.00,
    "currency": "usd"
  }'
```

### Test de confirmation de paiement

```bash
curl -X POST http://localhost:3000/payments/confirm \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "paymentIntentId": "pi_xxx",
    "activityId": "activity_id"
  }'
```

### Test de vérification de paiement

```bash
curl -X GET http://localhost:3000/payments/check-payment/activity_id \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

## Sécurité

1. **Toujours vérifier l'authentification** : Utilisez `@UseGuards(JwtAuthGuard)` sur tous les endpoints
2. **Valider les montants** : Vérifiez que le montant correspond au prix de l'activité
3. **Vérifier les doublons** : Empêchez les paiements multiples pour la même activité
4. **Webhooks Stripe** : Implémentez des webhooks pour gérer les événements de paiement de manière asynchrone

## Webhooks Stripe (Recommandé)

Pour une meilleure sécurité, implémentez des webhooks Stripe :

```typescript
@Post('webhook')
async handleStripeWebhook(@Body() payload: any, @Headers('stripe-signature') signature: string) {
  const event = this.stripeService.constructEvent(payload, signature);
  
  if (event.type === 'payment_intent.succeeded') {
    const paymentIntent = event.data.object;
    // Traiter le paiement réussi
    await this.paymentsService.handlePaymentSuccess(paymentIntent);
  }
  
  return { received: true };
}
```

## Déploiement

1. Utilisez les clés de production Stripe en production
2. Configurez les webhooks Stripe pour pointer vers votre endpoint
3. Testez avec les cartes de test Stripe avant le déploiement

## Ressources

- [Documentation Stripe](https://stripe.com/docs)
- [Stripe Android SDK](https://stripe.com/docs/payments/accept-a-payment?platform=android)
- [NestJS Documentation](https://docs.nestjs.com)

