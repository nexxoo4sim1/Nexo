# 🔧 Guide Backend - Étape par Étape

## 📋 Vue d'Ensemble

Ce guide vous accompagne **étape par étape** pour implémenter tous les endpoints backend du système premium.

---

## 🎯 Objectif

Implémenter les endpoints suivants dans l'ordre :
1. Analytics Endpoint
2. Payment History Endpoint
3. Notifications System
4. Monthly Reports
5. Recommendations

---

## 📦 Structure du Projet

```
backend/src/
├── subscription/
│   ├── dto/                    # Data Transfer Objects
│   ├── schemas/                # MongoDB Schemas
│   ├── services/               # Business Logic
│   ├── subscription.service.ts # Service principal
│   ├── subscription.controller.ts # Controllers
│   └── subscription.module.ts  # Module NestJS
└── stripe/
    └── stripe.service.ts       # Service Stripe
```

---

## 🚀 ÉTAPE 1 : Analytics Endpoint

### Objectif
Créer un endpoint qui retourne toutes les statistiques détaillées pour un coach premium.

### 1.1 Créer le DTO

**Fichier :** `src/subscription/dto/subscription-analytics.dto.ts`

```typescript
import { IsNumber, IsString, IsOptional, IsArray, ValidateNested } from 'class-validator';
import { Type } from 'class-transformer';

export class ChartDataPointDto {
    @IsString()
    month: string;

    @IsNumber()
    count: number;
}

export class RevenueChartDataPointDto {
    @IsString()
    month: string;

    @IsNumber()
    amount: number;
}

export class ChartDataDto {
    @IsArray()
    @ValidateNested({ each: true })
    @Type(() => ChartDataPointDto)
    activitiesByMonth: ChartDataPointDto[];

    @IsArray()
    @ValidateNested({ each: true })
    @Type(() => RevenueChartDataPointDto)
    revenueByMonth: RevenueChartDataPointDto[];

    @IsArray()
    @ValidateNested({ each: true })
    @Type(() => ChartDataPointDto)
    participantsByMonth: ChartDataPointDto[];
}

export class TopActivityDto {
    @IsString()
    activityId: string;

    @IsString()
    title: string;

    @IsNumber()
    participants: number;

    @IsNumber()
    revenue: number;

    @IsString()
    date: string;
}

export class SubscriptionAnalyticsDto {
    @IsNumber()
    totalActivitiesCreated: number;

    @IsNumber()
    activitiesThisMonth: number;

    @IsNumber()
    activitiesLastMonth: number;

    @IsNumber()
    averageActivitiesPerMonth: number;

    @IsNumber()
    totalParticipants: number;

    @IsNumber()
    averageParticipantsPerActivity: number;

    @IsNumber()
    revenueGenerated: number;

    @IsNumber()
    averageRevenuePerActivity: number;

    @IsNumber()
    fillRate: number;

    @IsString()
    currentPlan: string;

    @IsString()
    planStartDate: string;

    @IsOptional()
    @IsNumber()
    daysUntilRenewal?: number;

    @ValidateNested()
    @Type(() => ChartDataDto)
    chartData: ChartDataDto;

    @IsArray()
    @ValidateNested({ each: true })
    @Type(() => TopActivityDto)
    topActivities: TopActivityDto[];
}
```

**Action :** Créer ce fichier dans votre projet backend.

---

### 1.2 Modifier le SubscriptionService

**Fichier :** `src/subscription/subscription.service.ts`

#### A. Ajouter les imports

```typescript
// En haut du fichier, ajouter :
import { SubscriptionAnalyticsDto, ChartDataDto } from './dto/subscription-analytics.dto';
import { NotFoundException } from '@nestjs/common';
```

#### B. Vérifier que ActivityModel est injecté

