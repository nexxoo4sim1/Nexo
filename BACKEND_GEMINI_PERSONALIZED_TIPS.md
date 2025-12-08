# 🔧 Backend : Ajouter les conseils personnalisés à la réponse Gemini

## 📋 Objectif

Modifier l'endpoint `/ai-coach/suggestions` pour que Gemini retourne aussi des **conseils personnalisés** (nasy7) basés sur toutes les données de l'utilisateur (Strava, profil, activités, etc.), en plus des suggestions d'activités.

---

## 1. Mise à jour du DTO de réponse

**src/ai-coach/dto/suggestions-response.dto.ts**

```typescript
import { IsString, IsNumber, IsArray, ValidateNested, IsOptional } from 'class-validator';
import { Type } from 'class-transformer';

export class SuggestedActivityDto {
  @IsString()
  id: string;

  @IsString()
  title: string;

  @IsString()
  sportType: string;

  @IsString()
  location: string;

  @IsString()
  date: string;

  @IsString()
  time: string;

  @IsNumber()
  participants: number;

  @IsNumber()
  maxParticipants: number;

  @IsString()
  level: string;

  @IsNumber()
  matchScore: number;
}

// ✅ NOUVEAU : DTO pour les conseils personnalisés
export class PersonalizedTipDto {
  @IsString()
  id: string;

  @IsString()
  title: string;

  @IsString()
  description: string;

  @IsString()
  icon: string;

  @IsString()
  category: string; // "training", "nutrition", "recovery", "motivation", "health"

  @IsOptional()
  @IsString()
  priority?: string; // "high", "medium", "low"
}

export class AICoachSuggestionsResponseDto {
  @IsArray()
  @ValidateNested({ each: true })
  @Type(() => SuggestedActivityDto)
  suggestions: SuggestedActivityDto[];

  // ✅ NOUVEAU : Ajouter les conseils personnalisés
  @IsOptional()
  @IsArray()
  @ValidateNested({ each: true })
  @Type(() => PersonalizedTipDto)
  personalizedTips?: PersonalizedTipDto[];
}
```

---

## 2. Mise à jour du Service pour générer les conseils

**src/ai-coach/ai-coach.service.ts**

Modifier la méthode `getPersonalizedSuggestions` pour inclure la génération de conseils :

```typescript
async getPersonalizedSuggestions(
  userId: string,
  request: AICoachSuggestionsRequestDto,
): Promise<AICoachSuggestionsResponseDto> {
  try {
    // Récupérer les activités disponibles
    const activities = await this.activityModel
      .find({ visibility: 'public' })
      .limit(20)
      .populate('creator', 'name email profileImageUrl')
      .exec();

    // ✅ NOUVEAU : Récupérer les données utilisateur complètes
    const user = await this.userModel.findById(userId).exec();
    const userActivities = await this.activityModel
      .find({ creator: userId })
      .sort({ createdAt: -1 })
      .limit(10)
      .exec();

    if (!this.geminiApiKey || this.geminiApiKey === '') {
      return this.generateFallbackSuggestions(request, activities);
    }

      // ✅ Utiliser gemini-1.5-flash (rapide et efficace) ou gemini-1.5-pro (plus performant)
      const model = this.genAI.getGenerativeModel({ model: 'gemini-1.5-flash' });

    // ✅ Construire un prompt enrichi avec toutes les données
    const context = this.buildRichContext(request, user, userActivities, activities);

    // ✅ Prompt pour suggestions + conseils
    const prompt = `Tu es un coach sportif IA personnalisé. Voici les données complètes de l'utilisateur:

${context}

**TÂCHE 1 : Suggestions d'activités**
Propose 3 activités sportives personnalisées parmi la liste fournie qui correspondent au profil de l'utilisateur.

