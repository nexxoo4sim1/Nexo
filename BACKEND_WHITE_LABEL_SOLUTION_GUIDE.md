# 🎨 Guide Backend Complet - White Label Solution (NestJS)

## 📋 Vue d'Ensemble

Ce guide détaille l'implémentation complète de la **White Label Solution** dans le backend NestJS pour permettre aux utilisateurs Premium Platinum de personnaliser complètement leur présence sur la plateforme avec leur propre identité de marque.

---

## 🏗️ Architecture Backend

### Structure des fichiers

```
backend/
├── src/
│   ├── white-label/
│   │   ├── white-label.module.ts
│   │   ├── white-label.service.ts
│   │   ├── white-label.controller.ts
│   │   ├── white-label.schema.ts
│   │   ├── white-label.guard.ts
│   │   └── dto/
│   │       ├── create-white-label.dto.ts
│   │       ├── update-white-label.dto.ts
│   │       └── white-label-response.dto.ts
│   ├── subscription/
│   │   └── subscription.service.ts (modifié pour vérifier whiteLabel)
│   └── users/
│       └── users.service.ts (pour lier whiteLabel au profil)
```

---

## 📦 1. Schéma MongoDB (White Label)

```typescript
// src/white-label/white-label.schema.ts
import { Prop, Schema, SchemaFactory } from '@nestjs/mongoose';
import { Document, Types } from 'mongoose';

export type WhiteLabelDocument = WhiteLabel & Document;

@Schema({ timestamps: true })
export class WhiteLabel {
  @Prop({ 
    type: Types.ObjectId, 
    ref: 'User', 
    required: true, 
    unique: true,
    index: true 
  })
  userId: Types.ObjectId;

  @Prop({ type: Boolean, default: false })
  enabled: boolean; // Si la White Label est activée

  // Logo et identité visuelle
  @Prop({ type: String })
  logoUrl?: string; // URL du logo personnalisé

  @Prop({ type: String, default: '#000000' })
  primaryColor: string; // Couleur principale de la marque

  @Prop({ type: String, default: '#FFFFFF' })
  secondaryColor: string; // Couleur secondaire

  @Prop({ type: String, default: '#808080' })
  accentColor: string; // Couleur d'accentuation

  @Prop({ type: String, default: 'Inter' })
  fontFamily: string; // Police de caractères

  @Prop({ type: String })
  companyName?: string; // Nom de l'entreprise/coach

  @Prop({ type: String })
  companyEmail?: string; // Email de contact

  // Domaines personnalisés
  @Prop({ type: String, unique: true, sparse: true })
  customDomain?: string; // Ex: activites.coachmartin.com

  @Prop({ type: Boolean, default: false })
  hideNexoBranding: boolean; // Masquer "Propulsé par Nexo Sports"

  @Prop({ type: String })
  footerText?: string; // Texte personnalisé pour le footer

  // Email personnalisé
  @Prop({ type: String })
  emailFromName?: string; // Nom d'envoi des emails

  @Prop({ type: String })
  emailFromAddress?: string; // Adresse d'envoi personnalisée

  // Personnalisation avancée
  @Prop({ type: Object })
  customCSS?: Record<string, any>; // CSS personnalisé (optionnel)

  @Prop({ type: Object })
  metadata?: Record<string, any>; // Métadonnées personnalisées

  @Prop({ type: Date })
  activatedAt?: Date; // Date d'activation

  @Prop({ type: Date })
  expiresAt?: Date; // Date d'expiration (si nécessaire)
}

export const WhiteLabelSchema = SchemaFactory.createForClass(WhiteLabel);

// Index pour les requêtes fréquentes
WhiteLabelSchema.index({ userId: 1, enabled: 1 });
WhiteLabelSchema.index({ customDomain: 1 });
WhiteLabelSchema.index({ enabled: 1 });
```

---

## 🎯 2. DTOs (Data Transfer Objects)

### Create White Label DTO

```typescript
// src/white-label/dto/create-white-label.dto.ts
import { IsString, IsOptional, IsBoolean, IsUrl, IsHexColor, IsEmail } from 'class-validator';

export class CreateWhiteLabelDto {
  @IsOptional()
  @IsUrl()
  logoUrl?: string;

  @IsOptional()
  @IsHexColor()
  primaryColor?: string;

  @IsOptional()
  @IsHexColor()
  secondaryColor?: string;

  @IsOptional()
  @IsHexColor()
  accentColor?: string;

  @IsOptional()
  @IsString()
  fontFamily?: string;

  @IsOptional()
  @IsString()
  companyName?: string;

  @IsOptional()
  @IsEmail()
  companyEmail?: string;

  @IsOptional()
  @IsString()
  customDomain?: string;

  @IsOptional()
  @IsBoolean()
  hideNexoBranding?: boolean;

  @IsOptional()
  @IsString()
  footerText?: string;

  @IsOptional()
  @IsString()
  emailFromName?: string;

  @IsOptional()
  @IsEmail()
  emailFromAddress?: string;
}
```

### Update White Label DTO

```typescript
// src/white-label/dto/update-white-label.dto.ts
import { PartialType } from '@nestjs/mapped-types';
import { CreateWhiteLabelDto } from './create-white-label.dto';

export class UpdateWhiteLabelDto extends PartialType(CreateWhiteLabelDto) {
  @IsOptional()
  @IsBoolean()
  enabled?: boolean;
}
```

### White Label Response DTO

```typescript
// src/white-label/dto/white-label-response.dto.ts
export class WhiteLabelResponseDto {
  id: string;
  userId: string;
  enabled: boolean;
  logoUrl?: string;
  primaryColor: string;
  secondaryColor: string;
  accentColor: string;
  fontFamily: string;
  companyName?: string;
  companyEmail?: string;
  customDomain?: string;
  hideNexoBranding: boolean;
  footerText?: string;
  emailFromName?: string;
  emailFromAddress?: string;
  activatedAt?: Date;
  expiresAt?: Date;
  createdAt: Date;
  updatedAt: Date;
}
```

---

## 🔧 3. Service White Label

