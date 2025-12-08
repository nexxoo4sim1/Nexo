# 📱 Guide iOS : Page Premium/Abonnement (Swift + SwiftUI)

## 📋 Vue d'ensemble

Ce guide explique comment implémenter la page premium/abonnement dans une application iOS avec Swift et SwiftUI, similaire à l'implémentation Android existante.

---

## 🏗️ Architecture

### Structure des fichiers

```
NexoFitness/
├── Models/
│   ├── SubscriptionModels.swift
│   └── SubscriptionPlan.swift
├── ViewModels/
│   └── SubscriptionViewModel.swift
├── Views/
│   ├── PremiumSubscriptionView.swift
│   ├── Components/
│   │   ├── PlanCardView.swift
│   │   ├── CurrentPlanCardView.swift
│   │   ├── HeroSectionView.swift
│   │   └── FeatureComparisonView.swift
├── Services/
│   ├── SubscriptionService.swift
│   └── StripeService.swift
└── Network/
    └── SubscriptionAPI.swift
```

---

## 📦 Étape 1 : Modèles de données

### `Models/SubscriptionModels.swift`

```swift
import Foundation

// MARK: - Subscription Response
struct SubscriptionResponse: Codable {
    let id: String
    let userId: String
    let type: String
    let status: String
    let startDate: String
    let endDate: String?
    let nextBillingDate: String?
    let activitiesUsedThisMonth: Int
    let activitiesLimit: Int
    let activitiesRemaining: Int
    let freeActivitiesRemaining: Int
    let isCoachVerified: Bool
    let monthlyPrice: Double
    let currency: String
    let features: SubscriptionFeatures
}

// MARK: - Subscription Features
struct SubscriptionFeatures: Codable {
    let maxActivitiesPerMonth: Int
    let unlimitedActivities: Bool
    let prioritySupport: Bool
    let advancedAnalytics: Bool
    let customBranding: Bool
    let apiAccess: Bool
    let featuredListing: Bool?
}

// MARK: - Subscription Plan
struct SubscriptionPlan: Codable, Identifiable {
    let id: String
    let name: String
    let type: String
    let price: Double
    let currency: String
    let interval: String
    let activitiesLimit: Int
    let features: SubscriptionFeatures
    let popular: Bool?
    let stripePriceId: String
    
    var displayPrice: String {
        if price == 0 {
            return "FREE"
        }
        return "\(Int(price))€/month"
    }
    
    var activitiesLimitText: String {
        if activitiesLimit == -1 {
            return "Unlimited activities"
        } else if activitiesLimit == 1 {
            return "1 free activity"
        } else {
            return "\(activitiesLimit) activities/month"
        }
    }
}

// MARK: - Subscription Plans Response
struct SubscriptionPlansResponse: Codable {
    let plans: [SubscriptionPlan]
    let currentPlan: SubscriptionResponse?
}

// MARK: - Check Limit Response
struct CheckLimitResponse: Codable {
    let canCreate: Bool
    let activitiesUsed: Int
    let activitiesLimit: Int
    let activitiesRemaining: Int
    let subscriptionType: String
    let freeActivitiesRemaining: Int
    let message: String?
}

// MARK: - Initialize Payment Request
struct InitializePaymentRequest: Codable {
    let planType: String
}

// MARK: - Initialize Payment Response
struct InitializePaymentResponse: Codable {
    let clientSecret: String
    let setupIntentId: String
}

// MARK: - Create Subscription Request
struct CreateSubscriptionRequest: Codable {
    let type: String
    let paymentMethodId: String?
    let setupIntentId: String?
}

// MARK: - Message Response
struct MessageResponse: Codable {
    let message: String
}
```

---

## 🌐 Étape 2 : Service API

### `Network/SubscriptionAPI.swift`