**TÂCHE 2 : Conseils personnalisés (Nasy7)**
Basé sur toutes les données (statistiques Strava, profil, historique d'activités), génère 3-5 conseils personnalisés pertinents pour améliorer sa performance, santé, ou motivation.

Format de réponse JSON (STRICT):
{
  "suggestions": [
    {
      "id": "ID_activité_existant",
      "title": "Titre",
      "sportType": "Type",
      "location": "Lieu",
      "date": "JJ/MM/AAAA",
      "time": "HH:MM",
      "participants": nombre,
      "maxParticipants": nombre,
      "level": "niveau",
      "matchScore": score_0_100
    }
  ],
  "personalizedTips": [
    {
      "id": "tip-1",
      "title": "Titre du conseil",
      "description": "Description détaillée du conseil personnalisé",
      "icon": "🔥", // Emoji approprié
      "category": "training", // ou "nutrition", "recovery", "motivation", "health"
      "priority": "high" // ou "medium", "low"
    }
  ]
}

IMPORTANT:
- Utilise uniquement les IDs d'activités qui existent dans la liste
- Les conseils doivent être personnalisés selon les données réelles
- Les catégories possibles: training, nutrition, recovery, motivation, health
- Les icônes doivent être des emojis pertinents`;

    const result = await model.generateContent(prompt);
    const response = await result.response;
    const text = response.text();

    // Parser la réponse JSON
    const parsed = this.parseGeminiJSONResponse(text);

    // Retourner suggestions + conseils
    return {
      suggestions: parsed.suggestions || [],
      personalizedTips: parsed.personalizedTips || [],
    };
  } catch (error) {
    console.error('Error in Gemini AI Coach:', error);
    return this.generateFallbackSuggestions(request, activities);
  }
}

// ✅ NOUVEAU : Construire un contexte enrichi avec toutes les données
private buildRichContext(
  request: AICoachSuggestionsRequestDto,
  user: any,
  userActivities: any[],
  availableActivities: any[]
): string {
  let context = `**Données Strava de la semaine:**
- Entraînements: ${request.workouts}
- Calories brûlées: ${request.calories}
- Minutes d'activité: ${request.minutes}
- Série (streak): ${request.streak} jours`;

  if (user) {
    context += `\n\n**Profil utilisateur:**
- Nom: ${user.name || 'Non spécifié'}
- Localisation: ${user.location || 'Non spécifiée'}
- Sports préférés: ${user.sportsInterests?.join(', ') || 'Aucun'}
- Niveau XP: ${user.currentLevel || 1}
- Total XP: ${user.totalXp || 0}`;
  }

  if (userActivities && userActivities.length > 0) {
    context += `\n\n**Historique des activités:**
L'utilisateur a créé ${userActivities.length} activités récemment:`;
    userActivities.slice(0, 5).forEach((act, idx) => {
      context += `\n${idx + 1}. ${act.sportType} - ${act.title} (${act.level})`;
    });
  }

  context += `\n\n**Activités disponibles dans l'app:**`;
  availableActivities.slice(0, 10).forEach((act, idx) => {
    context += `\n${idx + 1}. ID: ${act._id} - ${act.title} (${act.sportType}) - ${act.location} - ${act.date} ${act.time} - Niveau: ${act.level} - Participants: ${act.participants}/${act.maxParticipants || 10}`;
  });

  return context;
}

