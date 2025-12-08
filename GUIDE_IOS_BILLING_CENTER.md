# 📱 Guide iOS : Page Billing Center (Swift + SwiftUI)

## 📋 Vue d'ensemble

Ce guide explique comment implémenter la page de facturation (Billing Center) dans une application iOS avec Swift et SwiftUI, similaire à l'implémentation Android existante.

---

## 🏗️ Architecture

### Structure des fichiers

```
NexoFitness/
├── Models/
│   └── PaymentModels.swift
├── ViewModels/
│   └── BillingViewModel.swift
├── Views/
│   ├── BillingCenterView.swift
│   └── Components/
│       ├── PaymentHistoryCardView.swift
│       ├── PaymentItemView.swift
│       └── StatusBadgeView.swift
└── Services/
    └── SubscriptionService.swift
```

---

## 📦 Étape 1 : Modèles de données

### `Models/PaymentModels.swift`

```swift
import Foundation

// MARK: - Payment History Response
struct PaymentHistoryResponse: Codable {
    let payments: [Payment]
    let totalPaid: Double
    let nextPaymentDate: String?
    let nextPaymentAmount: Double?
}

// MARK: - Payment
struct Payment: Codable, Identifiable {
    let id: String
    let date: String
    let amount: Double
    let currency: String
    let plan: String
    let status: PaymentStatus
    let invoiceUrl: String?
    let stripeInvoiceId: String?
    
    enum CodingKeys: String, CodingKey {
        case id, date, amount, currency, plan, status
        case invoiceUrl = "invoiceUrl"
        case stripeInvoiceId = "stripeInvoiceId"
    }
    
    // Formatted date
    var formattedDate: String {
        let formatter = ISO8601DateFormatter()
        formatter.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
        
        if let date = formatter.date(from: date) {
            let displayFormatter = DateFormatter()
            displayFormatter.dateStyle = .medium
            displayFormatter.timeStyle = .short
            return displayFormatter.string(from: date)
        }
        return date
    }
    
    // Formatted amount
    var formattedAmount: String {
        return String(format: "€%.2f", amount)
    }
    
    // Plan display name
    var planDisplayName: String {
        return plan.replacingOccurrences(of: "_", with: " ").uppercased()
    }
}

// MARK: - Payment Status
enum PaymentStatus: String, Codable {
    case success
    case failed
    case pending
    case refunded
    
    var displayName: String {
        switch self {
        case .success: return "Success"
        case .failed: return "Failed"
        case .pending: return "Pending"
        case .refunded: return "Refunded"
        }
    }
    
    var color: Color {
        switch self {
        case .success: return .green
        case .failed: return .red
        case .pending: return .yellow
        case .refunded: return .gray
        }
    }
}

// MARK: - Subscription Response (pour obtenir monthlyPrice)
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
```

---

## 🌐 Étape 2 : Service API

### `Services/SubscriptionService.swift`

```swift
import Foundation

class SubscriptionService {
    static let shared = SubscriptionService()
    private let baseURL = "https://apinest-production.up.railway.app"
    
    private init() {}
    
    // MARK: - Get Payment History
    func getPaymentHistory() async throws -> PaymentHistoryResponse {
        guard let token = UserSession.shared.token else {
            throw APIError.unauthorized
        }
        
        let url = URL(string: "\(baseURL)/subscriptions/payment-history")!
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
        return try decoder.decode(PaymentHistoryResponse.self, from: data)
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
}

// MARK: - API Errors
enum APIError: Error {
    case unauthorized
    case invalidResponse
    case httpError(Int)
    case decodingError
    case networkError
    
    var localizedDescription: String {
        switch self {
        case .unauthorized:
            return "Unauthorized. Please login again."
        case .invalidResponse:
            return "Invalid response from server."
        case .httpError(let code):
            return "HTTP error: \(code)"
        case .decodingError:
            return "Failed to decode response."
        case .networkError:
            return "Network error. Please check your connection."
        }
    }
}
```

---

## 🎯 Étape 3 : ViewModel

### `ViewModels/BillingViewModel.swift`

