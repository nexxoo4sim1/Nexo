# Backend AI Coach - ChatGPT et YouTube Integration

Ce guide explique comment ajouter les endpoints backend pour générer des conseils personnalisés avec ChatGPT et récupérer des vidéos YouTube pour AI Coach.

## 📋 Prérequis

- Node.js et NestJS installés
- Clé API OpenAI (pour ChatGPT)
- Clé API YouTube Data v3 (pour les vidéos)

## 🔧 1. Installation des dépendances

```bash
npm install openai axios
```

## 📁 2. Structure des fichiers

```
src/
├── ai-coach/
│   ├── ai-coach.controller.ts
│   ├── ai-coach.service.ts
│   └── dto/
│       ├── personalized-tips-request.dto.ts
│       ├── personalized-tips-response.dto.ts
│       ├── youtube-videos-request.dto.ts
│       └── youtube-videos-response.dto.ts
```

## 🚀 3. Implémentation

### 3.1. DTOs

#### `personalized-tips-request.dto.ts`

```typescript
import { IsInt, IsOptional, IsArray, IsString } from 'class-validator';

export class PersonalizedTipsRequestDto {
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

  @IsOptional()
  @IsArray()
  @IsString({ each: true })
  recentActivities?: string[];

  @IsOptional()
  @IsString()
  stravaData?: string; // JSON string avec données Strava
}
```

#### `personalized-tips-response.dto.ts`

```typescript
export class PersonalizedTipDto {
  id: string;
  title: string;
  description: string;
  icon: string;
  category: string; // "training", "nutrition", "recovery", "motivation", etc.
  priority?: string; // "high", "medium", "low"
}

export class PersonalizedTipsResponseDto {
  tips: PersonalizedTipDto[];
}
```

#### `youtube-videos-request.dto.ts`

```typescript
import { IsOptional, IsArray, IsString, IsInt, Min, Max } from 'class-validator';

export class YouTubeVideosRequestDto {
  @IsOptional()
  @IsArray()
  @IsString({ each: true })
  sportPreferences?: string[];

  @IsOptional()
  @IsInt()
  @Min(1)
  @Max(50)
  maxResults?: number = 10;
}
```

#### `youtube-videos-response.dto.ts`

```typescript
export class YouTubeVideoDto {
  id: string;
  title: string;
  description: string;
  thumbnailUrl: string;
  channelTitle: string;
  publishedAt: string;
  duration?: string;
  viewCount?: string;
}

export class YouTubeVideosResponseDto {
  videos: YouTubeVideoDto[];
}
```

### 3.2. Service (`ai-coach.service.ts`)

```typescript
import { Injectable, Logger } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import OpenAI from 'openai';
import axios from 'axios';

@Injectable()
export class AICoachService {
  private readonly logger = new Logger(AICoachService.name);
  private readonly openai: OpenAI;
  private readonly youtubeApiKey: string;

  constructor(private configService: ConfigService) {
    const openaiApiKey = this.configService.get<string>('OPENAI_API_KEY');
    if (!openaiApiKey) {
      this.logger.warn('OPENAI_API_KEY not configured');
    } else {
      this.openai = new OpenAI({ apiKey: openaiApiKey });
    }

    this.youtubeApiKey = this.configService.get<string>('YOUTUBE_API_KEY') || '';
    if (!this.youtubeApiKey) {
      this.logger.warn('YOUTUBE_API_KEY not configured');
    }
  }

  /**
   * Génère des conseils personnalisés avec ChatGPT
   */
  async generatePersonalizedTips(
    request: PersonalizedTipsRequestDto,
  ): Promise<PersonalizedTipsResponseDto> {
    if (!this.openai) {
      this.logger.warn('OpenAI not configured, returning default tips');
      return this.getDefaultTips(request);
    }

    try {
      const systemPrompt = `Tu es un coach sportif IA expert. Tu donnes des conseils personnalisés et motivants en français. 
