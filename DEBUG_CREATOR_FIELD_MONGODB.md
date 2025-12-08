# 🔍 Debug - Format du champ `creator` dans MongoDB

## 📋 Problème Identifié

Les logs montrent :
1. `getActivitiesByCreator` trouve **0 activités** avec la requête `$or`
2. Le fallback MongoDB direct trouve aussi **0 activités**
3. **MAIS** `ReviewsService.getActivityById()` trouve bien les activités créées par le coach

**Conclusion** : Le format du champ `creator` dans MongoDB est différent de ce que nous pensons.

## 🔍 Étape 1 : Vérifier le format exact dans MongoDB

Connectez-vous à MongoDB et exécutez ces requêtes pour comprendre le format exact :

```javascript
// 1. Vérifier une activité spécifique qui existe (d'après les logs)
db.activities.findOne({
  _id: ObjectId("692b00a20629298af4b1727c") // testmsh
}, {
  _id: 1,
  title: 1,
  creator: 1,
  isCompleted: 1,
  price: 1
})

// 2. Vérifier toutes les activités et leur format de creator
db.activities.find({}, {
  _id: 1,
  title: 1,
  creator: 1
}).limit(10).forEach(function(activity) {
  print("Activity: " + activity.title);
  print("Creator type: " + typeof activity.creator);
  print("Creator value: " + JSON.stringify(activity.creator));
  print("---");
})

// 3. Chercher avec différentes variantes
var coachId = ObjectId("6929ac53a788275eb19568eb");

// Variante 1: ObjectId direct
db.activities.find({ creator: coachId }).count()

// Variante 2: String
db.activities.find({ creator: "6929ac53a788275eb19568eb" }).count()

// Variante 3: Objet avec _id
db.activities.find({ "creator._id": coachId }).count()

// Variante 4: Objet avec id (sans underscore)
db.activities.find({ "creator.id": coachId }).count()

// Variante 5: toString() comparison
db.activities.find({}).forEach(function(activity) {
  var creatorStr = activity.creator ? activity.creator.toString() : null;
  if (creatorStr === "6929ac53a788275eb19568eb") {
    print("Found: " + activity.title);
  }
})
```

## ✅ Solution Alternative : Utiliser `getActivities` avec filtre `creator`

Si `getActivitiesByCreator` ne fonctionne pas, modifiez `getCoachReviews` pour utiliser `getActivities` avec le paramètre `creatorId` :

```typescript
// Dans reviews.service.ts
async getCoachReviews(coachId: string, limit: number = 50) {
  this.logger.log(`[getCoachReviews] Fetching reviews for coach: ${coachId}`);
  
  // ✅ Option 1 : Utiliser getActivities avec filtre creator (si disponible)
  const allCoachActivities = await this.activitiesService.getActivities(
    undefined, // visibility
    undefined, // sportType
    undefined, // location
    undefined, // level
    coachId,   // creatorId ✅
    undefined, // participantId
    undefined, // isCompleted
    1000,      // limit (grand nombre pour récupérer toutes)
    1          // page
  );
  
  this.logger.log(`[getCoachReviews] Found ${allCoachActivities.length} activities for coach ${coachId}`);
  
  // ✅ Filtrer seulement les activités complétées avec prix > 0
  const completedCoachActivities = allCoachActivities.filter(
    activity => activity.isCompleted === true && activity.price > 0
  );
  
  this.logger.log(`[getCoachReviews] Found ${completedCoachActivities.length} completed coach activities`);
  
  if (completedCoachActivities.length === 0) {
    // ✅ Option 2 : Fallback - Récupérer directement depuis les reviews
    this.logger.warn(`[getCoachReviews] No activities found via getActivities, trying fallback from reviews...`);
    
    const allReviews = await this.reviewModel.find({}).exec();
    this.logger.log(`[getCoachReviews] Total reviews in database: ${allReviews.length}`);
    
    // Pour chaque review, vérifier si l'activité est créée par le coach
    const coachActivityIds = new Set<string>();
    for (const review of allReviews) {
      const activityId = typeof review.activityId === 'object' ? 
        review.activityId.toString() : 
        review.activityId.toString();
      
      try {
        const activity = await this.activitiesService.getActivityById(activityId);
        if (activity) {
          // Vérifier le creator (gérer différents formats)
          const activityCreatorId = typeof activity.creator === 'object' && activity.creator !== null
            ? (activity.creator._id ? activity.creator._id.toString() : activity.creator.toString())
            : activity.creator?.toString() || '';
          
          if (activityCreatorId === coachId) {
            coachActivityIds.add(activityId);
            this.logger.log(`[getCoachReviews] Activity ${activityId} created by ${coachId}, title: ${activity.title}`);
          }
        }
      } catch (e) {
        this.logger.warn(`[getCoachReviews] Error fetching activity ${activityId}: ${e.message}`);
      }
    }
    
    if (coachActivityIds.size === 0) {
      this.logger.warn(`[getCoachReviews] No activities found for coach ${coachId}, returning empty reviews`);
      return {
        reviews: [],
        averageRating: 0,
        totalReviews: 0
      };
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
    
    this.logger.log(`[getCoachReviews] Found ${reviews.length} reviews for coach ${coachId}`);
    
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
        
        const user = typeof review.userId === 'object' && review.userId !== null
          ? review.userId
          : await this.usersService.getUserById(userId);
        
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
  
  // ✅ Si on a trouvé des activités via getActivities, continuer normalement
  const activityIds = completedCoachActivities.map(activity => activity._id.toString());
  
  const reviews = await this.reviewModel
    .find({ 
      activityId: { $in: activityIds }
    })
    .populate('userId', 'name profileImageUrl')
    .limit(limit)
    .sort({ createdAt: -1 })
    .exec();
  
  this.logger.log(`[getCoachReviews] Found ${reviews.length} reviews for coach ${coachId}`);
  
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
      
      const user = typeof review.userId === 'object' && review.userId !== null
        ? review.userId
        : await this.usersService.getUserById(userId);
      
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

## 🎯 Solution Recommandée (Temporaire)

**En attendant de corriger `getActivitiesByCreator`, utilisez le fallback dans `getCoachReviews`** qui récupère les activités directement depuis les reviews. Cette solution fonctionne déjà (comme le montrent les logs), il suffit de l'utiliser comme méthode principale.

## 📝 Checklist

1. [ ] Exécuter les requêtes MongoDB pour identifier le format exact du champ `creator`
2. [ ] Modifier `getCoachReviews` pour utiliser le fallback (qui fonctionne déjà)
3. [ ] Tester l'endpoint `/reviews/coach`
4. [ ] Vérifier que les reviews s'affichent dans le Coach Dashboard
5. [ ] (Optionnel) Corriger `getActivitiesByCreator` une fois le format identifié