```swift
import Foundation
import SwiftUI
import Combine

@MainActor
class BillingViewModel: ObservableObject {
    @Published var isLoading = false
    @Published var error: String?
    @Published var paymentHistory: PaymentHistoryResponse?
    @Published var currentSubscription: SubscriptionResponse?
    
    private let subscriptionService = SubscriptionService.shared
    
    init() {
        loadPaymentHistory()
    }
    
    // MARK: - Load Payment History
    func loadPaymentHistory() {
        Task {
            isLoading = true
            error = nil
            
            do {
                // Charger en parallèle
                async let paymentHistoryTask = subscriptionService.getPaymentHistory()
                async let subscriptionTask = subscriptionService.getCurrentSubscription()
                
                let paymentHistoryData = try await paymentHistoryTask
                let subscriptionData = try? await subscriptionTask
                
                // ✅ Corriger les montants des paiements pending
                var correctedPayments = paymentHistoryData.payments
                
                if let subscription = subscriptionData {
                    correctedPayments = paymentHistoryData.payments.map { payment in
                        // Si le paiement est pending et a un montant de 0, utiliser le monthlyPrice
                        if payment.status == .pending && payment.amount == 0.0 {
                            print("🔧 Correcting pending payment amount: \(payment.id) from 0.0 to \(subscription.monthlyPrice)")
                            return Payment(
                                id: payment.id,
                                date: payment.date,
                                amount: subscription.monthlyPrice,
                                currency: payment.currency,
                                plan: payment.plan,
                                status: payment.status,
                                invoiceUrl: payment.invoiceUrl,
                                stripeInvoiceId: payment.stripeInvoiceId
                            )
                        }
                        return payment
                    }
                }
                
                // ✅ Recalculer totalPaid en ne comptant que les paiements success
                let correctedTotalPaid = correctedPayments
                    .filter { $0.status == .success }
                    .reduce(0.0) { $0 + $1.amount }
                
                print("🔧 Corrected total paid: \(correctedTotalPaid) (was \(paymentHistoryData.totalPaid))")
                
                paymentHistory = PaymentHistoryResponse(
                    payments: correctedPayments,
                    totalPaid: correctedTotalPaid,
                    nextPaymentDate: paymentHistoryData.nextPaymentDate,
                    nextPaymentAmount: paymentHistoryData.nextPaymentAmount
                )
                
                currentSubscription = subscriptionData
                isLoading = false
            } catch {
                self.error = error.localizedDescription
                isLoading = false
                print("❌ Error loading payment history: \(error)")
            }
        }
    }
    
    // MARK: - Retry
    func retry() {
        loadPaymentHistory()
    }
}
```

---

## 🎨 Étape 4 : Vue principale

### `Views/BillingCenterView.swift`

```swift
import SwiftUI

struct BillingCenterView: View {
    @StateObject private var viewModel = BillingViewModel()
    @Environment(\.dismiss) var dismiss
    
    var body: some View {
        NavigationStack {
            ZStack {
                // Background Gradient
                LinearGradient(
                    colors: [
                        Color(hex: "1A1A2E"),
                        Color(hex: "16213E")
                    ],
                    startPoint: .top,
                    endPoint: .bottom
                )
                .ignoresSafeArea()
                
                if viewModel.isLoading {
                    ProgressView()
                        .tint(.white)
                } else if let error = viewModel.error {
                    ErrorView(
                        error: error,
                        onRetry: { viewModel.retry() }
                    )
                } else if let paymentHistory = viewModel.paymentHistory {
                    PaymentHistoryContentView(
                        paymentHistory: paymentHistory,
                        currentSubscription: viewModel.currentSubscription
                    )
                } else {
                    EmptyStateView()
                }
            }
            .navigationTitle("Billing Center")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .navigationBarLeading) {
                    Button(action: { dismiss() }) {
                        Image(systemName: "arrow.left")
                            .foregroundColor(.white)
                    }
                }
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
            Text("Error")
                .font(.title2)
                .foregroundColor(.white)
            Text(error)
                .font(.body)
                .foregroundColor(.white.opacity(0.8))
                .multilineTextAlignment(.center)
                .padding(.horizontal)
            
            Button(action: onRetry) {
                Text("Retry")
                    .font(.headline)
                    .foregroundColor(.white)
                    .padding(.horizontal, 24)
                    .padding(.vertical, 12)
                    .background(Color.blue)
                    .cornerRadius(12)
            }
        }
    }
}

// MARK: - Empty State View
struct EmptyStateView: View {
    var body: some View {
        VStack(spacing: 16) {
            Text("No payment history available")
                .font(.headline)
                .foregroundColor(.white)
        }
    }
}
```

