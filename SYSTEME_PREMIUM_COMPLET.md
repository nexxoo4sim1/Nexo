# 🎯 Système Premium Complet - Guide d'Implémentation

## 📋 Vue d'ensemble

Système complet d'abonnements premium pour les coaches avec :
- **Coach vérifié (FREE)** : 1 activité/session gratuite
- **Premium Normal** : 5 activités par mois (9.99€/mois)
- **Premium Gold** : Activités illimitées + avantages (19.99€/mois)
- **Premium Platinum** : Tous les avantages + White Label Solution (29.99€/mois)

Intégration Stripe pour les paiements sécurisés.

---

## 🏗️ Architecture

### Backend (NestJS)
```
backend/
├── src/
│   ├── subscription/
│   │   ├── subscription.module.ts
│   │   ├── subscription.service.ts
│   │   ├── subscription.controller.ts
│   │   ├── subscription.schema.ts
│   │   ├── subscription.guard.ts
│   │   └── dto/
│   │       ├── create-subscription.dto.ts
│   │       ├── subscription-response.dto.ts
│   │       └── check-limit.dto.ts
│   ├── stripe/
│   │   ├── stripe.module.ts
│   │   ├── stripe.service.ts
│   │   └── stripe.controller.ts
│   └── activity/
│       └── activity.service.ts (modifié)
```

### Frontend (Android)
```
app/src/main/java/com/example/damandroid/
├── data/
│   ├── model/
│   │   └── SubscriptionModels.kt
│   ├── datasource/
│   │   └── SubscriptionRemoteDataSource.kt
│   └── repository/
│       └── SubscriptionRepositoryImpl.kt
├── api/
│   └── SubscriptionApiService.kt
├── presentation/
│   └── subscription/
│       ├── ui/
│       │   ├── SubscriptionScreen.kt
│       │   ├── SubscriptionPlanCard.kt
│       │   └── PaymentScreen.kt
│       └── viewmodel/
│           └── SubscriptionViewModel.kt
└── domain/
    ├── model/
    │   └── SubscriptionModels.kt
    └── repository/
        └── SubscriptionRepository.kt
```

---

## 📦 1. Backend - Schema MongoDB

Fichier: `backend/src/subscription/subscription.schema.ts`

```typescript
import { Prop, Schema, SchemaFactory } from '@nestjs/mongoose';
import { Document, Types } from 'mongoose';

export type SubscriptionDocument = Subscription & Document;

export enum SubscriptionType {
  FREE = 'free',                    // Coach vérifié : 1 activité gratuite
  PREMIUM_NORMAL = 'premium_normal',    // 5 activités/mois
  PREMIUM_GOLD = 'premium_gold',        // Illimité + avantages
  PREMIUM_PLATINUM = 'premium_platinum' // Illimité + tous avantages
}

export enum SubscriptionStatus {
  ACTIVE = 'active',
  CANCELLED = 'cancelled',
  EXPIRED = 'expired',
  PENDING = 'pending'
}

@Schema({ timestamps: true })
export class Subscription {
  @Prop({ type: Types.ObjectId, ref: 'User', required: true, index: true })
  userId: Types.ObjectId;

  @Prop({ 
    type: String, 
    enum: SubscriptionType, 
    default: SubscriptionType.FREE,
    required: true 
  })
  type: SubscriptionType;

  @Prop({ 
    type: String, 
    enum: SubscriptionStatus, 
    default: SubscriptionStatus.ACTIVE 
  })
  status: SubscriptionStatus;

  @Prop({ type: Date, required: true })
  startDate: Date;

  @Prop({ type: Date })
  endDate?: Date;

  @Prop({ type: Date })
  nextBillingDate?: Date;

  @Prop({ type: String })
  stripeSubscriptionId?: string;

  @Prop({ type: String })
  stripeCustomerId?: string;

  @Prop({ type: String })
  stripePaymentMethodId?: string;

  @Prop({ type: Number, default: 0 })
  activitiesUsedThisMonth: number;

  @Prop({ type: Date, default: Date.now })
  lastResetDate: Date;

  @Prop({ type: Boolean, default: false })
  isCoachVerified: boolean;

  @Prop({ type: Number, default: 0 })
  freeActivitiesRemaining: number; // Pour coach vérifié : 1 activité gratuite
}

export const SubscriptionSchema = SchemaFactory.createForClass(Subscription);

// Index pour performances
SubscriptionSchema.index({ userId: 1, status: 1 });
SubscriptionSchema.index({ userId: 1, type: 1 });
SubscriptionSchema.index({ stripeSubscriptionId: 1 });
```

---

## 📝 2. Backend - DTOs

Fichier: `backend/src/subscription/dto/create-subscription.dto.ts`

```typescript
import { IsEnum, IsOptional, IsString } from 'class-validator';
import { SubscriptionType } from '../subscription.schema';

export class CreateSubscriptionDto {
  @IsEnum(SubscriptionType)
  type: SubscriptionType;

  @IsOptional()
  @IsString()
  paymentMethodId?: string; // Stripe Payment Method ID
}
```

Fichier: `backend/src/subscription/dto/subscription-response.dto.ts`