```typescript
// src/white-label/white-label.service.ts
import { Injectable, NotFoundException, BadRequestException, Logger, ForbiddenException } from '@nestjs/common';
import { InjectModel } from '@nestjs/mongoose';
import { Model } from 'mongoose';
import { WhiteLabel, WhiteLabelDocument } from './white-label.schema';
import { CreateWhiteLabelDto } from './dto/create-white-label.dto';
import { UpdateWhiteLabelDto } from './dto/update-white-label.dto';
import { WhiteLabelResponseDto } from './dto/white-label-response.dto';
import { SubscriptionService } from '../subscription/subscription.service';
import { SubscriptionType } from '../subscription/subscription.schema';

@Injectable()
export class WhiteLabelService {
  private readonly logger = new Logger(WhiteLabelService.name);

  constructor(
    @InjectModel(WhiteLabel.name)
    private whiteLabelModel: Model<WhiteLabelDocument>,
    private subscriptionService: SubscriptionService,
  ) {}

  /**
   * Vérifie si l'utilisateur a accès à White Label (Premium Platinum requis)
   */
  async checkWhiteLabelAccess(userId: string): Promise<boolean> {
    const subscription = await this.subscriptionService.getUserSubscription(userId);
    
    if (!subscription) {
      return false;
    }

    // Vérifier que l'utilisateur a Premium Platinum
    const hasAccess = subscription.type === SubscriptionType.PREMIUM_PLATINUM && 
                     subscription.status === 'active';
    
    this.logger.debug(`White Label access check for user ${userId}: ${hasAccess}`);
    return hasAccess;
  }

  /**
   * Crée ou met à jour la configuration White Label
   */
  async createOrUpdateWhiteLabel(
    userId: string,
    createDto: CreateWhiteLabelDto | UpdateWhiteLabelDto,
  ): Promise<WhiteLabelDocument> {
    // Vérifier l'accès Premium Platinum
    const hasAccess = await this.checkWhiteLabelAccess(userId);
    if (!hasAccess) {
      throw new ForbiddenException(
        'White Label Solution requires Premium Platinum subscription'
      );
    }

    // Vérifier si un domaine personnalisé est déjà utilisé
    if (createDto.customDomain) {
      const existing = await this.whiteLabelModel.findOne({
        customDomain: createDto.customDomain,
        userId: { $ne: userId },
      }).exec();

      if (existing) {
        throw new BadRequestException(
          'This custom domain is already in use by another user'
        );
      }
    }

    // Créer ou mettre à jour
    let whiteLabel = await this.whiteLabelModel.findOne({ userId }).exec();

    if (whiteLabel) {
      // Mettre à jour
      Object.assign(whiteLabel, createDto);
      if (!whiteLabel.activatedAt) {
        whiteLabel.activatedAt = new Date();
      }
      whiteLabel.enabled = true; // Activer automatiquement après configuration
    } else {
      // Créer
      whiteLabel = new this.whiteLabelModel({
        userId,
        ...createDto,
        enabled: true,
        activatedAt: new Date(),
        primaryColor: createDto.primaryColor || '#000000',
        secondaryColor: createDto.secondaryColor || '#FFFFFF',
        accentColor: createDto.accentColor || '#808080',
        fontFamily: createDto.fontFamily || 'Inter',
        hideNexoBranding: createDto.hideNexoBranding ?? false,
      });
    }

    const saved = await whiteLabel.save();
    this.logger.log(`White Label configuration saved for user ${userId}`);
    
    return saved;
  }

  /**
   * Récupère la configuration White Label d'un utilisateur
   */
  async getWhiteLabelByUserId(userId: string): Promise<WhiteLabelDocument | null> {
    return this.whiteLabelModel.findOne({ userId }).exec();
  }

  /**
   * Récupère la configuration White Label par domaine personnalisé
   */
  async getWhiteLabelByDomain(customDomain: string): Promise<WhiteLabelDocument | null> {
    return this.whiteLabelModel.findOne({ 
      customDomain,
      enabled: true 
    }).exec();
  }

  /**
   * Active ou désactive White Label
   */
  async toggleWhiteLabel(userId: string, enabled: boolean): Promise<WhiteLabelDocument> {
    const hasAccess = await this.checkWhiteLabelAccess(userId);
    if (!hasAccess) {
      throw new ForbiddenException(
        'White Label Solution requires Premium Platinum subscription'
      );
    }

    const whiteLabel = await this.whiteLabelModel.findOne({ userId }).exec();
    
    if (!whiteLabel) {
      throw new NotFoundException('White Label configuration not found');
    }

    whiteLabel.enabled = enabled;
    if (enabled && !whiteLabel.activatedAt) {
      whiteLabel.activatedAt = new Date();
    }

    return whiteLabel.save();
  }

  /**
   * Supprime la configuration White Label
   */
  async deleteWhiteLabel(userId: string): Promise<void> {
    const whiteLabel = await this.whiteLabelModel.findOne({ userId }).exec();
    
    if (whiteLabel) {
      await whiteLabel.deleteOne();
      this.logger.log(`White Label configuration deleted for user ${userId}`);
    }
  }

  /**
   * Génère le CSS personnalisé à partir de la configuration
   */
  generateCustomCSS(whiteLabel: WhiteLabelDocument): string {
    return `
      :root {
        --primary-color: ${whiteLabel.primaryColor};
        --secondary-color: ${whiteLabel.secondaryColor};
        --accent-color: ${whiteLabel.accentColor};
        --font-family: ${whiteLabel.fontFamily}, sans-serif;
      }
      
      .white-label-container {
        --primary: ${whiteLabel.primaryColor};
        --secondary: ${whiteLabel.secondaryColor};
        --accent: ${whiteLabel.accentColor};
        font-family: ${whiteLabel.fontFamily}, sans-serif;
      }
    `;
  }

  /**
   * Convertit WhiteLabel en DTO de réponse
   */
  toResponseDto(whiteLabel: WhiteLabelDocument): WhiteLabelResponseDto {
    return {
      id: whiteLabel._id.toString(),
      userId: whiteLabel.userId.toString(),
      enabled: whiteLabel.enabled,
      logoUrl: whiteLabel.logoUrl,
      primaryColor: whiteLabel.primaryColor,
      secondaryColor: whiteLabel.secondaryColor,
      accentColor: whiteLabel.accentColor,
      fontFamily: whiteLabel.fontFamily,
      companyName: whiteLabel.companyName,
      companyEmail: whiteLabel.companyEmail,
      customDomain: whiteLabel.customDomain,
      hideNexoBranding: whiteLabel.hideNexoBranding,
      footerText: whiteLabel.footerText,
      emailFromName: whiteLabel.emailFromName,
      emailFromAddress: whiteLabel.emailFromAddress,
      activatedAt: whiteLabel.activatedAt,
      expiresAt: whiteLabel.expiresAt,
      createdAt: whiteLabel.createdAt,
      updatedAt: whiteLabel.updatedAt,
    };
  }
}
```

