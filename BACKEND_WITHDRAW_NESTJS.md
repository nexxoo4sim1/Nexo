# 💰 Backend NestJS - Endpoint Withdraw (Retrait)

> ⚠️ **IMPORTANT - Mise à jour récente** : Voir `MODIFICATIONS_BACKEND_SOLDE_DISPONIBLE.md` pour les modifications nécessaires concernant la mise à jour **immédiate** du solde disponible après un retrait.

## 📋 Vue d'ensemble

Ce guide détaille l'implémentation complète de l'endpoint `/payments/coach/withdraw` pour permettre aux coaches de retirer leurs gains.

**Endpoint :** `POST /payments/coach/withdraw`

**Authentification :** Requise (JWT)

---

## 🎯 Objectif

Permettre aux coaches de demander un retrait de leurs gains accumulés depuis leurs activités payantes.

---

## 📁 Structure des fichiers

```
payments/
├── schemas/
│   ├── payment.schema.ts          (existant)
│   └── withdraw.schema.ts          (NOUVEAU)
├── dto/
│   └── withdraw.dto.ts             (NOUVEAU)
├── payments.controller.ts          (MODIFIER)
├── payments.service.ts              (MODIFIER)
└── payments.module.ts              (MODIFIER)
```

---

## 1️⃣ Créer le Schéma Withdraw

**Fichier :** `payments/schemas/withdraw.schema.ts`

```typescript
import { Prop, Schema, SchemaFactory } from '@nestjs/mongoose';
import { Document } from 'mongoose';

export type WithdrawDocument = Withdraw & Document;

@Schema({ timestamps: true })
export class Withdraw {
  @Prop({ required: true, ref: 'User' })
  coachId: string; // ID du coach qui demande le retrait

  @Prop({ required: true })
  amount: number; // Montant en dollars (ex: 350.00)

  @Prop({ required: true, default: 'usd' })
  currency: string; // "usd", "eur", etc.

  @Prop({ default: 'bank_transfer' })
  paymentMethod: string; // "bank_transfer", "paypal", etc.

  @Prop()
  bankAccount: string; // Numéro de compte bancaire (optionnel)

  @Prop({ required: true, default: 'pending' })
  status: string; // "pending", "processing", "completed", "failed", "cancelled"

  @Prop()
  withdrawId: string; // ID unique du retrait (généré)

  @Prop()
  processedAt: Date; // Date de traitement

  @Prop()
  completedAt: Date; // Date de complétion

  @Prop()
  failureReason: string; // Raison de l'échec si status = "failed"

  @Prop()
  transactionId: string; // ID de transaction externe (Stripe, PayPal, etc.)

  @Prop()
  createdAt: Date;

  @Prop()
  updatedAt: Date;
}

export const WithdrawSchema = SchemaFactory.createForClass(Withdraw);

// Index pour les requêtes
WithdrawSchema.index({ coachId: 1, createdAt: -1 });
WithdrawSchema.index({ status: 1 });
WithdrawSchema.index({ withdrawId: 1 }, { unique: true });
```

---

## 2️⃣ Créer les DTOs

**Fichier :** `payments/dto/withdraw.dto.ts`

```typescript
import { IsNumber, IsString, IsOptional, Min, MaxLength } from 'class-validator';

export class CreateWithdrawDto {
  @IsNumber()
  @Min(0.01, { message: 'Amount must be greater than 0' })
  amount: number;

  @IsString()
  @IsOptional()
  bankAccount?: string;

  @IsString()
  @IsOptional()
  @MaxLength(50, { message: 'paymentMethod must not be greater than 50 characters' })
  paymentMethod?: string;

  @IsString()
  @IsOptional()
  currency?: string;

  @IsString()
  @IsOptional()
  description?: string;
}

export class WithdrawResponseDto {
  success: boolean;
  message: string;
  withdrawId?: string;
  amount?: number;
  status?: string;
  data?: any;
}
```

---

## 3️⃣ Modifier le Module

**Fichier :** `payments/payments.module.ts`

