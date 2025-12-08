# Backend - AI Suggestions avec ChatGPT

## Vue d'ensemble

Ce document explique comment implémenter l'endpoint `/ai-coach/suggestions` qui utilise **ChatGPT** (au lieu de Gemini) pour générer des suggestions d'activités personnalisées basées sur :
- **Données Strava** (activités, performances, historique)
- **Données de l'application** (activités récentes, préférences, historique de participation)

## 📋 Prérequis

- Clé API OpenAI configurée dans `.env`
- Package `openai` installé
- Accès aux données Strava de l'utilisateur

## 🔧 1. Modification de l'endpoint `/ai-coach/suggestions`

### 1.1. DTO de requête enrichi

```typescript
// ai-coach/dto/ai-suggestions-request.dto.ts
import { IsInt, IsOptional, IsArray, IsString, IsObject } from 'class-validator';

export class AISuggestionsRequestDto {
  @IsInt()
  workouts: number;

  @IsInt()
  calories: number;

  @IsInt()
  minutes: number;

  @IsInt()
  streak: number;

  @IsOptional()
  @IsArray()
  @IsString({ each: true })
  sportPreferences?: string[];

  // ✅ NOUVEAU : Données Strava
  @IsOptional()
  @IsObject()
  stravaData?: {
    recentActivities?: Array<{
      type: string; // "Run", "Ride", "Swim", etc.
      distance: number; // en mètres
      duration: number; // en secondes
      averageSpeed?: number; // en m/s
      elevationGain?: number; // en mètres
      date: string; // ISO date
    }>;
    weeklyStats?: {
      totalDistance: number;
      totalTime: number;
      activitiesCount: number;
    };
    favoriteSports?: string[];
    performanceTrend?: "improving" | "stable" | "declining";
  };

  // ✅ NOUVEAU : Données de l'application
  @IsOptional()
  @IsArray()
  @IsString({ each: true })
  recentAppActivities?: string[]; // IDs des activités récentes dans l'app

  @IsOptional()
  @IsArray()
  @IsString({ each: true })
  joinedActivities?: string[]; // IDs des activités auxquelles l'utilisateur a participé

  @IsOptional()
  @IsArray()
  @IsString({ each: true })
  createdActivities?: string[]; // IDs des activités créées par l'utilisateur

  @IsOptional()
  @IsString()
  location?: string; // Localisation de l'utilisateur

  @IsOptional()
  @IsString()
  preferredTimeOfDay?: "morning" | "afternoon" | "evening" | "any";
}
```

### 1.2. Service AI Coach avec ChatGPT

```typescript
// ai-coach/ai-coach.service.ts
import { Injectable, Logger } from '@nestjs/common';
import OpenAI from 'openai';
import { AISuggestionsRequestDto } from './dto/ai-suggestions-request.dto';
import { ActivitiesService } from '../activities/activities.service';

@Injectable()
export class AICoachService {
  private readonly logger = new Logger(AICoachService.name);
  private openai: OpenAI;

  constructor(
    private readonly activitiesService: ActivitiesService
  ) {
    this.openai = new OpenAI({
      apiKey: process.env.OPENAI_API_KEY,
    });
  }

  /**
   * Génère des suggestions d'activités personnalisées avec ChatGPT
   */
  async generateActivitySuggestions(request: AISuggestionsRequestDto) {
    try {
      // 1. Récupérer les activités disponibles dans l'application
      const availableActivities = await this.activitiesService.getActivities({
        visibility: 'public',
        limit: 50
      });

      // 2. Construire le prompt pour ChatGPT
      const prompt = this.buildSuggestionPrompt(request, availableActivities);

      // 3. Appeler ChatGPT
      const completion = await this.openai.chat.completions.create({
        model: 'gpt-4o-mini', // ou 'gpt-4' pour plus de précision
        messages: [
          {
            role: 'system',
            content: `Tu es un coach sportif IA expert qui propose des activités personnalisées basées sur les données de l'utilisateur (Strava et historique de l'application). 
            Analyse les données fournies et suggère les activités les plus pertinentes avec un score de correspondance (match score) de 0 à 100.`
          },
          {
            role: 'user',
            content: prompt
          }
        ],
        temperature: 0.7,
        max_tokens: 2000
      });

      // 4. Parser la réponse de ChatGPT
      const aiResponse = completion.choices[0]?.message?.content;
      if (!aiResponse) {
        throw new Error('No response from ChatGPT');
      }

      // 5. Extraire les suggestions de la réponse JSON
      const suggestions = this.parseChatGPTResponse(aiResponse, availableActivities);

      return {
        suggestions,
        personalizedTips: await this.generatePersonalizedTips(request)
      };
    } catch (error) {
      this.logger.error('Error generating AI suggestions with ChatGPT', error);
      throw error;
    }
  }

  /**
   * Construit le prompt pour ChatGPT
   */
  private buildSuggestionPrompt(request: AISuggestionsRequestDto, availableActivities: any[]): string {
    let prompt = `Analyse les données suivantes de l'utilisateur et suggère les activités les plus pertinentes :

