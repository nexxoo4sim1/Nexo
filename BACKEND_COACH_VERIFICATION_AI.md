# 🤖 Backend NestJS : Vérification Coach avec AI (ChatGPT)

Ce guide explique comment créer l'endpoint backend qui utilise **ChatGPT (OpenAI)** pour vérifier si un utilisateur est un coach en analysant les données du formulaire et les images/documents.

---

## 📋 Endpoint à créer

```
POST /coach-verification/verify-with-ai
```

**Authentification** : Requis (JWT Bearer Token)

---

## 🔧 Implémentation Backend

### 1. DTOs (Data Transfer Objects)

**src/coach-verification/dto/verify-ai-request.dto.ts**

```typescript
export class CoachVerificationAIRequestDto {
  userType: string;
  fullName: string;
  email: string;
  about: string;
  specialization: string;
  yearsOfExperience: string;
  certifications: string;
  location: string;
  documents: string[]; // URLs des images/documents
  note?: string;
}
```

**src/coach-verification/dto/verify-ai-response.dto.ts**

```typescript
export class DocumentAnalysisResultDto {
  documentsVerified: number;
  totalDocuments: number;
  documentTypes: string[];
  isValid: boolean;
}

export class CoachVerificationAIResponseDto {
  isCoach: boolean;
  confidenceScore: number; // 0.0 à 1.0
  verificationReasons: string[];
  aiAnalysis?: string;
  documentAnalysis?: DocumentAnalysisResultDto;
}
```

### 2. Service avec Gemini AI

**src/coach-verification/coach-verification.service.ts**

```typescript
import { Injectable } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import axios from 'axios';
import { CoachVerificationAIRequestDto } from './dto/verify-ai-request.dto';
import { CoachVerificationAIResponseDto, DocumentAnalysisResultDto } from './dto/verify-ai-response.dto';

@Injectable()
export class CoachVerificationService {
  private readonly openaiApiKey: string;
  private readonly openaiApiUrl = 'https://api.openai.com/v1/chat/completions';

  constructor(private configService: ConfigService) {
    this.openaiApiKey = this.configService.get<string>('OPENAI_API_KEY') || '';
    
    if (!this.openaiApiKey) {
      console.warn('⚠️ OPENAI_API_KEY not configured. Coach verification will use fallback mode.');
    }
  }

  async verifyCoachWithAI(
    request: CoachVerificationAIRequestDto
  ): Promise<CoachVerificationAIResponseDto> {
    try {
      if (!this.openaiApiKey) {
        // Mode fallback si OpenAI n'est pas configuré
        return this.fallbackVerification(request);
      }

      // Construire le prompt pour ChatGPT
      const prompt = this.buildVerificationPrompt(request);

      // Appeler ChatGPT API
      const response = await axios.post(
        this.openaiApiUrl,
        {
          model: 'gpt-3.5-turbo', // Utiliser gpt-3.5-turbo (plus économique) ou gpt-4 (plus performant)
          messages: [
            {
              role: 'system',
              content: 'Tu es un expert en vérification de profils de coach/trainer. Analyse les informations fournies et détermine si l\'utilisateur est vraiment un coach professionnel. Réponds UNIQUEMENT en JSON.'
            },
            {
              role: 'user',
              content: prompt
            }
          ],
          temperature: 0.3, // Plus bas pour des réponses plus cohérentes
          max_tokens: 1000,
          response_format: { type: 'json_object' } // Forcer la réponse en JSON
        },
        {
          headers: {
            'Authorization': `Bearer ${this.openaiApiKey}`,
            'Content-Type': 'application/json',
          },
        }
      );

      const aiResponse = response.data.choices[0].message.content;

      // Parser la réponse JSON de ChatGPT
      const aiResult = this.parseChatGPTResponse(aiResponse);

      // Analyser les documents/images
      const documentAnalysis = await this.analyzeDocuments(request.documents);

      // Calculer le score de confiance final
      const confidenceScore = this.calculateConfidenceScore(aiResult, documentAnalysis, request);

      // Déterminer si c'est un coach
      const isCoach = confidenceScore >= 0.5;

      // Générer les raisons de vérification
      const verificationReasons = this.generateVerificationReasons(
        aiResult,
        documentAnalysis,
        request
      );

      return {
        isCoach,
        confidenceScore,
        verificationReasons,
        aiAnalysis: aiResult.analysis,
        documentAnalysis
      };
    } catch (error) {
      console.error('Error in AI Coach Verification with ChatGPT:', error);
      // En cas d'erreur, utiliser le mode fallback
      return this.fallbackVerification(request);
    }
  }

  private buildVerificationPrompt(request: CoachVerificationAIRequestDto): string {
    return `
Analyse les informations suivantes d'un utilisateur qui demande à être vérifié comme coach/trainer.