```typescript
import { Module } from '@nestjs/common';
import { MongooseModule } from '@nestjs/mongoose';
import { Payment, PaymentSchema } from './schemas/payment.schema';
import { Withdraw, WithdrawSchema } from './schemas/withdraw.schema'; // NOUVEAU
import { PaymentsController } from './payments.controller';
import { PaymentsService } from './payments.service';
import { ActivitiesModule } from '../activities/activities.module';

@Module({
  imports: [
    MongooseModule.forFeature([
      { name: Payment.name, schema: PaymentSchema },
      { name: Withdraw.name, schema: WithdrawSchema } // NOUVEAU
    ]),
    ActivitiesModule
  ],
  controllers: [PaymentsController],
  providers: [PaymentsService],
  exports: [PaymentsService]
})
export class PaymentsModule {}
```

---

## 4️⃣ Modifier le Service

**Fichier :** `payments/payments.service.ts`

Ajouter les méthodes suivantes :

```typescript
import { Injectable, BadRequestException, NotFoundException, ForbiddenException } from '@nestjs/common';
import { InjectModel } from '@nestjs/mongoose';
import { Model } from 'mongoose';
import { Payment, PaymentDocument } from './schemas/payment.schema';
import { Withdraw, WithdrawDocument } from './schemas/withdraw.schema'; // NOUVEAU
import { CreateWithdrawDto } from './dto/withdraw.dto';
import { v4 as uuidv4 } from 'uuid';

@Injectable()
export class PaymentsService {
  constructor(
    @InjectModel(Payment.name) private paymentModel: Model<PaymentDocument>,
    @InjectModel(Withdraw.name) private withdrawModel: Model<WithdrawDocument>, // NOUVEAU
    // ... autres dépendances
  ) {}

  /**
   * Calculer le solde disponible du coach
   * ⚠️ IMPORTANT : Inclut les retraits "pending" pour que le solde diminue immédiatement
   */
  async getAvailableBalance(coachId: string): Promise<number> {
    // Récupérer tous les paiements réussis pour ce coach
    const payments = await this.paymentModel.find({
      coachId: coachId,
      status: 'succeeded'
    }).exec();

    // Calculer le total des gains
    let totalEarnings = 0;
    for (const payment of payments) {
      // Convertir de cents en dollars si nécessaire
      const amount = payment.amount / 100;
      totalEarnings += amount;
    }

    // ✅ MODIFICATION : Inclure TOUS les retraits actifs (pending, processing, completed)
    // Cela permet au solde de diminuer immédiatement après un retrait, même s'il est "pending"
    // ❌ Exclure uniquement les retraits "failed" car ils n'ont pas été effectués
    const activeWithdraws = await this.withdrawModel.find({
      coachId: coachId,
      status: { $in: ['pending', 'processing', 'completed'] } // ✅ Inclure pending
    }).exec();

    let totalWithdrawn = 0;
    for (const withdraw of activeWithdraws) {
      totalWithdrawn += withdraw.amount;
    }

    // Solde disponible = gains totaux - retraits actifs (pending + processing + completed)
    const availableBalance = totalEarnings - totalWithdrawn;

    return Math.max(0, Math.round(availableBalance * 100) / 100); // Arrondir à 2 décimales
  }

  /**
   * Créer une demande de retrait
   */
  async createWithdraw(dto: CreateWithdrawDto, coachId: string) {
    console.log(`[DEBUG] Creating withdraw request for coach ${coachId}, amount: ${dto.amount}`);

    // Vérifier le solde disponible
    const availableBalance = await this.getAvailableBalance(coachId);
    console.log(`[DEBUG] Available balance: $${availableBalance}`);

    if (dto.amount > availableBalance) {
      throw new BadRequestException({
        statusCode: 400,
        message: 'Insufficient balance',
        error: 'The requested amount exceeds your available balance',
        availableBalance: availableBalance
      });
    }

    // Vérifier le montant minimum (ex: 10$)
    const MINIMUM_WITHDRAW = 10.0;
    if (dto.amount < MINIMUM_WITHDRAW) {
      throw new BadRequestException({
        statusCode: 400,
        message: `Minimum withdrawal amount is $${MINIMUM_WITHDRAW}`,
        error: 'Bad Request',
        minimumAmount: MINIMUM_WITHDRAW
      });
    }

    // Générer un ID unique pour le retrait
    const withdrawId = `WDR-${uuidv4().substring(0, 8).toUpperCase()}`;

    // Créer le retrait
    const withdraw = new this.withdrawModel({
      coachId: coachId,
      amount: dto.amount,
      currency: dto.currency || 'usd',
      paymentMethod: dto.paymentMethod || 'bank_transfer',
      bankAccount: dto.bankAccount,
      status: 'pending',
      withdrawId: withdrawId,
      createdAt: new Date(),
      updatedAt: new Date()
    });

    await withdraw.save();
    console.log(`[DEBUG] Withdraw created: ${withdrawId}, amount: $${dto.amount}`);

    // TODO: Ici, vous pouvez ajouter une logique pour :
    // 1. Envoyer une notification au coach
    // 2. Envoyer une notification à l'administrateur
    // 3. Intégrer avec un service de paiement externe (Stripe Connect, PayPal, etc.)

    return {
      success: true,
      message: 'Withdrawal request submitted successfully',
      withdrawId: withdrawId,
      amount: dto.amount,
      status: 'pending',
      data: {
        id: withdraw._id.toString(),
        createdAt: withdraw.createdAt
      }
    };
  }

  /**
   * Récupérer l'historique des retraits d'un coach
   */
  async getWithdrawHistory(coachId: string, limit: number = 50) {
    const withdraws = await this.withdrawModel
      .find({ coachId: coachId })
      .sort({ createdAt: -1 })
      .limit(limit)
      .exec();

    return withdraws.map(withdraw => ({
      id: withdraw._id.toString(),
      withdrawId: withdraw.withdrawId,
      amount: withdraw.amount,
      currency: withdraw.currency,
      status: withdraw.status,
      paymentMethod: withdraw.paymentMethod,
      createdAt: withdraw.createdAt,
      processedAt: withdraw.processedAt,
      completedAt: withdraw.completedAt,
      failureReason: withdraw.failureReason
    }));
  }

  /**
   * Mettre à jour le statut d'un retrait (pour l'admin)
   */
  async updateWithdrawStatus(
    withdrawId: string,
    status: string,
    transactionId?: string,
    failureReason?: string
  ) {
    const withdraw = await this.withdrawModel.findOne({ withdrawId: withdrawId });

    if (!withdraw) {
      throw new NotFoundException('Withdraw not found');
    }

    withdraw.status = status;
    withdraw.updatedAt = new Date();

    if (status === 'processing') {
      withdraw.processedAt = new Date();
    }

    if (status === 'completed') {
      withdraw.completedAt = new Date();
      if (transactionId) {
        withdraw.transactionId = transactionId;
      }
    }

    if (status === 'failed' && failureReason) {
      withdraw.failureReason = failureReason;
    }

    await withdraw.save();

    return {
      success: true,
      message: `Withdraw status updated to ${status}`,
      withdrawId: withdraw.withdrawId,
      status: withdraw.status
    };
  }
}
```

