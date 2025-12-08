# 🔄 Guide des Modifications Backend pour le Solde Disponible

## 📋 Problème Identifié

Actuellement, après un retrait, le backend retourne toujours le même solde disponible (350$) même si un retrait de 300$ a été effectué. Cela se produit car :

1. **Le retrait est créé avec le statut "pending"** : Le backend crée le retrait mais ne le déduit pas immédiatement du solde disponible
2. **Le calcul du solde disponible ne prend pas en compte les retraits "pending"** : Seuls les retraits "completed" sont déduits

## ✅ Solution Requise

Le backend doit **déduire immédiatement** le montant retiré du solde disponible, même si le retrait est en statut "pending".

---

## 🔧 Modifications Nécessaires

### 1. Modifier la fonction `getAvailableBalance()` dans le service

**Fichier :** `payments.service.ts`

**Avant :**
```typescript
async getAvailableBalance(coachId: string): Promise<number> {
  // Calculer le total des gains
  const totalEarnings = await this.calculateTotalEarnings(coachId);
  
  // Calculer le total des retraits COMPLETED uniquement
  const totalWithdrawn = await this.withdrawModel.aggregate([
    {
      $match: {
        coachId: coachId,
        status: 'completed' // ❌ Ne compte que les retraits completed
      }
    },
    {
      $group: {
        _id: null,
        total: { $sum: '$amount' }
      }
    }
  ]);
  
  const totalWithdrawnAmount = totalWithdrawn[0]?.total || 0;
  const availableBalance = totalEarnings - totalWithdrawnAmount;
  
  return Math.max(0, Math.round(availableBalance * 100) / 100);
}
```

**Après :**
```typescript
async getAvailableBalance(coachId: string): Promise<number> {
  // Calculer le total des gains
  const totalEarnings = await this.calculateTotalEarnings(coachId);
  
  // Calculer le total des retraits (pending + processing + completed)
  // ✅ Inclure TOUS les retraits, pas seulement "completed"
  const totalWithdrawn = await this.withdrawModel.aggregate([
    {
      $match: {
        coachId: coachId,
        status: { 
          $in: ['pending', 'processing', 'completed'] // ✅ Inclure tous les statuts actifs
        }
      }
    },
    {
      $group: {
        _id: null,
        total: { $sum: '$amount' }
      }
    }
  ]);
  
  const totalWithdrawnAmount = totalWithdrawn[0]?.total || 0;
  const availableBalance = totalEarnings - totalWithdrawnAmount;
  
  return Math.max(0, Math.round(availableBalance * 100) / 100);
}
```

### 2. Vérifier que le retrait est créé avec le statut "pending"

**Fichier :** `payments.service.ts` (fonction `requestWithdraw`)

Assurez-vous que lors de la création d'un retrait, le statut est bien défini comme "pending" :

```typescript
async requestWithdraw(
  createWithdrawDto: CreateWithdrawDto,
  coachId: string
): Promise<WithdrawResponse> {
  // ... validation du solde disponible ...
  
  // Créer le retrait avec statut "pending"
  const withdraw = new this.withdrawModel({
    coachId: coachId,
    amount: createWithdrawDto.amount,
    bankAccount: createWithdrawDto.bankAccount,
    paymentMethod: createWithdrawDto.paymentMethod || 'bank_transfer',
    status: 'pending', // ✅ Statut initial
    currency: createWithdrawDto.currency || 'usd',
    createdAt: new Date()
  });
  
  await withdraw.save();
  
  // Le solde disponible sera automatiquement mis à jour car le retrait "pending" est inclus dans le calcul
  return {
    success: true,
    message: 'Withdrawal request submitted successfully',
    withdrawId: withdraw._id.toString(),
    amount: withdraw.amount,
    status: withdraw.status
  };
}
```

### 3. Mettre à jour le calcul lors du changement de statut

**Fichier :** `payments.service.ts` (fonction pour mettre à jour le statut)

Si vous avez une fonction pour mettre à jour le statut d'un retrait (par exemple, quand il passe de "pending" à "completed"), assurez-vous que le calcul du solde disponible reste cohérent :

```typescript
async updateWithdrawStatus(
  withdrawId: string,
  newStatus: 'pending' | 'processing' | 'completed' | 'failed',
  coachId: string
): Promise<Withdraw> {
  const withdraw = await this.withdrawModel.findOne({
    _id: withdrawId,
    coachId: coachId
  });
  
  if (!withdraw) {
    throw new NotFoundException('Withdrawal not found');
  }
  
  // Mettre à jour le statut
  withdraw.status = newStatus;
  await withdraw.save();
  
  // Le solde disponible sera automatiquement recalculé lors du prochain appel à getAvailableBalance()
  // car il inclut maintenant les retraits "pending", "processing" et "completed"
  
  return withdraw;
}
```

### 4. Gérer les retraits "failed"

Si un retrait échoue (statut "failed"), il ne doit **PAS** être déduit du solde disponible :

```typescript
async getAvailableBalance(coachId: string): Promise<number> {
  const totalEarnings = await this.calculateTotalEarnings(coachId);
  
  // Calculer le total des retraits (pending + processing + completed)
  // ❌ Exclure les retraits "failed" car ils n'ont pas été effectués
  const totalWithdrawn = await this.withdrawModel.aggregate([
    {
      $match: {
        coachId: coachId,
        status: { 
          $in: ['pending', 'processing', 'completed'] // ✅ Exclure "failed"
        }
      }
    },
    {
      $group: {
        _id: null,
        total: { $sum: '$amount' }
      }
    }
  ]);
  
  const totalWithdrawnAmount = totalWithdrawn[0]?.total || 0;
  const availableBalance = totalEarnings - totalWithdrawnAmount;
  
  return Math.max(0, Math.round(availableBalance * 100) / 100);
}
```