```swift
import Foundation
import Combine

class SubscriptionAPI {
    static let shared = SubscriptionAPI()
    private let baseURL = "https://apinest-production.up.railway.app"
    
    private init() {}
    
    // MARK: - Get Available Plans
    func getAvailablePlans() async throws -> SubscriptionPlansResponse {
        guard let token = UserSession.shared.token else {
            throw APIError.unauthorized
        }
        
        let url = URL(string: "\(baseURL)/subscriptions/plans")!
        var request = URLRequest(url: url)
        request.httpMethod = "GET"
        request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        
        let (data, response) = try await URLSession.shared.data(for: request)
        
        guard let httpResponse = response as? HTTPURLResponse else {
            throw APIError.invalidResponse
        }
        
        guard (200...299).contains(httpResponse.statusCode) else {
            throw APIError.httpError(httpResponse.statusCode)
        }
        
        let decoder = JSONDecoder()
        return try decoder.decode(SubscriptionPlansResponse.self, from: data)
    }
    
    // MARK: - Get Current Subscription
    func getCurrentSubscription() async throws -> SubscriptionResponse {
        guard let token = UserSession.shared.token else {
            throw APIError.unauthorized
        }
        
        let url = URL(string: "\(baseURL)/subscriptions/me")!
        var request = URLRequest(url: url)
        request.httpMethod = "GET"
        request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        
        let (data, response) = try await URLSession.shared.data(for: request)
        
        guard let httpResponse = response as? HTTPURLResponse else {
            throw APIError.invalidResponse
        }
        
        guard (200...299).contains(httpResponse.statusCode) else {
            throw APIError.httpError(httpResponse.statusCode)
        }
        
        let decoder = JSONDecoder()
        return try decoder.decode(SubscriptionResponse.self, from: data)
    }
    
    // MARK: - Check Activity Limit
    func checkActivityLimit() async throws -> CheckLimitResponse {
        guard let token = UserSession.shared.token else {
            throw APIError.unauthorized
        }
        
        let url = URL(string: "\(baseURL)/subscriptions/check-limit")!
        var request = URLRequest(url: url)
        request.httpMethod = "GET"
        request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        
        let (data, response) = try await URLSession.shared.data(for: request)
        
        guard let httpResponse = response as? HTTPURLResponse else {
            throw APIError.invalidResponse
        }
        
        guard (200...299).contains(httpResponse.statusCode) else {
            throw APIError.httpError(httpResponse.statusCode)
        }
        
        let decoder = JSONDecoder()
        return try decoder.decode(CheckLimitResponse.self, from: data)
    }
    
    // MARK: - Initialize Payment
    func initializePayment(planType: String) async throws -> InitializePaymentResponse {
        guard let token = UserSession.shared.token else {
            throw APIError.unauthorized
        }
        
        let url = URL(string: "\(baseURL)/subscriptions/initialize-payment")!
        var request = URLRequest(url: url)
        request.httpMethod = "POST"
        request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        
        let body = InitializePaymentRequest(planType: planType)
        request.httpBody = try JSONEncoder().encode(body)
        
        let (data, response) = try await URLSession.shared.data(for: request)
        
        guard let httpResponse = response as? HTTPURLResponse else {
            throw APIError.invalidResponse
        }
        
        guard (200...299).contains(httpResponse.statusCode) else {
            throw APIError.httpError(httpResponse.statusCode)
        }
        
        let decoder = JSONDecoder()
        return try decoder.decode(InitializePaymentResponse.self, from: data)
    }
    
    // MARK: - Create Subscription
    func createSubscription(
        type: String,
        paymentMethodId: String? = nil,
        setupIntentId: String? = nil
    ) async throws -> SubscriptionResponse {
        guard let token = UserSession.shared.token else {
            throw APIError.unauthorized
        }
        
        let url = URL(string: "\(baseURL)/subscriptions")!
        var request = URLRequest(url: url)
        request.httpMethod = "POST"
        request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        
        let body = CreateSubscriptionRequest(
            type: type,
            paymentMethodId: paymentMethodId,
            setupIntentId: setupIntentId
        )
        request.httpBody = try JSONEncoder().encode(body)
        
        let (data, response) = try await URLSession.shared.data(for: request)
        
        guard let httpResponse = response as? HTTPURLResponse else {
            throw APIError.invalidResponse
        }
        
        guard (200...299).contains(httpResponse.statusCode) else {
            throw APIError.httpError(httpResponse.statusCode)
        }
        
        let decoder = JSONDecoder()
        return try decoder.decode(SubscriptionResponse.self, from: data)
    }
}

// MARK: - API Errors
enum APIError: Error {
    case unauthorized
    case invalidResponse
    case httpError(Int)
    case decodingError
    case networkError
}
```

