# 📘 Guide Backend NestJS - Système Follow/Unfollow

## 🎯 Vue d'Ensemble

Ce guide explique comment implémenter le système de follow/unfollow dans NestJS pour permettre aux utilisateurs de suivre d'autres utilisateurs et mettre à jour le nombre de followers en temps réel.

### Fonctionnalités

- ✅ Suivre un utilisateur (`POST /users/{id}/follow`)
- ✅ Ne plus suivre un utilisateur (`POST /users/{id}/unfollow`)
- ✅ Vérifier si un utilisateur suit un autre (`GET /users/{id}/is-following`)
- ✅ Mise à jour automatique du nombre de followers
- ✅ Gestion des erreurs (déjà suivi, utilisateur inexistant, etc.)

---

## 🏗️ Architecture

### Structure des Routes

```
users/
  ├── users.controller.ts      # Contrôleur pour les endpoints follow/unfollow
  ├── users.service.ts          # Logique métier pour follow/unfollow
  └── users.module.ts           # Module NestJS
```

### Modèle de Données

Le système de follow nécessite une collection ou un champ dans le modèle User pour stocker les relations de suivi.

---

## 📦 1. Modification du Schéma User (Mongoose)

### `users.schema.ts`

```typescript
import { Prop, Schema, SchemaFactory } from '@nestjs/mongoose';
import { Document } from 'mongoose';

export type UserDocument = User & Document;

@Schema({ timestamps: true })
export class User {
  @Prop({ required: true })
  email: string;

  @Prop({ required: true })
  name: string;

  @Prop()
  location?: string;

  @Prop({ default: false })
  isEmailVerified: boolean;

  @Prop({ default: false })
  isCoachVerified: boolean;

  // ... autres champs existants ...

  // Nouveaux champs pour le système de follow
  @Prop({ type: [{ type: String, ref: 'User' }], default: [] })
  followers: string[]; // IDs des utilisateurs qui suivent cet utilisateur

  @Prop({ type: [{ type: String, ref: 'User' }], default: [] })
  following: string[]; // IDs des utilisateurs que cet utilisateur suit

  // Statistiques calculées (optionnel, peut être calculé depuis followers.length)
  @Prop({ default: 0 })
  followersCount: number;

  @Prop({ default: 0 })
  followingCount: number;
}

export const UserSchema = SchemaFactory.createForClass(User);

// Index pour améliorer les performances des requêtes
UserSchema.index({ followers: 1 });
UserSchema.index({ following: 1 });
```

---

## 📝 2. DTOs (Data Transfer Objects)

### `follow-user.dto.ts`

```typescript
import { IsNotEmpty, IsString } from 'class-validator';

export class FollowUserDto {
  // Pas besoin de body, l'ID est dans l'URL
}
```

### `is-following-response.dto.ts`

```typescript
export class IsFollowingResponseDto {
  isFollowing: boolean;
}
```

---

## 🎮 3. Service (Logique Métier)

### `users.service.ts`

Ajoutez ces méthodes au service existant :

