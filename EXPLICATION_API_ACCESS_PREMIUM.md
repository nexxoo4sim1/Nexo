# 🔌 Qu'est-ce que "API Access" dans Premium Platinum ?

## 📖 Explication Simple

**API Access** (Accès API) signifie que les utilisateurs Premium Platinum peuvent accéder directement aux données de votre application via une **interface de programmation (API)** pour intégrer vos données dans leurs propres applications, sites web, ou outils.

---

## 🎯 En Pratique : À Quoi Ça Sert ?

### Exemple 1 : Coach Professionnel
Un coach veut créer son propre site web pour afficher ses activités sportives créées sur votre plateforme.

**Sans API Access** : 
- ❌ Il doit tout copier manuellement
- ❌ Pas de synchronisation automatique

**Avec API Access** :
- ✅ Son site web peut récupérer automatiquement ses activités
- ✅ Les données se synchronisent en temps réel
- ✅ Il peut créer des intégrations personnalisées

### Exemple 2 : Application de Statistiques
Un développeur veut créer une application pour analyser les statistiques des activités sportives.

**Avec API Access** :
- ✅ Il peut récupérer toutes les activités
- ✅ Analyser les données
- ✅ Créer des graphiques personnalisés
- ✅ Exporter vers Excel, Google Sheets, etc.

### Exemple 3 : Automatisation
Un organisateur d'événements veut automatiser la création d'activités depuis son système.

**Avec API Access** :
- ✅ Créer des activités automatiquement depuis un formulaire externe
- ✅ Intégrer avec des calendriers (Google Calendar, Outlook)
- ✅ Envoyer des notifications personnalisées

---

## 🔑 Différence avec l'Application Mobile

| Aspect | Application Mobile | API Access |
|--------|-------------------|------------|
| **Interface** | Écran tactile (UI) | Code/programmation |
| **Accès** | Pour les utilisateurs finaux | Pour les développeurs |
| **Utilisation** | Cliquer, naviguer | Faire des requêtes HTTP |
| **Exemple** | Ouvrir l'app → Voir activités | `GET /api/activities` → Recevoir données JSON |

---

## 📋 Fonctionnalités de l'API Access

### 1. **Récupérer les Activités**
```bash
GET /api/activities
Authorization: Bearer {API_TOKEN}

# Retourne :
{
  "activities": [
    {
      "id": "...",
      "title": "Match de Football",
      "date": "2025-12-15",
      "participants": 10,
      ...
    }
  ]
}
```

### 2. **Créer des Activités**
```bash
POST /api/activities
Authorization: Bearer {API_TOKEN}
Content-Type: application/json

{
  "title": "Nouvelle Activité",
  "sportType": "Basketball",
  "date": "2025-12-20",
  ...
}
```

### 3. **Récupérer les Statistiques**
```bash
GET /api/analytics
Authorization: Bearer {API_TOKEN}

# Retourne :
{
  "totalActivities": 50,
  "totalRevenue": 2500,
  "averageParticipants": 12,
  ...
}
```

---

## 🔐 Sécurité : API Token

