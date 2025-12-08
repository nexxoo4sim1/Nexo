# 🤖 Guide Complet : AI Coach - Implémentation Détaillée

## 📋 Table des Matières

1. [Vue d'ensemble](#vue-densemble)
2. [Architecture](#architecture)
3. [Fonctionnalités Principales](#fonctionnalités-principales)
4. [Backend (NestJS)](#backend-nestjs)
5. [Frontend Android (Kotlin)](#frontend-android-kotlin)
6. [Frontend iOS (Swift)](#frontend-ios-swift)
7. [Intégrations Externes](#intégrations-externes)
8. [Tests](#tests)
9. [Dépannage](#dépannage)

---

## 🎯 Vue d'ensemble

L'**AI Coach** est une fonctionnalité intelligente qui fournit des recommandations personnalisées, des défis, des statistiques hebdomadaires, et des conseils d'entraînement basés sur l'activité de l'utilisateur.

### Objectifs

- **Personnalisation** : Recommandations basées sur l'historique d'activité
- **Motivation** : Défis et statistiques pour encourager l'utilisateur
- **Conseils** : Tips d'entraînement et vidéos YouTube
- **Synchronisation** : Intégration avec Strava et Google Fit

---

## 🏗️ Architecture

### Architecture Générale

```
┌─────────────────────────────────────────────────────────┐
│                    Frontend (Mobile)                     │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐  │
│  │   Android    │  │     iOS      │  │     Web      │  │
│  │   (Kotlin)   │  │   (Swift)    │  │  (React)     │  │
│  └──────┬───────┘  └──────┬───────┘  └──────┬───────┘  │
└─────────┼─────────────────┼─────────────────┼──────────┘
          │                 │                 │
          └─────────────────┼─────────────────┘
                            │
          ┌─────────────────▼─────────────────┐
          │      Backend API (NestJS)          │
          │  ┌──────────────────────────────┐  │
          │  │   AI Coach Controller        │  │
          │  │   AI Coach Service           │  │
          │  │   AI Coach Repository        │  │
          │  └──────────────────────────────┘  │
          └─────────────────┬───────────────────┘
                            │
          ┌─────────────────┼───────────────────┐
          │                 │                   │
    ┌─────▼─────┐   ┌───────▼──────┐   ┌───────▼──────┐
    │  MongoDB  │   │  OpenAI API  │   │  OpenWeather │
    │  Database │   │  (GPT-3.5)   │   │     API      │
    └───────────┘   └──────────────┘   └──────────────┘
                            │
                    ┌───────▼──────┐
                    │  YouTube API │
                    │  (Videos)    │
                    └──────────────┘
```

### Structure des Fichiers

#### Backend (NestJS)
```
ai-coach/
├── schemas/
│   └── ai-coach.schema.ts
├── dto/
│   ├── ai-coach-request.dto.ts
│   └── ai-coach-response.dto.ts
├── ai-coach.controller.ts
├── ai-coach.service.ts
├── ai-coach.repository.ts
└── ai-coach.module.ts
```

#### Frontend Android (Kotlin)
```
presentation/ai/
├── ui/
│   └── AICoachScreen.kt
├── viewmodel/
│   └── AICoachViewModel.kt
├── model/
│   └── AICoachUiState.kt
└── components/
    ├── WeeklyStatsCard.kt
    ├── ChallengeCard.kt
    ├── SuggestionCard.kt
    └── WorkoutTipCard.kt
```

#### Frontend iOS (Swift)
```
AICoach/
├── Models/
│   ├── AICoachOverview.swift
│   ├── WeeklyStats.swift
│   ├── Challenge.swift
│   ├── Suggestion.swift
│   └── WorkoutTip.swift
├── ViewModels/
│   └── AICoachViewModel.swift
├── Views/
│   ├── AICoachView.swift
│   └── Components/
│       ├── WeeklyStatsCard.swift
│       ├── ChallengeCard.swift
│       ├── SuggestionCard.swift
│       └── WorkoutTipCard.swift
└── Services/
    └── AICoachService.swift
```

---

## 🎨 Fonctionnalités Principales

### 1. Vue d'ensemble (Overview)

**Composants :**
- **Statistiques hebdomadaires** : Workouts, Calories, Minutes, Weekly Goal
- **Météo actuelle** : Basée sur la localisation
- **Message de motivation** : "Keep going! You're doing great! 💪"

### 2. Suggestions Personnalisées

**Types de suggestions :**
- **Activités recommandées** : Basées sur l'historique
- **Partenaires d'entraînement** : Utilisateurs compatibles
- **Défis** : Challenges personnalisés

### 3. Défis (Challenges)

**Caractéristiques :**
- **Progression** : Suivi en temps réel
- **Récompenses** : XP, badges, etc.
- **Durée** : Défis quotidiens, hebdomadaires, mensuels

### 4. Conseils d'Entraînement (Workout Tips)

**Sources :**
- **IA générée** : Conseils basés sur l'activité
- **Vidéos YouTube** : Tutoriels et guides

### 5. Synchronisation Fitness

**Sources supportées :**
- **Strava** : OAuth 2.0
- **Google Fit** : API Android
- **Apple Health** : HealthKit (iOS)

---

## 🔧 Backend (NestJS)

### 1. Schéma MongoDB (ai-coach.schema.ts)

```typescript
import { Prop, Schema, SchemaFactory } from '@nestjs/mongoose';
import { Document } from 'mongoose';

export type AICoachDocument = AICoach & Document;

@Schema({ timestamps: true })
export class AICoach {
  @Prop({ required: true, index: true })
  userId: string;

  @Prop({ type: Object })
  weeklyStats: {
    workouts: number;
    calories: number;
    minutes: number;
    weeklyGoal: number;
  };

  @Prop({ type: [Object] })
  suggestions: Array<{
    id: string;
    type: 'activity' | 'partner' | 'challenge';
    title: string;
    description: string;
    activityId?: string;
    userId?: string;
    challengeId?: string;
  }>;

  @Prop({ type: [Object] })
  challenges: Array<{
    id: string;
    title: string;
    description: string;
    progress: number;
    target: number;
    reward: string;
    expiresAt: Date;
  }>;

  @Prop({ type: [Object] })
  workoutTips: Array<{
    id: string;
    title: string;
    description: string;
    category: string;
    videoUrl?: string;
  }>;

  @Prop({ type: Date, default: Date.now })
  lastUpdated: Date;
}

export const AICoachSchema = SchemaFactory.createForClass(AICoach);
AICoachSchema.index({ userId: 1, lastUpdated: -1 });
```

### 2. DTOs

#### ai-coach-request.dto.ts

```typescript
import { IsOptional, IsString, IsNumber } from 'class-validator';

export class GetAICoachOverviewDto {
  @IsOptional()
  @IsString()
  userId?: string;

  @IsOptional()
  @IsNumber()
  week?: number;

  @IsOptional()
  @IsNumber()
  year?: number;
}
```

#### ai-coach-response.dto.ts

```typescript
export class AICoachOverviewResponse {
  weeklyStats: WeeklyStats;
  suggestions: Suggestion[];
  challenges: Challenge[];
  workoutTips: WorkoutTip[];
  weather?: WeatherInfo;
  motivationalMessage: string;
}

export class WeeklyStats {
  workouts: number;
  calories: number;
  minutes: number;
  weeklyGoal: number;
  progress: number; // Pourcentage
}

export class Suggestion {
  id: string;
  type: 'activity' | 'partner' | 'challenge';
  title: string;
  description: string;
  activityId?: string;
  userId?: string;
  challengeId?: string;
  imageUrl?: string;
}

export class Challenge {
  id: string;
  title: string;
  description: string;
  progress: number;
  target: number;
  reward: string;
  expiresAt: Date;
  category: string;
}

export class WorkoutTip {
  id: string;
  title: string;
  description: string;
  category: string;
  videoUrl?: string;
  thumbnailUrl?: string;
}

export class WeatherInfo {
  temperature: number;
  condition: string;
  icon: string;
  location: string;
}
```

### 3. Service (ai-coach.service.ts)

```typescript
import { Injectable } from '@nestjs/common';
import { InjectModel } from '@nestjs/mongoose';
import { Model } from 'mongoose';
import { AICoach, AICoachDocument } from './schemas/ai-coach.schema';
import { AICoachOverviewResponse, WeeklyStats, Suggestion, Challenge, WorkoutTip } from './dto/ai-coach-response.dto';
import { Activity } from '../activities/schemas/activity.schema';
import { User } from '../users/schemas/user.schema';
import axios from 'axios';
import { ConfigService } from '@nestjs/config';

@Injectable()
export class AICoachService {
  private readonly openaiApiKey: string;
  private readonly openaiApiUrl = 'https://api.openai.com/v1/chat/completions';
  private readonly openWeatherApiKey: string;
  private readonly openWeatherApiUrl = 'https://api.openweathermap.org/data/2.5';

  constructor(
    @InjectModel(AICoach.name) private aiCoachModel: Model<AICoachDocument>,
    @InjectModel(Activity.name) private activityModel: Model<Activity>,
    @InjectModel(User.name) private userModel: Model<User>,
    private configService: ConfigService
  ) {
    this.openaiApiKey = this.configService.get<string>('OPENAI_API_KEY');
    this.openWeatherApiKey = this.configService.get<string>('OPENWEATHER_API_KEY');
  }

  /**
   * Récupérer l'aperçu complet de l'AI Coach
   */
  async getAICoachOverview(userId: string): Promise<AICoachOverviewResponse> {
    // Récupérer ou créer le document AI Coach
    let aiCoach = await this.aiCoachModel.findOne({ userId }).exec();
    
    if (!aiCoach) {
      aiCoach = await this.createAICoachProfile(userId);
    }

    // Calculer les statistiques hebdomadaires
    const weeklyStats = await this.calculateWeeklyStats(userId);

    // Générer des suggestions personnalisées
    const suggestions = await this.generateSuggestions(userId);

    // Récupérer les défis actifs
    const challenges = await this.getActiveChallenges(userId);

    // Générer des conseils d'entraînement
    const workoutTips = await this.generateWorkoutTips(userId);

    // Récupérer la météo (si localisation disponible)
    const weather = await this.getWeatherForUser(userId);

    // Générer un message de motivation
    const motivationalMessage = await this.generateMotivationalMessage(userId, weeklyStats);

    // Mettre à jour le document
    await this.aiCoachModel.updateOne(
      { userId },
      {
        weeklyStats,
        suggestions,
        challenges,
        workoutTips,
        lastUpdated: new Date()
      }
    ).exec();

    return {
      weeklyStats,
      suggestions,
      challenges,
      workoutTips,
      weather,
      motivationalMessage
    };
  }

  /**
   * Calculer les statistiques hebdomadaires
   */
  private async calculateWeeklyStats(userId: string): Promise<WeeklyStats> {
    const now = new Date();
    const startOfWeek = new Date(now.setDate(now.getDate() - now.getDay()));
    startOfWeek.setHours(0, 0, 0, 0);

    // Récupérer les activités de la semaine
    const activities = await this.activityModel.find({
      $or: [
        { creator: userId },
        { participantIds: userId }
      ],
      createdAt: { $gte: startOfWeek }
    }).exec();

    // Calculer les statistiques
    const workouts = activities.length;
    const calories = activities.reduce((sum, activity) => sum + (activity.caloriesBurned || 0), 0);
    const minutes = activities.reduce((sum, activity) => sum + (activity.duration || 0), 0);

    // Objectif hebdomadaire par défaut
    const weeklyGoal = 150; // minutes
    const progress = Math.min(100, (minutes / weeklyGoal) * 100);

    return {
      workouts,
      calories,
      minutes,
      weeklyGoal,
      progress
    };
  }

  /**
   * Générer des suggestions personnalisées avec IA
   */
  private async generateSuggestions(userId: string): Promise<Suggestion[]> {
    try {
      // Récupérer les données de l'utilisateur
      const user = await this.userModel.findById(userId).exec();
      const activities = await this.activityModel.find({
        $or: [
          { creator: userId },
          { participantIds: userId }
        ]
      }).limit(20).exec();

      // Construire le contexte pour l'IA
      const context = this.buildContextForSuggestions(user, activities);

      // Appeler l'API OpenAI
      const response = await axios.post(
        this.openaiApiUrl,
        {
          model: 'gpt-3.5-turbo',
          messages: [
            {
              role: 'system',
              content: 'You are a fitness coach AI. Generate personalized activity suggestions based on user data.'
            },
            {
              role: 'user',
              content: `Based on this user data: ${JSON.stringify(context)}, generate 3 personalized activity suggestions. Return JSON format: [{"type": "activity|partner|challenge", "title": "...", "description": "..."}]`
            }
          ],
          temperature: 0.7,
          max_tokens: 500
        },
        {
          headers: {
            'Authorization': `Bearer ${this.openaiApiKey}`,
            'Content-Type': 'application/json'
          }
        }
      );

      const aiResponse = response.data.choices[0].message.content;
      const suggestions = JSON.parse(aiResponse);

      // Enrichir avec des données réelles
      return await this.enrichSuggestions(suggestions, userId);
    } catch (error) {
      console.error('Error generating suggestions:', error);
      // Retourner des suggestions par défaut
      return this.getDefaultSuggestions();
    }
  }

  /**
   * Récupérer les défis actifs
   */
  private async getActiveChallenges(userId: string): Promise<Challenge[]> {
    const aiCoach = await this.aiCoachModel.findOne({ userId }).exec();
    
    if (!aiCoach || !aiCoach.challenges) {
      return this.getDefaultChallenges();
    }

    // Filtrer les défis non expirés
    const now = new Date();
    return aiCoach.challenges
      .filter(challenge => new Date(challenge.expiresAt) > now)
      .map(challenge => ({
        id: challenge.id,
        title: challenge.title,
        description: challenge.description,
        progress: challenge.progress,
        target: challenge.target,
        reward: challenge.reward,
        expiresAt: challenge.expiresAt,
        category: challenge.category || 'general'
      }));
  }

  /**
   * Générer des conseils d'entraînement
   */
  private async generateWorkoutTips(userId: string): Promise<WorkoutTip[]> {
    try {
      // Récupérer les activités récentes
      const activities = await this.activityModel.find({
        $or: [
          { creator: userId },
          { participantIds: userId }
        ]
      }).sort({ createdAt: -1 }).limit(10).exec();

      // Générer des conseils basés sur les activités
      const tips = activities.map(activity => ({
        id: `tip-${activity._id}`,
        title: `Tip for ${activity.sportType}`,
        description: `Here's a tip to improve your ${activity.sportType} performance...`,
        category: activity.sportType.toLowerCase(),
        videoUrl: this.getYouTubeVideoUrl(activity.sportType)
      }));

      return tips.slice(0, 5); // Limiter à 5 conseils
    } catch (error) {
      console.error('Error generating workout tips:', error);
      return this.getDefaultWorkoutTips();
    }
  }

  /**
   * Récupérer la météo pour l'utilisateur
   */
  private async getWeatherForUser(userId: string): Promise<WeatherInfo | null> {
    try {
      const user = await this.userModel.findById(userId).exec();
      
      if (!user || !user.location) {
        return null;
      }

      // Géocoder la localisation
      const geocodeResponse = await axios.get(
        `${this.openWeatherApiUrl}/weather`,
        {
          params: {
            q: user.location,
            appid: this.openWeatherApiKey,
            units: 'metric'
          }
        }
      );

      const weather = geocodeResponse.data;
      return {
        temperature: Math.round(weather.main.temp),
        condition: weather.weather[0].main,
        icon: `https://openweathermap.org/img/wn/${weather.weather[0].icon}@2x.png`,
        location: user.location
      };
    } catch (error) {
      console.error('Error fetching weather:', error);
      return null;
    }
  }

  /**
   * Générer un message de motivation
   */
  private async generateMotivationalMessage(userId: string, weeklyStats: WeeklyStats): Promise<string> {
    const messages = [
      "Keep going! You're doing great! 💪",
      "You're on fire! Keep it up! 🔥",
      "Amazing progress this week! 🌟",
      "You're crushing your goals! 💯",
      "Stay strong and keep moving! 🏃"
    ];

    // Choisir un message basé sur la progression
    if (weeklyStats.progress >= 100) {
      return "Congratulations! You've reached your weekly goal! 🎉";
    } else if (weeklyStats.progress >= 75) {
      return "You're almost there! Keep pushing! 💪";
    } else {
      return messages[Math.floor(Math.random() * messages.length)];
    }
  }

  /**
   * Créer un profil AI Coach pour un nouvel utilisateur
   */
  private async createAICoachProfile(userId: string): Promise<AICoachDocument> {
    const aiCoach = new this.aiCoachModel({
      userId,
      weeklyStats: {
        workouts: 0,
        calories: 0,
        minutes: 0,
        weeklyGoal: 150
      },
      suggestions: [],
      challenges: this.getDefaultChallenges(),
      workoutTips: this.getDefaultWorkoutTips(),
      lastUpdated: new Date()
    });

    return await aiCoach.save();
  }

  /**
   * Construire le contexte pour les suggestions
   */
  private buildContextForSuggestions(user: any, activities: any[]): any {
    const sportTypes = activities.map(a => a.sportType);
    const mostCommonSport = this.getMostCommon(sportTypes);

    return {
      userId: user._id,
      name: user.name,
      sportsInterests: user.sportsInterests || [],
      recentActivities: activities.slice(0, 5).map(a => ({
        sportType: a.sportType,
        date: a.date
      })),
      mostCommonSport
    };
  }

  /**
   * Enrichir les suggestions avec des données réelles
   */
  private async enrichSuggestions(suggestions: any[], userId: string): Promise<Suggestion[]> {
    const enriched: Suggestion[] = [];

    for (const suggestion of suggestions) {
      if (suggestion.type === 'activity') {
        // Trouver une activité similaire
        const similarActivity = await this.activityModel.findOne({
          sportType: suggestion.sportType || { $exists: true },
          visibility: 'public'
        }).exec();

        enriched.push({
          id: suggestion.id || `suggestion-${Date.now()}`,
          type: 'activity',
          title: suggestion.title,
          description: suggestion.description,
          activityId: similarActivity?._id.toString(),
          imageUrl: similarActivity?.imageUrl
        });
      } else {
        enriched.push({
          id: suggestion.id || `suggestion-${Date.now()}`,
          type: suggestion.type,
          title: suggestion.title,
          description: suggestion.description
        });
      }
    }

    return enriched;
  }

  /**
   * Obtenir l'URL d'une vidéo YouTube pour un sport
   */
  private getYouTubeVideoUrl(sportType: string): string {
    const videoMap: { [key: string]: string } = {
      'Running': 'https://www.youtube.com/watch?v=dQw4w9WgXcQ',
      'Cycling': 'https://www.youtube.com/watch?v=dQw4w9WgXcQ',
      'Basketball': 'https://www.youtube.com/watch?v=dQw4w9WgXcQ',
      'Football': 'https://www.youtube.com/watch?v=dQw4w9WgXcQ'
    };

    return videoMap[sportType] || 'https://www.youtube.com/watch?v=dQw4w9WgXcQ';
  }

  /**
   * Obtenir le sport le plus commun
   */
  private getMostCommon(items: string[]): string {
    const counts: { [key: string]: number } = {};
    items.forEach(item => {
      counts[item] = (counts[item] || 0) + 1;
    });

    return Object.keys(counts).reduce((a, b) => counts[a] > counts[b] ? a : b, items[0] || 'Running');
  }

  /**
   * Suggestions par défaut
   */
  private getDefaultSuggestions(): Suggestion[] {
    return [
      {
        id: 'default-1',
        type: 'activity',
        title: 'Join a Running Group',
        description: 'Find local running groups near you'
      },
      {
        id: 'default-2',
        type: 'partner',
        title: 'Find a Workout Partner',
        description: 'Connect with users who share your interests'
      }
    ];
  }

  /**
   * Défis par défaut
   */
  private getDefaultChallenges(): Challenge[] {
    return [
      {
        id: 'challenge-1',
        title: 'Weekly Goal',
        description: 'Complete 150 minutes of activity this week',
        progress: 0,
        target: 150,
        reward: '100 XP',
        expiresAt: new Date(Date.now() + 7 * 24 * 60 * 60 * 1000),
        category: 'weekly'
      }
    ];
  }

  /**
   * Conseils par défaut
   */
  private getDefaultWorkoutTips(): WorkoutTip[] {
    return [
      {
        id: 'tip-1',
        title: 'Warm Up Properly',
        description: 'Always warm up before intense workouts',
        category: 'general',
        videoUrl: 'https://www.youtube.com/watch?v=dQw4w9WgXcQ'
      }
    ];
  }
}
```

### 4. Controller (ai-coach.controller.ts)

```typescript
import { Controller, Get, Request, UseGuards, Query } from '@nestjs/common';
import { JwtAuthGuard } from '../auth/jwt-auth.guard';
import { AICoachService } from './ai-coach.service';
import { GetAICoachOverviewDto } from './dto/ai-coach-request.dto';

@Controller('ai-coach')
export class AICoachController {
  constructor(private readonly aiCoachService: AICoachService) {}

  /**
   * GET /ai-coach/overview
   * Récupérer l'aperçu complet de l'AI Coach
   */
  @Get('overview')
  @UseGuards(JwtAuthGuard)
  async getOverview(
    @Request() req,
    @Query() query: GetAICoachOverviewDto
  ) {
    const userId = query.userId || req.user.sub;
    return await this.aiCoachService.getAICoachOverview(userId);
  }

  /**
   * GET /ai-coach/suggestions
   * Récupérer uniquement les suggestions
   */
  @Get('suggestions')
  @UseGuards(JwtAuthGuard)
  async getSuggestions(@Request() req) {
    const userId = req.user.sub;
    const overview = await this.aiCoachService.getAICoachOverview(userId);
    return { suggestions: overview.suggestions };
  }

  /**
   * GET /ai-coach/challenges
   * Récupérer uniquement les défis
   */
  @Get('challenges')
  @UseGuards(JwtAuthGuard)
  async getChallenges(@Request() req) {
    const userId = req.user.sub;
    const overview = await this.aiCoachService.getAICoachOverview(userId);
    return { challenges: overview.challenges };
  }
}
```

---

## 📱 Frontend iOS (Swift)

### 1. Models

#### AICoachOverview.swift

```swift
import Foundation

struct AICoachOverview: Codable {
    let weeklyStats: WeeklyStats
    let suggestions: [Suggestion]
    let challenges: [Challenge]
    let workoutTips: [WorkoutTip]
    let weather: WeatherInfo?
    let motivationalMessage: String
}

struct WeeklyStats: Codable {
    let workouts: Int
    let calories: Int
    let minutes: Int
    let weeklyGoal: Int
    let progress: Double
}

struct Suggestion: Codable, Identifiable {
    let id: String
    let type: SuggestionType
    let title: String
    let description: String
    let activityId: String?
    let userId: String?
    let challengeId: String?
    let imageUrl: String?
    
    enum SuggestionType: String, Codable {
        case activity
        case partner
        case challenge
    }
}

struct Challenge: Codable, Identifiable {
    let id: String
    let title: String
    let description: String
    let progress: Int
    let target: Int
    let reward: String
    let expiresAt: String
    let category: String
    
    var progressPercentage: Double {
        return Double(progress) / Double(target) * 100
    }
}

struct WorkoutTip: Codable, Identifiable {
    let id: String
    let title: String
    let description: String
    let category: String
    let videoUrl: String?
    let thumbnailUrl: String?
}

struct WeatherInfo: Codable {
    let temperature: Int
    let condition: String
    let icon: String
    let location: String
}
```

### 2. Service API (AICoachService.swift)

```swift
import Foundation
import Combine

class AICoachService {
    static let shared = AICoachService()
    
    private let baseURL = "https://apinest-production.up.railway.app"
    private var cancellables = Set<AnyCancellable>()
    
    private init() {}
    
    /**
     * Récupérer l'aperçu complet de l'AI Coach
     */
    func getAICoachOverview() -> AnyPublisher<AICoachOverview, Error> {
        guard let token = UserSession.shared.token,
              let url = URL(string: "\(baseURL)/ai-coach/overview") else {
            return Fail(error: URLError(.badURL))
                .eraseToAnyPublisher()
        }
        
        var request = URLRequest(url: url)
        request.httpMethod = "GET"
        request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        
        return URLSession.shared.dataTaskPublisher(for: request)
            .map(\.data)
            .decode(type: AICoachOverview.self, decoder: JSONDecoder())
            .eraseToAnyPublisher()
    }
    
    /**
     * Récupérer uniquement les suggestions
     */
    func getSuggestions() -> AnyPublisher<[Suggestion], Error> {
        guard let token = UserSession.shared.token,
              let url = URL(string: "\(baseURL)/ai-coach/suggestions") else {
            return Fail(error: URLError(.badURL))
                .eraseToAnyPublisher()
        }
        
        var request = URLRequest(url: url)
        request.httpMethod = "GET"
        request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        
        return URLSession.shared.dataTaskPublisher(for: request)
            .map(\.data)
            .decode(type: SuggestionsResponse.self, decoder: JSONDecoder())
            .map(\.suggestions)
            .eraseToAnyPublisher()
    }
    
    /**
     * Récupérer uniquement les défis
     */
    func getChallenges() -> AnyPublisher<[Challenge], Error> {
        guard let token = UserSession.shared.token,
              let url = URL(string: "\(baseURL)/ai-coach/challenges") else {
            return Fail(error: URLError(.badURL))
                .eraseToAnyPublisher()
        }
        
        var request = URLRequest(url: url)
        request.httpMethod = "GET"
        request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        
        return URLSession.shared.dataTaskPublisher(for: request)
            .map(\.data)
            .decode(type: ChallengesResponse.self, decoder: JSONDecoder())
            .map(\.challenges)
            .eraseToAnyPublisher()
    }
}

struct SuggestionsResponse: Codable {
    let suggestions: [Suggestion]
}

struct ChallengesResponse: Codable {
    let challenges: [Challenge]
}
```

### 3. ViewModel (AICoachViewModel.swift)

```swift
import Foundation
import Combine
import SwiftUI

class AICoachViewModel: ObservableObject {
    @Published var isLoading = false
    @Published var overview: AICoachOverview?
    @Published var error: String?
    
    private let aiCoachService = AICoachService.shared
    private var cancellables = Set<AnyCancellable>()
    
    init() {
        loadOverview()
    }
    
    /**
     * Charger l'aperçu de l'AI Coach
     */
    func loadOverview() {
        isLoading = true
        error = nil
        
        aiCoachService.getAICoachOverview()
            .receive(on: DispatchQueue.main)
            .sink(
                receiveCompletion: { [weak self] completion in
                    self?.isLoading = false
                    if case .failure(let error) = completion {
                        self?.error = error.localizedDescription
                        print("❌ Error loading AI Coach overview: \(error)")
                    }
                },
                receiveValue: { [weak self] overview in
                    self?.overview = overview
                    print("✅ AI Coach overview loaded successfully")
                }
            )
            .store(in: &cancellables)
    }
    
    /**
     * Rafraîchir les données
     */
    func refresh() {
        loadOverview()
    }
}
```

### 4. Views

#### AICoachView.swift

```swift
import SwiftUI

struct AICoachView: View {
    @StateObject private var viewModel = AICoachViewModel()
    @State private var selectedTab = 0
    
    var body: some View {
        NavigationView {
            ZStack {
                // Background gradient
                LinearGradient(
                    colors: [
                        Color(red: 0.1, green: 0.1, blue: 0.18),
                        Color(red: 0.15, green: 0.15, blue: 0.25)
                    ],
                    startPoint: .top,
                    endPoint: .bottom
                )
                .ignoresSafeArea()
                
                if viewModel.isLoading && viewModel.overview == nil {
                    ProgressView()
                        .tint(.white)
                } else if let overview = viewModel.overview {
                    ScrollView {
                        VStack(spacing: 20) {
                            // Header with motivational message
                            HeaderSection(message: overview.motivationalMessage)
                            
                            // Weekly Stats Card
                            WeeklyStatsCard(stats: overview.weeklyStats)
                            
                            // Weather Card (if available)
                            if let weather = overview.weather {
                                WeatherCard(weather: weather)
                            }
                            
                            // Suggestions Section
                            SuggestionsSection(suggestions: overview.suggestions)
                            
                            // Challenges Section
                            ChallengesSection(challenges: overview.challenges)
                            
                            // Workout Tips Section
                            WorkoutTipsSection(tips: overview.workoutTips)
                        }
                        .padding()
                    }
                } else if let error = viewModel.error {
                    ErrorView(error: error, onRetry: {
                        viewModel.refresh()
                    })
                }
            }
            .navigationTitle("AI Coach")
            .navigationBarTitleDisplayMode(.large)
            .toolbar {
                ToolbarItem(placement: .navigationBarTrailing) {
                    Button(action: {
                        viewModel.refresh()
                    }) {
                        Image(systemName: "arrow.clockwise")
                            .foregroundColor(.white)
                    }
                }
            }
        }
    }
}

// MARK: - Header Section

struct HeaderSection: View {
    let message: String
    
    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text("AI Coach")
                .font(.system(size: 32, weight: .bold))
                .foregroundColor(.white)
            
            Text(message)
                .font(.system(size: 16, weight: .medium))
                .foregroundColor(.white.opacity(0.8))
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding()
    }
}

// MARK: - Weekly Stats Card

struct WeeklyStatsCard: View {
    let stats: WeeklyStats
    
    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text("This Week")
                .font(.system(size: 20, weight: .bold))
                .foregroundColor(.white)
            
            HStack(spacing: 20) {
                StatItem(icon: "figure.run", value: "\(stats.workouts)", label: "Workouts")
                StatItem(icon: "flame.fill", value: "\(stats.calories)", label: "Calories")
                StatItem(icon: "clock.fill", value: "\(stats.minutes)", label: "Minutes")
            }
            
            // Progress Bar
            VStack(alignment: .leading, spacing: 8) {
                HStack {
                    Text("Weekly goal")
                        .font(.system(size: 14, weight: .medium))
                        .foregroundColor(.white.opacity(0.8))
                    
                    Spacer()
                    
                    Text("\(Int(stats.progress))%")
                        .font(.system(size: 14, weight: .bold))
                        .foregroundColor(.white)
                }
                
                GeometryReader { geometry in
                    ZStack(alignment: .leading) {
                        Rectangle()
                            .fill(Color.white.opacity(0.2))
                            .frame(height: 8)
                            .cornerRadius(4)
                        
                        Rectangle()
                            .fill(Color(red: 1.0, green: 0.65, blue: 0.0))
                            .frame(width: geometry.size.width * CGFloat(stats.progress / 100), height: 8)
                            .cornerRadius(4)
                    }
                }
                .frame(height: 8)
            }
        }
        .padding()
        .background(
            RoundedRectangle(cornerRadius: 16)
                .fill(Color.white.opacity(0.1))
        )
    }
}

