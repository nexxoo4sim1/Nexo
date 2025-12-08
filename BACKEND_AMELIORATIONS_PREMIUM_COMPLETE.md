# 🔧 Backend - Améliorations Premium Complètes à Ajouter

## 📋 Vue d'Ensemble

Ce guide détaille **tous les endpoints et fonctionnalités backend** à ajouter pour rendre le système premium vraiment professionnel.

---

## 🎯 Endpoints à Ajouter dans le Backend

### 1. 📊 Analytics et Statistiques

#### GET `/subscriptions/analytics`

**Description :** Récupère les statistiques détaillées pour un coach premium

**Code complet :**

```typescript
// src/subscription/dto/subscription-analytics.dto.ts
export class SubscriptionAnalyticsDto {
    totalActivitiesCreated: number;
    activitiesThisMonth: number;
    activitiesLastMonth: number;
    averageActivitiesPerMonth: number;
    totalParticipants: number;
    averageParticipantsPerActivity: number;
    revenueGenerated: number;
    averageRevenuePerActivity: number;
    fillRate: number; // % de remplissage
    currentPlan: string;
    planStartDate: Date;
    daysUntilRenewal: number;
    chartData: {
        activitiesByMonth: Array<{
            month: string;
            count: number;
        }>;
        revenueByMonth: Array<{
            month: string;
            amount: number;
        }>;
        participantsByMonth: Array<{
            month: string;
            count: number;
        }>;
    };
    topActivities: Array<{
        activityId: string;
        title: string;
        participants: number;
        revenue: number;
        date: Date;
    }>;
}

// src/subscription/subscription.service.ts (ajouter)
async getSubscriptionAnalytics(userId: string): Promise<SubscriptionAnalyticsDto> {
    const subscription = await this.getUserSubscription(userId);
    if (!subscription) {
        throw new NotFoundException('No active subscription');
    }

    // Récupérer toutes les activités du coach
    const activities = await this.activityModel.find({
        creator: userId,
        createdAt: { $gte: subscription.startDate }
    }).exec();

    // Calculer les statistiques
    const now = new Date();
    const startOfMonth = new Date(now.getFullYear(), now.getMonth(), 1);
    const startOfLastMonth = new Date(now.getFullYear(), now.getMonth() - 1, 1);
    const endOfLastMonth = new Date(now.getFullYear(), now.getMonth(), 0);

    const activitiesThisMonth = activities.filter(a => a.createdAt >= startOfMonth);
    const activitiesLastMonth = activities.filter(a => 
        a.createdAt >= startOfLastMonth && a.createdAt <= endOfLastMonth
    );

    // Calculer les revenus (si prix défini)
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

    // Données pour les graphiques (6 derniers mois)
    const chartData = this.generateChartData(activities, subscription.startDate);

    // Top activités
    const topActivities = activities
        .map(a => ({
            activityId: a._id.toString(),
            title: a.title,
            participants: a.participantsList?.length || 0,
            revenue: (a.price || 0) * (a.participantsList?.length || 0),
            date: a.createdAt
        }))
        .sort((a, b) => b.revenue - a.revenue)
        .slice(0, 5);

    return {
        totalActivitiesCreated: activities.length,
        activitiesThisMonth: activitiesThisMonth.length,
        activitiesLastMonth: activitiesLastMonth.length,
        averageActivitiesPerMonth: this.calculateAveragePerMonth(
            activities.length,
            subscription.startDate
        ),
        totalParticipants,
        averageParticipantsPerActivity: activities.length > 0 
            ? totalParticipants / activities.length 
            : 0,
        revenueGenerated,
        averageRevenuePerActivity: activities.length > 0 
            ? revenueGenerated / activities.length 
            : 0,
        fillRate: Math.round(fillRate * 100) / 100,
        currentPlan: subscription.type,
        planStartDate: subscription.startDate,
        daysUntilRenewal: subscription.nextBillingDate 
            ? Math.ceil((subscription.nextBillingDate.getTime() - now.getTime()) / (1000 * 60 * 60 * 24))
            : null,
        chartData,
        topActivities
    };
}

private generateChartData(activities: any[], startDate: Date) {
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
            revenueByMonth[month] = (revenueByMonth[month] || 0) + 
                ((activity.price || 0) * (activity.participantsList?.length || 0));
            participantsByMonth[month] = (participantsByMonth[month] || 0) + 
                (activity.participantsList?.length || 0);
        });

    return {
        activitiesByMonth: Object.entries(activitiesByMonth).map(([month, count]) => ({
            month,
            count
        })),
        revenueByMonth: Object.entries(revenueByMonth).map(([month, amount]) => ({
            month,
            amount
        })),
        participantsByMonth: Object.entries(participantsByMonth).map(([month, count]) => ({
            month,
            count
        }))
    };
}

private calculateAveragePerMonth(total: number, startDate: Date): number {
    const months = Math.max(1, Math.ceil(
        (new Date().getTime() - startDate.getTime()) / (1000 * 60 * 60 * 24 * 30)
    ));
    return Math.round((total / months) * 100) / 100;
}

// src/subscription/subscription.controller.ts (ajouter)
@Get('analytics')
async getAnalytics(@Request() req): Promise<SubscriptionAnalyticsDto> {
    return this.subscriptionService.getSubscriptionAnalytics(req.user.userId);
}
```

