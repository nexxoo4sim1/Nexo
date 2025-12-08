# 🚀 Guide Backend Pratique - Système de Permissions Coach

## 📋 Vue d'ensemble

Ce guide vous accompagne étape par étape pour implémenter le système de permissions coach dans votre backend NestJS.

---

## 🎯 Objectifs

- ✅ Vérifier automatiquement les limites avant création d'activité
- ✅ Gérer les abonnements (FREE, PREMIUM_NORMAL, PREMIUM_GOLD, PREMIUM_PLATINUM)
- ✅ Intégrer Stripe pour les paiements
- ✅ Réinitialiser automatiquement les compteurs mensuels

---

## 📁 Structure des Fichiers

```
backend/src/
├── subscription/
│   ├── subscription.module.ts
│   ├── subscription.service.ts
│   ├── subscription.controller.ts
│   ├── subscription.schema.ts
│   ├── subscription.guard.ts
│   └── dto/
│       ├── create-subscription.dto.ts
│       ├── subscription-response.dto.ts
│       ├── check-limit.dto.ts
│       └── subscription-plans.dto.ts
├── stripe/
│   ├── stripe.module.ts
│   ├── stripe.service.ts
│   └── stripe.controller.ts
└── activities/
    └── activities.service.ts (modifier)
```

---

## 📦 Étape 1 : Créer le Schéma Subscription

### Fichier : `src/subscription/subscription.schema.ts`

```typescript
import { Prop, Schema, SchemaFactory } from '@nestjs/mongoose';
import { Document, Types } from 'mongoose';

export type SubscriptionDocument = Subscription & Document;

export enum SubscriptionType {
  FREE = 'free',                    // Coach vérifié : 1 activité gratuite
  PREMIUM_NORMAL = 'premium_normal', // 5 activités/mois
  PREMIUM_GOLD = 'premium_gold',     // 10 activités/mois
  PREMIUM_PLATINUM = 'premium_platinum' // Illimité
}

export enum SubscriptionStatus {
  ACTIVE = 'active',
  CANCELLED = 'cancelled',
  EXPIRED = 'expired',
  PENDING = 'pending',
  INACTIVE = 'inactive'
}

@Schema({ timestamps: true })
export class Subscription {
  @Prop({ type: Types.ObjectId, ref: 'User', required: true, unique: true, index: true })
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
    default: SubscriptionStatus.INACTIVE 
  })
  status: SubscriptionStatus;

  @Prop({ type: Date, required: true, default: Date.now })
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

  @Prop({ type: Number, default: 0, min: 0 })
  activitiesUsedThisMonth: number;

  @Prop({ type: Date, default: Date.now })
  lastResetDate: Date;

  @Prop({ type: Boolean, default: false })
  isCoachVerified: boolean;

  @Prop({ type: Number, default: 0, min: 0 })
  freeActivitiesRemaining: number; // Pour coach vérifié (1 pour FREE)

  @Prop({ type: Number, default: 0 })
  monthlyPrice: number; // Prix mensuel en EUR

  @Prop({ type: String, default: 'EUR' })
  currency: string;
}

export const SubscriptionSchema = SchemaFactory.createForClass(Subscription);

// Index pour les requêtes fréquentes
SubscriptionSchema.index({ userId: 1, status: 1 });
SubscriptionSchema.index({ userId: 1, type: 1 });
SubscriptionSchema.index({ stripeSubscriptionId: 1 });
```

---

## 📝 Étape 2 : Créer les DTOs

### Fichier : `src/subscription/dto/create-subscription.dto.ts`

```typescript
import { IsEnum, IsOptional, IsString, ValidateIf } from 'class-validator';
import { SubscriptionType } from '../subscription.schema';

export class CreateSubscriptionDto {
  @IsEnum(SubscriptionType)
  type: SubscriptionType;

  @ValidateIf((o) => o.type !== SubscriptionType.FREE)
  @IsString()
  paymentMethodId?: string; // Stripe Payment Method ID
}
```

### Fichier : `src/subscription/dto/subscription-response.dto.ts`