---

## 🛡️ 4. Guard pour Vérifier l'Accès White Label

```typescript
// src/white-label/white-label.guard.ts
import {
  Injectable,
  CanActivate,
  ExecutionContext,
  ForbiddenException,
} from '@nestjs/common';
import { WhiteLabelService } from './white-label.service';

@Injectable()
export class WhiteLabelAccessGuard implements CanActivate {
  constructor(private whiteLabelService: WhiteLabelService) {}

  async canActivate(context: ExecutionContext): Promise<boolean> {
    const request = context.switchToHttp().getRequest();
    const userId = request.user?.userId || request.user?.sub;

    if (!userId) {
      throw new ForbiddenException('User not authenticated');
    }

    const hasAccess = await this.whiteLabelService.checkWhiteLabelAccess(userId);

    if (!hasAccess) {
      throw new ForbiddenException(
        'White Label Solution requires Premium Platinum subscription'
      );
    }

    return true;
  }
}
```

---

## 🎮 5. Controller White Label

```typescript
// src/white-label/white-label.controller.ts
import {
  Controller,
  Get,
  Post,
  Put,
  Delete,
  Body,
  UseGuards,
  Request,
  HttpCode,
  HttpStatus,
} from '@nestjs/common';
import { JwtAuthGuard } from '../auth/jwt-auth.guard';
import { WhiteLabelAccessGuard } from './white-label.guard';
import { WhiteLabelService } from './white-label.service';
import { CreateWhiteLabelDto } from './dto/create-white-label.dto';
import { UpdateWhiteLabelDto } from './dto/update-white-label.dto';
import { WhiteLabelResponseDto } from './dto/white-label-response.dto';

@Controller('white-label')
@UseGuards(JwtAuthGuard)
export class WhiteLabelController {
  constructor(private whiteLabelService: WhiteLabelService) {}

  /**
   * GET /white-label
   * Récupère la configuration White Label de l'utilisateur
   */
  @Get()
  async getMyWhiteLabel(@Request() req): Promise<WhiteLabelResponseDto | null> {
    const userId = req.user.userId || req.user.sub;
    const whiteLabel = await this.whiteLabelService.getWhiteLabelByUserId(userId);
    
    if (!whiteLabel) {
      return null;
    }

    return this.whiteLabelService.toResponseDto(whiteLabel);
  }

  /**
   * POST /white-label
   * Crée ou met à jour la configuration White Label
   */
  @Post()
  @UseGuards(WhiteLabelAccessGuard)
  async createOrUpdateWhiteLabel(
    @Request() req,
    @Body() createDto: CreateWhiteLabelDto,
  ): Promise<WhiteLabelResponseDto> {
    const userId = req.user.userId || req.user.sub;
    const whiteLabel = await this.whiteLabelService.createOrUpdateWhiteLabel(
      userId,
      createDto,
    );

    return this.whiteLabelService.toResponseDto(whiteLabel);
  }

  /**
   * PUT /white-label
   * Met à jour la configuration White Label
   */
  @Put()
  @UseGuards(WhiteLabelAccessGuard)
  async updateWhiteLabel(
    @Request() req,
    @Body() updateDto: UpdateWhiteLabelDto,
  ): Promise<WhiteLabelResponseDto> {
    const userId = req.user.userId || req.user.sub;
    const whiteLabel = await this.whiteLabelService.createOrUpdateWhiteLabel(
      userId,
      updateDto,
    );

    return this.whiteLabelService.toResponseDto(whiteLabel);
  }

  /**
   * PUT /white-label/toggle
   * Active ou désactive White Label
   */
  @Put('toggle')
  @UseGuards(WhiteLabelAccessGuard)
  async toggleWhiteLabel(
    @Request() req,
    @Body() body: { enabled: boolean },
  ): Promise<WhiteLabelResponseDto> {
    const userId = req.user.userId || req.user.sub;
    const whiteLabel = await this.whiteLabelService.toggleWhiteLabel(
      userId,
      body.enabled,
    );

    return this.whiteLabelService.toResponseDto(whiteLabel);
  }

  /**
   * GET /white-label/css
   * Récupère le CSS personnalisé
   */
  @Get('css')
  async getCustomCSS(@Request() req): Promise<{ css: string }> {
    const userId = req.user.userId || req.user.sub;
    const whiteLabel = await this.whiteLabelService.getWhiteLabelByUserId(userId);

    if (!whiteLabel || !whiteLabel.enabled) {
      return { css: '' };
    }

    const css = this.whiteLabelService.generateCustomCSS(whiteLabel);
    return { css };
  }

  /**
   * DELETE /white-label
   * Supprime la configuration White Label
   */
  @Delete()
  @UseGuards(WhiteLabelAccessGuard)
  @HttpCode(HttpStatus.NO_CONTENT)
  async deleteWhiteLabel(@Request() req): Promise<void> {
    const userId = req.user.userId || req.user.sub;
    await this.whiteLabelService.deleteWhiteLabel(userId);
  }

  /**
   * GET /white-label/by-domain/:domain
   * Récupère la configuration White Label par domaine personnalisé
   * (Public - pour résolution de domaine)
   */
  @Get('by-domain/:domain')
  async getWhiteLabelByDomain(
    @Request() req,
  ): Promise<WhiteLabelResponseDto | null> {
    const domain = req.params.domain;
    const whiteLabel = await this.whiteLabelService.getWhiteLabelByDomain(domain);

    if (!whiteLabel) {
      return null;
    }

    return this.whiteLabelService.toResponseDto(whiteLabel);
  }
}
```

---

## 📦 6. Module White Label

