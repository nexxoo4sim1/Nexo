# Backend NestJS - AI Coach avec Gemini Integration

## 📋 Objectif

Créer un endpoint séparé pour AI Coach qui utilise **Google Gemini** au lieu de ChatGPT, tandis que AI Matchmaker continue d'utiliser **ChatGPT**.

## 🎯 Structure

- **AI Matchmaker** (`/ai-matchmaker/chat`) → Continue d'utiliser **ChatGPT** (OpenAI)
- **AI Coach** (`/ai-coach/suggestions`) → Nouvel endpoint qui utilise **Gemini** (Google)

---

## 1. Installation des dépendances

```bash
npm install @google/generative-ai
```

---

## 2. Variables d'environnement

Ajoutez dans votre fichier `.env` :

```env
# OpenAI (pour AI Matchmaker)
OPENAI_API_KEY=your_openai_api_key_here

# Google Gemini (pour AI Coach)
GEMINI_API_KEY=your_gemini_api_key_here
```

**Pour obtenir une clé API Gemini :**
1. Allez sur https://makersuite.google.com/app/apikey
2. Créez une nouvelle clé API
3. Copiez la clé dans votre `.env`

---

## 3. DTOs (Data Transfer Objects)

**src/ai-coach/dto/suggestions-request.dto.ts**

```typescript
import { IsString, IsOptional, IsNumber } from 'class-validator';

export class AICoachSuggestionsRequestDto {
  @IsNumber()
  workouts: number;

  @IsNumber()
  calories: number;

  @IsNumber()
  minutes: number;

  @IsNumber()
  streak: number;

  @IsOptional()
  @IsString()
  sportPreferences?: string;
}
```

**src/ai-coach/dto/suggestions-response.dto.ts**

```typescript
import { IsString, IsNumber, IsArray, ValidateNested } from 'class-validator';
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

export class AICoachSuggestionsResponseDto {
  @IsArray()
  @ValidateNested({ each: true })
  @Type(() => SuggestedActivityDto)
  suggestions: SuggestedActivityDto[];
}
```

---

## 4. Service AI Coach avec Gemini

**src/ai-coach/ai-coach.service.ts**

```typescript
import { Injectable, HttpException, HttpStatus } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { GoogleGenerativeAI } from '@google/generative-ai';
import { InjectModel } from '@nestjs/mongoose';
import { Model } from 'mongoose';
import { Activity } from '../activities/schemas/activity.schema';
import { AICoachSuggestionsRequestDto } from './dto/suggestions-request.dto';
import { AICoachSuggestionsResponseDto, SuggestedActivityDto } from './dto/suggestions-response.dto';

@Injectable()
export class AICoachService {
  private readonly geminiApiKey: string;
  private genAI: GoogleGenerativeAI;

  constructor(
    private configService: ConfigService,
    @InjectModel(Activity.name) private activityModel: Model<Activity>,
  ) {
    this.geminiApiKey = this.configService.get<string>('GEMINI_API_KEY') || '';
    
    if (!this.geminiApiKey) {
      console.warn('⚠️ GEMINI_API_KEY not configured. AI Coach suggestions will use fallback mode.');
    } else {
      this.genAI = new GoogleGenerativeAI(this.geminiApiKey);
    }
  }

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

      if (!this.geminiApiKey || this.geminiApiKey === '') {
        // Mode fallback si Gemini n'est pas configuré
        return this.generateFallbackSuggestions(request, activities);
      }

      // Construire le contexte pour Gemini
      const context = this.buildContext(request, activities);

      // Appeler Gemini API
      // ✅ Utiliser gemini-1.5-flash (rapide) ou gemini-1.5-pro (plus performant)
      const model = this.genAI.getGenerativeModel({ model: 'gemini-1.5-flash' });
      
      const prompt = `Tu es un coach sportif IA. Basé sur les données de fitness suivantes:
${context}

Propose 3 activités sportives personnalisées qui correspondent au profil de l'utilisateur.