Réponds toujours en français avec des conseils pratiques et encourageants.`;

      const userPrompt = this.buildUserPrompt(request);

      const completion = await this.openai.chat.completions.create({
        model: 'gpt-3.5-turbo',
        messages: [
          { role: 'system', content: systemPrompt },
          { role: 'user', content: userPrompt },
        ],
        temperature: 0.7,
        max_tokens: 1500,
      });

      const aiMessage = completion.choices[0]?.message?.content;
      if (!aiMessage) {
        this.logger.warn('OpenAI returned empty response');
        return this.getDefaultTips(request);
      }

      // Parser la réponse JSON de ChatGPT
      const tips = this.parseTipsFromAIResponse(aiMessage);
      return { tips };
    } catch (error) {
      this.logger.error('Error generating personalized tips with OpenAI', error);
      return this.getDefaultTips(request);
    }
  }

  /**
   * Récupère des vidéos YouTube pertinentes
   */
  async getYouTubeVideos(
    request: YouTubeVideosRequestDto,
  ): Promise<YouTubeVideosResponseDto> {
    if (!this.youtubeApiKey) {
      this.logger.warn('YouTube API key not configured');
      return { videos: [] };
    }

    try {
      const searchQuery = this.buildYouTubeSearchQuery(request.sportPreferences);
      const maxResults = request.maxResults || 10;

      const response = await axios.get('https://www.googleapis.com/youtube/v3/search', {
        params: {
          key: this.youtubeApiKey,
          part: 'snippet',
          q: searchQuery,
          type: 'video',
          maxResults,
          videoCategoryId: '17', // Sports category
          order: 'relevance',
        },
      });

      const videos = response.data.items.map((item: any) => ({
        id: item.id.videoId,
        title: item.snippet.title,
        description: item.snippet.description,
        thumbnailUrl:
          item.snippet.thumbnails.high?.url ||
          item.snippet.thumbnails.medium?.url ||
          item.snippet.thumbnails.default?.url ||
          '',
        channelTitle: item.snippet.channelTitle,
        publishedAt: item.snippet.publishedAt,
      }));

      // Optionnel: Récupérer les détails supplémentaires (durée, vues)
      if (videos.length > 0) {
        const videoIds = videos.map((v: any) => v.id).join(',');
        const detailsResponse = await axios.get(
          'https://www.googleapis.com/youtube/v3/videos',
          {
            params: {
              key: this.youtubeApiKey,
              part: 'contentDetails,statistics',
              id: videoIds,
            },
          },
        );

        const detailsMap = new Map();
        detailsResponse.data.items.forEach((item: any) => {
          detailsMap.set(item.id, {
            duration: item.contentDetails?.duration,
            viewCount: item.statistics?.viewCount,
          });
        });

        videos.forEach((video: any) => {
          const details = detailsMap.get(video.id);
          if (details) {
            video.duration = details.duration;
            video.viewCount = details.viewCount;
          }
        });
      }

      return { videos };
    } catch (error) {
      this.logger.error('Error fetching YouTube videos', error);
      return { videos: [] };
    }
  }

  /**
   * Construit le prompt utilisateur pour ChatGPT
   */
  private buildUserPrompt(request: PersonalizedTipsRequestDto): string {
    let prompt = `Génère 3-5 conseils personnalisés pour améliorer mes performances sportives.\n\n`;

    prompt += `Mes statistiques de la semaine:\n`;
    prompt += `- Entraînements: ${request.workouts}\n`;
    prompt += `- Calories brûlées: ${request.calories}\n`;
    prompt += `- Minutes d'activité: ${request.minutes}\n`;
    prompt += `- Série actuelle: ${request.streak} jours\n\n`;

    if (request.stravaData) {
      prompt += `Données Strava: ${request.stravaData}\n\n`;
    }

    if (request.sportPreferences && request.sportPreferences.length > 0) {
      prompt += `Sports préférés: ${request.sportPreferences.join(', ')}\n\n`;
    }

    if (request.recentActivities && request.recentActivities.length > 0) {
      prompt += `Activités récentes: ${request.recentActivities.join(', ')}\n\n`;
    }

    prompt += `Génère des conseils personnalisés, motivants et pratiques. `;
    prompt += `Chaque conseil doit avoir:\n`;
    prompt += `1. Un titre court et accrocheur\n`;
    prompt += `2. Une description détaillée et pratique\n`;
    prompt += `3. Une catégorie (motivation, training, recovery, nutrition, etc.)\n`;
    prompt += `4. Un emoji approprié\n\n`;
    prompt += `Réponds au format JSON avec un tableau de conseils, chaque conseil ayant: id, title, description, icon, category`;

    return prompt;
  }

  /**
   * Parse la réponse JSON de ChatGPT
   */
  private parseTipsFromAIResponse(aiMessage: string): PersonalizedTipDto[] {
    try {
      // Extraire le JSON de la réponse
      const jsonStart = aiMessage.indexOf('[');
      const jsonEnd = aiMessage.lastIndexOf(']') + 1;

      if (jsonStart >= 0 && jsonEnd > jsonStart) {
        const jsonString = aiMessage.substring(jsonStart, jsonEnd);
        const tipsArray = JSON.parse(jsonString);

        return tipsArray.map((tip: any, index: number) => ({
          id: tip.id || `ai-tip-${Date.now()}-${index}`,
          title: tip.title || 'Conseil personnalisé',
          description: tip.description || '',
          icon: tip.icon || '💡',
          category: tip.category || 'general',
          priority: tip.priority,
        }));
      }

      // Si pas de JSON, créer un conseil à partir du texte
      return [
        {
          id: `ai-tip-${Date.now()}`,
          title: 'Conseil personnalisé',
          description: aiMessage.substring(0, 200),
          icon: '💡',
          category: 'general',
        },
      ];
    } catch (error) {
      this.logger.error('Error parsing AI response', error);
      return [];
    }
  }

  /**
   * Construit la requête de recherche YouTube
   */
  private buildYouTubeSearchQuery(sportPreferences?: string[]): string {
    if (sportPreferences && sportPreferences.length > 0) {
      const sports = sportPreferences.join(' OR ');
      return `${sports} workout tutorial training`;
    }
    return 'fitness workout tutorial training';
  }

  /**
   * Retourne des conseils par défaut
   */
  private getDefaultTips(
    request: PersonalizedTipsRequestDto,
  ): PersonalizedTipsResponseDto {
    const tips: PersonalizedTipDto[] = [];

    if (request.workouts < 5) {
      tips.push({
        id: 'default-1',
        title: 'Maintenez votre série',
        description: `Vous avez une série de ${request.streak} jour${request.streak > 1 ? 's' : ''} ! Continuez à vous entraîner régulièrement pour maintenir cette habitude.`,
        icon: '🔥',
        category: 'motivation',
      });
    }

    if (request.workouts === 0) {
      tips.push({
        id: 'default-2',
        title: 'Augmentez progressivement',
        description: `Cette semaine, vous avez fait ${request.workouts} entraînement. Essayez d'en ajouter 1 ou 2 de plus la semaine prochaine.`,
        icon: '📈',
        category: 'training',
      });
    }

    tips.push({
      id: 'default-3',
      title: 'Récupération active',
      description:
        "N'oubliez pas de prendre du temps pour récupérer entre les séances d'entraînement.",
      icon: '🧘',
      category: 'recovery',
    });

    return { tips };
  }
}
```

### 3.3. Controller (`ai-coach.controller.ts`)

```typescript
import { Controller, Post, Body, UseGuards, Get, Query } from '@nestjs/common';
import { JwtAuthGuard } from '../auth/jwt-auth.guard';
import { AICoachService } from './ai-coach.service';
import {
  PersonalizedTipsRequestDto,
  PersonalizedTipsResponseDto,
} from './dto/personalized-tips-request.dto';
import {
  YouTubeVideosRequestDto,
  YouTubeVideosResponseDto,
} from './dto/youtube-videos-request.dto';

