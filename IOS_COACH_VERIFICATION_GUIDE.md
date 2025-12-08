# 📱 Guide iOS - Vérification Coach avec AI (ChatGPT)

## 🎯 Vue d'Ensemble

Ce guide explique comment implémenter la vérification de coach avec ChatGPT dans une application iOS avec SwiftUI. Cette fonctionnalité permet de vérifier si un utilisateur est un coach professionnel en analysant les données du formulaire et les documents/images fournis.

### Fonctionnalités

- ✅ Envoi des données du formulaire de vérification
- ✅ Upload de documents/images (certifications, ID, licences)
- ✅ Analyse par ChatGPT (OpenAI)
- ✅ Affichage du résultat avec score de confiance
- ✅ Affichage des raisons de vérification
- ✅ Gestion des erreurs et mode fallback
- ✅ Persistance locale et backend (MongoDB)
- ✅ Écran "Compte Déjà Vérifié" si l'utilisateur est déjà vérifié
- ✅ Possibilité de modifier les données pour améliorer le score

---

## 🏗️ Architecture

### Structure des Couches

```
📁 Models/
  ├── CoachVerificationModels.swift          # Modèles de données
  ├── VerificationApplication.swift           # Modèle de demande
  └── CoachVerificationStore.swift            # Store local

📁 Services/
  ├── CoachVerificationService.swift          # Service API
  ├── UserProfileService.swift                # Service profil utilisateur
  └── FileUploadService.swift                 # Service upload fichiers

📁 ViewModels/
  ├── ApplyVerificationViewModel.swift        # ViewModel principal
  └── CoachVerifiedViewModel.swift           # ViewModel pour écran vérifié

📁 Views/
  ├── ApplyVerificationView.swift             # Écran formulaire
  ├── AlreadyVerifiedView.swift               # Écran "Compte Déjà Vérifié"
  ├── CoachVerifiedView.swift                 # Écran "Coach Vérifié!"
  ├── CoachVerificationFailedAlert.swift      # Alerte échec
  └── DocumentUploadView.swift                # Composant upload

📁 Utilities/
  ├── UserSession.swift                      # Gestion session utilisateur
  └── NetworkManager.swift                   # Gestion réseau
```

---

## 📦 Models

### 1. CoachVerificationModels.swift

```swift
import Foundation

// MARK: - Request Models

struct CoachVerificationRequest: Codable {
    let userType: String
    let fullName: String
    let email: String
    let about: String
    let specialization: String
    let yearsOfExperience: String
    let certifications: String
    let location: String
    let documents: [String] // URLs des images/documents
    let note: String?
    
    enum CodingKeys: String, CodingKey {
        case userType
        case fullName
        case email
        case about
        case specialization
        case yearsOfExperience
        case certifications
        case location
        case documents
        case note
    }
}

// MARK: - Response Models

struct CoachVerificationResponse: Codable {
    let isCoach: Bool
    let confidenceScore: Double // 0.0 à 1.0
    let verificationReasons: [String]
    let aiAnalysis: String?
    let documentAnalysis: DocumentAnalysisResult?
}

struct DocumentAnalysisResult: Codable {
    let documentsVerified: Int
    let totalDocuments: Int
    let documentTypes: [String]
    let isValid: Bool
}

// MARK: - UI State Models

struct ApplyVerificationState {
    var isLoading: Bool = false
    var error: String? = nil
    var selectedUserType: String = ""
    var fullName: String = ""
    var email: String = ""
    var about: String = ""
    var specialization: String = ""
    var yearsOfExperience: String = ""
    var certifications: String = ""
    var location: String = ""
    var website: String = ""
    var clubName: String = ""
    var sportFocus: String = ""
    var country: String = ""
    var documents: [String] = []
    var note: String = ""
    
    // Form options
    var userTypes: [String] = []
    var countries: [String] = []
    var yearsOptions: [String] = []
}

struct VerificationData {
    let isVerified: Bool
    let coachName: String
    let confidenceScore: Double
    let verificationReasons: [String]
}
```

### 2. CoachVerificationStore.swift (Persistance Locale)

```swift
import Foundation

class CoachVerificationStore {
    static let shared = CoachVerificationStore()
    
    private let userDefaults = UserDefaults.standard
    private let isVerifiedKey = "coach_verification_is_verified"
    private let coachNameKey = "coach_verification_coach_name"
    private let confidenceScoreKey = "coach_verification_confidence_score"
    private let verificationReasonsKey = "coach_verification_reasons"
    
    private init() {}
    
    // MARK: - Save
    
    func saveVerificationStatus(
        isVerified: Bool,
        coachName: String,
        confidenceScore: Double,
        verificationReasons: [String]
    ) {
        userDefaults.set(isVerified, forKey: isVerifiedKey)
        userDefaults.set(coachName, forKey: coachNameKey)
        userDefaults.set(confidenceScore, forKey: confidenceScoreKey)
        userDefaults.set(verificationReasons, forKey: verificationReasonsKey)
        userDefaults.synchronize()
    }
    
    // MARK: - Get
    
    func isCoachVerified() -> Bool {
        return userDefaults.bool(forKey: isVerifiedKey)
    }
    
    func getCoachName() -> String {
        return userDefaults.string(forKey: coachNameKey) ?? ""
    }
    
    func getConfidenceScore() -> Double {
        return userDefaults.double(forKey: confidenceScoreKey)
    }
    
    func getVerificationReasons() -> [String] {
        return userDefaults.stringArray(forKey: verificationReasonsKey) ?? []
    }
    
    func getVerificationData() -> VerificationData? {
        guard isCoachVerified() else { return nil }
        return VerificationData(
            isVerified: true,
            coachName: getCoachName(),
            confidenceScore: getConfidenceScore(),
            verificationReasons: getVerificationReasons()
        )
    }
    
    // MARK: - Clear
    
    func clearVerificationStatus() {
        userDefaults.removeObject(forKey: isVerifiedKey)
        userDefaults.removeObject(forKey: coachNameKey)
        userDefaults.removeObject(forKey: confidenceScoreKey)
        userDefaults.removeObject(forKey: verificationReasonsKey)
        userDefaults.synchronize()
    }
}
```

### 3. UserSession.swift

```swift
import Foundation

class UserSession: ObservableObject {
    static let shared = UserSession()
    
    @Published var token: String?
    @Published var user: User?
    
    private init() {}
    
    struct User: Codable {
        let id: String
        let email: String
        let name: String
        let location: String
    }
    
    func update(token: String?, user: User?) {
        self.token = token
        self.user = user
    }
    
    func clear() {
        self.token = nil
        self.user = nil
    }
}
```

---

## 🔌 Services

### 1. CoachVerificationService.swift

```swift
import Foundation
import Combine

class CoachVerificationService {
    static let shared = CoachVerificationService()
    
    private let baseURL = "https://apinest-production.up.railway.app"
    private let session = URLSession.shared
    
    private init() {}
    
    // MARK: - Verify Coach with AI
    
    func verifyCoachWithAI(
        request: CoachVerificationRequest,
        token: String
    ) -> AnyPublisher<CoachVerificationResponse, Error> {
        guard let url = URL(string: "\(baseURL)/coach-verification/verify-with-ai") else {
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
            .decode(type: CoachVerificationResponse.self, decoder: JSONDecoder())
            .eraseToAnyPublisher()
    }
    
    // MARK: - Upload Document
    
    func uploadDocument(
        imageData: Data,
        fileName: String,
        token: String
    ) -> AnyPublisher<String, Error> {
        guard let url = URL(string: "\(baseURL)/coach-verification/upload-document") else {
            return Fail(error: URLError(.badURL))
                .eraseToAnyPublisher()
        }
        
        var urlRequest = URLRequest(url: url)
        urlRequest.httpMethod = "POST"
        urlRequest.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        
        let boundary = UUID().uuidString
        urlRequest.setValue("multipart/form-data; boundary=\(boundary)", forHTTPHeaderField: "Content-Type")
        
        var body = Data()
        
        // Add file data
        body.append("--\(boundary)\r\n".data(using: .utf8)!)
        body.append("Content-Disposition: form-data; name=\"file\"; filename=\"\(fileName)\"\r\n".data(using: .utf8)!)
        body.append("Content-Type: image/jpeg\r\n\r\n".data(using: .utf8)!)
        body.append(imageData)
        body.append("\r\n".data(using: .utf8)!)
        body.append("--\(boundary)--\r\n".data(using: .utf8)!)
        
        urlRequest.httpBody = body
        
        return session.dataTaskPublisher(for: urlRequest)
            .tryMap { data, response -> String in
                guard let httpResponse = response as? HTTPURLResponse,
                      (200...299).contains(httpResponse.statusCode) else {
                    throw URLError(.badServerResponse)
                }
                
                if let json = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
                   let url = json["url"] as? String {
                    return url
                }
                
                throw URLError(.cannotDecodeContentData)
            }
            .eraseToAnyPublisher()
    }
}
```