```typescript
import { Injectable, NotFoundException, BadRequestException } from '@nestjs/common';
import { InjectModel } from '@nestjs/mongoose';
import { Model } from 'mongoose';
import { User, UserDocument } from './schemas/users.schema';

@Injectable()
export class UsersService {
  constructor(
    @InjectModel(User.name) private userModel: Model<UserDocument>,
  ) {}

  // ... méthodes existantes ...

  /**
   * Suivre un utilisateur
   * @param currentUserId ID de l'utilisateur connecté
   * @param targetUserId ID de l'utilisateur à suivre
   */
  async followUser(currentUserId: string, targetUserId: string): Promise<{ message: string }> {
    // Vérifier que l'utilisateur cible existe
    const targetUser = await this.userModel.findById(targetUserId);
    if (!targetUser) {
      throw new NotFoundException('User not found');
    }

    // Vérifier qu'on ne suit pas soi-même
    if (currentUserId === targetUserId) {
      throw new BadRequestException('Cannot follow yourself');
    }

    // Vérifier que l'utilisateur connecté existe
    const currentUser = await this.userModel.findById(currentUserId);
    if (!currentUser) {
      throw new NotFoundException('Current user not found');
    }

    // Vérifier si déjà suivi
    if (currentUser.following.includes(targetUserId)) {
      throw new BadRequestException('Already following this user');
    }

    // Ajouter targetUserId à la liste following de currentUser
    await this.userModel.findByIdAndUpdate(
      currentUserId,
      { 
        $addToSet: { following: targetUserId },
        $inc: { followingCount: 1 }
      },
      { new: true }
    );

    // Ajouter currentUserId à la liste followers de targetUser
    await this.userModel.findByIdAndUpdate(
      targetUserId,
      { 
        $addToSet: { followers: currentUserId },
        $inc: { followersCount: 1 }
      },
      { new: true }
    );

    return { message: 'Successfully followed user' };
  }

  /**
   * Ne plus suivre un utilisateur
   * @param currentUserId ID de l'utilisateur connecté
   * @param targetUserId ID de l'utilisateur à ne plus suivre
   */
  async unfollowUser(currentUserId: string, targetUserId: string): Promise<{ message: string }> {
    // Vérifier que l'utilisateur cible existe
    const targetUser = await this.userModel.findById(targetUserId);
    if (!targetUser) {
      throw new NotFoundException('User not found');
    }

    // Vérifier que l'utilisateur connecté existe
    const currentUser = await this.userModel.findById(currentUserId);
    if (!currentUser) {
      throw new NotFoundException('Current user not found');
    }

    // Vérifier si on suit déjà cet utilisateur
    if (!currentUser.following.includes(targetUserId)) {
      throw new BadRequestException('Not following this user');
    }

    // Retirer targetUserId de la liste following de currentUser
    await this.userModel.findByIdAndUpdate(
      currentUserId,
      { 
        $pull: { following: targetUserId },
        $inc: { followingCount: -1 }
      },
      { new: true }
    );

    // Retirer currentUserId de la liste followers de targetUser
    await this.userModel.findByIdAndUpdate(
      targetUserId,
      { 
        $pull: { followers: currentUserId },
        $inc: { followersCount: -1 }
      },
      { new: true }
    );

    return { message: 'Successfully unfollowed user' };
  }

  /**
   * Vérifier si un utilisateur suit un autre
   * @param currentUserId ID de l'utilisateur connecté
   * @param targetUserId ID de l'utilisateur à vérifier
   */
  async isFollowing(currentUserId: string, targetUserId: string): Promise<{ isFollowing: boolean }> {
    const currentUser = await this.userModel.findById(currentUserId);
    if (!currentUser) {
      throw new NotFoundException('Current user not found');
    }

    const isFollowing = currentUser.following.includes(targetUserId);
    return { isFollowing };
  }

  /**
   * Récupérer le profil utilisateur avec le nombre de followers
   * (Mettre à jour la méthode existante getProfileById)
   */
  async getProfileById(userId: string): Promise<any> {
    const user = await this.userModel.findById(userId).select('-password');
    if (!user) {
      throw new NotFoundException('User not found');
    }

    // Calculer le nombre de followers depuis le tableau followers
    const followersCount = user.followers?.length || 0;
    const followingCount = user.following?.length || 0;

    return {
      id: user._id.toString(),
      _id: user._id.toString(),
      email: user.email,
      name: user.name,
      location: user.location,
      isEmailVerified: user.isEmailVerified,
      isCoachVerified: user.isCoachVerified,
      profileImageUrl: user.profileImageUrl,
      // ... autres champs ...
      followers: followersCount, // Retourner le nombre de followers
      following: followingCount, // Retourner le nombre de following
      // ... autres champs ...
    };
  }
}
```

---

## 🎯 4. Contrôleur (Endpoints API)

### `users.controller.ts`

Ajoutez ces endpoints au contrôleur existant :

```typescript
import { Controller, Get, Post, Param, UseGuards, Req } from '@nestjs/common';
import { JwtAuthGuard } from '../auth/jwt-auth.guard';
import { UsersService } from './users.service';
import { IsFollowingResponseDto } from './dto/is-following-response.dto';

@Controller('users')
export class UsersController {
  constructor(private readonly usersService: UsersService) {}

  // ... endpoints existants ...

  /**
   * Suivre un utilisateur
   * POST /users/:id/follow
   * 
   * Nécessite authentification JWT
   * L'utilisateur connecté suit l'utilisateur avec l'ID spécifié
   */
  @Post(':id/follow')
  @UseGuards(JwtAuthGuard)
  async followUser(
    @Param('id') targetUserId: string,
    @Req() req: any
  ): Promise<{ message: string }> {
    const currentUserId = req.user.sub; // ID de l'utilisateur connecté depuis le JWT
    return this.usersService.followUser(currentUserId, targetUserId);
  }

  /**
   * Ne plus suivre un utilisateur
   * POST /users/:id/unfollow
   * 
   * Nécessite authentification JWT
   * L'utilisateur connecté ne suit plus l'utilisateur avec l'ID spécifié
   */
  @Post(':id/unfollow')
  @UseGuards(JwtAuthGuard)
  async unfollowUser(
    @Param('id') targetUserId: string,
    @Req() req: any
  ): Promise<{ message: string }> {
    const currentUserId = req.user.sub; // ID de l'utilisateur connecté depuis le JWT
    return this.usersService.unfollowUser(currentUserId, targetUserId);
  }

  /**
   * Vérifier si l'utilisateur connecté suit un autre utilisateur
   * GET /users/:id/is-following
   * 
   * Nécessite authentification JWT
   * Retourne true si l'utilisateur connecté suit l'utilisateur avec l'ID spécifié
   */
  @Get(':id/is-following')
  @UseGuards(JwtAuthGuard)
  async isFollowing(
    @Param('id') targetUserId: string,
    @Req() req: any
  ): Promise<IsFollowingResponseDto> {
    const currentUserId = req.user.sub; // ID de l'utilisateur connecté depuis le JWT
    return this.usersService.isFollowing(currentUserId, targetUserId);
  }
}
```

