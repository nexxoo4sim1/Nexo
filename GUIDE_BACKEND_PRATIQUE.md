# 🔧 Guide Backend Pratique - Implémentation Premium

## 📋 Vue d'Ensemble

Ce guide vous accompagne **étape par étape** pour implémenter tous les endpoints backend nécessaires au système premium.

---

## 🎯 Objectifs

Implémenter les endpoints suivants :
1. ✅ Analytics - Statistiques détaillées
2. ✅ Payment History - Historique des paiements
3. ✅ Notifications - Notifications automatiques
4. ✅ Reports - Rapports mensuels
5. ✅ Recommendations - Recommandations intelligentes

---

## 📦 Structure des Fichiers à Créer

```
backend/src/subscription/
├── dto/
│   ├── subscription-analytics.dto.ts
│   ├── payment-history.dto.ts
│   ├── monthly-report.dto.ts
│   └── recommendations.dto.ts
├── schemas/
│   └── subscription-notification.schema.ts
├── services/
│   └── subscription-notification.service.ts
└── subscription.controller.ts (modifier)
```

---

## 🚀 Étape 1 : Analytics Endpoint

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

### 1.2 Ajouter la Méthode dans le Service

**Fichier :** `src/subscription/subscription.service.ts`

```typescript
// Ajouter ces imports en haut du fichier
import { SubscriptionAnalyticsDto, ChartDataDto, TopActivityDto } from './dto/subscription-analytics.dto';

// Ajouter cette méthode dans la classe SubscriptionService

/**
 * Récupère les analytics détaillées pour un coach premium
 */
async getSubscriptionAnalytics(userId: string): Promise<SubscriptionAnalyticsDto> {
    const subscription = await this.getUserSubscription(userId);
    if (!subscription) {
        throw new NotFoundException('No active subscription found');
    }

    // Récupérer toutes les activités du coach depuis le début de sa subscription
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

### 1.3 Ajouter l'Endpoint dans le Controller

**Fichier :** `src/subscription/subscription.controller.ts`

```typescript
// Ajouter cet import
import { SubscriptionAnalyticsDto } from './dto/subscription-analytics.dto';

// Ajouter cette méthode dans la classe SubscriptionController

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

### 1.4 Tester l'Endpoint

```bash
# Avec curl
curl -X GET http://localhost:3000/subscriptions/analytics \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"

# Avec Postman
GET http://localhost:3000/subscriptions/analytics
Headers:
  Authorization: Bearer YOUR_JWT_TOKEN
```

---

## 🚀 Étape 2 : Payment History Endpoint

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

---

## 🚀 Étape 3 : Notifications Automatiques

### 3.1 Créer le Schéma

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
    type: string; // 'limit_warning', 'renewal_reminder', 'payment_success', etc.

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

### 3.2 Créer le Service de Notifications

**Fichier :** `src/subscription/services/subscription-notification.service.ts`

```typescript
import { Injectable, Logger } from '@nestjs/common';
import { InjectModel } from '@nestjs/mongoose';
import { Model } from 'mongoose';
import { SubscriptionNotification, SubscriptionNotificationDocument } from '../schemas/subscription-notification.schema';

@Injectable()
export class SubscriptionNotificationService {
    private readonly logger = new Logger(SubscriptionNotificationService.name);

    constructor(
        @InjectModel(SubscriptionNotification.name)
        private notificationModel: Model<SubscriptionNotificationDocument>
    ) {}

    /**
     * Envoie une notification de limite atteinte
     */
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

    /**
     * Envoie une notification de renouvellement proche
     */
    async sendRenewalReminder(userId: string, daysUntilRenewal: number) {
        await this.createNotification({
            userId: new Types.ObjectId(userId),
            type: 'renewal_reminder',
            title: 'Subscription Renewal',
            message: `Your subscription will renew in ${daysUntilRenewal} days.`
        });

        this.logger.log(`Renewal reminder sent to user ${userId}`);
    }

    /**
     * Envoie une notification de paiement réussi
     */
    async sendPaymentSuccessNotification(userId: string, amount: number, plan: string) {
        await this.createNotification({
            userId: new Types.ObjectId(userId),
            type: 'payment_success',
            title: 'Payment Successful',
            message: `Your ${plan} subscription has been activated! Amount: €${amount}`,
            actionUrl: '/subscription'
        });
    }

    /**
     * Envoie une notification de paiement échoué
     */
    async sendPaymentFailedNotification(userId: string) {
        await this.createNotification({
            userId: new Types.ObjectId(userId),
            type: 'payment_failed',
            title: 'Payment Failed',
            message: 'Your subscription payment failed. Please update your payment method.',
            actionUrl: '/billing'
        });
    }

    /**
     * Crée une notification dans la base de données
     */
    private async createNotification(notification: Partial<SubscriptionNotification>) {
        const notif = new this.notificationModel(notification);
        return notif.save();
    }

    /**
     * Récupère les notifications d'un utilisateur
     */
    async getUserNotifications(userId: string, limit: number = 50) {
        return this.notificationModel.find({ userId: new Types.ObjectId(userId) })
            .sort({ createdAt: -1 })
            .limit(limit)
            .exec();
    }

    /**
     * Marque une notification comme lue
     */
    async markAsRead(notificationId: string, userId: string) {
        return this.notificationModel.updateOne(
            { _id: notificationId, userId: new Types.ObjectId(userId) },
            { isRead: true }
        ).exec();
    }
}

// N'oubliez pas d'importer Types
import { Types } from 'mongoose';
```