---

### 2. 📄 Historique des Paiements

#### GET `/subscriptions/payment-history`

**Description :** Récupère l'historique complet des paiements

**Code complet :**

```typescript
// src/subscription/dto/payment-history.dto.ts
export class PaymentHistoryDto {
    payments: Array<{
        id: string;
        date: Date;
        amount: number;
        currency: string;
        plan: string;
        status: 'success' | 'failed' | 'pending' | 'refunded';
        invoiceUrl?: string;
        stripeInvoiceId?: string;
    }>;
    totalPaid: number;
    nextPaymentDate?: Date;
    nextPaymentAmount?: number;
}

// src/subscription/subscription.service.ts (ajouter)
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

    const payments = invoices.map(invoice => ({
        id: invoice.id,
        date: new Date(invoice.created * 1000),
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
        totalPaid,
        nextPaymentDate: subscription.nextBillingDate,
        nextPaymentAmount: subscription.monthlyPrice
    };
}

private mapStripeStatus(status: string): 'success' | 'failed' | 'pending' | 'refunded' {
    switch (status) {
        case 'paid': return 'success';
        case 'open': return 'pending';
        case 'void': return 'failed';
        case 'uncollectible': return 'failed';
        default: return 'pending';
    }
}

// src/subscription/subscription.controller.ts (ajouter)
@Get('payment-history')
async getPaymentHistory(@Request() req): Promise<PaymentHistoryDto> {
    return this.subscriptionService.getPaymentHistory(req.user.userId);
}
```

---

### 3. 📥 Génération de Factures (PDF)

#### GET `/subscriptions/invoice/:invoiceId`

**Description :** Génère et télécharge une facture PDF

**Code complet :**

```typescript
// Installation : npm install pdfkit @types/pdfkit

// src/subscription/services/invoice.service.ts
import { Injectable } from '@nestjs/common';
import PDFDocument from 'pdfkit';
import { Subscription } from '../subscription.schema';

@Injectable()
export class InvoiceService {
    async generateInvoice(
        subscription: Subscription,
        invoice: any,
        user: any
    ): Promise<Buffer> {
        return new Promise((resolve, reject) => {
            const doc = new PDFDocument({ margin: 50 });
            const chunks: Buffer[] = [];

            doc.on('data', (chunk) => chunks.push(chunk));
            doc.on('end', () => resolve(Buffer.concat(chunks)));
            doc.on('error', reject);

            // Header
            doc.fontSize(20).text('INVOICE', { align: 'center' });
            doc.moveDown();

            // Company info
            doc.fontSize(10).text('Nexo Sports', { align: 'right' });
            doc.text('Email: support@nexosports.com', { align: 'right' });
            doc.moveDown(2);

            // Invoice details
            doc.fontSize(12);
            doc.text(`Invoice #: ${invoice.id}`);
            doc.text(`Date: ${new Date(invoice.created * 1000).toLocaleDateString()}`);
            doc.text(`Customer: ${user.name}`);
            doc.text(`Email: ${user.email}`);
            doc.moveDown();

            // Subscription details
            doc.fontSize(14).text('Subscription Details', { underline: true });
            doc.moveDown(0.5);
            doc.fontSize(12);
            doc.text(`Plan: ${subscription.type.replace('_', ' ').toUpperCase()}`);
            doc.text(`Period: ${new Date(invoice.period_start * 1000).toLocaleDateString()} - ${new Date(invoice.period_end * 1000).toLocaleDateString()}`);
            doc.moveDown();

            // Amount
            doc.fontSize(14).text('Amount', { underline: true });
            doc.moveDown(0.5);
            doc.fontSize(12);
            doc.text(`Subtotal: ${(invoice.amount / 100).toFixed(2)} ${invoice.currency.toUpperCase()}`);
            doc.text(`Total: ${(invoice.amount_paid / 100).toFixed(2)} ${invoice.currency.toUpperCase()}`, { align: 'right' });

            doc.end();
        });
    }
}