```typescript
import { SubscriptionType, SubscriptionStatus } from '../subscription.schema';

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
  monthlyPrice: number;
  currency: string;
  features: SubscriptionFeaturesDto;
}

export class SubscriptionFeaturesDto {
  maxActivitiesPerMonth: number;
  unlimitedActivities: boolean;
  prioritySupport: boolean;
  advancedAnalytics: boolean;
  customBranding: boolean;
  apiAccess: boolean;
  featuredListing: boolean;
}
```

### Fichier : `src/subscription/dto/check-limit.dto.ts`

```typescript
export class CheckLimitResponseDto {
  canCreate: boolean;
  activitiesUsed: number;
  activitiesLimit: number;
  activitiesRemaining: number;
  subscriptionType: string;
  freeActivitiesRemaining: number;
  message?: string;
}
```

### Fichier : `src/subscription/dto/subscription-plans.dto.ts`

```typescript
import { SubscriptionFeaturesDto } from './subscription-response.dto';

export class SubscriptionPlanDto {
  id: string;
  name: string;
  type: string;
  price: number;
  currency: string;
  interval: string; // 'month' or 'year'
  activitiesLimit: number;
  features: SubscriptionFeaturesDto;
  popular?: boolean;
  stripePriceId: string;
  description: string;
}

export class SubscriptionPlansResponseDto {
  plans: SubscriptionPlanDto[];
  currentPlan?: SubscriptionResponseDto;
}
```

---

## 🔧 Étape 3 : Créer le Service Subscription

### Fichier : `src/subscription/subscription.service.ts`

