# 📘 Guide Backend NestJS - Création de Session avec Prix

## 🎯 Vue d'Ensemble

Ce guide explique comment modifier le backend NestJS pour accepter et enregistrer le champ `price` lors de la création d'une activité/session. Ce champ permet aux coaches vérifiés de créer des sessions payantes.

---

## 📋 Prérequis

- NestJS installé et configuré
- MongoDB avec Mongoose
- Module d'authentification JWT configuré
- Endpoint `POST /activities` existant

---

## 🏗️ Structure des Fichiers

```
src/
├── activities/
│   ├── dto/
│   │   ├── create-activity.dto.ts          # DTO pour créer une activité
│   │   └── activity-response.dto.ts        # DTO pour la réponse
│   ├── schemas/
│   │   └── activity.schema.ts             # Schéma Mongoose
│   ├── activities.controller.ts            # Contrôleur
│   ├── activities.service.ts               # Service
│   └── activities.module.ts               # Module
```

---

## 1️⃣ Modifier le Schéma Mongoose

### `src/activities/schemas/activity.schema.ts`

Ajoutez le champ `price` au schéma Activity :

```typescript
import { Prop, Schema, SchemaFactory } from '@nestjs/mongoose';
import { Document } from 'mongoose';

export type ActivityDocument = Activity & Document;

@Schema({ timestamps: true })
export class Activity {
  @Prop({ required: true })
  sportType: string;

  @Prop({ required: true, minlength: 3 })
  title: string;

  @Prop({ required: false })
  description?: string;

  @Prop({ required: true })
  location: string;

  @Prop({ required: false, type: Number })
  latitude?: number;

  @Prop({ required: false, type: Number })
  longitude?: number;

  @Prop({ required: true })
  date: Date;

  @Prop({ required: true })
  time: Date;

  @Prop({ required: true, min: 1, max: 100 })
  participants: number;

  @Prop({ required: true, enum: ['Beginner', 'Intermediate', 'Advanced'] })
  level: string;

  @Prop({ required: true, enum: ['public', 'friends'], default: 'public' })
  visibility: string;

  // ✅ NOUVEAU : Champ price pour les sessions payantes
  @Prop({ required: false, type: Number, min: 0 })
  price?: number;

  @Prop({ required: true, type: 'ObjectId', ref: 'User' })
  creator: string;

  @Prop({ type: [{ type: 'ObjectId', ref: 'User' }], default: [] })
  participantsList: string[];

  @Prop({ default: false })
  isCompleted: boolean;

  @Prop({ default: Date.now })
  createdAt: Date;

  @Prop({ default: Date.now })
  updatedAt: Date;
}

export const ActivitySchema = SchemaFactory.createForClass(Activity);
```

**Points importants :**
- `price` est optionnel (`required: false`)
- Type `Number` avec validation `min: 0` pour éviter les prix négatifs
- Seuls les coaches vérifiés peuvent créer des sessions avec un prix

---

## 2️⃣ Modifier le DTO de Création

### `src/activities/dto/create-activity.dto.ts`

Ajoutez le champ `price` au DTO :

```typescript
import { IsString, IsNotEmpty, IsOptional, IsInt, Min, Max, IsEnum, IsNumber, Min as MinNumber } from 'class-validator';

export class CreateActivityDto {
  @IsString()
  @IsNotEmpty()
  sportType: string;

  @IsString()
  @IsNotEmpty()
  @MinLength(3)
  title: string;

  @IsString()
  @IsOptional()
  description?: string;

  @IsString()
  @IsNotEmpty()
  location: string;

  @IsNumber()
  @IsOptional()
  latitude?: number;

  @IsNumber()
  @IsOptional()
  longitude?: number;

  @IsString()
  @IsNotEmpty()
  date: string; // Format: "YYYY-MM-DD"

  @IsString()
  @IsNotEmpty()
  time: string; // Format ISO 8601: "2025-11-15T14:30:00Z"

  @IsInt()
  @Min(1)
  @Max(100)
  participants: number;

  @IsEnum(['Beginner', 'Intermediate', 'Advanced'])
  level: string;

  @IsEnum(['public', 'friends'])
  visibility: string;

  // ✅ NOUVEAU : Champ price optionnel
  @IsNumber()
  @IsOptional()
  @MinNumber(0, { message: 'Price must be greater than or equal to 0' })
  price?: number;
}
```

**Points importants :**
- `@IsOptional()` : Le champ est optionnel
- `@IsNumber()` : Validation que c'est un nombre
- `@MinNumber(0)` : Le prix ne peut pas être négatif

---

## 3️⃣ Modifier le Service

### `src/activities/activities.service.ts`

Modifiez la méthode `createActivity` pour accepter et enregistrer le prix :

