# Backend - Coach Dashboard API

## ⚠️ IMPORTANT - Endpoints à implémenter

**Les données du Coach Dashboard (prix dans le calendrier et reviews) sont actuellement vides car ces endpoints backend doivent être implémentés :**

1. `GET /payments/coach/earnings` - Pour récupérer les revenus du coach
2. `GET /reviews/coach` - Pour récupérer les reviews du coach

**Sans ces endpoints, le dashboard affichera toujours 0.00 pour les earnings et "No reviews yet".**

### 🔍 Pourquoi les données sont vides ?

**Prix dans le calendrier (Earnings) :**
- Les paiements Stripe sont actuellement **confirmés mais pas stockés** dans MongoDB
- Le backend doit **créer un modèle Payment** et **enregistrer chaque paiement réussi** lors de la confirmation
- L'endpoint `GET /payments/coach/earnings` doit interroger cette collection pour récupérer les earnings

**Reviews :**
- Les reviews sont stockés dans la collection `reviews` (déjà implémenté)
- L'endpoint `GET /reviews/coach` doit récupérer les reviews pour toutes les activités créées par le coach
- Cet endpoint doit être ajouté au `ReviewsController`

## Vue d'ensemble

Ce document explique comment implémenter les endpoints backend pour le Coach Dashboard, permettant de récupérer les données dynamiques (earnings et reviews) depuis la base de données.

## Endpoints requis

### 1. GET /payments/coach/earnings

Récupère les earnings (revenus) du coach pour une période donnée.

**Query Parameters:**
- `year` (optionnel): Année (ex: 2025)
- `month` (optionnel): Mois (1-12)

**Response:**
```json
{
  "totalEarnings": 8450.00,
  "earnings": [
    {
      "date": "2025-11-01",
      "amount": 120.00,
      "activityId": "692a6f3ed41d7322de5344b5",
      "activityTitle": "Morning HIIT Training"
    },
    {
      "date": "2025-11-03",
      "amount": 200.00,
      "activityId": "692a6f3ed41d7322de5344b6",
      "activityTitle": "Swimming Technique Class"
    }
  ]
}
```

**Implémentation complète:**

```typescript
// payments/payments.controller.ts
import { Controller, Get, Query, UseGuards, Request } from '@nestjs/common';
import { JwtAuthGuard } from '../auth/jwt-auth.guard';
import { PaymentsService } from './payments.service';
import { ActivitiesService } from '../activities/activities.service';

@Controller('payments')
@UseGuards(JwtAuthGuard)
export class PaymentsController {
  constructor(
    private readonly paymentsService: PaymentsService,
    private readonly activitiesService: ActivitiesService
  ) {}

  @Get('coach/earnings')
  async getCoachEarnings(
    @Request() req,
    @Query('year') year?: number,
    @Query('month') month?: number
  ) {
    const coachId = req.user.sub;
    
    // Récupérer toutes les activités créées par ce coach
    const coachActivities = await this.activitiesService.getActivitiesByCreator(coachId);
    const activityIds = coachActivities.map(a => a._id.toString());
    
    // Construire la query pour filtrer par date
    const query: any = {
      activityId: { $in: activityIds },
      status: 'succeeded' // Seulement les paiements réussis
    };
    
    if (year && month) {
      const startDate = new Date(year, month - 1, 1);
      const endDate = new Date(year, month, 0, 23, 59, 59);
      query.createdAt = {
        $gte: startDate,
        $lte: endDate
      };
    }
    
    // Récupérer les paiements depuis votre base de données
    // Note: Vous devez stocker les paiements Stripe dans votre DB lors de la confirmation
    const payments = await this.paymentsService.getPaymentsByQuery(query);
    
    // Grouper par date et enrichir avec les infos d'activité
    const earningsByDate = new Map<string, { amount: number; activities: any[] }>();
    let totalEarnings = 0;
    
    for (const payment of payments) {
      const activity = coachActivities.find(a => a._id.toString() === payment.activityId);
      if (!activity) continue;
      
      const dateStr = payment.createdAt.toISOString().split('T')[0];
      const existing = earningsByDate.get(dateStr) || { amount: 0, activities: [] };
      
      // Le montant est déjà en dollars (pas en cents) si stocké depuis Stripe
      const amount = payment.amount / 100; // Convertir de cents en dollars si nécessaire
      existing.amount += amount;
      existing.activities.push({
        activityId: activity._id.toString(),
        activityTitle: activity.title
      });
      
      earningsByDate.set(dateStr, existing);
      totalEarnings += amount;
    }
    
    // Convertir en format de réponse
    const earnings = Array.from(earningsByDate.entries()).map(([date, data]) => ({
      date,
      amount: Math.round(data.amount * 100) / 100, // Arrondir à 2 décimales
      activityId: data.activities[0]?.activityId,
      activityTitle: data.activities[0]?.activityTitle
    }));
    
    return {
      totalEarnings: Math.round(totalEarnings * 100) / 100,
      earnings
    };
  }
}
```