struct StatItem: View {
    let icon: String
    let value: String
    let label: String
    
    var body: some View {
        VStack(spacing: 8) {
            Image(systemName: icon)
                .font(.system(size: 24))
                .foregroundColor(.white)
            
            Text(value)
                .font(.system(size: 20, weight: .bold))
                .foregroundColor(.white)
            
            Text(label)
                .font(.system(size: 12))
                .foregroundColor(.white.opacity(0.7))
        }
        .frame(maxWidth: .infinity)
    }
}

// MARK: - Weather Card

struct WeatherCard: View {
    let weather: WeatherInfo
    
    var body: some View {
        HStack {
            AsyncImage(url: URL(string: weather.icon)) { image in
                image
                    .resizable()
                    .aspectRatio(contentMode: .fit)
            } placeholder: {
                ProgressView()
            }
            .frame(width: 50, height: 50)
            
            VStack(alignment: .leading, spacing: 4) {
                Text("\(weather.temperature)°C")
                    .font(.system(size: 24, weight: .bold))
                    .foregroundColor(.white)
                
                Text(weather.condition)
                    .font(.system(size: 14))
                    .foregroundColor(.white.opacity(0.8))
                
                Text(weather.location)
                    .font(.system(size: 12))
                    .foregroundColor(.white.opacity(0.6))
            }
            
            Spacer()
        }
        .padding()
        .background(
            RoundedRectangle(cornerRadius: 16)
                .fill(Color.white.opacity(0.1))
        )
    }
}