### 3.3 Créer le Scheduler (Cron Jobs)

**Fichier :** `src/subscription/subscription.scheduler.ts`

```typescript
import { Injectable } from '@nestjs/common';
import { Cron, CronExpression } from '@nestjs/schedule';
import { SubscriptionNotificationService } from './services/subscription-notification.service';
import { InjectModel } from '@nestjs/mongoose';
import { Model } from 'mongoose';
import { Subscription, SubscriptionDocument } from './subscription.schema';
import { SubscriptionStatus } from './subscription.schema';

@Injectable()
export class SubscriptionScheduler {
    constructor(
        private notificationService: SubscriptionNotificationService,
        @InjectModel(Subscription.name)
        private subscriptionModel: Model<SubscriptionDocument>
    ) {}

    /**
     * Vérifie chaque jour à 9h du matin
     */
    @Cron(CronExpression.EVERY_DAY_AT_9AM)
    async handleDailyNotifications() {
        // Récupérer toutes les subscriptions actives
        const subscriptions = await this.subscriptionModel.find({
            status: SubscriptionStatus.ACTIVE
        }).exec();

        for (const subscription of subscriptions) {
            // Vérifier les limites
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

            // Vérifier le renouvellement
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

    /**
     * Retourne la limite d'activités selon le type de subscription
     */
    private getActivityLimit(type: string): number {
        switch (type) {
            case 'free':
                return 1;
            case 'premium_normal':
                return 5;
            case 'premium_gold':
            case 'premium_platinum':
                return -1; // Illimité
            default:
                return 0;
        }
    }
}
```

### 3.4 Configurer le Module

**Fichier :** `src/subscription/subscription.module.ts`

```typescript
import { Module } from '@nestjs/common';
import { ScheduleModule } from '@nestjs/schedule'; // Ajouter cet import
import { MongooseModule } from '@nestjs/mongoose';

@Module({
    imports: [
        MongooseModule.forFeature([
            { name: Subscription.name, schema: SubscriptionSchema },
            { name: SubscriptionNotification.name, schema: SubscriptionNotificationSchema } // Ajouter
        ]),
        ScheduleModule.forRoot(), // Ajouter pour les cron jobs
        StripeModule
    ],
    controllers: [SubscriptionController],
    providers: [
        SubscriptionService,
        SubscriptionNotificationService, // Ajouter
        SubscriptionScheduler // Ajouter pour les cron jobs
    ],
    exports: [SubscriptionService]
})
export class SubscriptionModule {}
```

---

## 🚀 Étape 4 : Endpoints de Notifications

### 4.1 Créer le DTO

**Fichier :** `src/subscription/dto/notification.dto.ts`

```typescript
export class SubscriptionNotificationDto {
    id: string;
    type: string;
    title: string;
    message: string;
    isRead: boolean;
    actionUrl?: string;
    createdAt: string;
}
```

### 4.2 Ajouter les Endpoints dans le Controller

