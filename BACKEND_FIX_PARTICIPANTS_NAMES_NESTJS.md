# 🔧 Fix Backend - Participants affichés sans noms

## 📋 Problème

L'endpoint `GET /activities/:id/participants` retourne les participants mais **sans leurs noms** (le champ `name` est `null`). Cela cause l'affichage de "Participant fdae" au lieu des vrais noms.

## ✅ Solution : Corriger `getActivityParticipants` dans le backend

### Étape 1 : Vérifier le schéma Activity

Assurez-vous que le schéma `Activity` définit correctement le champ `participantIds` :

```typescript
// activities/schemas/activity.schema.ts
import { Prop, Schema, SchemaFactory } from '@nestjs/mongoose';
import { Document, Types } from 'mongoose';

@Schema({ timestamps: true })
export class Activity extends Document {
  // ... autres champs
  
  @Prop({ type: [Types.ObjectId], ref: 'User', default: [] })
  participantIds: Types.ObjectId[];
  
  // ... autres champs
}

export const ActivitySchema = SchemaFactory.createForClass(Activity);
```

### Étape 2 : Corriger la méthode `getActivityParticipants` dans `activities.service.ts`

**Remplacez la méthode `getActivityParticipants` par ce code :**

```typescript
// activities/activities.service.ts
import { Injectable, Logger } from '@nestjs/common';
import { InjectModel } from '@nestjs/mongoose';
import { Model } from 'mongoose';
import { Activity, ActivityDocument } from './schemas/activity.schema';

@Injectable()
export class ActivitiesService {
  private readonly logger = new Logger(ActivitiesService.name);

  constructor(
    @InjectModel(Activity.name) private activityModel: Model<ActivityDocument>,
    // ... autres dépendances
  ) {}

  async getActivityParticipants(activityId: string): Promise<any[]> {
    this.logger.debug(`[getActivityParticipants] Getting participants for activity: ${activityId}`);
    
    // ✅ Récupérer l'activité avec populate pour obtenir les informations complètes des participants
    const activity = await this.activityModel
      .findById(activityId)
      .populate({
        path: 'participantIds',
        select: 'name profileImageUrl _id', // ✅ Sélectionner les champs nécessaires
        model: 'User'
      })
      .exec();

    if (!activity) {
      this.logger.warn(`[getActivityParticipants] Activity ${activityId} not found`);
      throw new NotFoundException('Activity not found');
    }

    if (!activity.participantIds || activity.participantIds.length === 0) {
      this.logger.debug(`[getActivityParticipants] No participants found for activity ${activityId}`);
      return [];
    }

    // ✅ Convertir les participants peuplés en DTO
    const participants: any[] = [];
    
    // Filtrer les participants null/undefined
    const validParticipants = activity.participantIds.filter(p => p != null);
    
    for (const participant of validParticipants) {
      // Vérifier que le participant est bien peuplé (populated)
      if (participant && participant._id) {
        // ✅ Extraire le nom - gérer les cas où participant est un objet User ou un ObjectId
        let participantName: string | null = null;
        let participantAvatar: string | null = null;
        let participantId: string;

        if (typeof participant === 'object' && participant.name !== undefined) {
          // Participant est peuplé (objet User)
          participantName = participant.name || null;
          participantAvatar = participant.profileImageUrl || null;
          participantId = participant._id.toString();
        } else {
          // Participant n'est pas peuplé (ObjectId) - ne devrait pas arriver avec populate
          this.logger.warn(`[getActivityParticipants] Participant ${participant} is not populated`);
          participantId = participant.toString();
        }

        participants.push({
          _id: participantId,
          id: participantId,
          name: participantName, // ✅ Retourner le nom (peut être null si l'utilisateur n'a pas de nom)
          profileImageUrl: participantAvatar,
          joinedAt: null, // TODO: Ajouter si disponible dans le schéma
          isHost: false // TODO: Comparer avec activity.creator
        });

        this.logger.debug(
          `[getActivityParticipants] Participant ${participantId}: name=${participantName || 'null'}, avatar=${participantAvatar || 'null'}`
        );
      }
    }

    this.logger.log(`[getActivityParticipants] Returning ${participants.length} participants for activity ${activityId}`);
    return participants;
  }
}
```

### Étape 3 : Vérifier le contrôleur `activities.controller.ts`

Assurez-vous que le contrôleur appelle correctement la méthode :