// src/subscription/subscription.controller.ts (ajouter)
@Get('invoice/:invoiceId')
async getInvoice(
    @Param('invoiceId') invoiceId: string,
    @Request() req,
    @Res() res: Response
) {
    const subscription = await this.subscriptionService.getUserSubscription(req.user.userId);
    if (!subscription) {
        throw new NotFoundException('No active subscription');
    }

    // Récupérer l'invoice depuis Stripe
    const invoice = await this.stripeService.getInvoice(invoiceId);
    const user = await this.usersService.findById(req.user.userId);

    // Générer le PDF
    const pdfBuffer = await this.invoiceService.generateInvoice(
        subscription,
        invoice,
        user
    );

    res.setHeader('Content-Type', 'application/pdf');
    res.setHeader('Content-Disposition', `attachment; filename=invoice-${invoiceId}.pdf`);
    res.send(pdfBuffer);
}
```

---

### 4. 🔔 Notifications Automatiques

#### POST `/subscriptions/notifications/send`

**Description :** Envoie des notifications automatiques pour les limites, renouvellements, etc.

**Code complet :**

```typescript
// src/subscription/services/subscription-notification.service.ts
import { Injectable, Logger } from '@nestjs/common';
import { InjectModel } from '@nestjs/mongoose';
import { Model } from 'mongoose';
import { User } from '../users/schemas/user.schema';
import { Subscription } from '../subscription.schema';

@Injectable()
export class SubscriptionNotificationService {
    private readonly logger = new Logger(SubscriptionNotificationService.name);

    constructor(
        @InjectModel(User.name) private userModel: Model<User>,
        // Ajouter notification service si vous en avez un
    ) {}

    /**
     * Envoie une notification de limite atteinte
     */
    async sendLimitWarningNotification(userId: string, percentage: number) {
        const user = await this.userModel.findById(userId);
        if (!user) return;

        const messages = {
            80: "You've used 80% of your monthly activity limit. Consider upgrading!",
            90: "You've used 90% of your monthly activity limit. Upgrade now!",
            100: "You've reached your monthly activity limit. Upgrade to create more activities!"
        };

        // Envoyer notification in-app
        await this.sendInAppNotification(userId, {
            title: "Activity Limit Warning",
            message: messages[percentage],
            type: "limit_warning",
            actionUrl: "/premium"
        });

        // Envoyer email (optionnel)
        // await this.emailService.sendLimitWarning(user.email, percentage);

        this.logger.log(`Limit warning sent to user ${userId}: ${percentage}%`);
    }

    /**
     * Envoie une notification de renouvellement proche
     */
    async sendRenewalReminder(userId: string, daysUntilRenewal: number) {
        const user = await this.userModel.findById(userId);
        if (!user) return;

        await this.sendInAppNotification(userId, {
            title: "Subscription Renewal",
            message: `Your subscription will renew in ${daysUntilRenewal} days.`,
            type: "renewal_reminder"
        });

        this.logger.log(`Renewal reminder sent to user ${userId}`);
    }

    /**
     * Envoie une notification de paiement réussi
     */
    async sendPaymentSuccessNotification(userId: string, amount: number, plan: string) {
        const user = await this.userModel.findById(userId);
        if (!user) return;

        await this.sendInAppNotification(userId, {
            title: "Payment Successful",
            message: `Your ${plan} subscription has been activated! Amount: €${amount}`,
            type: "payment_success",
            actionUrl: "/subscription"
        });

        this.logger.log(`Payment success notification sent to user ${userId}`);
    }

    /**
     * Envoie une notification de paiement échoué
     */
    async sendPaymentFailedNotification(userId: string) {
        const user = await this.userModel.findById(userId);
        if (!user) return;

        await this.sendInAppNotification(userId, {
            title: "Payment Failed",
            message: "Your subscription payment failed. Please update your payment method.",
            type: "payment_failed",
            actionUrl: "/billing"
        });

        this.logger.log(`Payment failed notification sent to user ${userId}`);
    }

    private async sendInAppNotification(userId: string, notification: any) {
        // Implémenter selon votre système de notifications
        // Par exemple, créer une entrée dans une table Notifications
        // ou utiliser un service de notifications push
    }