---

## 🔐 5. Guard JWT (Vérification)

Assurez-vous que le `JwtAuthGuard` extrait correctement l'ID utilisateur depuis le token JWT :

### `jwt.strategy.ts` (exemple)

```typescript
import { ExtractJwt, Strategy } from 'passport-jwt';
import { PassportStrategy } from '@nestjs/passport';
import { Injectable } from '@nestjs/common';

@Injectable()
export class JwtStrategy extends PassportStrategy(Strategy) {
  constructor() {
    super({
      jwtFromRequest: ExtractJwt.fromAuthHeaderAsBearerToken(),
      ignoreExpiration: false,
      secretOrKey: process.env.JWT_SECRET || 'your-secret-key',
    });
  }

  async validate(payload: any) {
    return { 
      sub: payload.sub, // ID de l'utilisateur
      email: payload.email 
    };
  }
}
```

---

## 📊 6. Migration MongoDB (Optionnel)

Si vous avez déjà des utilisateurs dans la base de données, vous pouvez exécuter ce script pour ajouter les champs `followers` et `following` :

### `migration-add-follow-fields.js`

```javascript
// Script de migration MongoDB
// Exécuter avec: mongo your-database-name migration-add-follow-fields.js

db.users.updateMany(
  { followers: { $exists: false } },
  { 
    $set: { 
      followers: [],
      following: [],
      followersCount: 0,
      followingCount: 0
    } 
  }
);

// Calculer le nombre de followers depuis le tableau followers
db.users.find({}).forEach(function(user) {
  db.users.updateOne(
    { _id: user._id },
    { 
      $set: { 
        followersCount: user.followers ? user.followers.length : 0,
        followingCount: user.following ? user.following.length : 0
      } 
    }
  );
});

print("Migration completed!");
```

---

## 🧪 7. Tests

### Tests Unitaires

```typescript
// users.service.spec.ts

describe('UsersService - Follow/Unfollow', () => {
  it('should follow a user successfully', async () => {
    const currentUserId = 'user1';
    const targetUserId = 'user2';
    
    const result = await service.followUser(currentUserId, targetUserId);
    
    expect(result.message).toBe('Successfully followed user');
    
    // Vérifier que les listes sont mises à jour
    const currentUser = await userModel.findById(currentUserId);
    const targetUser = await userModel.findById(targetUserId);
    
    expect(currentUser.following).toContain(targetUserId);
    expect(targetUser.followers).toContain(currentUserId);
    expect(targetUser.followersCount).toBe(1);
  });

  it('should throw error if already following', async () => {
    // Setup: créer un utilisateur qui suit déjà
    // ...
    
    await expect(
      service.followUser(currentUserId, targetUserId)
    ).rejects.toThrow('Already following this user');
  });

  it('should unfollow a user successfully', async () => {
    // Setup: créer un utilisateur qui suit déjà
    // ...
    
    const result = await service.unfollowUser(currentUserId, targetUserId);
    
    expect(result.message).toBe('Successfully unfollowed user');
    
    // Vérifier que les listes sont mises à jour
    const currentUser = await userModel.findById(currentUserId);
    const targetUser = await userModel.findById(targetUserId);
    
    expect(currentUser.following).not.toContain(targetUserId);
    expect(targetUser.followers).not.toContain(currentUserId);
    expect(targetUser.followersCount).toBe(0);
  });

  it('should return true if following', async () => {
    // Setup: créer un utilisateur qui suit déjà
    // ...
    
    const result = await service.isFollowing(currentUserId, targetUserId);
    
    expect(result.isFollowing).toBe(true);
  });
});
```

---

## 📡 8. Exemples de Requêtes API

### Suivre un utilisateur

```bash
POST https://apinest-production.up.railway.app/users/6929ac53a788275eb19568eb/follow
Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...

# Réponse 200 OK
{
  "message": "Successfully followed user"
}
```

### Ne plus suivre un utilisateur

```bash
POST https://apinest-production.up.railway.app/users/6929ac53a788275eb19568eb/unfollow
Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...

# Réponse 200 OK
{
  "message": "Successfully unfollowed user"
}
```

### Vérifier si on suit un utilisateur

```bash
GET https://apinest-production.up.railway.app/users/6929ac53a788275eb19568eb/is-following
Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...

# Réponse 200 OK
{
  "isFollowing": true
}
```