// MARK: - Suggestions Section

struct SuggestionsSection: View {
    let suggestions: [Suggestion]
    
    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("Personalized for you")
                .font(.system(size: 20, weight: .bold))
                .foregroundColor(.white)
            
            Text("Based on your activity history and preferences")
                .font(.system(size: 14))
                .foregroundColor(.white.opacity(0.7))
            
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 12) {
                    ForEach(suggestions) { suggestion in
                        SuggestionCard(suggestion: suggestion)
                    }
                }
            }
        }
    }
}

struct SuggestionCard: View {
    let suggestion: Suggestion
    
    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(suggestion.title)
                .font(.system(size: 16, weight: .bold))
                .foregroundColor(.white)
            
            Text(suggestion.description)
                .font(.system(size: 14))
                .foregroundColor(.white.opacity(0.8))
                .lineLimit(2)
            
            Spacer()
            
            Button(action: {
                // Handle suggestion tap
            }) {
                Text("Join Now")
                    .font(.system(size: 14, weight: .semibold))
                    .foregroundColor(.white)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 8)
                    .background(
                        RoundedRectangle(cornerRadius: 8)
                            .fill(Color(red: 1.0, green: 0.65, blue: 0.0))
                    )
            }
        }
        .padding()
        .frame(width: 200, height: 150)
        .background(
            RoundedRectangle(cornerRadius: 12)
                .fill(Color.white.opacity(0.1))
        )
    }
}