**Service Payments - Méthode à ajouter:**

```typescript
// payments/payments.service.ts
async getPaymentsByQuery(query: any) {
  // Si vous avez un modèle Payment dans MongoDB
  return await this.paymentModel.find(query).exec();
  
  // OU si vous utilisez Stripe directement, vous devrez interroger Stripe API
  // et stocker les résultats dans votre DB
}
```

---

### 2. GET /reviews/coach

Récupère les reviews reçus par le coach.

**Query Parameters:**
- `limit` (optionnel, défaut: 50): Nombre maximum de reviews à retourner

**Response:**
```json
{
  "reviews": [
    {
      "_id": "692afa082c227f35ed1416c5",
      "id": "692afa082c227f35ed1416c5",
      "activityId": "692af9cd2c227f35ed141630",
      "activityTitle": "Morning HIIT Training",
      "userId": "6921d5a722b82871fe4b7fd7",
      "userName": "Sarah M.",
      "userAvatar": "https://...",
      "rating": 5,
      "comment": "Best HIIT session I've attended! Great motivation and clear instructions.",
      "createdAt": "2025-10-30T10:00:00.000Z"
    }
  ],
  "averageRating": 4.8,
  "totalReviews": 24
}
```

**Implémentation suggérée:**

```typescript
// reviews/reviews.controller.ts
@Get('coach')
@UseGuards(JwtAuthGuard)
async getCoachReviews(
  @Request() req,
  @Query('limit') limit: number = 50
) {
  const coachId = req.user.sub;
  
  // Récupérer toutes les activités créées par ce coach
  const coachActivities = await this.activitiesService.getActivitiesByCreator(coachId);
  const activityIds = coachActivities.map(a => a._id.toString());
  
  // Récupérer les reviews pour ces activités
  const reviews = await this.reviewsService.getReviewsByActivityIds(activityIds, limit);
  
  // Enrichir avec les informations de l'activité
  const enrichedReviews = await Promise.all(
    reviews.map(async (review) => {
      const activity = coachActivities.find(a => a._id.toString() === review.activityId);
      return {
        ...review.toObject(),
        activityTitle: activity?.title || null
      };
    })
  );
  
  // Calculer la moyenne
  const totalRating = reviews.reduce((sum, r) => sum + r.rating, 0);
  const averageRating = reviews.length > 0 ? totalRating / reviews.length : 0;
  
  return {
    reviews: enrichedReviews,
    averageRating: Math.round(averageRating * 10) / 10, // Arrondir à 1 décimale
    totalReviews: reviews.length
  };
}
```

---

## Modifications nécessaires dans le service Reviews

```typescript
// reviews/reviews.service.ts
async getReviewsByActivityIds(activityIds: string[], limit: number = 50) {
  return await this.reviewModel
    .find({ activityId: { $in: activityIds } })
    .populate('userId', 'name profileImageUrl')
    .sort({ createdAt: -1 }) // Plus récents en premier
    .limit(limit)
    .exec();
}
```

---

## Modifications nécessaires dans le service Activities

```typescript
// activities/activities.service.ts
async getActivitiesByCreator(creatorId: string) {
  return await this.activityModel
    .find({ creator: creatorId })
    .exec();
}
```

---

## 📍 Où sont les données ?

### Pour les Earnings (Prix dans le calendrier)

Les données des earnings proviennent des **paiements Stripe réussis** pour les activités créées par le coach. 