Les utilisateurs Premium Platinum reçoivent un **API Token** (clé d'API) unique :

```
sk_live_abc123xyz789...
```

Ce token permet :
- ✅ D'authentifier les requêtes API
- ✅ D'identifier l'utilisateur
- ✅ De limiter l'accès aux données de l'utilisateur uniquement
- ✅ De suivre l'utilisation de l'API

**Important** : Ce token doit rester secret et ne jamais être partagé !

---

## 💡 Pourquoi C'est Premium Platinum ?

**API Access** est une fonctionnalité avancée réservée aux utilisateurs Premium Platinum car :

1. **Ressources serveur** : Chaque requête API consomme des ressources
2. **Maintenance** : Il faut maintenir et documenter l'API
3. **Support** : Les utilisateurs peuvent avoir besoin d'aide technique
4. **Valeur ajoutée** : C'est une fonctionnalité très puissante pour les utilisateurs avancés

---

## 📝 Documentation API

Pour les utilisateurs Premium Platinum, vous devrez fournir :

1. **Base URL de l'API** :
   ```
   https://apinest-production.up.railway.app/api/
   ```

2. **Documentation des endpoints** :
   - Liste de tous les endpoints disponibles
   - Exemples de requêtes
   - Format des réponses

3. **Guide de démarrage** :
   - Comment obtenir un API Token
   - Comment faire sa première requête
   - Exemples de code (JavaScript, Python, etc.)

---

## 🚀 Exemple d'Utilisation Réelle

### Scénario : Coach qui veut un site web

```javascript
// JavaScript - Récupérer les activités du coach
async function getMyActivities() {
  const response = await fetch('https://apinest-production.up.railway.app/api/activities', {
    headers: {
      'Authorization': 'Bearer sk_live_abc123...',
      'Content-Type': 'application/json'
    }
  });
  
  const data = await response.json();
  console.log(data.activities); // Affiche toutes les activités
}
```

```python
# Python - Créer une activité automatiquement
import requests

headers = {
    'Authorization': 'Bearer sk_live_abc123...',
    'Content-Type': 'application/json'
}

data = {
    'title': 'Match de Tennis',
    'sportType': 'Tennis',
    'date': '2025-12-25',
    'time': '14:00',
    'location': 'Court Central',
    'maxParticipants': 4
}

response = requests.post(
    'https://apinest-production.up.railway.app/api/activities',
    headers=headers,
    json=data
)
```

---

## 🔧 Implémentation Backend

### 1. Créer un Endpoint pour Générer un API Token

```typescript
// subscription.controller.ts
@Post('api-token')
@UseGuards(JwtAuthGuard)
async generateApiToken(@Request() req) {
  const userId = req.user.sub;
  
  // Vérifier que l'utilisateur a Premium Platinum
  const subscription = await this.subscriptionService.getCurrentSubscription(userId);
  
  if (!subscription || subscription.type !== SubscriptionType.PREMIUM_PLATINUM) {
    throw new ForbiddenException('API Access requires Premium Platinum subscription');
  }
  
  // Générer un API Token unique
  const apiToken = this.generateApiToken(userId);
  
  // Sauvegarder dans la base de données
  await this.saveApiToken(userId, apiToken);
  
  return { apiToken };
}
```

### 2. Créer un Guard pour Vérifier l'API Token

```typescript
// api-token.guard.ts
@Injectable()
export class ApiTokenGuard implements CanActivate {
  async canActivate(context: ExecutionContext): Promise<boolean> {
    const request = context.switchToHttp().getRequest();
    const apiToken = request.headers['authorization']?.replace('Bearer ', '');
    
    if (!apiToken) {
      throw new UnauthorizedException('API Token required');
    }
    
    // Vérifier que le token existe et est valide
    const user = await this.validateApiToken(apiToken);
    
    if (!user) {
      throw new UnauthorizedException('Invalid API Token');
    }
    
    // Vérifier que l'utilisateur a toujours Premium Platinum
    const subscription = await this.getSubscription(user.id);
    if (subscription?.type !== SubscriptionType.PREMIUM_PLATINUM) {
      throw new ForbiddenException('API Access requires Premium Platinum subscription');
    }
    
    request.user = user;
    return true;
  }
}
```

### 3. Protéger les Endpoints API

```typescript
// activities.controller.ts
@Controller('api/activities')
export class ApiActivitiesController {
  @Get()
  @UseGuards(ApiTokenGuard) // Utiliser ApiTokenGuard au lieu de JwtAuthGuard
  async getActivities(@Request() req) {
    const userId = req.user.sub;
    
    // Retourner uniquement les activités de l'utilisateur
    return this.activitiesService.getUserActivities(userId);
  }
  
  @Post()
  @UseGuards(ApiTokenGuard)
  async createActivity(@Request() req, @Body() createActivityDto: CreateActivityDto) {
    const userId = req.user.sub;
    
    return this.activitiesService.create(userId, createActivityDto);
  }
}
```

---

## 📊 Fonctionnalités Disponibles avec API Access

Voici ce que les utilisateurs Premium Platinum pourraient faire avec l'API :

| Fonctionnalité | Endpoint | Description |
|----------------|----------|-------------|
| **Lister les activités** | `GET /api/activities` | Récupérer toutes les activités |
| **Créer une activité** | `POST /api/activities` | Créer une nouvelle activité |
| **Modifier une activité** | `PUT /api/activities/:id` | Modifier une activité existante |
| **Supprimer une activité** | `DELETE /api/activities/:id` | Supprimer une activité |
| **Récupérer les participants** | `GET /api/activities/:id/participants` | Liste des participants |
| **Statistiques** | `GET /api/analytics` | Statistiques et analytics |
| **Exporter les données** | `GET /api/export` | Exporter en CSV/JSON |

---

## 🎯 Pour Résumer

**API Access** permet aux utilisateurs Premium Platinum de :
- ✅ Accéder à leurs données via des requêtes HTTP
- ✅ Intégrer vos données dans leurs applications/sites
- ✅ Automatiser des tâches répétitives
- ✅ Créer des outils personnalisés

C'est comme donner les "clés" de leurs données pour qu'ils puissent les utiliser comme ils veulent !

---

## 💡 Est-ce Nécessaire Maintenant ?

**Réponse courte** : Non, ce n'est pas urgent pour l'instant.

Vous pouvez :
1. ✅ Laisser "API Access" comme fonctionnalité future
2. ✅ L'implémenter plus tard quand vous aurez des utilisateurs Premium Platinum
3. ✅ Commencer par documenter comment ça fonctionnera

**Pour l'instant, concentrez-vous sur** :
- ✅ Faire fonctionner les abonnements (Free, Premium Normal, Premium Gold)
- ✅ Le paiement Stripe
- ✅ Les fonctionnalités de base

L'API Access peut être ajoutée plus tard ! 🚀

---

**En résumé : API Access = Accès programmatique aux données pour créer des intégrations personnalisées.** 🔌