// MARK: - Challenges Section

struct ChallengesSection: View {
    let challenges: [Challenge]
    
    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("Challenges")
                .font(.system(size: 20, weight: .bold))
                .foregroundColor(.white)
            
            ForEach(challenges) { challenge in
                ChallengeCard(challenge: challenge)
            }
        }
    }
}

struct ChallengeCard: View {
    let challenge: Challenge
    
    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Text(challenge.title)
                    .font(.system(size: 18, weight: .bold))
                    .foregroundColor(.white)
                
                Spacer()
                
                Text("Reward: \(challenge.reward)")
                    .font(.system(size: 12, weight: .medium))
                    .foregroundColor(.white.opacity(0.8))
            }
            
            Text(challenge.description)
                .font(.system(size: 14))
                .foregroundColor(.white.opacity(0.8))
            
            // Progress Bar
            VStack(alignment: .leading, spacing: 4) {
                HStack {
                    Text("Progress")
                        .font(.system(size: 12))
                        .foregroundColor(.white.opacity(0.7))
                    
                    Spacer()
                    
                    Text("\(challenge.progress)/\(challenge.target)")
                        .font(.system(size: 12, weight: .bold))
                        .foregroundColor(.white)
                }
                
                GeometryReader { geometry in
                    ZStack(alignment: .leading) {
                        Rectangle()
                            .fill(Color.white.opacity(0.2))
                            .frame(height: 8)
                            .cornerRadius(4)
                        
                        Rectangle()
                            .fill(Color(red: 1.0, green: 0.65, blue: 0.0))
                            .frame(
                                width: geometry.size.width * CGFloat(challenge.progressPercentage / 100),
                                height: 8
                            )
                            .cornerRadius(4)
                    }
                }
                .frame(height: 8)
            }
            
            Button(action: {
                // Handle challenge start
            }) {
                Text("Start Challenge")
                    .font(.system(size: 14, weight: .semibold))
                    .foregroundColor(.white)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 10)
                    .background(
                        RoundedRectangle(cornerRadius: 8)
                            .fill(Color(red: 1.0, green: 0.65, blue: 0.0))
                    )
            }
        }
        .padding()
        .background(
            RoundedRectangle(cornerRadius: 12)
                .fill(Color.white.opacity(0.1))
        )
    }
}