```typescript
// src/white-label/white-label.module.ts
import { Module } from '@nestjs/common';
import { MongooseModule } from '@nestjs/mongoose';
import { WhiteLabelController } from './white-label.controller';
import { WhiteLabelService } from './white-label.service';
import { WhiteLabel, WhiteLabelSchema } from './white-label.schema';
import { SubscriptionModule } from '../subscription/subscription.module';

@Module({
  imports: [
    MongooseModule.forFeature([
      { name: WhiteLabel.name, schema: WhiteLabelSchema },
    ]),
    SubscriptionModule,
  ],
  controllers: [WhiteLabelController],
  providers: [WhiteLabelService],
  exports: [WhiteLabelService],
})
export class WhiteLabelModule {}
```

---

## 🔄 7. Modification du Subscription Service

Ajoutez la vérification de White Label dans le service de subscription :

```typescript
// src/subscription/subscription.service.ts (ajout)

/**
 * Récupère les features selon le type de subscription
 */
getSubscriptionFeatures(type: SubscriptionType): SubscriptionFeaturesDto {
  switch (type) {
    // ... autres cases
    
    case SubscriptionType.PREMIUM_PLATINUM:
      return {
        maxActivitiesPerMonth: -1,
        unlimitedActivities: true,
        prioritySupport: true,
        advancedAnalytics: true,
        customBranding: true,
        apiAccess: true, // White Label Solution (nom technique pour compatibilité)
        featuredListing: true,
      };
    // ...
  }
}
```

---

## 🌐 8. Middleware pour Appliquer White Label

```typescript
// src/white-label/white-label.middleware.ts
import { Injectable, NestMiddleware } from '@nestjs/common';
import { Request, Response, NextFunction } from 'express';
import { WhiteLabelService } from './white-label.service';

@Injectable()
export class WhiteLabelMiddleware implements NestMiddleware {
  constructor(private whiteLabelService: WhiteLabelService) {}

  async use(req: Request, res: Response, next: NextFunction) {
    // Vérifier si la requête vient d'un domaine personnalisé
    const host = req.headers.host;
    
    if (host && !host.includes('nexo-sports.com')) {
      // C'est un domaine personnalisé
      const whiteLabel = await this.whiteLabelService.getWhiteLabelByDomain(host);
      
      if (whiteLabel && whiteLabel.enabled) {
        // Ajouter les infos White Label à la requête
        req['whiteLabel'] = whiteLabel;
      }
    }

    next();
  }
}
```

---

## 📧 9. Service d'Email Personnalisé

```typescript
// src/white-label/white-label-email.service.ts
import { Injectable } from '@nestjs/common';
import { WhiteLabelService } from './white-label.service';

@Injectable()
export class WhiteLabelEmailService {
  constructor(private whiteLabelService: WhiteLabelService) {}

  /**
   * Applique la personnalisation White Label aux emails
   */
  async applyWhiteLabelToEmail(
    userId: string,
    emailTemplate: string,
  ): Promise<string> {
    const whiteLabel = await this.whiteLabelService.getWhiteLabelByUserId(userId);

    if (!whiteLabel || !whiteLabel.enabled) {
      return emailTemplate; // Retourner le template par défaut
    }

    // Remplacer les éléments de branding
    let customizedEmail = emailTemplate;

    // Remplacer le logo
    if (whiteLabel.logoUrl) {
      customizedEmail = customizedEmail.replace(
        /<img[^>]*logo[^>]*>/gi,
        `<img src="${whiteLabel.logoUrl}" alt="${whiteLabel.companyName || 'Logo'}" />`,
      );
    }

    // Remplacer les couleurs
    customizedEmail = customizedEmail.replace(
      /--primary-color:[^;]+/g,
      `--primary-color: ${whiteLabel.primaryColor}`,
    );
    customizedEmail = customizedEmail.replace(
      /--secondary-color:[^;]+/g,
      `--secondary-color: ${whiteLabel.secondaryColor}`,
    );

    // Masquer "Propulsé par Nexo Sports" si demandé
    if (whiteLabel.hideNexoBranding) {
      customizedEmail = customizedEmail.replace(
        /Propulsé par Nexo Sports/gi,
        whiteLabel.footerText || '',
      );
    }

    return customizedEmail;
  }

  /**
   * Récupère les paramètres d'envoi personnalisés
   */
  async getEmailSettings(userId: string): Promise<{
    fromName: string;
    fromAddress: string;
  }> {
    const whiteLabel = await this.whiteLabelService.getWhiteLabelByUserId(userId);

    if (!whiteLabel || !whiteLabel.enabled) {
      return {
        fromName: 'Nexo Sports',
        fromAddress: 'noreply@nexo-sports.com',
      };
    }

    return {
      fromName: whiteLabel.emailFromName || whiteLabel.companyName || 'Nexo Sports',
      fromAddress: whiteLabel.emailFromAddress || 'noreply@nexo-sports.com',
    };
  }
}
```

---

## 🔗 10. Intégration dans App Module

```typescript
// src/app.module.ts (ajout)

import { WhiteLabelModule } from './white-label/white-label.module';

@Module({
  imports: [
    // ... autres modules
    SubscriptionModule,
    WhiteLabelModule, // ✅ Ajouter ici
  ],
  // ...
})
export class AppModule {}
```

---

## 🚀 11. Endpoints API

### Liste des Endpoints

| Méthode | Endpoint | Description | Auth |
|---------|----------|-------------|------|
| `GET` | `/white-label` | Récupère ma config White Label | JWT |
| `POST` | `/white-label` | Crée/met à jour la config | JWT + Premium Platinum |
| `PUT` | `/white-label` | Met à jour la config | JWT + Premium Platinum |
| `PUT` | `/white-label/toggle` | Active/désactive | JWT + Premium Platinum |
| `GET` | `/white-label/css` | Récupère le CSS personnalisé | JWT |
| `DELETE` | `/white-label` | Supprime la config | JWT + Premium Platinum |
| `GET` | `/white-label/by-domain/:domain` | Config par domaine | Public |

---

## 📝 12. Exemples de Requêtes

### Créer/Mettre à jour White Label