    /**
     * Vérifie et envoie les notifications automatiques
     * À appeler via un cron job
     */
    async checkAndSendNotifications() {
        const subscriptions = await this.subscriptionModel.find({
            status: SubscriptionStatus.ACTIVE
        }).exec();

        for (const subscription of subscriptions) {
            // Vérifier les limites
            const limit = this.getActivityLimit(subscription.type);
            if (limit > 0 && limit !== -1) {
                const percentage = (subscription.activitiesUsedThisMonth / limit) * 100;
                
                if (percentage >= 80 && percentage < 90) {
                    await this.sendLimitWarningNotification(
                        subscription.userId.toString(),
                        80
                    );
                } else if (percentage >= 90 && percentage < 100) {
                    await this.sendLimitWarningNotification(
                        subscription.userId.toString(),
                        90
                    );
                } else if (percentage >= 100) {
                    await this.sendLimitWarningNotification(
                        subscription.userId.toString(),
                        100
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
                    await this.sendRenewalReminder(
                        subscription.userId.toString(),
                        daysUntilRenewal
                    );
                }
            }
        }
    }
}

// Ajouter dans subscription.module.ts
@Module({
    // ...
    providers: [
        SubscriptionService,
        SubscriptionNotificationService, // Ajouter
        // ...
    ]
})
```

**Cron Job pour les notifications automatiques :**

```typescript
// src/subscription/subscription.scheduler.ts
import { Injectable } from '@nestjs/common';
import { Cron, CronExpression } from '@nestjs/schedule';
import { SubscriptionNotificationService } from './services/subscription-notification.service';

@Injectable()
export class SubscriptionScheduler {
    constructor(
        private notificationService: SubscriptionNotificationService
    ) {}

    // Vérifier chaque jour à 9h du matin
    @Cron(CronExpression.EVERY_DAY_AT_9AM)
    async handleDailyNotifications() {
        await this.notificationService.checkAndSendNotifications();
    }