### 2. UserProfileService.swift

```swift
import Foundation
import Combine

class UserProfileService {
    static let shared = UserProfileService()
    
    private let baseURL = "https://apinest-production.up.railway.app"
    private let session = URLSession.shared
    
    private init() {}
    
    // MARK: - Get Profile
    
    struct UserProfileResponse: Codable {
        let id: String?
        let _id: String?
        let email: String?
        let name: String?
        let location: String?
        let about: String?
        let sportsInterests: [String]?
        let isCoachVerified: Bool?
        let coachVerificationData: CoachVerificationDataDto?
    }
    
    struct CoachVerificationDataDto: Codable {
        let coachName: String?
        let confidenceScore: Double?
        let verificationReasons: [String]?
    }
    
    func getProfile(token: String) -> AnyPublisher<UserProfileResponse, Error> {
        guard let url = URL(string: "\(baseURL)/users/profile") else {
            return Fail(error: URLError(.badURL))
                .eraseToAnyPublisher()
        }
        
        var urlRequest = URLRequest(url: url)
        urlRequest.httpMethod = "GET"
        urlRequest.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        
        return session.dataTaskPublisher(for: urlRequest)
            .map(\.data)
            .decode(type: UserProfileResponse.self, decoder: JSONDecoder())
            .eraseToAnyPublisher()
    }
    
    // MARK: - Update Coach Verification Status
    
    struct UpdateVerificationRequest: Codable {
        let isCoachVerified: Bool
        let coachName: String?
        let confidenceScore: Double?
        let verificationReasons: [String]?
    }
    
    func updateCoachVerificationStatus(
        userId: String,
        request: UpdateVerificationRequest,
        token: String
    ) -> AnyPublisher<UserProfileResponse, Error> {
        guard let url = URL(string: "\(baseURL)/users/\(userId)/coach-verification") else {
            return Fail(error: URLError(.badURL))
                .eraseToAnyPublisher()
        }
        
        var urlRequest = URLRequest(url: url)
        urlRequest.httpMethod = "PATCH"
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
            .decode(type: UserProfileResponse.self, decoder: JSONDecoder())
            .eraseToAnyPublisher()
    }
}
```

---

## 🎯 ViewModels

### 1. ApplyVerificationViewModel.swift

```swift
import Foundation
import Combine
import SwiftUI

@MainActor
class ApplyVerificationViewModel: ObservableObject {
    // MARK: - Published Properties
    
    @Published var state = ApplyVerificationState()
    @Published var verificationResult: CoachVerificationResponse?
    @Published var isAlreadyVerified: VerificationData?
    @Published var showCoachVerified = false
    
    // MARK: - Private Properties
    
    private let verificationService = CoachVerificationService.shared
    private let profileService = UserProfileService.shared
    private let verificationStore = CoachVerificationStore.shared
    private var cancellables = Set<AnyCancellable>()
    
    // MARK: - Initialization
    
    init() {
        checkIfAlreadyVerified()
        loadFormOptions()
    }
    
    // MARK: - Check If Already Verified
    
    func checkIfAlreadyVerified() {
        guard let token = UserSession.shared.token else {
            print("⚠️ No token available, skipping verification check")
            return
        }
        
        // D'abord vérifier le store local
        if let localData = verificationStore.getVerificationData() {
            print("✅ Found verification in local store")
            isAlreadyVerified = localData
            return
        }
        
        // Ensuite vérifier le backend
        print("🔍 Checking verification status from backend...")
        profileService.getProfile(token: token)
            .receive(on: DispatchQueue.main)
            .sink(
                receiveCompletion: { completion in
                    if case .failure(let error) = completion {
                        print("❌ Error fetching profile: \(error.localizedDescription)")
                    }
                },
                receiveValue: { [weak self] profile in
                    guard let self = self else { return }
                    
                    if profile.isCoachVerified == true,
                       let verificationData = profile.coachVerificationData {
                        let coachName = verificationData.coachName ?? profile.name ?? "Coach"
                        let confidenceScore = verificationData.confidenceScore ?? 0.0
                        let verificationReasons = verificationData.verificationReasons ?? []
                        
                        let verificationDataObj = VerificationData(
                            isVerified: true,
                            coachName: coachName,
                            confidenceScore: confidenceScore,
                            verificationReasons: verificationReasons
                        )
                        
                        // Sauvegarder dans le store local
                        self.verificationStore.saveVerificationStatus(
                            isVerified: true,
                            coachName: coachName,
                            confidenceScore: confidenceScore,
                            verificationReasons: verificationReasons
                        )
                        
                        self.isAlreadyVerified = verificationDataObj
                        print("✅ User is already verified as coach")
                    } else {
                        print("⚠️ User is not verified as coach")
                        self.isAlreadyVerified = nil
                    }
                }
            )
            .store(in: &cancellables)
    }
    
    // MARK: - Load Form Options
    
    func loadFormOptions() {
        // Charger les options du formulaire depuis le backend ou utiliser des valeurs par défaut
        state.userTypes = ["Coach / Trainer", "Club Owner", "Athlete"]
        state.countries = ["Tunisia", "France", "USA", "UK"]
        state.yearsOptions = (1...50).map { "\($0) years" }
        
        // Initialiser avec les valeurs par défaut
        if state.selectedUserType.isEmpty {
            state.selectedUserType = state.userTypes.first ?? ""
        }
        if state.country.isEmpty {
            state.country = state.countries.first ?? ""
        }
        
        // Initialiser l'email depuis la session
        state.email = UserSession.shared.user?.email ?? ""
    }
    
    // MARK: - Load Existing Data
    
    func loadExistingData() {
        guard let token = UserSession.shared.token else {
            print("⚠️ No token available, cannot load existing data")
            return
        }
        
        print("📥 Loading existing verification data from backend...")
        profileService.getProfile(token: token)
            .receive(on: DispatchQueue.main)
            .sink(
                receiveCompletion: { completion in
                    if case .failure(let error) = completion {
                        print("❌ Error loading existing data: \(error.localizedDescription)")
                    }
                },
                receiveValue: { [weak self] profile in
                    guard let self = self else { return }
                    
                    print("✅ Profile loaded: name=\(profile.name ?? ""), about=\(profile.about ?? ""), location=\(profile.location ?? "")")
                    
                    // Extraire les informations depuis les raisons de vérification
                    var extractedYearsOfExperience = ""
                    var extractedCertifications = ""
                    var extractedSpecialization = ""
                    
                    let allReasons = (profile.coachVerificationData?.verificationReasons ?? []) +
                                   (self.verificationStore.getVerificationReasons())
                    
                    for reason in allReasons {
                        // Extraire les années d'expérience
                        if let yearsMatch = reason.range(of: #"(\d+)\s*(?:years?|années?|ans?)"#, options: .regularExpression),
                           extractedYearsOfExperience.isEmpty {
                            let yearsString = String(reason[yearsMatch])
                            if let years = yearsString.components(separatedBy: CharacterSet.decimalDigits.inverted)
                                .compactMap({ Int($0) }).first {
                                extractedYearsOfExperience = "\(years) years"
                            }
                        }
                        
                        // Extraire les certifications
                        if reason.lowercased().contains("certification") ||
                           reason.lowercased().contains("licence") ||
                           reason.lowercased().contains("diplôme") {
                            if extractedCertifications.isEmpty {
                                extractedCertifications = reason
                            } else {
                                extractedCertifications += ", \(reason)"
                            }
                        }
                        
                        // Extraire la spécialisation
                        if reason.lowercased().contains("spécialisation") ||
                           reason.lowercased().contains("specialization") {
                            if let colonRange = reason.range(of: ":") {
                                extractedSpecialization = String(reason[colonRange.upperBound...]).trimmingCharacters(in: .whitespaces)
                            }
                        }
                    }
                    
                    // Générer un texte "about" par défaut si vide
                    let defaultAbout: String
                    if let about = profile.about, !about.isEmpty {
                        defaultAbout = about
                    } else {
                        var parts: [String] = []
                        if let name = profile.name {
                            parts.append("Je suis \(name)")
                        }
                        if !extractedYearsOfExperience.isEmpty {
                            parts.append("avec \(extractedYearsOfExperience) d'expérience")
                        }
                        if let sport = profile.sportsInterests?.first {
                            parts.append("spécialisé en \(sport)")
                        }
                        if let location = profile.location {
                            parts.append("basé à \(location)")
                        }
                        defaultAbout = parts.isEmpty ?
                            "Coach passionné avec de l'expérience dans le domaine du sport et du fitness." :
                            parts.joined(separator: ". ") + "."
                    }
                    
                    // Pré-remplir le formulaire
                    self.state.fullName = profile.name ?? self.state.fullName
                    self.state.email = profile.email ?? self.state.email
                    self.state.about = defaultAbout
                    self.state.location = profile.location ?? self.state.location
                    self.state.specialization = extractedSpecialization.isEmpty ?
                        (profile.sportsInterests?.joined(separator: ", ") ?? self.state.specialization) :
                        extractedSpecialization
                    self.state.yearsOfExperience = extractedYearsOfExperience.isEmpty ?
                        self.state.yearsOfExperience : extractedYearsOfExperience
                    self.state.certifications = extractedCertifications.isEmpty ?
                        self.state.certifications : extractedCertifications
                    
                    print("✅ Form pre-filled with existing data")
                }
            )
            .store(in: &cancellables)
    }
    
    // MARK: - Submit Verification
    
    func submit() {
        // Validation
        guard !state.fullName.isEmpty else {
            state.error = "Le nom complet est requis pour la vérification"
            return
        }
        
        let email = state.email.isEmpty ? (UserSession.shared.user?.email ?? "") : state.email
        guard !email.isEmpty else {
            state.error = "L'email est requis pour la vérification"
            return
        }
        
        guard email.isValidEmail else {
            state.error = "Format d'email invalide"
            return
        }
        
        guard !state.about.isEmpty else {
            state.error = "Le champ 'À propos' est requis pour la vérification"
            return
        }
        
        guard let token = UserSession.shared.token else {
            state.error = "Vous devez être connecté pour soumettre une vérification"
            return
        }
        
        state.isLoading = true
        state.error = nil
        
        // Créer la requête
        let request = CoachVerificationRequest(
            userType: state.selectedUserType.isEmpty ? (state.userTypes.first ?? "") : state.selectedUserType,
            fullName: state.fullName,
            email: email,
            about: state.about,
            specialization: state.specialization,
            yearsOfExperience: state.yearsOfExperience,
            certifications: state.certifications,
            location: state.location,
            documents: state.documents,
            note: state.note.isEmpty ? nil : state.note
        )
        
        // Vérifier avec l'IA
        verificationService.verifyCoachWithAI(request: request, token: token)
            .receive(on: DispatchQueue.main)
            .sink(
                receiveCompletion: { [weak self] completion in
                    guard let self = self else { return }
                    self.state.isLoading = false
                    
                    if case .failure(let error) = completion {
                        // Parser les erreurs du backend
                        if let urlError = error as? URLError,
                           let httpResponse = urlError.userInfo[NSURLErrorKey] as? HTTPURLResponse,
                           let data = urlError.userInfo["data"] as? Data,
                           let errorDict = try? JSONSerialization.jsonObject(with: data) as? [String: Any] {
                            
                            if let messages = errorDict["message"] as? [String] {
                                self.state.error = messages.joined(separator: ", ")
                            } else if let message = errorDict["message"] as? String {
                                self.state.error = message
                            } else {
                                self.state.error = "Erreur lors de la vérification AI: \(error.localizedDescription)"
                            }
                        } else {
                            self.state.error = "Erreur lors de la vérification AI: \(error.localizedDescription)"
                        }
                    }
                },
                receiveValue: { [weak self] response in
                    guard let self = self else { return }
                    self.state.isLoading = false
                    self.verificationResult = response
                    
                    if response.isCoach {
                        let coachName = self.state.fullName.isEmpty ? "Coach" : self.state.fullName
                        
                        // Sauvegarder localement
                        self.verificationStore.saveVerificationStatus(
                            isVerified: true,
                            coachName: coachName,
                            confidenceScore: response.confidenceScore,
                            verificationReasons: response.verificationReasons
                        )
                        
                        // Mettre à jour isAlreadyVerified
                        self.isAlreadyVerified = VerificationData(
                            isVerified: true,
                            coachName: coachName,
                            confidenceScore: response.confidenceScore,
                            verificationReasons: response.verificationReasons
                        )
                        
                        // Enregistrer dans MongoDB
                        if let userId = UserSession.shared.user?.id {
                            let updateRequest = UserProfileService.UpdateVerificationRequest(
                                isCoachVerified: true,
                                coachName: coachName,
                                confidenceScore: response.confidenceScore,
                                verificationReasons: response.verificationReasons
                            )
                            
                            self.profileService.updateCoachVerificationStatus(
                                userId: userId,
                                request: updateRequest,
                                token: token
                            )
                            .receive(on: DispatchQueue.main)
                            .sink(
                                receiveCompletion: { completion in
                                    if case .failure(let error) = completion {
                                        print("❌ Failed to save verification to MongoDB: \(error.localizedDescription)")
                                    } else {
                                        print("✅ Verification saved to MongoDB")
                                        // Recharger les données
                                        self.checkIfAlreadyVerified()
                                    }
                                },
                                receiveValue: { _ in }
                            )
                            .store(in: &self.cancellables)
                        }
                        
                        // Afficher la page "Coach Vérifié!"
                        self.showCoachVerified = true
                    }
                }
            )
            .store(in: &cancellables)
    }
    
    // MARK: - Dismiss Result
    
    func dismissVerificationResult() {
        verificationResult = nil
    }
}

// MARK: - Email Validation Extension

extension String {
    var isValidEmail: Bool {
        let emailRegex = "[A-Z0-9a-z._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,64}"
        let emailPredicate = NSPredicate(format: "SELF MATCHES %@", emailRegex)
        return emailPredicate.evaluate(with: self)
    }
}
```