Dans le constructor, vérifier que vous avez :
```typescript
constructor(
    @InjectModel(Subscription.name)
    private subscriptionModel: Model<SubscriptionDocument>,
    @InjectModel(Activity.name) // Vérifier que ceci existe
    private activityModel: Model<ActivityDocument>, // Vérifier que ceci existe
    // ... autres dépendances
) {}
```

#### C. Ajouter les méthodes

```typescript
/**
 * Récupère les analytics détaillées pour un coach premium
 */
async getSubscriptionAnalytics(userId: string): Promise<SubscriptionAnalyticsDto> {
    const subscription = await this.getUserSubscription(userId);
    if (!subscription) {
        throw new NotFoundException('No active subscription found');
    }

    // Récupérer toutes les activités du coach
    const activities = await this.activityModel.find({
        creator: userId,
        createdAt: { $gte: subscription.startDate }
    }).populate('participantsList', 'name').exec();

    // Calculer les périodes
    const now = new Date();
    const startOfMonth = new Date(now.getFullYear(), now.getMonth(), 1);
    const startOfLastMonth = new Date(now.getFullYear(), now.getMonth() - 1, 1);
    const endOfLastMonth = new Date(now.getFullYear(), now.getMonth(), 0, 23, 59, 59);

    // Filtrer les activités
    const activitiesThisMonth = activities.filter(a => 
        a.createdAt >= startOfMonth
    );
    const activitiesLastMonth = activities.filter(a => 
        a.createdAt >= startOfLastMonth && a.createdAt <= endOfLastMonth
    );

    // Calculer les revenus
    const revenueGenerated = activities.reduce((sum, activity) => {
        const price = activity.price || 0;
        const participants = activity.participantsList?.length || 0;
        return sum + (price * participants);
    }, 0);

    // Calculer le taux de remplissage
    const totalSpots = activities.reduce((sum, a) => sum + (a.participants || 0), 0);
    const totalParticipants = activities.reduce((sum, a) => 
        sum + (a.participantsList?.length || 0), 0);
    const fillRate = totalSpots > 0 ? (totalParticipants / totalSpots) * 100 : 0;

    // Générer les données de graphiques
    const chartData = this.generateChartData(activities, subscription.startDate);

    // Top 5 activités par revenus
    const topActivities = activities
        .map(a => ({
            activityId: a._id.toString(),
            title: a.title,
            participants: a.participantsList?.length || 0,
            revenue: (a.price || 0) * (a.participantsList?.length || 0),
            date: a.createdAt.toISOString()
        }))
        .sort((a, b) => b.revenue - a.revenue)
        .slice(0, 5);

    // Calculer la moyenne par mois
    const monthsSinceStart = Math.max(1, Math.ceil(
        (now.getTime() - subscription.startDate.getTime()) / (1000 * 60 * 60 * 24 * 30)
    ));
    const averageActivitiesPerMonth = Math.round(
        (activities.length / monthsSinceStart) * 100
    ) / 100;

    return {
        totalActivitiesCreated: activities.length,
        activitiesThisMonth: activitiesThisMonth.length,
        activitiesLastMonth: activitiesLastMonth.length,
        averageActivitiesPerMonth,
        totalParticipants,
        averageParticipantsPerActivity: activities.length > 0 
            ? Math.round((totalParticipants / activities.length) * 100) / 100
            : 0,
        revenueGenerated: Math.round(revenueGenerated * 100) / 100,
        averageRevenuePerActivity: activities.length > 0 
            ? Math.round((revenueGenerated / activities.length) * 100) / 100
            : 0,
        fillRate: Math.round(fillRate * 100) / 100,
        currentPlan: subscription.type,
        planStartDate: subscription.startDate.toISOString(),
        daysUntilRenewal: subscription.nextBillingDate 
            ? Math.ceil((subscription.nextBillingDate.getTime() - now.getTime()) / (1000 * 60 * 60 * 24))
            : undefined,
        chartData,
        topActivities
    };
}

/**
 * Génère les données pour les graphiques (6 derniers mois)
 */
private generateChartData(activities: any[], startDate: Date): ChartDataDto {
    const sixMonthsAgo = new Date();
    sixMonthsAgo.setMonth(sixMonthsAgo.getMonth() - 6);

    const activitiesByMonth: { [key: string]: number } = {};
    const revenueByMonth: { [key: string]: number } = {};
    const participantsByMonth: { [key: string]: number } = {};

    activities
        .filter(a => a.createdAt >= sixMonthsAgo)
        .forEach(activity => {
            const month = activity.createdAt.toISOString().substring(0, 7); // YYYY-MM
            
            activitiesByMonth[month] = (activitiesByMonth[month] || 0) + 1;
            
            const revenue = (activity.price || 0) * (activity.participantsList?.length || 0);
            revenueByMonth[month] = (revenueByMonth[month] || 0) + revenue;
            
            const participants = activity.participantsList?.length || 0;
            participantsByMonth[month] = (participantsByMonth[month] || 0) + participants;
        });

    return {
        activitiesByMonth: Object.entries(activitiesByMonth)
            .map(([month, count]) => ({ month, count }))
            .sort((a, b) => a.month.localeCompare(b.month)),
        revenueByMonth: Object.entries(revenueByMonth)
            .map(([month, amount]) => ({ month, amount: Math.round(amount * 100) / 100 }))
            .sort((a, b) => a.month.localeCompare(b.month)),
        participantsByMonth: Object.entries(participantsByMonth)
            .map(([month, count]) => ({ month, count }))
            .sort((a, b) => a.month.localeCompare(b.month))
    };
}
```

