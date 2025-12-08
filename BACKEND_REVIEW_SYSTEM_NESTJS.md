# Backend - Système de Reviews et Notifications

## Vue d'ensemble

Ce document explique comment implémenter le système de reviews pour les activités terminées dans le backend NestJS.

## Fonctionnalités requises

1. **Filtrer les activités terminées** : Les activités avec `isCompleted = true` ne doivent pas apparaître dans la liste home
2. **Notifications de review** : Quand une activité est terminée, envoyer une notification à tous les participants pour laisser un review
3. **Collection Reviews** : Créer une nouvelle collection MongoDB pour stocker les reviews
4. **API Endpoints** : Créer les endpoints pour créer et récupérer les reviews

---

## 1. Schema MongoDB pour Reviews

Créez un nouveau fichier `reviews/schemas/review.schema.ts` :

```typescript
import { Prop, Schema, SchemaFactory } from '@nestjs/mongoose';
import { Document } from 'mongoose';

export type ReviewDocument = Review & Document;

@Schema({ timestamps: true })
export class Review {
  @Prop({ required: true, ref: 'Activity' })
  activityId: string;

  @Prop({ required: true, ref: 'User' })
  userId: string;

  @Prop({ required: true, min: 1, max: 5 })
  rating: number;

  @Prop({ type: String, default: null })
  comment: string | null;

  @Prop({ default: Date.now })
  createdAt: Date;

  @Prop({ default: Date.now })
  updatedAt: Date;
}

export const ReviewSchema = SchemaFactory.createForClass(Review);

// Index pour éviter les doublons (un utilisateur ne peut laisser qu'un review par activité)
ReviewSchema.index({ activityId: 1, userId: 1 }, { unique: true });
```

---

## 2. Module Reviews

Créez `reviews/reviews.module.ts` :

```typescript
import { Module } from '@nestjs/common';
import { MongooseModule } from '@nestjs/mongoose';
import { ReviewsController } from './reviews.controller';
import { ReviewsService } from './reviews.service';
import { Review, ReviewSchema } from './schemas/review.schema';

@Module({
  imports: [
    MongooseModule.forFeature([{ name: Review.name, schema: ReviewSchema }])
  ],
  controllers: [ReviewsController],
  providers: [ReviewsService],
  exports: [ReviewsService]
})
export class ReviewsModule {}
```

---

## 3. Service Reviews

Créez `reviews/reviews.service.ts` :

```typescript
import { Injectable, NotFoundException, ConflictException } from '@nestjs/common';
import { InjectModel } from '@nestjs/mongoose';
import { Model } from 'mongoose';
import { Review, ReviewDocument } from './schemas/review.schema';
import { Activity } from '../activities/schemas/activity.schema';

@Injectable()
export class ReviewsService {
  constructor(
    @InjectModel(Review.name) private reviewModel: Model<ReviewDocument>,
    @InjectModel(Activity.name) private activityModel: Model<Activity>
  ) {}

  /**
   * Créer un review pour une activité
   */
  async createReview(activityId: string, userId: string, rating: number, comment?: string): Promise<Review> {
    // Vérifier que l'activité existe
    const activity = await this.activityModel.findById(activityId);
    if (!activity) {
      throw new NotFoundException('Activity not found');
    }

    // Vérifier que l'utilisateur est participant de l'activité
    const isParticipant = activity.participantIds?.some(id => id.toString() === userId);
    if (!isParticipant) {
      throw new ConflictException('You must be a participant to review this activity');
    }

    // Vérifier qu'un review n'existe pas déjà
    const existingReview = await this.reviewModel.findOne({ activityId, userId });
    if (existingReview) {
      throw new ConflictException('You have already reviewed this activity');
    }

    // Créer le review
    const review = new this.reviewModel({
      activityId,
      userId,
      rating,
      comment: comment || null
    });

    return await review.save();
  }

  /**
   * Récupérer tous les reviews d'une activité
   */
  async getActivityReviews(activityId: string): Promise<{
    reviews: Review[];
    averageRating: number;
    totalReviews: number;
  }> {
    const reviews = await this.reviewModel
      .find({ activityId })
      .populate('userId', 'name profileImageUrl')
      .sort({ createdAt: -1 })
      .exec();

    const totalReviews = reviews.length;
    const averageRating = totalReviews > 0
      ? reviews.reduce((sum, review) => sum + review.rating, 0) / totalReviews
      : 0;

    return {
      reviews,
      averageRating: Math.round(averageRating * 10) / 10, // Arrondir à 1 décimale
      totalReviews
    };
  }

  /**
   * Vérifier si un utilisateur a déjà laissé un review pour une activité
   */
  async hasUserReviewed(activityId: string, userId: string): Promise<boolean> {
    const review = await this.reviewModel.findOne({ activityId, userId });
    return !!review;
  }
}
```