---

## 🎨 Views

### 1. ApplyVerificationView.swift

```swift
import SwiftUI

struct ApplyVerificationView: View {
    @StateObject private var viewModel = ApplyVerificationViewModel()
    @State private var forceShowForm = false
    @State private var showCoachVerified = false
    
    var body: some View {
        Group {
            // Si l'utilisateur est déjà vérifié et qu'on ne force pas le formulaire
            if let verificationData = viewModel.isAlreadyVerified, !forceShowForm {
                AlreadyVerifiedView(
                    coachName: verificationData.coachName,
                    confidenceScore: verificationData.confidenceScore,
                    verificationReasons: verificationData.verificationReasons,
                    onEditData: {
                        forceShowForm = true
                        viewModel.loadExistingData()
                    }
                )
            } else {
                // Formulaire de vérification
                VerificationFormView(viewModel: viewModel)
            }
        }
        .onChange(of: viewModel.verificationResult) { result in
            if let result = result, result.isCoach {
                // Réinitialiser forceShowForm après un délai
                DispatchQueue.main.asyncAfter(deadline: .now() + 0.5) {
                    forceShowForm = false
                }
                showCoachVerified = true
            }
        }
        .sheet(isPresented: $showCoachVerified) {
            if let result = viewModel.verificationResult {
                CoachVerifiedView(
                    coachName: viewModel.state.fullName.isEmpty ? "Coach" : viewModel.state.fullName,
                    confidenceScore: result.confidenceScore,
                    verificationReasons: result.verificationReasons
                )
            }
        }
        .alert("Vérification Échouée", isPresented: .constant(viewModel.verificationResult?.isCoach == false)) {
            Button("OK") {
                viewModel.dismissVerificationResult()
            }
            Button("Réessayer") {
                viewModel.dismissVerificationResult()
            }
        } message: {
            if let result = viewModel.verificationResult {
                Text("Score de confiance: \(Int(result.confidenceScore * 100))%")
            }
        }
    }
}
```

### 2. AlreadyVerifiedView.swift