```typescript
import { Injectable, BadRequestException, UnauthorizedException } from '@nestjs/common';
import { InjectModel } from '@nestjs/mongoose';
import { Model } from 'mongoose';
import { Activity, ActivityDocument } from './schemas/activity.schema';
import { CreateActivityDto } from './dto/create-activity.dto';
import { User } from '../users/schemas/user.schema';

@Injectable()
export class ActivitiesService {
  constructor(
    @InjectModel(Activity.name) private activityModel: Model<ActivityDocument>,
    @InjectModel(User.name) private userModel: Model<User>,
  ) {}

  async createActivity(createActivityDto: CreateActivityDto, userId: string): Promise<Activity> {
    // Vérifier que l'utilisateur existe
    const user = await this.userModel.findById(userId);
    if (!user) {
      throw new UnauthorizedException('User not found');
    }

    // ✅ NOUVEAU : Vérifier que si un prix est fourni, l'utilisateur doit être un coach vérifié
    if (createActivityDto.price !== undefined && createActivityDto.price !== null) {
      if (!user.isCoachVerified) {
        throw new BadRequestException('Only verified coaches can create paid sessions');
      }
      if (createActivityDto.price < 0) {
        throw new BadRequestException('Price must be greater than or equal to 0');
      }
    }

    // Parser la date et l'heure
    const date = new Date(createActivityDto.date);
    const time = new Date(createActivityDto.time);

    // Créer l'activité
    const activity = new this.activityModel({
      sportType: createActivityDto.sportType,
      title: createActivityDto.title,
      description: createActivityDto.description,
      location: createActivityDto.location,
      latitude: createActivityDto.latitude,
      longitude: createActivityDto.longitude,
      date: date,
      time: time,
      participants: createActivityDto.participants,
      level: createActivityDto.level,
      visibility: createActivityDto.visibility,
      price: createActivityDto.price, // ✅ NOUVEAU : Enregistrer le prix
      creator: userId,
      participantsList: [userId], // Le créateur est automatiquement ajouté
    });

    return await activity.save();
  }

  // ... autres méthodes
}
```

**Points importants :**
- Vérification que si un prix est fourni, l'utilisateur est un coach vérifié
- Validation que le prix est >= 0
- Le prix est enregistré dans MongoDB même s'il est `null` ou `undefined`

---

## 4️⃣ Modifier le Contrôleur

### `src/activities/activities.controller.ts`

Le contrôleur n'a généralement pas besoin de modifications si le DTO est correctement configuré :

```typescript
import { Controller, Post, Body, UseGuards, Request } from '@nestjs/common';
import { JwtAuthGuard } from '../auth/guards/jwt-auth.guard';
import { ActivitiesService } from './activities.service';
import { CreateActivityDto } from './dto/create-activity.dto';

@Controller('activities')
@UseGuards(JwtAuthGuard)
export class ActivitiesController {
  constructor(private readonly activitiesService: ActivitiesService) {}

  @Post()
  async createActivity(
    @Body() createActivityDto: CreateActivityDto,
    @Request() req,
  ) {
    // Le DTO valide automatiquement le champ price s'il est présent
    const activity = await this.activitiesService.createActivity(
      createActivityDto,
      req.user.userId, // ID de l'utilisateur depuis le JWT
    );

    return {
      _id: activity._id,
      message: 'Activity created successfully',
    };
  }

  // ... autres endpoints
}
```

---

## 5️⃣ Exemple de Requête API

### Requête avec Prix (Coach Vérifié)

```bash
POST /activities
Authorization: Bearer <JWT_TOKEN>
Content-Type: application/json

{
  "sportType": "Football",
  "title": "Evening strength session",
  "description": "A focused strength training session for football players",
  "location": "123 Main St, City",
  "latitude": 40.7128,
  "longitude": -74.0060,
  "date": "2025-12-15",
  "time": "2025-12-15T18:00:00Z",
  "participants": 10,
  "level": "Intermediate",
  "visibility": "public",
  "price": 25.50
}
```

### Réponse

```json
{
  "_id": "507f1f77bcf86cd799439011",
  "message": "Activity created successfully"
}
```

### Requête sans Prix (Utilisateur Normal)

```bash
POST /activities
Authorization: Bearer <JWT_TOKEN>
Content-Type: application/json

{
  "sportType": "Running",
  "title": "Morning Run",
  "description": "A casual morning run in the park",
  "location": "Central Park",
  "date": "2025-12-15",
  "time": "2025-12-15T07:00:00Z",
  "participants": 5,
  "level": "Beginner",
  "visibility": "public"
  // Pas de champ "price"
}
```

---

## 6️⃣ Migration MongoDB (Optionnel)

Si vous avez déjà des activités existantes dans MongoDB, vous pouvez ajouter le champ `price` avec une valeur par défaut :

```javascript
// Script de migration MongoDB
db.activities.updateMany(
  { price: { $exists: false } },
  { $set: { price: null } }
);
```

Ou via Mongoose dans un script de migration :

