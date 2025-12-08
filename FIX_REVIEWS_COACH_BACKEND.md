# 🔧 Fix Backend - Endpoint `/reviews/coach`

## 📋 Fichiers à modifier

1. `reviews/reviews.controller.ts` - Ajouter logs et corriger la logique
2. `reviews/reviews.service.ts` - Corriger `getReviewsByActivityIds`
3. `activities/activities.service.ts` - Vérifier `getActivitiesByCreator`

---

## 1️⃣ Controller (`reviews.controller.ts`)

```typescript
import { Controller, Get, Query, UseGuards, Request } from '@nestjs/common';
import { JwtAuthGuard } from '../auth/guards/jwt-auth.guard';
import { ReviewsService } from './reviews.service';
import { ActivitiesService } from '../activities/activities.service';
import { UsersService } from '../users/users.service';

@Controller('reviews')
export class ReviewsController {
  constructor(
    private readonly reviewsService: ReviewsService,
    private readonly activitiesService: ActivitiesService,
    private readonly usersService: UsersService,
  ) {}

  @Get('coach')
  @UseGuards(JwtAuthGuard)
  async getCoachReviews(
    @Request() req,
    @Query('limit') limit: number = 50
  ) {
    const coachId = req.user.sub;
    
    console.log(`[DEBUG] Getting reviews for coach: ${coachId}`);
    
    // 1. Récupérer toutes les activités créées par ce coach
    const coachActivities = await this.activitiesService.getActivitiesByCreator(coachId);
    console.log(`[DEBUG] Coach has ${coachActivities.length} activities`);
    
    if (coachActivities.length === 0) {
      console.log(`[DEBUG] No activities found for coach ${coachId}`);
      return {
        reviews: [],
        averageRating: 0,
        totalReviews: 0
      };
    }
    
    // 2. Récupérer les IDs des activités
    const activityIds = coachActivities.map(a => {
      const id = a._id ? a._id.toString() : a.id;
      return id;
    });
    console.log(`[DEBUG] Activity IDs:`, activityIds);
    
    // 3. Récupérer les reviews pour ces activités
    const reviews = await this.reviewsService.getReviewsByActivityIds(activityIds, limit);
    console.log(`[DEBUG] Found ${reviews.length} reviews`);
    
    // 4. Enrichir avec les informations utilisateur et activité
    const enrichedReviews = await Promise.all(
      reviews.map(async (review) => {
        const activity = coachActivities.find(
          a => {
            const activityId = a._id ? a._id.toString() : a.id;
            const reviewActivityId = review.activityId ? 
              (typeof review.activityId === 'object' ? review.activityId.toString() : review.activityId.toString()) :
              null;
            return activityId === reviewActivityId;
          }
        );
        
        // Populate userId
        let user = null;
        if (review.userId) {
          if (typeof review.userId === 'object' && review.userId.name) {
            // Déjà populé
            user = review.userId;
          } else {
            // Besoin de populate
            const userId = typeof review.userId === 'object' ? 
              review.userId._id.toString() : 
              review.userId.toString();
            user = await this.usersService.getUserById(userId);
          }
        }
        
        return {
          _id: review._id.toString(),
          id: review._id.toString(),
          activityId: typeof review.activityId === 'object' ? 
            review.activityId.toString() : 
            review.activityId.toString(),
          activityTitle: activity?.title || null,
          userId: typeof review.userId === 'object' ? 
            review.userId._id.toString() : 
            review.userId.toString(),
          userName: user?.name || 'Anonymous',
          userAvatar: user?.profileImageUrl || null,
          rating: review.rating,
          comment: review.comment || null,
          createdAt: review.createdAt.toISOString()
        };
      })
    );
    
    // 5. Calculer la moyenne
    const totalRating = reviews.reduce((sum, r) => sum + r.rating, 0);
    const averageRating = reviews.length > 0 ? totalRating / reviews.length : 0;
    
    console.log(`[DEBUG] Returning ${enrichedReviews.length} reviews with average ${averageRating}`);
    
    return {
      reviews: enrichedReviews,
      averageRating: Math.round(averageRating * 10) / 10,
      totalReviews: reviews.length
    };
  }

  @Get('coach/debug')
  @UseGuards(JwtAuthGuard)
  async debugCoachReviews(@Request() req) {
    const coachId = req.user.sub;
    
    // 1. Toutes les activités du coach
    const coachActivities = await this.activitiesService.getActivitiesByCreator(coachId);
    
    // 2. Tous les reviews (sans filtre)
    const allReviews = await this.reviewsService.findAll();
    
    // 3. Reviews pour les activités du coach
    const activityIds = coachActivities.map(a => {
      return a._id ? a._id.toString() : a.id;
    });
    const reviewsForCoach = await this.reviewsService.getReviewsByActivityIds(activityIds, 50);
    
    // 4. Vérifier chaque review individuellement
    const reviewActivitiesInfo = await Promise.all(
      allReviews.map(async (review) => {
        const activity = await this.activitiesService.getActivityById(
          typeof review.activityId === 'object' ? 
            review.activityId.toString() : 
            review.activityId.toString()
        );
        const activityId = typeof review.activityId === 'object' ? 
          review.activityId.toString() : 
          review.activityId.toString();
        
        return {
          reviewId: review._id.toString(),
          activityId: activityId,
          activityTitle: activity?.title || 'NOT FOUND',
          activityCreator: activity?.creator ? 
            (typeof activity.creator === 'object' ? 
              activity.creator._id.toString() : 
              activity.creator.toString()) : 
            'UNKNOWN',
          isCoachActivity: activityIds.includes(activityId)
        };
      })
    );
    
    return {
      coachId,
      coachActivitiesCount: coachActivities.length,
      coachActivityIds: activityIds,
      allReviewsCount: allReviews.length,
      reviewsForCoachCount: reviewsForCoach.length,
      reviewActivitiesInfo
    };
  }
}
```

