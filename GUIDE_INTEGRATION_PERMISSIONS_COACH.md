# 🎯 Guide d'Intégration Complète - Système de Permissions Coach

## 📋 Vue d'ensemble

Ce guide vous accompagne étape par étape pour implémenter le système complet de permissions pour les coachs vérifiés avec :
- **Backend NestJS** : API complète avec vérification des limites
- **Interface Android** : Page professionnelle avec FloatingActionButton
- **Intégration Stripe** : Paiement sécurisé pour les abonnements premium

---

## 🏗️ Architecture Complète

```
┌─────────────────────────────────────────────────────────────┐
│                    APPLICATION ANDROID                       │
│                                                               │
│  ┌──────────────────────────────────────────────────────┐   │
│  │  MainHomeScreen                                       │   │
│  │  └─ FloatingActionButton (FitnessCenter Icon)        │   │
│  │     └─ SubscriptionPlansScreen                        │   │
│  │        ├─ SubscriptionViewModel                       │   │
│  │        ├─ SubscriptionRepository                      │   │
│  │        └─ SubscriptionApiService                     │   │
│  └──────────────────────────────────────────────────────┘   │
│                           │                                  │
│                           ▼                                  │
└─────────────────────────────────────────────────────────────┘
                            │
                            │ HTTP/REST
                            ▼
┌─────────────────────────────────────────────────────────────┐
│                    BACKEND NESTJS                            │
│                                                               │
│  ┌──────────────────────────────────────────────────────┐   │
│  │  SubscriptionController                                │   │
│  │  ├─ GET /subscriptions/plans                          │   │
│  │  ├─ GET /subscriptions/me                             │   │
│  │  ├─ GET /subscriptions/check-limit                    │   │
│  │  ├─ POST /subscriptions                                │   │
│  │  └─ DELETE /subscriptions                               │   │
│  └──────────────────────────────────────────────────────┘   │
│                           │                                  │
│                           ▼                                  │
│  ┌──────────────────────────────────────────────────────┐   │
│  │  SubscriptionService                                   │   │
│  │  ├─ checkActivityLimit()                               │   │
│  │  ├─ incrementActivityCount()                          │   │
│  │  ├─ createOrUpdateSubscription()                      │   │
│  │  └─ getAvailablePlans()                                │   │
│  └──────────────────────────────────────────────────────┘   │
│                           │                                  │
│        ┌──────────────────┴──────────────────┐             │
│        ▼                                       ▼             │
│  ┌──────────────┐                    ┌──────────────┐      │
│  │  Activities   │                    │   Stripe    │      │
│  │   Service     │                    │   Service  │      │
│  │  (Guard)      │                    │             │      │
│  └──────────────┘                    └──────────────┘      │
│                                                               │
│  ┌──────────────────────────────────────────────────────┐   │
│  │  MongoDB - Subscription Collection                    │   │
│  │  └─ userId, type, status, activitiesUsedThisMonth...  │   │
│  └──────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────┘
                            │
                            ▼
                    ┌──────────────┐
                    │    STRIPE    │
                    │   Payment    │
                    └──────────────┘
```

---

## 📝 Étapes d'Implémentation

### Étape 1 : Backend NestJS

#### 1.1 Créer les fichiers backend

Suivez le guide `BACKEND_COACH_PERMISSIONS_COMPLETE.md` pour créer :

1. **Schéma Subscription** (`subscription.schema.ts`)
2. **DTOs** (dans `dto/`)
3. **Service Subscription** (`subscription.service.ts`)
4. **Controller Subscription** (`subscription.controller.ts`)
5. **Guard** (`subscription.guard.ts`)
6. **Service Stripe** (`stripe.service.ts`)
7. **Modules** (`subscription.module.ts`, `stripe.module.ts`)

#### 1.2 Modifier Activities Service

```typescript
// src/activities/activities.service.ts
import { SubscriptionService } from '../subscription/subscription.service';

@Injectable()
export class ActivitiesService {
  constructor(
    // ... autres dépendances
    private subscriptionService: SubscriptionService,
  ) {}

  async createActivity(userId: string, createActivityDto: CreateActivityDto) {
    // Vérifier la limite
    const limitCheck = await this.subscriptionService.checkActivityLimit(userId);
    if (!limitCheck.canCreate) {
      throw new ForbiddenException(limitCheck.message || 'Activity limit reached');
    }

    // Créer l'activité
    const activity = await this.createActivityInDatabase(createActivityDto);

    // Incrémenter le compteur
    await this.subscriptionService.incrementActivityCount(userId);

    return activity;
  }
}
```

