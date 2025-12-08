# 🔧 Correction du Cron Job pour les Activités Passées

## 🐛 Problème Identifié

D'après les logs du backend :
```
[Nest] 32  - 11/29/2025, 11:55:00 PM   DEBUG [ActivitiesCronService] Found 3 non-completed activities to check
[Nest] 32  - 11/29/2025, 11:55:00 PM   DEBUG [ActivitiesCronService] No past activities found
```

Le cron job trouve 3 activités non complétées mais ne les détecte **PAS** comme passées.

## ❌ Code Actuel (INCORRECT)

Dans `activities/activities-cron.service.ts`, le cron job utilise :

```typescript
const pastActivities = await this.activityModel.find({
  isCompleted: { $ne: true },
  $expr: {
    $lt: [
      {
        $dateFromString: {
          dateString: { $concat: ['$date', 'T', '$time'] } // ❌ INCORRECT
        }
      },
      now
    ]
  }
}).populate('creator', 'name');
```

**Problème** : Le champ `time` dans MongoDB contient **déjà** la date complète en format ISO 8601 :
- `date`: `"2025-11-30T00:00:00.000Z"`
- `time`: `"2025-11-30T12:27:00.000Z"` (contient déjà la date complète!)

En concaténant `$date + 'T' + $time`, on obtient :
```
"2025-11-30T00:00:00.000Z" + "T" + "2025-11-30T12:27:00.000Z"
= "2025-11-30T00:00:00.000ZT2025-11-30T12:27:00.000Z" ❌ FORMAT INVALIDE
```

## ✅ Solution : Corriger le Cron Job

### Option 1 : Utiliser directement le champ `time` (RECOMMANDÉ)

Si le champ `time` contient déjà la date complète (ISO 8601), utilisez-le directement :

```typescript
import { Injectable, Logger } from '@nestjs/common';
import { Cron, CronExpression } from '@nestjs/schedule';
import { InjectModel } from '@nestjs/mongoose';
import { Model } from 'mongoose';
import { Activity, ActivityDocument } from './schemas/activity.schema';
import { NotificationsService } from '../notifications/notifications.service';

@Injectable()
export class ActivitiesCronService {
  private readonly logger = new Logger(ActivitiesCronService.name);

  constructor(
    @InjectModel(Activity.name) private activityModel: Model<ActivityDocument>,
    private notificationsService: NotificationsService
  ) {}

  @Cron(CronExpression.EVERY_MINUTE)
  async checkAndCompletePastActivities() {
    const now = new Date();
    this.logger.debug(`[ActivitiesCronService] Checking for past activities at ${now.toISOString()}`);

    try {
      // ✅ Récupérer toutes les activités non complétées
      const activities = await this.activityModel.find({
        isCompleted: { $ne: true }
      }).populate('creator', 'name').exec();

      this.logger.debug(`[ActivitiesCronService] Found ${activities.length} non-completed activities to check`);

      let completedCount = 0;

      for (const activity of activities) {
        try {
          // ✅ Utiliser directement le champ 'time' qui contient déjà la date complète
          let activityDateTime: Date | null = null;

          if (activity.time) {
            // Le champ 'time' est déjà en format ISO 8601 complet
            activityDateTime = new Date(activity.time);
          } else if (activity.date) {
            // Fallback : utiliser seulement la date (minuit)
            activityDateTime = new Date(activity.date);
          }

          if (!activityDateTime) {
            this.logger.warn(`[ActivitiesCronService] Activity ${activity._id} has no date/time, skipping`);
            continue;
          }

          // ✅ Vérifier si l'activité est passée
          if (activityDateTime < now) {
            this.logger.log(`[ActivitiesCronService] Activity ${activity._id} (${activity.title}) is past (${activityDateTime.toISOString()}), marking as completed`);

            // Marquer comme complétée
            activity.isCompleted = true;
            await activity.save();

            // ✅ Envoyer des notifications de review UNIQUEMENT pour les activités coach (price > 0)
            if (activity.price && activity.price > 0) {
              const participants = activity.participantIds || [];
              const creatorId = activity.creator?.toString() || (activity.creator as any)?._id?.toString();

              // Notifier tous les participants sauf le créateur
              const participantsToNotify = participants.filter(
                (p: any) => {
                  const participantId = p.toString();
                  return participantId !== creatorId;
                }
              );

              this.logger.log(`[ActivitiesCronService] Sending review notifications to ${participantsToNotify.length} participants`);

              // Créer les notifications pour chaque participant
              for (const participantId of participantsToNotify) {
                try {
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
                } catch (e) {
                  this.logger.error(`[ActivitiesCronService] Failed to send notification to ${participantId}: ${e.message}`);
                }
              }
            }

            completedCount++;
          }
        } catch (e) {
          this.logger.error(`[ActivitiesCronService] Error processing activity ${activity._id}: ${e.message}`, e.stack);
        }
      }

      if (completedCount > 0) {
        this.logger.log(`[ActivitiesCronService] ✅ Marked ${completedCount} activities as completed`);
      } else {
        this.logger.debug(`[ActivitiesCronService] No past activities found`);
      }
    } catch (e) {
      this.logger.error(`[ActivitiesCronService] Error in cron job: ${e.message}`, e.stack);
    }
  }
}
```