```bash
POST /white-label
Authorization: Bearer {JWT_TOKEN}
Content-Type: application/json

{
  "logoUrl": "https://example.com/logo.png",
  "primaryColor": "#1A1A2E",
  "secondaryColor": "#FFFFFF",
  "accentColor": "#FFD700",
  "fontFamily": "Roboto",
  "companyName": "Coach Martin",
  "companyEmail": "contact@coachmartin.com",
  "customDomain": "activites.coachmartin.com",
  "hideNexoBranding": true,
  "footerText": "© 2025 Coach Martin. Tous droits réservés.",
  "emailFromName": "Coach Martin",
  "emailFromAddress": "noreply@coachmartin.com"
}
```

**Réponse (201 Created) :**
```json
{
  "id": "507f1f77bcf86cd799439011",
  "userId": "692e1ced0e9e31e2f3b54d92",
  "enabled": true,
  "logoUrl": "https://example.com/logo.png",
  "primaryColor": "#1A1A2E",
  "secondaryColor": "#FFFFFF",
  "accentColor": "#FFD700",
  "fontFamily": "Roboto",
  "companyName": "Coach Martin",
  "companyEmail": "contact@coachmartin.com",
  "customDomain": "activites.coachmartin.com",
  "hideNexoBranding": true,
  "footerText": "© 2025 Coach Martin. Tous droits réservés.",
  "emailFromName": "Coach Martin",
  "emailFromAddress": "noreply@coachmartin.com",
  "activatedAt": "2025-12-02T10:00:00.000Z",
  "createdAt": "2025-12-02T10:00:00.000Z",
  "updatedAt": "2025-12-02T10:00:00.000Z"
}
```

---

### Récupérer ma Configuration

```bash
GET /white-label
Authorization: Bearer {JWT_TOKEN}
```

**Réponse (200 OK) :**
```json
{
  "id": "507f1f77bcf86cd799439011",
  "userId": "692e1ced0e9e31e2f3b54d92",
  "enabled": true,
  "logoUrl": "https://example.com/logo.png",
  "primaryColor": "#1A1A2E",
  "secondaryColor": "#FFFFFF",
  "accentColor": "#FFD700",
  "fontFamily": "Roboto",
  "companyName": "Coach Martin",
  "hideNexoBranding": true,
  // ...
}
```

---

### Activer/Désactiver

```bash
PUT /white-label/toggle
Authorization: Bearer {JWT_TOKEN}
Content-Type: application/json

{
  "enabled": true
}
```

---

### Récupérer le CSS Personnalisé

```bash
GET /white-label/css
Authorization: Bearer {JWT_TOKEN}
```

**Réponse (200 OK) :**
```json
{
  "css": ":root {\n  --primary-color: #1A1A2E;\n  --secondary-color: #FFFFFF;\n  --accent-color: #FFD700;\n  --font-family: Roboto, sans-serif;\n}\n..."
}
```

---

## 🔐 13. Sécurité et Validation

### Validations Ajoutées

```typescript
// Validation personnalisée pour les couleurs hexadécimales
@IsHexColor()
primaryColor?: string;

// Validation pour les URLs de logo
@IsUrl({ protocols: ['http', 'https'] })
logoUrl?: string;

// Validation pour les domaines personnalisés
@Matches(/^[a-zA-Z0-9]([a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?(\.[a-zA-Z0-9]([a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?)*$/)
customDomain?: string;
```

### Vérifications de Sécurité

1. **Premium Platinum requis** : Vérifié par `WhiteLabelAccessGuard`
2. **Domaine unique** : Un domaine ne peut être utilisé que par un utilisateur
3. **Validation des couleurs** : Format hexadécimal valide
4. **Validation des URLs** : URLs sécurisées (https)

---

## 🗄️ 14. Migration de Base de Données

```typescript
// scripts/migrations/add-white-label-collection.ts

import { connect, model, Schema } from 'mongoose';

async function addWhiteLabelCollection() {
  await connect(process.env.MONGODB_URI);

  const whiteLabelSchema = new Schema({
    userId: { type: Schema.Types.ObjectId, required: true, unique: true },
    enabled: { type: Boolean, default: false },
    logoUrl: String,
    primaryColor: { type: String, default: '#000000' },
    secondaryColor: { type: String, default: '#FFFFFF' },
    accentColor: { type: String, default: '#808080' },
    fontFamily: { type: String, default: 'Inter' },
    companyName: String,
    companyEmail: String,
    customDomain: { type: String, unique: true, sparse: true },
    hideNexoBranding: { type: Boolean, default: false },
    footerText: String,
    emailFromName: String,
    emailFromAddress: String,
    activatedAt: Date,
    expiresAt: Date,
  }, { timestamps: true });

  // Créer l'index
  whiteLabelSchema.index({ userId: 1, enabled: 1 });
  whiteLabelSchema.index({ customDomain: 1 });

  const WhiteLabel = model('WhiteLabel', whiteLabelSchema);
  console.log('✅ White Label collection created');
}
```

---

## 📊 15. Intégration avec le Service Subscription

Mettre à jour le service subscription pour vérifier White Label :

```typescript
// src/subscription/subscription.service.ts (ajout)

async getSubscriptionResponse(userId: string): Promise<SubscriptionResponseDto> {
  const subscription = await this.getUserSubscription(userId);
  
  if (!subscription) {
    throw new NotFoundException('Aucune subscription active');
  }

  const limit = this.getActivityLimit(subscription.type);
  const remaining = limit === -1 ? -1 : Math.max(0, limit - subscription.activitiesUsedThisMonth);

  // Vérifier si l'utilisateur a White Label configuré
  const whiteLabel = await this.whiteLabelService?.getWhiteLabelByUserId(userId);
  const hasWhiteLabel = whiteLabel?.enabled || false;

  return {
    id: subscription._id.toString(),
    userId: subscription.userId.toString(),
    type: subscription.type,
    status: subscription.status,
    startDate: subscription.startDate,
    endDate: subscription.endDate,
    nextBillingDate: subscription.nextBillingDate,
    activitiesUsedThisMonth: subscription.activitiesUsedThisMonth,
    activitiesLimit: limit,
    activitiesRemaining: remaining,
    freeActivitiesRemaining: subscription.freeActivitiesRemaining,
    isCoachVerified: subscription.isCoachVerified,
    monthlyPrice: subscription.monthlyPrice,
    currency: subscription.currency,
    features: {
      ...this.getSubscriptionFeatures(subscription.type),
      whiteLabelEnabled: hasWhiteLabel, // ✅ Ajouter ce champ
    },
  };
}
```