#### 1.3 Ajouter le Guard dans Activities Controller

```typescript
// src/activities/activities.controller.ts
import { SubscriptionLimitGuard } from '../subscription/subscription.guard';

@Controller('activities')
export class ActivitiesController {
  @Post()
  @UseGuards(JwtAuthGuard, SubscriptionLimitGuard)
  async createActivity(@Request() req, @Body() createActivityDto: CreateActivityDto) {
    return this.activitiesService.createActivity(req.user.userId, createActivityDto);
  }
}
```

#### 1.4 Configurer les modules dans app.module.ts

```typescript
// src/app.module.ts
import { SubscriptionModule } from './subscription/subscription.module';
import { StripeModule } from './stripe/stripe.module';

@Module({
  imports: [
    // ... autres modules
    SubscriptionModule,
    StripeModule,
  ],
})
export class AppModule {}
```

#### 1.5 Configuration .env

```env
# Stripe
STRIPE_SECRET_KEY=sk_test_...
STRIPE_PUBLISHABLE_KEY=pk_test_...
STRIPE_PRICE_PREMIUM_NORMAL=price_...
STRIPE_PRICE_PREMIUM_GOLD=price_...
STRIPE_PRICE_PREMIUM_PLATINUM=price_...
```

---

### Étape 2 : Interface Android

#### 2.1 Créer les fichiers Android

Suivez le guide `ANDROID_COACH_PERMISSIONS_UI.md` pour créer :

1. **Modèles** (`SubscriptionModels.kt`)
2. **API Service** (`SubscriptionApiService.kt`)
3. **Repository** (`SubscriptionRepository.kt`)
4. **ViewModel** (`SubscriptionViewModel.kt`)
5. **UI** (`SubscriptionPlansScreen.kt`)

#### 2.2 Ajouter l'API Service dans RetrofitClient

```kotlin
// app/src/main/java/com/example/damandroid/api/RetrofitClient.kt

object RetrofitClient {
    // ... code existant ...
    
    val subscriptionApiService: SubscriptionApiService = retrofit.create(SubscriptionApiService::class.java)
}
```

#### 2.3 Ajouter le FloatingActionButton dans MainHomeScreen

```kotlin
// app/src/main/java/com/example/damandroid/MainActivity.kt

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun MainHomeScreen(
    onLogout: () -> Unit = {}
) {
    var activeTab by remember { mutableStateOf("home") }
    var overlay by remember { mutableStateOf<OverlayScreen?>(null) }
    val context = LocalContext.current
    
    // ... ViewModels existants ...
    
    // Ajouter SubscriptionViewModel
    val subscriptionRepository = remember {
        SubscriptionRepository(
            SubscriptionRemoteDataSourceImpl(
                RetrofitClient.subscriptionApiService
            )
        )
    }
    val subscriptionViewModel = remember {
        SubscriptionViewModel(subscriptionRepository)
    }
    
    // ... code existant ...
    
    Scaffold(
        // ... paramètres existants ...
        floatingActionButton = {
            // Vérifier si l'utilisateur est un coach vérifié
            val isCoachVerified = remember {
                mutableStateOf(false)
            }
            
            LaunchedEffect(Unit) {
                val user = com.example.damandroid.auth.UserSession.user
                isCoachVerified.value = user?.isCoachVerified == true
            }
            
            if (isCoachVerified.value) {
                FloatingActionButton(
                    onClick = {
                        overlay = OverlayScreen.SubscriptionPlans
                    },
                    containerColor = appColors.accentPurple,
                    contentColor = Color.White,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FitnessCenter,
                        contentDescription = "Plans d'abonnement",
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    ) { paddingValues ->
        // ... contenu existant ...
        
        // Gérer l'overlay pour les subscriptions
        when (overlay) {
            is OverlayScreen.SubscriptionPlans -> {
                SubscriptionPlansScreen(
                    viewModel = subscriptionViewModel,
                    onBack = { overlay = null },
                    onSubscribe = { planType, paymentMethodId ->
                        if (paymentMethodId != null) {
                            // Gérer Stripe PaymentSheet
                            // TODO: Intégrer avec Stripe
                        } else {
                            subscriptionViewModel.subscribeToPlan(planType)
                        }
                    }
                )
            }
            // ... autres overlays ...
        }
    }
}

// Ajouter dans OverlayScreen
sealed class OverlayScreen {
    // ... autres overlays ...
    object SubscriptionPlans : OverlayScreen()
}
```