// MARK: - Workout Tips Section

struct WorkoutTipsSection: View {
    let tips: [WorkoutTip]
    
    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("Workout Video Library")
                .font(.system(size: 20, weight: .bold))
                .foregroundColor(.white)
            
            Text("Watch expert-led tutorials and form guides")
                .font(.system(size: 14))
                .foregroundColor(.white.opacity(0.7))
            
            ForEach(tips) { tip in
                WorkoutTipCard(tip: tip)
            }
        }
    }
}

struct WorkoutTipCard: View {
    let tip: WorkoutTip
    
    var body: some View {
        HStack(spacing: 12) {
            // Thumbnail or icon
            RoundedRectangle(cornerRadius: 8)
                .fill(Color.white.opacity(0.2))
                .frame(width: 80, height: 80)
                .overlay(
                    Image(systemName: "play.circle.fill")
                        .font(.system(size: 32))
                        .foregroundColor(.white)
                )
            
            VStack(alignment: .leading, spacing: 4) {
                Text(tip.title)
                    .font(.system(size: 16, weight: .bold))
                    .foregroundColor(.white)
                
                Text(tip.description)
                    .font(.system(size: 14))
                    .foregroundColor(.white.opacity(0.8))
                    .lineLimit(2)
                
                Text(tip.category.capitalized)
                    .font(.system(size: 12))
                    .foregroundColor(.white.opacity(0.6))
            }
            
            Spacer()
        }
        .padding()
        .background(
            RoundedRectangle(cornerRadius: 12)
                .fill(Color.white.opacity(0.1))
        )
        .onTapGesture {
            if let videoUrl = tip.videoUrl, let url = URL(string: videoUrl) {
                UIApplication.shared.open(url)
            }
        }
    }
}