**Action :** Copier ces méthodes dans votre `subscription.service.ts`.

---

### 1.3 Ajouter l'Endpoint dans le Controller

**Fichier :** `src/subscription/subscription.controller.ts`

```typescript
// En haut du fichier, ajouter :
import { SubscriptionAnalyticsDto } from './dto/subscription-analytics.dto';

// Dans la classe SubscriptionController, ajouter :

/**
 * GET /subscriptions/analytics
 * Récupère les statistiques détaillées pour un coach premium
 */
@Get('analytics')
@UseGuards(JwtAuthGuard)
async getAnalytics(@Request() req): Promise<SubscriptionAnalyticsDto> {
    return this.subscriptionService.getSubscriptionAnalytics(req.user.userId);
}
```

**Action :** Ajouter cet endpoint dans votre controller.

---

### 1.4 Tester

```bash
# Tester avec curl
curl -X GET http://localhost:3000/subscriptions/analytics \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -H "Content-Type: application/json"

# Réponse attendue :
# {
#   "totalActivitiesCreated": 25,
#   "activitiesThisMonth": 4,
#   "revenueGenerated": 1250.50,
#   ...
# }
```

**Action :** Tester l'endpoint et vérifier qu'il retourne les données.

---

## 🚀 ÉTAPE 2 : Payment History Endpoint

### 2.1 Créer le DTO

**Fichier :** `src/subscription/dto/payment-history.dto.ts`

```typescript
import { IsString, IsNumber, IsArray, IsOptional, ValidateNested } from 'class-validator';
import { Type } from 'class-transformer';

export class PaymentDto {
    @IsString()
    id: string;

    @IsString()
    date: string;

    @IsNumber()
    amount: number;

    @IsString()
    currency: string;

    @IsString()
    plan: string;

    @IsString()
    status: string; // 'success' | 'failed' | 'pending' | 'refunded'

    @IsOptional()
    @IsString()
    invoiceUrl?: string;

    @IsOptional()
    @IsString()
    stripeInvoiceId?: string;
}

export class PaymentHistoryDto {
    @IsArray()
    @ValidateNested({ each: true })
    @Type(() => PaymentDto)
    payments: PaymentDto[];

    @IsNumber()
    totalPaid: number;

    @IsOptional()
    @IsString()
    nextPaymentDate?: string;

    @IsOptional()
    @IsNumber()
    nextPaymentAmount?: number;
}
```