```typescript
import { Injectable, NotFoundException, BadRequestException, Logger } from '@nestjs/common';
import { InjectModel } from '@nestjs/mongoose';
import { Model } from 'mongoose';
import { Subscription, SubscriptionDocument, SubscriptionType, SubscriptionStatus } from './subscription.schema';
import { SubscriptionResponseDto, SubscriptionFeaturesDto } from './dto/subscription-response.dto';
import { CheckLimitResponseDto } from './dto/check-limit.dto';
import { SubscriptionPlanDto } from './dto/subscription-plans.dto';
import { StripeService } from '../stripe/stripe.service';
import { UsersService } from '../users/users.service';

@Injectable()
export class SubscriptionService {
  private readonly logger = new Logger(SubscriptionService.name);

  constructor(
    @InjectModel(Subscription.name)
    private subscriptionModel: Model<SubscriptionDocument>,
    private stripeService: StripeService,
    private usersService: UsersService,
  ) {}

  /**
   * Récupère la subscription active d'un utilisateur
   */
  async getUserSubscription(userId: string): Promise<SubscriptionDocument | null> {
    return this.subscriptionModel.findOne({
      userId,
      status: SubscriptionStatus.ACTIVE,
    }).exec();
  }

  /**
   * Crée automatiquement une subscription FREE pour un coach vérifié
   */
  async initializeCoachSubscription(userId: string): Promise<SubscriptionDocument> {
    const existing = await this.subscriptionModel.findOne({ userId }).exec();
    
    if (existing) {
      return existing;
    }

    const subscription = new this.subscriptionModel({
      userId,
      type: SubscriptionType.FREE,
      status: SubscriptionStatus.ACTIVE,
      startDate: new Date(),
      lastResetDate: new Date(),
      activitiesUsedThisMonth: 0,
      isCoachVerified: true,
      freeActivitiesRemaining: 1,
      monthlyPrice: 0,
      currency: 'EUR',
    });

    return subscription.save();
  }

  /**
   * Vérifie si l'utilisateur peut créer une activité
   */
  async checkActivityLimit(userId: string): Promise<CheckLimitResponseDto> {
    let subscription = await this.getUserSubscription(userId);
    
    // Si pas de subscription, vérifier si c'est un coach vérifié et initialiser
    if (!subscription) {
      const user = await this.usersService.findById(userId);
      if (user?.isCoachVerified) {
        subscription = await this.initializeCoachSubscription(userId);
      } else {
        return {
          canCreate: false,
          activitiesUsed: 0,
          activitiesLimit: 0,
          activitiesRemaining: 0,
          subscriptionType: 'none',
          freeActivitiesRemaining: 0,
          message: 'Aucune subscription active. Veuillez souscrire à un plan premium.',
        };
      }
    }

    // Réinitialiser le compteur mensuel si nécessaire
    await this.resetMonthlyCounterIfNeeded(subscription);

    const limit = this.getActivityLimit(subscription.type);
    const used = subscription.activitiesUsedThisMonth;
    const remaining = limit === -1 ? -1 : Math.max(0, limit - used);

    // Vérifier les activités gratuites pour les coaches vérifiés
    if (subscription.isCoachVerified && subscription.freeActivitiesRemaining > 0) {
      return {
        canCreate: true,
        activitiesUsed: used,
        activitiesLimit: limit,
        activitiesRemaining: remaining,
        subscriptionType: subscription.type,
        freeActivitiesRemaining: subscription.freeActivitiesRemaining,
        message: `Activité gratuite disponible (${subscription.freeActivitiesRemaining} restante(s))`,
      };
    }

    // Vérifier la limite mensuelle
    if (limit === -1) {
      // Illimité
      return {
        canCreate: true,
        activitiesUsed: used,
        activitiesLimit: -1,
        activitiesRemaining: -1,
        subscriptionType: subscription.type,
        freeActivitiesRemaining: 0,
      };
    }

    if (used >= limit) {
      return {
        canCreate: false,
        activitiesUsed: used,
        activitiesLimit: limit,
        activitiesRemaining: 0,
        subscriptionType: subscription.type,
        freeActivitiesRemaining: 0,
        message: `Limite mensuelle atteinte (${limit}/${limit} activités). Passez à Premium Gold (10 activités) ou Platinum (illimité) pour créer plus d'activités.`,
      };
    }

    return {
      canCreate: true,
      activitiesUsed: used,
      activitiesLimit: limit,
      activitiesRemaining: remaining,
      subscriptionType: subscription.type,
      freeActivitiesRemaining: subscription.freeActivitiesRemaining,
    };
  }

  /**
   * Incrémente le compteur d'activités après création
   */
  async incrementActivityCount(userId: string): Promise<void> {
    const subscription = await this.getUserSubscription(userId);
    
    if (!subscription) {
      throw new BadRequestException('Aucune subscription active');
    }

    // Réinitialiser le compteur mensuel si nécessaire
    await this.resetMonthlyCounterIfNeeded(subscription);

    // Utiliser d'abord les activités gratuites pour les coaches vérifiés
    if (subscription.isCoachVerified && subscription.freeActivitiesRemaining > 0) {
      subscription.freeActivitiesRemaining -= 1;
      this.logger.log(`Coach ${userId} used free activity. Remaining: ${subscription.freeActivitiesRemaining}`);
    } else {
      subscription.activitiesUsedThisMonth += 1;
      this.logger.log(`Coach ${userId} used monthly activity. Used: ${subscription.activitiesUsedThisMonth}`);
    }

    await subscription.save();
  }

  /**
   * Réinitialise le compteur mensuel si nécessaire
   */
  private async resetMonthlyCounterIfNeeded(subscription: SubscriptionDocument): Promise<void> {
    const now = new Date();
    const lastReset = subscription.lastResetDate || subscription.startDate;
    const daysSinceReset = Math.floor((now.getTime() - lastReset.getTime()) / (1000 * 60 * 60 * 24));

    if (daysSinceReset >= 30) {
      subscription.activitiesUsedThisMonth = 0;
      subscription.lastResetDate = now;
      await subscription.save();
      this.logger.log(`Monthly counter reset for subscription ${subscription._id}`);
    }
  }

  /**
   * Retourne la limite d'activités selon le type de subscription
   */
  private getActivityLimit(type: SubscriptionType): number {
    switch (type) {
      case SubscriptionType.FREE:
        return 1; // 1 activité gratuite pour coach vérifié
      case SubscriptionType.PREMIUM_NORMAL:
        return 5; // 5 activités par mois
      case SubscriptionType.PREMIUM_GOLD:
        return 10; // 10 activités par mois
      case SubscriptionType.PREMIUM_PLATINUM:
        return -1; // Illimité
      default:
        return 0;
    }
  }

  /**
   * Retourne le prix mensuel selon le type de subscription
   */
  private getMonthlyPrice(type: SubscriptionType): number {
    switch (type) {
      case SubscriptionType.FREE:
        return 0;
      case SubscriptionType.PREMIUM_NORMAL:
        return 9.99;
      case SubscriptionType.PREMIUM_GOLD:
        return 19.99;
      case SubscriptionType.PREMIUM_PLATINUM:
        return 29.99;
      default:
        return 0;
    }
  }

  /**
   * Récupère les features selon le type de subscription
   */
  getSubscriptionFeatures(type: SubscriptionType): SubscriptionFeaturesDto {
    switch (type) {
      case SubscriptionType.FREE:
        return {
          maxActivitiesPerMonth: 1,
          unlimitedActivities: false,
          prioritySupport: false,
          advancedAnalytics: false,
          customBranding: false,
          apiAccess: false,
          featuredListing: false,
        };
      case SubscriptionType.PREMIUM_NORMAL:
        return {
          maxActivitiesPerMonth: 5,
          unlimitedActivities: false,
          prioritySupport: false,
          advancedAnalytics: true,
          customBranding: false,
          apiAccess: false,
          featuredListing: false,
        };
      case SubscriptionType.PREMIUM_GOLD:
        return {
          maxActivitiesPerMonth: 10,
          unlimitedActivities: false,
          prioritySupport: true,
          advancedAnalytics: true,
          customBranding: true,
          apiAccess: false,
          featuredListing: true,
        };
      case SubscriptionType.PREMIUM_PLATINUM:
        return {
          maxActivitiesPerMonth: -1,
          unlimitedActivities: true,
          prioritySupport: true,
          advancedAnalytics: true,
          customBranding: true,
          apiAccess: true,
          featuredListing: true,
        };
      default:
        return {
          maxActivitiesPerMonth: 0,
          unlimitedActivities: false,
          prioritySupport: false,
          advancedAnalytics: false,
          customBranding: false,
          apiAccess: false,
          featuredListing: false,
        };
    }
  }

  /**
   * Récupère tous les plans disponibles
   */
  async getAvailablePlans(): Promise<SubscriptionPlanDto[]> {
    return [
      {
        id: 'free',
        name: 'Free',
        type: SubscriptionType.FREE,
        price: 0,
        currency: 'EUR',
        interval: 'month',
        activitiesLimit: 1,
        features: this.getSubscriptionFeatures(SubscriptionType.FREE),
        stripePriceId: '',
        description: '1 activité gratuite pour coach vérifié',
      },
      {
        id: 'premium-normal',
        name: 'Premium Normal',
        type: SubscriptionType.PREMIUM_NORMAL,
        price: 9.99,
        currency: 'EUR',
        interval: 'month',
        activitiesLimit: 5,
        features: this.getSubscriptionFeatures(SubscriptionType.PREMIUM_NORMAL),
        popular: false,
        stripePriceId: process.env.STRIPE_PRICE_PREMIUM_NORMAL || '',
        description: '5 activités par mois avec analytics',
      },
      {
        id: 'premium-gold',
        name: 'Premium Gold',
        type: SubscriptionType.PREMIUM_GOLD,
        price: 19.99,
        currency: 'EUR',
        interval: 'month',
        activitiesLimit: 10,
        features: this.getSubscriptionFeatures(SubscriptionType.PREMIUM_GOLD),
        popular: true,
        stripePriceId: process.env.STRIPE_PRICE_PREMIUM_GOLD || '',
        description: '10 activités par mois avec support prioritaire',
      },
      {
        id: 'premium-platinum',
        name: 'Premium Platinum',
        type: SubscriptionType.PREMIUM_PLATINUM,
        price: 29.99,
        currency: 'EUR',
        interval: 'month',
        activitiesLimit: -1,
        features: this.getSubscriptionFeatures(SubscriptionType.PREMIUM_PLATINUM),
        popular: false,
        stripePriceId: process.env.STRIPE_PRICE_PREMIUM_PLATINUM || '',
        description: 'Activités illimitées avec tous les avantages',
      },
    ];
  }

  /**
   * Convertit la subscription en DTO de réponse
   */
  async getSubscriptionResponse(userId: string): Promise<SubscriptionResponseDto> {
    const subscription = await this.getUserSubscription(userId);
    
    if (!subscription) {
      throw new NotFoundException('Aucune subscription active');
    }

    const limit = this.getActivityLimit(subscription.type);
    const remaining = limit === -1 ? -1 : Math.max(0, limit - subscription.activitiesUsedThisMonth);

    return {
      id: subscription._id.toString(),
      userId: subscription.userId.toString(),
      type: subscription.type,
      status: subscription.status,
      startDate: subscription.startDate,
      endDate: subscription.endDate,
      nextBillingDate: subscription.nextBillingDate,
      activitiesUsedThisMonth: subscription.activitiesUsedThisMonth,
      activitiesLimit: limit,
      activitiesRemaining: remaining,
      freeActivitiesRemaining: subscription.freeActivitiesRemaining,
      isCoachVerified: subscription.isCoachVerified,
      monthlyPrice: subscription.monthlyPrice,
      currency: subscription.currency,
      features: this.getSubscriptionFeatures(subscription.type),
    };
  }

  /**
   * Crée ou met à jour une subscription
   */
  async createOrUpdateSubscription(
    userId: string,
    type: SubscriptionType,
    paymentMethodId?: string,
  ): Promise<SubscriptionDocument> {
    const user = await this.usersService.findById(userId);
    if (!user) {
      throw new NotFoundException('User not found');
    }

    if (!user.isCoachVerified && type !== SubscriptionType.FREE) {
      throw new BadRequestException('Only verified coaches can subscribe to premium plans');
    }

    let subscription = await this.subscriptionModel.findOne({ userId }).exec();

    if (subscription) {
      subscription.type = type;
      subscription.status = SubscriptionStatus.ACTIVE;
      
      if (type !== SubscriptionType.FREE) {
        if (!paymentMethodId) {
          throw new BadRequestException('Payment method ID is required for paid subscriptions');
        }

        const stripeSubscription = await this.stripeService.createOrUpdateSubscription(
          userId,
          type,
          paymentMethodId,
          user.email,
          user.name,
        );
        
        subscription.stripeSubscriptionId = stripeSubscription.id;
        subscription.stripeCustomerId = stripeSubscription.customer as string;
        subscription.nextBillingDate = new Date(stripeSubscription.current_period_end * 1000);
        subscription.monthlyPrice = this.getMonthlyPrice(type);
        subscription.currency = 'EUR';
      } else {
        subscription.freeActivitiesRemaining = 1;
        subscription.monthlyPrice = 0;
        if (subscription.stripeSubscriptionId) {
          await this.stripeService.cancelSubscription(subscription.stripeSubscriptionId);
        }
      }
      
      return subscription.save();
    }

    // Créer une nouvelle subscription
    subscription = new this.subscriptionModel({
      userId,
      type,
      status: type === SubscriptionType.FREE ? SubscriptionStatus.ACTIVE : SubscriptionStatus.PENDING,
      startDate: new Date(),
      lastResetDate: new Date(),
      activitiesUsedThisMonth: 0,
      isCoachVerified: user.isCoachVerified || false,
      monthlyPrice: type === SubscriptionType.FREE ? 0 : this.getMonthlyPrice(type),
      currency: 'EUR',
    });

    if (type === SubscriptionType.FREE) {
      subscription.freeActivitiesRemaining = 1;
    }

    if (type !== SubscriptionType.FREE) {
      if (!paymentMethodId) {
        throw new BadRequestException('Payment method ID is required for paid subscriptions');
      }

      const stripeSubscription = await this.stripeService.createOrUpdateSubscription(
        userId,
        type,
        paymentMethodId,
        user.email,
        user.name,
      );
      
      subscription.stripeSubscriptionId = stripeSubscription.id;
      subscription.stripeCustomerId = stripeSubscription.customer as string;
      subscription.nextBillingDate = new Date(stripeSubscription.current_period_end * 1000);
      subscription.status = SubscriptionStatus.ACTIVE;
    }

    return subscription.save();
  }

  /**
   * Annule une subscription
   */
  async cancelSubscription(userId: string): Promise<void> {
    const subscription = await this.getUserSubscription(userId);
    
    if (!subscription) {
      throw new NotFoundException('Aucune subscription active');
    }

    if (subscription.stripeSubscriptionId) {
      await this.stripeService.cancelSubscription(subscription.stripeSubscriptionId);
    }

    subscription.status = SubscriptionStatus.CANCELLED;
    subscription.endDate = new Date();
    await subscription.save();
  }
}
```

---

## 🎮 Étape 4 : Créer le Controller

### Fichier : `src/subscription/subscription.controller.ts`

```typescript
import {
  Controller,
  Get,
  Post,
  Delete,
  Body,
  UseGuards,
  Request,
  BadRequestException,
} from '@nestjs/common';
import { JwtAuthGuard } from '../auth/jwt-auth.guard';
import { SubscriptionService } from './subscription.service';
import { CreateSubscriptionDto } from './dto/create-subscription.dto';
import { SubscriptionResponseDto } from './dto/subscription-response.dto';
import { CheckLimitResponseDto } from './dto/check-limit.dto';
import { SubscriptionPlansResponseDto } from './dto/subscription-plans.dto';