---

## 🎯 Étape 3 : ViewModel

### `ViewModels/SubscriptionViewModel.swift`

```swift
import Foundation
import Combine

@MainActor
class SubscriptionViewModel: ObservableObject {
    @Published var isLoading = false
    @Published var plans: [SubscriptionPlan] = []
    @Published var currentPlan: SubscriptionResponse?
    @Published var error: String?
    @Published var isSubscribing = false
    @Published var subscriptionSuccess = false
    
    // Stripe Payment fields
    @Published var isInitializingPayment = false
    @Published var clientSecret: String?
    @Published var setupIntentId: String?
    @Published var selectedPlanType: String?
    
    private let api = SubscriptionAPI.shared
    
    // MARK: - Load Plans
    func loadPlans() async {
        isLoading = true
        error = nil
        
        do {
            let response = try await api.getAvailablePlans()
            plans = response.plans
            currentPlan = response.currentPlan
        } catch {
            self.error = error.localizedDescription
        }
        
        isLoading = false
    }
    
    // MARK: - Load Current Subscription
    func loadCurrentSubscription() async {
        do {
            currentPlan = try await api.getCurrentSubscription()
        } catch {
            // Ignore error, currentPlan will remain nil
            print("Failed to load current subscription: \(error)")
        }
    }
    
    // MARK: - Initialize Payment
    func initializePayment(planType: String) async {
        isInitializingPayment = true
        error = nil
        selectedPlanType = planType
        
        do {
            let response = try await api.initializePayment(planType: planType)
            clientSecret = response.clientSecret
            setupIntentId = response.setupIntentId
        } catch {
            self.error = "Erreur lors de l'initialisation du paiement: \(error.localizedDescription)"
            resetPaymentState()
        }
        
        isInitializingPayment = false
    }
    
    // MARK: - Subscribe to Plan
    func subscribeToPlan(
        planType: String,
        paymentMethodId: String? = nil,
        setupIntentId: String? = nil
    ) async {
        isSubscribing = true
        error = nil
        
        do {
            let subscription = try await api.createSubscription(
                type: planType,
                paymentMethodId: paymentMethodId,
                setupIntentId: setupIntentId
            )
            
            currentPlan = subscription
            subscriptionSuccess = true
            resetPaymentState()
            
            // Reload plans to update UI
            await loadPlans()
        } catch {
            self.error = "Erreur lors de l'abonnement: \(error.localizedDescription)"
        }
        
        isSubscribing = false
    }
    
    // MARK: - Reset Payment State
    func resetPaymentState() {
        clientSecret = nil
        setupIntentId = nil
        selectedPlanType = nil
    }
    
    // MARK: - Clear Error
    func clearError() {
        error = nil
    }
    
    // MARK: - Clear Success
    func clearSuccess() {
        subscriptionSuccess = false
    }
}
```

---

## 🎨 Étape 4 : Vue principale

### `Views/PremiumSubscriptionView.swift`