---

## 📊 Exemple de Comportement Attendu

### Scénario 1 : Retrait initial

**État initial :**
- Total Earnings : 350$
- Retraits : 0$
- **Solde disponible : 350$**

**Après retrait de 300$ (statut "pending") :**
- Total Earnings : 350$ (inchangé)
- Retraits : 300$ (pending)
- **Solde disponible : 50$** ✅ (350 - 300)

**Endpoint appelé :**
```bash
GET /payments/coach/withdraw/balance
```

**Réponse attendue :**
```json
{
  "availableBalance": 50.00,
  "currency": "usd"
}
```

### Scénario 2 : Retrait qui échoue

**État initial :**
- Total Earnings : 350$
- Retraits : 300$ (pending)
- **Solde disponible : 50$**

**Si le retrait échoue (statut "failed") :**
- Total Earnings : 350$ (inchangé)
- Retraits : 300$ (failed) → **NON déduit**
- **Solde disponible : 350$** ✅ (retour au solde initial)

### Scénario 3 : Retrait qui réussit

**État initial :**
- Total Earnings : 350$
- Retraits : 300$ (pending)
- **Solde disponible : 50$**

**Si le retrait réussit (statut "completed") :**
- Total Earnings : 350$ (inchangé)
- Retraits : 300$ (completed)
- **Solde disponible : 50$** ✅ (reste le même car déjà déduit)

---

## 🧪 Tests à Effectuer

### Test 1 : Vérifier que le solde diminue immédiatement

```bash
# 1. Récupérer le solde initial
GET /payments/coach/withdraw/balance
# Réponse : {"availableBalance": 350.00}

# 2. Effectuer un retrait
POST /payments/coach/withdraw
{
  "amount": 300.00,
  "bankAccount": "42424242424"
}
# Réponse : {"success": true, "status": "pending", "amount": 300}

# 3. Vérifier que le solde a diminué immédiatement
GET /payments/coach/withdraw/balance
# Réponse attendue : {"availableBalance": 50.00} ✅
```

### Test 2 : Vérifier que les retraits "failed" ne sont pas déduits

```bash
# 1. Effectuer un retrait
POST /payments/coach/withdraw
{
  "amount": 300.00,
  "bankAccount": "42424242424"
}
# Réponse : {"success": true, "status": "pending", "withdrawId": "WDR-123"}

# 2. Vérifier que le solde a diminué
GET /payments/coach/withdraw/balance
# Réponse : {"availableBalance": 50.00}

# 3. Marquer le retrait comme "failed"
PATCH /payments/coach/withdraw/WDR-123/status
{
  "status": "failed"
}

# 4. Vérifier que le solde est revenu au montant initial
GET /payments/coach/withdraw/balance
# Réponse attendue : {"availableBalance": 350.00} ✅
```

### Test 3 : Vérifier plusieurs retraits

```bash
# 1. Retrait 1 : 100$
POST /payments/coach/withdraw
{"amount": 100.00}
# Solde attendu : 250$ (350 - 100)

# 2. Retrait 2 : 50$
POST /payments/coach/withdraw
{"amount": 50.00}
# Solde attendu : 200$ (350 - 100 - 50)

# 3. Vérifier le solde total
GET /payments/coach/withdraw/balance
# Réponse attendue : {"availableBalance": 200.00} ✅
```

---

## 📝 Checklist des Modifications

- [ ] Modifier `getAvailableBalance()` pour inclure les retraits "pending" et "processing"
- [ ] Exclure les retraits "failed" du calcul du solde disponible
- [ ] Vérifier que les retraits sont créés avec le statut "pending"
- [ ] Tester que le solde diminue immédiatement après un retrait
- [ ] Tester que le solde revient si un retrait échoue
- [ ] Tester avec plusieurs retraits simultanés
- [ ] Documenter les changements dans l'API

---

## 🔍 Points d'Attention

1. **Cohérence des données** : Assurez-vous que tous les retraits (pending, processing, completed) sont bien enregistrés dans la base de données avec le bon statut.

2. **Transactions** : Si vous utilisez des transactions MongoDB, assurez-vous que le retrait et la mise à jour du solde sont dans la même transaction pour éviter les incohérences.

3. **Performance** : Si vous avez beaucoup de retraits, optimisez la requête d'agrégation avec des index sur `coachId` et `status`.

4. **Sécurité** : Vérifiez que seul le coach propriétaire peut voir son solde disponible et effectuer des retraits.

---

## 📚 Références

- Voir `BACKEND_WITHDRAW_NESTJS.md` pour l'implémentation complète du système de retrait
- Voir la documentation MongoDB Aggregation pour optimiser les requêtes
- Voir NestJS Transactions pour gérer les transactions atomiques

---

## ✅ Résultat Final

Après ces modifications, le backend retournera le solde disponible **mis à jour immédiatement** après chaque retrait, même si le retrait est en statut "pending". Cela permettra à l'application Android d'afficher le bon solde sans avoir à attendre que le retrait soit "completed".


