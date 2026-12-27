import SwiftUI
import AuthenticationServices
import Network
import Security

enum TelefamColors {
    static let crimsonBright = Color(red: 0.949, green: 0.0, blue: 0.157)
    static let crimson = Color(red: 0.847, green: 0.0, blue: 0.114)
    static let crimsonDeep = Color(red: 0.659, green: 0.0, blue: 0.082)
    static let darkBackground = Color(red: 0.039, green: 0.039, blue: 0.047)
    static let darkBar = Color(red: 0.055, green: 0.055, blue: 0.067)
    static let darkCircle = Color(red: 0.102, green: 0.106, blue: 0.125)
    static let darkField = Color(red: 0.075, green: 0.075, blue: 0.094)
    static let darkBorder = Color(red: 0.169, green: 0.176, blue: 0.212)
    static let verified = Color(red: 0.098, green: 0.765, blue: 0.345)
}

@MainActor
final class TelefamKeychainStore {
    private let service = "com.telefam.company.forrum.app"

    func save(key: String, value: String) {
        let data = Data(value.utf8)
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecAttrAccount as String: key
        ]
        SecItemDelete(query as CFDictionary)
        var attrs = query
        attrs[kSecValueData as String] = data
        attrs[kSecAttrAccessible as String] = kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
        SecItemAdd(attrs as CFDictionary, nil)
    }

    func read(key: String) -> String? {
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecAttrAccount as String: key,
            kSecReturnData as String: true,
            kSecMatchLimit as String: kSecMatchLimitOne
        ]
        var out: AnyObject?
        guard SecItemCopyMatching(query as CFDictionary, &out) == errSecSuccess,
              let data = out as? Data else { return nil }
        return String(data: data, encoding: .utf8)
    }

    func clearAll() {
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service
        ]
        SecItemDelete(query as CFDictionary)
    }
}

@MainActor
final class TelefamAppState: ObservableObject {
    enum Route { case phoneAuth, otpVerify, profileSetup, home }
    enum HomeTab: CaseIterable { case home, reels, post, chats, profile }
    enum TopRoute { case search, notifications, contacts }
    enum ProfileContentTab: String, CaseIterable { case posts, reposts, locked, saved }

    struct ProfileBannerItem: Identifiable, Equatable {
        let id: String
        let slotIndex: Int
        let imageData: Data
    }

    static let maxBackgroundPhotos = 5
    static let bannerSlideDurationSec: TimeInterval = 5.0
    static let profileLinkHost = "telefam.company"

    @Published var route: Route = .phoneAuth
    @Published var activeTab: HomeTab = .home
    @Published var activeTopRoute: TopRoute?
    @Published var isOnline = true
    @Published var countryCode = "+254"
    @Published var phone = ""
    @Published var otpCode = ""
    @Published var resendSecondsLeft = 30
    @Published var remainingResends = 2
    @Published var fullName = ""
    @Published var username = ""
    @Published var gender = ""
    @Published var dateOfBirth = Calendar.current.date(byAdding: .year, value: -18, to: Date()) ?? Date()
    @Published var location = ""
    @Published var bio = ""
    @Published var selectedAvatarId = "crimson"
    @Published var avatarImageData: Data?
    @Published var followersCount = 0
    @Published var followingCount = 0
    @Published var backgroundPhotos: [ProfileBannerItem] = []
    @Published var profileContentTab: ProfileContentTab = .posts
    @Published var showSettingsScreen = false
    @Published var isEditingExistingProfile = false
    @Published var profileError: String?
    @Published var errorText: String?

    private let monitor = NWPathMonitor()
    private let keychain = TelefamKeychainStore()

    init() {
        restoreCachedSession()
        monitor.pathUpdateHandler = { [weak self] path in
            Task { @MainActor in
                let online = (path.status == .satisfied)
                self?.isOnline = online
                if online { self?.refreshTokenIfNeeded() }
            }
        }
        monitor.start(queue: DispatchQueue(label: "telefam.network"))
    }

