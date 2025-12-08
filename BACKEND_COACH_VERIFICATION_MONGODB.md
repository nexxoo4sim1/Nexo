# 📝 Backend : Enregistrement de la Vérification Coach dans MongoDB

Ce guide explique comment implémenter l'endpoint backend pour enregistrer le statut de vérification coach dans MongoDB.

---

## 🎯 Endpoint à Créer

### `PATCH /users/:id/coach-verification`

**Description :** Met à jour le statut de vérification coach d'un utilisateur dans MongoDB.

**Headers :**
- `Authorization: Bearer <token>`
- `Content-Type: application/json`

**Body :**
```json
{
  "isCoachVerified": true,
  "coachName": "John Smith",
  "confidenceScore": 0.85,
  "verificationReasons": [
    "Type d'utilisateur: Coach/Trainer",
    "Spécialisation fournie: Running, Fitness",
    "Certifications fournies"
  ]
}
```

**Réponse :**
```json
{
  "_id": "6913492bd65af9844d243495",
  "email": "user@example.com",
  "name": "John Smith",
  "isCoachVerified": true,
  "coachVerificationData": {
    "coachName": "John Smith",
    "confidenceScore": 0.85,
    "verificationReasons": [
      "Type d'utilisateur: Coach/Trainer",
      "Spécialisation fournie: Running, Fitness",
      "Certifications fournies"
    ]
  }
}
```

---

## 🗄️ Modèle MongoDB

### Schéma User

Ajoutez les champs suivants au modèle User :

```typescript
{
  // ... champs existants
  isCoachVerified: {
    type: Boolean,
    default: false
  },
  coachVerificationData: {
    coachName: String,
    confidenceScore: Number,
    verificationReasons: [String],
    verifiedAt: {
      type: Date,
      default: Date.now
    }
  }
}
```

---

## 🔧 Implémentation NestJS

### 1. Controller

```typescript
// users.controller.ts

@Patch(':id/coach-verification')
@UseGuards(JwtAuthGuard)
async updateCoachVerificationStatus(
  @Param('id') userId: string,
  @Body() dto: CoachVerificationStatusDto,
  @Request() req
) {
  // Vérifier que l'utilisateur modifie son propre profil
  if (req.user.sub !== userId) {
    throw new ForbiddenException('You can only update your own profile');
  }
  
  return this.usersService.updateCoachVerificationStatus(userId, dto);
}
```

### 2. DTO

```typescript
// dto/coach-verification-status.dto.ts

export class CoachVerificationStatusDto {
  @IsBoolean()
  isCoachVerified: boolean;

  @IsOptional()
  @IsString()
  coachName?: string;

  @IsOptional()
  @IsNumber()
  @Min(0)
  @Max(1)
  confidenceScore?: number;

  @IsOptional()
  @IsArray()
  @IsString({ each: true })
  verificationReasons?: string[];
}
```

### 3. Service

```typescript
// users.service.ts

async updateCoachVerificationStatus(
  userId: string,
  dto: CoachVerificationStatusDto
) {
  const updateData: any = {
    isCoachVerified: dto.isCoachVerified
  };

  if (dto.isCoachVerified) {
    updateData.coachVerificationData = {
      coachName: dto.coachName,
      confidenceScore: dto.confidenceScore,
      verificationReasons: dto.verificationReasons,
      verifiedAt: new Date()
    };
  } else {
    // Si la vérification est retirée, effacer les données
    updateData.coachVerificationData = null;
  }

  const updatedUser = await this.userModel.findByIdAndUpdate(
    userId,
    { $set: updateData },
    { new: true }
  ).select('-password');

  if (!updatedUser) {
    throw new NotFoundException('User not found');
  }

  return updatedUser;
}
```

---

## 📱 Récupération au Démarrage

### Endpoint Existant : `GET /users/profile`

Modifiez la réponse pour inclure les données de vérification coach :

```typescript
// users.controller.ts

@Get('profile')
@UseGuards(JwtAuthGuard)
async getProfile(@Request() req) {
  const user = await this.usersService.findById(req.user.sub);
  
  return {
    ...user.toObject(),
    isCoachVerified: user.isCoachVerified || false,
    coachVerificationData: user.coachVerificationData || null
  };
}
```

---

## ⚠️ IMPORTANT : Endpoint GET /users/profile

**Le backend DOIT retourner les données de vérification coach dans `GET /users/profile`** pour que l'application Android puisse récupérer l'état de vérification au démarrage.

### Format de réponse requis pour `GET /users/profile` :

```json
{
  "_id": "6913492bd65af9844d243495",
  "email": "user@example.com",
  "name": "John Smith",
  "isCoachVerified": true,  // ← DOIT être présent
  "coachVerificationData": {  // ← DOIT être présent si isCoachVerified = true
    "coachName": "John Smith",
    "confidenceScore": 0.85,
    "verificationReasons": [
      "Type d'utilisateur: Coach/Trainer",
      "Spécialisation fournie: Running, Fitness",
      "Certifications fournies"
    ]
  },
  // ... autres champs du profil
}
```

**Si ces champs ne sont pas retournés dans `GET /users/profile`, l'application Android ne pourra pas récupérer l'état de vérification après déconnexion/reconnexion.**

### Exemple d'implémentation pour `GET /users/profile` :

```typescript
@Get('profile')
async getProfile(@Request() req) {
  const user = await this.usersService.findById(req.user.sub);
  
  return {
    ...user.toObject(),
    isCoachVerified: user.isCoachVerified || false,
    coachVerificationData: user.coachVerificationData || null
  };
}
```

---

## ✅ Checklist Backend

- [ ] Ajouter les champs `isCoachVerified` et `coachVerificationData` au modèle User
- [ ] Créer l'endpoint `PATCH /users/:id/coach-verification`
- [ ] Créer le DTO `CoachVerificationStatusDto`
- [ ] Implémenter la méthode `updateCoachVerificationStatus` dans le service
- [ ] **Modifier `GET /users/profile` pour inclure les données de vérification (CRITIQUE)**
- [ ] Tester l'endpoint avec Postman/Thunder Client

---

## 🎉 Résumé

Une fois l'endpoint implémenté, le frontend pourra :
1. ✅ Enregistrer l'état de vérification dans MongoDB
2. ✅ Récupérer l'état au démarrage de l'application
3. ✅ Afficher automatiquement la page "Coach Verified" si l'utilisateur est vérifié