```swift
import SwiftUI

struct PremiumSubscriptionView: View {
    @StateObject private var viewModel = SubscriptionViewModel()
    @Environment(\.dismiss) var dismiss
    
    @State private var showStripePayment = false
    
    var body: some View {
        ZStack {
            // Background Gradient
            LinearGradient(
                colors: [
                    Color(hex: "1A1A2E"),
                    Color(hex: "16213E"),
                    Color(hex: "0F3460")
                ],
                startPoint: .top,
                endPoint: .bottom
            )
            .ignoresSafeArea()
            
            if viewModel.isLoading {
                ProgressView()
                    .tint(.white)
            } else {
                ScrollView {
                    VStack(spacing: 20) {
                        // Hero Section
                        HeroSectionView(currentPlan: viewModel.currentPlan)
                        
                        // Current Plan Card
                        if let currentPlan = viewModel.currentPlan {
                            CurrentPlanCardView(plan: currentPlan)
                            
                            // Statistics Card
                            PremiumStatisticsCard(
                                activitiesUsed: currentPlan.activitiesUsedThisMonth,
                                activitiesLimit: currentPlan.activitiesLimit,
                                freeActivitiesRemaining: currentPlan.freeActivitiesRemaining,
                                subscriptionType: currentPlan.type
                            )
                        }
                        
                        // Plans Section
                        VStack(alignment: .leading, spacing: 16) {
                            Text("Choose Your Plan")
                                .font(.system(size: 24, weight: .bold))
                                .foregroundColor(.white)
                                .padding(.horizontal)
                            
                            ForEach(viewModel.plans) { plan in
                                PlanCardView(
                                    plan: plan,
                                    isCurrentPlan: viewModel.currentPlan?.type == plan.type,
                                    isLoading: viewModel.isSubscribing,
                                    onUpgrade: {
                                        handleUpgrade(planType: plan.type)
                                    }
                                )
                                .padding(.horizontal)
                            }
                        }
                        
                        // Features Comparison
                        FeatureComparisonView()
                            .padding(.horizontal)
                        
                        Spacer(minLength: 50)
                    }
                    .padding(.vertical)
                }
            }
        }
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .navigationBarLeading) {
                Button(action: { dismiss() }) {
                    Image(systemName: "arrow.left")
                        .foregroundColor(.white)
                }
            }
            ToolbarItem(placement: .principal) {
                Text("Premium Plans")
                    .font(.system(size: 20, weight: .bold))
                    .foregroundColor(.white)
            }
        }
        .task {
            await viewModel.loadPlans()
            await viewModel.loadCurrentSubscription()
        }
        .alert("Erreur", isPresented: .constant(viewModel.error != nil)) {
            Button("OK") {
                viewModel.clearError()
            }
        } message: {
            if let error = viewModel.error {
                Text(error)
            }
        }
        .alert("Succès!", isPresented: $viewModel.subscriptionSuccess) {
            Button("OK") {
                viewModel.clearSuccess()
            }
        } message: {
            Text("Votre abonnement a été activé avec succès!")
        }
        .sheet(isPresented: $showStripePayment) {
            if let clientSecret = viewModel.clientSecret {
                StripePaymentSheet(
                    clientSecret: clientSecret,
                    onPaymentCompleted: { setupIntentId in
                        Task {
                            await viewModel.subscribeToPlan(
                                planType: viewModel.selectedPlanType ?? "",
                                setupIntentId: setupIntentId
                            )
                        }
                        showStripePayment = false
                    },
                    onPaymentCanceled: {
                        viewModel.resetPaymentState()
                        showStripePayment = false
                    }
                )
            }
        }
        .onChange(of: viewModel.clientSecret) { newValue in
            if newValue != nil && !viewModel.isInitializingPayment {
                showStripePayment = true
            }
        }
    }
    
    // MARK: - Handle Upgrade
    private func handleUpgrade(planType: String) {
        if planType == "free" {
            // Plan gratuit, créer directement l'abonnement
            Task {
                await viewModel.subscribeToPlan(planType: planType)
            }
        } else {
            // Plan payant, initialiser le paiement Stripe
            Task {
                await viewModel.initializePayment(planType: planType)
            }
        }
    }
}

// MARK: - Color Extension
extension Color {
    init(hex: String) {
        let hex = hex.trimmingCharacters(in: CharacterSet.alphanumerics.inverted)
        var int: UInt64 = 0
        Scanner(string: hex).scanHexInt64(&int)
        let a, r, g, b: UInt64
        switch hex.count {
        case 3: // RGB (12-bit)
            (a, r, g, b) = (255, (int >> 8) * 17, (int >> 4 & 0xF) * 17, (int & 0xF) * 17)
        case 6: // RGB (24-bit)
            (a, r, g, b) = (255, int >> 16, int >> 8 & 0xFF, int & 0xFF)
        case 8: // ARGB (32-bit)
            (a, r, g, b) = (int >> 24, int >> 16 & 0xFF, int >> 8 & 0xFF, int & 0xFF)
        default:
            (a, r, g, b) = (255, 0, 0, 0)
        }
        self.init(
            .sRGB,
            red: Double(r) / 255,
            green: Double(g) / 255,
            blue: Double(b) / 255,
            opacity: Double(a) / 255
        )
    }
}
```