## Données de l'utilisateur :

### Statistiques hebdomadaires :
- Workouts : ${request.workouts}
- Calories brûlées : ${request.calories}
- Minutes d'activité : ${request.minutes}
- Série actuelle : ${request.streak} jours

### Préférences sportives :
${request.sportPreferences?.join(', ') || 'Aucune préférence spécifique'}

`;

    // Ajouter données Strava si disponibles
    if (request.stravaData) {
      prompt += `### Données Strava :
- Activités récentes : ${request.stravaData.recentActivities?.length || 0}
- Sports favoris : ${request.stravaData.favoriteSports?.join(', ') || 'N/A'}
- Tendance de performance : ${request.stravaData.performanceTrend || 'N/A'}

Détails des activités récentes :
${request.stravaData.recentActivities?.slice(0, 5).map(act => 
  `- ${act.type}: ${(act.distance / 1000).toFixed(2)}km, ${(act.duration / 60).toFixed(0)}min, ${new Date(act.date).toLocaleDateString()}`
).join('\n') || 'Aucune activité récente'}

`;
    }

    // Ajouter données de l'application
    if (request.recentAppActivities?.length || request.joinedActivities?.length) {
      prompt += `### Historique dans l'application :
- Activités récentes consultées : ${request.recentAppActivities?.length || 0}
- Activités rejointes : ${request.joinedActivities?.length || 0}
- Activités créées : ${request.createdActivities?.length || 0}

`;
    }

    // Ajouter localisation
    if (request.location) {
      prompt += `### Localisation : ${request.location}\n\n`;
    }

    // Ajouter préférence d'horaire
    if (request.preferredTimeOfDay) {
      prompt += `### Horaire préféré : ${request.preferredTimeOfDay}\n\n`;
    }

    // Ajouter les activités disponibles
    prompt += `## Activités disponibles dans l'application :

${availableActivities.slice(0, 20).map((act, index) => 
  `${index + 1}. **${act.title}**
   - Sport : ${act.sportType}
   - Lieu : ${act.location}
   - Date : ${act.date} à ${act.time}
   - Participants : ${act.participants}/${act.participants || act.maxParticipants || 'N/A'}
   - Niveau : ${act.level}
   - Prix : ${act.price > 0 ? `$${act.price}` : 'Gratuit'}
   - ID : ${act._id}
