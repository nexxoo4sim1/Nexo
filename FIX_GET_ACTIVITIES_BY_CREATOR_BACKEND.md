# 🔧 Fix Backend - `getActivitiesByCreator` retourne 0 activités

## 🐛 Problème Identifié

D'après les logs du backend :

```
[ReviewsService] [getCoachReviews] Found 0 activities for coach 6929ac53a788275eb19568eb
[ReviewsService] [getCoachReviews] No activities found for coach 6929ac53a788275eb19568eb, returning empty reviews
```

**MAIS** ensuite, le service vérifie les activités des reviews et trouve bien des activités créées par ce coach :

```
[ReviewsService] [getCoachReviews] Activity 692b00a20629298af4b1727c created by 6929ac53a788275eb19568eb, title: testmsh	
[ReviewsService] [getCoachReviews] Activity 692af9cd2c227f35ed141630 created by 6929ac53a788275eb19568eb, title: awll
[ReviewsService] [getCoachReviews] Activity 692b8e899eee68c1af83016a created by 6929ac53a788275eb19568eb, title: yarabi	
```

**Conclusion** : `getActivitiesByCreator` ne retourne pas les activités alors qu'elles existent.

## ❌ Cause Probable

Le problème est que le champ `creator` dans MongoDB peut être stocké de deux façons :
1. **ObjectId direct** : `creator: ObjectId("6929ac53a788275eb19568eb")`
2. **Objet avec _id** : `creator: { _id: ObjectId("6929ac53a788275eb19568eb"), name: "...", ... }`

Si `getActivitiesByCreator` cherche seulement `creator: creatorId`, elle ne trouvera pas les activités où `creator` est un objet.

## ✅ Solution : Corriger `getActivitiesByCreator`

Dans `activities/activities.service.ts`, la méthode `getActivitiesByCreator` doit gérer **les deux formats** du champ `creator` :

```typescript
import { Types } from 'mongoose';

async getActivitiesByCreator(creatorId: string): Promise<Activity[]> {
  console.log(`[getActivitiesByCreator] Getting activities for creator: ${creatorId}`);
  
  // ✅ Convertir creatorId en ObjectId
  const creatorObjectId = new Types.ObjectId(creatorId);
  
  // ✅ Chercher avec $or pour gérer les deux formats :
  // 1. creator est un ObjectId direct
  // 2. creator est un objet avec _id
  const activities = await this.activityModel
    .find({ 
      $or: [
        { creator: creatorObjectId },
        { 'creator._id': creatorObjectId }
      ]
      // ❌ NE PAS filtrer par isCompleted - retourner TOUTES les activités
    })
    .populate('creator', 'name profileImageUrl')
    .sort({ createdAt: -1 })
    .exec();
  
  console.log(`[getActivitiesByCreator] Found ${activities.length} activities for creator ${creatorId}`);
  
  // Log des premières activités pour debug
  if (activities.length > 0) {
    activities.slice(0, 3).forEach(activity => {
      const creatorInfo = typeof activity.creator === 'object' && activity.creator !== null
        ? (activity.creator._id ? activity.creator._id.toString() : 'unknown')
        : activity.creator?.toString() || 'unknown';
      console.log(`[getActivitiesByCreator] Activity ${activity._id}: title=${activity.title}, creator=${creatorInfo}, isCompleted=${activity.isCompleted}, price=${activity.price}`);
    });
  } else {
    console.warn(`[getActivitiesByCreator] ⚠️ No activities found for creator ${creatorId}. Checking MongoDB directly...`);
    // Vérifier directement dans MongoDB sans populate
    const directCheck = await this.activityModel
      .find({
        $or: [
          { creator: creatorObjectId },
          { 'creator._id': creatorObjectId }
        ]
      })
      .select('_id title creator isCompleted price')
      .limit(5)
      .lean()
      .exec();
    console.log(`[getActivitiesByCreator] Direct MongoDB check found ${directCheck.length} activities`);
    directCheck.forEach(activity => {
      console.log(`[getActivitiesByCreator] Direct check - Activity ${activity._id}: title=${activity.title}, creator type=${typeof activity.creator}, isCompleted=${activity.isCompleted}`);
    });
  }
  
  return activities;
}
```

## 🔍 Vérification dans MongoDB

Connectez-vous à MongoDB et vérifiez :

```javascript
// 1. Vérifier que les activités existent (avec les deux formats possibles)
db.activities.find({ 
  $or: [
    { creator: ObjectId("6929ac53a788275eb19568eb") },
    { "creator._id": ObjectId("6929ac53a788275eb19568eb") }
  ]
}, { 
  _id: 1, 
  title: 1, 
  creator: 1,
  isCompleted: 1, 
  price: 1 
}).limit(5)

// 2. Vérifier le format du champ creator dans une activité spécifique
db.activities.findOne({
  _id: ObjectId("692b8e899eee68c1af83016a")
}, {
  _id: 1,
  title: 1,
  creator: 1
})

// 3. Vérifier les reviews
db.reviews.find({}, {
  _id: 1,
  activityId: 1,
  rating: 1,
  userId: 1
})

// 4. Vérifier que les activités des reviews sont bien créées par le coach
db.activities.find({
  _id: { $in: [
    ObjectId("692b00a20629298af4b1727c"),
    ObjectId("692af9cd2c227f35ed141630"),
    ObjectId("692b8e899eee68c1af83016a")
  ]}
}, {
  _id: 1,
  title: 1,
  creator: 1,
  isCompleted: 1,
  price: 1
})
```