---

## 🎴 Étape 5 : Composants UI

### `Views/Components/HeroSectionView.swift`

```swift
import SwiftUI

struct HeroSectionView: View {
    let currentPlan: SubscriptionResponse?
    
    var body: some View {
        VStack(spacing: 16) {
            Image(systemName: "star.fill")
                .font(.system(size: 64))
                .foregroundColor(.yellow)
            
            Text("Unlock Your Potential")
                .font(.system(size: 28, weight: .bold))
                .foregroundColor(.white)
                .multilineTextAlignment(.center)
            
            Text("Create unlimited activities and grow your coaching business")
                .font(.system(size: 16))
                .foregroundColor(.white.opacity(0.8))
                .multilineTextAlignment(.center)
            
            if let currentPlan = currentPlan {
                Text("Current: \(currentPlan.type.replacingOccurrences(of: "_", with: " ").uppercased())")
                    .font(.system(size: 14, weight: .semibold))
                    .foregroundColor(.green)
            }
        }
        .padding(24)
        .frame(maxWidth: .infinity)
        .background(
            RoundedRectangle(cornerRadius: 24)
                .fill(Color.white.opacity(0.1))
                .shadow(color: .black.opacity(0.3), radius: 8, x: 0, y: 4)
        )
        .padding(.horizontal)
    }
}
```

### `Views/Components/CurrentPlanCardView.swift`

```swift
import SwiftUI

struct CurrentPlanCardView: View {
    let plan: SubscriptionResponse
    
    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Text("Current Plan")
                    .font(.system(size: 18, weight: .bold))
                    .foregroundColor(.white)
                
                Spacer()
                
                Text(plan.type.replacingOccurrences(of: "_", with: " ").uppercased())
                    .font(.system(size: 14, weight: .semibold))
                    .foregroundColor(.green)
            }
            
            let limitText = plan.activitiesLimit == -1 
                ? "Unlimited" 
                : "\(plan.activitiesUsedThisMonth)/\(plan.activitiesLimit)"
            
            Text("Activities this month: \(limitText)")
                .font(.system(size: 14))
                .foregroundColor(.white.opacity(0.8))
            
            if plan.freeActivitiesRemaining > 0 {
                Text("Free activities remaining: \(plan.freeActivitiesRemaining)")
                    .font(.system(size: 14, weight: .semibold))
                    .foregroundColor(.green)
            }
        }
        .padding(20)
        .frame(maxWidth: .infinity)
        .background(
            RoundedRectangle(cornerRadius: 20)
                .fill(Color.green.opacity(0.2))
                .overlay(
                    RoundedRectangle(cornerRadius: 20)
                        .stroke(Color.green, lineWidth: 2)
                )
        )
        .padding(.horizontal)
    }
}
```

### `Views/Components/PlanCardView.swift`

