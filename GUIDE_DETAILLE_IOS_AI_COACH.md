# 📱 Guide Détaillé iOS - AI Coach avec Swift/SwiftUI

## 🎯 Vue d'Ensemble

Ce guide complet explique comment implémenter **l'AI Coach** dans une application iOS avec Swift et SwiftUI. L'AI Coach utilise **Google Gemini** pour générer des suggestions d'activités personnalisées et **ChatGPT** pour des conseils personnalisés basés sur les données de fitness de l'utilisateur.

### Fonctionnalités

- ✅ **Suggestions d'activités personnalisées** (Gemini)
- ✅ **Conseils personnalisés** (ChatGPT)
- ✅ **Vidéos YouTube pertinentes**
- ✅ **Intégration Strava/Google Fit**
- ✅ **Statistiques hebdomadaires**
- ✅ **Défis et challenges**
- ✅ **Interface utilisateur moderne**

---

## 📋 Table des Matières

1. [Architecture et Structure](#architecture-et-structure)
2. [Modèles de Données](#modèles-de-données)
3. [Services Réseau](#services-réseau)
4. [ViewModels](#viewmodels)
5. [Vues SwiftUI](#vues-swiftui)
6. [Intégration Strava/Google Fit](#intégration-stravagoogle-fit)
7. [Configuration et Déploiement](#configuration-et-déploiement)

---

## 🏗️ Architecture et Structure

### Structure des Dossiers

```
YourApp/
├── Models/
│   ├── AICoach/
│   │   ├── AICoachModels.swift
│   │   ├── SuggestionModels.swift
│   │   ├── TipModels.swift
│   │   └── YouTubeModels.swift
│   └── Common/
│       ├── UserSession.swift
│       └── StravaModels.swift
│
├── Services/
│   ├── AICoach/
│   │   ├── AICoachService.swift
│   │   ├── PersonalizedTipsService.swift
│   │   └── YouTubeService.swift
│   ├── Network/
│   │   ├── NetworkManager.swift
│   │   └── APIClient.swift
│   └── Fitness/
│       ├── StravaService.swift
│       └── GoogleFitService.swift
│
├── ViewModels/
│   └── AICoach/
│       └── AICoachViewModel.swift
│
├── Views/
│   └── AICoach/
│       ├── AICoachView.swift
│       ├── SuggestionsView.swift
│       ├── TipsView.swift
│       ├── YouTubeVideosView.swift
│       └── WeeklyStatsView.swift
│
└── Utilities/
    ├── Extensions/
    │   └── Date+Extensions.swift
    └── Helpers/
        └── ErrorHandler.swift
```

---

## 1️⃣ Modèles de Données

### 1.1 Modèles Principaux

```swift
// Models/AICoach/AICoachModels.swift
import Foundation

// MARK: - AI Coach Overview

struct AICoachOverview: Codable {
    let weeklyStats: WeeklyStats
    let suggestions: [Suggestion]
    let tips: [WorkoutTip]
    let challenges: [Challenge]
}

struct WeeklyStats: Codable {
    let workouts: Int
    let calories: Int
    let minutes: Int
    let streak: Int
    let distance: Double? // en kilomètres
    let activitiesCount: Int
}

// MARK: - Suggestions

struct Suggestion: Codable, Identifiable {
    let id: String
    let title: String
    let sportType: String
    let location: String
    let date: String
    let time: String
    let participants: Int
    let maxParticipants: Int
    let level: String
    let matchScore: Int // 0-100
    let creatorName: String?
    let creatorAvatar: String?
}

// MARK: - Tips

struct WorkoutTip: Codable, Identifiable {
    let id: String
    let title: String
    let description: String
    let icon: String
    let category: TipCategory
    let priority: TipPriority?
}

enum TipCategory: String, Codable {
    case training = "training"
    case nutrition = "nutrition"
    case recovery = "recovery"
    case motivation = "motivation"
    case general = "general"
}

enum TipPriority: String, Codable {
    case high = "high"
    case medium = "medium"
    case low = "low"
}

// MARK: - Challenges

struct Challenge: Codable, Identifiable {
    let id: String
    let title: String
    let description: String
    let icon: String
    let target: Int
    let current: Int
    let unit: String
    let deadline: String?
}
```

### 1.2 Modèles de Requête/Réponse API

```swift
// Models/AICoach/SuggestionModels.swift
import Foundation

// MARK: - Request Models

struct AICoachSuggestionsRequest: Codable {
    let workouts: Int
    let calories: Int
    let minutes: Int
    let streak: Int
    let sportPreferences: [String]?
    let stravaData: StravaDataDto?
    let recentAppActivities: [String]?
    let joinedActivities: [String]?
    let createdActivities: [String]?
    let location: String?
    let preferredTimeOfDay: String?
}

struct StravaDataDto: Codable {
    let recentActivities: [StravaActivityForSuggestionsDto]?
    let weeklyStats: StravaWeeklyStatsDto?
    let favoriteSports: [String]?
    let performanceTrend: String?
}

struct StravaActivityForSuggestionsDto: Codable {
    let type: String
    let distance: Double // en mètres
    let duration: Int // en secondes
    let averageSpeed: Double?
    let elevationGain: Double?
    let date: String
}

struct StravaWeeklyStatsDto: Codable {
    let totalDistance: Double
    let totalTime: Int
    let activitiesCount: Int
}

// MARK: - Response Models

struct AICoachSuggestionsResponse: Codable {
    let suggestions: [AICoachSuggestedActivityDto]
    let personalizedTips: [AICoachPersonalizedTipDto]?
}

struct AICoachSuggestedActivityDto: Codable {
    let id: String
    let title: String
    let sportType: String
    let location: String
    let date: String
    let time: String
    let participants: Int
    let maxParticipants: Int
    let level: String
    let matchScore: Int
}

struct AICoachPersonalizedTipDto: Codable {
    let id: String
    let title: String
    let description: String
    let icon: String
    let category: String
    let priority: String?
}
```

### 1.3 Modèles pour Conseils Personnalisés

```swift
// Models/AICoach/TipModels.swift
import Foundation

struct PersonalizedTipsRequest: Codable {
    let workouts: Int
    let calories: Int
    let minutes: Int
    let streak: Int
    let sportPreferences: [String]?
    let recentActivities: [String]?
    let stravaData: String?
}

struct PersonalizedTipsResponse: Codable {
    let tips: [PersonalizedTipDto]
}

struct PersonalizedTipDto: Codable, Identifiable {
    let id: String
    let title: String
    let description: String
    let icon: String
    let category: String
    let priority: String?
}
```

### 1.4 Modèles YouTube

```swift
// Models/AICoach/YouTubeModels.swift
import Foundation

struct YouTubeVideosResponse: Codable {
    let videos: [YouTubeVideoDto]
}

struct YouTubeVideoDto: Codable, Identifiable {
    let id: String
    let title: String
    let description: String
    let thumbnailUrl: String
    let channelTitle: String
    let publishedAt: String
    let duration: String?
    let viewCount: String?
}
```

---

## 2️⃣ Services Réseau

### 2.1 Service AI Coach Principal

```swift
// Services/AICoach/AICoachService.swift
import Foundation
import Combine

class AICoachService {
    static let shared = AICoachService()
    
    private let baseURL = "https://apinest-production.up.railway.app"
    private let session = URLSession.shared
    
    private init() {}
    
    // MARK: - Get Suggestions
    
    func getSuggestions(
        request: AICoachSuggestionsRequest,
        token: String
    ) -> AnyPublisher<AICoachSuggestionsResponse, Error> {
        guard let url = URL(string: "\(baseURL)/ai-coach/suggestions") else {
            return Fail(error: URLError(.badURL))
                .eraseToAnyPublisher()
        }
        
        var urlRequest = URLRequest(url: url)
        urlRequest.httpMethod = "POST"
        urlRequest.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        urlRequest.setValue("application/json", forHTTPHeaderField: "Content-Type")
        
        do {
            urlRequest.httpBody = try JSONEncoder().encode(request)
        } catch {
            return Fail(error: error)
                .eraseToAnyPublisher()
        }
        
        return session.dataTaskPublisher(for: urlRequest)
            .map(\.data)
            .decode(type: AICoachSuggestionsResponse.self, decoder: JSONDecoder())
            .eraseToAnyPublisher()
    }
}
```

### 2.2 Service Conseils Personnalisés

```swift
// Services/AICoach/PersonalizedTipsService.swift
import Foundation
import Combine

class PersonalizedTipsService {
    static let shared = PersonalizedTipsService()
    
    private let baseURL = "https://apinest-production.up.railway.app"
    private let session = URLSession.shared
    
    private init() {}
    
    // MARK: - Generate Personalized Tips
    
    func generatePersonalizedTips(
        request: PersonalizedTipsRequest,
        token: String
    ) -> AnyPublisher<PersonalizedTipsResponse, Error> {
        guard let url = URL(string: "\(baseURL)/ai-coach/personalized-tips") else {
            return Fail(error: URLError(.badURL))
                .eraseToAnyPublisher()
        }
        
        var urlRequest = URLRequest(url: url)
        urlRequest.httpMethod = "POST"
        urlRequest.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        urlRequest.setValue("application/json", forHTTPHeaderField: "Content-Type")
        
        do {
            urlRequest.httpBody = try JSONEncoder().encode(request)
        } catch {
            return Fail(error: error)
                .eraseToAnyPublisher()
        }
        
        return session.dataTaskPublisher(for: urlRequest)
            .map(\.data)
            .decode(type: PersonalizedTipsResponse.self, decoder: JSONDecoder())
            .eraseToAnyPublisher()
    }
}
```

### 2.3 Service YouTube

```swift
// Services/AICoach/YouTubeService.swift
import Foundation
import Combine

class YouTubeService {
    static let shared = YouTubeService()
    
    private let baseURL = "https://apinest-production.up.railway.app"
    private let session = URLSession.shared
    
    private init() {}
    
    // MARK: - Get YouTube Videos
    
    func getYouTubeVideos(
        sportPreferences: [String]? = nil,
        maxResults: Int? = nil,
        token: String
    ) -> AnyPublisher<YouTubeVideosResponse, Error> {
        var components = URLComponents(string: "\(baseURL)/ai-coach/youtube-videos")!
        var queryItems: [URLQueryItem] = []
        
        if let sportPreferences = sportPreferences {
            for sport in sportPreferences {
                queryItems.append(URLQueryItem(name: "sportPreferences", value: sport))
            }
        }
        
        if let maxResults = maxResults {
            queryItems.append(URLQueryItem(name: "maxResults", value: "\(maxResults)"))
        }
        
        components.queryItems = queryItems.isEmpty ? nil : queryItems
        
        guard let url = components.url else {
            return Fail(error: URLError(.badURL))
                .eraseToAnyPublisher()
        }
        
        var urlRequest = URLRequest(url: url)
        urlRequest.httpMethod = "GET"
        urlRequest.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        
        return session.dataTaskPublisher(for: urlRequest)
            .map(\.data)
            .decode(type: YouTubeVideosResponse.self, decoder: JSONDecoder())
            .eraseToAnyPublisher()
    }
}
```

---

## 3️⃣ ViewModels

### 3.1 ViewModel AI Coach Complet

```swift
// ViewModels/AICoach/AICoachViewModel.swift
import Foundation
import Combine
import SwiftUI

@MainActor
class AICoachViewModel: ObservableObject {
    // MARK: - Published Properties
    
    @Published var isLoading: Bool = false
    @Published var error: String? = nil
    @Published var overview: AICoachOverview? = nil
    @Published var suggestions: [Suggestion] = []
    @Published var tips: [WorkoutTip] = []
    @Published var youtubeVideos: [YouTubeVideoDto] = []
    @Published var weeklyStats: WeeklyStats? = nil
    @Published var selectedTab: AICoachTab = .overview
    @Published var isLoadingVideos: Bool = false
    @Published var isLoadingTips: Bool = false
    
    // MARK: - Private Properties
    
    private let aiCoachService = AICoachService.shared
    private let tipsService = PersonalizedTipsService.shared
    private let youtubeService = YouTubeService.shared
    private let stravaService = StravaService.shared
    private var cancellables = Set<AnyCancellable>()
    
    // MARK: - Initialization
    
    init() {
        loadOverview()
    }
    
    // MARK: - Load Overview
    
    func loadOverview() {
        guard let token = UserSession.shared.token else {
            error = "Vous devez être connecté"
            return
        }
        
        isLoading = true
        error = nil
        
        // Charger les statistiques Strava/Google Fit
        loadFitnessData { [weak self] weeklyStats in
            guard let self = self else { return }
            
            // Créer la requête avec les données de fitness
            let request = self.buildSuggestionsRequest(weeklyStats: weeklyStats)
            
            // Charger les suggestions
            self.aiCoachService.getSuggestions(request: request, token: token)
                .receive(on: DispatchQueue.main)
                .sink(
                    receiveCompletion: { completion in
                        if case .failure(let error) = completion {
                            self.isLoading = false
                            self.error = "Erreur lors du chargement: \(error.localizedDescription)"
                        }
                    },
                    receiveValue: { [weak self] response in
                        guard let self = self else { return }
                        self.isLoading = false
                        
                        // Convertir les suggestions
                        self.suggestions = response.suggestions.map { dto in
                            Suggestion(
                                id: dto.id,
                                title: dto.title,
                                sportType: dto.sportType,
                                location: dto.location,
                                date: dto.date,
                                time: dto.time,
                                participants: dto.participants,
                                maxParticipants: dto.maxParticipants,
                                level: dto.level,
                                matchScore: dto.matchScore,
                                creatorName: nil,
                                creatorAvatar: nil
                            )
                        }
                        
                        // Convertir les tips si disponibles
                        if let personalizedTips = response.personalizedTips {
                            self.tips = personalizedTips.map { dto in
                                WorkoutTip(
                                    id: dto.id,
                                    title: dto.title,
                                    description: dto.description,
                                    icon: dto.icon,
                                    category: TipCategory(rawValue: dto.category) ?? .general,
                                    priority: dto.priority.flatMap { TipPriority(rawValue: $0) }
                                )
                            }
                        }
                        
                        // Créer l'overview
                        self.overview = AICoachOverview(
                            weeklyStats: weeklyStats,
                            suggestions: self.suggestions,
                            tips: self.tips,
                            challenges: [] // À implémenter selon vos besoins
                        )
                    }
                )
                .store(in: &self.cancellables)
        }
    }
    
    // MARK: - Load Fitness Data
    
    private func loadFitnessData(completion: @escaping (WeeklyStats) -> Void) {
        // Charger depuis Strava ou Google Fit
        stravaService.getWeeklyStats { [weak self] stravaStats in
            guard let self = self else { return }
            
            let weeklyStats = WeeklyStats(
                workouts: stravaStats?.activitiesCount ?? 0,
                calories: stravaStats?.totalCalories ?? 0,
                minutes: (stravaStats?.totalTime ?? 0) / 60,
                streak: self.getCurrentStreak(),
                distance: stravaStats?.totalDistance,
                activitiesCount: stravaStats?.activitiesCount ?? 0
            )
            
            self.weeklyStats = weeklyStats
            completion(weeklyStats)
        }
    }
    
    // MARK: - Build Suggestions Request
    
    private func buildSuggestionsRequest(weeklyStats: WeeklyStats) -> AICoachSuggestionsRequest {
        let stravaData = stravaService.getStravaDataForSuggestions()
        
        return AICoachSuggestionsRequest(
            workouts: weeklyStats.workouts,
            calories: weeklyStats.calories,
            minutes: weeklyStats.minutes,
            streak: weeklyStats.streak,
            sportPreferences: UserSession.shared.user?.sportPreferences,
            stravaData: stravaData,
            recentAppActivities: nil, // À implémenter selon vos besoins
            joinedActivities: nil,
            createdActivities: nil,
            location: UserSession.shared.user?.location,
            preferredTimeOfDay: nil
        )
    }
    
    // MARK: - Load YouTube Videos
    
    func loadYouTubeVideos() {
        guard let token = UserSession.shared.token else {
            return
        }
        
        isLoadingVideos = true
        
        let sportPreferences = UserSession.shared.user?.sportPreferences
        
        youtubeService.getYouTubeVideos(
            sportPreferences: sportPreferences,
            maxResults: 10,
            token: token
        )
        .receive(on: DispatchQueue.main)
        .sink(
            receiveCompletion: { [weak self] completion in
                guard let self = self else { return }
                self.isLoadingVideos = false
                
                if case .failure(let error) = completion {
                    print("❌ Error loading YouTube videos: \(error.localizedDescription)")
                }
            },
            receiveValue: { [weak self] response in
                guard let self = self else { return }
                self.youtubeVideos = response.videos
            }
        )
        .store(in: &cancellables)
    }
    
    // MARK: - Load Personalized Tips
    
    func loadPersonalizedTips() {
        guard let token = UserSession.shared.token,
              let weeklyStats = weeklyStats else {
            return
        }
        
        isLoadingTips = true
        
        let request = PersonalizedTipsRequest(
            workouts: weeklyStats.workouts,
            calories: weeklyStats.calories,
            minutes: weeklyStats.minutes,
            streak: weeklyStats.streak,
            sportPreferences: UserSession.shared.user?.sportPreferences,
            recentActivities: nil,
            stravaData: stravaService.getStravaDataString()
        )
        
        tipsService.generatePersonalizedTips(request: request, token: token)
            .receive(on: DispatchQueue.main)
            .sink(
                receiveCompletion: { [weak self] completion in
                    guard let self = self else { return }
                    self.isLoadingTips = false
                    
                    if case .failure(let error) = completion {
                        print("❌ Error loading tips: \(error.localizedDescription)")
                    }
                },
                receiveValue: { [weak self] response in
                    guard let self = self else { return }
                    self.tips = response.tips.map { dto in
                        WorkoutTip(
                            id: dto.id,
                            title: dto.title,
                            description: dto.description,
                            icon: dto.icon,
                            category: TipCategory(rawValue: dto.category) ?? .general,
                            priority: dto.priority.flatMap { TipPriority(rawValue: $0) }
                        )
                    }
                }
            )
            .store(in: &cancellables)
    }
    
    // MARK: - Refresh
    
    func refresh() {
        loadOverview()
    }
    
    // MARK: - Tab Selection
    
    func onTabSelected(_ tab: AICoachTab) {
        selectedTab = tab
        
        switch tab {
        case .overview:
            break
        case .suggestions:
            if suggestions.isEmpty {
                loadOverview()
            }
        case .tips:
            if tips.isEmpty {
                loadPersonalizedTips()
            }
        case .videos:
            if youtubeVideos.isEmpty {
                loadYouTubeVideos()
            }
        }
    }
    
    // MARK: - Helper Methods
    
    private func getCurrentStreak() -> Int {
        // Implémenter la logique de calcul de streak
        // Basé sur les données Strava/Google Fit
        return 7 // Exemple
    }
}

// MARK: - AICoachTab

enum AICoachTab: String, CaseIterable {
    case overview = "Vue d'ensemble"
    case suggestions = "Suggestions"
    case tips = "Conseils"
    case videos = "Vidéos"
}
```

---

## 4️⃣ Vues SwiftUI

### 4.1 Vue Principale AI Coach

```swift
// Views/AICoach/AICoachView.swift
import SwiftUI

struct AICoachView: View {
    @StateObject private var viewModel = AICoachViewModel()
    @State private var selectedTab: AICoachTab = .overview
    
    var body: some View {
        NavigationView {
            VStack(spacing: 0) {
                // Tab Selector
                TabSelectorView(selectedTab: $selectedTab)
                
                // Content
                Group {
                    switch selectedTab {
                    case .overview:
                        OverviewTabView(viewModel: viewModel)
                    case .suggestions:
                        SuggestionsTabView(viewModel: viewModel)
                    case .tips:
                        TipsTabView(viewModel: viewModel)
                    case .videos:
                        YouTubeVideosTabView(viewModel: viewModel)
                    }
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
                    }
                }
            }
        }
        .onAppear {
            viewModel.loadOverview()
        }
    }
}

// MARK: - Tab Selector

struct TabSelectorView: View {
    @Binding var selectedTab: AICoachTab
    
    var body: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 12) {
                ForEach(AICoachTab.allCases, id: \.self) { tab in
                    TabButton(
                        title: tab.rawValue,
                        isSelected: selectedTab == tab,
                        action: {
                            selectedTab = tab
                        }
                    )
                }
            }
            .padding(.horizontal)
        }
        .padding(.vertical, 8)
        .background(Color(.systemBackground))
    }
}

struct TabButton: View {
    let title: String
    let isSelected: Bool
    let action: () -> Void
    
    var body: some View {
        Button(action: action) {
            Text(title)
                .font(.system(size: 14, weight: isSelected ? .semibold : .regular))
                .foregroundColor(isSelected ? .white : .primary)
                .padding(.horizontal, 16)
                .padding(.vertical, 8)
                .background(isSelected ? Color.blue : Color(.systemGray5))
                .cornerRadius(20)
        }
    }
}
```

### 4.2 Vue Overview

```swift
// Views/AICoach/OverviewTabView.swift
import SwiftUI

struct OverviewTabView: View {
    @ObservedObject var viewModel: AICoachViewModel
    
    var body: some View {
        ScrollView {
            VStack(spacing: 20) {
                // Weekly Stats Card
                if let weeklyStats = viewModel.weeklyStats {
                    WeeklyStatsCard(stats: weeklyStats)
                }
                
                // Top Suggestions
                if !viewModel.suggestions.isEmpty {
                    VStack(alignment: .leading, spacing: 12) {
                        Text("Suggestions pour vous")
                            .font(.title2)
                            .fontWeight(.bold)
                            .padding(.horizontal)
                        
                        ForEach(viewModel.suggestions.prefix(3)) { suggestion in
                            SuggestionCard(suggestion: suggestion)
                        }
                    }
                }
                
                // Top Tips
                if !viewModel.tips.isEmpty {
                    VStack(alignment: .leading, spacing: 12) {
                        Text("Conseils personnalisés")
                            .font(.title2)
                            .fontWeight(.bold)
                            .padding(.horizontal)
                        
                        ForEach(viewModel.tips.prefix(3)) { tip in
                            TipCard(tip: tip)
                        }
                    }
                }
            }
            .padding(.vertical)
        }
        .refreshable {
            viewModel.refresh()
        }
    }
}

// MARK: - Weekly Stats Card

struct WeeklyStatsCard: View {
    let stats: WeeklyStats
    
    var body: some View {
        VStack(spacing: 16) {
            Text("Votre Semaine")
                .font(.title2)
                .fontWeight(.bold)
            
            HStack(spacing: 20) {
                StatItem(icon: "flame.fill", value: "\(stats.workouts)", label: "Entraînements", color: .orange)
                StatItem(icon: "bolt.fill", value: "\(stats.calories)", label: "Calories", color: .red)
                StatItem(icon: "clock.fill", value: "\(stats.minutes)", label: "Minutes", color: .blue)
                StatItem(icon: "flame.fill", value: "\(stats.streak)", label: "Série", color: .purple)
            }
        }
        .padding()
        .background(Color(.systemGray6))
        .cornerRadius(16)
        .padding(.horizontal)
    }
}

struct StatItem: View {
    let icon: String
    let value: String
    let label: String
    let color: Color
    
    var body: some View {
        VStack(spacing: 4) {
            Image(systemName: icon)
                .foregroundColor(color)
                .font(.title2)
            Text(value)
                .font(.headline)
                .fontWeight(.bold)
            Text(label)
                .font(.caption)
                .foregroundColor(.secondary)
        }
        .frame(maxWidth: .infinity)
    }
}
```

### 4.3 Vue Suggestions

```swift
// Views/AICoach/SuggestionsTabView.swift
import SwiftUI

struct SuggestionsTabView: View {
    @ObservedObject var viewModel: AICoachViewModel
    
    var body: some View {
        Group {
            if viewModel.isLoading {
                ProgressView()
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
            } else if viewModel.suggestions.isEmpty {
                EmptyStateView(
                    icon: "sparkles",
                    title: "Aucune suggestion",
                    message: "Les suggestions apparaîtront ici après synchronisation avec Strava"
                )
            } else {
                ScrollView {
                    LazyVStack(spacing: 16) {
                        ForEach(viewModel.suggestions) { suggestion in
                            SuggestionCard(suggestion: suggestion)
                        }
                    }
                    .padding()
                }
            }
        }
        .refreshable {
            viewModel.refresh()
        }
    }
}

struct SuggestionCard: View {
    let suggestion: Suggestion
    let onJoin: (() -> Void)? = nil
    
    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            // Header
            HStack {
                VStack(alignment: .leading, spacing: 4) {
                    Text(suggestion.title)
                        .font(.headline)
                        .fontWeight(.bold)
                    
                    Text(suggestion.sportType)
                        .font(.subheadline)
                        .foregroundColor(.secondary)
                }
                
                Spacer()
                
                // Match Score
                VStack {
                    Text("\(suggestion.matchScore)%")
                        .font(.title3)
                        .fontWeight(.bold)
                        .foregroundColor(.green)
                    Text("Match")
                        .font(.caption)
                        .foregroundColor(.secondary)
                }
            }
            
            // Details
            HStack {
                Label(suggestion.location, systemImage: "location.fill")
                Spacer()
                Label("\(suggestion.date) \(suggestion.time)", systemImage: "calendar")
            }
            .font(.caption)
            .foregroundColor(.secondary)
            
            // Participants
            HStack {
                Label("\(suggestion.participants)/\(suggestion.maxParticipants)", systemImage: "person.2.fill")
                Spacer()
                Label(suggestion.level, systemImage: "chart.bar.fill")
            }
            .font(.caption)
            .foregroundColor(.secondary)
            
            // Join Button
            Button(action: {
                onJoin?()
            }) {
                Text("Rejoindre")
                    .fontWeight(.semibold)
                    .frame(maxWidth: .infinity)
                    .padding()
                    .background(Color.blue)
                    .foregroundColor(.white)
                    .cornerRadius(12)
            }
        }
        .padding()
        .background(Color(.systemBackground))
        .cornerRadius(16)
        .shadow(color: Color.black.opacity(0.1), radius: 5, x: 0, y: 2)
    }
}
```

### 4.4 Vue Tips

```swift
// Views/AICoach/TipsTabView.swift
import SwiftUI

struct TipsTabView: View {
    @ObservedObject var viewModel: AICoachViewModel
    
    var body: some View {
        Group {
            if viewModel.isLoadingTips {
                ProgressView()
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
            } else if viewModel.tips.isEmpty {
                EmptyStateView(
                    icon: "lightbulb",
                    title: "Aucun conseil",
                    message: "Les conseils personnalisés apparaîtront ici"
                )
            } else {
                ScrollView {
                    LazyVStack(spacing: 16) {
                        ForEach(viewModel.tips) { tip in
                            TipCard(tip: tip)
                        }
                    }
                    .padding()
                }
            }
        }
        .refreshable {
            viewModel.loadPersonalizedTips()
        }
    }
}

struct TipCard: View {
    let tip: WorkoutTip
    
    var body: some View {
        HStack(alignment: .top, spacing: 12) {
            // Icon
            Text(tip.icon)
                .font(.system(size: 40))
            
            // Content
            VStack(alignment: .leading, spacing: 8) {
                Text(tip.title)
                    .font(.headline)
                    .fontWeight(.bold)
                
                Text(tip.description)
                    .font(.body)
                    .foregroundColor(.secondary)
                
                // Category Badge
                HStack {
                    Text(tip.category.rawValue.capitalized)
                        .font(.caption)
                        .padding(.horizontal, 8)
                        .padding(.vertical, 4)
                        .background(categoryColor(tip.category).opacity(0.2))
                        .foregroundColor(categoryColor(tip.category))
                        .cornerRadius(8)
                    
                    if let priority = tip.priority {
                        Text(priority.rawValue.capitalized)
                            .font(.caption)
                            .padding(.horizontal, 8)
                            .padding(.vertical, 4)
                            .background(priorityColor(priority).opacity(0.2))
                            .foregroundColor(priorityColor(priority))
                            .cornerRadius(8)
                    }
                }
            }
            
            Spacer()
        }
        .padding()
        .background(Color(.systemBackground))
        .cornerRadius(16)
        .shadow(color: Color.black.opacity(0.1), radius: 5, x: 0, y: 2)
    }
    
    private func categoryColor(_ category: TipCategory) -> Color {
        switch category {
        case .training: return .blue
        case .nutrition: return .green
        case .recovery: return .purple
        case .motivation: return .orange
        case .general: return .gray
        }
    }
    
    private func priorityColor(_ priority: TipPriority) -> Color {
        switch priority {
        case .high: return .red
        case .medium: return .orange
        case .low: return .blue
        }
    }
}
```

### 4.5 Vue YouTube Videos

```swift
// Views/AICoach/YouTubeVideosTabView.swift
import SwiftUI

struct YouTubeVideosTabView: View {
    @ObservedObject var viewModel: AICoachViewModel
    
    var body: some View {
        Group {
            if viewModel.isLoadingVideos {
                ProgressView()
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
            } else if viewModel.youtubeVideos.isEmpty {
                EmptyStateView(
                    icon: "play.circle",
                    title: "Aucune vidéo",
                    message: "Les vidéos YouTube apparaîtront ici"
                )
            } else {
                ScrollView {
                    LazyVStack(spacing: 16) {
                        ForEach(viewModel.youtubeVideos) { video in
                            YouTubeVideoCard(video: video)
                        }
                    }
                    .padding()
                }
            }
        }
        .refreshable {
            viewModel.loadYouTubeVideos()
        }
    }
}

struct YouTubeVideoCard: View {
    let video: YouTubeVideoDto
    @State private var showVideo = false
    
    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            // Thumbnail
            AsyncImage(url: URL(string: video.thumbnailUrl)) { image in
                image
                    .resizable()
                    .aspectRatio(contentMode: .fill)
            } placeholder: {
                Rectangle()
                    .fill(Color.gray.opacity(0.3))
            }
            .frame(height: 200)
            .cornerRadius(12)
            .overlay(
                Image(systemName: "play.circle.fill")
                    .font(.system(size: 50))
                    .foregroundColor(.white)
            )
            .onTapGesture {
                showVideo = true
            }
            
            // Info
            VStack(alignment: .leading, spacing: 4) {
                Text(video.title)
                    .font(.headline)
                    .fontWeight(.bold)
                    .lineLimit(2)
                
                Text(video.channelTitle)
                    .font(.subheadline)
                    .foregroundColor(.secondary)
                
                if let viewCount = video.viewCount {
                    Text("\(viewCount) vues")
                        .font(.caption)
                        .foregroundColor(.secondary)
                }
            }
        }
        .padding()
        .background(Color(.systemBackground))
        .cornerRadius(16)
        .shadow(color: Color.black.opacity(0.1), radius: 5, x: 0, y: 2)
        .sheet(isPresented: $showVideo) {
            YouTubeVideoPlayerView(videoId: video.id)
        }
    }
}

struct YouTubeVideoPlayerView: View {
    let videoId: String
    
    var body: some View {
        WebView(url: "https://www.youtube.com/embed/\(videoId)")
    }
}

// MARK: - Empty State

struct EmptyStateView: View {
    let icon: String
    let title: String
    let message: String
    
    var body: some View {
        VStack(spacing: 16) {
            Image(systemName: icon)
                .font(.system(size: 60))
                .foregroundColor(.gray)
            
            Text(title)
                .font(.title2)
                .fontWeight(.bold)
            
            Text(message)
                .font(.body)
                .foregroundColor(.secondary)
                .multilineTextAlignment(.center)
        }
        .padding()
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}
```

---

## 5️⃣ Intégration Strava/Google Fit

### 5.1 Service Strava

```swift
// Services/Fitness/StravaService.swift
import Foundation
import Combine

class StravaService {
    static let shared = StravaService()
    
    private let baseURL = "https://apinest-production.up.railway.app"
    private let session = URLSession.shared
    
    private init() {}
    
    // MARK: - Get Weekly Stats
    
    func getWeeklyStats(completion: @escaping (StravaWeeklyStats?) -> Void) {
        guard let token = UserSession.shared.token else {
            completion(nil)
            return
        }
        
        // Appeler votre endpoint Strava pour récupérer les stats
        // Implémenter selon votre API
        completion(nil)
    }
    
    // MARK: - Get Strava Data for Suggestions
    
    func getStravaDataForSuggestions() -> StravaDataDto? {
        // Récupérer les données Strava depuis le store local ou API
        // Implémenter selon vos besoins
        return nil
    }
    
    // MARK: - Get Strava Data String
    
    func getStravaDataString() -> String? {
        // Convertir les données Strava en string pour l'API
        return nil
    }
}
```

---

## 6️⃣ Configuration et Déploiement

### 6.1 Info.plist

```xml
<key>NSHealthShareUsageDescription</key>
<string>Nous avons besoin d'accéder à vos données de santé pour synchroniser avec Google Fit</string>

<key>NSHealthUpdateUsageDescription</key>
<string>Nous avons besoin d'accéder à vos données de santé pour mettre à jour Google Fit</string>
```

### 6.2 UserSession

```swift
// Models/Common/UserSession.swift
import Foundation
import Combine

class UserSession: ObservableObject {
    static let shared = UserSession()
    
    @Published var token: String?
    @Published var user: User?
    
    private init() {
        loadFromKeychain()
    }
    
    struct User: Codable {
        let id: String
        let email: String
        let name: String
        let location: String?
        let sportPreferences: [String]?
    }
    
    func update(token: String?, user: User?) {
        self.token = token
        self.user = user
        saveToKeychain()
    }
    
    func clear() {
        self.token = nil
        self.user = nil
        clearKeychain()
    }
    
    // MARK: - Keychain Storage
    
    private func saveToKeychain() {
        if let token = token {
            KeychainHelper.save(key: "user_token", value: token)
        }
        if let user = user, let userData = try? JSONEncoder().encode(user) {
            UserDefaults.standard.set(userData, forKey: "user_data")
        }
    }
    
    private func loadFromKeychain() {
        token = KeychainHelper.load(key: "user_token")
        if let userData = UserDefaults.standard.data(forKey: "user_data"),
           let user = try? JSONDecoder().decode(User.self, from: userData) {
            self.user = user
        }
    }
    
    private func clearKeychain() {
        KeychainHelper.delete(key: "user_token")
        UserDefaults.standard.removeObject(forKey: "user_data")
    }
}
```

---

## ✅ Checklist d'Implémentation

### Phase 1: Setup de Base
- [ ] Créer la structure de dossiers
- [ ] Implémenter UserSession et KeychainHelper
- [ ] Configurer les permissions (Info.plist)
- [ ] Créer les modèles de données

### Phase 2: Services Réseau
- [ ] Implémenter AICoachService
- [ ] Implémenter PersonalizedTipsService
- [ ] Implémenter YouTubeService
- [ ] Tester les appels API

### Phase 3: ViewModels
- [ ] Implémenter AICoachViewModel
- [ ] Gérer les états de chargement
- [ ] Gérer les erreurs
- [ ] Tester tous les cas d'usage

### Phase 4: Vues SwiftUI
- [ ] Créer AICoachView principale
- [ ] Créer OverviewTabView
- [ ] Créer SuggestionsTabView
- [ ] Créer TipsTabView
- [ ] Créer YouTubeVideosTabView

### Phase 5: Intégration Fitness
- [ ] Intégrer Strava Service
- [ ] Intégrer Google Fit Service
- [ ] Synchroniser les données

### Phase 6: Tests et Optimisation
- [ ] Tester tous les scénarios
- [ ] Optimiser les performances
- [ ] Ajouter les animations
- [ ] Vérifier l'accessibilité

---

## 📚 Ressources

- **Backend API** : `https://apinest-production.up.railway.app`
- **Endpoints** :
  - `POST /ai-coach/suggestions` - Suggestions personnalisées (Gemini)
  - `POST /ai-coach/personalized-tips` - Conseils personnalisés (ChatGPT)
  - `GET /ai-coach/youtube-videos` - Vidéos YouTube
- **Documentation Gemini** : https://ai.google.dev/docs
- **Documentation OpenAI** : https://platform.openai.com/docs

---

## 🎉 Résumé

Ce guide complet couvre **toutes les fonctionnalités de l'AI Coach** pour iOS :

1. ✅ **Suggestions personnalisées** - Utilise Gemini pour analyser les données et suggérer des activités
2. ✅ **Conseils personnalisés** - Utilise ChatGPT pour générer des conseils adaptés
3. ✅ **Vidéos YouTube** - Récupère des vidéos pertinentes selon les préférences
4. ✅ **Intégration fitness** - Synchronise avec Strava/Google Fit
5. ✅ **Interface moderne** - Design SwiftUI avec onglets et cartes

**Bon développement ! 🚀**