---

## 5️⃣ Modifier le Controller

**Fichier :** `payments/payments.controller.ts`

Ajouter l'endpoint de retrait :

```typescript
import { Controller, Get, Post, Body, UseGuards, Request, Query } from '@nestjs/common';
import { JwtAuthGuard } from '../auth/guards/jwt-auth.guard';
import { PaymentsService } from './payments.service';
import { CreateWithdrawDto, WithdrawResponseDto } from './dto/withdraw.dto';

@Controller('payments')
export class PaymentsController {
  constructor(
    private readonly paymentsService: PaymentsService
  ) {}

  /**
   * POST /payments/coach/withdraw
   * Demander un retrait des gains
   */
  @Post('coach/withdraw')
  @UseGuards(JwtAuthGuard)
  async requestWithdraw(
    @Request() req,
    @Body() createWithdrawDto: CreateWithdrawDto
  ): Promise<WithdrawResponseDto> {
    const coachId = req.user.sub; // ID du coach depuis le token JWT
    
    console.log(`[DEBUG] Withdraw request from coach ${coachId}`);
    console.log(`[DEBUG] Request body:`, JSON.stringify(createWithdrawDto));

    try {
      const result = await this.paymentsService.createWithdraw(
        createWithdrawDto,
        coachId
      );

      return result;
    } catch (error) {
      console.error(`[ERROR] Withdraw request failed:`, error);
      
      // Si c'est déjà une exception HTTP, la relancer
      if (error.status) {
        throw error;
      }

      // Sinon, créer une exception générique
      throw new BadRequestException({
        statusCode: 400,
        message: 'Failed to process withdrawal request',
        error: error.message || 'Unknown error'
      });
    }
  }

  /**
   * GET /payments/coach/withdraw/balance
   * Récupérer le solde disponible
   */
  @Get('coach/withdraw/balance')
  @UseGuards(JwtAuthGuard)
  async getAvailableBalance(@Request() req) {
    const coachId = req.user.sub;
    
    const availableBalance = await this.paymentsService.getAvailableBalance(coachId);
    
    return {
      availableBalance: availableBalance,
      currency: 'usd'
    };
  }

  /**
   * GET /payments/coach/withdraw/history
   * Récupérer l'historique des retraits
   */
  @Get('coach/withdraw/history')
  @UseGuards(JwtAuthGuard)
  async getWithdrawHistory(
    @Request() req,
    @Query('limit') limit?: number
  ) {
    const coachId = req.user.sub;
    
    const history = await this.paymentsService.getWithdrawHistory(
      coachId,
      limit ? parseInt(limit.toString()) : 50
    );
    
    return {
      withdraws: history,
      total: history.length
    };
  }
}
```