---

## 4. Controller Reviews

Créez `reviews/reviews.controller.ts` :

```typescript
import { Controller, Post, Get, Body, Param, UseGuards, Request } from '@nestjs/common';
import { JwtAuthGuard } from '../auth/jwt-auth.guard';
import { ReviewsService } from './reviews.service';

@Controller('reviews')
@UseGuards(JwtAuthGuard)
export class ReviewsController {
  constructor(private readonly reviewsService: ReviewsService) {}

  /**
   * POST /reviews
   * Créer un review pour une activité
   */
  @Post()
  async createReview(
    @Request() req,
    @Body() createReviewDto: { activityId: string; rating: number; comment?: string }
  ) {
    const review = await this.reviewsService.createReview(
      createReviewDto.activityId,
      req.user.sub, // userId depuis le token JWT
      createReviewDto.rating,
      createReviewDto.comment
    );

    return {
      success: true,
      message: 'Review submitted successfully',
      review
    };
  }

  /**
   * GET /reviews/activity/:activityId
   * Récupérer tous les reviews d'une activité
   */
  @Get('activity/:activityId')
  async getActivityReviews(@Param('activityId') activityId: string) {
    const result = await this.reviewsService.getActivityReviews(activityId);
    return result;
  }
}
```

---

## 5. Modifier le Service Activities pour envoyer les notifications

Dans `activities/activities.service.ts`, modifiez la méthode `completeActivity` :

```typescript
async completeActivity(activityId: string, userId: string) {
  const activity = await this.activityModel.findById(activityId);
  if (!activity) {
    throw new NotFoundException('Activity not found');
  }

  if (activity.creator.toString() !== userId) {
    throw new ForbiddenException('Only the host can mark activity as complete');å
  }

  // Marquer l'activité comme terminée
  activity.isCompleted = true;
  await activity.save();

  // Envoyer des notifications de review UNIQUEMENT pour les activités coach (avec price > 0)
  // Les activités individuelles (gratuites) ne nécessitent pas de review
  if (activity.price && activity.price > 0) {
    const participants = activity.participantIds || [];
    const participantsToNotify = participants.filter(
      (p: any) => p.toString() !== userId
    );

    // Créer les notifications pour chaque participant
    for (const participantId of participantsToNotify) {
      await this.notificationsService.createNotification({
        userId: participantId.toString(),
        type: 'activity_review_request',
        title: 'Rate Your Session',
        message: `How was your last coach session "${activity.title}"? Tap to leave a rating and review.`,
        metadata: {
          activityId: activityId,
          activityName: activity.title,
          activityTitle: activity.title
        }
      });
    }
  }

  return { message: 'Activity marked as complete' };
}
```

---

## 6. Modifier le Service Activities pour filtrer les activités terminées

Dans `activities/activities.service.ts`, modifiez la méthode `getActivities` :

```typescript
async getActivities(visibility?: string, sportType?: string): Promise<Activity[]> {
  const query: any = {};

  if (visibility) {
    query.visibility = visibility;
  }

  if (sportType) {
    query.sportType = sportType;
  }

  // Filtrer les activités terminées
  query.isCompleted = { $ne: true };

  return await this.activityModel
    .find(query)
    .populate('creator', 'name profileImageUrl')
    .sort({ createdAt: -1 })
    .exec();
}
```

---

## 7. Modifier le Schema Activity pour inclure isCompleted

Dans `activities/schemas/activity.schema.ts`, ajoutez :

```typescript
@Prop({ default: false })
isCompleted: boolean;
```