### Option 2 : Si `time` ne contient que l'heure (HH:mm)

Si le champ `time` ne contient que l'heure (ex: `"12:27"`), combinez `date` + `time` correctement :

```typescript
// Parser la date et l'heure séparément
const dateStr = activity.date.toISOString().split('T')[0]; // "2025-11-30"
const timeStr = activity.time; // "12:27" ou "12:27:00"

// Combiner date + time
const combinedDateTime = `${dateStr}T${timeStr}:00.000Z`;
const activityDateTime = new Date(combinedDateTime);
```

## 🧪 Test

1. **Vérifier le format des dates dans MongoDB** :
   ```javascript
   db.activities.find({}, { _id: 1, title: 1, date: 1, time: 1, isCompleted: 1 }).limit(3)
   ```

2. **Créer une activité de test avec une date passée** :
   ```javascript
   db.activities.insertOne({
     title: "Test Past Activity",
     date: new Date("2025-11-29T00:00:00.000Z"),
     time: new Date("2025-11-29T10:00:00.000Z"), // Passé
     isCompleted: false,
     // ... autres champs
   })
   ```

3. **Attendre 1 minute** (le cron job s'exécute toutes les minutes)

4. **Vérifier les logs** :
   ```
   [ActivitiesCronService] Activity ... is past (...), marking as completed
   [ActivitiesCronService] ✅ Marked 1 activities as completed
   ```

5. **Vérifier dans MongoDB** :
   ```javascript
   db.activities.findOne({ title: "Test Past Activity" })
   // isCompleted devrait être true
   ```

## 📝 Notes Importantes

1. **Format des dates** : Vérifiez d'abord le format exact de `date` et `time` dans MongoDB
2. **Logs** : Ajoutez des logs pour voir ce qui se passe :
   ```typescript
   this.logger.debug(`Activity ${activity._id}: date=${activity.date}, time=${activity.time}, parsed=${activityDateTime?.toISOString()}, now=${now.toISOString()}`);
   ```
3. **Timezone** : Assurez-vous que les dates sont en UTC pour éviter les problèmes de timezone

## ✅ Checklist

- [ ] Vérifier le format exact de `date` et `time` dans MongoDB
- [ ] Remplacer la query MongoDB incorrecte par la logique JavaScript
- [ ] Ajouter des logs pour déboguer
- [ ] Tester avec une activité passée
- [ ] Vérifier que les activités sont marquées comme complétées
- [ ] Vérifier que les notifications de review sont envoyées

## 🎯 Résultat Attendu

Après la correction, les logs devraient montrer :
```
[ActivitiesCronService] Found 3 non-completed activities to check
[ActivitiesCronService] Activity 692b1636a82ac339d0d058b4 (test) is past (2025-11-29T17:49:00.000Z), marking as completed
[ActivitiesCronService] ✅ Marked 1 activities as completed
```

Au lieu de :
```
[ActivitiesCronService] Found 3 non-completed activities to check
[ActivitiesCronService] No past activities found ❌
```

