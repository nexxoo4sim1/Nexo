# 📱 Guide Complet iOS Swift : Implémentation du Système de Retrait (Withdraw)

## 📋 Table des Matières

1. [Vue d'ensemble](#vue-densemble)
2. [Architecture](#architecture)
3. [Backend (NestJS)](#backend-nestjs)
4. [Frontend iOS (Swift)](#frontend-ios-swift)
5. [Tests](#tests)
6. [Dépannage](#dépannage)

---

## 🎯 Vue d'ensemble

Ce guide détaille l'implémentation complète du système de retrait pour les coaches dans une application iOS Swift, incluant :

- **Backend NestJS** : API endpoints pour gérer les retraits
- **Frontend iOS Swift** : Interface utilisateur et intégration API
- **Gestion du solde disponible** : Mise à jour en temps réel
- **Sécurité** : Validation et authentification

---

## 🏗️ Architecture

### Backend (NestJS)
```
payments/
├── schemas/
│   └── withdraw.schema.ts
├── dto/
│   └── withdraw.dto.ts
├── payments.controller.ts
├── payments.service.ts
└── payments.module.ts
```

### Frontend iOS (Swift)
```
CoachDashboard/
├── Models/
│   ├── WithdrawRequest.swift
│   ├── WithdrawResponse.swift
│   └── AvailableBalance.swift
├── ViewModels/
│   └── CoachDashboardViewModel.swift
├── Views/
│   ├── CoachDashboardView.swift
│   └── WithdrawDialogView.swift
├── Services/
│   └── PaymentService.swift
└── Utilities/
    └── BankAccountStore.swift
```

---

## 🔧 Backend (NestJS)

### 1. Schéma MongoDB (withdraw.schema.ts)

```typescript
import { Prop, Schema, SchemaFactory } from '@nestjs/mongoose';
import { Document } from 'mongoose';

export type WithdrawDocument = Withdraw & Document;

@Schema({ timestamps: true })
export class Withdraw {
  @Prop({ required: true, index: true })
  coachId: string;

  @Prop({ required: true, min: 0.01 })
  amount: number;

  @Prop({ required: false })
  bankAccount?: string;

  @Prop({ default: 'bank_transfer', maxlength: 50 })
  paymentMethod: string;

  @Prop({ 
    enum: ['pending', 'processing', 'completed', 'failed'],
    default: 'pending',
    index: true
  })
  status: string;

  @Prop({ default: 'usd' })
  currency: string;

  @Prop({ required: false })
  description?: string;

  @Prop({ required: false })
  withdrawId?: string; // ID unique pour le retrait (ex: WDR-XXXXX)
}

export const WithdrawSchema = SchemaFactory.createForClass(Withdraw);

// Index pour optimiser les requêtes
WithdrawSchema.index({ coachId: 1, status: 1 });
WithdrawSchema.index({ createdAt: -1 });
```

### 2. DTO (withdraw.dto.ts)

```typescript
import { IsNumber, IsString, IsOptional, Min, MaxLength } from 'class-validator';

export class CreateWithdrawDto {
  @IsNumber()
  @Min(0.01, { message: 'Amount must be greater than 0' })
  amount: number;

  @IsString()
  @IsOptional()
  bankAccount?: string;

  @IsString()
  @IsOptional()
  @MaxLength(50, { message: 'paymentMethod must not be greater than 50 characters' })
  paymentMethod?: string;

  @IsString()
  @IsOptional()
  currency?: string;

  @IsString()
  @IsOptional()
  description?: string;
}
```

### 3. Service (payments.service.ts)

```typescript
import { Injectable, BadRequestException, NotFoundException } from '@nestjs/common';
import { InjectModel } from '@nestjs/mongoose';
import { Model } from 'mongoose';
import { Withdraw, WithdrawDocument } from './schemas/withdraw.schema';
import { CreateWithdrawDto } from './dto/withdraw.dto';

@Injectable()
export class PaymentsService {
  constructor(
    @InjectModel(Withdraw.name) private withdrawModel: Model<WithdrawDocument>,
    @InjectModel(Payment.name) private paymentModel: Model<PaymentDocument>
  ) {}

  /**
   * Calculer le solde disponible du coach
   * ⚠️ IMPORTANT : Inclut les retraits "pending" pour que le solde diminue immédiatement
   */
  async getAvailableBalance(coachId: string): Promise<number> {
    // Récupérer tous les paiements réussis pour ce coach
    const payments = await this.paymentModel.find({
      coachId: coachId,
      status: 'succeeded'
    }).exec();

    // Calculer le total des gains
    let totalEarnings = 0;
    for (const payment of payments) {
      const amount = payment.amount / 100; // Convertir de cents en dollars
      totalEarnings += amount;
    }

    // ✅ Inclure TOUS les retraits actifs (pending, processing, completed)
    // ❌ Exclure uniquement les retraits "failed"
    const activeWithdraws = await this.withdrawModel.find({
      coachId: coachId,
      status: { $in: ['pending', 'processing', 'completed'] }
    }).exec();

    let totalWithdrawn = 0;
    for (const withdraw of activeWithdraws) {
      totalWithdrawn += withdraw.amount;
    }

    // Solde disponible = gains totaux - retraits actifs
    const availableBalance = totalEarnings - totalWithdrawn;

    return Math.max(0, Math.round(availableBalance * 100) / 100);
  }

  /**
   * Créer une demande de retrait
   */
  async createWithdraw(
    createWithdrawDto: CreateWithdrawDto,
    coachId: string
  ): Promise<WithdrawResponse> {
    // Vérifier le solde disponible
    const availableBalance = await this.getAvailableBalance(coachId);

    if (createWithdrawDto.amount > availableBalance) {
      throw new BadRequestException({
        statusCode: 400,
        message: 'Insufficient balance',
        error: 'The requested amount exceeds your available balance',
        availableBalance: availableBalance
      });
    }

    // Vérifier le montant minimum (ex: 10$)
    const minimumAmount = 10.0;
    if (createWithdrawDto.amount < minimumAmount) {
      throw new BadRequestException({
        statusCode: 400,
        message: `Minimum withdrawal amount is $${minimumAmount}`,
        error: 'Bad Request',
        minimumAmount: minimumAmount
      });
    }

    // Générer un ID unique pour le retrait
    const withdrawId = `WDR-${Math.random().toString(36).substring(2, 10).toUpperCase()}`;

    // Créer le retrait avec statut "pending"
    const withdraw = new this.withdrawModel({
      coachId: coachId,
      amount: createWithdrawDto.amount,
      bankAccount: createWithdrawDto.bankAccount,
      paymentMethod: createWithdrawDto.paymentMethod || 'bank_transfer',
      status: 'pending',
      currency: createWithdrawDto.currency || 'usd',
      description: createWithdrawDto.description,
      withdrawId: withdrawId
    });

    await withdraw.save();

    return {
      success: true,
      message: 'Withdrawal request submitted successfully',
      withdrawId: withdraw.withdrawId || withdraw._id.toString(),
      amount: withdraw.amount,
      status: withdraw.status,
      data: {
        id: withdraw._id.toString(),
        createdAt: withdraw.createdAt
      }
    };
  }

  /**
   * Récupérer l'historique des retraits
   */
  async getWithdrawHistory(
    coachId: string,
    limit: number = 50
  ): Promise<Withdraw[]> {
    return await this.withdrawModel
      .find({ coachId: coachId })
      .sort({ createdAt: -1 })
      .limit(limit)
      .exec();
  }
}
```

### 4. Controller (payments.controller.ts)

```typescript
import { Controller, Post, Get, Body, Request, UseGuards, Query } from '@nestjs/common';
import { JwtAuthGuard } from '../auth/jwt-auth.guard';
import { PaymentsService } from './payments.service';
import { CreateWithdrawDto } from './dto/withdraw.dto';

@Controller('payments')
export class PaymentsController {
  constructor(private readonly paymentsService: PaymentsService) {}

  /**
   * POST /payments/coach/withdraw
   * Demander un retrait
   */
  @Post('coach/withdraw')
  @UseGuards(JwtAuthGuard)
  async requestWithdraw(
    @Request() req,
    @Body() createWithdrawDto: CreateWithdrawDto
  ) {
    const coachId = req.user.sub;
    return await this.paymentsService.createWithdraw(createWithdrawDto, coachId);
  }

  /**
   * GET /payments/coach/withdraw/balance
   * Récupérer le solde disponible
   */
  @Get('coach/withdraw/balance')
  @UseGuards(JwtAuthGuard)
  async getAvailableBalance(@Request() req) {
    const coachId = req.user.sub;
    const availableBalance = await this.paymentsService.getAvailableBalance(coachId);
    
    return {
      availableBalance: availableBalance,
      currency: 'usd'
    };
  }

  /**
   * GET /payments/coach/withdraw/history
   * Récupérer l'historique des retraits
   */
  @Get('coach/withdraw/history')
  @UseGuards(JwtAuthGuard)
  async getWithdrawHistory(
    @Request() req,
    @Query('limit') limit?: number
  ) {
    const coachId = req.user.sub;
    return await this.paymentsService.getWithdrawHistory(coachId, limit);
  }
}
```

---

## 📱 Frontend iOS (Swift)

### 1. Models

#### WithdrawRequest.swift

```swift
import Foundation

struct WithdrawRequest: Codable {
    let amount: Double
    let bankAccount: String?
    let paymentMethod: String?
    let currency: String?
    let description: String?
    
    enum CodingKeys: String, CodingKey {
        case amount
        case bankAccount
        case paymentMethod
        case currency
        case description
    }
    
    init(amount: Double, bankAccount: String? = nil) {
        self.amount = amount
        self.bankAccount = bankAccount
        self.paymentMethod = "bank_transfer"
        self.currency = "usd"
        self.description = nil
    }
}
```

#### WithdrawResponse.swift

```swift
import Foundation

struct WithdrawResponse: Codable {
    let success: Bool?
    let message: String?
    let withdrawId: String?
    let amount: Double?
    let status: String?
    let data: WithdrawData?
    let error: String?
    
    struct WithdrawData: Codable {
        let id: String?
        let createdAt: String?
    }
}
```

#### AvailableBalance.swift

```swift
import Foundation

struct AvailableBalance: Codable {
    let availableBalance: Double
    let currency: String?
}
```

#### CoachEarnings.swift

```swift
import Foundation

struct CoachEarnings: Codable {
    let totalEarnings: Double
    let earnings: [DailyEarning]
}

struct DailyEarning: Codable {
    let date: String
    let amount: Double
    let activityId: String?
    let activityTitle: String?
}
```

### 2. Service API (PaymentService.swift)

```swift
import Foundation
import Combine

class PaymentService {
    static let shared = PaymentService()
    
    private let baseURL = "https://apinest-production.up.railway.app"
    private var cancellables = Set<AnyCancellable>()
    
    private init() {}
    
    /**
     * Récupérer le solde disponible
     */
    func getAvailableBalance() -> AnyPublisher<AvailableBalance, Error> {
        guard let token = UserSession.shared.token,
              let url = URL(string: "\(baseURL)/payments/coach/withdraw/balance") else {
            return Fail(error: URLError(.badURL))
                .eraseToAnyPublisher()
        }
        
        var request = URLRequest(url: url)
        request.httpMethod = "GET"
        request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        
        return URLSession.shared.dataTaskPublisher(for: request)
            .map(\.data)
            .decode(type: AvailableBalance.self, decoder: JSONDecoder())
            .eraseToAnyPublisher()
    }
    
    /**
     * Récupérer les earnings du coach
     */
    func getCoachEarnings(year: Int? = nil, month: Int? = nil) -> AnyPublisher<CoachEarnings, Error> {
        var components = URLComponents(string: "\(baseURL)/payments/coach/earnings")
        
        if let year = year {
            components?.queryItems?.append(URLQueryItem(name: "year", value: "\(year)"))
        }
        if let month = month {
            components?.queryItems?.append(URLQueryItem(name: "month", value: "\(month)"))
        }
        
        guard let token = UserSession.shared.token,
              let url = components?.url else {
            return Fail(error: URLError(.badURL))
                .eraseToAnyPublisher()
        }
        
        var request = URLRequest(url: url)
        request.httpMethod = "GET"
        request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        
        return URLSession.shared.dataTaskPublisher(for: request)
            .map(\.data)
            .decode(type: CoachEarnings.self, decoder: JSONDecoder())
            .eraseToAnyPublisher()
    }
    
    /**
     * Demander un retrait
     */
    func requestWithdraw(amount: Double, bankAccount: String?) -> AnyPublisher<WithdrawResponse, Error> {
        guard let token = UserSession.shared.token,
              let url = URL(string: "\(baseURL)/payments/coach/withdraw") else {
            return Fail(error: URLError(.badURL))
                .eraseToAnyPublisher()
        }
        
        let withdrawRequest = WithdrawRequest(amount: amount, bankAccount: bankAccount)
        
        guard let jsonData = try? JSONEncoder().encode(withdrawRequest) else {
            return Fail(error: URLError(.cannotEncode))
                .eraseToAnyPublisher()
        }
        
        var request = URLRequest(url: url)
        request.httpMethod = "POST"
        request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        request.httpBody = jsonData
        
        return URLSession.shared.dataTaskPublisher(for: request)
            .tryMap { output in
                guard let response = output.response as? HTTPURLResponse else {
                    throw URLError(.badServerResponse)
                }
                
                // Gérer les erreurs HTTP
                if response.statusCode >= 400 {
                    if let errorData = try? JSONDecoder().decode(ErrorResponse.self, from: output.data) {
                        throw WithdrawError.serverError(errorData.message ?? "Unknown error")
                    }
                    throw WithdrawError.httpError(response.statusCode)
                }
                
                return output.data
            }
            .decode(type: WithdrawResponse.self, decoder: JSONDecoder())
            .eraseToAnyPublisher()
    }
}

// MARK: - Error Handling

enum WithdrawError: LocalizedError {
    case httpError(Int)
    case serverError(String)
    case insufficientBalance
    case invalidAmount
    
    var errorDescription: String? {
        switch self {
        case .httpError(let code):
            return "HTTP Error: \(code)"
        case .serverError(let message):
            return message
        case .insufficientBalance:
            return "Insufficient balance"
        case .invalidAmount:
            return "Invalid amount"
        }
    }
}

struct ErrorResponse: Codable {
    let message: String?
    let error: String?
    let statusCode: Int?
}
```

### 3. UserSession (UserSession.swift)

```swift
import Foundation

class UserSession {
    static let shared = UserSession()
    
    var token: String? {
        get {
            return UserDefaults.standard.string(forKey: "auth_token")
        }
        set {
            UserDefaults.standard.set(newValue, forKey: "auth_token")
        }
    }
    
    private init() {}
}
```

### 4. BankAccountStore (BankAccountStore.swift)

```swift
import Foundation

class BankAccountStore {
    static let shared = BankAccountStore()
    
    private let userDefaults = UserDefaults.standard
    private let bankAccountKey = "coach_bank_account"
    
    private init() {}
    
    func getBankAccount() -> String? {
        return userDefaults.string(forKey: bankAccountKey)
    }
    
    func saveBankAccount(_ bankAccount: String) {
        userDefaults.set(bankAccount, forKey: bankAccountKey)
    }
    
    func clearBankAccount() {
        userDefaults.removeObject(forKey: bankAccountKey)
    }
    
    func hasBankAccount() -> Bool {
        return getBankAccount() != nil && !getBankAccount()!.isEmpty
    }
}
```

### 5. ViewModel (CoachDashboardViewModel.swift)

```swift
import Foundation
import Combine
import SwiftUI

class CoachDashboardViewModel: ObservableObject {
    @Published var isLoading = false
    @Published var totalEarnings: Double = 0.0
    @Published var availableBalance: Double = 0.0
    @Published var earningsByDate: [String: Double] = [:]
    @Published var error: String?
    @Published var withdrawMessage: String?
    @Published var isWithdrawing = false
    
    private let paymentService = PaymentService.shared
    private var cancellables = Set<AnyCancellable>()
    
    init() {
        loadDashboardData()
    }
    
    /**
     * Charger les données du dashboard
     */
    func loadDashboardData(year: Int? = nil, month: Int? = nil) {
        isLoading = true
        error = nil
        
        // Charger les earnings
        paymentService.getCoachEarnings(year: year, month: month)
            .receive(on: DispatchQueue.main)
            .sink(
                receiveCompletion: { [weak self] completion in
                    self?.isLoading = false
                    if case .failure(let error) = completion {
                        self?.error = error.localizedDescription
                        print("❌ Error loading earnings: \(error)")
                    }
                },
                receiveValue: { [weak self] earnings in
                    self?.totalEarnings = earnings.totalEarnings
                    
                    // Convertir les earnings en dictionnaire
                    var earningsMap: [String: Double] = [:]
                    for earning in earnings.earnings {
                        earningsMap[earning.date] = earning.amount
                    }
                    self?.earningsByDate = earningsMap
                    
                    // Charger le solde disponible
                    self?.loadAvailableBalance()
                }
            )
            .store(in: &cancellables)
    }
    
    /**
     * Charger le solde disponible
     */
    private func loadAvailableBalance() {
        paymentService.getAvailableBalance()
            .receive(on: DispatchQueue.main)
            .sink(
                receiveCompletion: { [weak self] completion in
                    if case .failure(let error) = completion {
                        print("⚠️ Error loading balance: \(error)")
                        // Utiliser le total earnings comme fallback
                        self?.availableBalance = self?.totalEarnings ?? 0.0
                    }
                },
                receiveValue: { [weak self] balance in
                    self?.availableBalance = balance.availableBalance
                    print("✅ Available balance loaded: \(balance.availableBalance)")
                }
            )
            .store(in: &cancellables)
    }
    
    /**
     * Demander un retrait
     */
    func requestWithdraw(amount: Double, bankAccount: String?) {
        isWithdrawing = true
        error = nil
        withdrawMessage = nil
        
        paymentService.requestWithdraw(amount: amount, bankAccount: bankAccount)
            .receive(on: DispatchQueue.main)
            .sink(
                receiveCompletion: { [weak self] completion in
                    self?.isWithdrawing = false
                    if case .failure(let error) = completion {
                        self?.error = self?.parseError(error) ?? error.localizedDescription
                        print("❌ Error requesting withdraw: \(error)")
                    }
                },
                receiveValue: { [weak self] response in
                    let successMessage = response.message 
                        ?? response.error 
                        ?? (response.success == true ? "Withdrawal request submitted successfully" : nil)
                        ?? "Withdrawal request processed"
                    
                    self?.withdrawMessage = successMessage
                    
                    // Mettre à jour immédiatement le solde disponible
                    let withdrawnAmount = response.amount ?? amount
                    self?.availableBalance = max(0, (self?.availableBalance ?? 0) - withdrawnAmount)
                    
                    print("✅ Withdraw request successful: \(successMessage)")
                    print("💰 Updated balance: \(self?.availableBalance ?? 0)")
                }
            )
            .store(in: &cancellables)
    }
    
    /**
     * Parser les erreurs du backend
     */
    private func parseError(_ error: Error) -> String? {
        if let withdrawError = error as? WithdrawError {
            return withdrawError.errorDescription
        }
        
        // Essayer de parser les erreurs HTTP
        if let urlError = error as? URLError {
            switch urlError.code {
            case .notConnectedToInternet:
                return "No internet connection"
            case .timedOut:
                return "Request timed out"
            default:
                return "Network error: \(urlError.localizedDescription)"
            }
        }
        
        return nil
    }
    
    /**
     * Réinitialiser le message de retrait
     */
    func clearWithdrawMessage() {
        withdrawMessage = nil
    }
}
```

### 6. Views

#### CoachDashboardView.swift

```swift
import SwiftUI

struct CoachDashboardView: View {
    @StateObject private var viewModel = CoachDashboardViewModel()
    @State private var showWithdrawDialog = false
    
    var body: some View {
        ZStack {
            Color(red: 0.95, green: 0.90, blue: 0.98) // Light purple background
                .ignoresSafeArea()
            
            VStack(spacing: 0) {
                // Header
                HeaderSection(onBack: {})
                
                // Total Earnings Card
                TotalEarningsCard(
                    totalEarnings: String(format: "%.2f", viewModel.availableBalance),
                    onWithdrawClick: { showWithdrawDialog = true }
                )
                .padding(.horizontal, 16)
                .padding(.vertical, 12)
                
                // Tabs
                TabSection(
                    selectedTab: 0,
                    onTabSelected: { _ in }
                )
                .padding(.horizontal, 16)
                .padding(.vertical, 4)
                
                // Content
                IncomeTabContent(
                    earningsByDate: viewModel.earningsByDate,
                    totalEarnings: viewModel.availableBalance,
                    isLoading: viewModel.isLoading,
                    onRefresh: { year, month in
                        viewModel.loadDashboardData(year: year, month: month)
                    }
                )
            }
        }
        .sheet(isPresented: $showWithdrawDialog) {
            WithdrawDialogView(
                totalEarnings: viewModel.availableBalance,
                isWithdrawing: viewModel.isWithdrawing,
                error: viewModel.error,
                successMessage: viewModel.withdrawMessage,
                onDismiss: {
                    showWithdrawDialog = false
                    viewModel.clearWithdrawMessage()
                },
                onWithdraw: { amount, bankAccount in
                    viewModel.requestWithdraw(amount: amount, bankAccount: bankAccount)
                }
            )
        }
    }
}

// MARK: - Header Section

struct HeaderSection: View {
    let onBack: () -> Void
    
    var body: some View {
        HStack {
            Button(action: onBack) {
                Image(systemName: "arrow.left")
                    .foregroundColor(.black)
                    .font(.system(size: 20))
            }
            
            Spacer()
            
            Text("Coach Dashboard")
                .font(.system(size: 20, weight: .bold))
                .foregroundColor(.black)
            
            Spacer()
            
            // Balance the back button
            Color.clear
                .frame(width: 44, height: 44)
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 12)
        .background(Color(red: 0.95, green: 0.90, blue: 0.98))
    }
}

// MARK: - Total Earnings Card

struct TotalEarningsCard: View {
    let totalEarnings: String
    let onWithdrawClick: () -> Void
    
    var body: some View {
        HStack {
            // Dollar icon
            ZStack {
                Circle()
                    .fill(Color(red: 0.4, green: 0.73, blue: 0.42)) // Lighter green
                    .frame(width: 56, height: 56)
                
                Text("$")
                    .font(.system(size: 28, weight: .bold))
                    .foregroundColor(.white)
            }
            
            // Text
            VStack(alignment: .center, spacing: 4) {
                Text("Total Earnings")
                    .font(.system(size: 14))
                    .foregroundColor(.white.opacity(0.9))
                
                Text(totalEarnings)
                    .font(.system(size: 32, weight: .bold))
                    .foregroundColor(.white)
            }
            .frame(maxWidth: .infinity)
            
            // Withdraw Button
            Button(action: onWithdrawClick) {
                ZStack {
                    Circle()
                        .fill(Color(red: 0.4, green: 0.73, blue: 0.42))
                        .frame(width: 48, height: 48)
                    
                    Image(systemName: "dollarsign.circle.fill")
                        .foregroundColor(.white)
                        .font(.system(size: 24))
                }
            }
        }
        .padding(20)
        .background(Color(red: 0.3, green: 0.69, blue: 0.31)) // Green color
        .cornerRadius(20)
        .shadow(color: .black.opacity(0.1), radius: 4, x: 0, y: 2)
    }
}

// MARK: - Tab Section

struct TabSection: View {
    @State var selectedTab: Int
    let onTabSelected: (Int) -> Void
    
    var body: some View {
        HStack(spacing: 8) {
            TabButton(
                text: "Income",
                isSelected: selectedTab == 0,
                onClick: { onTabSelected(0) }
            )
            
            TabButton(
                text: "Feedback",
                isSelected: selectedTab == 1,
                onClick: { onTabSelected(1) }
            )
        }
    }
}

struct TabButton: View {
    let text: String
    let isSelected: Bool
    let onClick: () -> Void
    
    var body: some View {
        Button(action: onClick) {
            Text(text)
                .font(.system(size: 15, weight: isSelected ? .semibold : .regular))
                .foregroundColor(isSelected ? Color(red: 0.55, green: 0.36, blue: 0.97) : Color.gray)
                .frame(maxWidth: .infinity)
                .padding(.vertical, 14)
                .background(isSelected ? Color.white : Color.clear)
                .cornerRadius(12)
                .shadow(color: isSelected ? .black.opacity(0.1) : .clear, radius: 2, x: 0, y: 1)
        }
    }
}

// MARK: - Income Tab Content

struct IncomeTabContent: View {
    let earningsByDate: [String: Double]
    let totalEarnings: Double
    let isLoading: Bool
    let onRefresh: (Int?, Int?) -> Void
    
    var body: some View {
        if isLoading && earningsByDate.isEmpty {
            ProgressView()
                .frame(maxWidth: .infinity, maxHeight: .infinity)
        } else {
            ScrollView {
                VStack(spacing: 16) {
                    // Calendar Card
                    CalendarCard(
                        earningsByDate: earningsByDate,
                        totalEarnings: totalEarnings,
                        onRefresh: onRefresh
                    )
                    .padding(.horizontal, 16)
                    .padding(.vertical, 8)
                }
            }
            .background(Color(red: 0.95, green: 0.90, blue: 0.98))
        }
    }
}

// MARK: - Calendar Card (Simplified)

struct CalendarCard: View {
    let earningsByDate: [String: Double]
    let totalEarnings: Double
    let onRefresh: (Int?, Int?) -> Void
    
    var body: some View {
        VStack(alignment: .leading, spacing: 20) {
            Text("December 2025")
                .font(.system(size: 18, weight: .bold))
                .foregroundColor(.black)
            
            // Calendar grid (simplified)
            Text("Calendar view implementation")
                .font(.system(size: 14))
                .foregroundColor(.gray)
            
            // Footer
            HStack {
                Text("Days with earnings")
                    .font(.system(size: 13, weight: .medium))
                    .foregroundColor(.black)
                
                Spacer()
                
                Text("Total: $\(Int(totalEarnings))")
                    .font(.system(size: 15, weight: .bold))
                    .foregroundColor(.black)
            }
        }
        .padding(20)
        .background(Color.white)
        .cornerRadius(20)
        .shadow(color: .black.opacity(0.1), radius: 2, x: 0, y: 1)
    }
}
```

#### WithdrawDialogView.swift

```swift
import SwiftUI

struct WithdrawDialogView: View {
    let totalEarnings: Double
    @State var isWithdrawing: Bool
    let error: String?
    let successMessage: String?
    let onDismiss: () -> Void
    let onWithdraw: (Double, String?) -> Void
    
    @State private var amountText = ""
    @State private var bankAccountText = ""
    @State private var showBankAccountField = false
    @State private var isEditingBankAccount = false
    
    @StateObject private var bankAccountStore = BankAccountStore.shared
    
    var isValidAmount: Bool {
        let amount = Double(amountText) ?? 0.0
        return amount > 0 && amount <= totalEarnings
    }
    
    var isValidBankAccount: Bool {
        return !bankAccountText.isEmpty && bankAccountText.count >= 10
    }
    
    var body: some View {
        ZStack {
            Color.black.opacity(0.3)
                .ignoresSafeArea()
                .onTapGesture {
                    if !isWithdrawing {
                        onDismiss()
                    }
                }
            
            VStack(spacing: 0) {
                ScrollView {
                    VStack(spacing: 24) {
                        // Header
                        HeaderSection(totalEarnings: totalEarnings)
                        
                        Divider()
                            .background(Color.gray.opacity(0.3))
                        
                        // Balance Card
                        BalanceCard(totalEarnings: totalEarnings)
                        
                        // Amount Input
                        AmountInputSection(
                            amountText: $amountText,
                            isValidAmount: isValidAmount,
                            isWithdrawing: isWithdrawing,
                            onWithdrawAll: {
                                amountText = String(format: "%.2f", totalEarnings)
                            }
                        )
                        
                        // Bank Account Input
                        BankAccountSection(
                            bankAccountText: $bankAccountText,
                            showBankAccountField: $showBankAccountField,
                            isEditingBankAccount: $isEditingBankAccount,
                            isValidBankAccount: isValidBankAccount,
                            isWithdrawing: isWithdrawing,
                            onSaveBankAccount: {
                                bankAccountStore.saveBankAccount(bankAccountText)
                                isEditingBankAccount = false
                                showBankAccountField = false
                            }
                        )
                        
                        // Error Message
                        if let error = error {
                            ErrorMessageView(message: error)
                        }
                        
                        // Success Message
                        if let successMessage = successMessage {
                            SuccessMessageView(message: successMessage)
                        }
                    }
                    .padding(28)
                }
                
                // Buttons
                ButtonsSection(
                    isValidAmount: isValidAmount,
                    isValidBankAccount: isValidBankAccount,
                    isWithdrawing: isWithdrawing,
                    onCancel: onDismiss,
                    onWithdraw: {
                        let amount = Double(amountText) ?? 0.0
                        if amount > 0 && amount <= totalEarnings {
                            bankAccountStore.saveBankAccount(bankAccountText)
                            onWithdraw(amount, bankAccountText.isEmpty ? nil : bankAccountText)
                        }
                    }
                )
                .padding(28)
            }
            .background(Color.white)
            .cornerRadius(28)
            .padding(20)
            .shadow(color: .black.opacity(0.2), radius: 8, x: 0, y: 4)
        }
        .onAppear {
            bankAccountText = bankAccountStore.getBankAccount() ?? ""
            showBankAccountField = bankAccountText.isEmpty
        }
        .onChange(of: successMessage) { message in
            if message != nil {
                DispatchQueue.main.asyncAfter(deadline: .now() + 2) {
                    onDismiss()
                }
            }
        }
    }
}

// MARK: - Header Section

struct HeaderSection: View {
    let totalEarnings: Double
    
    var body: some View {
        HStack(spacing: 16) {
            ZStack {
                Circle()
                    .fill(
                        LinearGradient(
                            colors: [
                                Color(red: 0.3, green: 0.69, blue: 0.31),
                                Color(red: 0.4, green: 0.73, blue: 0.42)
                            ],
                            startPoint: .topLeading,
                            endPoint: .bottomTrailing
                        )
                    )
                    .frame(width: 56, height: 56)
                
                Image(systemName: "wallet.pass.fill")
                    .foregroundColor(.white)
                    .font(.system(size: 28))
            }
            
            VStack(alignment: .leading, spacing: 4) {
                Text("Withdraw Funds")
                    .font(.system(size: 24, weight: .bold))
                    .foregroundColor(Color(red: 0.1, green: 0.1, blue: 0.18))
                
                Text("Available Balance: $\(String(format: "%.2f", totalEarnings))")
                    .font(.system(size: 15, weight: .medium))
                    .foregroundColor(.gray)
            }
            
            Spacer()
        }
    }
}

// MARK: - Balance Card

struct BalanceCard: View {
    let totalEarnings: Double
    
    var body: some View {
        HStack {
            VStack(alignment: .leading, spacing: 4) {
                Text("Available Balance")
                    .font(.system(size: 13, weight: .medium))
                    .foregroundColor(.gray)
                
                Text("$\(String(format: "%.2f", totalEarnings))")
                    .font(.system(size: 28, weight: .bold))
                    .foregroundColor(Color(red: 0.02, green: 0.59, blue: 0.41))
            }
            
            Spacer()
            
            Image(systemName: "dollarsign.circle.fill")
                .foregroundColor(Color(red: 0.02, green: 0.59, blue: 0.41))
                .font(.system(size: 32))
        }
        .padding(16)
        .background(Color(red: 0.94, green: 0.99, blue: 0.96))
        .overlay(
            RoundedRectangle(cornerRadius: 16)
                .stroke(Color(red: 0.82, green: 0.98, blue: 0.90), lineWidth: 1)
        )
        .cornerRadius(16)
    }
}

// MARK: - Amount Input Section

struct AmountInputSection: View {
    @Binding var amountText: String
    let isValidAmount: Bool
    let isWithdrawing: Bool
    let onWithdrawAll: () -> Void
    
    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text("Withdraw Amount")
                .font(.system(size: 15, weight: .semibold))
                .foregroundColor(Color(red: 0.1, green: 0.1, blue: 0.18))
            
            HStack {
                Text("$")
                    .font(.system(size: 20, weight: .bold))
                    .foregroundColor(.gray)
                    .padding(.leading, 16)
                
                TextField("0.00", text: $amountText)
                    .keyboardType(.decimalPad)
                    .font(.system(size: 18, weight: .semibold))
                    .disabled(isWithdrawing)
                    .onChange(of: amountText) { newValue in
                        // Ne permettre que les nombres et un point décimal
                        let filtered = newValue.filter { "0123456789.".contains($0) }
                        if filtered != newValue {
                            amountText = filtered
                        }
                    }
            }
            .padding()
            .background(Color.white)
            .overlay(
                RoundedRectangle(cornerRadius: 12)
                    .stroke(isValidAmount ? Color(red: 0.3, green: 0.69, blue: 0.31) : Color.gray.opacity(0.3), lineWidth: 1)
            )
            .cornerRadius(12)
            
            // Withdraw All Button
            Button(action: onWithdrawAll) {
                Text("Withdraw All")
                    .font(.system(size: 15, weight: .semibold))
                    .foregroundColor(Color(red: 0.3, green: 0.69, blue: 0.31))
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 12)
                    .overlay(
                        RoundedRectangle(cornerRadius: 12)
                            .stroke(Color(red: 0.3, green: 0.69, blue: 0.31), lineWidth: 1)
                    )
            }
            .disabled(isWithdrawing)
        }
    }
}

// MARK: - Bank Account Section

struct BankAccountSection: View {
    @Binding var bankAccountText: String
    @Binding var showBankAccountField: Bool
    @Binding var isEditingBankAccount: Bool
    let isValidBankAccount: Bool
    let isWithdrawing: Bool
    let onSaveBankAccount: () -> Void
    
    @StateObject private var bankAccountStore = BankAccountStore.shared
    
    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text("Bank Account")
                .font(.system(size: 15, weight: .semibold))
                .foregroundColor(Color(red: 0.1, green: 0.1, blue: 0.18))
            
            if showBankAccountField || isEditingBankAccount {
                HStack {
                    TextField("Enter bank account", text: $bankAccountText)
                        .keyboardType(.numberPad)
                        .font(.system(size: 18, weight: .semibold))
                        .disabled(isWithdrawing)
                    
                    if isEditingBankAccount {
                        Button(action: onSaveBankAccount) {
                            Image(systemName: "checkmark.circle.fill")
                                .foregroundColor(isValidBankAccount ? Color(red: 0.3, green: 0.69, blue: 0.31) : .gray)
                                .font(.system(size: 24))
                        }
                        .disabled(isWithdrawing || !isValidBankAccount)
                    }
                }
                .padding()
                .background(Color.white)
                .overlay(
                    RoundedRectangle(cornerRadius: 12)
                        .stroke(isValidBankAccount ? Color(red: 0.3, green: 0.69, blue: 0.31) : Color.gray.opacity(0.3), lineWidth: 1)
                )
                .cornerRadius(12)
                
                if !bankAccountText.isEmpty && !isValidBankAccount {
                    Text("Bank account must be at least 10 characters")
                        .font(.system(size: 12))
                        .foregroundColor(.red)
                }
            } else if bankAccountStore.hasBankAccount() {
                // Afficher le compte bancaire sauvegardé
                HStack {
                    Image(systemName: "building.columns.fill")
                        .foregroundColor(Color(red: 0.3, green: 0.69, blue: 0.31))
                        .font(.system(size: 20))
                    
                    Text(bankAccountText)
                        .font(.system(size: 15, weight: .medium))
                        .foregroundColor(Color(red: 0.1, green: 0.1, blue: 0.18))
                    
                    Spacer()
                    
                    Button(action: { isEditingBankAccount = true }) {
                        Image(systemName: "pencil")
                            .foregroundColor(.gray)
                            .font(.system(size: 20))
                    }
                    .disabled(isWithdrawing)
                }
                .padding(16)
                .background(Color(red: 0.94, green: 0.99, blue: 0.96))
                .overlay(
                    RoundedRectangle(cornerRadius: 12)
                        .stroke(Color(red: 0.82, green: 0.98, blue: 0.90), lineWidth: 1)
                )
                .cornerRadius(12)
            } else {
                // Aucun compte bancaire sauvegardé
                Button(action: { showBankAccountField = true }) {
                    HStack {
                        Image(systemName: "building.columns.fill")
                            .foregroundColor(Color(red: 0.3, green: 0.69, blue: 0.31))
                            .font(.system(size: 20))
                        
                        Text("Add Bank Account")
                            .font(.system(size: 15, weight: .medium))
                            .foregroundColor(Color(red: 0.3, green: 0.69, blue: 0.31))
                        
                        Spacer()
                    }
                    .padding(16)
                    .background(Color(red: 0.94, green: 0.99, blue: 0.96))
                    .overlay(
                        RoundedRectangle(cornerRadius: 12)
                            .stroke(Color(red: 0.82, green: 0.98, blue: 0.90), lineWidth: 1)
                    )
                    .cornerRadius(12)
                }
            }
        }
    }
}

// MARK: - Error Message View

struct ErrorMessageView: View {
    let message: String
    
    var body: some View {
        HStack(spacing: 12) {
            Image(systemName: "exclamationmark.triangle.fill")
                .foregroundColor(.red)
                .font(.system(size: 20))
            
            Text(message)
                .font(.system(size: 13, weight: .medium))
                .foregroundColor(.red)
                .frame(maxWidth: .infinity, alignment: .leading)
        }
        .padding(16)
        .background(Color(red: 0.99, green: 0.95, blue: 0.95))
        .overlay(
            RoundedRectangle(cornerRadius: 12)
                .stroke(Color(red: 0.99, green: 0.88, blue: 0.88), lineWidth: 1)
        )
        .cornerRadius(12)
    }
}

// MARK: - Success Message View

struct SuccessMessageView: View {
    let message: String
    
    var body: some View {
        HStack(spacing: 12) {
            Image(systemName: "checkmark.circle.fill")
                .foregroundColor(Color(red: 0.02, green: 0.59, blue: 0.41))
                .font(.system(size: 20))
            
            Text(message)
                .font(.system(size: 13, weight: .medium))
                .foregroundColor(Color(red: 0.02, green: 0.59, blue: 0.41))
                .frame(maxWidth: .infinity, alignment: .leading)
        }
        .padding(16)
        .background(Color(red: 0.94, green: 0.99, blue: 0.96))
        .overlay(
            RoundedRectangle(cornerRadius: 12)
                .stroke(Color(red: 0.82, green: 0.98, blue: 0.90), lineWidth: 1)
        )
        .cornerRadius(12)
    }
}

// MARK: - Buttons Section

struct ButtonsSection: View {
    let isValidAmount: Bool
    let isValidBankAccount: Bool
    let isWithdrawing: Bool
    let onCancel: () -> Void
    let onWithdraw: () -> Void
    
    var body: some View {
        HStack(spacing: 12) {
            Button(action: onCancel) {
                Text("Cancel")
                    .font(.system(size: 16, weight: .semibold))
                    .foregroundColor(.gray)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 16)
                    .overlay(
                        RoundedRectangle(cornerRadius: 14)
                            .stroke(Color.gray.opacity(0.3), lineWidth: 1.5)
                    )
            }
            .disabled(isWithdrawing)
            
            Button(action: onWithdraw) {
                HStack {
                    if isWithdrawing {
                        ProgressView()
                            .progressViewStyle(CircularProgressViewStyle(tint: .white))
                            .scaleEffect(0.8)
                    }
                    
                    Text(isWithdrawing ? "Processing..." : "Withdraw")
                        .font(.system(size: 16, weight: .semibold))
                        .foregroundColor(.white)
                }
                .frame(maxWidth: .infinity)
                .padding(.vertical, 16)
                .background(
                    (isValidAmount && isValidBankAccount && !isWithdrawing) 
                        ? Color(red: 0.3, green: 0.69, blue: 0.31) 
                        : Color.gray.opacity(0.3)
                )
                .cornerRadius(14)
                .shadow(
                    color: (isValidAmount && isValidBankAccount && !isWithdrawing) 
                        ? Color.black.opacity(0.2) 
                        : .clear,
                    radius: 4,
                    x: 0,
                    y: 2
                )
            }
            .disabled(!isValidAmount || !isValidBankAccount || isWithdrawing)
        }
    }
}
```

---

## 🧪 Tests

### Test Backend

```bash
# 1. Récupérer le solde initial
curl -X GET "https://apinest-production.up.railway.app/payments/coach/withdraw/balance" \
  -H "Authorization: Bearer YOUR_TOKEN"

# 2. Effectuer un retrait
curl -X POST "https://apinest-production.up.railway.app/payments/coach/withdraw" \
  -H "Authorization: Bearer YOUR_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "amount": 300.00,
    "bankAccount": "42424242424"
  }'

# 3. Vérifier que le solde a diminué
curl -X GET "https://apinest-production.up.railway.app/payments/coach/withdraw/balance" \
  -H "Authorization: Bearer YOUR_TOKEN"
```

### Test iOS

1. **Tester le chargement du solde**
   - Ouvrir l'écran Coach Dashboard
   - Vérifier que le solde disponible s'affiche correctement

2. **Tester un retrait**
   - Cliquer sur le bouton "Withdraw"
   - Entrer un montant valide
   - Ajouter un compte bancaire
   - Cliquer sur "Withdraw"
   - Vérifier que le solde diminue immédiatement

3. **Tester les erreurs**
   - Essayer de retirer plus que le solde disponible
   - Essayer de retirer sans compte bancaire
   - Vérifier que les messages d'erreur s'affichent correctement

---

## 🔍 Dépannage

### Problème : Le solde ne diminue pas après un retrait

**Solution :**
1. Vérifier que le backend inclut les retraits "pending" dans le calcul du solde
2. Vérifier que le ViewModel met à jour le solde immédiatement côté client
3. Vérifier les logs du backend pour voir si le retrait est bien créé

### Problème : Erreur 400 Bad Request

**Solution :**
1. Vérifier que le montant est valide (>= 0.01)
2. Vérifier que le compte bancaire a au moins 10 caractères
3. Vérifier que le `paymentMethod` ne dépasse pas 50 caractères

### Problème : Erreur 401 Unauthorized

**Solution :**
1. Vérifier que le token JWT est valide
2. Vérifier que le token est bien envoyé dans l'en-tête Authorization
3. Vérifier que l'utilisateur est bien un coach

---

## ✅ Checklist d'Implémentation

### Backend
- [ ] Créer le schéma `Withdraw` dans MongoDB
- [ ] Créer le DTO `CreateWithdrawDto`
- [ ] Implémenter `getAvailableBalance()` avec retraits "pending"
- [ ] Implémenter `createWithdraw()` dans le service
- [ ] Ajouter les endpoints dans le controller
- [ ] Tester les endpoints avec Postman/cURL

### Frontend iOS
- [ ] Créer les modèles (WithdrawRequest, WithdrawResponse, etc.)
- [ ] Implémenter `PaymentService`
- [ ] Implémenter `BankAccountStore`
- [ ] Créer `CoachDashboardViewModel`
- [ ] Créer `CoachDashboardView`
- [ ] Créer `WithdrawDialogView`
- [ ] Tester l'interface utilisateur
- [ ] Tester l'intégration API

---

## 📚 Ressources

- [SwiftUI Documentation](https://developer.apple.com/documentation/swiftui)
- [Combine Framework](https://developer.apple.com/documentation/combine)
- [NestJS Documentation](https://docs.nestjs.com/)
- [MongoDB Schema](https://mongoosejs.com/docs/guide.html)

---

## 🎉 Résultat Final

Après l'implémentation complète, vous aurez :

1. **Backend fonctionnel** : API pour gérer les retraits avec mise à jour immédiate du solde
2. **Interface iOS moderne** : Interface utilisateur professionnelle avec SwiftUI
3. **Gestion du solde en temps réel** : Le solde diminue immédiatement après chaque retrait
4. **Sécurité** : Validation côté client et serveur, authentification JWT

Le système est maintenant prêt pour la production ! 🚀


