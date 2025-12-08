# 🔧 Fix des données du Coach Dashboard

## 📊 Problème actuel

Les données du Coach Dashboard sont vides car :

1. **Earnings (Prix dans le calendrier)** : Les paiements Stripe ne sont **pas stockés** dans MongoDB
   - Log backend : `No payments found in database for coach, falling back to activity-based calculation`
   - Le fallback ne retourne probablement rien

2. **Reviews** : Les reviews existent dans MongoDB mais l'endpoint ne les retourne peut-être pas correctement
   - Vous avez 3 reviews dans MongoDB (voir les données fournies)
   - L'endpoint `/reviews/coach` existe mais doit être vérifié

---

## ✅ Solution 1 : Stocker les paiements dans MongoDB

### Étape 1 : Créer le schéma Payment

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
}

export const PaymentSchema = SchemaFactory.createForClass(Payment);

// Index pour les requêtes
PaymentSchema.index({ coachId: 1, createdAt: -1 });
PaymentSchema.index({ activityId: 1 });
```

### Étape 2 : Enregistrer le modèle dans le module

```typescript
// payments/payments.module.ts
import { Module } from '@nestjs/common';
import { MongooseModule } from '@nestjs/mongoose';
import { Payment, PaymentSchema } from './schemas/payment.schema';
import { PaymentsController } from './payments.controller';
import { PaymentsService } from './payments.service';

@Module({
  imports: [
    MongooseModule.forFeature([{ name: Payment.name, schema: PaymentSchema }])
  ],
  controllers: [PaymentsController],
  providers: [PaymentsService],
  exports: [PaymentsService]
})
export class PaymentsModule {}
```

### Étape 3 : Modifier `confirmPayment` pour stocker le paiement

```typescript
// payments/payments.service.ts
import { Injectable, BadRequestException, NotFoundException } from '@nestjs/common';
import { InjectModel } from '@nestjs/mongoose';
import { Model } from 'mongoose';
import { Payment, PaymentDocument } from './schemas/payment.schema';
import { Activity, ActivityDocument } from '../activities/schemas/activity.schema';
import { StripeService } from '../stripe/stripe.service';

@Injectable()
export class PaymentsService {
  constructor(
    @InjectModel(Payment.name) private paymentModel: Model<PaymentDocument>,
    @InjectModel(Activity.name) private activityModel: Model<ActivityDocument>,
    private stripeService: StripeService
  ) {}

  async confirmPayment(dto: ConfirmPaymentDto, userId: string) {
    // Vérifier le paiement avec Stripe
    const paymentResult = await this.stripeService.confirmPayment(
      dto.paymentIntentId,
    );

    if (!paymentResult.success) {
      throw new BadRequestException('Payment not confirmed');
    }

    // Récupérer l'activité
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

    // ✅ NOUVEAU : Enregistrer le paiement dans MongoDB
    const coachId = activity.creator.toString();
    const payment = new this.paymentModel({
      activityId: dto.activityId,
      userId: userId,
      coachId: coachId,
      amount: paymentResult.paymentIntent.amount, // Montant en cents depuis Stripe
      currency: paymentResult.paymentIntent.currency,
      paymentIntentId: dto.paymentIntentId,
      status: 'succeeded',
    });
    await payment.save();

    return {
      success: true,
      message: 'Payment confirmed and user added as participant',
      activityId: dto.activityId,
    };
  }