```swift
import SwiftUI

struct AlreadyVerifiedView: View {
    let coachName: String
    let confidenceScore: Double
    let verificationReasons: [String]
    let onEditData: () -> Void
    
    @State private var scale: CGFloat = 1.0
    
    var body: some View {
        ZStack {
            // Gradient background
            LinearGradient(
                colors: [
                    Color(red: 0.39, green: 0.80, blue: 0.51), // #10B981
                    Color(red: 0.02, green: 0.59, blue: 0.41), // #059669
                    Color(red: 0.02, green: 0.47, blue: 0.34)  // #047857
                ],
                startPoint: .top,
                endPoint: .bottom
            )
            .ignoresSafeArea()
            
            VStack(spacing: 0) {
                // Header
                HStack {
                    Button(action: {}) {
                        Image(systemName: "arrow.left")
                            .foregroundColor(.white)
                            .font(.title2)
                    }
                    Spacer()
                }
                .padding()
                
                ScrollView {
                    VStack(spacing: 24) {
                        Spacer()
                            .frame(height: 32)
                        
                        // Verification Icon
                        ZStack {
                            Circle()
                                .fill(
                                    RadialGradient(
                                        colors: [
                                            Color.white.opacity(0.3),
                                            Color.white.opacity(0.1)
                                        ],
                                        center: .center,
                                        startRadius: 0,
                                        endRadius: 60
                                    )
                                )
                                .frame(width: 120, height: 120)
                                .scaleEffect(scale)
                            
                            Image(systemName: "checkmark.seal.fill")
                                .font(.system(size: 80))
                                .foregroundColor(.white)
                        }
                        .onAppear {
                            withAnimation(
                                Animation.easeInOut(duration: 1.0)
                                    .repeatForever(autoreverses: true)
                            ) {
                                scale = 1.1
                            }
                        }
                        
                        // Title
                        Text("Compte Déjà Vérifié")
                            .font(.system(size: 32, weight: .bold))
                            .foregroundColor(.white)
                        
                        // Message
                        Text("Félicitations \(coachName) !\nVotre compte est déjà vérifié comme coach.")
                            .font(.system(size: 18))
                            .foregroundColor(.white.opacity(0.9))
                            .multilineTextAlignment(.center)
                            .lineSpacing(4)
                        
                        Spacer()
                            .frame(height: 16)
                        
                        // Verification Details Card
                        VStack(alignment: .leading, spacing: 16) {
                            // Confidence Score
                            VStack(alignment: .leading, spacing: 8) {
                                Text("Score de Confiance")
                                    .font(.system(size: 14, weight: .semibold))
                                    .foregroundColor(.white.opacity(0.8))
                                
                                ProgressView(value: confidenceScore)
                                    .progressViewStyle(LinearProgressViewStyle(tint: .white))
                                    .frame(height: 8)
                                
                                Text("\(Int(confidenceScore * 100))%")
                                    .font(.system(size: 16, weight: .bold))
                                    .foregroundColor(.white)
                            }
                            
                            // Verification Reasons
                            if !verificationReasons.isEmpty {
                                VStack(alignment: .leading, spacing: 8) {
                                    Text("Raisons de Vérification")
                                        .font(.system(size: 14, weight: .semibold))
                                        .foregroundColor(.white.opacity(0.8))
                                    
                                    ForEach(verificationReasons, id: \.self) { reason in
                                        HStack(alignment: .top, spacing: 8) {
                                            Image(systemName: "checkmark.circle.fill")
                                                .foregroundColor(.white)
                                                .font(.system(size: 20))
                                            
                                            Text(reason)
                                                .font(.system(size: 14))
                                                .foregroundColor(.white.opacity(0.9))
                                        }
                                    }
                                }
                            }
                        }
                        .padding(20)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .background(Color.white.opacity(0.15))
                        .cornerRadius(16)
                        .padding(.horizontal)
                        
                        Spacer()
                            .frame(height: 32)
                    }
                }
                
                // Action Buttons
                VStack(spacing: 12) {
                    // Modify Data Button
                    Button(action: onEditData) {
                        HStack {
                            Image(systemName: "doc.text")
                            Text("Modifier mes données")
                                .fontWeight(.semibold)
                        }
                        .frame(maxWidth: .infinity)
                        .frame(height: 56)
                        .foregroundColor(.white)
                        .overlay(
                            RoundedRectangle(cornerRadius: 12)
                                .stroke(Color.white.opacity(0.7), lineWidth: 2)
                        )
                    }
                    
                    // Continue Button
                    Button(action: {}) {
                        Text("Continuer")
                            .fontWeight(.semibold)
                            .frame(maxWidth: .infinity)
                            .frame(height: 56)
                            .foregroundColor(Color(red: 0.02, green: 0.59, blue: 0.41))
                            .background(Color.white)
                            .cornerRadius(12)
                    }
                }
                .padding()
            }
        }
    }
}
```

### 3. CoachVerifiedView.swift

```swift
import SwiftUI

struct CoachVerifiedView: View {
    let coachName: String
    let confidenceScore: Double
    let verificationReasons: [String]
    
    @Environment(\.dismiss) var dismiss
    @State private var scale: CGFloat = 1.0
    
    var body: some View {
        ZStack {
            // Gradient background
            LinearGradient(
                colors: [
                    Color(red: 0.39, green: 0.43, blue: 0.95), // #6366F1
                    Color(red: 0.55, green: 0.36, blue: 0.96), // #8B5CF6
                    Color(red: 0.93, green: 0.28, blue: 0.60)  // #EC4899
                ],
                startPoint: .top,
                endPoint: .bottom
            )
            .ignoresSafeArea()
            
            VStack(spacing: 0) {
                ScrollView {
                    VStack(spacing: 24) {
                        Spacer()
                            .frame(height: 60)
                        
                        // Verification Icon
                        ZStack {
                            Circle()
                                .fill(
                                    RadialGradient(
                                        colors: [
                                            Color.white.opacity(0.3),
                                            Color.white.opacity(0.1)
                                        ],
                                        center: .center,
                                        startRadius: 0,
                                        endRadius: 60
                                    )
                                )
                                .frame(width: 120, height: 120)
                                .scaleEffect(scale)
                            
                            Image(systemName: "checkmark.seal.fill")
                                .font(.system(size: 80))
                                .foregroundColor(.white)
                        }
                        .onAppear {
                            withAnimation(
                                Animation.easeInOut(duration: 1.0)
                                    .repeatForever(autoreverses: true)
                            ) {
                                scale = 1.1
                            }
                        }
                        
                        // Title
                        Text("Coach Vérifié!")
                            .font(.system(size: 32, weight: .bold))
                            .foregroundColor(.white)
                        
                        // Coach Name
                        Text(coachName)
                            .font(.system(size: 24, weight: .semibold))
                            .foregroundColor(.white)
                        
                        // Confidence Score Card
                        VStack(alignment: .leading, spacing: 8) {
                            Text("Score de Confiance")
                                .font(.system(size: 14, weight: .semibold))
                                .foregroundColor(.white.opacity(0.8))
                            
                            Text("\(Int(confidenceScore * 100))%")
                                .font(.system(size: 32, weight: .bold))
                                .foregroundColor(.white)
                            
                            ProgressView(value: confidenceScore)
                                .progressViewStyle(LinearProgressViewStyle(tint: .white))
                                .frame(height: 8)
                        }
                        .padding(20)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .background(Color.white.opacity(0.15))
                        .cornerRadius(16)
                        .padding(.horizontal)
                        
                        // Validated Criteria Card
                        VStack(alignment: .leading, spacing: 12) {
                            Text("Critères Validés")
                                .font(.system(size: 16, weight: .semibold))
                                .foregroundColor(.white)
                            
                            ForEach(verificationReasons, id: \.self) { reason in
                                HStack(alignment: .top, spacing: 8) {
                                    Image(systemName: "checkmark.circle.fill")
                                        .foregroundColor(.green)
                                        .font(.system(size: 20))
                                    
                                    Text(reason)
                                        .font(.system(size: 14))
                                        .foregroundColor(.white)
                                }
                            }
                        }
                        .padding(20)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .background(Color.white.opacity(0.15))
                        .cornerRadius(16)
                        .padding(.horizontal)
                        
                        Spacer()
                            .frame(height: 32)
                    }
                }
                
                // Continue Button
                Button(action: {
                    dismiss()
                }) {
                    Text("Continuer")
                        .fontWeight(.semibold)
                        .frame(maxWidth: .infinity)
                        .frame(height: 56)
                        .foregroundColor(.white)
                        .background(Color.white.opacity(0.2))
                        .cornerRadius(12)
                }
                .padding()
            }
        }
    }
}
```

### 4. VerificationFormView.swift (Formulaire)

