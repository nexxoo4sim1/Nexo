# 🔧 Fix Backend - Endpoint `/payments/coach/earnings`

## 📋 Fichiers à créer/modifier

1. `payments/schemas/payment.schema.ts` - **NOUVEAU** - Schéma Payment
2. `payments/payments.module.ts` - Ajouter le modèle Payment
3. `payments/payments.service.ts` - Modifier `confirmPayment` et ajouter `getPaymentsByQuery`
4. `payments/payments.controller.ts` - Corriger `getCoachEarnings`

---

## 1️⃣ Créer le Schéma Payment (`payments/schemas/payment.schema.ts`)

```typescript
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

  @Prop({ required: true, default: 'usd' })
  currency: string; // "usd"

  @Prop({ required: true })
  paymentIntentId: string; // ID Stripe

  @Prop({ required: true, default: 'succeeded' })
  status: string; // "succeeded", "failed", etc.

  @Prop()
  createdAt?: Date;

  @Prop()
  updatedAt?: Date;
}

export const PaymentSchema = SchemaFactory.createForClass(Payment);

// Index pour les requêtes
PaymentSchema.index({ coachId: 1, createdAt: -1 });
PaymentSchema.index({ activityId: 1 });
PaymentSchema.index({ userId: 1 });
```

---

## 2️⃣ Modifier le Module (`payments/payments.module.ts`)

```typescript
import { Module } from '@nestjs/common';
import { MongooseModule } from '@nestjs/mongoose';
import { Payment, PaymentSchema } from './schemas/payment.schema';
import { PaymentsController } from './payments.controller';
import { PaymentsService } from './payments.service';
import { ActivitiesModule } from '../activities/activities.module';

@Module({
  imports: [
    MongooseModule.forFeature([{ name: Payment.name, schema: PaymentSchema }]),
    ActivitiesModule
  ],
  controllers: [PaymentsController],
  providers: [PaymentsService],
  exports: [PaymentsService]
})
export class PaymentsModule {}
```

---

## 3️⃣ Modifier le Service (`payments/payments.service.ts`)

```typescript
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
    console.log(`[DEBUG] Confirming payment for activity ${dto.activityId}, user ${userId}`);
    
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
      console.log(`[DEBUG] User ${userId} is already a participant`);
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
    const coachId = typeof activity.creator === 'object' ? 
      activity.creator._id.toString() : 
      activity.creator.toString();
    
    const payment = new this.paymentModel({
      activityId: dto.activityId,
      userId: userId,
      coachId: coachId,
      amount: paymentResult.paymentIntent.amount, // Montant en cents depuis Stripe
      currency: paymentResult.paymentIntent.currency || 'usd',
      paymentIntentId: dto.paymentIntentId,
      status: 'succeeded',
    });
    
    await payment.save();
    console.log(`[DEBUG] Payment saved: ${payment._id}, amount: ${payment.amount} cents`);

    return {
      success: true,
      message: 'Payment confirmed and user added as participant',
      activityId: dto.activityId,
    };
  }

  // ✅ NOUVEAU : Méthode pour récupérer les paiements
  async getPaymentsByQuery(query: any) {
    console.log(`[DEBUG] Getting payments with query:`, JSON.stringify(query));
    const payments = await this.paymentModel.find(query).exec();
    console.log(`[DEBUG] Found ${payments.length} payments`);
    return payments;
  }
}
```

---

## 4️⃣ Modifier le Controller (`payments/payments.controller.ts`)

```typescript
import { Controller, Get, Query, UseGuards, Request } from '@nestjs/common';
import { JwtAuthGuard } from '../auth/guards/jwt-auth.guard';
import { PaymentsService } from './payments.service';
import { ActivitiesService } from '../activities/activities.service';

@Controller('payments')
export class PaymentsController {
  constructor(
    private readonly paymentsService: PaymentsService,
    private readonly activitiesService: ActivitiesService,
  ) {}

  @Get('coach/earnings')
  @UseGuards(JwtAuthGuard)
  async getCoachEarnings(
    @Request() req,
    @Query('year') year?: number,
    @Query('month') month?: number
  ) {
    const coachId = req.user.sub;
    
    console.log(`[DEBUG] Getting earnings for coach ${coachId}, year=${year}, month=${month}`);
    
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
      console.log(`[DEBUG] Filtering by date: ${startDate} to ${endDate}`);
    }
    
    // Récupérer les paiements depuis MongoDB
    const payments = await this.paymentsService.getPaymentsByQuery(query);
    console.log(`[DEBUG] Found ${payments.length} payments`);
    
    if (payments.length === 0) {
      return {
        totalEarnings: 0,
        earnings: []
      };
    }
    
    // Grouper par date
    const earningsByDate = new Map<string, { amount: number; activities: any[] }>();
    let totalEarnings = 0;
    
    for (const payment of payments) {
      const activity = await this.activitiesService.getActivityById(payment.activityId);
      if (!activity) {
        console.warn(`[DEBUG] Activity ${payment.activityId} not found for payment ${payment._id}`);
        continue;
      }
      
      // Formater la date en YYYY-MM-DD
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
      amount: Math.round(data.amount * 100) / 100, // Arrondir à 2 décimales
      activityId: data.activities[0]?.activityId,
      activityTitle: data.activities[0]?.activityTitle
    }));
    
    console.log(`[DEBUG] Returning ${earnings.length} earnings entries, total: $${totalEarnings}`);
    
    return {
      totalEarnings: Math.round(totalEarnings * 100) / 100,
      earnings
    };
  }
}
```

---

## 5️⃣ Vérifier ActivitiesService

Assurez-vous que `ActivitiesService` a cette méthode :

```typescript
async getActivityById(activityId: string) {
  try {
    const activity = await this.activityModel
      .findById(new mongoose.Types.ObjectId(activityId))
      .exec();
    return activity;
  } catch (e) {
    console.error(`[DEBUG] Error finding activity ${activityId}:`, e);
    return null;
  }
}
```

---

## 🧪 Test

1. **Effectuer un nouveau paiement** :
   - Créer une activité coach avec un prix
   - Effectuer un paiement via Stripe
   - Vérifier que le paiement est stocké dans MongoDB :
     ```javascript
     db.payments.find({ coachId: "VOTRE_COACH_ID" })
     ```

2. **Appeler l'endpoint** :
   ```bash
   GET /payments/coach/earnings
   Authorization: Bearer <JWT_TOKEN>
   ```

3. **Vérifier les logs** dans la console backend pour voir :
   - Si les paiements sont trouvés
   - Le calcul des earnings

---

## ✅ Checklist

- [ ] Créer le schéma `Payment`
- [ ] Ajouter le modèle dans `PaymentsModule`
- [ ] Modifier `confirmPayment` pour stocker les paiements
- [ ] Ajouter `getPaymentsByQuery` dans le service
- [ ] Corriger `getCoachEarnings` dans le controller
- [ ] Tester avec un nouveau paiement
- [ ] Vérifier dans MongoDB que les paiements sont stockés
- [ ] Tester l'endpoint `/payments/coach/earnings`

---

## 📝 Notes importantes

1. **Migration des données existantes** : Si vous avez déjà des paiements Stripe réussis, vous devrez peut-être créer un script de migration pour les stocker rétroactivement dans MongoDB.

2. **Format des montants** : Stripe stocke les montants en cents, donc divisez par 100 pour obtenir les dollars.

3. **Dates** : Utilisez le format ISO (YYYY-MM-DD) pour la compatibilité avec le frontend.

4. **Index** : Les index sur `coachId` et `createdAt` sont importants pour les performances.