---

### Étape 3 : Intégration Stripe (Optionnel pour plans payants)

#### 3.1 Configuration Stripe dans Android

```kotlin
// Dans MainActivity.kt
class MainActivity : ComponentActivity() {
    // ... code existant ...
    
    // PaymentSheet pour les abonnements
    private var subscriptionPaymentSheet: PaymentSheet? = null
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // ... code existant ...
        
        // Initialiser PaymentSheet pour subscriptions
        val stripePublishableKey = getString(R.string.stripe_publishable_key)
        PaymentConfiguration.init(applicationContext, stripePublishableKey)
    }
}
```

#### 3.2 Gérer les paiements dans SubscriptionPlansScreen

```kotlin
// Dans SubscriptionPlansScreen.kt
@Composable
fun SubscriptionPlansScreen(
    viewModel: SubscriptionViewModel,
    onBack: () -> Unit,
    onSubscribe: (String, String?) -> Unit,
    paymentSheet: PaymentSheet? = null
) {
    // ... code existant ...
    
    // Dans SubscriptionPlanCard, modifier le bouton
    Button(
        onClick = {
            if (plan.type == "free") {
                viewModel.subscribeToPlan(plan.type)
            } else {
                // Pour les plans payants, créer un PaymentMethod
                // et appeler onSubscribe avec le paymentMethodId
                // Voir la documentation Stripe Android SDK
            }
        }
    ) {
        // ... texte du bouton ...
    }
}
```

---

## 🧪 Tests

### Test Backend

1. **Tester les endpoints** :
   ```bash
   # Récupérer les plans
   GET /subscriptions/plans
   Authorization: Bearer <token>
   
   # Vérifier les limites
   GET /subscriptions/check-limit
   Authorization: Bearer <token>
   
   # Créer une subscription FREE
   POST /subscriptions
   Authorization: Bearer <token>
   Body: { "type": "free" }
   ```

2. **Tester la création d'activité** :
   ```bash
   POST /activities
   Authorization: Bearer <token>
   # Devrait vérifier les limites automatiquement
   ```

### Test Android

1. **Vérifier que le FAB apparaît** pour les coaches vérifiés
2. **Tester l'affichage des plans** dans SubscriptionPlansScreen
3. **Tester l'abonnement FREE** (sans paiement)
4. **Tester la vérification des limites** avant création d'activité

---

## 🐛 Dépannage

### Problème : Le FAB n'apparaît pas

**Solution** :
- Vérifier que `UserSession.user?.isCoachVerified == true`
- Vérifier que le coach est bien vérifié dans la base de données

### Problème : Erreur 403 lors de la création d'activité

**Solution** :
- Vérifier que la subscription est active
- Vérifier que les limites ne sont pas atteintes
- Vérifier les logs backend pour le message d'erreur

### Problème : Les plans ne se chargent pas

**Solution** :
- Vérifier que l'endpoint `/subscriptions/plans` fonctionne
- Vérifier le token d'authentification
- Vérifier les logs Android pour les erreurs réseau

---

## 📊 Types d'Abonnements

| Type | Prix | Activités/mois | Fonctionnalités |
|------|------|----------------|-----------------|
| **FREE** | 0€ | 1 (gratuite) | Coach vérifié uniquement |
| **PREMIUM_NORMAL** | 9.99€ | 5 | Analytics avancés |
| **PREMIUM_GOLD** | 19.99€ | 10 | Support prioritaire, Branding, Mise en avant |
| **PREMIUM_PLATINUM** | 29.99€ | Illimité | Tous les avantages + Accès API |

---

## ✅ Checklist Finale

- [ ] Backend NestJS implémenté
- [ ] Schéma Subscription créé dans MongoDB
- [ ] Endpoints testés et fonctionnels
- [ ] Guard ajouté dans Activities Controller
- [ ] Interface Android créée
- [ ] FAB ajouté dans MainHomeScreen
- [ ] SubscriptionPlansScreen fonctionnelle
- [ ] Intégration Stripe (optionnel)
- [ ] Tests effectués
- [ ] Documentation mise à jour

---

## 🎉 Résultat Final

Une fois tout implémenté, vous aurez :

1. **Un système complet de permissions** pour les coachs vérifiés
2. **Une interface professionnelle** avec FloatingActionButton
3. **Une vérification automatique** des limites avant création d'activité
4. **Une intégration Stripe** pour les abonnements payants
5. **Une expérience utilisateur fluide** et intuitive

---

**Le système est maintenant prêt à être utilisé ! 🚀**