**⚠️ PROBLÈME ACTUEL :**
D'après `BACKEND_STRIPE_PAYMENT_NESTJS.md`, les paiements ne sont **pas stockés** dans MongoDB (ligne 243 : commentaire "Enregistrer le paiement (optionnel)"). 

**SOLUTION : Créer un modèle Payment et stocker les paiements**

**1. Créer le schéma Payment :**

```typescript
// payments/schemas/payment.schema.ts
import { Prop, Schema, SchemaFactory } from '@nestjs/mongoose';
import { Document } from 'mongoose';

export type PaymentDocument = Payment & Document;

@Schema({ timestamps: true })
export class Payment {
  @Prop({ required: true, ref: 'Activity' })
  activityId: string;

  @Prop({ required: true, ref: 'User' })
  userId: string;

  @Prop({ required: true, ref: 'User' })
  coachId: string; // ID du créateur de l'activité

  @Prop({ required: true })
  amount: number; // Montant en cents (depuis Stripe)

  @Prop({ required: true })
  currency: string; // "usd"

  @Prop({ required: true })
  paymentIntentId: string; // ID Stripe

  @Prop({ required: true, default: 'succeeded' })
  status: string; // "succeeded", "failed", etc.

  @Prop({ default: Date.now })
  createdAt: Date;
}

export const PaymentSchema = SchemaFactory.createForClass(Payment);

// Index pour les requêtes
PaymentSchema.index({ coachId: 1, createdAt: -1 });
PaymentSchema.index({ activityId: 1 });
```

**2. Modifier `confirmPayment` pour enregistrer le paiement :**

```typescript
// payments/payments.service.ts
async confirmPayment(dto: ConfirmPaymentDto, userId: string) {
  // ... code existant ...
  
  // Après avoir confirmé le paiement avec Stripe
  if (paymentResult.success) {
    // Récupérer l'activité pour obtenir le coachId
    const activity = await this.activityModel.findById(dto.activityId);
    const coachId = activity.creator.toString();
    
    // Enregistrer le paiement dans MongoDB
    const payment = new this.paymentModel({
      activityId: dto.activityId,
      userId: userId,
      coachId: coachId,
      amount: paymentResult.paymentIntent.amount, // Montant en cents depuis Stripe
      currency: paymentResult.paymentIntent.currency,
      paymentIntentId: dto.paymentIntentId,
      status: 'succeeded',
      createdAt: new Date()
    });
    await payment.save();
  }
  
  // ... reste du code ...
}
```

**L'endpoint `GET /payments/coach/earnings` doit :**
- Récupérer tous les paiements avec `coachId = req.user.sub` et `status = 'succeeded'`
- Filtrer par date si `year` et `month` sont fournis
- Grouper par date et calculer le total

### Pour les Reviews

Les données des reviews proviennent de la **collection Reviews** dans MongoDB.

**Source des données :**
1. Quand une activité coach est terminée (`isCompleted = true`)
2. Les participants reçoivent une notification pour laisser un review
3. Les reviews sont stockés dans la collection `reviews` avec :
   - `activityId` : ID de l'activité
   - `userId` : ID de l'utilisateur qui a laissé le review
   - `rating` : Note (1-5)
   - `comment` : Commentaire optionnel
   - `createdAt` : Date du review

**L'endpoint `GET /reviews/coach` doit :**
- Récupérer toutes les activités créées par le coach
- Récupérer tous les reviews pour ces activités
- Calculer la moyenne des ratings
- Enrichir avec les informations de l'activité (title)

---

## Notes importantes

1. **Authentification**: Les deux endpoints nécessitent l'authentification JWT (`@UseGuards(JwtAuthGuard)`)
2. **Filtrage**: Les earnings doivent être filtrés pour ne retourner que les paiements réussis (`status: 'succeeded'`)
3. **Format de date**: Les dates doivent être au format ISO (YYYY-MM-DD) pour la compatibilité avec le frontend
4. **Pagination**: Pour les reviews, considérer d'ajouter la pagination si le nombre de reviews devient important
5. **Performance**: Pour les grandes quantités de données, considérer d'ajouter des index sur `coachId`, `activityId`, et `createdAt` dans MongoDB
6. **Stockage des paiements**: Assurez-vous que les paiements Stripe sont stockés dans MongoDB lors de la confirmation pour pouvoir les récupérer ensuite