@Controller('subscriptions')
@UseGuards(JwtAuthGuard)
export class SubscriptionController {
  constructor(private subscriptionService: SubscriptionService) {}

  /**
   * GET /subscriptions/me
   * Récupère la subscription active de l'utilisateur
   */
  @Get('me')
  async getMySubscription(@Request() req): Promise<SubscriptionResponseDto> {
    return this.subscriptionService.getSubscriptionResponse(req.user.userId);
  }

  /**
   * GET /subscriptions/check-limit
   * Vérifie si l'utilisateur peut créer une activité
   */
  @Get('check-limit')
  async checkLimit(@Request() req): Promise<CheckLimitResponseDto> {
    return this.subscriptionService.checkActivityLimit(req.user.userId);
  }

  /**
   * GET /subscriptions/plans
   * Récupère tous les plans disponibles
   */
  @Get('plans')
  async getPlans(@Request() req): Promise<SubscriptionPlansResponseDto> {
    const plans = await this.subscriptionService.getAvailablePlans();
    let currentPlan: SubscriptionResponseDto | undefined;
    
    try {
      currentPlan = await this.subscriptionService.getSubscriptionResponse(req.user.userId);
    } catch (error) {
      // Pas de subscription active, c'est normal
    }

    return {
      plans,
      currentPlan,
    };
  }