```swift
import SwiftUI

struct PlanCardView: View {
    let plan: SubscriptionPlan
    let isCurrentPlan: Bool
    let isLoading: Bool
    let onUpgrade: () -> Void
    
    private var gradientColors: [Color] {
        switch plan.type {
        case "free":
            return [Color(hex: "757575"), Color(hex: "9E9E9E")]
        case "premium_normal":
            return [Color(hex: "2196F3"), Color(hex: "1976D2")]
        case "premium_gold":
            return [Color(hex: "FFD700"), Color(hex: "FFC107")]
        case "premium_platinum":
            return [Color(hex: "9C27B0"), Color(hex: "7B1FA2")]
        default:
            return [Color(hex: "757575"), Color(hex: "9E9E9E")]
        }
    }
    
    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            // Popular Badge
            if plan.popular == true {
                HStack {
                    Spacer()
                    HStack(spacing: 4) {
                        Image(systemName: "star.fill")
                            .font(.system(size: 12))
                        Text("POPULAR")
                            .font(.system(size: 12, weight: .bold))
                    }
                    .foregroundColor(.black)
                    .padding(.horizontal, 12)
                    .padding(.vertical, 6)
                    .background(
                        RoundedRectangle(cornerRadius: 12)
                            .fill(Color.yellow)
                    )
                }
            }
            
            // Plan Name
            Text(plan.name)
                .font(.system(size: 28, weight: .bold))
                .foregroundColor(.white)
            
            // Price
            HStack(alignment: .bottom, spacing: 4) {
                Text(plan.displayPrice)
                    .font(.system(size: 36, weight: .bold))
                    .foregroundColor(.white)
            }
            
            Divider()
                .background(Color.white.opacity(0.3))
            
            // Activities Limit
            FeatureRow(
                icon: "checkmark.circle.fill",
                text: plan.activitiesLimitText,
                color: .white
            )
            
            // Features
            if plan.features.advancedAnalytics {
                FeatureRow(
                    icon: "chart.bar.fill",
                    text: "Advanced Analytics",
                    color: .white
                )
            }
            
            if plan.features.prioritySupport {
                FeatureRow(
                    icon: "person.fill",
                    text: "Priority Support",
                    color: .white
                )
            }
            
            if plan.features.customBranding {
                FeatureRow(
                    icon: "paintbrush.fill",
                    text: "Custom Branding",
                    color: .white
                )
            }
            
            if plan.features.featuredListing == true {
                FeatureRow(
                    icon: "star.fill",
                    text: "Featured Listing",
                    color: .white
                )
            }
            
            if plan.features.apiAccess {
                FeatureRow(
                    icon: "building.2.fill",
                    text: "White Label Solution",
                    color: .white
                )
            }
            
            // Upgrade Button
            Button(action: onUpgrade) {
                if isLoading {
                    ProgressView()
                        .tint(.black)
                } else {
                    Text(isCurrentPlan ? "Current Plan" : "Upgrade Now")
                        .font(.system(size: 16, weight: .bold))
                        .foregroundColor(isCurrentPlan ? .white.opacity(0.7) : .black)
                }
            }
            .frame(maxWidth: .infinity)
            .frame(height: 50)
            .background(
                RoundedRectangle(cornerRadius: 12)
                    .fill(isCurrentPlan ? Color.white.opacity(0.3) : Color.white)
            )
            .disabled(isCurrentPlan || isLoading)
        }
        .padding(24)
        .frame(maxWidth: .infinity)
        .background(
            RoundedRectangle(cornerRadius: 24)
                .fill(
                    LinearGradient(
                        colors: gradientColors,
                        startPoint: .leading,
                        endPoint: .trailing
                    )
                )
                .overlay(
                    RoundedRectangle(cornerRadius: 24)
                        .stroke(
                            plan.popular == true ? Color.yellow : Color.clear,
                            lineWidth: 3
                        )
                )
                .shadow(
                    color: .black.opacity(plan.popular == true ? 0.3 : 0.2),
                    radius: plan.popular == true ? 12 : 6,
                    x: 0,
                    y: 4
                )
        )
    }
}

// MARK: - Feature Row
struct FeatureRow: View {
    let icon: String
    let text: String
    let color: Color
    
    var body: some View {
        HStack(spacing: 12) {
            Image(systemName: icon)
                .font(.system(size: 20))
                .foregroundColor(color)
            Text(text)
                .font(.system(size: 14))
                .foregroundColor(color)
        }
    }
}
```