```typescript
// activities/activities.controller.ts
import { Controller, Get, Param, UseGuards } from '@nestjs/common';
import { JwtAuthGuard } from '../auth/jwt-auth.guard';
import { ActivitiesService } from './activities.service';

@Controller('activities')
export class ActivitiesController {
  constructor(private readonly activitiesService: ActivitiesService) {}

  @Get(':id/participants')
  @UseGuards(JwtAuthGuard) // ✅ Authentification requise
  async getActivityParticipants(@Param('id') id: string) {
    const participants = await this.activitiesService.getActivityParticipants(id);
    return {
      participants: participants
    };
  }
}
```

### Étape 4 : Vérifier le DTO de réponse (optionnel)

Si vous utilisez un DTO pour la réponse, assurez-vous qu'il inclut le champ `name` :

```typescript
// activities/dto/activity-participant.dto.ts
export class ActivityParticipantDto {
  _id: string;
  id?: string;
  name: string | null; // ✅ Peut être null
  profileImageUrl?: string | null;
  joinedAt?: string | null;
  isHost?: boolean;
}
```

## 🔍 Vérification dans MongoDB

Connectez-vous à MongoDB et vérifiez que les participants sont bien référencés :

```javascript
// 1. Vérifier une activité spécifique
db.activities.findOne({
  _id: ObjectId("VOTRE_ACTIVITY_ID")
}, {
  _id: 1,
  title: 1,
  participantIds: 1
})

// 2. Vérifier que les participants existent dans la collection users
db.users.find({
  _id: { $in: [ObjectId("PARTICIPANT_ID_1"), ObjectId("PARTICIPANT_ID_2")] }
}, {
  _id: 1,
  name: 1,
  profileImageUrl: 1
})

// 3. Tester la requête avec populate (simulation)
// Note: Cette requête ne fonctionne que dans Mongoose, pas directement dans MongoDB shell
```

## 🧪 Test

1. **Redémarrer le backend**
2. **Appeler l'endpoint** :
   ```bash
   curl -X GET "https://apinest-production.up.railway.app/activities/VOTRE_ACTIVITY_ID/participants" \
     -H "Authorization: Bearer YOUR_TOKEN"
   ```

3. **Vérifier la réponse JSON** - Devrait contenir les noms :
   ```json
   {
     "participants": [
       {
         "_id": "6929ac53a788275eb19568eb",
         "id": "6929ac53a788275eb19568eb",
         "name": "Hachani Mohamed", // ✅ Nom présent
         "profileImageUrl": "https://...",
         "joinedAt": null,
         "isHost": false
       },
       {
         "_id": "6921d5a722b82871fe4b7fd7",
         "id": "6921d5a722b82871fe4b7fd7",
         "name": "Chahine Tabbabi", // ✅ Nom présent
         "profileImageUrl": "https://...",
         "joinedAt": null,
         "isHost": false
       }
     ]
   }
   ```

4. **Vérifier les logs backend** - Vous devriez voir :
   ```
   [getActivityParticipants] Getting participants for activity: ...
   [getActivityParticipants] Participant ...: name=Hachani Mohamed, avatar=...
   [getActivityParticipants] Returning X participants for activity ...
   ```

## ⚠️ Points Importants

1. **`populate()` est essentiel** : Sans `populate('participantIds')`, vous obtiendrez seulement des ObjectIds, pas les objets User complets.

2. **Vérifier la référence** : Assurez-vous que `participantIds` dans le schéma Activity référence bien la collection `User` :
   ```typescript
   @Prop({ type: [Types.ObjectId], ref: 'User', default: [] })
   participantIds: Types.ObjectId[];
   ```

3. **Gérer les cas null** : Certains utilisateurs peuvent ne pas avoir de nom. Dans ce cas, `name` sera `null`, et le frontend utilisera un fallback.

4. **Performance** : `populate()` fait une requête supplémentaire à MongoDB. Si vous avez beaucoup de participants, considérez l'utilisation de `lean()` ou d'une agrégation.

## ✅ Résultat Attendu

Après cette correction :
- ✅ L'endpoint `/activities/:id/participants` retourne les participants avec leurs noms
- ✅ Les participants s'affichent avec leurs vrais noms dans l'app
- ✅ Plus besoin de "Participant fdae" ou "Unknown"

## 📝 Checklist

- [ ] Vérifier que le schéma `Activity` définit `participantIds` avec `ref: 'User'`
- [ ] Modifier `getActivityParticipants` pour utiliser `populate('participantIds')`
- [ ] Vérifier que le contrôleur appelle correctement la méthode
- [ ] Tester l'endpoint avec Postman ou curl
- [ ] Vérifier que les noms sont retournés dans la réponse JSON
- [ ] Vérifier que les participants s'affichent correctement dans l'app