---

## 🔄 16. Webhook Stripe - Désactivation automatique

Si un utilisateur downgrade depuis Platinum, désactiver White Label :

```typescript
// src/stripe/stripe.webhook.controller.ts (ajout)

@Post('webhook')
async handleStripeWebhook(@Body() event: Stripe.Event) {
  if (event.type === 'customer.subscription.updated') {
    const subscription = event.data.object as Stripe.Subscription;
    const userId = subscription.metadata?.userId;

    if (userId) {
      const dbSubscription = await this.subscriptionService.getUserSubscription(userId);
      
      // Si l'utilisateur n'a plus Platinum, désactiver White Label
      if (dbSubscription?.type !== SubscriptionType.PREMIUM_PLATINUM) {
        await this.whiteLabelService.toggleWhiteLabel(userId, false);
        this.logger.log(`White Label disabled for user ${userId} (downgrade detected)`);
      }
    }
  }
}
```

---

## 📦 17. Installation des Dépendances

Aucune dépendance supplémentaire nécessaire, utilise les modules NestJS existants :

```bash
# Dépendances déjà installées
npm install @nestjs/mongoose mongoose
npm install class-validator class-transformer
```

---

## ✅ 18. Tests des Endpoints

### Test 1 : Créer White Label

```bash
# Prérequis : Utilisateur Premium Platinum
curl -X POST https://apinest-production.up.railway.app/white-label \
  -H "Authorization: Bearer {JWT_TOKEN}" \
  -H "Content-Type: application/json" \
  -d '{
    "logoUrl": "https://example.com/logo.png",
    "primaryColor": "#1A1A2E",
    "companyName": "Mon Coaching",
    "hideNexoBranding": true
  }'
```

### Test 2 : Récupérer la Configuration

```bash
curl -X GET https://apinest-production.up.railway.app/white-label \
  -H "Authorization: Bearer {JWT_TOKEN}"
```

### Test 3 : Récupérer le CSS

```bash
curl -X GET https://apinest-production.up.railway.app/white-label/css \
  -H "Authorization: Bearer {JWT_TOKEN}"
```

---

## 🎨 19. Exemples d'Utilisation Frontend

### Récupérer et Appliquer White Label

```typescript
// Dans le frontend Android
// 1. Récupérer la configuration
val response = whiteLabelApiService.getMyWhiteLabel()

// 2. Appliquer les couleurs
val primaryColor = Color(response.body()?.primaryColor ?: "#000000")
val secondaryColor = Color(response.body()?.secondaryColor ?: "#FFFFFF")

// 3. Afficher le logo personnalisé
val logoUrl = response.body()?.logoUrl
```

---

## 📚 20. Documentation Complémentaire

### Schéma de Base de Données

```typescript
{
  "_id": ObjectId("..."),
  "userId": ObjectId("..."),
  "enabled": true,
  "logoUrl": "https://example.com/logo.png",
  "primaryColor": "#1A1A2E",
  "secondaryColor": "#FFFFFF",
  "accentColor": "#FFD700",
  "fontFamily": "Roboto",
  "companyName": "Coach Martin",
  "companyEmail": "contact@coachmartin.com",
  "customDomain": "activites.coachmartin.com",
  "hideNexoBranding": true,
  "footerText": "© 2025 Coach Martin",
  "emailFromName": "Coach Martin",
  "emailFromAddress": "noreply@coachmartin.com",
  "activatedAt": ISODate("2025-12-02T10:00:00.000Z"),
  "createdAt": ISODate("2025-12-02T10:00:00.000Z"),
  "updatedAt": ISODate("2025-12-02T10:00:00.000Z")
}
```

---

## 🚀 Étapes de Déploiement

1. **Créer les fichiers** mentionnés ci-dessus
2. **Ajouter WhiteLabelModule** dans `app.module.ts`
3. **Exécuter la migration** pour créer la collection MongoDB
4. **Tester les endpoints** avec Postman/curl
5. **Intégrer dans le frontend** pour récupérer et appliquer la config

---

## ✅ Checklist d'Implémentation

- [ ] Créer le schéma MongoDB (`white-label.schema.ts`)
- [ ] Créer les DTOs (create, update, response)
- [ ] Créer le service White Label
- [ ] Créer le guard d'accès
- [ ] Créer le controller avec tous les endpoints
- [ ] Créer le module White Label
- [ ] Ajouter WhiteLabelModule dans AppModule
- [ ] Créer la migration MongoDB
- [ ] Tester tous les endpoints
- [ ] Intégrer avec SubscriptionService
- [ ] Ajouter le webhook Stripe pour désactivation auto

---

## 📤 21. Upload de Logo

### Endpoint pour Upload de Logo

```typescript
// src/white-label/white-label.controller.ts (ajout)

import { FileInterceptor } from '@nestjs/platform-express';
import { UseInterceptors, UploadedFile } from '@nestjs/common';
import { FileUploadService } from '../file-upload/file-upload.service'; // Utiliser votre service existant

/**
 * POST /white-label/logo
 * Upload le logo personnalisé
 */
@Post('logo')
@UseGuards(WhiteLabelAccessGuard)
@UseInterceptors(FileInterceptor('logo'))
async uploadLogo(
  @Request() req,
  @UploadedFile() file: Express.Multer.File,
): Promise<WhiteLabelResponseDto> {
  const userId = req.user.userId || req.user.sub;
  
  // Utiliser votre service d'upload existant (FileUploadService, Cloudinary, etc.)
  const logoUrl = await this.fileUploadService.uploadImage(file, `white-label/${userId}`);
  
  // Mettre à jour la configuration White Label avec l'URL du logo
  const whiteLabel = await this.whiteLabelService.getWhiteLabelByUserId(userId);
  
  if (!whiteLabel) {
    throw new NotFoundException('White Label configuration not found');
  }

  whiteLabel.logoUrl = logoUrl;
  const updated = await whiteLabel.save();

  return this.whiteLabelService.toResponseDto(updated);
}
```