  /**
   * POST /subscriptions
   * Crée ou met à jour une subscription
   */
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

  /**
   * DELETE /subscriptions
   * Annule la subscription de l'utilisateur
   */
  @Delete()
  async cancelSubscription(@Request() req): Promise<{ message: string }> {
    await this.subscriptionService.cancelSubscription(req.user.userId);
    return { message: 'Subscription cancelled successfully' };
  }
}
```

---

## 🛡️ Étape 5 : Créer le Guard

### Fichier : `src/subscription/subscription.guard.ts`

```typescript
import {
  Injectable,
  CanActivate,
  ExecutionContext,
  ForbiddenException,
} from '@nestjs/common';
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

    // Ajouter les infos de limit dans la request pour utilisation ultérieure
    request.subscriptionLimit = limitCheck;

    return true;
  }
}
```

---

## 💳 Étape 6 : Créer le Service Stripe

### Fichier : `src/stripe/stripe.service.ts`

```typescript
import { Injectable, BadRequestException, Logger } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import Stripe from 'stripe';
import { SubscriptionType } from '../subscription/subscription.schema';

@Injectable()
export class StripeService {
  private readonly logger = new Logger(StripeService.name);
  private stripe: Stripe;

  constructor(private configService: ConfigService) {
    const secretKey = this.configService.get<string>('STRIPE_SECRET_KEY');
    if (!secretKey) {
      throw new Error('STRIPE_SECRET_KEY is not configured');
    }
    this.stripe = new Stripe(secretKey, {
      apiVersion: '2023-10-16',
    });
  }