// MARK: - Error View

struct ErrorView: View {
    let error: String
    let onRetry: () -> Void
    
    var body: some View {
        VStack(spacing: 16) {
            Image(systemName: "exclamationmark.triangle")
                .font(.system(size: 48))
                .foregroundColor(.white.opacity(0.7))
            
            Text("Error")
                .font(.system(size: 20, weight: .bold))
                .foregroundColor(.white)
            
            Text(error)
                .font(.system(size: 14))
                .foregroundColor(.white.opacity(0.8))
                .multilineTextAlignment(.center)
                .padding(.horizontal)
            
            Button(action: onRetry) {
                Text("Retry")
                    .font(.system(size: 16, weight: .semibold))
                    .foregroundColor(.white)
                    .padding(.horizontal, 24)
                    .padding(.vertical, 12)
                    .background(
                        RoundedRectangle(cornerRadius: 8)
                            .fill(Color(red: 1.0, green: 0.65, blue: 0.0))
                    )
            }
        }
    }
}
```

---

## 🔗 Intégrations Externes

### 1. Strava OAuth

**Backend :**
```typescript
// strava-oauth.service.ts
async authorizeStrava(userId: string, code: string): Promise<void> {
  // Échanger le code contre un access token
  const tokenResponse = await axios.post('https://www.strava.com/oauth/token', {
    client_id: this.stravaClientId,
    client_secret: this.stravaClientSecret,
    code: code,
    grant_type: 'authorization_code'
  });

  // Sauvegarder le token
  await this.userModel.updateOne(
    { _id: userId },
    { stravaAccessToken: tokenResponse.data.access_token }
  ).exec();
}
```

**Frontend iOS :**
```swift
// StravaOAuthService.swift
func authorizeStrava() {
    let clientId = "YOUR_STRAVA_CLIENT_ID"
    let redirectUri = "yourapp://strava/callback"
    let scope = "read,activity:read"
    
    let authURL = URL(string: "https://www.strava.com/oauth/authorize?client_id=\(clientId)&redirect_uri=\(redirectUri)&response_type=code&scope=\(scope)")!
    
    UIApplication.shared.open(authURL)
}
```

### 2. Google Fit (Android)

**Kotlin :**
```kotlin
// FitnessSyncManager.kt
suspend fun syncGoogleFit(): Boolean {
    val fitnessOptions = FitnessOptions.builder()
        .addDataType(DataType.TYPE_STEP_COUNT_DELTA, FitnessOptions.ACCESS_READ)
        .addDataType(DataType.TYPE_CALORIES_EXPENDED, FitnessOptions.ACCESS_READ)
        .build()
    
    if (!GoogleSignIn.hasPermissions(account, fitnessOptions)) {
        // Demander les permissions
        return false
    }
    
    // Synchroniser les données
    return true
}
```

### 3. Apple Health (iOS)

**Swift :**
```swift
import HealthKit