---

## 🎴 Étape 5 : Composants UI

### `Views/Components/PaymentHistoryCardView.swift`

```swift
import SwiftUI

struct PaymentHistoryCardView: View {
    let paymentHistory: PaymentHistoryResponse
    
    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            // Total Paid
            VStack(alignment: .leading, spacing: 4) {
                Text("Total Paid")
                    .font(.system(size: 14))
                    .foregroundColor(.white.opacity(0.7))
                
                // ✅ Calculer le total payé en ne comptant que les paiements réussis
                let actualTotalPaid = paymentHistory.payments
                    .filter { $0.status == .success }
                    .reduce(0.0) { $0 + $1.amount }
                
                Text(String(format: "€%.2f", actualTotalPaid))
                    .font(.system(size: 32, weight: .bold))
                    .foregroundColor(.white)
            }
            
            // Next Payment
            if let nextPaymentDate = paymentHistory.nextPaymentDate {
                Divider()
                    .background(Color.white.opacity(0.3))
                
                VStack(alignment: .leading, spacing: 4) {
                    Text("Next Payment")
                        .font(.system(size: 14))
                        .foregroundColor(.white.opacity(0.7))
                    
                    Text(nextPaymentDate)
                        .font(.system(size: 16, weight: .semibold))
                        .foregroundColor(.white)
                    
                    if let nextAmount = paymentHistory.nextPaymentAmount {
                        Text(String(format: "€%.2f", nextAmount))
                            .font(.system(size: 18, weight: .bold))
                            .foregroundColor(Color(hex: "FFD700"))
                    }
                }
            }
        }
        .padding(20)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(
            RoundedRectangle(cornerRadius: 16)
                .fill(Color(hex: "4CAF50").opacity(0.2))
        )
    }
}
```

### `Views/Components/PaymentItemView.swift`

```swift
import SwiftUI

struct PaymentItemView: View {
    let payment: Payment
    let currentSubscription: SubscriptionResponse?
    
    // ✅ Afficher le montant en jaune si pending, blanc si success
    private var amountColor: Color {
        switch payment.status {
        case .pending:
            return Color(hex: "FFD700") // Jaune pour pending
        case .success:
            return .white
        default:
            return .white
        }
    }
    
    var body: some View {
        HStack(alignment: .center, spacing: 16) {
            // Left Column
            VStack(alignment: .leading, spacing: 4) {
                Text(payment.planDisplayName)
                    .font(.system(size: 16, weight: .bold))
                    .foregroundColor(.white)
                
                Text(payment.formattedDate)
                    .font(.system(size: 12))
                    .foregroundColor(.white.opacity(0.7))
                
                StatusBadgeView(status: payment.status)
            }
            
            Spacer()
            
            // Right Column
            VStack(alignment: .trailing, spacing: 4) {
                // ✅ Afficher le montant avec la couleur appropriée
                Text(payment.formattedAmount)
                    .font(.system(size: 18, weight: .bold))
                    .foregroundColor(amountColor)
                
                // ✅ Si pending, afficher un message informatif
                if payment.status == .pending && payment.amount > 0 {
                    Text("En attente")
                        .font(.system(size: 10))
                        .foregroundColor(.white.opacity(0.6))
                }
                
                // ✅ Ouvrir l'URL de la facture dans Safari
                if let invoiceUrl = payment.invoiceUrl {
                    Button(action: {
                        openInvoiceUrl(invoiceUrl)
                    }) {
                        HStack(spacing: 4) {
                            Image(systemName: "arrow.down.circle")
                                .font(.system(size: 14))
                            Text("Invoice")
                                .font(.system(size: 14))
                        }
                        .foregroundColor(.white)
                    }
                }
            }
        }
        .padding(16)
        .background(
            RoundedRectangle(cornerRadius: 12)
                .fill(Color.white.opacity(0.1))
        )
    }
    
    // MARK: - Open Invoice URL
    private func openInvoiceUrl(_ urlString: String) {
        guard let url = URL(string: urlString) else {
            print("❌ Invalid invoice URL: \(urlString)")
            return
        }
        
        print("✅ Opening invoice URL: \(urlString)")
        UIApplication.shared.open(url)
    }
}
```

### `Views/Components/StatusBadgeView.swift`