### Service d'Upload

```typescript
// src/file-upload/file-upload.service.ts (exemple)
import { Injectable } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
// Utiliser votre service d'upload préféré : Cloudinary, AWS S3, ImgBB, etc.

@Injectable()
export class FileUploadService {
  constructor(private configService: ConfigService) {}

  async uploadImage(file: Express.Multer.File, folder: string): Promise<string> {
    // Exemple avec Cloudinary
    // const cloudinary = require('cloudinary').v2;
    // const result = await cloudinary.uploader.upload(file.path, { folder });
    // return result.secure_url;

    // Exemple avec ImgBB (déjà utilisé dans votre projet)
    // Upload vers ImgBB et retourner l'URL

    // Pour l'instant, retourner une URL exemple
    return `https://example.com/uploads/${folder}/${file.filename}`;
  }
}
```

---

## 🔗 22. Intégration avec les Activités

### Appliquer White Label aux Réponses d'Activités

```typescript
// src/activities/activities.service.ts (modification)

import { WhiteLabelService } from '../white-label/white-label.service';

@Injectable()
export class ActivitiesService {
  constructor(
    // ... autres dépendances
    private whiteLabelService: WhiteLabelService,
  ) {}

  async getActivityById(activityId: string, userId?: string): Promise<ActivityDto> {
    const activity = await this.activityModel.findById(activityId).exec();

    if (!activity) {
      throw new NotFoundException('Activity not found');
    }

    // Si userId fourni et activité créée par cet utilisateur, appliquer White Label
    if (userId && activity.creator.toString() === userId) {
      const whiteLabel = await this.whiteLabelService.getWhiteLabelByUserId(userId);

      if (whiteLabel && whiteLabel.enabled) {
        // Ajouter les infos White Label à la réponse
        return {
          ...activity.toObject(),
          whiteLabel: {
            logoUrl: whiteLabel.logoUrl,
            companyName: whiteLabel.companyName,
            primaryColor: whiteLabel.primaryColor,
            hideNexoBranding: whiteLabel.hideNexoBranding,
          },
        };
      }
    }

    return activity.toObject();
  }
}
```

---

## 🌐 23. Gestion des Domaines Personnalisés

### Validation de Domaine

```typescript
// src/white-label/white-label.service.ts (ajout)