---

## 6️⃣ Installer les dépendances

Si vous utilisez `uuid` pour générer les IDs :

```bash
npm install uuid
npm install --save-dev @types/uuid
```

---

## 7️⃣ Validation et Tests

### Test 1 : Créer un retrait

```bash
POST /payments/coach/withdraw
Authorization: Bearer <JWT_TOKEN>
Content-Type: application/json

{
  "amount": 350.00,
  "paymentMethod": "bank_transfer",
  "bankAccount": "FR76 1234 5678 9012 3456 7890 123"
}
```

**Réponse attendue (200 OK) :**
```json
{
  "success": true,
  "message": "Withdrawal request submitted successfully",
  "withdrawId": "WDR-A1B2C3D4",
  "amount": 350.00,
  "status": "pending",
  "data": {
    "id": "693098209febb8f0f79cb560",
    "createdAt": "2025-12-07T15:30:00.000Z"
  }
}
```

### Test 2 : Solde insuffisant

```bash
POST /payments/coach/withdraw
Authorization: Bearer <JWT_TOKEN>
Content-Type: application/json

{
  "amount": 1000.00
}
```

**Réponse attendue (400 Bad Request) :**
```json
{
  "statusCode": 400,
  "message": "Insufficient balance",
  "error": "The requested amount exceeds your available balance",
  "availableBalance": 350.00
}
```

### Test 3 : Montant minimum

```bash
POST /payments/coach/withdraw
Authorization: Bearer <JWT_TOKEN>
Content-Type: application/json

{
  "amount": 5.00
}
```

**Réponse attendue (400 Bad Request) :**
```json
{
  "statusCode": 400,
  "message": "Minimum withdrawal amount is $10",
  "error": "Bad Request",
  "minimumAmount": 10
}
```

### Test 4 : Récupérer le solde disponible

```bash
GET /payments/coach/withdraw/balance
Authorization: Bearer <JWT_TOKEN>
```

**Réponse attendue (200 OK) :**
```json
{
  "availableBalance": 350.00,
  "currency": "usd"
}
```

### Test 5 : Historique des retraits

```bash
GET /payments/coach/withdraw/history?limit=10
Authorization: Bearer <JWT_TOKEN>
```

**Réponse attendue (200 OK) :**
```json
{
  "withdraws": [
    {
      "id": "693098209febb8f0f79cb560",
      "withdrawId": "WDR-A1B2C3D4",
      "amount": 350.00,
      "currency": "usd",
      "status": "pending",
      "paymentMethod": "bank_transfer",
      "createdAt": "2025-12-07T15:30:00.000Z",
      "processedAt": null,
      "completedAt": null,
      "failureReason": null
    }
  ],
  "total": 1
}
```