### `Views/Components/FeatureComparisonView.swift`

```swift
import SwiftUI

struct FeatureComparisonView: View {
    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text("Why Choose Premium?")
                .font(.system(size: 20, weight: .bold))
                .foregroundColor(.white)
            
            FeatureItem(
                icon: "chart.line.uptrend.xyaxis",
                title: "Unlimited Growth",
                description: "Create as many activities as you want to grow your coaching business"
            )
            
            FeatureItem(
                icon: "chart.bar.fill",
                title: "Advanced Analytics",
                description: "Track your performance with detailed analytics and insights"
            )
            
            FeatureItem(
                icon: "person.fill",
                title: "Priority Support",
                description: "Get priority support from our team whenever you need help"
            )
            
            FeatureItem(
                icon: "star.fill",
                title: "Featured Listing",
                description: "Get your activities featured prominently in search results"
            )
        }
        .padding(20)
        .frame(maxWidth: .infinity)
        .background(
            RoundedRectangle(cornerRadius: 20)
                .fill(Color.white.opacity(0.1))
        )
    }
}

struct FeatureItem: View {
    let icon: String
    let title: String
    let description: String
    
    var body: some View {
        HStack(alignment: .top, spacing: 16) {
            Image(systemName: icon)
                .font(.system(size: 32))
                .foregroundColor(.yellow)
                .frame(width: 32)
            
            VStack(alignment: .leading, spacing: 4) {
                Text(title)
                    .font(.system(size: 16, weight: .bold))
                    .foregroundColor(.white)
                Text(description)
                    .font(.system(size: 14))
                    .foregroundColor(.white.opacity(0.8))
            }
        }
    }
}
```

### `Views/Components/PremiumStatisticsCard.swift`

```swift
import SwiftUI

struct PremiumStatisticsCard: View {
    let activitiesUsed: Int
    let activitiesLimit: Int
    let freeActivitiesRemaining: Int
    let subscriptionType: String
    
    var body: some View {
        VStack(spacing: 12) {
            Text("Statistics")
                .font(.system(size: 18, weight: .bold))
                .foregroundColor(.white)
            
            HStack {
                StatItem(
                    title: "Used",
                    value: "\(activitiesUsed)",
                    color: .blue
                )
                
                StatItem(
                    title: "Limit",
                    value: activitiesLimit == -1 ? "∞" : "\(activitiesLimit)",
                    color: .green
                )
                
                if freeActivitiesRemaining > 0 {
                    StatItem(
                        title: "Free",
                        value: "\(freeActivitiesRemaining)",
                        color: .yellow
                    )
                }
            }
        }
        .padding(20)
        .frame(maxWidth: .infinity)
        .background(
            RoundedRectangle(cornerRadius: 20)
                .fill(Color.white.opacity(0.1))
        )
        .padding(.horizontal)
    }
}

struct StatItem: View {
    let title: String
    let value: String
    let color: Color
    
    var body: some View {
        VStack(spacing: 4) {
            Text(value)
                .font(.system(size: 24, weight: .bold))
                .foregroundColor(color)
            Text(title)
                .font(.system(size: 12))
                .foregroundColor(.white.opacity(0.8))
        }
        .frame(maxWidth: .infinity)
    }
}
```

---

## 💳 Étape 6 : Intégration Stripe

### Installation Stripe SDK

Ajoutez dans `Package.swift` ou via Xcode :

```swift
dependencies: [
    .package(url: "https://github.com/stripe/stripe-ios", from: "23.0.0")
]
```

### `Services/StripeService.swift`