**Action :** Créer ce fichier.

---

### 2.2 Améliorer StripeService

**Fichier :** `src/stripe/stripe.service.ts`

```typescript
// Ajouter ces méthodes dans la classe StripeService

/**
 * Récupère toutes les factures d'un client Stripe
 */
async getCustomerInvoices(customerId: string): Promise<Stripe.Invoice[]> {
    try {
        const invoices = await this.stripe.invoices.list({
            customer: customerId,
            limit: 100
        });
        return invoices.data;
    } catch (error) {
        this.logger.error(`Error fetching invoices for customer ${customerId}:`, error);
        return [];
    }
}

/**
 * Récupère une facture spécifique
 */
async getInvoice(invoiceId: string): Promise<Stripe.Invoice> {
    return this.stripe.invoices.retrieve(invoiceId);
}
```

**Action :** Ajouter ces méthodes dans votre StripeService.

---

### 2.3 Ajouter la Méthode dans SubscriptionService

**Fichier :** `src/subscription/subscription.service.ts`

```typescript
// Ajouter cet import
import { PaymentHistoryDto, PaymentDto } from './dto/payment-history.dto';

// Ajouter cette méthode dans la classe SubscriptionService

/**
 * Récupère l'historique complet des paiements
 */
async getPaymentHistory(userId: string): Promise<PaymentHistoryDto> {
    const subscription = await this.getUserSubscription(userId);
    if (!subscription || !subscription.stripeCustomerId) {
        return {
            payments: [],
            totalPaid: 0
        };
    }

    // Récupérer les invoices depuis Stripe
    const invoices = await this.stripeService.getCustomerInvoices(
        subscription.stripeCustomerId
    );

    const payments: PaymentDto[] = invoices.map(invoice => ({
        id: invoice.id,
        date: new Date(invoice.created * 1000).toISOString(),
        amount: invoice.amount_paid / 100, // Convertir de centimes
        currency: invoice.currency.toUpperCase(),
        plan: subscription.type,
        status: this.mapStripeStatus(invoice.status),
        invoiceUrl: invoice.hosted_invoice_url || undefined,
        stripeInvoiceId: invoice.id
    }));

    const totalPaid = payments
        .filter(p => p.status === 'success')
        .reduce((sum, p) => sum + p.amount, 0);

    return {
        payments,
        totalPaid: Math.round(totalPaid * 100) / 100,
        nextPaymentDate: subscription.nextBillingDate?.toISOString(),
        nextPaymentAmount: subscription.monthlyPrice
    };
}

/**
 * Mappe le statut Stripe vers notre format
 */
private mapStripeStatus(status: string): 'success' | 'failed' | 'pending' | 'refunded' {
    switch (status) {
        case 'paid':
            return 'success';
        case 'open':
            return 'pending';
        case 'void':
            return 'failed';
        case 'uncollectible':
            return 'failed';
        default:
            return 'pending';
    }
}
```

**Action :** Ajouter cette méthode dans votre service.

---

### 2.4 Ajouter l'Endpoint dans le Controller

**Fichier :** `src/subscription/subscription.controller.ts`

```typescript
// Ajouter cet import
import { PaymentHistoryDto } from './dto/payment-history.dto';

// Ajouter cette méthode dans la classe SubscriptionController

/**
 * GET /subscriptions/payment-history
 * Récupère l'historique complet des paiements
 */
@Get('payment-history')
@UseGuards(JwtAuthGuard)
async getPaymentHistory(@Request() req): Promise<PaymentHistoryDto> {
    return this.subscriptionService.getPaymentHistory(req.user.userId);
}
```

**Action :** Ajouter cet endpoint.

---

## 🚀 ÉTAPE 3 : Notifications Automatiques

### 3.1 Installer les Dépendances

```bash
npm install @nestjs/schedule
```

**Action :** Installer la dépendance.

---