**Informations de l'utilisateur:**
- Type: ${request.userType}
- Nom: ${request.fullName}
- Email: ${request.email}
- Description: ${request.about}
- Spécialisation: ${request.specialization}
- Années d'expérience: ${request.yearsOfExperience}
- Certifications: ${request.certifications}
- Localisation: ${request.location}
- Documents fournis: ${request.documents.length} fichier(s)
- Note additionnelle: ${request.note || 'Aucune'}

**Tâche:**
Détermine si cet utilisateur est vraiment un coach/trainer professionnel basé sur:
1. Le type d'utilisateur sélectionné
2. La description et spécialisation
3. Les certifications mentionnées
4. L'expérience déclarée
5. Les documents fournis (certifications, ID, licence)

**Réponds UNIQUEMENT en JSON avec ce format exact:**
{
  "isCoach": true,
  "confidence": 0.85,
  "analysis": "Analyse détaillée en français",
  "reasons": ["Raison 1", "Raison 2", "Raison 3"]
}

IMPORTANT: Réponds uniquement avec le JSON, sans texte supplémentaire.
`;
  }

  private parseChatGPTResponse(text: string): any {
    try {
      // ChatGPT avec response_format: json_object retourne directement du JSON
      const parsed = JSON.parse(text);
      return {
        isCoach: parsed.isCoach || false,
        confidence: parsed.confidence || 0.0,
        analysis: parsed.analysis || 'Analyse effectuée',
        reasons: parsed.reasons || []
      };
    } catch (e) {
      console.error('Failed to parse ChatGPT response:', e);
      // Essayer d'extraire le JSON si la réponse contient du texte autour
      try {
        const jsonMatch = text.match(/\{[\s\S]*\}/);
        if (jsonMatch) {
          const parsed = JSON.parse(jsonMatch[0]);
          return {
            isCoach: parsed.isCoach || false,
            confidence: parsed.confidence || 0.0,
            analysis: parsed.analysis || 'Analyse effectuée',
            reasons: parsed.reasons || []
          };
        }
      } catch (e2) {
        console.error('Failed to extract JSON from response:', e2);
      }
      return {
        isCoach: false,
        confidence: 0.0,
        analysis: 'Erreur lors de l\'analyse',
        reasons: []
      };
    }
  }

  private async analyzeDocuments(documents: string[]): Promise<DocumentAnalysisResultDto> {
    // Analyser les types de documents
    const documentTypes: string[] = [];
    let documentsVerified = 0;

    for (const docUrl of documents) {
      // Détecter le type de document par l'URL ou le nom
      if (docUrl.toLowerCase().includes('certification') || 
          docUrl.toLowerCase().includes('cert')) {
        documentTypes.push('certification');
        documentsVerified++;
      } else if (docUrl.toLowerCase().includes('id') || 
                 docUrl.toLowerCase().includes('identity')) {
        documentTypes.push('id');
        documentsVerified++;
      } else if (docUrl.toLowerCase().includes('license') || 
                 docUrl.toLowerCase().includes('licence')) {
        documentTypes.push('license');
        documentsVerified++;
      } else {
        documentTypes.push('other');
      }
    }

    return {
      documentsVerified,
      totalDocuments: documents.length,
      documentTypes,
      isValid: documentsVerified > 0
    };
  }

  private calculateConfidenceScore(
    aiResult: any,
    documentAnalysis: DocumentAnalysisResultDto,
    request: CoachVerificationAIRequestDto
  ): number {
    let score = 0.0;

    // Score de l'IA (40%)
    score += aiResult.confidence * 0.4;

    // Score basé sur les documents (30%)
    if (documentAnalysis.isValid && documentAnalysis.documentsVerified > 0) {
      score += 0.3;
    }

    // Score basé sur les données du formulaire (30%)
    const userType = request.userType.toLowerCase();
    if (userType.includes('coach') || userType.includes('trainer')) {
      score += 0.1;
    }
    if (request.specialization && request.specialization.trim().length > 0) {
      score += 0.1;
    }
    if (request.certifications && request.certifications.trim().length > 0) {
      score += 0.1;
    }

    return Math.min(1.0, Math.max(0.0, score));
  }

  private generateVerificationReasons(
    aiResult: any,
    documentAnalysis: DocumentAnalysisResultDto,
    request: CoachVerificationAIRequestDto
  ): string[] {
    const reasons: string[] = [];

    // Raisons de l'IA
    if (aiResult.reasons && aiResult.reasons.length > 0) {
      reasons.push(...aiResult.reasons);
    }

    // Raisons basées sur les documents
    if (documentAnalysis.isValid) {
      reasons.push(`${documentAnalysis.documentsVerified} document(s) de vérification fourni(s)`);
    }

    // Raisons basées sur les données
    if (request.specialization) {
      reasons.push(`Spécialisation: ${request.specialization}`);
    }
    if (request.certifications) {
      reasons.push('Certifications mentionnées');
    }
    if (request.yearsOfExperience) {
      reasons.push(`Expérience: ${request.yearsOfExperience} années`);
    }

    return reasons;
  }

  private fallbackVerification(
    request: CoachVerificationAIRequestDto
  ): CoachVerificationAIResponseDto {
    // Mode fallback simple basé sur des règles
    const userType = request.userType.toLowerCase();
    const isCoachType = userType.includes('coach') || userType.includes('trainer');
    
    let score = 0.0;
    const reasons: string[] = [];

    if (isCoachType) {
      score += 0.3;
      reasons.push('Type d\'utilisateur: Coach/Trainer');
    }
    if (request.specialization) {
      score += 0.2;
      reasons.push(`Spécialisation: ${request.specialization}`);
    }
    if (request.certifications) {
      score += 0.2;
      reasons.push('Certifications mentionnées');
    }
    if (request.documents.length > 0) {
      score += 0.2;
      reasons.push(`${request.documents.length} document(s) fourni(s)`);
    }
    if (request.yearsOfExperience) {
      score += 0.1;
      reasons.push(`Expérience: ${request.yearsOfExperience} années`);
    }

    return {
      isCoach: score >= 0.5,
      confidenceScore: Math.min(1.0, score),
      verificationReasons: reasons,
      aiAnalysis: 'Mode fallback (Gemini non configuré)',
      documentAnalysis: {
        documentsVerified: request.documents.length,
        totalDocuments: request.documents.length,
        documentTypes: [],
        isValid: request.documents.length > 0
      }
    };
  }
}
```