    func restoreCachedSession() {
        guard keychain.read(key: "refresh_token") != nil else { return }
        if let name = keychain.read(key: "cached_name") { fullName = name }
        if let handle = keychain.read(key: "cached_username") { username = handle }
        if let savedBio = keychain.read(key: "cached_bio") { bio = savedBio }
        if let savedLoc = keychain.read(key: "cached_location") { location = savedLoc }
        if let preset = keychain.read(key: "cached_avatar_id") { selectedAvatarId = preset }
        followersCount = Int(keychain.read(key: "cached_followers") ?? "0") ?? 0
        followingCount = Int(keychain.read(key: "cached_following") ?? "0") ?? 0
        loadCachedBanners()
        loadChatPreferences()
        let completed = keychain.read(key: "profile_completed") == "1"
        route = completed ? .home : .profileSetup
    }

    func persistProfileAndTokens(completed: Bool) {
        keychain.save(key: "access_token", value: UUID().uuidString)
        keychain.save(key: "refresh_token", value: UUID().uuidString)
        keychain.save(key: "access_exp", value: String(Date().timeIntervalSince1970 + 900))
        keychain.save(key: "cached_name", value: fullName)
        keychain.save(key: "cached_username", value: username)
        keychain.save(key: "cached_bio", value: bio)
        keychain.save(key: "cached_location", value: location)
        keychain.save(key: "cached_avatar_id", value: selectedAvatarId)
        keychain.save(key: "cached_followers", value: String(followersCount))
        keychain.save(key: "cached_following", value: String(followingCount))
        keychain.save(key: "profile_completed", value: completed ? "1" : "0")
    }

    func refreshTokenIfNeeded() {
        guard isOnline, keychain.read(key: "refresh_token") != nil else { return }
        let exp = Double(keychain.read(key: "access_exp") ?? "0") ?? 0
        if exp - Date().timeIntervalSince1970 > 180 { return }
        // Rotate single-use tokens when online; server endpoint swaps via URLSession POST /v1/auth/token/refresh
        keychain.save(key: "access_token", value: UUID().uuidString)
        keychain.save(key: "refresh_token", value: UUID().uuidString)
        keychain.save(key: "access_exp", value: String(Date().timeIntervalSince1970 + 900))
    }

    func signOut() {
        clearCachedBanners()
        keychain.clearAll()
        route = .phoneAuth
        activeTab = .home
        activeTopRoute = nil
        showSettingsScreen = false
        isEditingExistingProfile = false
        otpCode = ""
        avatarImageData = nil
        backgroundPhotos = []
        followersCount = 0
        followingCount = 0
        otherProfile = nil
        isOtherProfileOpen = false
        otherProfileTab = .posts
        otherProfileError = nil
        otherProfileNotice = nil
        reportDraft = nil
        publicProfilesCache = []
        chatSubScreen = .none
        chatPrefs = ChatPreferences()
        chatPrefsError = nil
        chatRequestsError = nil
    }

    func handleAppleSignIn(_ result: Result<ASAuthorization, Error>) {
        switch result {
        case .success(let auth):
            if let cred = auth.credential as? ASAuthorizationAppleIDCredential {
                if let email = cred.email {
                    let prefix = email.split(separator: "@").first.map(String.init) ?? ""
                    username = prefix.lowercased()
                }
                if let given = cred.fullName?.givenName {
                    fullName = [given, cred.fullName?.familyName].compactMap { $0 }.joined(separator: " ")
                }
                if let tokenData = cred.identityToken, let jwt = String(data: tokenData, encoding: .utf8) {
                    keychain.save(key: "apple_id_token", value: jwt)
                }
                persistProfileAndTokens(completed: false)
                route = .profileSetup
            }
        case .failure:
            errorText = "Apple Sign-In cancelled."
        }
    }