// ✅ NOUVEAU : Parser la réponse JSON complète
private parseGeminiJSONResponse(text: string): any {
  try {
    // Nettoyer la réponse (enlever markdown code blocks si présent)
    let cleanText = text.trim();
    if (cleanText.startsWith('```json')) {
      cleanText = cleanText.replace(/```json\n?/g, '').replace(/```\n?/g, '');
    } else if (cleanText.startsWith('```')) {
      cleanText = cleanText.replace(/```\n?/g, '');
    }

    const parsed = JSON.parse(cleanText);
    return parsed;
  } catch (e) {
    console.error('Failed to parse Gemini JSON response:', e);
    console.error('Raw response:', text);
    return { suggestions: [], personalizedTips: [] };
  }
}

// ✅ Mise à jour du fallback pour inclure des conseils par défaut
private generateFallbackSuggestions(
  request: AICoachSuggestionsRequestDto,
  activities: any[]
): AICoachSuggestionsResponseDto {
  const suggestions: SuggestedActivityDto[] = activities.slice(0, 3).map(activity => ({
    id: activity._id.toString(),
    title: activity.title,
    sportType: activity.sportType,
    location: activity.location,
    date: activity.date,
    time: activity.time,
    participants: activity.participants || 0,
    maxParticipants: activity.maxParticipants || 10,
    level: activity.level,
    matchScore: 70 + Math.floor(Math.random() * 20),
  }));

  // ✅ Conseils par défaut si Gemini n'est pas disponible
  const defaultTips: PersonalizedTipDto[] = [
    {
      id: 'default-tip-1',
      title: 'Maintenez votre série',
      description: `Vous avez une série de ${request.streak} jours ! Continuez à vous entraîner régulièrement pour maintenir cette habitude.`,
      icon: '🔥',
      category: 'motivation',
      priority: 'high',
    },
    {
      id: 'default-tip-2',
      title: 'Augmentez progressivement',
      description: `Cette semaine, vous avez fait ${request.workouts} entraînements. Essayez d'en ajouter 1 ou 2 de plus la semaine prochaine.`,
      icon: '📈',
      category: 'training',
      priority: 'medium',
    },
    {
      id: 'default-tip-3',
      title: 'Récupération active',
      description: 'N\'oubliez pas de prendre du temps pour récupérer entre les séances d\'entraînement.',
      icon: '🧘',
      category: 'recovery',
      priority: 'medium',
    },
  ];

  return {
    suggestions,
    personalizedTips: defaultTips,
  };
}
```

---

## 3. Mise à jour du Controller

**src/ai-coach/ai-coach.controller.ts**

Assurez-vous que le controller récupère bien l'utilisateur depuis le token JWT :

```typescript
@Post('suggestions')
@UseGuards(JwtAuthGuard)
async getSuggestions(
  @Request() req, // Contient req.user après authentification JWT
  @Body() requestDto: AICoachSuggestionsRequestDto,
): Promise<AICoachSuggestionsResponseDto> {
  const userId = req.user.sub; // ID de l'utilisateur depuis le token JWT
  
  return await this.aiCoachService.getPersonalizedSuggestions(
    userId,
    requestDto,
  );
}
```

---

## 4. Résumé des changements

### ✅ Ce qui change :

1. **DTO de réponse** : Ajout de `personalizedTips?: PersonalizedTipDto[]`
2. **Service Gemini** : 
   - Récupération des données utilisateur complètes
   - Prompt enrichi avec toutes les données
   - Génération de conseils personnalisés en plus des suggestions
3. **Parser JSON** : Mise à jour pour parser les deux types de données
4. **Fallback** : Inclut des conseils par défaut

### 📊 Données utilisées pour les conseils :

- Statistiques Strava (workouts, calories, minutes, streak)
- Profil utilisateur (nom, localisation, sports préférés, XP)
- Historique des activités créées
- Activités disponibles dans l'app

### 🎯 Catégories de conseils :

- `training` : Techniques, progression, intensité
- `nutrition` : Alimentation, hydratation
- `recovery` : Repos, récupération
- `motivation` : Encouragement, objectifs
- `health` : Santé générale, prévention

---

## ✅ Test

Après implémentation, vous devriez voir dans la réponse :

```json
{
  "suggestions": [...],
  "personalizedTips": [
    {
      "id": "tip-1",
      "title": "Conseil personnalisé",
      "description": "Basé sur vos données...",
      "icon": "🔥",
      "category": "training",
      "priority": "high"
    }
  ]
}
```

Les conseils s'afficheront automatiquement dans l'onglet "For You" de l'application Android ! 🎉