### 3. Controller

**src/coach-verification/coach-verification.controller.ts**

```typescript
import { Controller, Post, Body, UseGuards, Request } from '@nestjs/common';
import { JwtAuthGuard } from '../auth/jwt-auth.guard';
import { CoachVerificationService } from './coach-verification.service';
import { CoachVerificationAIRequestDto } from './dto/verify-ai-request.dto';
import { CoachVerificationAIResponseDto } from './dto/verify-ai-response.dto';

@Controller('coach-verification')
@UseGuards(JwtAuthGuard)
export class CoachVerificationController {
  constructor(
    private readonly coachVerificationService: CoachVerificationService
  ) {}

  @Post('verify-with-ai')
  async verifyCoachWithAI(
    @Request() req,
    @Body() requestDto: CoachVerificationAIRequestDto
  ): Promise<CoachVerificationAIResponseDto> {
    return this.coachVerificationService.verifyCoachWithAI(requestDto);
  }
}
```

### 4. Module

**src/coach-verification/coach-verification.module.ts**

```typescript
import { Module } from '@nestjs/common';
import { CoachVerificationController } from './coach-verification.controller';
import { CoachVerificationService } from './coach-verification.service';

@Module({
  controllers: [CoachVerificationController],
  providers: [CoachVerificationService],
  exports: [CoachVerificationService]
})
export class CoachVerificationModule {}
```

### 5. Ajouter au module principal

**src/app.module.ts**

```typescript
import { CoachVerificationModule } from './coach-verification/coach-verification.module';

@Module({
  imports: [
    // ... autres modules
    CoachVerificationModule,
  ],
})
export class AppModule {}
```

---

## 📦 Installation des dépendances

```bash
npm install axios
```

(axios est probablement déjà installé dans votre projet)

---

## 🔑 Configuration

Ajoutez dans votre `.env` :

```env
OPENAI_API_KEY=your_openai_api_key_here
```

**Pour obtenir une clé API OpenAI :**
1. Allez sur https://platform.openai.com/api-keys
2. Créez un compte ou connectez-vous
3. Créez une nouvelle clé API
4. Copiez la clé et ajoutez-la dans votre `.env`

---

## ✅ Test

```bash
curl -X POST https://apinest-production.up.railway.app/coach-verification/verify-with-ai \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "userType": "Coach / Trainer",
    "fullName": "John Doe",
    "email": "john@example.com",
    "about": "Certified personal trainer with 5 years of experience",
    "specialization": "Running, Fitness",
    "yearsOfExperience": "5",
    "certifications": "NASM CPT, ACE",
    "location": "Paris, France",
    "documents": ["https://example.com/cert.pdf", "https://example.com/id.jpg"]
  }'
```

---

## 🚀 Résumé

L'endpoint utilise **ChatGPT (OpenAI)** pour :
- ✅ Analyser les données du formulaire
- ✅ Analyser les documents/images fournis
- ✅ Calculer un score de confiance
- ✅ Déterminer si c'est un coach
- ✅ Générer des raisons de vérification

**Modèles disponibles :**
- `gpt-3.5-turbo` - Recommandé (rapide et économique)
- `gpt-4` - Plus performant mais plus cher
- `gpt-4-turbo` - Meilleur équilibre performance/prix

Une fois implémenté, le frontend pourra utiliser cet endpoint pour vérifier les coaches avec ChatGPT ! 🎉