---

## 8️⃣ Gestion des erreurs

### Codes HTTP

- **200 OK** : Retrait créé avec succès
- **400 Bad Request** : Montant invalide, solde insuffisant, montant minimum non respecté
- **401 Unauthorized** : Token JWT invalide ou expiré
- **404 Not Found** : Retrait introuvable (pour les opérations de mise à jour)
- **500 Internal Server Error** : Erreur serveur

### Messages d'erreur

Tous les messages d'erreur suivent cette structure :

```json
{
  "statusCode": 400,
  "message": "Description de l'erreur",
  "error": "Type d'erreur",
  "availableBalance": 350.00  // Si applicable
}
```

---

## 9️⃣ Intégration avec services externes (Optionnel)

### Stripe Connect

Pour les retraits automatiques via Stripe Connect :

```typescript
// Dans payments.service.ts
async processWithdrawWithStripe(withdrawId: string) {
  const withdraw = await this.withdrawModel.findOne({ withdrawId });
  
  if (!withdraw || withdraw.status !== 'pending') {
    throw new BadRequestException('Invalid withdraw request');
  }

  try {
    // Créer un transfert Stripe Connect
    const transfer = await this.stripeService.transfers.create({
      amount: Math.round(withdraw.amount * 100), // Convertir en cents
      currency: withdraw.currency,
      destination: withdraw.bankAccount, // Stripe Connect account ID
    });

    // Mettre à jour le statut
    await this.updateWithdrawStatus(
      withdrawId,
      'completed',
      transfer.id
    );

    return { success: true, transactionId: transfer.id };
  } catch (error) {
    await this.updateWithdrawStatus(
      withdrawId,
      'failed',
      null,
      error.message
    );
    throw error;
  }
}
```

---

## 🔟 Checklist d'implémentation

- [ ] Créer le schéma `Withdraw` dans `payments/schemas/withdraw.schema.ts`
- [ ] Créer les DTOs dans `payments/dto/withdraw.dto.ts`
- [ ] Ajouter `Withdraw` au module `PaymentsModule`
- [ ] Implémenter `getAvailableBalance()` dans le service
- [ ] Implémenter `createWithdraw()` dans le service
- [ ] Implémenter `getWithdrawHistory()` dans le service
- [ ] Ajouter l'endpoint `POST /payments/coach/withdraw` dans le controller
- [ ] Ajouter l'endpoint `GET /payments/coach/withdraw/balance` dans le controller
- [ ] Ajouter l'endpoint `GET /payments/coach/withdraw/history` dans le controller
- [ ] Installer les dépendances (`uuid` si nécessaire)
- [ ] Tester avec Postman ou un client HTTP
- [ ] Vérifier la validation des montants
- [ ] Vérifier la gestion des erreurs
- [ ] Ajouter les logs pour le débogage
- [ ] Documenter l'API (Swagger/OpenAPI si utilisé)

---

## 📝 Notes importantes

1. **Sécurité** : Toujours vérifier que le `coachId` correspond à l'utilisateur authentifié
2. **Validation** : Valider les montants (minimum, maximum, format)
3. **Transactions** : Pour les opérations critiques, considérer l'utilisation de transactions MongoDB
4. **Notifications** : Envoyer des notifications au coach et à l'admin lors des changements de statut
5. **Audit** : Conserver un historique complet des retraits pour l'audit
6. **Performance** : Utiliser des index MongoDB pour les requêtes fréquentes
7. **Tests** : Créer des tests unitaires et d'intégration

---

## 🚀 Déploiement

Après l'implémentation :

1. **Tester en local** avec Postman
2. **Vérifier les logs** pour détecter les erreurs
3. **Tester avec différents scénarios** (solde insuffisant, montant minimum, etc.)
4. **Déployer en staging** d'abord
5. **Tester en staging** avec l'application Android
6. **Déployer en production** une fois validé

---

*Guide créé pour l'implémentation de l'endpoint de retrait dans NestJS*