  /**
   * Récupère ou crée un client Stripe
   */
  async getOrCreateCustomer(userId: string, email: string, name: string): Promise<Stripe.Customer> {
    const existingCustomers = await this.stripe.customers.list({
      email,
      limit: 1,
    });

    if (existingCustomers.data.length > 0) {
      return existingCustomers.data[0];
    }

    return this.stripe.customers.create({
      email,
      name,
      metadata: { userId },
    });
  }

  /**
   * Crée ou met à jour une subscription Stripe
   */
  async createOrUpdateSubscription(
    userId: string,
    type: SubscriptionType,
    paymentMethodId: string,
    customerEmail?: string,
    customerName?: string,
  ): Promise<Stripe.Subscription> {
    const priceId = this.getPriceIdForSubscriptionType(type);
    
    if (!priceId) {
      throw new BadRequestException(`Type de subscription invalide: ${type}`);
    }

    const customer = await this.getOrCreateCustomer(
      userId,
      customerEmail || `${userId}@example.com`,
      customerName || `User ${userId}`,
    );

    await this.stripe.paymentMethods.attach(paymentMethodId, {
      customer: customer.id,
    });

    await this.stripe.customers.update(customer.id, {
      invoice_settings: {
        default_payment_method: paymentMethodId,
      },
    });

    const subscription = await this.stripe.subscriptions.create({
      customer: customer.id,
      items: [{ price: priceId }],
      payment_behavior: 'default_incomplete',
      payment_settings: { save_default_payment_method: 'on_subscription' },
      expand: ['latest_invoice.payment_intent'],
      metadata: {
        userId,
        subscriptionType: type,
      },
    });

    this.logger.log(`Subscription created for user ${userId}: ${subscription.id}`);
    return subscription;
  }