## ✅ Solution Alternative : Filtrer dans `getCoachReviews`

Si vous voulez garder `getActivitiesByCreator` tel quel (filtrant par `isCompleted: true`), modifiez `getCoachReviews` pour récupérer les activités directement depuis les reviews :

```typescript
async getCoachReviews(coachId: string, limit: number = 50) {
  console.log(`[getCoachReviews] Fetching reviews for coach: ${coachId}`);
  
  // ✅ Option 1 : Récupérer TOUTES les activités du coach (complétées ou non)
  const allCoachActivities = await this.activitiesService.getActivitiesByCreator(coachId);
  console.log(`[getCoachReviews] Found ${allCoachActivities.length} activities for coach ${coachId}`);
  
  // ✅ Option 2 : Si getActivitiesByCreator filtre par isCompleted, récupérer directement depuis les reviews
  // Récupérer tous les reviews
  const allReviews = await this.reviewModel.find({}).exec();
  console.log(`[getCoachReviews] Total reviews in database: ${allReviews.length}`);
  
  // Pour chaque review, vérifier si l'activité est créée par le coach
  const coachActivityIds = new Set<string>();
  for (const review of allReviews) {
    const activityId = typeof review.activityId === 'object' ? 
      review.activityId.toString() : 
      review.activityId.toString();
    
    const activity = await this.activitiesService.getActivityById(activityId);
    if (activity && activity.creator.toString() === coachId) {
      coachActivityIds.add(activityId);
      console.log(`[getCoachReviews] Activity ${activityId} created by ${coachId}, title: ${activity.title}`);
    }
  }
  
  // Récupérer les reviews pour ces activités
  const reviews = await this.reviewModel
    .find({ 
      activityId: { $in: Array.from(coachActivityIds) }
    })
    .populate('userId', 'name profileImageUrl')
    .limit(limit)
    .sort({ createdAt: -1 })
    .exec();
  
  // Enrichir avec les informations activité
  const enrichedReviews = await Promise.all(
    reviews.map(async (review) => {
      const activityId = typeof review.activityId === 'object' ? 
        review.activityId.toString() : 
        review.activityId.toString();
      const activity = await this.activitiesService.getActivityById(activityId);
      
      const userId = typeof review.userId === 'object' ? 
        review.userId._id.toString() : 
        review.userId.toString();
      const user = await this.usersService.getUserById(userId);
      
      return {
        _id: review._id.toString(),
        id: review._id.toString(),
        activityId: activityId,
        activityTitle: activity?.title || null,
        userId: userId,
        userName: user?.name || 'Anonymous',
        userAvatar: user?.profileImageUrl || null,
        rating: review.rating,
        comment: review.comment || null,
        createdAt: review.createdAt.toISOString()
      };
    })
  );
  
  // Calculer la moyenne
  const totalRating = reviews.reduce((sum, r) => sum + r.rating, 0);
  const averageRating = reviews.length > 0 ? totalRating / reviews.length : 0;
  
  return {
    reviews: enrichedReviews,
    averageRating: Math.round(averageRating * 10) / 10,
    totalReviews: reviews.length
  };
}
```

## 🎯 Solution Recommandée

**Modifier `getActivitiesByCreator` pour :**
1. **Gérer les deux formats du champ `creator`** (ObjectId direct ou objet avec `_id`)
2. **Retourner TOUTES les activités** (pas seulement les complétées)

**Pourquoi ?**
- Pour les reviews, on a besoin de toutes les activités (complétées ou non)
- Pour les earnings, on filtre déjà par `status: "succeeded"` dans les payments
- C'est plus flexible et réutilisable
- Le champ `creator` peut être stocké de différentes façons selon si `populate()` a été appelé ou non

## 📝 Checklist

- [ ] Vérifier la méthode `getActivitiesByCreator` dans `activities.service.ts`
- [ ] Retirer le filtre `isCompleted: true` si présent
- [ ] Ajouter des logs pour déboguer
- [ ] Tester avec l'endpoint `/reviews/coach`
- [ ] Vérifier que les reviews s'affichent dans le Coach Dashboard

## 🧪 Test

1. **Appeler l'endpoint** :
   ```bash
   curl -X GET "https://apinest-production.up.railway.app/reviews/coach?limit=50" \
     -H "Authorization: Bearer YOUR_TOKEN"
   ```

2. **Vérifier les logs backend** :
   ```
   [getActivitiesByCreator] Found X activities for creator ...
   [getCoachReviews] Found X reviews
   ```

3. **Vérifier la réponse** :
   ```json
   {
     "reviews": [...],
     "averageRating": X.X,
     "totalReviews": X
   }
   ```

## 🎯 Résultat Attendu

Après correction, les logs devraient montrer :
```
[getActivitiesByCreator] Found X activities for creator 6929ac53a788275eb19568eb
[getCoachReviews] Found X reviews
```

Et l'endpoint devrait retourner les reviews au lieu de `{"reviews":[], "averageRating":0, "totalReviews":0}`.