```swift
import SwiftUI
import PhotosUI

struct VerificationFormView: View {
    @ObservedObject var viewModel: ApplyVerificationViewModel
    @State private var selectedImages: [UIImage] = []
    @State private var showImagePicker = false
    
    var body: some View {
        NavigationView {
            Form {
                // User Type
                Section("Type d'utilisateur") {
                    Picker("Type", selection: $viewModel.state.selectedUserType) {
                        ForEach(viewModel.state.userTypes, id: \.self) { type in
                            Text(type).tag(type)
                        }
                    }
                }
                
                // Full Name
                Section("Nom complet *") {
                    TextField("Nom complet", text: $viewModel.state.fullName)
                }
                
                // Email
                Section("Email *") {
                    TextField("Email", text: $viewModel.state.email)
                        .keyboardType(.emailAddress)
                        .autocapitalization(.none)
                }
                
                // About
                Section("À propos *") {
                    TextEditor(text: $viewModel.state.about)
                        .frame(height: 120)
                }
                
                // Specialization
                Section("Spécialisation") {
                    TextField("Spécialisation", text: $viewModel.state.specialization)
                }
                
                // Years of Experience
                Section("Années d'expérience") {
                    Picker("Années", selection: $viewModel.state.yearsOfExperience) {
                        ForEach(viewModel.state.yearsOptions, id: \.self) { years in
                            Text(years).tag(years)
                        }
                    }
                }
                
                // Certifications
                Section("Certifications") {
                    TextEditor(text: $viewModel.state.certifications)
                        .frame(height: 100)
                }
                
                // Location
                Section("Localisation") {
                    TextField("Localisation", text: $viewModel.state.location)
                }
                
                // Documents Upload
                Section("Documents (Certifications, ID, Licences)") {
                    Button(action: {
                        showImagePicker = true
                    }) {
                        HStack {
                            Image(systemName: "photo")
                            Text("Ajouter des documents")
                        }
                    }
                    
                    if !selectedImages.isEmpty {
                        ScrollView(.horizontal) {
                            HStack {
                                ForEach(selectedImages.indices, id: \.self) { index in
                                    Image(uiImage: selectedImages[index])
                                        .resizable()
                                        .scaledToFit()
                                        .frame(width: 100, height: 100)
                                        .cornerRadius(8)
                                }
                            }
                        }
                    }
                }
                
                // Submit Button
                Section {
                    Button(action: {
                        // Upload images first, then submit
                        uploadImagesAndSubmit()
                    }) {
                        HStack {
                            if viewModel.state.isLoading {
                                ProgressView()
                                    .progressViewStyle(CircularProgressViewStyle(tint: .white))
                            }
                            Text(viewModel.state.isLoading ? "Vérification en cours..." : "Soumettre la vérification")
                        }
                        .frame(maxWidth: .infinity)
                        .frame(height: 50)
                        .foregroundColor(.white)
                        .background(canSubmit ? Color.blue : Color.gray)
                        .cornerRadius(10)
                    }
                    .disabled(!canSubmit || viewModel.state.isLoading)
                }
            }
            .navigationTitle("Vérification Coach")
            .navigationBarTitleDisplayMode(.large)
            .sheet(isPresented: $showImagePicker) {
                ImagePicker(images: $selectedImages)
            }
            .alert("Erreur", isPresented: .constant(viewModel.state.error != nil)) {
                Button("OK") {
                    viewModel.state.error = nil
                }
            } message: {
                if let error = viewModel.state.error {
                    Text(error)
                }
            }
        }
    }
    
    private var canSubmit: Bool {
        !viewModel.state.fullName.isEmpty &&
        !viewModel.state.email.isEmpty &&
        viewModel.state.email.isValidEmail &&
        !viewModel.state.about.isEmpty
    }
    
    private func uploadImagesAndSubmit() {
        guard let token = UserSession.shared.token else { return }
        
        // Upload all images first
        let uploadGroup = DispatchGroup()
        var uploadedUrls: [String] = []
        
        for image in selectedImages {
            uploadGroup.enter()
            if let imageData = image.jpegData(compressionQuality: 0.8) {
                CoachVerificationService.shared.uploadDocument(
                    imageData: imageData,
                    fileName: "document_\(UUID().uuidString).jpg",
                    token: token
                )
                .sink(
                    receiveCompletion: { completion in
                        uploadGroup.leave()
                    },
                    receiveValue: { url in
                        uploadedUrls.append(url)
                        uploadGroup.leave()
                    }
                )
                .store(in: &viewModel.cancellables)
            } else {
                uploadGroup.leave()
            }
        }
        
        uploadGroup.notify(queue: .main) {
            // Update documents in state
            viewModel.state.documents = uploadedUrls
            // Submit verification
            viewModel.submit()
        }
    }
}

// MARK: - Image Picker

struct ImagePicker: UIViewControllerRepresentable {
    @Binding var images: [UIImage]
    @Environment(\.dismiss) var dismiss
    
    func makeUIViewController(context: Context) -> PHPickerViewController {
        var config = PHPickerConfiguration()
        config.selectionLimit = 10
        config.filter = .images
        
        let picker = PHPickerViewController(configuration: config)
        picker.delegate = context.coordinator
        return picker
    }
    
    func updateUIViewController(_ uiViewController: PHPickerViewController, context: Context) {}
    
    func makeCoordinator() -> Coordinator {
        Coordinator(self)
    }
    
    class Coordinator: NSObject, PHPickerViewControllerDelegate {
        let parent: ImagePicker
        
        init(_ parent: ImagePicker) {
            self.parent = parent
        }
        
        func picker(_ picker: PHPickerViewController, didFinishPicking results: [PHPickerResult]) {
            picker.dismiss(animated: true)
            
            for result in results {
                result.itemProvider.loadObject(ofClass: UIImage.self) { object, error in
                    if let image = object as? UIImage {
                        DispatchQueue.main.async {
                            self.parent.images.append(image)
                        }
                    }
                }
            }
        }
    }
}
```

---

## 🔄 Flux Complets

### 1. Flux Initial - Vérification

```
1. Utilisateur ouvre la page de vérification
   ↓
2. ViewModel.checkIfAlreadyVerified() est appelé
   ↓
3. Vérifie le store local → Si trouvé, affiche "Compte Déjà Vérifié"
   ↓
4. Sinon, vérifie le backend via UserProfileService.getProfile()
   ↓
5. Si isCoachVerified == true → Sauvegarde localement et affiche "Compte Déjà Vérifié"
   ↓
6. Sinon → Affiche le formulaire de vérification
```

### 2. Flux Modification des Données

```
1. Utilisateur clique sur "Modifier mes données"
   ↓
2. forceShowForm = true
   ↓
3. ViewModel.loadExistingData() est appelé
   ↓
4. Récupère le profil depuis le backend
   ↓
5. Pré-remplit le formulaire avec :
   - Nom, email, about, location depuis le profil
   - Spécialisation depuis sportsInterests ou raisons
   - Années d'expérience extraites des raisons
   - Certifications extraites des raisons
   ↓
6. Affiche le formulaire pré-rempli
   ↓
7. Utilisateur modifie et soumet
   ↓
8. ViewModel.submit() → Vérification AI
   ↓
9. Si succès → Sauvegarde localement + MongoDB
   ↓
10. Affiche directement "Coach Vérifié!"
```

### 3. Flux Après Login

```
1. Utilisateur se connecte
   ↓
2. MainActivity/ContentView charge
   ↓
3. Vérifie le statut de vérification (optionnel, peut être désactivé)
   ↓
4. Sauvegarde les données localement (sans afficher automatiquement)
   ↓
5. Utilisateur accède normalement à l'app
   ↓
6. S'il ouvre la page de vérification → Voit "Compte Déjà Vérifié"
```

---

## 📝 Points Importants

### 1. Validation des Champs

- **fullName** : Requis, non vide
- **email** : Requis, format email valide
- **about** : Requis, non vide (généré automatiquement si manquant)

### 2. Gestion des Erreurs

- Parser les erreurs du backend (format JSON avec `message` array ou string)
- Afficher des messages d'erreur clairs à l'utilisateur
- Gérer les erreurs réseau (timeout, pas de connexion)

### 3. Persistance

- **Store Local** : UserDefaults pour persistance rapide
- **Backend** : MongoDB pour persistance permanente
- **Synchronisation** : Toujours vérifier le backend en priorité, puis fallback sur le store local

### 4. Upload de Documents

- Utiliser `PHPickerViewController` pour sélectionner des images
- Uploader les images avant de soumettre la vérification
- Stocker les URLs retournées dans `documents` array

### 5. États de l'UI

- **isLoading** : Afficher un indicateur de chargement pendant la vérification
- **error** : Afficher les erreurs dans une alerte
- **verificationResult** : Gérer l'affichage du résultat (succès/échec)
- **isAlreadyVerified** : Gérer l'affichage de "Compte Déjà Vérifié"

---

## 🎨 Design Guidelines

### Couleurs