```swift
import SwiftUI

struct StatusBadgeView: View {
    let status: PaymentStatus
    
    var body: some View {
        Text(status.displayName)
            .font(.system(size: 10, weight: .semibold))
            .foregroundColor(status.color)
            .padding(.horizontal, 8)
            .padding(.vertical, 4)
            .background(
                RoundedRectangle(cornerRadius: 8)
                    .fill(status.color.opacity(0.2))
            )
    }
}
```

### `Views/Components/PaymentHistoryContentView.swift`

```swift
import SwiftUI

struct PaymentHistoryContentView: View {
    let paymentHistory: PaymentHistoryResponse
    let currentSubscription: SubscriptionResponse?
    
    var body: some View {
        ScrollView {
            VStack(spacing: 20) {
                // Summary Card
                PaymentHistoryCardView(paymentHistory: paymentHistory)
                    .padding(.horizontal)
                
                // Payment History Title
                HStack {
                    Text("Payment History")
                        .font(.system(size: 20, weight: .bold))
                        .foregroundColor(.white)
                    Spacer()
                }
                .padding(.horizontal)
                
                // Payment List
                VStack(spacing: 12) {
                    ForEach(paymentHistory.payments) { payment in
                        PaymentItemView(
                            payment: payment,
                            currentSubscription: currentSubscription
                        )
                        .padding(.horizontal)
                    }
                }
                
                Spacer(minLength: 50)
            }
            .padding(.vertical)
        }
    }
}
```

---

## 🎨 Étape 6 : Extension Color

### Ajouter dans un fichier `Extensions/Color+Hex.swift`

```swift
import SwiftUI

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
    @State private var showBilling = false
    
    var body: some View {
        NavigationStack {
            // Votre contenu principal
            Button("Billing Center") {
                showBilling = true
            }
            .sheet(isPresented: $showBilling) {
                BillingCenterView()
            }
        }
    }
}
```

---

## ✅ Checklist d'implémentation

- [ ] Créer les modèles de données (`PaymentModels.swift`)
- [ ] Implémenter le service API (`SubscriptionService.swift`)
- [ ] Créer le ViewModel (`BillingViewModel.swift`)
- [ ] Créer la vue principale (`BillingCenterView.swift`)
- [ ] Créer les composants UI (PaymentHistoryCardView, PaymentItemView, etc.)
- [ ] Ajouter l'extension Color pour les couleurs hex
- [ ] Configurer la navigation
- [ ] Tester avec le backend
- [ ] Gérer les erreurs
- [ ] Tester l'ouverture des URLs de facture

---

## 🎨 Personnalisation

### Couleurs des statuts

Modifiez les couleurs dans `PaymentStatus` :

```swift
var color: Color {
    switch self {
    case .success: return .green
    case .failed: return .red
    case .pending: return .yellow
    case .refunded: return .gray
    }
}
```

### Format de date

Modifiez le format dans `Payment.formattedDate` :

```swift
var formattedDate: String {
    let formatter = ISO8601DateFormatter()
    formatter.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
    
    if let date = formatter.date(from: date) {
        let displayFormatter = DateFormatter()
        displayFormatter.dateStyle = .medium
        displayFormatter.timeStyle = .short
        displayFormatter.locale = Locale(identifier: "fr_FR") // Pour le français
        return displayFormatter.string(from: date)
    }
    return date
}
```

---

## 🐛 Dépannage

### Problème : Les montants sont toujours à 0

**Solution :** Vérifiez que le ViewModel charge bien la subscription actuelle et corrige les montants pending.

### Problème : L'URL de la facture ne s'ouvre pas

**Solution :** Vérifiez que l'URL est valide et que `UIApplication.shared.open(url)` est appelé.

### Problème : Erreur 401 Unauthorized

**Solution :** Vérifiez que le token JWT est correctement inclus dans les headers.

---

## 📝 Notes importantes

1. **Correction des montants pending** : Le ViewModel corrige automatiquement les montants à 0 pour les paiements pending en utilisant le `monthlyPrice` de la subscription.

2. **Calcul du Total Paid** : Seuls les paiements avec le statut "success" sont comptés dans le total payé.

3. **Ouverture des URLs** : Les URLs de facture s'ouvrent dans Safari par défaut.

4. **Gestion des erreurs** : Toutes les erreurs sont affichées avec un bouton "Retry".

---

**Une fois ces étapes complétées, vous aurez une page Billing Center complète et fonctionnelle pour iOS ! 🎉**