```typescript
import { SubscriptionType, SubscriptionStatus } from '../subscription.schema';

export class SubscriptionFeaturesDto {
  maxActivitiesPerMonth: number;  // -1 = illimité
  unlimitedActivities: boolean;
  prioritySupport: boolean;
  advancedAnalytics: boolean;
  customBranding: boolean;
  apiAccess: boolean;
}

export class SubscriptionResponseDto {
  id: string;
  userId: string;
  type: SubscriptionType;
  status: SubscriptionStatus;
  startDate: Date;
  endDate?: Date;
  nextBillingDate?: Date;
  activitiesUsedThisMonth: number;
  activitiesLimit: number;
  activitiesRemaining: number;
  freeActivitiesRemaining: number;
  isCoachVerified: boolean;
  features: SubscriptionFeaturesDto;
}
```

Fichier: `backend/src/subscription/dto/check-limit.dto.ts`

```typescript
export class CheckLimitResponseDto {
  canCreate: boolean;
  activitiesUsed: number;
  activitiesLimit: number;
  activitiesRemaining: number;
  subscriptionType: string;
  message?: string;
}
```

---

## 🔧 3. Backend - Service Subscription

Fichier: `backend/src/subscription/subscription.service.ts`

(Voir le code complet dans BACKEND_PREMIUM_SUBSCRIPTION_SYSTEM.md - section 3)

**Fonctions principales :**
- `getUserSubscription(userId)` - Récupère l'abonnement actif
- `checkActivityLimit(userId)` - Vérifie si l'utilisateur peut créer une activité
- `incrementActivityCount(userId)` - Incrémente le compteur après création
- `createOrUpdateSubscription(userId, type, paymentMethodId)` - Crée/met à jour
- `getSubscriptionFeatures(type)` - Retourne les features selon le type
- `resetMonthlyCounterIfNeeded()` - Réinitialise le compteur mensuel

---

## 💳 4. Backend - Service Stripe

Fichier: `backend/src/stripe/stripe.service.ts`

(Voir le code complet dans BACKEND_STRIPE_PAYMENT_NESTJS.md)

**Configuration Stripe Price IDs (.env) :**
```env
STRIPE_SECRET_KEY=sk_test_...
STRIPE_PUBLISHABLE_KEY=pk_test_...
STRIPE_WEBHOOK_SECRET=whsec_...
STRIPE_PRICE_PREMIUM_NORMAL=price_...
STRIPE_PRICE_PREMIUM_GOLD=price_...
STRIPE_PRICE_PREMIUM_PLATINUM=price_...
```

---

## 🎮 5. Backend - Controller

Fichier: `backend/src/subscription/subscription.controller.ts`

```typescript
import { Controller, Get, Post, Delete, Body, UseGuards, Request, BadRequestException } from '@nestjs/common';
import { JwtAuthGuard } from '../auth/jwt-auth.guard';
import { SubscriptionService } from './subscription.service';
import { CreateSubscriptionDto } from './dto/create-subscription.dto';
import { SubscriptionResponseDto } from './dto/subscription-response.dto';
import { CheckLimitResponseDto } from './dto/check-limit.dto';

@Controller('subscriptions')
@UseGuards(JwtAuthGuard)
export class SubscriptionController {
  constructor(private subscriptionService: SubscriptionService) {}

  @Get('me')
  async getMySubscription(@Request() req): Promise<SubscriptionResponseDto> {
    return this.subscriptionService.getSubscriptionResponse(req.user.userId);
  }

  @Get('check-limit')
  async checkLimit(@Request() req): Promise<CheckLimitResponseDto> {
    return this.subscriptionService.checkActivityLimit(req.user.userId);
  }

  @Post()
  async createSubscription(
    @Request() req,
    @Body() createSubscriptionDto: CreateSubscriptionDto,
  ): Promise<SubscriptionResponseDto> {
    if (createSubscriptionDto.type !== 'free' && !createSubscriptionDto.paymentMethodId) {
      throw new BadRequestException('Payment method ID is required for paid subscriptions');
    }

    await this.subscriptionService.createOrUpdateSubscription(
      req.user.userId,
      createSubscriptionDto.type,
      createSubscriptionDto.paymentMethodId,
    );

    return this.subscriptionService.getSubscriptionResponse(req.user.userId);
  }

  @Delete()
  async cancelSubscription(@Request() req): Promise<{ message: string }> {
    await this.subscriptionService.cancelSubscription(req.user.userId);
    return { message: 'Subscription cancelled successfully' };
  }
}
```

---

## 🛡️ 6. Guard pour vérifier les limites

Fichier: `backend/src/subscription/subscription.guard.ts`

```typescript
import { Injectable, CanActivate, ExecutionContext, ForbiddenException } from '@nestjs/common';
import { SubscriptionService } from './subscription.service';

@Injectable()
export class SubscriptionLimitGuard implements CanActivate {
  constructor(private subscriptionService: SubscriptionService) {}

  async canActivate(context: ExecutionContext): Promise<boolean> {
    const request = context.switchToHttp().getRequest();
    const userId = request.user?.userId;

    if (!userId) {
      throw new ForbiddenException('User not authenticated');
    }

    const limitCheck = await this.subscriptionService.checkActivityLimit(userId);

    if (!limitCheck.canCreate) {
      throw new ForbiddenException(limitCheck.message || 'Activity limit reached');
    }

    request.subscriptionLimit = limitCheck;
    return true;
  }
}
```

