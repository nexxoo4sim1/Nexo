# 🔍 Debug - Pourquoi les Reviews ne s'affichent pas dans le Coach Dashboard

## 📊 Problème

Dans le Coach Dashboard, l'onglet "Feedback" affiche :
- "Average Rating from 0 events"
- "No reviews yet"
- Rating: 0.0

## 🔍 Étapes de Diagnostic

### 1. Vérifier les Logs Android

Ouvrez Logcat et filtrez par `CoachDashboardViewModel`. Vous devriez voir :

```
⭐ Loading reviews...
⭐ Reviews response: code=200, isSuccessful=true
✅ Reviews loaded: count=X, avgRating=Y
📋 Reviews data: [...]
🔄 Mapping review: userName=..., rating=..., activityTitle=...
📊 Updating UI state: averageRating=..., totalReviews=..., reviewItems.size=...
✅ UI state updated. Current reviews count: X
```

**Si vous voyez `count=0`** → Le backend retourne une liste vide (voir section Backend ci-dessous)

**Si vous voyez `count>0` mais `reviewItems.size=0`** → Problème de mapping (voir section Mapping ci-dessous)

**Si vous voyez `reviewItems.size>0` mais l'UI affiche "No reviews yet"** → Problème d'affichage (voir section UI ci-dessous)

### 2. Vérifier la Réponse API

Dans Logcat, cherchez la réponse brute de l'API :

```
ResponseBodyInterceptor: Raw response body captured: {"reviews":[...], "averageRating":..., "totalReviews":...}
```

**Si `reviews` est un tableau vide `[]`** → Le backend ne trouve pas de reviews (voir section Backend)

**Si `reviews` contient des données** → Le problème est dans le mapping ou l'affichage

### 3. Vérifier le Backend

#### A. Vérifier que l'endpoint existe

```bash
# Tester l'endpoint directement
curl -X GET "https://apinest-production.up.railway.app/reviews/coach?limit=50" \
  -H "Authorization: Bearer YOUR_TOKEN"
```

**Si vous obtenez 404** → L'endpoint n'existe pas, voir `FIX_REVIEWS_COACH_BACKEND.md`

**Si vous obtenez 200 avec `{"reviews":[], "averageRating":0, "totalReviews":0}`** → Le backend ne trouve pas de reviews

#### B. Vérifier dans MongoDB

Connectez-vous à MongoDB et exécutez :

```javascript
// 1. Trouver votre userId (coach)
db.users.findOne({ email: "votre-email@example.com" }, { _id: 1, name: 1 })

// 2. Trouver les activités créées par ce coach
db.activities.find({ creator: ObjectId("VOTRE_USER_ID") }, { _id: 1, title: 1, price: 1, isCompleted: 1 })

// 3. Trouver les reviews pour ces activités
db.reviews.find({ activityId: { $in: [ObjectId("ACTIVITY_ID_1"), ObjectId("ACTIVITY_ID_2")] } })

// 4. Vérifier que les activités sont complétées
db.activities.find({ 
  creator: ObjectId("VOTRE_USER_ID"), 
  isCompleted: true,
  price: { $gt: 0 }
})
```

**Si aucune activité complétée n'est trouvée** → Les activités doivent être marquées comme complétées pour avoir des reviews

**Si des reviews existent mais ne sont pas retournées** → Voir `FIX_REVIEWS_COACH_BACKEND.md` pour corriger le backend

### 4. Vérifier le Mapping

Dans `CoachDashboardViewModel.kt`, le mapping transforme `CoachReviewDto` en `CoachReviewItem` :

```kotlin
val reviewItems = reviewsData.reviews.map { review ->
    val reviewerName = review.userName ?: "Anonymous"
    // ...
    CoachReviewItem(
        id = review.id ?: review._id,
        reviewerName = reviewerName,
        // ...
    )
}
```