### 3.2 Créer le Schéma MongoDB

**Fichier :** `src/subscription/schemas/subscription-notification.schema.ts`

```typescript
import { Prop, Schema, SchemaFactory } from '@nestjs/mongoose';
import { Document, Types } from 'mongoose';

export type SubscriptionNotificationDocument = SubscriptionNotification & Document;

@Schema({ timestamps: true })
export class SubscriptionNotification {
    @Prop({ type: Types.ObjectId, ref: 'User', required: true, index: true })
    userId: Types.ObjectId;

    @Prop({ required: true })
    type: string;

    @Prop({ required: true })
    title: string;

    @Prop({ required: true })
    message: string;

    @Prop({ default: false })
    isRead: boolean;

    @Prop()
    actionUrl?: string;

    @Prop({ type: Object })
    metadata?: Record<string, any>;
}

export const SubscriptionNotificationSchema = SchemaFactory.createForClass(SubscriptionNotification);
SubscriptionNotificationSchema.index({ userId: 1, isRead: 1 });
```

**Action :** Créer ce fichier.

---

### 3.3 Créer le Service de Notifications

**Fichier :** `src/subscription/services/subscription-notification.service.ts`

```typescript
import { Injectable, Logger } from '@nestjs/common';
import { InjectModel } from '@nestjs/mongoose';
import { Model, Types } from 'mongoose';
import { SubscriptionNotification, SubscriptionNotificationDocument } from '../schemas/subscription-notification.schema';

@Injectable()
export class SubscriptionNotificationService {
    private readonly logger = new Logger(SubscriptionNotificationService.name);

    constructor(
        @InjectModel(SubscriptionNotification.name)
        private notificationModel: Model<SubscriptionNotificationDocument>
    ) {}

    async sendLimitWarningNotification(userId: string, percentage: number) {
        const messages = {
            80: "You've used 80% of your monthly activity limit. Consider upgrading!",
            90: "You've used 90% of your monthly activity limit. Upgrade now!",
            100: "You've reached your monthly activity limit. Upgrade to create more activities!"
        };

        await this.createNotification({
            userId: new Types.ObjectId(userId),
            type: 'limit_warning',
            title: 'Activity Limit Warning',
            message: messages[percentage] || messages[100],
            actionUrl: '/premium'
        });

        this.logger.log(`Limit warning sent to user ${userId}: ${percentage}%`);
    }

    async sendRenewalReminder(userId: string, daysUntilRenewal: number) {
        await this.createNotification({
            userId: new Types.ObjectId(userId),
            type: 'renewal_reminder',
            title: 'Subscription Renewal',
            message: `Your subscription will renew in ${daysUntilRenewal} days.`
        });
    }

    async sendPaymentSuccessNotification(userId: string, amount: number, plan: string) {
        await this.createNotification({
            userId: new Types.ObjectId(userId),
            type: 'payment_success',
            title: 'Payment Successful',
            message: `Your ${plan} subscription has been activated! Amount: €${amount}`,
            actionUrl: '/subscription'
        });
    }

    async sendPaymentFailedNotification(userId: string) {
        await this.createNotification({
            userId: new Types.ObjectId(userId),
            type: 'payment_failed',
            title: 'Payment Failed',
            message: 'Your subscription payment failed. Please update your payment method.',
            actionUrl: '/billing'
        });
    }

    private async createNotification(notification: Partial<SubscriptionNotification>) {
        const notif = new this.notificationModel(notification);
        return notif.save();
    }

    async getUserNotifications(userId: string, limit: number = 50) {
        return this.notificationModel.find({ userId: new Types.ObjectId(userId) })
            .sort({ createdAt: -1 })
            .limit(limit)
            .exec();
    }

    async markAsRead(notificationId: string, userId: string) {
        return this.notificationModel.updateOne(
            { _id: notificationId, userId: new Types.ObjectId(userId) },
            { isRead: true }
        ).exec();
    }
}
```