---

## 🔄 7. Modification Activity Service

Dans `backend/src/activity/activity.service.ts`, ajouter :

```typescript
async createActivity(userId: string, createActivityDto: CreateActivityDto) {
  // Vérifier la limite de subscription
  const limitCheck = await this.subscriptionService.checkActivityLimit(userId);
  
  if (!limitCheck.canCreate) {
    throw new ForbiddenException(limitCheck.message || 'Activity limit reached');
  }

  // Créer l'activité
  const activity = await this.createActivityInDatabase(createActivityDto);

  // Incrémenter le compteur d'activités
  await this.subscriptionService.incrementActivityCount(userId);

  return activity;
}
```

Et dans `activity.controller.ts` :

```typescript
@Post()
@UseGuards(JwtAuthGuard, SubscriptionLimitGuard)
async createActivity(@Request() req, @Body() createActivityDto: CreateActivityDto) {
  return this.activityService.createActivity(req.user.userId, createActivityDto);
}
```

---

## 📱 8. Android - Modèles de données

Fichier: `app/src/main/java/com/example/damandroid/data/model/SubscriptionModels.kt`

(Voir le code complet dans ANDROID_PREMIUM_SUBSCRIPTION_UI.md - section 1)

---

## 🌐 9. Android - API Service

Fichier: `app/src/main/java/com/example/damandroid/api/SubscriptionApiService.kt`

(Voir le code complet dans ANDROID_PREMIUM_SUBSCRIPTION_UI.md - section 2)

---

## 🎨 10. Android - UI Premium Screen

Fichier: `app/src/main/java/com/example/damandroid/presentation/subscription/ui/SubscriptionScreen.kt`

(Voir le code complet dans ANDROID_PREMIUM_SUBSCRIPTION_UI.md - sections 4-7)

**Design features :**
- ✅ Cartes de plans avec gradients et animations
- ✅ Badge "POPULAIRE" pour le plan recommandé
- ✅ Comparaison des features en tableau
- ✅ Dialog de limite atteinte
- ✅ Statistiques d'utilisation

---

## 💳 11. Android - Intégration Stripe

### Ajouter Stripe SDK

Dans `app/build.gradle.kts`, ajouter :

```kotlin
dependencies {
    // Stripe Payment SDK (déjà présent)
    implementation("com.stripe:stripe-android:21.0.0")
}
```

### Écran de paiement

Fichier: `app/src/main/java/com/example/damandroid/presentation/subscription/ui/PaymentScreen.kt`

(Voir section suivante pour le code complet)

---

## 🚀 12. Flux complet

### Création d'activité avec vérification de limite

1. Utilisateur clique "Créer activité"
2. App vérifie la limite : `GET /subscriptions/check-limit`
3. Si limite atteinte → Afficher dialog avec option "Passer à Premium"
4. Si OK → Créer l'activité : `POST /activities`
5. Backend vérifie à nouveau et incrémente le compteur

### Souscription à un plan

1. Utilisateur choisit un plan dans `SubscriptionScreen`
2. Si plan payant → Ouvrir `PaymentScreen` avec Stripe
3. Utilisateur entre les détails de carte
4. Stripe crée PaymentMethod
5. App envoie : `POST /subscriptions` avec `type` et `paymentMethodId`
6. Backend crée la subscription Stripe et met à jour la DB
7. Retour à `SubscriptionScreen` avec nouveau statut

---

## ✅ 13. Checklist d'implémentation

### Backend
- [ ] Créer schema MongoDB Subscription
- [ ] Créer DTOs
- [ ] Implémenter SubscriptionService
- [ ] Implémenter StripeService
- [ ] Créer SubscriptionController
- [ ] Créer SubscriptionLimitGuard
- [ ] Modifier ActivityService pour vérifier les limites
- [ ] Configurer Stripe Price IDs dans .env
- [ ] Tester les endpoints

### Android
- [ ] Créer modèles de données (DTOs)
- [ ] Créer SubscriptionApiService
- [ ] Créer SubscriptionViewModel
- [ ] Créer SubscriptionScreen avec design attractif
- [ ] Créer SubscriptionPlanCard
- [ ] Créer PaymentScreen avec Stripe
- [ ] Intégrer vérification de limite dans CreateActivity
- [ ] Ajouter navigation vers SubscriptionScreen
- [ ] Tester le flux complet

---

## 🎯 Résultat final

- ✅ Système de subscription complet avec 4 niveaux
- ✅ Gestion automatique des limites d'activités
- ✅ Intégration Stripe sécurisée
- ✅ UI Android moderne et attractive
- ✅ Vérification de limite avant création d'activité
- ✅ Design professionnel avec animations

---

**Le système est maintenant prêt à être implémenté ! 🚀**