class HealthKitService {
    private let healthStore = HKHealthStore()
    
    func requestAuthorization() {
        let typesToRead: Set<HKObjectType> = [
            HKObjectType.quantityType(forIdentifier: .stepCount)!,
            HKObjectType.quantityType(forIdentifier: .activeEnergyBurned)!
        ]
        
        healthStore.requestAuthorization(toShare: nil, read: typesToRead) { success, error in
            if success {
                self.syncHealthData()
            }
        }
    }
    
    func syncHealthData() {
        // Synchroniser les données HealthKit
    }
}
```

### 4. OpenWeather API

**Backend :**
```typescript
async getWeather(location: string): Promise<WeatherInfo> {
  const response = await axios.get(
    `https://api.openweathermap.org/data/2.5/weather`,
    {
      params: {
        q: location,
        appid: this.openWeatherApiKey,
        units: 'metric'
      }
    }
  );
  
  return {
    temperature: Math.round(response.data.main.temp),
    condition: response.data.weather[0].main,
    icon: `https://openweathermap.org/img/wn/${response.data.weather[0].icon}@2x.png`,
    location: location
  };
}
```

### 5. YouTube API

**Backend :**
```typescript
async getWorkoutVideos(sportType: string): Promise<string[]> {
  const response = await axios.get(
    'https://www.googleapis.com/youtube/v3/search',
    {
      params: {
        part: 'snippet',
        q: `${sportType} workout tutorial`,
        type: 'video',
        maxResults: 5,
        key: this.youtubeApiKey
      }
    }
  );
  
  return response.data.items.map((item: any) => 
    `https://www.youtube.com/watch?v=${item.id.videoId}`
  );
}
```

---

## 🧪 Tests

### Test Backend

```bash
# 1. Récupérer l'aperçu de l'AI Coach
curl -X GET "https://apinest-production.up.railway.app/ai-coach/overview" \
  -H "Authorization: Bearer YOUR_TOKEN"