`).join('\n')}

## Instructions :

1. Analyse les données de l'utilisateur (Strava + application)
2. Identifie les activités les plus pertinentes parmi celles disponibles
3. Pour chaque activité suggérée, calcule un score de correspondance (0-100) basé sur :
   - Correspondance avec les sports favoris
   - Correspondance avec l'historique Strava
   - Correspondance avec les activités précédemment rejointes
   - Correspondance avec le niveau de l'utilisateur
   - Correspondance avec la localisation
   - Correspondance avec l'horaire préféré
4. Retourne un JSON avec le format suivant :

\`\`\`json
{
  "suggestions": [
    {
      "activityId": "id_de_l_activite",
      "matchScore": 85,
      "reason": "Explication courte de pourquoi cette activité est recommandée"
    }
  ]
}
\`\`\`

Suggère entre 3 et 5 activités maximum, triées par score de correspondance décroissant.`;

    return prompt;
  }

  /**
   * Parse la réponse de ChatGPT et enrichit avec les données des activités
   */
  private parseChatGPTResponse(aiResponse: string, availableActivities: any[]): any[] {
    try {
      // Extraire le JSON de la réponse
      const jsonMatch = aiResponse.match(/```json\s*([\s\S]*?)\s*```/) || 
                       aiResponse.match(/\{[\s\S]*\}/);
      
      if (!jsonMatch) {
        this.logger.warn('No JSON found in ChatGPT response');
        return [];
      }

      const parsed = JSON.parse(jsonMatch[1] || jsonMatch[0]);
      const suggestions = parsed.suggestions || [];

      // Enrichir avec les données complètes des activités
      return suggestions.map((suggestion: any) => {
        const activity = availableActivities.find(a => a._id.toString() === suggestion.activityId);
        if (!activity) return null;

        return {
          id: activity._id.toString(),
          title: activity.title,
          sportType: activity.sportType,
          location: activity.location,
          date: activity.date,
          time: activity.time,
          participants: activity.participants?.length || 0,
          maxParticipants: activity.participants || activity.maxParticipants || 0,
          level: activity.level,
          matchScore: suggestion.matchScore || 0,
          reason: suggestion.reason || ''
        };
      }).filter(Boolean);
    } catch (error) {
      this.logger.error('Error parsing ChatGPT response', error);
      return [];
    }
  }

  /**
   * Génère des conseils personnalisés basés sur les données
   */
  private async generatePersonalizedTips(request: AISuggestionsRequestDto): Promise<any[]> {
    // Utiliser l'endpoint existant /ai-coach/personalized-tips
    // ou générer directement ici
    return [];
  }
}
```

### 1.3. Controller mis à jour

```typescript
// ai-coach/ai-coach.controller.ts
import { Controller, Post, Body, UseGuards, Request } from '@nestjs/common';
import { JwtAuthGuard } from '../auth/jwt-auth.guard';
import { AICoachService } from './ai-coach.service';
import { AISuggestionsRequestDto } from './dto/ai-suggestions-request.dto';
import { StravaService } from '../strava/strava.service';
import { ActivitiesService } from '../activities/activities.service';

@Controller('ai-coach')
@UseGuards(JwtAuthGuard)
export class AICoachController {
  constructor(
    private readonly aiCoachService: AICoachService,
    private readonly stravaService: StravaService,
    private readonly activitiesService: ActivitiesService
  ) {}

  @Post('suggestions')
  async getSuggestions(
    @Request() req,
    @Body() request: AISuggestionsRequestDto
  ) {
    const userId = req.user.sub;

    // ✅ Récupérer les données Strava de l'utilisateur
    let stravaData = null;
    try {
      const stravaUser = await this.stravaService.getUserStravaData(userId);
      if (stravaUser) {
        stravaData = {
          recentActivities: stravaUser.recentActivities || [],
          weeklyStats: stravaUser.weeklyStats || {},
          favoriteSports: stravaUser.favoriteSports || [],
          performanceTrend: stravaUser.performanceTrend || 'stable'
        };
      }
    } catch (error) {
      // Strava non connecté ou erreur, continuer sans données Strava
    }

    // ✅ Récupérer les données de l'application
    const userActivities = await this.activitiesService.getUserActivities(userId);
    const recentAppActivities = userActivities.recentlyViewed?.slice(0, 10) || [];
    const joinedActivities = userActivities.joined?.map(a => a._id.toString()) || [];
    const createdActivities = userActivities.created?.map(a => a._id.toString()) || [];

    // ✅ Récupérer la localisation de l'utilisateur
    const userProfile = await this.usersService.getUserProfile(userId);
    const location = userProfile.location;

    // ✅ Construire la requête enrichie
    const enrichedRequest: AISuggestionsRequestDto = {
      ...request,
      stravaData,
      recentAppActivities,
      joinedActivities,
      createdActivities,
      location,
      preferredTimeOfDay: userProfile.preferredTimeOfDay
    };

    // ✅ Générer les suggestions avec ChatGPT
    return await this.aiCoachService.generateActivitySuggestions(enrichedRequest);
  }
}
```

## 📱 2. Modification côté Android

### 2.1. Mettre à jour la requête

```kotlin
// app/src/main/java/com/example/damandroid/api/AICoachApiService.kt
data class AICoachSuggestionsRequest(
    val workouts: Int,
    val calories: Int,
    val minutes: Int,
    val streak: Int,
    val sportPreferences: List<String>? = null,
    // ✅ NOUVEAU : Données Strava
    val stravaData: StravaDataDto? = null,
    // ✅ NOUVEAU : Données de l'application
    val recentAppActivities: List<String>? = null,
    val joinedActivities: List<String>? = null,
    val createdActivities: List<String>? = null,
    val location: String? = null,
    val preferredTimeOfDay: String? = null
)