    // Réinitialiser les compteurs mensuels le 1er de chaque mois à minuit
    @Cron('0 0 1 * *')
    async handleMonthlyReset() {
        // Logique de réinitialisation
    }
}
```

---

### 5. 📊 Rapports Mensuels

#### GET `/subscriptions/reports/monthly?month=11&year=2025`

**Description :** Génère un rapport mensuel détaillé (PDF ou JSON)

**Code complet :**

```typescript
// src/subscription/dto/monthly-report.dto.ts
export class MonthlyReportDto {
    month: string;
    year: number;
    summary: {
        activitiesCreated: number;
        totalParticipants: number;
        totalRevenue: number;
        averageRating: number;
        fillRate: number;
    };
    activities: Array<{
        id: string;
        title: string;
        date: Date;
        participants: number;
        revenue: number;
        rating?: number;
    }>;
    chartData: {
        activitiesByWeek: Array<{ week: string; count: number }>;
        revenueByWeek: Array<{ week: string; amount: number }>;
    };
    insights: Array<string>;
    recommendations: Array<string>;
}

// src/subscription/subscription.service.ts (ajouter)
async getMonthlyReport(
    userId: string,
    month: number,
    year: number
): Promise<MonthlyReportDto> {
    const subscription = await this.getUserSubscription(userId);
    if (!subscription) {
        throw new NotFoundException('No active subscription');
    }

    const startDate = new Date(year, month - 1, 1);
    const endDate = new Date(year, month, 0, 23, 59, 59);

    const activities = await this.activityModel.find({
        creator: userId,
        createdAt: { $gte: startDate, $lte: endDate }
    }).exec();

    // Calculer les statistiques
    const totalParticipants = activities.reduce((sum, a) => 
        sum + (a.participantsList?.length || 0), 0);
    const totalRevenue = activities.reduce((sum, a) => 
        sum + ((a.price || 0) * (a.participantsList?.length || 0)), 0);

    // Récupérer les reviews (si vous avez un système de reviews)
    // const reviews = await this.reviewModel.find({ activityId: { $in: activities.map(a => a._id) } });
    // const averageRating = reviews.length > 0 
    //     ? reviews.reduce((sum, r) => sum + r.rating, 0) / reviews.length 
    //     : 0;

    // Générer les insights
    const insights = this.generateInsights(activities, subscription);
    const recommendations = this.generateRecommendations(activities, subscription);

    return {
        month: startDate.toLocaleString('default', { month: 'long' }),
        year,
        summary: {
            activitiesCreated: activities.length,
            totalParticipants,
            totalRevenue,
            averageRating: 0, // À calculer si vous avez des reviews
            fillRate: this.calculateFillRate(activities)
        },
        activities: activities.map(a => ({
            id: a._id.toString(),
            title: a.title,
            date: a.createdAt,
            participants: a.participantsList?.length || 0,
            revenue: (a.price || 0) * (a.participantsList?.length || 0)
        })),
        chartData: this.generateWeeklyChartData(activities, startDate, endDate),
        insights,
        recommendations
    };
}

private generateInsights(activities: any[], subscription: any): string[] {
    const insights: string[] = [];

    if (activities.length === 0) {
        insights.push("No activities created this month. Start creating activities to grow your coaching business!");
        return insights;
    }

    const avgParticipants = activities.reduce((sum, a) => 
        sum + (a.participantsList?.length || 0), 0) / activities.length;

    if (avgParticipants > 10) {
        insights.push(`Great! Your activities average ${avgParticipants.toFixed(1)} participants.`);
    }

    const fillRate = this.calculateFillRate(activities);
    if (fillRate > 80) {
        insights.push(`Excellent fill rate of ${fillRate.toFixed(0)}%!`);
    } else if (fillRate < 50) {
        insights.push(`Fill rate is ${fillRate.toFixed(0)}%. Consider adjusting your pricing or promotion.`);
    }

    // Vérifier la limite
    const limit = this.getActivityLimit(subscription.type);
    if (limit > 0 && activities.length >= limit) {
        insights.push(`You've reached your monthly limit of ${limit} activities. Upgrade to Premium Gold for unlimited activities!`);
    }

    return insights;
}

private generateRecommendations(activities: any[], subscription: any): string[] {
    const recommendations: string[] = [];

    if (activities.length === 0) {
        recommendations.push("Create your first activity to start building your coaching presence!");
        return recommendations;
    }

    // Recommandations basées sur les données
    const revenue = activities.reduce((sum, a) => 
        sum + ((a.price || 0) * (a.participantsList?.length || 0)), 0);

    if (revenue > 500 && subscription.type === 'premium_normal') {
        recommendations.push("You're generating good revenue! Consider upgrading to Premium Gold for unlimited activities and higher earnings.");
    }

    const limit = this.getActivityLimit(subscription.type);
    if (limit > 0 && activities.length >= limit * 0.8) {
        recommendations.push("You're approaching your activity limit. Upgrade now to avoid interruption!");
    }

    return recommendations;
}

// src/subscription/subscription.controller.ts (ajouter)
@Get('reports/monthly')
async getMonthlyReport(
    @Query('month') month: number,
    @Query('year') year: number,
    @Request() req
): Promise<MonthlyReportDto> {
    return this.subscriptionService.getMonthlyReport(
        req.user.userId,
        month || new Date().getMonth() + 1,
        year || new Date().getFullYear()
    );
}
```

---

### 6. 🎯 Système de Recommandations

#### GET `/subscriptions/recommendations`

**Description :** Génère des recommandations personnalisées pour le coach

**Code complet :**

```typescript
// src/subscription/dto/recommendations.dto.ts
export class SubscriptionRecommendationsDto {
    recommendedPlan?: string;
    reason: string;
    upgradeBenefits: Array<string>;
    currentUsage: {
        activitiesUsed: number;
        activitiesLimit: number;
        percentage: number;
    };
    marketInsights?: {
        averagePrice: number;
        yourAveragePrice: number;
        recommendation: 'increase' | 'decrease' | 'ok';
    };
}

// src/subscription/subscription.service.ts (ajouter)
async getRecommendations(userId: string): Promise<SubscriptionRecommendationsDto> {
    const subscription = await this.getUserSubscription(userId);
    if (!subscription) {
        throw new NotFoundException('No active subscription');
    }

    const activities = await this.activityModel.find({
        creator: userId,
        createdAt: { 
            $gte: new Date(new Date().getFullYear(), new Date().getMonth(), 1) 
        }
    }).exec();

    const limit = this.getActivityLimit(subscription.type);
    const used = subscription.activitiesUsedThisMonth;
    const percentage = limit > 0 ? (used / limit) * 100 : 0;

    // Générer la recommandation
    let recommendedPlan: string | undefined;
    let reason = '';
    let upgradeBenefits: string[] = [];

    if (subscription.type === 'free' && used >= 1) {
        recommendedPlan = 'premium_normal';
        reason = 'You\'ve used your free activity. Upgrade to create 5 activities per month!';
        upgradeBenefits = [
            '5 activities per month',
            'Advanced analytics',
            'Priority support'
        ];
    } else if (subscription.type === 'premium_normal' && percentage >= 80) {
        recommendedPlan = 'premium_gold';
        reason = `You've used ${used}/${limit} activities this month. Upgrade for unlimited activities!`;
        upgradeBenefits = [
            'Unlimited activities',
            'Priority support',
            'Custom branding',
            'Featured listing'
        ];
    } else if (subscription.type === 'premium_gold') {
        reason = 'You\'re on the best plan! Keep creating amazing activities.';
    }

    // Market insights (si vous avez des données de marché)
    const marketInsights = await this.generateMarketInsights(userId, activities);

    return {
        recommendedPlan,
        reason,
        upgradeBenefits,
        currentUsage: {
            activitiesUsed: used,
            activitiesLimit: limit,
            percentage: Math.round(percentage)
        },
        marketInsights
    };
}

private async generateMarketInsights(userId: string, activities: any[]) {
    // Récupérer les prix moyens du marché (exemple)
    const allActivities = await this.activityModel.find({
        price: { $exists: true, $gt: 0 }
    }).limit(100).exec();

    if (allActivities.length === 0) return undefined;

    const averagePrice = allActivities.reduce((sum, a) => sum + (a.price || 0), 0) / allActivities.length;
    const userAveragePrice = activities.length > 0
        ? activities.reduce((sum, a) => sum + (a.price || 0), 0) / activities.length
        : 0;

    let recommendation: 'increase' | 'decrease' | 'ok' = 'ok';
    if (userAveragePrice < averagePrice * 0.8) {
        recommendation = 'increase';
    } else if (userAveragePrice > averagePrice * 1.2) {
        recommendation = 'decrease';
    }

    return {
        averagePrice: Math.round(averagePrice * 100) / 100,
        yourAveragePrice: Math.round(userAveragePrice * 100) / 100,
        recommendation
    };
}

// src/subscription/subscription.controller.ts (ajouter)
@Get('recommendations')
async getRecommendations(@Request() req): Promise<SubscriptionRecommendationsDto> {
    return this.subscriptionService.getRecommendations(req.user.userId);
}
```

---

### 7. 📧 Webhooks Stripe Améliorés

#### POST `/stripe/webhook` (améliorer)

**Description :** Gérer tous les événements Stripe pour maintenir les subscriptions à jour

**Code complet :**

```typescript
// src/stripe/stripe.service.ts (améliorer handleWebhook)
async handleWebhook(event: Stripe.Event): Promise<void> {
    switch (event.type) {
        case 'customer.subscription.created':
        case 'customer.subscription.updated': {
            const subscription = event.data.object as Stripe.Subscription;
            await this.handleSubscriptionUpdate(subscription);
            break;
        }

        case 'customer.subscription.deleted': {
            const subscription = event.data.object as Stripe.Subscription;
            await this.handleSubscriptionCancellation(subscription);
            break;
        }

        case 'invoice.payment_succeeded': {
            const invoice = event.data.object as Stripe.Invoice;
            await this.handlePaymentSuccess(invoice);
            break;
        }

        case 'invoice.payment_failed': {
            const invoice = event.data.object as Stripe.Invoice;
            await this.handlePaymentFailed(invoice);
            break;
        }

        case 'customer.subscription.trial_will_end': {
            const subscription = event.data.object as Stripe.Subscription;
            await this.handleTrialEnding(subscription);
            break;
        }
    }
}

private async handleSubscriptionUpdate(stripeSubscription: Stripe.Subscription) {
    const dbSubscription = await this.subscriptionModel.findOne({
        stripeSubscriptionId: stripeSubscription.id
    }).exec();

    if (dbSubscription) {
        dbSubscription.status = this.mapStripeStatus(stripeSubscription.status);
        dbSubscription.nextBillingDate = new Date(stripeSubscription.current_period_end * 1000);
        await dbSubscription.save();

        // Envoyer notification
        if (stripeSubscription.status === 'active') {
            await this.notificationService.sendPaymentSuccessNotification(
                dbSubscription.userId.toString(),
                dbSubscription.monthlyPrice,
                dbSubscription.type
            );
        }
    }
}

private async handlePaymentSuccess(invoice: Stripe.Invoice) {
    const subscriptionId = invoice.subscription as string;
    const dbSubscription = await this.subscriptionModel.findOne({
        stripeSubscriptionId: subscriptionId
    }).exec();

    if (dbSubscription) {
        // Réinitialiser le compteur si c'est un nouveau mois
        // Envoyer notification de paiement réussi
        // Générer facture
    }
}

private async handlePaymentFailed(invoice: Stripe.Invoice) {
    const subscriptionId = invoice.subscription as string;
    const dbSubscription = await this.subscriptionModel.findOne({
        stripeSubscriptionId: subscriptionId
    }).exec();

    if (dbSubscription) {
        // Envoyer notification d'échec
        await this.notificationService.sendPaymentFailedNotification(
            dbSubscription.userId.toString()
        );
        
        // Marquer comme pending (donner quelques jours de grâce)
        dbSubscription.status = SubscriptionStatus.PENDING;
        await dbSubscription.save();
    }
}
```

---

### 8. 🔄 Mise à Jour de la Méthode de Paiement

#### PUT `/subscriptions/payment-method`

**Description :** Permet de mettre à jour la méthode de paiement

**Code complet :**

```typescript
// src/subscription/dto/update-payment-method.dto.ts
export class UpdatePaymentMethodDto {
    @IsString()
    paymentMethodId: string;
}

// src/subscription/subscription.service.ts (ajouter)
async updatePaymentMethod(userId: string, paymentMethodId: string): Promise<void> {
    const subscription = await this.getUserSubscription(userId);
    if (!subscription || !subscription.stripeCustomerId) {
        throw new NotFoundException('No active subscription with payment method');
    }

    // Attacher le nouveau payment method au client Stripe
    await this.stripe.paymentMethods.attach(paymentMethodId, {
        customer: subscription.stripeCustomerId
    });

    // Définir comme méthode par défaut
    await this.stripe.customers.update(subscription.stripeCustomerId, {
        invoice_settings: {
            default_payment_method: paymentMethodId
        }
    });

    // Mettre à jour la subscription Stripe
    if (subscription.stripeSubscriptionId) {
        await this.stripe.subscriptions.update(subscription.stripeSubscriptionId, {
            default_payment_method: paymentMethodId
        });
    }

    subscription.stripePaymentMethodId = paymentMethodId;
    await subscription.save();
}

// src/subscription/subscription.controller.ts (ajouter)
@Put('payment-method')
async updatePaymentMethod(
    @Request() req,
    @Body() dto: UpdatePaymentMethodDto
): Promise<{ message: string }> {
    await this.subscriptionService.updatePaymentMethod(
        req.user.userId,
        dto.paymentMethodId
    );
    return { message: 'Payment method updated successfully' };
}
```

---

### 9. 📊 Statistiques Globales (Admin)

#### GET `/subscriptions/stats` (Admin seulement)

**Description :** Statistiques globales pour les admins

**Code complet :**

```typescript
// src/subscription/dto/admin-stats.dto.ts
export class AdminSubscriptionStatsDto {
    totalSubscriptions: number;
    subscriptionsByType: {
        free: number;
        premium_normal: number;
        premium_gold: number;
        premium_platinum: number;
    };
    totalRevenue: number;
    monthlyRecurringRevenue: number;
    averageRevenuePerUser: number;
    churnRate: number;
    activeSubscriptions: number;
    cancelledSubscriptions: number;
}

// src/subscription/subscription.service.ts (ajouter)
@UseGuards(JwtAuthGuard, AdminGuard) // Ajouter AdminGuard
async getAdminStats(): Promise<AdminSubscriptionStatsDto> {
    const subscriptions = await this.subscriptionModel.find().exec();

    const activeSubscriptions = subscriptions.filter(s => s.status === SubscriptionStatus.ACTIVE);
    const cancelledSubscriptions = subscriptions.filter(s => s.status === SubscriptionStatus.CANCELLED);

    const subscriptionsByType = {
        free: subscriptions.filter(s => s.type === SubscriptionType.FREE).length,
        premium_normal: subscriptions.filter(s => s.type === SubscriptionType.PREMIUM_NORMAL).length,
        premium_gold: subscriptions.filter(s => s.type === SubscriptionType.PREMIUM_GOLD).length,
        premium_platinum: subscriptions.filter(s => s.type === SubscriptionType.PREMIUM_PLATINUM).length
    };

    const totalRevenue = subscriptions.reduce((sum, s) => sum + (s.monthlyPrice || 0), 0);
    const monthlyRecurringRevenue = activeSubscriptions.reduce((sum, s) => 
        sum + (s.monthlyPrice || 0), 0);

    return {
        totalSubscriptions: subscriptions.length,
        subscriptionsByType,
        totalRevenue,
        monthlyRecurringRevenue,
        averageRevenuePerUser: activeSubscriptions.length > 0
            ? monthlyRecurringRevenue / activeSubscriptions.length
            : 0,
        churnRate: subscriptions.length > 0
            ? (cancelledSubscriptions.length / subscriptions.length) * 100
            : 0,
        activeSubscriptions: activeSubscriptions.length,
        cancelledSubscriptions: cancelledSubscriptions.length
    };
}
```

---

### 10. 🎁 Système de Codes Promo

#### POST `/subscriptions/apply-promo-code`

**Description :** Appliquer un code promo pour réduction

**Code complet :**

```typescript
// src/subscription/schemas/promo-code.schema.ts
@Schema({ timestamps: true })
export class PromoCode {
    @Prop({ required: true, unique: true, index: true })
    code: string;