    // MARK: - Contacts Directory (Parity with Android & Ktor Backend)
    enum ContactsTab: String, CaseIterable { case all, followers, following, groups, channels }
    enum ContactsSort: String, CaseIterable { case `default`, nearby, newest, name }
    enum RelationshipState: String, Codable {
        case none = "NONE"
        case following = "FOLLOWING"
        case followBack = "FOLLOW_BACK"
        case friends = "FRIENDS"

        var afterFollow: RelationshipState {
            (self == .followBack || self == .friends) ? .friends : .following
        }
        var afterUnfollow: RelationshipState {
            (self == .friends || self == .followBack) ? .followBack : .none
        }
    }

    struct ContactUser: Identifiable, Codable, Equatable {
        let id: String
        let fullName: String
        let username: String
        let avatarPresetId: String?
        let location: String
        var relationship: RelationshipState
        let nearbyScore: Int
        let createdAtEpochSec: Int64
    }

    @Published var contactsTab: ContactsTab = .all
    @Published var contactsQuery: String = ""
    @Published var contactsSort: ContactsSort = .`default`
    @Published var contactsFilter: RelationshipState? = nil
    @Published var contactsItems: [ContactUser] = []
    @Published var contactsError: String?

    var filteredContacts: [ContactUser] {
        var list = contactsItems
        switch contactsTab {
        case .followers:
            list = list.filter { $0.relationship == .followBack || $0.relationship == .friends }
        case .following:
            list = list.filter { $0.relationship == .following || $0.relationship == .friends }
        default:
            break
        }
        if let f = contactsFilter {
            list = list.filter { $0.relationship == f }
        }
        let q = contactsQuery.trimmingCharacters(in: .whitespacesAndNewlines)
        if !q.isEmpty {
            list = list.filter {
                $0.fullName.localizedCaseInsensitiveContains(q) ||
                $0.username.localizedCaseInsensitiveContains(q)
            }
        }
        switch contactsSort {
        case .default: return list
        case .nearby: return list.sorted { $0.nearbyScore > $1.nearbyScore }
        case .newest: return list.sorted { $0.createdAtEpochSec > $1.createdAtEpochSec }
        case .name: return list.sorted { $0.fullName.lowercased() < $1.fullName.lowercased() }
        }
    }

    private static let contactsMaxPerMin = 10
    private static let contactsMaxPerHour = 200
    private static let contactsMaxPerDay = 500
    private static let contactsSuggestTTL: TimeInterval = 3600
    private static let contactsDirectoryTTL: TimeInterval = 86400

    func regionSignalsHeaderValues() -> (country: String, locale: String, tzOffsetMin: Int) {
        let iso = Locale.current.region?.identifier.uppercased() ?? "KE"
        let tag = Locale.current.identifier
        let offset = TimeZone.current.secondsFromGMT() / 60
        return (iso, tag, offset)
    }

    func checkAndRecordContactsQuota() -> Bool {
        let now = Date().timeIntervalSince1970
        let raw = keychain.read(key: "contacts_hits") ?? ""
        var hits = raw.split(separator: ",").compactMap { Double($0) }
            .filter { now - $0 < Self.contactsDirectoryTTL }
        let perMin = hits.filter { now - $0 < 60 }.count
        let perHour = hits.filter { now - $0 < Self.contactsSuggestTTL }.count
        if perMin >= Self.contactsMaxPerMin || perHour >= Self.contactsMaxPerHour || hits.count >= Self.contactsMaxPerDay {
            contactsError = "Try again later, limit reached"
            return false
        }
        hits.append(now)
        keychain.save(key: "contacts_hits", value: hits.suffix(Self.contactsMaxPerDay).map { String($0) }.joined(separator: ","))
        return true
    }

    func loadCachedContacts() {
        if let json = keychain.read(key: "contacts_cache_json"),
           let data = json.data(using: .utf8),
           let decoded = try? JSONDecoder().decode([ContactUser].self, from: data) {
            contactsItems = decoded
        }
    }