# 2. Récupérer uniquement les suggestions
curl -X GET "https://apinest-production.up.railway.app/ai-coach/suggestions" \
  -H "Authorization: Bearer YOUR_TOKEN"

# 3. Récupérer uniquement les défis
curl -X GET "https://apinest-production.up.railway.app/ai-coach/challenges" \
  -H "Authorization: Bearer YOUR_TOKEN"
```

### Test iOS

1. **Tester le chargement de l'aperçu**
   - Ouvrir l'écran AI Coach
   - Vérifier que les statistiques s'affichent correctement

2. **Tester les suggestions**
   - Vérifier que les suggestions personnalisées s'affichent
   - Tester le clic sur "Join Now"

3. **Tester les défis**
   - Vérifier que les défis actifs s'affichent
   - Tester le bouton "Start Challenge"

---

## 🔍 Dépannage

### Problème : Les suggestions ne s'affichent pas

**Solution :**
1. Vérifier que l'API OpenAI est configurée correctement
2. Vérifier que l'utilisateur a des activités dans son historique
3. Vérifier les logs du backend pour les erreurs

### Problème : La météo ne s'affiche pas

**Solution :**
1. Vérifier que l'utilisateur a une localisation définie
2. Vérifier que la clé API OpenWeather est valide
3. Vérifier les permissions de localisation

### Problème : Erreur 401 Unauthorized

**Solution :**
1. Vérifier que le token JWT est valide
2. Vérifier que le token est bien envoyé dans l'en-tête Authorization

---

## ✅ Checklist d'Implémentation

### Backend
- [ ] Créer le schéma `AICoach` dans MongoDB
- [ ] Implémenter `AICoachService` avec toutes les méthodes
- [ ] Configurer les clés API (OpenAI, OpenWeather, YouTube)
- [ ] Ajouter les endpoints dans le controller
- [ ] Tester les intégrations externes

### Frontend iOS
- [ ] Créer les modèles (AICoachOverview, etc.)
- [ ] Implémenter `AICoachService`
- [ ] Créer `AICoachViewModel`
- [ ] Créer `AICoachView` avec tous les composants
- [ ] Intégrer HealthKit pour la synchronisation
- [ ] Tester l'interface utilisateur

---

## 📚 Ressources

- [OpenAI API Documentation](https://platform.openai.com/docs)
- [OpenWeather API](https://openweathermap.org/api)
- [YouTube Data API](https://developers.google.com/youtube/v3)
- [Strava API](https://developers.strava.com/)
- [HealthKit Documentation](https://developer.apple.com/documentation/healthkit)

---

## 🎉 Résultat Final

Après l'implémentation complète, vous aurez :

1. **AI Coach fonctionnel** : Recommandations personnalisées basées sur l'IA
2. **Statistiques en temps réel** : Suivi hebdomadaire des activités
3. **Défis motivants** : Challenges personnalisés avec récompenses
4. **Intégrations complètes** : Strava, Google Fit, Apple Health, OpenWeather, YouTube

Le système est maintenant prêt pour la production ! 🚀