  // Méthode pour récupérer les paiements
  async getPaymentsByQuery(query: any) {
    return await this.paymentModel.find(query).exec();
  }
}
```

### Étape 4 : Vérifier l'endpoint `/payments/coach/earnings`

L'endpoint existe déjà (visible dans les logs), mais il doit utiliser `getPaymentsByQuery` :

```typescript
// payments/payments.controller.ts
@Get('coach/earnings')
@UseGuards(JwtAuthGuard)
async getCoachEarnings(
  @Request() req,
  @Query('year') year?: number,
  @Query('month') month?: number
) {
  const coachId = req.user.sub;
  
  // Construire la query
  const query: any = {
    coachId: coachId,
    status: 'succeeded'
  };
  
  if (year && month) {
    const startDate = new Date(year, month - 1, 1);
    const endDate = new Date(year, month, 0, 23, 59, 59);
    query.createdAt = {
      $gte: startDate,
      $lte: endDate
    };
  }
  
  // Récupérer les paiements depuis MongoDB
  const payments = await this.paymentsService.getPaymentsByQuery(query);
  
  // Grouper par date
  const earningsByDate = new Map<string, { amount: number; activities: any[] }>();
  let totalEarnings = 0;
  
  for (const payment of payments) {
    const activity = await this.activitiesService.getActivityById(payment.activityId);
    if (!activity) continue;
    
    const dateStr = payment.createdAt.toISOString().split('T')[0];
    const existing = earningsByDate.get(dateStr) || { amount: 0, activities: [] };
    
    const amount = payment.amount / 100; // Convertir de cents en dollars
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
    amount: Math.round(data.amount * 100) / 100,
    activityId: data.activities[0]?.activityId,
    activityTitle: data.activities[0]?.activityTitle
  }));
  
  return {
    totalEarnings: Math.round(totalEarnings * 100) / 100,
    earnings
  };
}
```

---

## ✅ Solution 2 : Vérifier l'endpoint `/reviews/coach`

### ⚠️ Problème identifié

Les reviews existent dans MongoDB mais l'endpoint retourne un tableau vide. Le problème probable :

**Les activités des reviews ne sont pas créées par le coach actuel.**

- Reviews dans MongoDB : `692b00a20629298af4b1727c`, `692af9cd2c227f35ed141630`, `691fb2fbad710ae97a0e5602`
- Coach actuel (token JWT) : `692aff6d0629298af4b1719f`

**Vérifiez dans MongoDB qui a créé ces activités :**

```javascript
db.activities.find(
  { 
    _id: { 
      $in: [
        ObjectId("692b00a20629298af4b1727c"),
        ObjectId("692af9cd2c227f35ed141630"),
        ObjectId("691fb2fbad710ae97a0e5602")
      ]
    }
  },
  { creator: 1, title: 1, _id: 1 }
)
```

### Vérifier l'implémentation actuelle

L'endpoint existe (visible dans les logs), mais il doit :

1. **Récupérer toutes les activités créées par le coach**
2. **Récupérer les reviews pour ces activités**
3. **Enrichir avec les informations utilisateur et activité**

**Voir `DEBUG_REVIEWS_COACH_ENDPOINT.md` pour le guide de débogage complet.**

### Implémentation complète

```typescript
// reviews/reviews.controller.ts
@Get('coach')
@UseGuards(JwtAuthGuard)
async getCoachReviews(
  @Request() req,
  @Query('limit') limit: number = 50
) {
  const coachId = req.user.sub;
  
  // 1. Récupérer toutes les activités créées par ce coach
  const coachActivities = await this.activitiesService.getActivitiesByCreator(coachId);
  const activityIds = coachActivities.map(a => a._id.toString());
  
  if (activityIds.length === 0) {
    return {
      reviews: [],
      averageRating: 0,
      totalReviews: 0
    };
  }
  
  // 2. Récupérer les reviews pour ces activités
  const reviews = await this.reviewsService.getReviewsByActivityIds(activityIds, limit);
  
  // 3. Enrichir avec les informations utilisateur et activité
  const enrichedReviews = await Promise.all(
    reviews.map(async (review) => {
      const activity = coachActivities.find(
        a => a._id.toString() === review.activityId.toString()
      );
      
      // Populate userId si nécessaire
      const user = await this.usersService.getUserById(review.userId.toString());
      
      return {
        _id: review._id.toString(),
        id: review._id.toString(),
        activityId: review.activityId.toString(),
        activityTitle: activity?.title || null,
        userId: review.userId.toString(),
        userName: user?.name || null,
        userAvatar: user?.profileImageUrl || null,
        rating: review.rating,
        comment: review.comment || null,
        createdAt: review.createdAt.toISOString()
      };
    })
  );
  
  // 4. Calculer la moyenne
  const totalRating = reviews.reduce((sum, r) => sum + r.rating, 0);
  const averageRating = reviews.length > 0 ? totalRating / reviews.length : 0;
  
  return {
    reviews: enrichedReviews,
    averageRating: Math.round(averageRating * 10) / 10,
    totalReviews: reviews.length
  };
}
```

### Méthode dans ReviewsService

```typescript
// reviews/reviews.service.ts
async getReviewsByActivityIds(activityIds: string[], limit: number = 50) {
  return await this.reviewModel
    .find({ activityId: { $in: activityIds } })
    .populate('userId', 'name profileImageUrl')
    .sort({ createdAt: -1 })
    .limit(limit)
    .exec();
}
```

---

## 🧪 Test après implémentation

### Pour les Earnings

1. Créer une activité coach avec un prix
2. Effectuer un paiement via Stripe
3. Vérifier que le paiement est stocké dans MongoDB :
   ```javascript
   db.payments.find({ coachId: "VOTRE_COACH_ID" })
   ```
4. Appeler `GET /payments/coach/earnings` et vérifier la réponse

### Pour les Reviews

1. Vérifier que les reviews existent dans MongoDB :
   ```javascript
   db.reviews.find({})
   ```
2. Vérifier que les activités de ces reviews sont créées par le coach
3. Appeler `GET /reviews/coach` et vérifier la réponse

---

## 📝 Notes importantes

1. **Migration des données existantes** : Si vous avez déjà des paiements Stripe réussis, vous devrez peut-être créer un script de migration pour les stocker rétroactivement dans MongoDB.

2. **Performance** : Les index sur `coachId` et `createdAt` sont importants pour les performances.

3. **Format des montants** : Stripe stocke les montants en cents, donc divisez par 100 pour obtenir les dollars.

4. **Dates** : Utilisez le format ISO (YYYY-MM-DD) pour la compatibilité avec le frontend.