  /**
   * Annule une subscription Stripe
   */
  async cancelSubscription(subscriptionId: string): Promise<Stripe.Subscription> {
    return this.stripe.subscriptions.cancel(subscriptionId);
  }

  /**
   * Retourne le Price ID Stripe selon le type de subscription
   */
  private getPriceIdForSubscriptionType(type: SubscriptionType): string | null {
    const priceIds = {
      [SubscriptionType.PREMIUM_NORMAL]: this.configService.get<string>('STRIPE_PRICE_PREMIUM_NORMAL'),
      [SubscriptionType.PREMIUM_GOLD]: this.configService.get<string>('STRIPE_PRICE_PREMIUM_GOLD'),
      [SubscriptionType.PREMIUM_PLATINUM]: this.configService.get<string>('STRIPE_PRICE_PREMIUM_PLATINUM'),
    };

    return priceIds[type] || null;
  }
}
```

---

## 🔄 Étape 7 : Modifier le Service Activities

### Fichier : `src/activities/activities.service.ts`

```typescript
import { Injectable, ForbiddenException } from '@nestjs/common';
import { SubscriptionService } from '../subscription/subscription.service';

@Injectable()
export class ActivitiesService {
  constructor(
    // ... autres dépendances
    private subscriptionService: SubscriptionService,
  ) {}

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
}
```

---

## 🎯 Étape 8 : Modifier le Controller Activities

### Fichier : `src/activities/activities.controller.ts`

```typescript
import { UseGuards } from '@nestjs/common';
import { SubscriptionLimitGuard } from '../subscription/subscription.guard';