    @Prop({ required: true })
    discountType: 'percentage' | 'fixed';

    @Prop({ required: true })
    discountValue: number;

    @Prop({ required: true })
    validFrom: Date;

    @Prop({ required: true })
    validUntil: Date;

    @Prop({ default: true })
    active: boolean;

    @Prop({ default: 0 })
    usageCount: number;

    @Prop()
    maxUsage?: number;

    @Prop({ type: [String], default: [] })
    applicablePlans: string[]; // Si vide, applicable à tous
}

// src/subscription/services/promo-code.service.ts
@Injectable()
export class PromoCodeService {
    constructor(
        @InjectModel(PromoCode.name) private promoCodeModel: Model<PromoCode>
    ) {}

    async validateAndApplyPromoCode(
        code: string,
        planType: string,
        originalPrice: number
    ): Promise<{ valid: boolean; discount: number; newPrice: number; message?: string }> {
        const promoCode = await this.promoCodeModel.findOne({
            code: code.toUpperCase(),
            active: true
        }).exec();

        if (!promoCode) {
            return { valid: false, discount: 0, newPrice: originalPrice, message: 'Invalid promo code' };
        }

        const now = new Date();
        if (now < promoCode.validFrom || now > promoCode.validUntil) {
            return { valid: false, discount: 0, newPrice: originalPrice, message: 'Promo code expired' };
        }

        if (promoCode.maxUsage && promoCode.usageCount >= promoCode.maxUsage) {
            return { valid: false, discount: 0, newPrice: originalPrice, message: 'Promo code usage limit reached' };
        }

        if (promoCode.applicablePlans.length > 0 && !promoCode.applicablePlans.includes(planType)) {
            return { valid: false, discount: 0, newPrice: originalPrice, message: 'Promo code not applicable to this plan' };
        }

        // Calculer la réduction
        let discount = 0;
        if (promoCode.discountType === 'percentage') {
            discount = (originalPrice * promoCode.discountValue) / 100;
        } else {
            discount = promoCode.discountValue;
        }

        const newPrice = Math.max(0, originalPrice - discount);

        // Incrémenter le compteur d'utilisation
        promoCode.usageCount += 1;
        await promoCode.save();

        return {
            valid: true,
            discount: Math.round(discount * 100) / 100,
            newPrice: Math.round(newPrice * 100) / 100
        };
    }
}
```

---

## 📦 Schémas MongoDB à Ajouter

### 1. Notification Schema

```typescript
// src/subscription/schemas/subscription-notification.schema.ts
@Schema({ timestamps: true })
export class SubscriptionNotification {
    @Prop({ type: Types.ObjectId, ref: 'User', required: true })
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