private validateCustomDomain(domain: string): boolean {
  // Format valide : sous-domaine.example.com
  const domainRegex = /^[a-zA-Z0-9]([a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?(\.[a-zA-Z0-9]([a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?)*$/;
  
  if (!domainRegex.test(domain)) {
    return false;
  }

  // Vérifier que ce n'est pas un domaine réservé
  const reservedDomains = [
    'www',
    'api',
    'admin',
    'mail',
    'ftp',
    'localhost',
    'nexo-sports.com',
  ];

  const parts = domain.split('.');
  const subdomain = parts[0];

  if (reservedDomains.includes(subdomain.toLowerCase())) {
    return false;
  }

  return true;
}

// Modifier createOrUpdateWhiteLabel pour valider
async createOrUpdateWhiteLabel(...) {
  // ...
  
  if (createDto.customDomain) {
    if (!this.validateCustomDomain(createDto.customDomain)) {
      throw new BadRequestException('Invalid custom domain format');
    }
    
    // Vérifier si le domaine est déjà utilisé
    // ...
  }
  
  // ...
}
```

### Configuration Nginx pour Domaines Personnalisés

```nginx
# Exemple de configuration Nginx pour gérer les domaines personnalisés

server {
    listen 80;
    server_name *.nexo-sports.com;

    # Récupérer le domaine depuis la requête
    set $white_label_domain $host;

    location / {
        proxy_pass http://localhost:3000;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-White-Label-Domain $white_label_domain;
    }
}
```

---

## 🔐 24. Sécurité Avancée

### Validation des Couleurs

```typescript
// src/white-label/white-label.service.ts (ajout)

private validateColor(color: string): boolean {
  // Format hexadécimal : #RRGGBB ou #RRGGBBAA
  const hexColorRegex = /^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{8})$/;
  return hexColorRegex.test(color);
}

// Modifier createOrUpdateWhiteLabel
if (createDto.primaryColor && !this.validateColor(createDto.primaryColor)) {
  throw new BadRequestException('Invalid primary color format. Use hex format (#RRGGBB)');
}
```

### Validation des URLs de Logo

```typescript
private validateLogoUrl(url: string): boolean {
  try {
    const urlObj = new URL(url);
    // Vérifier que c'est HTTPS
    if (urlObj.protocol !== 'https:') {
      return false;
    }
    // Vérifier les extensions d'image
    const validExtensions = ['.png', '.jpg', '.jpeg', '.svg', '.webp'];
    const pathname = urlObj.pathname.toLowerCase();
    return validExtensions.some(ext => pathname.endsWith(ext));
  } catch {
    return false;
  }
}
```

---

## 📊 25. Endpoint de Prévisualisation

```typescript
// src/white-label/white-label.controller.ts (ajout)

/**
 * GET /white-label/preview
 * Récupère un aperçu de la configuration White Label (pour prévisualisation)
 */
@Get('preview')
@UseGuards(JwtAuthGuard)
async getPreview(@Request() req): Promise<{
  whiteLabel: WhiteLabelResponseDto | null;
  previewCSS: string;
  previewHTML: string;
}> {
  const userId = req.user.userId || req.user.sub;
  const whiteLabel = await this.whiteLabelService.getWhiteLabelByUserId(userId);

  if (!whiteLabel || !whiteLabel.enabled) {
    return {
      whiteLabel: null,
      previewCSS: '',
      previewHTML: '',
    };
  }

  const css = this.whiteLabelService.generateCustomCSS(whiteLabel);
  
  // Générer un HTML de prévisualisation
  const previewHTML = this.generatePreviewHTML(whiteLabel);

  return {
    whiteLabel: this.whiteLabelService.toResponseDto(whiteLabel),
    previewCSS: css,
    previewHTML: previewHTML,
  };
}

private generatePreviewHTML(whiteLabel: WhiteLabelDocument): string {
  return `
    <!DOCTYPE html>
    <html>
    <head>
      <style>
        body {
          font-family: ${whiteLabel.fontFamily}, sans-serif;
          background: ${whiteLabel.secondaryColor};
          color: ${whiteLabel.primaryColor};
        }
        .header {
          background: ${whiteLabel.primaryColor};
          color: ${whiteLabel.secondaryColor};
          padding: 20px;
        }
        .logo {
          max-width: 200px;
          height: auto;
        }
      </style>
    </head>
    <body>
      <div class="header">
        ${whiteLabel.logoUrl ? `<img src="${whiteLabel.logoUrl}" class="logo" alt="${whiteLabel.companyName}" />` : ''}
        <h1>${whiteLabel.companyName || 'Votre Marque'}</h1>
      </div>
      <!-- Contenu de prévisualisation -->
    </body>
    </html>
  `;
}
```

---

## 🧪 26. Tests

### Tests Unitaires

```typescript
// src/white-label/white-label.service.spec.ts

import { Test, TestingModule } from '@nestjs/testing';
import { WhiteLabelService } from './white-label.service';
import { getModelToken } from '@nestjs/mongoose';

describe('WhiteLabelService', () => {
  let service: WhiteLabelService;

  beforeEach(async () => {
    const module: TestingModule = await Test.createTestingModule({
      providers: [
        WhiteLabelService,
        {
          provide: getModelToken(WhiteLabel.name),
          useValue: mockWhiteLabelModel,
        },
        {
          provide: SubscriptionService,
          useValue: mockSubscriptionService,
        },
      ],
    }).compile();

    service = module.get<WhiteLabelService>(WhiteLabelService);
  });

  it('should be defined', () => {
    expect(service).toBeDefined();
  });

  it('should check white label access for Premium Platinum user', async () => {
    // Test implementation
  });

  it('should create white label configuration', async () => {
    // Test implementation
  });

  it('should validate custom domain', async () => {
    // Test implementation
  });
});
```

---

## 🔄 27. Intégration avec Subscription Service

### Vérification Automatique lors du Downgrade

```typescript
// src/subscription/subscription.service.ts (ajout)

async cancelSubscription(userId: string): Promise<void> {
  const subscription = await this.getUserSubscription(userId);
  
  if (!subscription) {
    throw new NotFoundException('Aucune subscription active');
  }

  // Désactiver White Label si l'utilisateur annule ou downgrade
  const whiteLabelService = this.moduleRef.get(WhiteLabelService, { strict: false });
  if (whiteLabelService) {
    await whiteLabelService.toggleWhiteLabel(userId, false);
    this.logger.log(`White Label disabled for user ${userId} (subscription cancelled)`);
  }

  // ... reste du code
}
```

---

## 📋 28. Variables d'Environnement

```env
# .env

# White Label Configuration
WHITE_LABEL_ENABLED=true
WHITE_LABEL_MAX_LOGO_SIZE_MB=5
WHITE_LABEL_ALLOWED_LOGO_TYPES=png,jpg,jpeg,svg,webp
WHITE_LABEL_CUSTOM_DOMAIN_ENABLED=true

# Upload Configuration (utiliser votre service existant)
CLOUDINARY_CLOUD_NAME=your_cloud_name
CLOUDINARY_API_KEY=your_api_key
CLOUDINARY_API_SECRET=your_api_secret
# OU
IMGBB_API_KEY=your_imgbb_key
```

---

## 🎯 29. Exemples d'Utilisation Complète

### Scénario 1 : Coach qui Configure White Label

```typescript
// 1. L'utilisateur a Premium Platinum
// 2. Il appelle POST /white-label

const response = await fetch('/white-label', {
  method: 'POST',
  headers: {
    'Authorization': 'Bearer {JWT_TOKEN}',
    'Content-Type': 'application/json',
  },
  body: JSON.stringify({
    logoUrl: 'https://example.com/logo.png',
    primaryColor: '#1A1A2E',
    secondaryColor: '#FFFFFF',
    companyName: 'Coach Martin',
    hideNexoBranding: true,
  }),
});

// 3. White Label est maintenant activé
// 4. Toutes ses activités afficheront sa marque
```

### Scénario 2 : Upload de Logo

```bash
# 1. Upload du logo
curl -X POST https://apinest-production.up.railway.app/white-label/logo \
  -H "Authorization: Bearer {JWT_TOKEN}" \
  -F "logo=@/path/to/logo.png"

# 2. Le logo est uploadé et l'URL est retournée
# 3. L'utilisateur peut maintenant utiliser cette URL dans sa config
```

---

## ✅ Checklist Complète d'Implémentation

### Backend

- [ ] Créer le schéma MongoDB `WhiteLabel`
- [ ] Créer les DTOs (Create, Update, Response)
- [ ] Créer le service `WhiteLabelService`
- [ ] Créer le guard `WhiteLabelAccessGuard`
- [ ] Créer le controller avec tous les endpoints
- [ ] Créer le module `WhiteLabelModule`
- [ ] Ajouter `WhiteLabelModule` dans `AppModule`
- [ ] Créer la migration MongoDB
- [ ] Intégrer avec `SubscriptionService`
- [ ] Ajouter le webhook Stripe pour désactivation auto
- [ ] Ajouter l'endpoint d'upload de logo
- [ ] Ajouter la validation des domaines
- [ ] Ajouter la validation des couleurs
- [ ] Ajouter l'endpoint de prévisualisation
- [ ] Tester tous les endpoints

---

## 🚀 Étapes de Déploiement

1. **Créer tous les fichiers** mentionnés ci-dessus
2. **Installer les dépendances** (déjà installées normalement)
3. **Configurer les variables d'environnement**
4. **Exécuter la migration** pour créer la collection
5. **Tester les endpoints** avec Postman
6. **Intégrer dans le frontend**

---

## 📚 Ressources Complémentaires

- **Guide Frontend** : Voir `EXPLICATION_WHITE_LABEL_SOLUTION.md`
- **Comparaison des Packs** : Voir `COMPARAISON_PACKS_PREMIUM.md`
- **Guide Subscription** : Voir `BACKEND_COACH_PERMISSIONS_PREMIUM_GUIDE.md`

---

**Le backend est maintenant prêt pour White Label Solution ! 🎨**

Tous les fichiers, endpoints, services, et intégrations sont documentés en détail.