@Controller('ai-coach')
@UseGuards(JwtAuthGuard)
export class AICoachController {
  constructor(private readonly aiCoachService: AICoachService) {}

  /**
   * Génère des conseils personnalisés avec ChatGPT
   * POST /ai-coach/personalized-tips
   */
  @Post('personalized-tips')
  async generatePersonalizedTips(
    @Body() request: PersonalizedTipsRequestDto,
  ): Promise<PersonalizedTipsResponseDto> {
    return this.aiCoachService.generatePersonalizedTips(request);
  }

  /**
   * Récupère des vidéos YouTube pertinentes
   * GET /ai-coach/youtube-videos
   */
  @Get('youtube-videos')
  async getYouTubeVideos(
    @Query() query: YouTubeVideosRequestDto,
  ): Promise<YouTubeVideosResponseDto> {
    return this.aiCoachService.getYouTubeVideos(query);
  }
}
```

### 3.4. Module (`ai-coach.module.ts`)

```typescript
import { Module } from '@nestjs/common';
import { AICoachController } from './ai-coach.controller';
import { AICoachService } from './ai-coach.service';

@Module({
  controllers: [AICoachController],
  providers: [AICoachService],
  exports: [AICoachService],
})
export class AICoachModule {}
```

## 🔐 4. Configuration des variables d'environnement

Ajoutez dans votre fichier `.env` :

```env
OPENAI_API_KEY=sk-xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
YOUTUBE_API_KEY=AIzaSyxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
```

## 📝 5. Endpoints disponibles

### POST `/ai-coach/personalized-tips`

**Authentification** : Requis (Bearer Token JWT)

**Body** :
```json
{
  "workouts": 3,
  "calories": 1200,
  "minutes": 180,
  "streak": 7,
  "sportPreferences": ["Running", "Cycling"],
  "recentActivities": ["Morning Run", "Evening Bike"],
  "stravaData": "Strava: 3 workouts, 1200 calories, 180 minutes, 7 day streak"
}
```

**Response** :
```json
{
  "tips": [
    {
      "id": "ai-tip-1234567890-0",
      "title": "Maintenez votre série",
      "description": "Vous avez une série de 7 jours ! Continuez...",
      "icon": "🔥",
      "category": "motivation",
      "priority": "high"
    }
  ]
}
```

### GET `/ai-coach/youtube-videos`

**Authentification** : Requis (Bearer Token JWT)

**Query Parameters** :
- `sportPreferences` (optional): Array de sports préférés
- `maxResults` (optional): Nombre maximum de vidéos (1-50, défaut: 10)

**Example** :
```
GET /ai-coach/youtube-videos?sportPreferences=Running&sportPreferences=Cycling&maxResults=10
```

**Response** :
```json
{
  "videos": [
    {
      "id": "dQw4w9WgXcQ",
      "title": "Running Workout Tutorial",
      "description": "Learn proper running form...",
      "thumbnailUrl": "https://i.ytimg.com/vi/...",
      "channelTitle": "Fitness Channel",
      "publishedAt": "2024-01-01T00:00:00Z",
      "duration": "PT10M30S",
      "viewCount": "123456"
    }
  ]
}
```

## ✅ 6. Tests

Testez les endpoints avec Postman ou curl :

```bash
# Conseils personnalisés
curl -X POST http://localhost:3000/ai-coach/personalized-tips \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "workouts": 3,
    "calories": 1200,
    "minutes": 180,
    "streak": 7,
    "sportPreferences": ["Running", "Cycling"]
  }'

# Vidéos YouTube
curl -X GET "http://localhost:3000/ai-coach/youtube-videos?sportPreferences=Running&maxResults=5" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

## 🔒 7. Sécurité

- ✅ Les clés API sont stockées côté serveur uniquement
- ✅ Authentification JWT requise pour tous les endpoints
- ✅ Validation des entrées avec class-validator
- ✅ Gestion des erreurs avec fallback vers conseils par défaut

## 💰 8. Coûts

- **OpenAI** : ~$0.001-0.003 par génération de conseils (gpt-3.5-turbo)
- **YouTube** : 10,000 unités gratuites/jour (100 recherches/jour gratuites)

## 🚀 9. Prochaines étapes

1. ✅ Implémenter les endpoints backend
2. ✅ Configurer les clés API dans `.env`
3. ✅ Tester les endpoints
4. 🔄 Modifier l'application Android pour utiliser ces endpoints
5. 🔄 Ajouter un cache pour réduire les appels API