**Action :** Créer ce fichier.

---

### 3.4 Créer le Scheduler (Cron Jobs)

**Fichier :** `src/subscription/subscription.scheduler.ts`

```typescript
import { Injectable } from '@nestjs/common';
import { Cron, CronExpression } from '@nestjs/schedule';
import { SubscriptionNotificationService } from './services/subscription-notification.service';
import { InjectModel } from '@nestjs/mongoose';
import { Model } from 'mongoose';
import { Subscription, SubscriptionDocument, SubscriptionStatus } from './subscription.schema';

@Injectable()
export class SubscriptionScheduler {
    constructor(
        private notificationService: SubscriptionNotificationService,
        @InjectModel(Subscription.name)
        private subscriptionModel: Model<SubscriptionDocument>
    ) {}

    @Cron(CronExpression.EVERY_DAY_AT_9AM)
    async handleDailyNotifications() {
        const subscriptions = await this.subscriptionModel.find({
            status: SubscriptionStatus.ACTIVE
        }).exec();

        for (const subscription of subscriptions) {
            const limit = this.getActivityLimit(subscription.type);
            
            if (limit > 0 && limit !== -1) {
                const percentage = (subscription.activitiesUsedThisMonth / limit) * 100;
                
                if (percentage >= 80 && percentage < 90) {
                    await this.notificationService.sendLimitWarningNotification(
                        subscription.userId.toString(),
                        80
                    );
                } else if (percentage >= 90 && percentage < 100) {
                    await this.notificationService.sendLimitWarningNotification(
                        subscription.userId.toString(),
                        90
                    );
                }
            }

            if (subscription.nextBillingDate) {
                const daysUntilRenewal = Math.ceil(
                    (subscription.nextBillingDate.getTime() - new Date().getTime()) / 
                    (1000 * 60 * 60 * 24)
                );

                if (daysUntilRenewal === 7 || daysUntilRenewal === 3 || daysUntilRenewal === 1) {
                    await this.notificationService.sendRenewalReminder(
                        subscription.userId.toString(),
                        daysUntilRenewal
                    );
                }
            }
        }
    }

    private getActivityLimit(type: string): number {
        switch (type) {
            case 'free': return 1;
            case 'premium_normal': return 5;
            case 'premium_gold':
            case 'premium_platinum': return -1;
            default: return 0;
        }
    }
}
```

**Action :** Créer ce fichier.

---

### 3.5 Configurer le Module

**Fichier :** `src/subscription/subscription.module.ts`

```typescript
import { Module } from '@nestjs/common';
import { ScheduleModule } from '@nestjs/schedule'; // AJOUTER
import { MongooseModule } from '@nestjs/mongoose';
import { Subscription, SubscriptionSchema } from './subscription.schema';
import { SubscriptionNotification, SubscriptionNotificationSchema } from './schemas/subscription-notification.schema'; // AJOUTER
import { SubscriptionController } from './subscription.controller';
import { SubscriptionService } from './subscription.service';
import { SubscriptionNotificationService } from './services/subscription-notification.service'; // AJOUTER
import { SubscriptionScheduler } from './subscription.scheduler'; // AJOUTER
import { StripeModule } from '../stripe/stripe.module';

@Module({
    imports: [
        MongooseModule.forFeature([
            { name: Subscription.name, schema: SubscriptionSchema },
            { name: SubscriptionNotification.name, schema: SubscriptionNotificationSchema } // AJOUTER
        ]),
        ScheduleModule.forRoot(), // AJOUTER pour les cron jobs
        StripeModule
    ],
    controllers: [SubscriptionController],
    providers: [
        SubscriptionService,
        SubscriptionNotificationService, // AJOUTER
        SubscriptionScheduler // AJOUTER
    ],
    exports: [SubscriptionService]
})
export class SubscriptionModule {}
```

**Action :** Modifier votre module.

---

### 3.6 Ajouter les Endpoints de Notifications