### Récupérer le profil avec followers

```bash
GET https://apinest-production.up.railway.app/users/6929ac53a788275eb19568eb/profile
Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...

# Réponse 200 OK
{
  "id": "6929ac53a788275eb19568eb",
  "name": "Hachani Mohamed",
  "email": "mohamedsaid.hachani@esprit.tn",
  "followers": 5,  // Nombre de followers
  "following": 3,  // Nombre de following
  // ... autres champs ...
}
```

---

## ⚠️ 9. Gestion des Erreurs

### Erreurs Possibles

1. **404 Not Found** : L'utilisateur cible n'existe pas
2. **400 Bad Request** : 
   - Tentative de se suivre soi-même
   - Déjà suivi (pour follow)
   - Pas encore suivi (pour unfollow)
3. **401 Unauthorized** : Token JWT invalide ou expiré

### Exemples de Réponses d'Erreur

```json
// 404 Not Found
{
  "statusCode": 404,
  "message": "User not found",
  "error": "Not Found"
}

// 400 Bad Request - Already following
{
  "statusCode": 400,
  "message": "Already following this user",
  "error": "Bad Request"
}

// 400 Bad Request - Cannot follow yourself
{
  "statusCode": 400,
  "message": "Cannot follow yourself",
  "error": "Bad Request"
}
```

---

## 🔄 10. Mise à Jour du Profil Utilisateur

Assurez-vous que l'endpoint `GET /users/{id}/profile` retourne le champ `followers` :

### `users.controller.ts` (méthode existante)

```typescript
@Get(':id/profile')
@UseGuards(JwtAuthGuard)
async getProfileById(@Param('id') userId: string) {
  return this.usersService.getProfileById(userId);
}
```

Le service doit retourner `followers` et `following` dans la réponse.

---

## ✅ 11. Checklist de Déploiement

- [ ] Ajouter les champs `followers`, `following`, `followersCount`, `followingCount` au schéma User
- [ ] Implémenter `followUser()` dans le service
- [ ] Implémenter `unfollowUser()` dans le service
- [ ] Implémenter `isFollowing()` dans le service
- [ ] Ajouter les endpoints dans le contrôleur
- [ ] Vérifier que `JwtAuthGuard` extrait correctement `req.user.sub`
- [ ] Mettre à jour `getProfileById()` pour retourner `followers` et `following`
- [ ] Exécuter la migration MongoDB (si nécessaire)
- [ ] Tester les endpoints avec Postman/Thunder Client
- [ ] Vérifier que le nombre de followers est mis à jour correctement

---

## 🐛 12. Dépannage

### Problème : "Cannot GET /users/{id}/is-following" (404)

**Solution** : Vérifier que les routes sont bien enregistrées dans le contrôleur et que le module est correctement configuré.

### Problème : "Cannot POST /users/{id}/follow" (404)

**Solution** : Vérifier l'ordre des routes dans le contrôleur. Les routes avec paramètres (`:id`) doivent être déclarées après les routes statiques.

### Problème : Le nombre de followers ne se met pas à jour

**Solution** : 
1. Vérifier que `$inc` fonctionne correctement dans MongoDB
2. Vérifier que les opérations sont atomiques (utiliser une transaction si nécessaire)
3. Vérifier que `followersCount` est bien retourné dans `getProfileById()`

### Problème : "req.user.sub is undefined"

**Solution** : Vérifier que le `JwtStrategy` retourne bien `{ sub: payload.sub }` dans la méthode `validate()`.

---

## 📝 13. Notes Importantes

1. **Atomicité** : Les opérations `follow` et `unfollow` modifient deux documents (currentUser et targetUser). Pour garantir la cohérence, vous pouvez utiliser des transactions MongoDB :

```typescript
const session = await this.userModel.db.startSession();
session.startTransaction();

try {
  await this.userModel.findByIdAndUpdate(currentUserId, { ... }, { session });
  await this.userModel.findByIdAndUpdate(targetUserId, { ... }, { session });
  await session.commitTransaction();
} catch (error) {
  await session.abortTransaction();
  throw error;
} finally {
  session.endSession();
}
```

2. **Performance** : Pour de grandes bases de données, considérez utiliser `followersCount` comme champ calculé plutôt que de compter `followers.length` à chaque requête.

3. **Notifications** : Vous pouvez ajouter une notification quand un utilisateur est suivi (optionnel).

---

## 🎉 Résultat Final

Une fois implémenté, le système permettra :
- ✅ De suivre/ne plus suivre des utilisateurs
- ✅ De vérifier le statut de suivi
- ✅ De mettre à jour automatiquement le nombre de followers
- ✅ De récupérer le nombre de followers dans le profil utilisateur

Les endpoints seront accessibles depuis l'application Android et fonctionneront correctement avec le code existant.