---

## 8. Modifier le Service Notifications pour gérer ActivityReviewRequest

Dans `notifications/notifications.service.ts`, ajoutez le type de notification :

```typescript
async createNotification(notificationData: {
  userId: string;
  type: string;
  title: string;
  message: string;
  metadata?: any;
}) {
  const notification = new this.notificationModel({
    userId: notificationData.userId,
    type: notificationData.type,
    title: notificationData.title,
    message: notificationData.message,
    metadata: notificationData.metadata || {},
    isRead: false,
    createdAt: new Date()
  });

  return await notification.save();
}
```

---

## 9. Mapper les notifications dans l'API

Dans le mapper de notifications, ajoutez le cas pour `activity_review_request` :

```typescript
// Dans notifications/notifications.controller.ts ou mapper
if (notification.type === 'activity_review_request') {
  return {
    id: notification._id.toString(),
    type: 'activity_review_request',
    title: notification.title,
    message: notification.message,
    timestamp: notification.createdAt.toISOString(),
    isRead: notification.isRead,
    metadata: {
      activityId: notification.metadata.activityId,
      activityName: notification.metadata.activityName,
      activityTitle: notification.metadata.activityTitle
    }
  };
}
```

---

## 10. Ajouter le module Reviews à app.module.ts

```typescript
import { ReviewsModule } from './reviews/reviews.module';

@Module({
  imports: [
    // ... autres modules
    ReviewsModule,
  ],
  // ...
})
export class AppModule {}
```

---

## Résumé des endpoints

1. **POST /reviews** - Créer un review
   - Body: `{ activityId: string, rating: number, comment?: string }`
   - Headers: `Authorization: Bearer <token>`

2. **GET /reviews/activity/:activityId** - Récupérer les reviews d'une activité
   - Headers: `Authorization: Bearer <token>`

---

## Flux complet

1. **Host marque l'activité comme complétée** → `POST /activities/:id/complete`
2. **Backend** :
   - Met `isCompleted = true` sur l'activité
   - Envoie une notification `activity_review_request` à tous les participants
3. **Participant reçoit la notification** → Clique sur "Rate"
4. **App ouvre ReviewDialog** → L'utilisateur laisse un rating et un commentaire
5. **App envoie le review** → `POST /reviews`
6. **Backend sauvegarde** dans la collection `reviews` MongoDB

---

## 11. Vérification automatique des activités passées

Il faut ajouter une vérification automatique pour marquer les activités passées comme terminées et envoyer les notifications de review.

### Option 1 : Cron Job (Recommandé)

Créez un fichier `activities/activities-cron.service.ts` :

```typescript
import { Injectable } from '@nestjs/common';
import { Cron, CronExpression } from '@nestjs/schedule';
import { InjectModel } from '@nestjs/mongoose';
import { Model } from 'mongoose';
import { Activity } from './schemas/activity.schema';
import { NotificationsService } from '../notifications/notifications.service';

@Injectable()
export class ActivitiesCronService {
  constructor(
    @InjectModel(Activity.name) private activityModel: Model<Activity>,
    private notificationsService: NotificationsService
  ) {}

  /**
   * Vérifier toutes les minutes si des activités sont passées
   * et les marquer comme terminées + envoyer les notifications
   */
  @Cron(CronExpression.EVERY_MINUTE)
  async checkAndCompletePastActivities() {
    const now = new Date();
    
    // Trouver toutes les activités non terminées dont la date/heure est passée
    const pastActivities = await this.activityModel.find({
      isCompleted: { $ne: true },
      $expr: {
        $lt: [
          {
            $dateFromString: {
              dateString: { $concat: ['$date', 'T', '$time'] }
            }
          },
          now
        ]
      }
    }).populate('creator', 'name');

    for (const activity of pastActivities) {
      // Marquer l'activité comme terminée
      activity.isCompleted = true;
      await activity.save();

      // Envoyer des notifications de review UNIQUEMENT pour les activités coach (avec price > 0)
      // Les activités individuelles (gratuites) ne nécessitent pas de review
      if (activity.price && activity.price > 0) {
        const participants = activity.participantIds || [];
        const participantsToNotify = participants.filter(
          (p: any) => p.toString() !== activity.creator._id.toString()
        );

        // Créer les notifications pour chaque participant
        for (const participantId of participantsToNotify) {
          await this.notificationsService.createNotification({
            userId: participantId.toString(),
            type: 'activity_review_request',
            title: 'Rate Your Session',
            message: `How was your last coach session "${activity.title}"? Tap to leave a rating and review.`,
            metadata: {
              activityId: activity._id.toString(),
              activityName: activity.title,
              activityTitle: activity.title
            }
          });
        }
      }

      console.log(`Activity ${activity._id} marked as completed and notifications sent`);
    }
  }
}
```