**Fichier :** `src/subscription/subscription.controller.ts`

```typescript
// Ajouter dans le constructor
constructor(
    private readonly subscriptionService: SubscriptionService,
    private readonly notificationService: SubscriptionNotificationService // AJOUTER
) {}

// Ajouter ces endpoints :

/**
 * GET /subscriptions/notifications
 */
@Get('notifications')
@UseGuards(JwtAuthGuard)
async getNotifications(
    @Request() req,
    @Query('limit') limit: number = 50
) {
    const notifications = await this.notificationService.getUserNotifications(
        req.user.userId,
        limit
    );
    
    return notifications.map(n => ({
        id: n._id.toString(),
        type: n.type,
        title: n.title,
        message: n.message,
        isRead: n.isRead,
        actionUrl: n.actionUrl,
        createdAt: n.createdAt.toISOString()
    }));
}

/**
 * PATCH /subscriptions/notifications/:id/read
 */
@Patch('notifications/:id/read')
@UseGuards(JwtAuthGuard)
async markNotificationAsRead(
    @Param('id') id: string,
    @Request() req
) {
    await this.notificationService.markAsRead(id, req.user.userId);
    return { message: 'Notification marked as read' };
}
```

**Action :** Ajouter ces endpoints.

---

## ✅ Checklist Finale

### Étape 1 : Analytics
- [ ] DTO créé
- [ ] Méthode ajoutée dans service
- [ ] Endpoint ajouté dans controller
- [ ] Testé avec Postman

### Étape 2 : Payment History
- [ ] DTO créé
- [ ] StripeService amélioré
- [ ] Méthode ajoutée dans service
- [ ] Endpoint ajouté dans controller
- [ ] Testé avec Postman

### Étape 3 : Notifications
- [ ] Dépendance installée (`@nestjs/schedule`)
- [ ] Schéma créé
- [ ] Service créé
- [ ] Scheduler créé
- [ ] Module configuré
- [ ] Endpoints ajoutés
- [ ] Testé

---

## 🐛 Problèmes Courants

### Erreur : "Cannot find module '@nestjs/schedule'"
**Solution :** `npm install @nestjs/schedule`

### Erreur : "ActivityModel is not defined"
**Solution :** Vérifier que ActivityModel est injecté dans SubscriptionService

### Erreur : "stripeService is not defined"
**Solution :** Vérifier que StripeService est importé dans SubscriptionModule

---

## 🧪 Tests avec Postman

### 1. Analytics

```
GET http://localhost:3000/subscriptions/analytics
Headers:
  Authorization: Bearer YOUR_TOKEN
```

### 2. Payment History

```
GET http://localhost:3000/subscriptions/payment-history
Headers:
  Authorization: Bearer YOUR_TOKEN
```

### 3. Notifications

```
GET http://localhost:3000/subscriptions/notifications
Headers:
  Authorization: Bearer YOUR_TOKEN
```

---

## 📝 Notes Importantes

1. **Vérifier les imports** : Assurez-vous que tous les imports sont corrects
2. **Tester un par un** : Implémentez et testez chaque endpoint avant de passer au suivant
3. **Logs** : Utilisez `console.log()` ou le logger pour déboguer
4. **Erreurs** : Lisez bien les messages d'erreur, ils indiquent souvent le problème

---

## 🎯 Prochaines Étapes

Après avoir terminé ces 3 étapes :

1. ✅ Analytics
2. ✅ Payment History
3. ✅ Notifications

Vous pouvez continuer avec :
- Monthly Reports
- Recommendations
- Payment Method Update

---

## 📚 Référence

Pour plus de détails, consultez :
- `BACKEND_AMELIORATIONS_COMPLETE_IMPLEMENTATION.md` - Code complet
- `BACKEND_COACH_PERMISSIONS_PREMIUM_GUIDE.md` - Guide original

---

**Suivez les étapes une par une et testez chaque endpoint ! 🚀**