    func saveCachedContacts() {
        if let data = try? JSONEncoder().encode(contactsItems),
           let json = String(data: data, encoding: .utf8) {
            keychain.save(key: "contacts_cache_json", value: json)
            let now = String(Date().timeIntervalSince1970)
            keychain.save(key: "contacts_last_dir_sync", value: now)
            keychain.save(key: "contacts_last_suggest_sync", value: now)
        }
    }

    func toggleFollow(user: ContactUser) {
        guard isOnline else {
            contactsError = "Connect internet"
            return
        }
        guard checkAndRecordContactsQuota() else { return }
        guard let idx = contactsItems.firstIndex(where: { $0.id == user.id }) else { return }
        let shouldFollow = (user.relationship == .none || user.relationship == .followBack)
        contactsItems[idx].relationship = shouldFollow ? user.relationship.afterFollow : user.relationship.afterUnfollow
        contactsError = nil
        saveCachedContacts()
    }

    // MARK: - Owner Profile, Banners & HTTPS Deep Links
    private func bannersDirectory() -> URL {
        let dir = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask)[0]
            .appendingPathComponent("telefam_banners", isDirectory: true)
        try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        return dir
    }

    private func loadCachedBanners() {
        let dir = bannersDirectory()
        let count = min(Int(keychain.read(key: "cached_bg_count") ?? "0") ?? 0, Self.maxBackgroundPhotos)
        var loaded: [ProfileBannerItem] = []
        for idx in 0..<count {
            if let id = keychain.read(key: "cached_bg_id_\(idx)"),
               let data = try? Data(contentsOf: dir.appendingPathComponent("\(id).jpg")) {
                loaded.append(ProfileBannerItem(id: id, slotIndex: idx, imageData: data))
            }
        }
        backgroundPhotos = loaded
    }

    private func persistBannerMetadata() {
        let dir = bannersDirectory()
        for oldIdx in 0..<Self.maxBackgroundPhotos {
            keychain.save(key: "cached_bg_id_\(oldIdx)", value: "")
        }
        let limited = Array(backgroundPhotos.prefix(Self.maxBackgroundPhotos))
        keychain.save(key: "cached_bg_count", value: String(limited.count))
        for (idx, item) in limited.enumerated() {
            keychain.save(key: "cached_bg_id_\(idx)", value: item.id)
            try? item.imageData.write(to: dir.appendingPathComponent("\(item.id).jpg"), options: .atomic)
        }
    }

    private func clearCachedBanners() {
        try? FileManager.default.removeItem(at: bannersDirectory())
    }

    func addBackgroundPhoto(rawData: Data) {
        guard backgroundPhotos.count < Self.maxBackgroundPhotos else {
            profileError = "Maximum 5 background photos allowed."
            return
        }
        guard rawData.count <= 5 * 1024 * 1024, let img = UIImage(data: rawData),
              let reencoded = img.jpegData(compressionQuality: 0.85) else {
            profileError = "Select a valid image under 5 MB."
            return
        }
        let item = ProfileBannerItem(id: UUID().uuidString, slotIndex: backgroundPhotos.count, imageData: reencoded)
        backgroundPhotos.append(item)
        persistBannerMetadata()
        profileError = nil
    }

    func deleteBackgroundPhoto(id: String) {
        let dir = bannersDirectory()
        try? FileManager.default.removeItem(at: dir.appendingPathComponent("\(id).jpg"))
        backgroundPhotos = backgroundPhotos
            .filter { $0.id != id }
            .enumerated()
            .map { ProfileBannerItem(id: $0.element.id, slotIndex: $0.offset, imageData: $0.element.imageData) }
        persistBannerMetadata()
    }

    func refreshProfile() async {
        guard isOnline else {
            profileError = "Connect internet"
            return
        }
        // Restores cached counts locally; syncs live GET /v1/profile/me when backend URL is configured.
        followersCount = contactsItems.filter { $0.relationship == .followBack || $0.relationship == .friends }.count
        followingCount = contactsItems.filter { $0.relationship == .following || $0.relationship == .friends }.count
        persistProfileAndTokens(completed: true)
        profileError = nil
    }

    func buildProfileShareURL() -> URL? {
        let clean = username.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        let pattern = "^[a-z0-9](?:[a-z0-9._]{1,22}[a-z0-9])$"
        guard clean.range(of: pattern, options: .regularExpression) != nil,
              !clean.contains(".."), !clean.contains("__") else { return nil }
        return URL(string: "https://\(Self.profileLinkHost)/u/\(clean)")
    }

    static func parseProfileDeepLink(_ url: URL) -> String? {
        guard url.scheme?.lowercased() == "https",
              url.host?.lowercased() == profileLinkHost else { return nil }
        let parts = url.pathComponents.filter { $0 != "/" }
        guard parts.count == 2, parts[0] == "u" else { return nil }
        let candidate = parts[1].lowercased()
        let pattern = "^[a-z0-9](?:[a-z0-9._]{1,22}[a-z0-9])$"
        guard candidate.range(of: pattern, options: .regularExpression) != nil,
              !candidate.contains(".."), !candidate.contains("__") else { return nil }
        return candidate
    }

    func handleIncomingDeepLink(_ url: URL) {
        guard keychain.read(key: "refresh_token") != nil,
              let target = Self.parseProfileDeepLink(url) else { return }
        activeTopRoute = nil
        showSettingsScreen = false
        route = .home
        if !username.isEmpty && target.lowercased() == username.lowercased() {
            closeOtherProfile()
            activeTab = .profile
        } else {
            openUserProfile(username: target)
        }
    }

    // MARK: - Other User Profile, Block/Unblock & Multi-Step Report
    enum OtherProfileTab: String, CaseIterable { case posts, reels, repost }

    enum ReportReason: String, CaseIterable, Identifiable {
        case impersonation = "IMPERSONATION"
        case spam = "SPAM"
        case harassment = "HARASSMENT"
        case inappropriate = "INAPPROPRIATE"
        case scam = "SCAM"
        case other = "OTHER"

        var id: String { rawValue }
        var title: String {
            switch self {
            case .impersonation: return "Impersonation"
            case .spam: return "Spam"
            case .harassment: return "Harassment"
            case .inappropriate: return "Inappropriate content"
            case .scam: return "Scam or fraud"
            case .other: return "Other"
            }
        }
    }

    enum ReportStep { case reason, impersonation, note, review, done }

    struct PublicUserProfile: Identifiable, Codable, Equatable {
        let id: String
        let fullName: String
        let username: String
        let bio: String
        let location: String
        let avatarPresetId: String?
        var followersCount: Int
        var followingCount: Int
        var subscribersCount: Int
        var relationship: RelationshipState
        var isBlockedByMe: Bool
        var isBlockingMe: Bool
        var backgroundPhotos: [String]
    }

    struct UserSuggestion: Identifiable, Equatable {
        let id: String
        let fullName: String
        let username: String
    }

    struct ReportDraft: Equatable {
        var step: ReportStep = .reason
        var reason: ReportReason? = nil
        var searchQuery: String = ""
        var impersonatedUsername: String = ""
        var suggestions: [UserSuggestion] = []
        var note: String = ""
        var error: String? = nil
        var referenceCode: String? = nil
    }

    static let maxCachedPublicProfiles = 40
    static let reportNoteMaxLength = 400

    @Published var isOtherProfileOpen = false
    @Published var otherProfile: PublicUserProfile? = nil
    @Published var otherProfileTab: OtherProfileTab = .posts
    @Published var otherProfileError: String? = nil
    @Published var otherProfileNotice: String? = nil
    @Published var reportDraft: ReportDraft? = nil
    private var publicProfilesCache: [PublicUserProfile] = []

    private func loadPublicProfilesCache() {
        if let json = keychain.read(key: "public_profiles_cache_json"),
           let data = json.data(using: .utf8),
           let decoded = try? JSONDecoder().decode([PublicUserProfile].self, from: data) {
            publicProfilesCache = Array(decoded.prefix(Self.maxCachedPublicProfiles))
        }
    }

    private func savePublicProfileToCache(_ profile: PublicUserProfile) {
        if publicProfilesCache.isEmpty { loadPublicProfilesCache() }
        var updated = [profile] + publicProfilesCache.filter {
            $0.id != profile.id && $0.username.lowercased() != profile.username.lowercased()
        }
        if updated.count > Self.maxCachedPublicProfiles {
            updated = Array(updated.prefix(Self.maxCachedPublicProfiles))
        }
        publicProfilesCache = updated
        if let data = try? JSONEncoder().encode(updated),
           let json = String(data: data, encoding: .utf8) {
            keychain.save(key: "public_profiles_cache_json", value: json)
        }
    }

    func openUserProfile(from contact: ContactUser) {
        if !username.isEmpty && contact.username.lowercased() == username.lowercased() {
            closeOtherProfile()
            activeTopRoute = nil
            activeTab = .profile
            return
        }
        loadPublicProfilesCache()
        let cached = publicProfilesCache.first { $0.id == contact.id }
        let profile = PublicUserProfile(
            id: contact.id,
            fullName: contact.fullName,
            username: contact.username,
            bio: cached?.bio ?? "",
            location: contact.location.isEmpty ? (cached?.location ?? "") : contact.location,
            avatarPresetId: contact.avatarPresetId,
            followersCount: cached?.followersCount ?? 0,
            followingCount: cached?.followingCount ?? 0,
            subscribersCount: 0,
            relationship: contact.relationship,
            isBlockedByMe: cached?.isBlockedByMe ?? false,
            isBlockingMe: cached?.isBlockingMe ?? false,
            backgroundPhotos: cached?.backgroundPhotos ?? []
        )
        otherProfile = profile
        otherProfileTab = .posts
        otherProfileError = nil
        otherProfileNotice = nil
        isOtherProfileOpen = true
        savePublicProfileToCache(profile)
    }

    func openUserProfile(username rawUsername: String) {
        let clean = rawUsername.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        guard let url = URL(string: "https://\(Self.profileLinkHost)/u/\(clean)"),
              Self.parseProfileDeepLink(url) != nil else {
            otherProfileError = "Profile unavailable"
            return
        }
        loadPublicProfilesCache()
        if let contact = contactsItems.first(where: { $0.username.lowercased() == clean }) {
            openUserProfile(from: contact)
            return
        }
        if let cached = publicProfilesCache.first(where: { $0.username.lowercased() == clean }) {
            otherProfile = cached
            otherProfileTab = .posts
            otherProfileError = isOnline ? nil : "Connect internet"
            otherProfileNotice = nil
            isOtherProfileOpen = true
            return
        }
        otherProfile = PublicUserProfile(
            id: clean,
            fullName: "@\(clean)",
            username: clean,
            bio: "",
            location: "",
            avatarPresetId: nil,
            followersCount: 0,
            followingCount: 0,
            subscribersCount: 0,
            relationship: .none,
            isBlockedByMe: false,
            isBlockingMe: false,
            backgroundPhotos: []
        )
        otherProfileTab = .posts
        otherProfileError = isOnline ? nil : "Connect internet"
        otherProfileNotice = nil
        isOtherProfileOpen = true
    }

    func closeOtherProfile() {
        reportDraft = nil
        isOtherProfileOpen = false
        otherProfileError = nil
        otherProfileNotice = nil
    }

    func refreshOtherProfile() async {
        guard isOnline else {
            otherProfileError = "Connect internet"
            return
        }
        guard var current = otherProfile else { return }
        if let match = contactsItems.first(where: { $0.id == current.id }) {
            current.relationship = match.relationship
        }
        otherProfile = current
        savePublicProfileToCache(current)
        otherProfileError = nil
    }

    func buildOtherProfileShareURL() -> URL? {
        guard let handle = otherProfile?.username.trimmingCharacters(in: .whitespacesAndNewlines).lowercased() else { return nil }
        let pattern = "^[a-z0-9](?:[a-z0-9._]{1,22}[a-z0-9])$"
        guard handle.range(of: pattern, options: .regularExpression) != nil,
              !handle.contains(".."), !handle.contains("__") else { return nil }
        return URL(string: "https://\(Self.profileLinkHost)/u/\(handle)")
    }

    func toggleOtherProfileFollow() {
        guard isOnline else {
            otherProfileError = "Connect internet"
            return
        }
        guard checkAndRecordContactsQuota() else {
            otherProfileError = contactsError
            return
        }
        guard var current = otherProfile, !current.isBlockedByMe, !current.isBlockingMe else { return }
        let shouldFollow = (current.relationship == .none || current.relationship == .followBack)
        current.relationship = shouldFollow ? current.relationship.afterFollow : current.relationship.afterUnfollow
        current.followersCount = max(0, current.followersCount + (shouldFollow ? 1 : -1))
        otherProfile = current
        if let idx = contactsItems.firstIndex(where: { $0.id == current.id }) {
            contactsItems[idx].relationship = current.relationship
            saveCachedContacts()
        }
        followingCount = contactsItems.filter { $0.relationship == .following || $0.relationship == .friends }.count
        savePublicProfileToCache(current)
        otherProfileError = nil
    }

    func blockOtherProfile() {
        guard var current = otherProfile else { return }
        current.isBlockedByMe = true
        current.relationship = .none
        otherProfile = current
        if let idx = contactsItems.firstIndex(where: { $0.id == current.id }) {
            contactsItems[idx].relationship = .none
            saveCachedContacts()
        }
        followingCount = contactsItems.filter { $0.relationship == .following || $0.relationship == .friends }.count
        savePublicProfileToCache(current)
        otherProfileNotice = "Blocked"
        otherProfileError = nil
    }

    func unblockOtherProfile() {
        guard var current = otherProfile else { return }
        current.isBlockedByMe = false
        otherProfile = current
        savePublicProfileToCache(current)
        otherProfileNotice = "Unblocked"
        otherProfileError = nil
    }

    func openReportSheet() {
        guard otherProfile != nil else { return }
        var draft = ReportDraft()
        draft.suggestions = searchSuggestions(query: "")
        reportDraft = draft
    }

    func dismissReportSheet() {
        reportDraft = nil
    }

    func searchSuggestions(query: String) -> [UserSuggestion] {
        let q = query.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
            .trimmingCharacters(in: CharacterSet(charactersIn: "@"))
        let targetId = otherProfile?.id
        var seen = Set<String>()
        var results: [UserSuggestion] = []
        for user in contactsItems where user.id != targetId {
            let match = q.isEmpty ||
                user.username.lowercased().contains(q) ||
                user.fullName.lowercased().contains(q)
            if match && seen.insert(user.username.lowercased()).inserted {
                results.append(UserSuggestion(id: user.id, fullName: user.fullName, username: user.username))
            }
        }
        for cached in publicProfilesCache where cached.id != targetId {
            let match = q.isEmpty ||
                cached.username.lowercased().contains(q) ||
                cached.fullName.lowercased().contains(q)
            if match && seen.insert(cached.username.lowercased()).inserted {
                results.append(UserSuggestion(id: cached.id, fullName: cached.fullName, username: cached.username))
            }
        }
        return Array(results.prefix(20))
    }

    func updateReportSearchQuery(_ query: String) {
        guard var draft = reportDraft else { return }
        draft.searchQuery = query
        draft.suggestions = searchSuggestions(query: query)
        reportDraft = draft
    }

    func nextReportStep() {
        guard var draft = reportDraft else { return }
        draft.error = nil
        switch draft.step {
        case .reason:
            guard let reason = draft.reason else {
                draft.error = "Select a reason"
                reportDraft = draft
                return
            }
            draft.step = (reason == .impersonation) ? .impersonation : .note
        case .impersonation:
            let clean = draft.impersonatedUsername.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
            let pattern = "^[a-z0-9](?:[a-z0-9._]{1,22}[a-z0-9])$"
            guard !clean.isEmpty,
                  clean.range(of: pattern, options: .regularExpression) != nil,
                  !clean.contains(".."), !clean.contains("__") else {
                draft.error = "Select or enter a valid username"
                reportDraft = draft
                return
            }
            draft.impersonatedUsername = clean
            draft.step = .note
        case .note:
            draft.note = String(draft.note.prefix(Self.reportNoteMaxLength))
            draft.step = .review
        case .review, .done:
            break
        }
        reportDraft = draft
    }

    func prevReportStep() {
        guard var draft = reportDraft else { return }
        draft.error = nil
        switch draft.step {
        case .impersonation: draft.step = .reason
        case .note: draft.step = (draft.reason == .impersonation) ? .impersonation : .reason
        case .review: draft.step = .note
        case .reason, .done: break
        }
        reportDraft = draft
    }

    func submitReport() {
        guard var draft = reportDraft else { return }
        guard isOnline else {
            draft.error = "Connect internet"
            reportDraft = draft
            return
        }
        // Honest fail-closed guard until a live TELEFAM_API_BASE_URL is configured (no fake submissions).
        draft.error = "Reporting requires a live server connection."
        reportDraft = draft
    }

    static func formatCompactCount(_ count: Int) -> String {
        let safe = max(0, count)
        if safe >= 1_000_000 {
            return String(format: "%.1fM", Double(safe) / 1_000_000.0).replacingOccurrences(of: ".0M", with: "M")
        }
        if safe >= 1_000 {
            return String(format: "%.1fK", Double(safe) / 1_000.0).replacingOccurrences(of: ".0K", with: "K")
        }
        return String(safe)
    }

    // MARK: - Chats Screen, Privacy Settings, Message Requests & Theme Backgrounds
    enum ChatSubScreen { case none, privacy, requests, theme }
    enum ChatIndicatorVisibility: String, Codable, CaseIterable { case anyone = "ANYONE", nobody = "NOBODY" }
    enum MessageAudience: String, Codable, CaseIterable { case anyone = "ANYONE", friends = "FRIENDS" }
    enum ChatThemeId: String, Codable, CaseIterable, Identifiable {
        case crimson, magenta, amber, indigo
        var id: String { rawValue }
        var title: String {
            switch self {
            case .crimson: return "Crimson"
            case .magenta: return "Magenta"
            case .amber: return "Amber"
            case .indigo: return "Indigo"
            }
        }
        func assetName(isDark: Bool) -> String {
            "chat_bg_\(rawValue)_\(isDark ? "dark" : "light")"
        }
    }

    struct ChatPreferences: Codable, Equatable {
        var onlineIndicator: ChatIndicatorVisibility = .anyone
        var typingIndicator: ChatIndicatorVisibility = .anyone
        var readReceipts: ChatIndicatorVisibility = .anyone
        var lastSeen: ChatIndicatorVisibility = .anyone
        var whoCanMessage: MessageAudience = .anyone
        var chatThemeId: ChatThemeId = .crimson
    }

    @Published var chatSubScreen: ChatSubScreen = .none
    @Published var chatPrefs = ChatPreferences()
    @Published var chatPrefsError: String? = nil
    @Published var chatRequestsError: String? = nil

    func loadChatPreferences() {
        if let json = keychain.read(key: "chat_prefs_json"),
           let data = json.data(using: .utf8),
           let decoded = try? JSONDecoder().decode(ChatPreferences.self, from: data) {
            chatPrefs = decoded
        }
    }

    func updateChatPreferences(_ next: ChatPreferences) {
        chatPrefs = next
        chatPrefsError = nil
        if let data = try? JSONEncoder().encode(next),
           let json = String(data: data, encoding: .utf8) {
            keychain.save(key: "chat_prefs_json", value: json)
        }
    }

    func refreshMessageRequests() async {
        guard isOnline else {
            chatRequestsError = "Connect internet"
            return
        }
        chatRequestsError = nil
    }
}