```typescript
// migration-add-price.ts
import { connect, model, Schema } from 'mongoose';

const ActivitySchema = new Schema({
  // ... autres champs
  price: { type: Number, default: null },
});

const Activity = model('Activity', ActivitySchema);

async function migrate() {
  await connect('mongodb://localhost:27017/your-database');
  
  await Activity.updateMany(
    { price: { $exists: false } },
    { $set: { price: null } }
  );
  
  console.log('Migration completed');
  process.exit(0);
}

migrate();
```

---

## 7️⃣ Tests

### Test Unitaire pour le Service

```typescript
// activities.service.spec.ts
import { Test, TestingModule } from '@nestjs/testing';
import { getModelToken } from '@nestjs/mongoose';
import { ActivitiesService } from './activities.service';
import { BadRequestException } from '@nestjs/common';

describe('ActivitiesService', () => {
  let service: ActivitiesService;
  let mockActivityModel: any;
  let mockUserModel: any;

  beforeEach(async () => {
    mockActivityModel = {
      save: jest.fn(),
    };
    mockUserModel = {
      findById: jest.fn(),
    };

    const module: TestingModule = await Test.createTestingModule({
      providers: [
        ActivitiesService,
        {
          provide: getModelToken('Activity'),
          useValue: mockActivityModel,
        },
        {
          provide: getModelToken('User'),
          useValue: mockUserModel,
        },
      ],
    }).compile();

    service = module.get<ActivitiesService>(ActivitiesService);
  });

  it('should throw error if non-verified coach tries to create paid session', async () => {
    const createDto = {
      sportType: 'Football',
      title: 'Test Session',
      location: 'Test Location',
      date: '2025-12-15',
      time: '2025-12-15T18:00:00Z',
      participants: 10,
      level: 'Intermediate',
      visibility: 'public',
      price: 25.50, // Prix fourni
    };

    mockUserModel.findById.mockResolvedValue({
      _id: 'user123',
      isCoachVerified: false, // Coach non vérifié
    });

    await expect(
      service.createActivity(createDto, 'user123')
    ).rejects.toThrow(BadRequestException);
  });

  it('should create activity with price for verified coach', async () => {
    const createDto = {
      sportType: 'Football',
      title: 'Test Session',
      location: 'Test Location',
      date: '2025-12-15',
      time: '2025-12-15T18:00:00Z',
      participants: 10,
      level: 'Intermediate',
      visibility: 'public',
      price: 25.50,
    };

    mockUserModel.findById.mockResolvedValue({
      _id: 'user123',
      isCoachVerified: true, // Coach vérifié
    });

    const mockActivity = {
      _id: 'activity123',
      ...createDto,
      save: jest.fn().mockResolvedValue(true),
    };

    mockActivityModel.mockImplementation(() => mockActivity);

    const result = await service.createActivity(createDto, 'user123');

    expect(result).toBeDefined();
    expect(mockActivity.save).toHaveBeenCalled();
  });
});
```

---

## 8️⃣ Validation Avancée (Optionnel)

Si vous voulez ajouter des validations plus strictes :

```typescript
// Dans create-activity.dto.ts
import { IsNumber, IsOptional, Min, Max, ValidateIf } from 'class-validator';

export class CreateActivityDto {
  // ... autres champs

  @ValidateIf((o) => o.price !== undefined && o.price !== null)
  @IsNumber({}, { message: 'Price must be a number' })
  @Min(0, { message: 'Price must be greater than or equal to 0' })
  @Max(10000, { message: 'Price cannot exceed 10000' })
  @IsOptional()
  price?: number;
}
```

---

## ✅ Checklist de Déploiement

- [ ] Schéma Mongoose mis à jour avec le champ `price`
- [ ] DTO mis à jour avec validation du prix
- [ ] Service mis à jour pour vérifier que seuls les coaches vérifiés peuvent créer des sessions payantes
- [ ] Tests unitaires ajoutés
- [ ] Migration MongoDB exécutée (si nécessaire)
- [ ] Documentation API mise à jour
- [ ] Tests d'intégration effectués

---

## 🔍 Dépannage

### Erreur : "Only verified coaches can create paid sessions"
- **Cause** : L'utilisateur n'est pas un coach vérifié mais essaie de créer une session avec un prix
- **Solution** : Vérifier que `user.isCoachVerified === true` dans la base de données

### Erreur : "Price must be greater than or equal to 0"
- **Cause** : Un prix négatif a été fourni
- **Solution** : Vérifier que le prix est >= 0 dans le DTO

### Le champ `price` n'est pas enregistré
- **Cause** : Le schéma Mongoose n'inclut pas le champ `price`
- **Solution** : Vérifier que le schéma inclut `@Prop({ required: false, type: Number }) price?: number;`

---

## 📚 Ressources

- [NestJS Documentation](https://docs.nestjs.com/)
- [Mongoose Schema Types](https://mongoosejs.com/docs/schematypes.html)
- [Class Validator](https://github.com/typestack/class-validator)

---

**Note** : Assurez-vous que le frontend Android envoie le champ `price` dans la requête `POST /activities` comme expliqué dans les modifications précédentes.