data class StravaDataDto(
    val recentActivities: List<StravaActivityDto>? = null,
    val weeklyStats: StravaWeeklyStatsDto? = null,
    val favoriteSports: List<String>? = null,
    val performanceTrend: String? = null
)

data class StravaActivityDto(
    val type: String,
    val distance: Double, // en mètres
    val duration: Int, // en secondes
    val averageSpeed: Double? = null,
    val elevationGain: Double? = null,
    val date: String
)

data class StravaWeeklyStatsDto(
    val totalDistance: Double,
    val totalTime: Int,
    val activitiesCount: Int
)
```

### 2.2. Enrichir la requête avec les données

```kotlin
// app/src/main/java/com/example/damandroid/data/datasource/AICoachRemoteDataSourceImpl.kt
private suspend fun fetchAISuggestionsAndTips(weeklyStats: WeeklyStatsDto): Pair<List<SuggestionDto>, List<AICoachPersonalizedTipDto>?> {
    return try {
        // ✅ Récupérer les données Strava
        val stravaData = fitnessSyncManager?.getStravaData()?.let { stravaData ->
            StravaDataDto(
                recentActivities = stravaData.recentActivities?.map { activity ->
                    StravaActivityDto(
                        type = activity.type,
                        distance = activity.distance,
                        duration = activity.duration,
                        averageSpeed = activity.averageSpeed,
                        elevationGain = activity.elevationGain,
                        date = activity.date
                    )
                },
                weeklyStats = stravaData.weeklyStats?.let { stats ->
                    StravaWeeklyStatsDto(
                        totalDistance = stats.totalDistance,
                        totalTime = stats.totalTime,
                        activitiesCount = stats.activitiesCount
                    )
                },
                favoriteSports = stravaData.favoriteSports,
                performanceTrend = stravaData.performanceTrend
            )
        }

        // ✅ Récupérer les données de l'application
        val userSession = UserSession
        val recentAppActivities = getRecentViewedActivities() // À implémenter
        val joinedActivities = getJoinedActivities() // À implémenter
        val createdActivities = getCreatedActivities() // À implémenter

        // ✅ Récupérer la localisation
        val location = getUserLocation() // À implémenter

        val request = AICoachSuggestionsRequest(
            workouts = weeklyStats.workouts,
            calories = weeklyStats.calories,
            minutes = weeklyStats.minutes,
            streak = weeklyStats.streak,
            sportPreferences = weeklyStats.sportPreferences,
            stravaData = stravaData,
            recentAppActivities = recentAppActivities,
            joinedActivities = joinedActivities,
            createdActivities = createdActivities,
            location = location,
            preferredTimeOfDay = getUserPreferredTimeOfDay() // À implémenter
        )

        val response = aiCoachApiService.getSuggestions(request)
        // ... reste du code
    } catch (e: Exception) {
        // ... gestion d'erreur
    }
}
```

## 🎯 3. Résultat attendu

L'endpoint retournera des suggestions d'activités avec :
- **Score de correspondance** (0-100) calculé par ChatGPT
- **Raison de la suggestion** expliquée par ChatGPT
- **Activités enrichies** avec toutes les données nécessaires

## 📝 Notes importantes

1. **Coût OpenAI** : Utiliser `gpt-4o-mini` pour réduire les coûts, ou `gpt-4` pour plus de précision
2. **Cache** : Considérer de mettre en cache les suggestions pour éviter trop d'appels à ChatGPT
3. **Fallback** : Si ChatGPT échoue, retourner des suggestions basées sur des règles simples
4. **Rate Limiting** : Limiter le nombre d'appels par utilisateur pour éviter les abus