---

## 2️⃣ Service (`reviews.service.ts`)

```typescript
import { Injectable } from '@nestjs/common';
import { InjectModel } from '@nestjs/mongoose';
import { Model } from 'mongoose';
import { Review, ReviewDocument } from './schemas/review.schema';
import * as mongoose from 'mongoose';

@Injectable()
export class ReviewsService {
  constructor(
    @InjectModel(Review.name) private reviewModel: Model<ReviewDocument>,
  ) {}

  async getReviewsByActivityIds(activityIds: string[], limit: number = 50) {
    // Convertir les IDs en ObjectId
    const objectIds = activityIds.map(id => {
      try {
        return new mongoose.Types.ObjectId(id);
      } catch (e) {
        console.error(`[DEBUG] Invalid activityId: ${id}`, e);
        return null;
      }
    }).filter(id => id !== null);
    
    if (objectIds.length === 0) {
      console.log(`[DEBUG] No valid activity IDs`);
      return [];
    }
    
    console.log(`[DEBUG] Searching reviews for ${objectIds.length} activities`);
    
    const reviews = await this.reviewModel
      .find({ 
        activityId: { $in: objectIds }
      })
      .populate('userId', 'name profileImageUrl')
      .sort({ createdAt: -1 })
      .limit(limit)
      .exec();
    
    console.log(`[DEBUG] Found ${reviews.length} reviews`);
    return reviews;
  }

  async findAll() {
    return await this.reviewModel.find({}).exec();
  }
}
```

---

## 3️⃣ Activities Service (`activities.service.ts`)

Ajoutez cette méthode si elle n'existe pas :

```typescript
async getActivitiesByCreator(creatorId: string) {
  console.log(`[DEBUG] Getting activities for creator: ${creatorId}`);
  
  const activities = await this.activityModel
    .find({ 
      $or: [
        { creator: creatorId },
        { 'creator._id': creatorId }
      ]
    })
    .exec();
  
  console.log(`[DEBUG] Found ${activities.length} activities for creator ${creatorId}`);
  return activities;
}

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

1. **Appeler l'endpoint de debug** :
   ```bash
   GET /reviews/coach/debug
   Authorization: Bearer <JWT_TOKEN>
   ```

2. **Vérifier les logs** dans la console backend pour voir :
   - Combien d'activités le coach a créées
   - Combien de reviews sont trouvés
   - Les IDs des activités

3. **Appeler l'endpoint normal** :
   ```bash
   GET /reviews/coach?limit=50
   Authorization: Bearer <JWT_TOKEN>
   ```

---

## ✅ Checklist

- [ ] Ajouter les logs de debug dans le controller
- [ ] Corriger `getReviewsByActivityIds` pour gérer les ObjectId
- [ ] Vérifier que `getActivitiesByCreator` fonctionne
- [ ] Tester avec `/reviews/coach/debug`
- [ ] Vérifier les logs backend
- [ ] Tester avec `/reviews/coach`