**Fichier :** `src/subscription/subscription.controller.ts`

```typescript
// Ajouter ces imports
import { SubscriptionNotificationService } from './services/subscription-notification.service';
import { SubscriptionNotificationDto } from './dto/notification.dto';

// Dans le constructor, ajouter :
constructor(
    private readonly subscriptionService: SubscriptionService,
    private readonly notificationService: SubscriptionNotificationService // Ajouter
) {}

// Ajouter ces endpoints :

/**
 * GET /subscriptions/notifications
 * Récupère les notifications de subscription
 */
@Get('notifications')
@UseGuards(JwtAuthGuard)
async getNotifications(
    @Request() req,
    @Query('limit') limit: number = 50
): Promise<SubscriptionNotificationDto[]> {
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
 * Marque une notification comme lue
 */
@Patch('notifications/:id/read')
@UseGuards(JwtAuthGuard)
async markNotificationAsRead(
    @Param('id') id: string,
    @Request() req
): Promise<{ message: string }> {
    await this.notificationService.markAsRead(id, req.user.userId);
    return { message: 'Notification marked as read' };
}
```

---

## 📦 Installation des Dépendances

```bash
# Pour les cron jobs
npm install @nestjs/schedule

# Pour les dates (si pas déjà installé)
npm install moment
```

---

## ✅ Checklist d'Implémentation

### Étape 1 : Analytics
- [ ] Créer `subscription-analytics.dto.ts`
- [ ] Ajouter méthode `getSubscriptionAnalytics()` dans service
- [ ] Ajouter méthode `generateChartData()` dans service
- [ ] Ajouter endpoint `GET /subscriptions/analytics` dans controller
- [ ] Tester avec Postman

### Étape 2 : Payment History
- [ ] Créer `payment-history.dto.ts`
- [ ] Ajouter méthodes dans StripeService
- [ ] Ajouter méthode `getPaymentHistory()` dans service
- [ ] Ajouter endpoint `GET /subscriptions/payment-history` dans controller
- [ ] Tester avec Postman

### Étape 3 : Notifications
- [ ] Créer schéma `subscription-notification.schema.ts`
- [ ] Créer service `subscription-notification.service.ts`
- [ ] Créer scheduler `subscription.scheduler.ts`
- [ ] Configurer `ScheduleModule` dans module
- [ ] Ajouter endpoints notifications dans controller
- [ ] Tester les cron jobs

---

## 🧪 Tests

### Tester Analytics

```bash
curl -X GET http://localhost:3000/subscriptions/analytics \
  -H "Authorization: Bearer YOUR_TOKEN" \
  -H "Content-Type: application/json"
```

### Tester Payment History

```bash
curl -X GET http://localhost:3000/subscriptions/payment-history \
  -H "Authorization: Bearer YOUR_TOKEN" \
  -H "Content-Type: application/json"
```

### Tester Notifications

```bash
curl -X GET http://localhost:3000/subscriptions/notifications \
  -H "Authorization: Bearer YOUR_TOKEN" \
  -H "Content-Type: application/json"
```

---

## 🐛 Problèmes Courants

### Erreur : "Cannot find module '@nestjs/schedule'"
**Solution :** `npm install @nestjs/schedule`

### Erreur : "activityModel is not defined"
**Solution :** Vérifier que `activityModel` est injecté dans le constructor du service

### Erreur : "stripeService is not defined"
**Solution :** Vérifier que `StripeService` est importé dans `SubscriptionModule`

---

## 📝 Notes Importantes

1. **ActivityModel** : Assurez-vous que le modèle Activity est accessible dans SubscriptionService
2. **StripeService** : Le service Stripe doit être dans le même module ou exporté
3. **Cron Jobs** : Les cron jobs ne fonctionnent que si l'application est en cours d'exécution
4. **Tests** : Testez chaque endpoint individuellement avant de passer au suivant

---

## 🎯 Prochaines Étapes

Après avoir implémenté les endpoints prioritaires :

1. ✅ Analytics
2. ✅ Payment History
3. ✅ Notifications

Passez aux endpoints suivants :
- Monthly Reports
- Recommendations
- Payment Method Update
- Promo Codes

---

**Tout le code est prêt ! Suivez les étapes une par une ! 🚀**