Ajoutez le service dans `activities/activities.module.ts` :

```typescript
import { ActivitiesCronService } from './activities-cron.service';

@Module({
  // ...
  providers: [
    ActivitiesService,
    ActivitiesCronService, // Ajouter ici
  ],
  // ...
})
export class ActivitiesModule {}
```

Activez le module Schedule dans `app.module.ts` :

```typescript
import { ScheduleModule } from '@nestjs/schedule';

@Module({
  imports: [
    ScheduleModule.forRoot(), // Ajouter ici
    // ... autres modules
  ],
  // ...
})
export class AppModule {}
```

### Option 2 : Vérification lors de la récupération des activités

Dans `activities/activities.service.ts`, modifiez `getActivities` :

```typescript
async getActivities(visibility?: string, sportType?: string): Promise<Activity[]> {
  const query: any = {};

  if (visibility) {
    query.visibility = visibility;
  }

  if (sportType) {
    query.sportType = sportType;
  }

  // Filtrer les activités terminées
  query.isCompleted = { $ne: true };

  const activities = await this.activityModel
    .find(query)
    .populate('creator', 'name profileImageUrl')
    .sort({ createdAt: -1 })
    .exec();

  // Vérifier et marquer automatiquement les activités passées
  const now = new Date();
  const activitiesToComplete = activities.filter(activity => {
    try {
      const activityDateTime = new Date(`${activity.date}T${activity.time}`);
      return activityDateTime < now;
    } catch (e) {
      return false;
    }
  });

  // Marquer comme terminées et envoyer les notifications
  for (const activity of activitiesToComplete) {
    await this.completeActivityAutomatically(activity._id.toString());
  }

  // Retourner uniquement les activités non passées
  return activities.filter(activity => {
    try {
      const activityDateTime = new Date(`${activity.date}T${activity.time}`);
      return activityDateTime >= now;
    } catch (e) {
      return true; // En cas d'erreur, garder l'activité
    }
  });
}

private async completeActivityAutomatically(activityId: string) {
  const activity = await this.activityModel.findById(activityId);
  if (!activity || activity.isCompleted) {
    return;
  }

  // Marquer comme terminée
  activity.isCompleted = true;
  await activity.save();

      // Envoyer les notifications UNIQUEMENT pour les activités coach (avec price > 0)
      // Les activités individuelles (gratuites) ne nécessitent pas de review
      if (activity.price && activity.price > 0) {
        const participants = activity.participantIds || [];
        const participantsToNotify = participants.filter(
          (p: any) => p.toString() !== activity.creator._id.toString()
        );

        for (const participantId of participantsToNotify) {
          await this.notificationsService.createNotification({
            userId: participantId.toString(),
            type: 'activity_review_request',
            title: 'Rate Your Session',
            message: `How was your last coach session "${activity.title}"? Tap to leave a rating and review.`,
            metadata: {
              activityId: activity._id.toString(),
              activityName: activity.title,
              activityTitle: activity.title
            }
          });
        }
      }
}
```

---

## Notes importantes

- Un utilisateur ne peut laisser qu'un seul review par activité (index unique sur `activityId + userId`)
- Les activités terminées sont automatiquement filtrées de la liste home
- Les activités passées (date + time < maintenant) sont automatiquement marquées comme terminées
- Les notifications sont envoyées automatiquement aux participants quand une activité est passée
- Les notifications sont envoyées uniquement aux participants (pas au créateur)
- **Recommandation** : Utiliser l'Option 1 (Cron Job) pour une meilleure performance et éviter de vérifier à chaque requête