Pour chaque activité, réponds UNIQUEMENT avec ce format JSON (sans texte supplémentaire):
{
  "suggestions": [
    {
      "id": "ID_de_l_activité",
      "title": "Titre de l'activité",
      "sportType": "Type de sport",
      "location": "Lieu",
      "date": "Date",
      "time": "Heure",
      "participants": nombre,
      "maxParticipants": nombre,
      "level": "niveau",
      "matchScore": score_de_0_à_100
    }
  ]
}

IMPORTANT: Utilise uniquement les IDs d'activités qui existent dans la liste fournie.`;

      const result = await model.generateContent(prompt);
      const response = await result.response;
      const text = response.text();

      // Parser la réponse JSON de Gemini
      const parsedResponse = this.parseGeminiResponse(text, activities);

      return parsedResponse;
    } catch (error) {
      console.error('Error in AI Coach Gemini:', error);
      
      // En cas d'erreur, utiliser le fallback
      const activities = await this.activityModel
        .find({ visibility: 'public' })
        .limit(20)
        .exec();
      
      return this.generateFallbackSuggestions(request, activities);
    }
  }

  private buildContext(request: AICoachSuggestionsRequestDto, activities: any[]): string {
    let context = `Données de fitness de l'utilisateur:
- ${request.workouts} entraînement${request.workouts > 1 ? 's' : ''} cette semaine
- ${request.calories} calories brûlées
- ${request.minutes} minutes d'activité
- Série de ${request.streak} jour${request.streak > 1 ? 's' : ''}\n\n`;

    context += `Activités disponibles dans l'application:\n`;
    activities.forEach((activity, index) => {
      context += `${index + 1}. ID: ${activity._id} - ${activity.title} (${activity.sportType}) - ${activity.location} - ${activity.date} ${activity.time} - Niveau: ${activity.level} - Participants: ${activity.participants || 0}/${activity.maxParticipants || 10}\n`;
    });

    return context;
  }

  private parseGeminiResponse(text: string, activities: any[]): AICoachSuggestionsResponseDto {
    try {
      // Nettoyer la réponse (enlever markdown code blocks si présents)
      let cleanText = text.trim();
      if (cleanText.includes('```json')) {
        cleanText = cleanText.replace(/```json\n?/g, '').replace(/```\n?/g, '');
      } else if (cleanText.includes('```')) {
        cleanText = cleanText.replace(/```\n?/g, '');
      }

      const parsed = JSON.parse(cleanText);
      const suggestions: SuggestedActivityDto[] = [];

      if (parsed.suggestions && Array.isArray(parsed.suggestions)) {
        parsed.suggestions.forEach((suggestion: any) => {
          // Trouver l'activité correspondante
          const activity = activities.find(a => a._id.toString() === suggestion.id);
          if (activity) {
            suggestions.push({
              id: activity._id.toString(),
              title: activity.title || suggestion.title,
              sportType: activity.sportType || suggestion.sportType,
              location: activity.location || suggestion.location,
              date: activity.date || suggestion.date,
              time: activity.time || suggestion.time,
              participants: activity.participants || suggestion.participants || 0,
              maxParticipants: activity.maxParticipants || suggestion.maxParticipants || 10,
              level: activity.level || suggestion.level || 'intermediate',
              matchScore: suggestion.matchScore || 85,
            });
          }
        });
      }

      // Si pas assez de suggestions, compléter avec des activités aléatoires
      if (suggestions.length < 3) {
        const remaining = activities
          .filter(a => !suggestions.find(s => s.id === a._id.toString()))
          .slice(0, 3 - suggestions.length);
        
        remaining.forEach(activity => {
          suggestions.push({
            id: activity._id.toString(),
            title: activity.title,
            sportType: activity.sportType,
            location: activity.location,
            date: activity.date,
            time: activity.time,
            participants: activity.participants || 0,
            maxParticipants: activity.maxParticipants || 10,
            level: activity.level,
            matchScore: 80 + Math.floor(Math.random() * 15),
          });
        });
      }

      return { suggestions: suggestions.slice(0, 3) };
    } catch (error) {
      console.error('Error parsing Gemini response:', error);
      // En cas d'erreur de parsing, utiliser le fallback
      return this.generateFallbackSuggestions(
        {
          workouts: 0,
          calories: 0,
          minutes: 0,
          streak: 0,
        },
        activities,
      );
    }
  }

  private generateFallbackSuggestions(
    request: AICoachSuggestionsRequestDto,
    activities: any[],
  ): AICoachSuggestionsResponseDto {
    // Suggestions basées sur des règles simples (sans IA)
    const suggestions: SuggestedActivityDto[] = activities.slice(0, 3).map((activity, index) => ({
      id: activity._id.toString(),
      title: activity.title,
      sportType: activity.sportType,
      location: activity.location,
      date: activity.date,
      time: activity.time,
      participants: activity.participants || 0,
      maxParticipants: activity.maxParticipants || 10,
      level: activity.level,
      matchScore: 85 - index * 5, // Scores décroissants
    }));

    return { suggestions };
  }
}
```

---

## 5. Controller

**src/ai-coach/ai-coach.controller.ts**

```typescript
import { Controller, Post, Body, UseGuards, Request } from '@nestjs/common';
import { JwtAuthGuard } from '../auth/guards/jwt-auth.guard';
import { AICoachService } from './ai-coach.service';
import { AICoachSuggestionsRequestDto } from './dto/suggestions-request.dto';
import { AICoachSuggestionsResponseDto } from './dto/suggestions-response.dto';

@Controller('ai-coach')
@UseGuards(JwtAuthGuard)
export class AICoachController {
  constructor(private readonly aiCoachService: AICoachService) {}

  @Post('suggestions')
  async getSuggestions(
    @Request() req,
    @Body() request: AICoachSuggestionsRequestDto,
  ): Promise<AICoachSuggestionsResponseDto> {
    return this.aiCoachService.getPersonalizedSuggestions(req.user.userId, request);
  }
}
```

---

## 6. Module

**src/ai-coach/ai-coach.module.ts**

```typescript
import { Module } from '@nestjs/common';
import { MongooseModule } from '@nestjs/mongoose';
import { AICoachController } from './ai-coach.controller';
import { AICoachService } from './ai-coach.service';
import { Activity, ActivitySchema } from '../activities/schemas/activity.schema';

@Module({
  imports: [
    MongooseModule.forFeature([
      { name: Activity.name, schema: ActivitySchema },
    ]),
  ],
  controllers: [AICoachController],
  providers: [AICoachService],
})
export class AICoachModule {}
```

---

## 7. Ajouter le module à app.module.ts

Dans votre `src/app.module.ts`, ajoutez:

```typescript
import { AICoachModule } from './ai-coach/ai-coach.module';

@Module({
  imports: [
    // ... autres modules
    AIMatchmakerModule,  // Continue d'utiliser ChatGPT
    AICoachModule,       // Nouveau module avec Gemini
  ],
  // ...
})
export class AppModule {}
```

---

## 8. Endpoint final

```
POST /ai-coach/suggestions
```

**Authentification** : Requis (Bearer Token JWT)

**Body:**
```json
{
  "workouts": 5,
  "calories": 2500,
  "minutes": 180,
  "streak": 7,
  "sportPreferences": "running, cycling" // Optionnel
}
```

**Response:**
```json
{
  "suggestions": [
    {
      "id": "activity_id",
      "title": "Morning Run Club",
      "sportType": "Running",
      "location": "City Park",
      "date": "2024-11-25",
      "time": "07:00",
      "participants": 12,
      "maxParticipants": 20,
      "level": "intermediate",
      "matchScore": 92
    },
    // ... 2 autres suggestions
  ]
}
```

---

## 📝 Notes importantes

1. **Gemini API** : Gratuit jusqu'à 60 requêtes par minute (rate limit)
2. **Fallback** : Si Gemini n'est pas configuré ou en cas d'erreur, le système utilise un mode fallback avec des règles simples
3. **Séparation** : AI Matchmaker continue d'utiliser ChatGPT, AI Coach utilise Gemini
4. **Clé API** : Obtenez votre clé sur https://makersuite.google.com/app/apikey

---

## 🔄 Résumé

- ✅ **AI Matchmaker** → `/ai-matchmaker/chat` → **ChatGPT** (OpenAI)
- ✅ **AI Coach** → `/ai-coach/suggestions` → **Gemini** (Google)

Les deux services fonctionnent indépendamment avec leurs propres modèles IA !