@Controller('activities')
export class ActivitiesController {
  @Post()
  @UseGuards(JwtAuthGuard, SubscriptionLimitGuard) // Ajouter le guard
  async createActivity(@Request() req, @Body() createActivityDto: CreateActivityDto) {
    return this.activitiesService.createActivity(req.user.userId, createActivityDto);
  }
}
```

---

## 📦 Étape 9 : Créer les Modules

### Fichier : `src/subscription/subscription.module.ts`

```typescript
import { Module } from '@nestjs/common';
import { MongooseModule } from '@nestjs/mongoose';
import { SubscriptionController } from './subscription.controller';
import { SubscriptionService } from './subscription.service';
import { Subscription, SubscriptionSchema } from './subscription.schema';
import { StripeModule } from '../stripe/stripe.module';
import { UsersModule } from '../users/users.module';

@Module({
  imports: [
    MongooseModule.forFeature([
      { name: Subscription.name, schema: SubscriptionSchema },
    ]),
    StripeModule,
    UsersModule,
  ],
  controllers: [SubscriptionController],
  providers: [SubscriptionService],
  exports: [SubscriptionService],
})
export class SubscriptionModule {}
```

### Fichier : `src/stripe/stripe.module.ts`

```typescript
import { Module } from '@nestjs/common';
import { ConfigModule } from '@nestjs/config';
import { StripeService } from './stripe.service';

@Module({
  imports: [ConfigModule],
  providers: [StripeService],
  exports: [StripeService],
})
export class StripeModule {}
```

---

## ⚙️ Étape 10 : Configuration

### Fichier : `.env`

```env
# Stripe Configuration
STRIPE_SECRET_KEY=sk_test_...
STRIPE_PUBLISHABLE_KEY=pk_test_...
STRIPE_WEBHOOK_SECRET=whsec_...

# Stripe Price IDs (créer dans Stripe Dashboard)
STRIPE_PRICE_PREMIUM_NORMAL=price_...
STRIPE_PRICE_PREMIUM_GOLD=price_...
STRIPE_PRICE_PREMIUM_PLATINUM=price_...
```

### Fichier : `src/app.module.ts`

```typescript
import { SubscriptionModule } from './subscription/subscription.module';
import { StripeModule } from './stripe/stripe.module';

@Module({
  imports: [
    // ... autres modules
    SubscriptionModule,
    StripeModule,
  ],
})
export class AppModule {}
```

---

## 📦 Étape 11 : Installation des Dépendances

```bash
npm install stripe @nestjs/config
npm install --save-dev @types/stripe
```

---

## 🧪 Étape 12 : Tests

### Test 1 : Vérifier les limites

```bash
# GET /subscriptions/check-limit
curl -X GET http://localhost:3000/subscriptions/check-limit \
  -H "Authorization: Bearer <token>"
```

**Réponse attendue :**
```json
{
  "canCreate": true,
  "activitiesUsed": 0,
  "activitiesLimit": 1,
  "activitiesRemaining": 1,
  "subscriptionType": "free",
  "freeActivitiesRemaining": 1
}
```

### Test 2 : Récupérer les plans

```bash
# GET /subscriptions/plans
curl -X GET http://localhost:3000/subscriptions/plans \
  -H "Authorization: Bearer <token>"
```

### Test 3 : Créer une activité (devrait vérifier les limites)

```bash
# POST /activities
curl -X POST http://localhost:3000/activities \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{
    "sportType": "Football",
    "title": "Match de foot",
    "location": "Stade",
    "date": "2025-01-15",
    "time": "2025-01-15T18:00:00Z",
    "participants": 10,
    "level": "Beginner",
    "visibility": "public"
  }'
```

---

## ✅ Checklist Finale

- [ ] Schéma Subscription créé
- [ ] DTOs créés
- [ ] Service Subscription implémenté
- [ ] Controller Subscription créé
- [ ] Guard créé
- [ ] Service Stripe implémenté
- [ ] Activities Service modifié
- [ ] Activities Controller modifié (guard ajouté)
- [ ] Modules créés et ajoutés dans app.module.ts
- [ ] Variables d'environnement configurées
- [ ] Dépendances installées
- [ ] Tests effectués

---

## 🎉 Résultat

Votre backend est maintenant prêt avec :
- ✅ Vérification automatique des limites
- ✅ Gestion des abonnements
- ✅ Intégration Stripe
- ✅ Réinitialisation automatique mensuelle

**Le système est opérationnel ! 🚀**