**Vérifiez que** :
- `review.userName` n'est pas `null` (sinon utilise "Anonymous")
- `review.rating` est entre 1 et 5
- `review.activityTitle` n'est pas `null` (sinon utilise "Session")
- `review.createdAt` est au format ISO 8601

### 5. Vérifier l'UI

Dans `CoachDashboardScreen.kt`, l'UI vérifie :

```kotlin
if (reviews.isEmpty()) {
    // Affiche "No reviews yet"
} else {
    // Affiche les reviews
}
```

**Vérifiez que** :
- `state.reviews` est bien passé à `FeedbackTabContent`
- `reviews` n'est pas `null` mais une liste vide `[]`
- Le `LazyColumn` est bien rendu

## ✅ Solutions

### Solution 1 : Backend ne retourne pas de reviews

**Problème** : L'endpoint `/reviews/coach` retourne `{"reviews":[], "averageRating":0, "totalReviews":0}`

**Causes possibles** :
1. Aucune activité complétée créée par le coach
2. Aucune review n'a été soumise pour ces activités
3. Le backend ne trouve pas les activités du coach

**Solution** :
1. Vérifiez que vous avez des activités **complétées** avec `price > 0`
2. Vérifiez que des participants ont soumis des reviews pour ces activités
3. Vérifiez que le backend implémente correctement `/reviews/coach` (voir `FIX_REVIEWS_COACH_BACKEND.md`)

### Solution 2 : Problème de mapping

**Problème** : Le backend retourne des reviews mais elles ne sont pas mappées correctement

**Solution** : Vérifiez la structure de `CoachReviewDto` dans `ReviewApiService.kt` :

```kotlin
data class CoachReviewDto(
    val _id: String,
    val id: String? = null,
    val activityId: String,
    val activityTitle: String? = null,
    val userId: String,
    val userName: String? = null,  // ⚠️ Peut être null
    val userAvatar: String? = null,
    val rating: Int,
    val comment: String? = null,
    val createdAt: String
)
```

**Si `userName` est toujours `null`** → Le backend ne populate pas correctement les données utilisateur

### Solution 3 : Problème d'affichage

**Problème** : Les reviews sont dans le state mais ne s'affichent pas

**Solution** : Ajoutez un log dans `FeedbackTabContent` :

```kotlin
@Composable
private fun FeedbackTabContent(
    averageRating: Double,
    totalReviews: Int,
    reviews: List<CoachReviewItem>,
    isLoading: Boolean,
    modifier: Modifier = Modifier
) {
    android.util.Log.d("FeedbackTabContent", "📊 Reviews count: ${reviews.size}, averageRating: $averageRating, totalReviews: $totalReviews")
    
    // ... reste du code
}
```

## 🧪 Test Rapide

1. **Créer une activité coach** (avec `price > 0`)
2. **Marquer l'activité comme complétée** (via l'API ou manuellement dans MongoDB)
3. **Soumettre une review** pour cette activité (via l'app ou l'API)
4. **Vérifier dans MongoDB** que la review existe
5. **Rafraîchir le Coach Dashboard** et vérifier les logs

## 📝 Checklist

- [ ] Vérifier les logs Android (`CoachDashboardViewModel`)
- [ ] Vérifier la réponse API brute (`ResponseBodyInterceptor`)
- [ ] Tester l'endpoint backend directement (curl)
- [ ] Vérifier dans MongoDB que les reviews existent
- [ ] Vérifier que les activités sont complétées (`isCompleted: true`)
- [ ] Vérifier que les activités ont un prix (`price > 0`)
- [ ] Vérifier le mapping dans `CoachDashboardViewModel`
- [ ] Vérifier l'affichage dans `FeedbackTabContent`

## 🎯 Résultat Attendu

Après correction, vous devriez voir :
- Rating > 0.0
- "Average Rating from X events" (X > 0)
- Liste des reviews affichées
- Plus de "No reviews yet"