```swift
import Foundation
import StripePaymentSheet

class StripeService {
    static let shared = StripeService()
    
    private init() {
        // Initialiser Stripe avec votre clé publique
        StripeAPI.defaultPublishableKey = "pk_test_..." // Remplacez par votre clé
    }
    
    func presentPaymentSheet(
        clientSecret: String,
        presentingViewController: UIViewController,
        completion: @escaping (Result<String, Error>) -> Void
    ) {
        var configuration = PaymentSheet.Configuration()
        configuration.merchantDisplayName = "Nexo Sports"
        
        let paymentSheet = PaymentSheet(
            paymentIntentClientSecret: clientSecret,
            configuration: configuration
        )
        
        paymentSheet.present(from: presentingViewController) { paymentResult in
            switch paymentResult {
            case .completed:
                // Extraire setupIntentId depuis clientSecret si nécessaire
                completion(.success("setup_intent_id"))
            case .canceled:
                completion(.failure(StripeError.canceled))
            case .failed(let error):
                completion(.failure(error))
            }
        }
    }
}

enum StripeError: Error {
    case canceled
    case failed(String)
}
```

### `Views/StripePaymentSheet.swift`

```swift
import SwiftUI
import StripePaymentSheet

struct StripePaymentSheet: UIViewControllerRepresentable {
    let clientSecret: String
    let onPaymentCompleted: (String) -> Void
    let onPaymentCanceled: () -> Void
    
    func makeUIViewController(context: Context) -> UIViewController {
        let viewController = UIViewController()
        
        var configuration = PaymentSheet.Configuration()
        configuration.merchantDisplayName = "Nexo Sports"
        
        let paymentSheet = PaymentSheet(
            setupIntentClientSecret: clientSecret,
            configuration: configuration
        )
        
        DispatchQueue.main.async {
            paymentSheet.present(from: viewController) { result in
                switch result {
                case .completed:
                    // Extraire setupIntentId depuis clientSecret
                    onPaymentCompleted("setup_intent_id")
                case .canceled:
                    onPaymentCanceled()
                case .failed(let error):
                    onPaymentCanceled()
                }
            }
        }
        
        return viewController
    }
    
    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
```

---

## 🔗 Étape 7 : Navigation

### Dans votre `ContentView.swift` ou `App.swift`

```swift
import SwiftUI

@main
struct NexoFitnessApp: App {
    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}

struct ContentView: View {
    @State private var showPremium = false
    
    var body: some View {
        NavigationStack {
            // Votre contenu principal
            Button("Premium") {
                showPremium = true
            }
            .sheet(isPresented: $showPremium) {
                NavigationStack {
                    PremiumSubscriptionView()
                }
            }
        }
    }
}
```

---

## ✅ Checklist d'implémentation

- [ ] Créer les modèles de données (`SubscriptionModels.swift`)
- [ ] Implémenter le service API (`SubscriptionAPI.swift`)
- [ ] Créer le ViewModel (`SubscriptionViewModel.swift`)
- [ ] Créer la vue principale (`PremiumSubscriptionView.swift`)
- [ ] Créer les composants UI (Hero, PlanCard, etc.)
- [ ] Intégrer Stripe SDK
- [ ] Configurer la navigation
- [ ] Tester avec le backend
- [ ] Gérer les erreurs
- [ ] Ajouter les animations

---

## 🎨 Personnalisation

### Couleurs des plans

Modifiez les couleurs dans `PlanCardView.swift` :

```swift
private var gradientColors: [Color] {
    switch plan.type {
    case "premium_normal":
        return [Color.blue, Color.blue.opacity(0.8)]
    // ... autres plans
    }
}
```

### Texte et traductions

Ajoutez un fichier `Localizable.strings` pour les traductions :

```strings
"premium.title" = "Premium Plans";
"premium.upgrade" = "Upgrade Now";
"premium.current" = "Current Plan";
```

---

## 🐛 Dépannage

### Problème : Stripe ne s'affiche pas

**Solution :** Vérifiez que la clé publique Stripe est correcte et que le `clientSecret` est valide.

### Problème : Erreur 401 Unauthorized

**Solution :** Vérifiez que le token JWT est correctement inclus dans les headers.

### Problème : Les plans ne se chargent pas

**Solution :** Vérifiez la connexion réseau et les logs du backend.

---

**Une fois ces étapes complétées, vous aurez une page premium/abonnement complète et fonctionnelle pour iOS ! 🎉**