    @Prop()
    metadata?: Record<string, any>;
}
```

### 2. Promo Code Schema (déjà montré plus haut)

---

## 🔧 Services à Créer

### 1. Invoice Service (déjà montré plus haut)

### 2. Notification Service (déjà montré plus haut)

### 3. Analytics Service

```typescript
// src/subscription/services/analytics.service.ts
@Injectable()
export class SubscriptionAnalyticsService {
    // Toutes les méthodes d'analytics
    // Génération de graphiques
    // Calculs de métriques
}
```

---

## 📝 Installation des Dépendances

```bash
# Pour les factures PDF
npm install pdfkit @types/pdfkit

# Pour les cron jobs
npm install @nestjs/schedule

# Pour les analytics avancés
npm install moment
```

---

## ✅ Checklist Backend

- [ ] Analytics endpoint (`/subscriptions/analytics`)
- [ ] Historique des paiements (`/subscriptions/payment-history`)
- [ ] Génération de factures (`/subscriptions/invoice/:id`)
- [ ] Notifications automatiques (service + cron)
- [ ] Rapports mensuels (`/subscriptions/reports/monthly`)
- [ ] Système de recommandations (`/subscriptions/recommendations`)
- [ ] Webhooks Stripe améliorés
- [ ] Mise à jour méthode de paiement (`/subscriptions/payment-method`)
- [ ] Statistiques admin (`/subscriptions/stats`)
- [ ] Codes promo (`/subscriptions/apply-promo-code`)
- [ ] Schémas MongoDB (Notification, PromoCode)
- [ ] Services (Invoice, Notification, Analytics)

---

## 🚀 Ordre d'Implémentation Recommandé

### Phase 1 (Priorité Haute)
1. ✅ Analytics endpoint
2. ✅ Historique des paiements
3. ✅ Webhooks Stripe améliorés
4. ✅ Notifications automatiques

### Phase 2 (Priorité Moyenne)
5. ✅ Rapports mensuels
6. ✅ Recommandations
7. ✅ Mise à jour méthode de paiement

### Phase 3 (Priorité Basse)
8. ✅ Génération de factures PDF
9. ✅ Codes promo
10. ✅ Statistiques admin

---

**Tous ces endpoints rendront votre système premium vraiment professionnel ! 🚀**