- **Compte Déjà Vérifié** : Gradient vert (#10B981 → #059669 → #047857)
- **Coach Vérifié!** : Gradient violet/rose (#6366F1 → #8B5CF6 → #EC4899)
- **Échec** : Rouge avec design professionnel

### Animations

- Icône de vérification : Animation de scale (1.0 → 1.1) en boucle
- Progress bar : Animation fluide du score
- Transitions : Transitions douces entre les écrans

### Typographie

- Titres : System Bold, 32pt
- Sous-titres : System Semibold, 18-24pt
- Corps : System Regular, 14-16pt

---

## 🔐 Sécurité

1. **Token JWT** : Toujours inclure dans les headers Authorization
2. **Validation Côté Client** : Valider avant d'envoyer au backend
3. **Validation Côté Serveur** : Le backend doit aussi valider (double validation)
4. **Stockage Local** : Ne pas stocker de données sensibles dans UserDefaults

---

## 🧪 Tests

### Scénarios à Tester

1. ✅ Vérification initiale réussie
2. ✅ Vérification initiale échouée
3. ✅ Modification des données (déjà vérifié)
4. ✅ Upload de documents
5. ✅ Gestion des erreurs réseau
6. ✅ Persistance après logout/login
7. ✅ Pré-remplissage du formulaire
8. ✅ Validation des champs requis

---

## 📚 Ressources

- **Backend API** : `https://apinest-production.up.railway.app`
- **Endpoints** :
  - `POST /coach-verification/verify-with-ai`
  - `POST /coach-verification/upload-document`
  - `GET /users/profile`
  - `PATCH /users/{id}/coach-verification`

---

## 🚀 Déploiement

1. Ajouter les dépendances nécessaires (Combine, SwiftUI)
2. Configurer les permissions (Photos, Network)
3. Tester sur différents appareils iOS
4. Vérifier la compatibilité avec différentes versions d'iOS

---

---

## 🔍 Détails de la Logique de Vérification

### Logique Complète de Vérification

#### 1. Vérification au Démarrage

```swift
// Dans ApplyVerificationViewModel.init() ou dans la View
func checkIfAlreadyVerified() {
    // 1. Vérifier d'abord le store local (rapide)
    if let localData = verificationStore.getVerificationData() {
        isAlreadyVerified = localData
        return // Utiliser les données locales immédiatement
    }
    
    // 2. Vérifier le backend (plus lent mais à jour)
    guard let token = UserSession.shared.token else { return }
    
    profileService.getProfile(token: token)
        .sink { [weak self] profile in
            if profile.isCoachVerified == true,
               let verificationData = profile.coachVerificationData {
                // Sauvegarder localement pour accès rapide
                self?.verificationStore.saveVerificationStatus(...)
                // Mettre à jour l'état
                self?.isAlreadyVerified = VerificationData(...)
            }
        }
}
```

#### 2. Pré-remplissage Intelligent

```swift
func loadExistingData() {
    // 1. Récupérer le profil utilisateur
    profileService.getProfile(token: token)
        .sink { profile in
            // 2. Extraire les informations depuis les raisons de vérification
            let reasons = profile.coachVerificationData?.verificationReasons ?? []
            
            // 3. Parser les raisons pour extraire :
            // - Années d'expérience : "6 years", "6 années", "6 ans"
            // - Certifications : contient "certification", "licence", "diplôme"
            // - Spécialisation : contient "spécialisation:" ou "specialization:"
            
            // 4. Générer un texte "about" par défaut si vide
            let defaultAbout = generateDefaultAbout(from: profile, reasons: reasons)
            
            // 5. Pré-remplir tous les champs
            state.about = profile.about ?? defaultAbout
            state.fullName = profile.name ?? state.fullName
            // ... etc
        }
}
```

#### 3. Validation Avant Soumission

```swift
func submit() {
    // Validation 1: Champs requis
    guard !state.fullName.isEmpty else {
        state.error = "Le nom complet est requis"
        return
    }
    
    guard !state.email.isEmpty, state.email.isValidEmail else {
        state.error = "Un email valide est requis"
        return
    }
    
    guard !state.about.isEmpty else {
        state.error = "Le champ 'À propos' est requis"
        return
    }
    
    // Validation 2: Token présent
    guard let token = UserSession.shared.token else {
        state.error = "Vous devez être connecté"
        return
    }
    
    // Validation 3: Upload des documents d'abord (si présents)
    if !selectedImages.isEmpty {
        uploadImagesFirst { urls in
            self.state.documents = urls
            self.performVerification(token: token)
        }
    } else {
        performVerification(token: token)
    }
}
```

#### 4. Gestion des Erreurs Backend

```swift
// Le backend peut retourner des erreurs dans différents formats :
// Format 1: {"message": ["field should not be empty"], "error": "Bad Request", "statusCode": 400}
// Format 2: {"message": "field should not be empty", "error": "Bad Request", "statusCode": 400}

func parseBackendError(_ error: Error) -> String {
    if let urlError = error as? URLError,
       let httpResponse = urlError.userInfo["httpResponse"] as? HTTPURLResponse,
       let data = urlError.userInfo["data"] as? Data {
        
        if let json = try? JSONSerialization.jsonObject(with: data) as? [String: Any] {
            // Format 1: Array de messages
            if let messages = json["message"] as? [String] {
                return messages.joined(separator: ", ")
            }
            // Format 2: String message
            if let message = json["message"] as? String {
                return message
            }
            // Format 3: Error string
            if let errorMsg = json["error"] as? String {
                return errorMsg
            }
        }
    }
    
    return error.localizedDescription
}
```

#### 5. Mise à Jour Après Vérification Réussie

```swift
func submit() {
    // ... validation et appel API ...
    
    verificationService.verifyCoachWithAI(request: request, token: token)
        .sink { [weak self] response in
            if response.isCoach {
                // 1. Sauvegarder localement immédiatement
                self?.verificationStore.saveVerificationStatus(...)
                
                // 2. Mettre à jour l'état UI immédiatement
                self?.isAlreadyVerified = VerificationData(...)
                
                // 3. Sauvegarder dans MongoDB (async)
                self?.profileService.updateCoachVerificationStatus(...)
                    .sink { _ in
                        // 4. Recharger depuis le backend pour synchronisation
                        self?.checkIfAlreadyVerified()
                    }
                
                // 5. Afficher la page "Coach Vérifié!"
                self?.showCoachVerified = true
            }
        }
}
```

---

## 🎯 Cas d'Usage Détaillés

### Cas 1: Premier Accès (Non Vérifié)

```
1. Utilisateur ouvre la page de vérification
   ↓
2. checkIfAlreadyVerified() → Pas de données locales, pas vérifié dans backend
   ↓
3. isAlreadyVerified = nil
   ↓
4. Affiche le formulaire vide
   ↓
5. Utilisateur remplit et soumet
   ↓
6. Vérification AI → Succès (isCoach = true)
   ↓
7. Sauvegarde locale + MongoDB
   ↓
8. Affiche "Coach Vérifié!"
```

### Cas 2: Accès Après Vérification (Déjà Vérifié)

```
1. Utilisateur ouvre la page de vérification
   ↓
2. checkIfAlreadyVerified() → Trouve dans store local
   ↓
3. isAlreadyVerified != nil
   ↓
4. Affiche "Compte Déjà Vérifié" avec score et raisons
   ↓
5. Utilisateur clique "Modifier mes données"
   ↓
6. forceShowForm = true
   ↓
7. loadExistingData() → Pré-remplit le formulaire
   ↓
8. Utilisateur modifie et soumet
   ↓
9. Vérification AI → Nouveau score
   ↓
10. Affiche "Coach Vérifié!" avec nouveau score
```

### Cas 3: Modification Sans Amélioration

```
1. Utilisateur modifie ses données
   ↓
2. Soumet la vérification
   ↓
3. Vérification AI → Score plus bas ou égal
   ↓
4. Affiche "Coach Vérifié!" quand même (si isCoach = true)
   ↓
5. Score et raisons mis à jour
```

### Cas 4: Erreur Réseau

```
1. Utilisateur soumet la vérification
   ↓
2. Erreur réseau (pas de connexion)
   ↓
3. Affiche message d'erreur clair
   ↓
4. Utilisateur peut réessayer
   ↓
5. Si succès après réessai → Sauvegarde et affiche résultat
```

### Cas 5: Erreur Validation Backend

```
1. Utilisateur soumet avec champ manquant (ex: about vide)
   ↓
2. Backend retourne 400 avec message d'erreur
   ↓
3. Parse le message d'erreur
   ↓
4. Affiche "Le champ 'À propos' est requis"
   ↓
5. Utilisateur corrige et réessaye
```

---

## 🔄 Synchronisation des Données

### Stratégie de Synchronisation

1. **Priorité Backend** : Toujours vérifier le backend en premier pour les données à jour
2. **Fallback Local** : Utiliser le store local si le backend est inaccessible
3. **Mise à Jour Bidirectionnelle** :
   - Backend → Local : Après récupération depuis le backend
   - Local → Backend : Après vérification réussie

### Code de Synchronisation

```swift
func synchronizeVerificationData() {
    guard let token = UserSession.shared.token else { return }
    
    // 1. Récupérer depuis le backend
    profileService.getProfile(token: token)
        .sink { [weak self] profile in
            if let verificationData = profile.coachVerificationData {
                // 2. Sauvegarder localement
                self?.verificationStore.saveVerificationStatus(
                    isVerified: profile.isCoachVerified ?? false,
                    coachName: verificationData.coachName ?? "",
                    confidenceScore: verificationData.confidenceScore ?? 0.0,
                    verificationReasons: verificationData.verificationReasons ?? []
                )
                
                // 3. Mettre à jour l'état UI
                self?.isAlreadyVerified = VerificationData(...)
            }
        }
}
```

---

## 📊 Gestion de l'État

### États Possibles

1. **Idle** : État initial, formulaire vide
2. **Loading** : Vérification en cours
3. **AlreadyVerified** : Utilisateur déjà vérifié, affiche "Compte Déjà Vérifié"
4. **VerificationSuccess** : Vérification réussie, affiche "Coach Vérifié!"
5. **VerificationFailed** : Vérification échouée, affiche alerte
6. **Error** : Erreur réseau ou validation, affiche message d'erreur

### Machine à États

```
[Idle]
  ↓ (checkIfAlreadyVerified)
[AlreadyVerified] ← (si vérifié)
  ↓ (click "Modifier mes données")
[Idle avec formulaire pré-rempli]
  ↓ (submit)
[Loading]
  ↓ (succès)
[VerificationSuccess] → [Coach Vérifié!]
  ↓ (échec)
[VerificationFailed] → [Alerte]
  ↓ (erreur)
[Error] → [Message erreur]
```

---

## 🎨 Composants UI Réutilisables

### 1. ConfidenceScoreView.swift

```swift
import SwiftUI

struct ConfidenceScoreView: View {
    let score: Double
    let title: String
    
    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(title)
                .font(.system(size: 14, weight: .semibold))
                .foregroundColor(.white.opacity(0.8))
            
            ProgressView(value: score)
                .progressViewStyle(LinearProgressViewStyle(tint: .white))
                .frame(height: 8)
            
            Text("\(Int(score * 100))%")
                .font(.system(size: 16, weight: .bold))
                .foregroundColor(.white)
        }
    }
}
```

### 2. VerificationReasonsView.swift

```swift
import SwiftUI

struct VerificationReasonsView: View {
    let reasons: [String]
    let title: String
    
    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(title)
                .font(.system(size: 16, weight: .semibold))
                .foregroundColor(.white)
            
            ForEach(reasons, id: \.self) { reason in
                HStack(alignment: .top, spacing: 8) {
                    Image(systemName: "checkmark.circle.fill")
                        .foregroundColor(.green)
                        .font(.system(size: 20))
                    
                    Text(reason)
                        .font(.system(size: 14))
                        .foregroundColor(.white)
                }
            }
        }
    }
}
```

---

## 🔐 Gestion de la Session

### UserSession.swift (Complet)

```swift
import Foundation
import Combine

class UserSession: ObservableObject {
    static let shared = UserSession()
    
    @Published var token: String?
    @Published var user: User?
    
    private let tokenKey = "user_token"
    private let userKey = "user_data"
    
    private init() {
        loadFromKeychain()
    }
    
    struct User: Codable {
        let id: String
        let email: String
        let name: String
        let location: String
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
        // Utiliser Keychain pour stocker le token de manière sécurisée
        if let token = token {
            KeychainHelper.save(key: tokenKey, value: token)
        }
        if let user = user, let userData = try? JSONEncoder().encode(user) {
            UserDefaults.standard.set(userData, forKey: userKey)
        }
    }
    
    private func loadFromKeychain() {
        token = KeychainHelper.load(key: tokenKey)
        if let userData = UserDefaults.standard.data(forKey: userKey),
           let user = try? JSONDecoder().decode(User.self, from: userData) {
            self.user = user
        }
    }
    
    private func clearKeychain() {
        KeychainHelper.delete(key: tokenKey)
        UserDefaults.standard.removeObject(forKey: userKey)
    }
}
```

---

## 🧩 Intégration dans l'App

### ContentView.swift (Exemple)

```swift
import SwiftUI

struct ContentView: View {
    @StateObject private var userSession = UserSession.shared
    @State private var showVerification = false
    
    var body: some View {
        TabView {
            HomeView()
                .tabItem {
                    Label("Home", systemImage: "house")
                }
            
            DiscoverView()
                .tabItem {
                    Label("Discover", systemImage: "magnifyingglass")
                }
            
            ProfileView(showVerification: $showVerification)
                .tabItem {
                    Label("Profile", systemImage: "person")
                }
        }
        .sheet(isPresented: $showVerification) {
            ApplyVerificationView()
        }
    }
}
```

### ProfileView.swift (Exemple)

```swift
import SwiftUI

struct ProfileView: View {
    @Binding var showVerification: Bool
    @StateObject private var userSession = UserSession.shared
    
    var body: some View {
        NavigationView {
            List {
                // ... autres sections ...
                
                Section {
                    Button(action: {
                        showVerification = true
                    }) {
                        HStack {
                            Image(systemName: "checkmark.seal")
                            Text("Vérification Coach")
                        }
                    }
                }
            }
            .navigationTitle("Profil")
        }
    }
}
```

---

## 🐛 Debugging

### Logs à Ajouter

```swift
// Dans ApplyVerificationViewModel
func checkIfAlreadyVerified() {
    print("🔍 [CoachVerification] Checking if already verified...")
    print("   Token available: \(UserSession.shared.token != nil)")
    print("   Local data: \(verificationStore.getVerificationData() != nil)")
    
    // ... code ...
    
    print("✅ [CoachVerification] Verification check completed")
    print("   Is verified: \(isAlreadyVerified != nil)")
    print("   Coach name: \(isAlreadyVerified?.coachName ?? "N/A")")
    print("   Score: \(isAlreadyVerified?.confidenceScore ?? 0.0)")
}
```

### Points de Contrôle

1. ✅ Token JWT présent et valide
2. ✅ Store local accessible
3. ✅ Backend API accessible
4. ✅ Données de profil complètes
5. ✅ Validation des champs avant soumission
6. ✅ Upload des documents réussi
7. ✅ Réponse AI reçue et parsée
8. ✅ Sauvegarde locale réussie
9. ✅ Sauvegarde MongoDB réussie

---

## 📱 Permissions iOS

### Info.plist

```xml
<key>NSPhotoLibraryUsageDescription</key>
<string>Nous avons besoin d'accéder à vos photos pour uploader des documents de vérification</string>

<key>NSCameraUsageDescription</key>
<string>Nous avons besoin d'accéder à la caméra pour prendre des photos de documents</string>
```

---

## 🚨 Gestion des Erreurs Spécifiques

### Erreurs Communes

1. **400 Bad Request** : Champs manquants ou invalides
   - Solution : Valider côté client avant envoi
   
2. **401 Unauthorized** : Token invalide ou expiré
   - Solution : Reconnecter l'utilisateur
   
3. **500 Server Error** : Erreur serveur
   - Solution : Afficher message générique, permettre réessai
   
4. **Network Error** : Pas de connexion
   - Solution : Vérifier la connexion, permettre réessai

### Code de Gestion

```swift
func handleError(_ error: Error) -> String {
    if let urlError = error as? URLError {
        switch urlError.code {
        case .notConnectedToInternet:
            return "Pas de connexion Internet. Vérifiez votre connexion."
        case .timedOut:
            return "La requête a expiré. Veuillez réessayer."
        case .cannotFindHost:
            return "Impossible de contacter le serveur."
        default:
            return "Erreur réseau: \(urlError.localizedDescription)"
        }
    }
    
    if let httpError = error as? HTTPError {
        switch httpError.statusCode {
        case 400:
            return parseValidationError(httpError)
        case 401:
            return "Session expirée. Veuillez vous reconnecter."
        case 500:
            return "Erreur serveur. Veuillez réessayer plus tard."
        default:
            return "Erreur HTTP \(httpError.statusCode)"
        }
    }
    
    return error.localizedDescription
}
```

---

## 🛠️ Utilitaires et Helpers

### KeychainHelper.swift

```swift
import Foundation
import Security

class KeychainHelper {
    static func save(key: String, value: String) {
        let data = value.data(using: .utf8)!
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrAccount as String: key,
            kSecValueData as String: data
        ]
        
        SecItemDelete(query as CFDictionary)
        SecItemAdd(query as CFDictionary, nil)
    }
    
    static func load(key: String) -> String? {
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrAccount as String: key,
            kSecReturnData as String: true,
            kSecMatchLimit as String: kSecMatchLimitOne
        ]
        
        var result: AnyObject?
        let status = SecItemCopyMatching(query as CFDictionary, &result)
        
        if status == errSecSuccess,
           let data = result as? Data,
           let value = String(data: data, encoding: .utf8) {
            return value
        }
        
        return nil
    }
    
    static func delete(key: String) {
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrAccount as String: key
        ]
        
        SecItemDelete(query as CFDictionary)
    }
}
```

### HTTPError.swift

```swift
import Foundation

struct HTTPError: Error {
    let statusCode: Int
    let message: String?
    let data: Data?
    
    init(statusCode: Int, message: String? = nil, data: Data? = nil) {
        self.statusCode = statusCode
        self.message = message
        self.data = data
    }
}
```

### CoachVerificationFailedAlert.swift (Complet)

```swift
import SwiftUI

struct CoachVerificationFailedAlert: View {
    let verificationResult: CoachVerificationResponse
    let onDismiss: () -> Void
    let onRetry: () -> Void
    
    @State private var showDetails = false
    
    var body: some View {
        ZStack {
            Color.black.opacity(0.5)
                .ignoresSafeArea()
                .onTapGesture {
                    onDismiss()
                }
            
            VStack(spacing: 0) {
                // Header
                HStack {
                    Image(systemName: "xmark.circle.fill")
                        .foregroundColor(.red)
                        .font(.system(size: 32))
                    
                    Text("Vérification Échouée")
                        .font(.system(size: 24, weight: .bold))
                        .foregroundColor(.primary)
                }
                .padding()
                .frame(maxWidth: .infinity)
                .background(Color.red.opacity(0.1))
                
                ScrollView {
                    VStack(spacing: 20) {
                        // Confidence Score
                        VStack(spacing: 8) {
                            Text("Score de Confiance")
                                .font(.system(size: 14, weight: .semibold))
                            
                            Text("\(Int(verificationResult.confidenceScore * 100))%")
                                .font(.system(size: 32, weight: .bold))
                                .foregroundColor(.red)
                            
                            ProgressView(value: verificationResult.confidenceScore)
                                .progressViewStyle(LinearProgressViewStyle(tint: .red))
                        }
                        .padding()
                        .frame(maxWidth: .infinity)
                        .background(Color.red.opacity(0.1))
                        .cornerRadius(12)
                        
                        // Points to Improve
                        if !verificationResult.verificationReasons.isEmpty {
                            VStack(alignment: .leading, spacing: 12) {
                                Text("Points à Améliorer")
                                    .font(.system(size: 16, weight: .semibold))
                                
                                ForEach(verificationResult.verificationReasons, id: \.self) { reason in
                                    HStack(alignment: .top, spacing: 8) {
                                        Image(systemName: "exclamationmark.circle.fill")
                                            .foregroundColor(.orange)
                                        
                                        Text(reason)
                                            .font(.system(size: 14))
                                    }
                                }
                            }
                            .padding()
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .background(Color.orange.opacity(0.1))
                            .cornerRadius(12)
                        }
                        
                        // AI Analysis
                        if let aiAnalysis = verificationResult.aiAnalysis {
                            VStack(alignment: .leading, spacing: 8) {
                                Text("Analyse AI")
                                    .font(.system(size: 16, weight: .semibold))
                                
                                Text(aiAnalysis)
                                    .font(.system(size: 14))
                            }
                            .padding()
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .background(Color.blue.opacity(0.1))
                            .cornerRadius(12)
                        }
                    }
                    .padding()
                }
                .frame(maxHeight: 400)
                
                // Buttons
                HStack(spacing: 12) {
                    Button(action: onDismiss) {
                        Text("Fermer")
                            .fontWeight(.semibold)
                            .frame(maxWidth: .infinity)
                            .frame(height: 50)
                            .foregroundColor(.primary)
                            .background(Color.gray.opacity(0.2))
                            .cornerRadius(12)
                    }
                    
                    Button(action: onRetry) {
                        Text("Réessayer")
                            .fontWeight(.semibold)
                            .frame(maxWidth: .infinity)
                            .frame(height: 50)
                            .foregroundColor(.white)
                            .background(Color.blue)
                            .cornerRadius(12)
                    }
                }
                .padding()
            }
            .frame(width: UIScreen.main.bounds.width * 0.9)
            .background(Color(.systemBackground))
            .cornerRadius(20)
            .shadow(radius: 20)
        }
    }
}
```

---

## 📋 Checklist d'Implémentation

### Phase 1: Setup de Base
- [ ] Créer la structure de dossiers
- [ ] Implémenter les modèles de données
- [ ] Créer CoachVerificationStore
- [ ] Créer UserSession
- [ ] Configurer les permissions (Info.plist)

### Phase 2: Services API
- [ ] Implémenter CoachVerificationService
- [ ] Implémenter UserProfileService
- [ ] Tester les appels API avec Postman/Thunder Client
- [ ] Gérer les erreurs réseau

### Phase 3: ViewModels
- [ ] Implémenter ApplyVerificationViewModel
- [ ] Implémenter checkIfAlreadyVerified()
- [ ] Implémenter loadExistingData()
- [ ] Implémenter submit()
- [ ] Tester tous les cas d'usage

### Phase 4: Views
- [ ] Créer ApplyVerificationView
- [ ] Créer AlreadyVerifiedView
- [ ] Créer CoachVerifiedView
- [ ] Créer VerificationFormView
- [ ] Créer CoachVerificationFailedAlert
- [ ] Implémenter ImagePicker

### Phase 5: Intégration
- [ ] Intégrer dans la navigation principale
- [ ] Tester le flux complet
- [ ] Gérer les transitions entre écrans
- [ ] Tester la persistance

### Phase 6: Tests et Optimisation
- [ ] Tester tous les scénarios
- [ ] Optimiser les performances
- [ ] Ajouter les animations
- [ ] Vérifier l'accessibilité

---

## 🎓 Exemples de Code Complets

### Exemple Complet: Submit avec Upload

```swift
func submitWithUpload() {
    guard let token = UserSession.shared.token else { return }
    
    state.isLoading = true
    state.error = nil
    
    // Étape 1: Uploader tous les documents
    let uploadGroup = DispatchGroup()
    var uploadedUrls: [String] = []
    var uploadErrors: [Error] = []
    
    for (index, image) in selectedImages.enumerated() {
        uploadGroup.enter()
        
        guard let imageData = image.jpegData(compressionQuality: 0.8) else {
            uploadGroup.leave()
            continue
        }
        
        CoachVerificationService.shared.uploadDocument(
            imageData: imageData,
            fileName: "document_\(UUID().uuidString).jpg",
            token: token
        )
        .sink(
            receiveCompletion: { completion in
                if case .failure(let error) = completion {
                    uploadErrors.append(error)
                }
                uploadGroup.leave()
            },
            receiveValue: { url in
                uploadedUrls.append(url)
            }
        )
        .store(in: &cancellables)
    }
    
    // Étape 2: Après upload, soumettre la vérification
    uploadGroup.notify(queue: .main) { [weak self] in
        guard let self = self else { return }
        
        if !uploadErrors.isEmpty && uploadedUrls.isEmpty {
            // Tous les uploads ont échoué
            self.state.isLoading = false
            self.state.error = "Erreur lors de l'upload des documents. Veuillez réessayer."
            return
        }
        
        // Mettre à jour les documents dans l'état
        self.state.documents = uploadedUrls
        
        // Soumettre la vérification
        self.submit()
    }
}
```

### Exemple Complet: Extraction des Données

```swift
func extractDataFromReasons(_ reasons: [String]) -> (
    yearsOfExperience: String,
    certifications: String,
    specialization: String
) {
    var years = ""
    var certs: [String] = []
    var spec = ""
    
    for reason in reasons {
        // Extraire années
        if years.isEmpty {
            let patterns = [
                #"(\d+)\s*years?"#,
                #"(\d+)\s*années?"#,
                #"(\d+)\s*ans"#
            ]
            
            for pattern in patterns {
                if let range = reason.range(of: pattern, options: .regularExpression) {
                    let match = String(reason[range])
                    if let year = match.components(separatedBy: CharacterSet.decimalDigits.inverted)
                        .compactMap({ Int($0) }).first {
                        years = "\(year) years"
                        break
                    }
                }
            }
        }
        
        // Extraire certifications
        let lowerReason = reason.lowercased()
        if lowerReason.contains("certification") ||
           lowerReason.contains("licence") ||
           lowerReason.contains("diplôme") {
            certs.append(reason)
        }
        
        // Extraire spécialisation
        if spec.isEmpty {
            if let colonRange = reason.range(of: ":") {
                let afterColon = String(reason[colonRange.upperBound...])
                    .trimmingCharacters(in: .whitespaces)
                if !afterColon.isEmpty {
                    spec = afterColon
                }
            }
        }
    }
    
    return (
        yearsOfExperience: years,
        certifications: certs.joined(separator: ", "),
        specialization: spec
    )
}
```

---

## 🔗 Intégration avec Navigation

### NavigationView avec Sheet

```swift
struct MainTabView: View {
    @State private var showVerification = false
    @State private var showCoachVerified: CoachVerificationData?
    
    var body: some View {
        TabView {
            // ... autres tabs ...
            
            ProfileTab(showVerification: $showVerification)
        }
        .sheet(isPresented: $showVerification) {
            ApplyVerificationView(
                onNavigateToCoachVerified: { coachName, score, reasons in
                    showCoachVerified = CoachVerificationData(
                        coachName: coachName,
                        confidenceScore: score,
                        verificationReasons: reasons
                    )
                }
            )
        }
        .sheet(item: $showCoachVerified) { data in
            CoachVerifiedView(
                coachName: data.coachName,
                confidenceScore: data.confidenceScore,
                verificationReasons: data.verificationReasons
            )
        }
    }
}

struct CoachVerificationData: Identifiable {
    let id = UUID()
    let coachName: String
    let confidenceScore: Double
    let verificationReasons: [String]
}
```

---

## 📝 Notes Importantes

### 1. Gestion de la Mémoire

- Utiliser `[weak self]` dans les closures pour éviter les retain cycles
- Annuler les subscriptions Combine quand nécessaire
- Libérer les ressources (images, etc.) après utilisation

### 2. Performance

- Lazy loading des images
- Compression des images avant upload (JPEG quality 0.8)
- Cache des données de vérification
- Debounce pour les champs de texte si nécessaire

### 3. Accessibilité

- Ajouter des labels pour VoiceOver
- Utiliser des couleurs avec contraste suffisant
- Tester avec VoiceOver activé
- Support des Dynamic Type

### 4. Internationalisation

- Utiliser NSLocalizedString pour tous les textes
- Gérer les formats de date selon la locale
- Adapter les couleurs selon les préférences système (dark mode)

---

Ce guide fournit tous les détails nécessaires pour implémenter la vérification de coach dans une application iOS. Adaptez les couleurs, les textes et les animations selon votre design system.

**Bon développement ! 🚀**


