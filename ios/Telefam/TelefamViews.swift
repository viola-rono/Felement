import SwiftUI
import AuthenticationServices
import PhotosUI
import UIKit

struct TelefamIOSApp: App {
    @StateObject private var state = TelefamAppState()
    @Environment(\.scenePhase) private var scenePhase

    var body: some Scene {
        WindowGroup {
            ZStack {
                switch state.route {
                case .phoneAuth: PhoneAuthIOSView(state: state)
                case .otpVerify: OtpVerifyIOSView(state: state)
                case .profileSetup: ProfileSetupIOSView(state: state)
                case .home: TelefamHomeIOSView(state: state)
                }
                // Full No Internet overlay only on unauthenticated screens;
                // signed-in users stay inside cached Home with a small offline icon.
                if !state.isOnline && state.route != .home {
                    VStack(spacing: 16) {
                        Image(systemName: "wifi.slash")
                            .font(.system(size: 36, weight: .semibold))
                            .foregroundColor(TelefamColors.crimson)
                        Text("No Internet Connection")
                            .font(.title3.bold())
                    }
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .background(.ultraThinMaterial)
                }
            }
            .onChange(of: scenePhase) { _, newPhase in
                if newPhase == .active { state.refreshTokenIfNeeded() }
            }
            .onOpenURL { url in
                state.handleIncomingDeepLink(url)
            }
        }
    }
}

struct TelefamBrandHeaderIOS: View {
    var body: some View {
        VStack(spacing: 12) {
            ZStack {
                RoundedRectangle(cornerRadius: 22, style: .continuous)
                    .fill(LinearGradient(colors: [TelefamColors.crimsonBright, TelefamColors.crimsonDeep], startPoint: .topLeading, endPoint: .bottomTrailing))
                    .frame(width: 82, height: 82)
                    .shadow(color: TelefamColors.crimson.opacity(0.35), radius: 14, y: 6)
                Image(systemName: "paperplane.fill")
                    .font(.system(size: 38, weight: .semibold))
                    .foregroundColor(.white)
            }
            (Text("Tele").foregroundColor(.primary) + Text("fam").foregroundColor(TelefamColors.crimsonBright))
                .font(.system(size: 40, weight: .heavy))
            HStack(spacing: 10) {
                Rectangle().fill(TelefamColors.crimsonBright).frame(width: 26, height: 1.5)
                Text("Connect • Learn • Grow").font(.subheadline.weight(.semibold)).foregroundColor(.secondary)
                Rectangle().fill(TelefamColors.crimsonBright).frame(width: 26, height: 1.5)
            }
        }
    }
}

struct PhoneAuthIOSView: View {
    @ObservedObject var state: TelefamAppState
    @Environment(\.colorScheme) var scheme

    var body: some View {
        ScrollView {
            VStack(spacing: 20) {
                Spacer(minLength: 28)
                TelefamBrandHeaderIOS()
                Text("Join our developer community\nand be part of something bigger!")
                    .font(.headline.bold())
                    .multilineTextAlignment(.center)
                Capsule().fill(TelefamColors.crimsonBright).frame(width: 42, height: 3.5)

                VStack(spacing: 18) {
                    HStack(spacing: 12) {
                        Circle().fill(TelefamColors.crimsonBright).frame(width: 50, height: 50)
                            .overlay(Image(systemName: "phone.fill").foregroundColor(.white))
                        VStack(alignment: .leading, spacing: 2) {
                            Text("Enter Your Phone Number").font(.headline.bold())
                            Text("We'll send a verification code to your number").font(.caption).foregroundColor(.secondary)
                        }
                        Spacer()
                    }
                    HStack(spacing: 10) {
                        Text("🇰🇪 \(state.countryCode)")
                            .padding(.horizontal, 14).frame(height: 50)
                            .background(Color(.secondarySystemBackground))
                            .clipShape(Capsule())
                        TextField("Phone number", text: $state.phone)
                            .keyboardType(.phonePad)
                            .padding(.horizontal, 16).frame(height: 50)
                            .background(Color(.secondarySystemBackground))
                            .clipShape(Capsule())
                    }
                    Button {
                        state.route = .otpVerify
                    } label: {
                        HStack(spacing: 10) {
                            Text("Send OTP").font(.headline.bold())
                            Image(systemName: "paperplane.fill")
                        }
                        .foregroundColor(.white)
                        .frame(maxWidth: .infinity).frame(height: 54)
                        .background(LinearGradient(colors: [TelefamColors.crimsonDeep, TelefamColors.crimsonBright, TelefamColors.crimsonDeep], startPoint: .leading, endPoint: .trailing))
                        .clipShape(Capsule())
                    }
                    Text("OR").font(.caption.bold()).foregroundColor(.secondary)

                    SignInWithAppleButton(.continue) { request in
                        request.requestedScopes = [.fullName, .email]
                    } onCompletion: { result in
                        state.handleAppleSignIn(result)
                    }
                    .signInWithAppleButtonStyle(scheme == .dark ? .white : .black)
                    .frame(height: 52)
                    .clipShape(Capsule())
                }
                .padding(20)
                .background(Color(.systemBackground).opacity(0.96))
                .clipShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
                .shadow(color: .black.opacity(scheme == .dark ? 0 : 0.08), radius: 14, y: 6)
                .frame(maxWidth: 460)
            }
            .padding(.horizontal, 20)
        }
    }
}

struct OtpVerifyIOSView: View {
    @ObservedObject var state: TelefamAppState
    var body: some View {
        VStack(spacing: 22) {
            Spacer(minLength: 24)
            TelefamBrandHeaderIOS()
            VStack(spacing: 4) {
                Text("We've sent a verification code to").font(.headline)
                Text("\(state.countryCode) \(state.phone)")
                    .font(.title2.weight(.heavy)).foregroundColor(TelefamColors.crimsonBright)
            }
            TextField("••••••", text: $state.otpCode)
                .keyboardType(.numberPad)
                .multilineTextAlignment(.center)
                .font(.title.monospacedDigit())
                .padding().background(Color(.secondarySystemBackground))
                .clipShape(RoundedRectangle(cornerRadius: 14))
                .frame(maxWidth: 320)
            Button {
                state.persistProfileAndTokens(completed: false)
                state.route = .profileSetup
            } label: {
                HStack {
                    Text("Verify OTP").font(.headline.bold())
                    Image(systemName: "checkmark")
                }
                .foregroundColor(.white)
                .frame(maxWidth: .infinity).frame(height: 54)
                .background(TelefamColors.crimsonBright)
                .clipShape(Capsule())
            }
            .frame(maxWidth: 420)
            Text("Resend code in 00:\(String(format: "%02d", state.resendSecondsLeft))")
                .font(.subheadline.weight(.semibold))
                .foregroundColor(TelefamColors.crimsonBright)
            Button("Change phone number") { state.route = .phoneAuth }
                .foregroundColor(TelefamColors.crimsonBright)
            Label("Your information is secure and never shared.", systemImage: "checkmark.shield.fill")
                .font(.footnote).foregroundColor(.secondary)
            Spacer()
        }
        .padding(.horizontal, 20)
    }
}

struct ProfileSetupIOSView: View {
    @ObservedObject var state: TelefamAppState
    @State private var selectedPhoto: PhotosPickerItem?

    var body: some View {
        ScrollView {
            VStack(spacing: 18) {
                if state.isEditingExistingProfile {
                    HStack {
                        Button {
                            state.isEditingExistingProfile = false
                            state.activeTab = .profile
                            state.route = .home
                        } label: {
                            Image(systemName: "chevron.left").font(.title3.weight(.semibold))
                                .frame(width: 48, height: 48)
                        }
                        Text("Edit Profile").font(.title3.bold())
                        Spacer()
                    }
                }
                PhotosPicker(selection: $selectedPhoto, matching: .images) {
                    ZStack {
                        Circle()
                            .stroke(TelefamColors.crimsonBright, style: StrokeStyle(lineWidth: 2.5, dash: [8, 6]))
                            .frame(width: 120, height: 120)
                        if let data = state.avatarImageData, let uiImage = UIImage(data: data) {
                            Image(uiImage: uiImage)
                                .resizable().scaledToFill()
                                .frame(width: 108, height: 108).clipShape(Circle())
                        } else {
                            Image(systemName: "camera.fill")
                                .font(.system(size: 32)).foregroundColor(TelefamColors.crimsonBright)
                        }
                    }
                }
                .onChange(of: selectedPhoto) { _, item in
                    Task {
                        if let data = try? await item?.loadTransferable(type: Data.self) {
                            state.avatarImageData = data
                        }
                    }
                }
                Text("Upload Profile Photo").font(.headline.bold())
                Text("Add a clear photo to help your friends recognize you.").font(.caption).foregroundColor(.secondary)

                TextField("Full Name", text: $state.fullName)
                    .padding().background(Color(.secondarySystemBackground)).clipShape(RoundedRectangle(cornerRadius: 14))
                TextField("Username", text: $state.username)
                    .textInputAutocapitalization(.never)
                    .padding().background(Color(.secondarySystemBackground)).clipShape(RoundedRectangle(cornerRadius: 14))
                DatePicker("Date of Birth", selection: $state.dateOfBirth, displayedComponents: .date)
                    .padding().background(Color(.secondarySystemBackground)).clipShape(RoundedRectangle(cornerRadius: 14))
                TextField("Enter your city or country", text: $state.location)
                    .padding().background(Color(.secondarySystemBackground)).clipShape(RoundedRectangle(cornerRadius: 14))
                TextField("Bio", text: $state.bio, axis: .vertical)
                    .lineLimit(3...5)
                    .padding().background(Color(.secondarySystemBackground)).clipShape(RoundedRectangle(cornerRadius: 14))

                Button("Save Changes") {
                    let returnToProfile = state.isEditingExistingProfile
                    state.persistProfileAndTokens(completed: true)
                    state.activeTab = returnToProfile ? .profile : .home
                    state.activeTopRoute = nil
                    state.isEditingExistingProfile = false
                    state.route = .home
                }
                .font(.headline.bold())
                .foregroundColor(.white)
                .frame(maxWidth: .infinity).frame(height: 54)
                .background(TelefamColors.crimsonBright)
                .clipShape(Capsule())
            }
            .padding(20)
            .frame(maxWidth: 480)
        }
    }
}

struct TelefamHomeIOSView: View {
    @ObservedObject var state: TelefamAppState
    @Environment(\.colorScheme) var scheme

    private var barBg: Color { scheme == .dark ? TelefamColors.darkBar : .white }
    private var circleBg: Color { scheme == .dark ? TelefamColors.darkCircle : Color(.secondarySystemBackground) }

    private var isProfileTab: Bool { state.activeTopRoute == nil && state.activeTab == .profile }
    private var isChatsTab: Bool { state.activeTopRoute == nil && state.activeTab == .chats }

    var body: some View {
        VStack(spacing: 0) {
            if !isProfileTab && !isChatsTab {
                // Top bar matching Image 3
                HStack(spacing: 10) {
                    if let top = state.activeTopRoute {
                        Button { state.activeTopRoute = nil } label: {
                            Image(systemName: "chevron.left").font(.title3.weight(.semibold)).foregroundColor(.primary)
                                .frame(width: 44, height: 44)
                        }
                        Text(topTitle(top)).font(.title3.bold())
                        Spacer()
                    } else {
                        ZStack {
                            RoundedRectangle(cornerRadius: 12, style: .continuous)
                                .fill(LinearGradient(colors: [TelefamColors.crimsonBright, TelefamColors.crimsonDeep], startPoint: .topLeading, endPoint: .bottomTrailing))
                                .frame(width: 40, height: 40)
                            Image(systemName: "paperplane.fill").font(.system(size: 19)).foregroundColor(.white)
                        }
                        (Text("Tele").foregroundColor(.primary) + Text("fam").foregroundColor(TelefamColors.crimsonBright))
                            .font(.system(size: 25, weight: .bold))
                        if !state.isOnline {
                            Image(systemName: "wifi.slash").font(.footnote).foregroundColor(.secondary)
                        }
                        Spacer()
                        topIconButton("magnifyingglass") { state.activeTopRoute = .search }
                        topIconButton("bell") { state.activeTopRoute = .notifications } // Clean bell, no badge
                        topIconButton("person.2") { state.activeTopRoute = .contacts }
                    }
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 10)
            }

            // Real Contacts, Owner Profile, Settings, or pure native Coming Soon state
            if state.activeTopRoute == .contacts {
                ContactsIOSView(state: state)
                    .onAppear { state.loadCachedContacts() }
            } else if isProfileTab && state.showSettingsScreen {
                SettingsComingSoonIOSView(state: state)
            } else if isProfileTab {
                OwnerProfileIOSView(state: state)
            } else if isChatsTab && state.chatSubScreen == .privacy {
                ChatPrivacyIOSView(state: state)
            } else if isChatsTab && state.chatSubScreen == .requests {
                MessageRequestsIOSView(state: state)
            } else if isChatsTab && state.chatSubScreen == .theme {
                ChatThemeIOSView(state: state)
            } else if isChatsTab {
                ChatsIOSView(state: state)
            } else {
                VStack(spacing: 14) {
                    Circle().fill(TelefamColors.crimsonBright.opacity(0.14)).frame(width: 72, height: 72)
                        .overlay(Image(systemName: currentSymbol()).font(.title2).foregroundColor(TelefamColors.crimsonBright))
                    Text(currentTitle()).font(.title3.bold())
                    Text("Coming soon").font(.subheadline).foregroundColor(.secondary)
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
            }

            // Bottom navigation bar matching Image 3 with floating crimson + button
            ZStack(alignment: .top) {
                VStack(spacing: 0) {
                    Divider()
                    HStack {
                        bottomTab(.home, label: "Home", systemName: state.activeTab == .home && state.activeTopRoute == nil ? "house.fill" : "house")
                        bottomTab(.reels, label: "Reels", systemName: "film")
                        Button {
                            state.activeTab = .post; state.activeTopRoute = nil
                        } label: {
                            Text("Post").font(.caption2.weight(.medium))
                                .foregroundColor(state.activeTab == .post && state.activeTopRoute == nil ? TelefamColors.crimsonBright : .secondary)
                                .frame(maxWidth: .infinity).padding(.top, 26)
                        }
                        bottomTab(.chats, label: "Chats", systemName: "bubble.left")
                        Button {
                            state.activeTab = .profile; state.activeTopRoute = nil; state.showSettingsScreen = false
                        } label: {
                            VStack(spacing: 3) {
                                userAvatar(size: 27, borderColor: state.activeTab == .profile && state.activeTopRoute == nil ? TelefamColors.crimsonBright : .secondary.opacity(0.4), width: state.activeTab == .profile && state.activeTopRoute == nil ? 2 : 1.2)
                                Text("Profile").font(.caption2.weight(.medium))
                                    .foregroundColor(state.activeTab == .profile && state.activeTopRoute == nil ? TelefamColors.crimsonBright : .secondary)
                            }.frame(maxWidth: .infinity)
                        }
                    }
                    .frame(height: 64)
                    .background(barBg)
                }
                Button {
                    state.activeTab = .post; state.activeTopRoute = nil
                } label: {
                    ZStack {
                        Circle().fill(barBg).frame(width: 58, height: 58)
                        Circle().fill(LinearGradient(colors: [TelefamColors.crimsonBright, TelefamColors.crimsonDeep], startPoint: .topLeading, endPoint: .bottomTrailing)).frame(width: 52, height: 52)
                        Image(systemName: "plus").font(.title2.weight(.semibold)).foregroundColor(.white)
                    }
                }
                .offset(y: -18)
            }
        }
        .background(scheme == .dark ? TelefamColors.darkBackground : .white)
        .fullScreenCover(isPresented: $state.isOtherProfileOpen) {
            OtherUserProfileIOSView(state: state)
        }
    }

    private func topIconButton(_ symbol: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Circle().fill(circleBg).frame(width: 42, height: 42)
                .overlay(Image(systemName: symbol).font(.body.weight(.medium)).foregroundColor(.primary))
        }
    }

    private func bottomTab(_ tab: TelefamAppState.HomeTab, label: String, systemName: String) -> some View {
        let selected = state.activeTopRoute == nil && state.activeTab == tab
        return Button {
            state.activeTab = tab; state.activeTopRoute = nil; state.chatSubScreen = .none
        } label: {
            VStack(spacing: 3) {
                Image(systemName: systemName).font(.system(size: 21))
                Text(label).font(.caption2.weight(selected ? .semibold : .medium))
            }
            .foregroundColor(selected ? TelefamColors.crimsonBright : .secondary)
            .frame(maxWidth: .infinity)
        }
    }

    @ViewBuilder
    private func userAvatar(size: CGFloat, borderColor: Color, width: CGFloat) -> some View {
        if let data = state.avatarImageData, let img = UIImage(data: data) {
            Image(uiImage: img).resizable().scaledToFill()
                .frame(width: size, height: size).clipShape(Circle())
                .overlay(Circle().stroke(borderColor, lineWidth: width))
        } else {
            Circle().fill(TelefamColors.crimson).frame(width: size, height: size)
                .overlay(Text(String(state.fullName.prefix(1).uppercased()).isEmpty ? "T" : String(state.fullName.prefix(1).uppercased())).font(.system(size: size * 0.42, weight: .bold)).foregroundColor(.white))
                .overlay(Circle().stroke(borderColor, lineWidth: width))
        }
    }

    private func topTitle(_ t: TelefamAppState.TopRoute) -> String {
        switch t { case .search: "Search"; case .notifications: "Notifications"; case .contacts: "Contacts" }
    }

    private func currentTitle() -> String {
        if let top = state.activeTopRoute { return topTitle(top) }
        switch state.activeTab { case .home: "Home"; case .reels: "Reels"; case .post: "Post"; case .chats: "Chats"; case .profile: "Profile" }
    }

    private func currentSymbol() -> String {
        if let top = state.activeTopRoute {
            switch top { case .search: return "magnifyingglass"; case .notifications: return "bell"; case .contacts: return "person.2" }
        }
        switch state.activeTab { case .home: return "house"; case .reels: return "film"; case .post: return "plus"; case .chats: return "bubble.left"; case .profile: return "person" }
    }
}

struct ContactsIOSView: View {
    @ObservedObject var state: TelefamAppState
    @Environment(\.colorScheme) var scheme

    private var cardBg: Color { scheme == .dark ? TelefamColors.darkField : Color(.secondarySystemBackground) }

    var body: some View {
        VStack(spacing: 12) {
            // 5 Category Cards matching Image 4
            HStack(spacing: 8) {
                categoryCard(.all, title: "All", symbol: "person.2")
                categoryCard(.followers, title: "Followers", symbol: "star")
                categoryCard(.following, title: "Following", symbol: "person.badge.plus")
                categoryCard(.groups, title: "Groups", symbol: "person.3")
                categoryCard(.channels, title: "Channels", symbol: "paperplane")
            }
            .padding(.horizontal, 14)

            // Search Pill + Filter Button
            HStack(spacing: 10) {
                HStack(spacing: 8) {
                    Image(systemName: "magnifyingglass").foregroundColor(.secondary)
                    TextField("Search users, groups or channels...", text: $state.contactsQuery)
                        .textInputAutocapitalization(.never)
                }
                .padding(.horizontal, 14).frame(height: 46)
                .background(cardBg).clipShape(Capsule())
                Menu {
                    Button("All relationships") { state.contactsFilter = nil }
                    Button("Friends") { state.contactsFilter = .friends }
                    Button("Follow Back") { state.contactsFilter = .followBack }
                    Button("Following") { state.contactsFilter = .following }
                    Button("Follow") { state.contactsFilter = .none }
                } label: {
                    Circle().fill(cardBg).frame(width: 46, height: 46)
                        .overlay(
                            Image(systemName: "slider.horizontal.3")
                                .foregroundColor(state.contactsFilter != nil ? TelefamColors.crimsonBright : .primary)
                        )
                }
            }
            .padding(.horizontal, 14)

            if !state.isOnline {
                HStack {
                    Image(systemName: "wifi.slash").foregroundColor(TelefamColors.crimsonBright)
                    Text("Connect internet").font(.subheadline.weight(.medium))
                    Spacer()
                }
                .padding(.horizontal, 14).padding(.vertical, 8)
                .background(TelefamColors.crimsonBright.opacity(0.12))
                .clipShape(RoundedRectangle(cornerRadius: 12))
                .padding(.horizontal, 14)
            }

            if let err = state.contactsError {
                Text(err).font(.subheadline.weight(.medium))
                    .foregroundColor(TelefamColors.crimsonBright)
                    .padding(.horizontal, 14)
            }

            if state.contactsTab == .groups || state.contactsTab == .channels {
                VStack(spacing: 10) {
                    Spacer()
                    Image(systemName: state.contactsTab == .groups ? "person.3" : "paperplane")
                        .font(.title).foregroundColor(TelefamColors.crimsonBright)
                    Text(state.contactsTab == .groups ? "Groups" : "Channels").font(.title3.bold())
                    Text("Coming soon").font(.subheadline).foregroundColor(.secondary)
                    Spacer()
                }
            } else {
                HStack {
                    Text(sectionTitle()).font(.headline.bold())
                    Spacer()
                    Menu {
                        ForEach(TelefamAppState.ContactsSort.allCases, id: \.self) { opt in
                            Button(sortTitle(opt)) { state.contactsSort = opt }
                        }
                    } label: {
                        HStack(spacing: 4) {
                            Text("Sort by: \(sortTitle(state.contactsSort))").font(.caption)
                            Image(systemName: "chevron.down").font(.caption2)
                        }.foregroundColor(.secondary)
                    }
                }
                .padding(.horizontal, 14)

                let rows = state.filteredContacts
                if rows.isEmpty {
                    VStack(spacing: 10) {
                        Spacer()
                        Image(systemName: "person.2").font(.title).foregroundColor(TelefamColors.crimsonBright)
                        Text("No users yet").font(.headline)
                        Spacer()
                    }
                } else {
                    ScrollView {
                        LazyVStack(spacing: 12) {
                            ForEach(rows) { user in
                                HStack(spacing: 12) {
                                    Button {
                                        state.openUserProfile(from: user)
                                    } label: {
                                        HStack(spacing: 12) {
                                            Circle().fill(TelefamColors.crimson).frame(width: 46, height: 46)
                                                .overlay(Text(String(user.fullName.prefix(1).uppercased())).foregroundColor(.white).bold())
                                            VStack(alignment: .leading, spacing: 2) {
                                                Text(user.fullName).font(.subheadline.weight(.semibold)).foregroundColor(.primary)
                                                Text("@\(user.username)").font(.caption).foregroundColor(.secondary)
                                            }
                                            Spacer(minLength: 4)
                                        }
                                        .contentShape(Rectangle())
                                    }
                                    .buttonStyle(.plain)
                                    Button { state.toggleFollow(user: user) } label: {
                                        Text(actionTitle(user.relationship))
                                            .font(.caption.weight(.semibold))
                                            .foregroundColor(user.relationship == .following ? .primary : .white)
                                            .padding(.horizontal, 14).padding(.vertical, 9)
                                            .background(actionColor(user.relationship))
                                            .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
                                    }
                                }
                                .padding(.horizontal, 14)
                            }
                        }
                        .padding(.vertical, 6)
                    }
                }
            }
        }
        .padding(.top, 4)
    }

    private func categoryCard(_ tab: TelefamAppState.ContactsTab, title: String, symbol: String) -> some View {
        let active = state.contactsTab == tab
        return Button { state.contactsTab = tab } label: {
            VStack(spacing: 6) {
                Image(systemName: symbol).font(.system(size: 18, weight: .medium))
                Text(title).font(.system(size: 11, weight: active ? .semibold : .medium)).lineLimit(1)
            }
            .foregroundColor(active ? .white : .primary)
            .frame(maxWidth: .infinity).frame(height: 64)
            .background(active ? TelefamColors.crimsonBright : cardBg)
            .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
        }
    }

    private func sectionTitle() -> String {
        switch state.contactsTab {
        case .followers: return "Followers"
        case .following: return "Following"
        default: return "Discover People"
        }
    }

    private func sortTitle(_ s: TelefamAppState.ContactsSort) -> String {
        switch s { case .default: "Default"; case .nearby: "Nearby"; case .newest: "Newest"; case .name: "Name A–Z" }
    }

    private func actionTitle(_ r: TelefamAppState.RelationshipState) -> String {
        switch r { case .friends: "Friends"; case .followBack: "Follow Back"; case .following: "Following"; case .none: "Follow" }
    }

    private func actionColor(_ r: TelefamAppState.RelationshipState) -> Color {
        switch r {
        case .friends: return TelefamColors.verified
        case .followBack, .none: return TelefamColors.crimsonBright
        case .following: return cardBg
        }
    }
}

struct SettingsComingSoonIOSView: View {
    @ObservedObject var state: TelefamAppState

    var body: some View {
        VStack(spacing: 0) {
            HStack {
                Button { state.showSettingsScreen = false } label: {
                    Image(systemName: "chevron.left").font(.title3.weight(.semibold))
                        .frame(width: 48, height: 48)
                }
                Text("Settings").font(.title3.bold())
                Spacer()
                Button { state.signOut() } label: {
                    Image(systemName: "rectangle.portrait.and.arrow.right")
                        .font(.title3).foregroundColor(TelefamColors.crimsonBright)
                        .frame(width: 48, height: 48)
                }
            }
            .padding(.horizontal, 8)
            Spacer()
            Circle().fill(TelefamColors.crimsonBright.opacity(0.14)).frame(width: 72, height: 72)
                .overlay(Image(systemName: "gearshape").font(.title2).foregroundColor(TelefamColors.crimsonBright))
            Text("Settings").font(.title3.bold()).padding(.top, 12)
            Text("Coming soon").font(.subheadline).foregroundColor(.secondary)
            Spacer()
        }
    }
}

struct OwnerProfileIOSView: View {
    @ObservedObject var state: TelefamAppState
    @Environment(\.colorScheme) var scheme
    @State private var selectedAvatar: PhotosPickerItem?
    @State private var selectedBanner: PhotosPickerItem?
    @State private var showBannerSheet = false
    @State private var slideIndex = 0
    @State private var slideProgress: Double = 0

    private var surfaceBg: Color { scheme == .dark ? TelefamColors.darkBackground : .white }
    private var pillBg: Color { scheme == .dark ? TelefamColors.darkField : .white }
    private var pillBorder: Color { scheme == .dark ? TelefamColors.darkBorder : Color.gray.opacity(0.3) }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 0) {
                // Panoramic animated landscape or 5s dust slideshow + overlapping avatar
                ZStack(alignment: .bottomLeading) {
                    ZStack(alignment: .bottomTrailing) {
                        Group {
                            if state.backgroundPhotos.isEmpty {
                                AnimatedLandscapeBannerIOSView(isDark: scheme == .dark, surfaceBg: surfaceBg)
                            } else {
                                DustSlideshowIOSView(
                                    photos: state.backgroundPhotos,
                                    surfaceBg: surfaceBg,
                                    currentIndex: slideIndex,
                                    dustProgress: slideProgress
                                )
                            }
                        }
                        .frame(height: 224)

                        Button { showBannerSheet = true } label: {
                            HStack(spacing: 6) {
                                Image(systemName: "camera.fill").font(.caption)
                                Text("Change Background").font(.caption.weight(.semibold))
                            }
                            .foregroundColor(.white)
                            .padding(.horizontal, 12).padding(.vertical, 8)
                            .background(Color.black.opacity(0.58))
                            .clipShape(Capsule())
                        }
                        .padding(.trailing, 14).padding(.bottom, 34)
                    }

                    // Overlapping avatar + camera button
                    ZStack(alignment: .bottomTrailing) {
                        Group {
                            if let data = state.avatarImageData, let img = UIImage(data: data) {
                                Image(uiImage: img).resizable().scaledToFill()
                            } else {
                                Circle().fill(TelefamColors.crimson)
                                    .overlay(Text(String(state.fullName.prefix(1).uppercased()).isEmpty ? "T" : String(state.fullName.prefix(1).uppercased())).font(.largeTitle.bold()).foregroundColor(.white))
                            }
                        }
                        .frame(width: 112, height: 112)
                        .clipShape(Circle())
                        .overlay(Circle().stroke(surfaceBg, lineWidth: 4))
                        .shadow(color: .black.opacity(0.18), radius: 8, y: 3)

                        PhotosPicker(selection: $selectedAvatar, matching: .images) {
                            Circle().fill(scheme == .dark ? TelefamColors.darkCircle : .white)
                                .frame(width: 38, height: 38)
                                .overlay(Image(systemName: "camera.fill").font(.system(size: 16)).foregroundColor(.primary))
                                .shadow(color: .black.opacity(0.18), radius: 4, y: 2)
                        }
                    }
                    .offset(x: 18, y: 28)
                }
                .padding(.bottom, 8)

                // Edit Profile & Settings buttons aligned right
                HStack(spacing: 10) {
                    Spacer()
                    Button {
                        state.isEditingExistingProfile = true
                        state.route = .profileSetup
                    } label: {
                        HStack(spacing: 6) {
                            Image(systemName: "pencil").font(.subheadline)
                            Text("Edit Profile").font(.subheadline.weight(.semibold))
                        }
                        .foregroundColor(.primary)
                        .padding(.horizontal, 14).frame(height: 44)
                        .background(pillBg)
                        .overlay(Capsule().stroke(pillBorder, lineWidth: 1))
                        .clipShape(Capsule())
                    }

                    Button { state.showSettingsScreen = true } label: {
                        HStack(spacing: 6) {
                            Image(systemName: "gearshape").font(.subheadline)
                            Text("Settings").font(.subheadline.weight(.semibold))
                        }
                        .foregroundColor(.primary)
                        .padding(.horizontal, 14).frame(height: 44)
                        .background(pillBg)
                        .overlay(Capsule().stroke(pillBorder, lineWidth: 1))
                        .clipShape(Capsule())
                    }
                }
                .padding(.horizontal, 16)
                .padding(.top, 2)

                // Identity block (NO verification badge)
                VStack(alignment: .leading, spacing: 4) {
                    Text(state.fullName.isEmpty ? "Telefam User" : state.fullName)
                        .font(.title2.bold())
                    Text("@\(state.username.isEmpty ? "telefam" : state.username)")
                        .font(.subheadline).foregroundColor(.secondary)
                    if !state.bio.isEmpty {
                        Text("“ \(state.bio)")
                            .font(.subheadline)
                            .padding(.top, 4)
                    }
                }
                .padding(.horizontal, 18)
                .padding(.top, 14)

                if !state.isOnline {
                    HStack {
                        Image(systemName: "wifi.slash").foregroundColor(TelefamColors.crimsonBright)
                        Text("Connect internet").font(.subheadline.weight(.medium))
                        Spacer()
                    }
                    .padding(10)
                    .background(TelefamColors.crimsonBright.opacity(0.12))
                    .clipShape(RoundedRectangle(cornerRadius: 12))
                    .padding(.horizontal, 16).padding(.top, 12)
                }

                // Followers | Following | Share Profile (HTTPS link only)
                HStack(spacing: 14) {
                    VStack {
                        Text(TelefamAppState.formatCompactCount(state.followersCount)).font(.title3.bold())
                        Text("Followers").font(.caption).foregroundColor(.secondary)
                    }.frame(minWidth: 68)
                    Rectangle().fill(pillBorder).frame(width: 1, height: 32)
                    VStack {
                        Text(TelefamAppState.formatCompactCount(state.followingCount)).font(.title3.bold())
                        Text("Following").font(.caption).foregroundColor(.secondary)
                    }.frame(minWidth: 68)
                    Spacer(minLength: 4)
                    if let url = state.buildProfileShareURL() {
                        ShareLink(item: url) {
                            HStack(spacing: 8) {
                                Image(systemName: "square.and.arrow.up")
                                Text("Share Profile").font(.subheadline.weight(.semibold))
                            }
                            .foregroundColor(.white)
                            .frame(maxWidth: .infinity).frame(height: 46)
                            .background(TelefamColors.crimsonBright)
                            .clipShape(Capsule())
                        }
                    }
                }
                .padding(.horizontal, 18)
                .padding(.top, 18)

                // 4 Content Filter Pills (all pure Coming soon)
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        contentPill(.posts, label: "Posts", symbol: "square.grid.2x2")
                        contentPill(.reposts, label: "Reposts", symbol: "arrow.2.squarepath")
                        contentPill(.locked, label: "Locked", symbol: "lock")
                        contentPill(.saved, label: "Saved", symbol: "bookmark")
                    }
                    .padding(.horizontal, 16)
                }
                .padding(.top, 18)

                VStack(spacing: 10) {
                    Circle().fill(TelefamColors.crimsonBright.opacity(0.14)).frame(width: 64, height: 64)
                        .overlay(Image(systemName: tabSymbol(state.profileContentTab)).font(.title3).foregroundColor(TelefamColors.crimsonBright))
                    Text(tabLabel(state.profileContentTab)).font(.headline.bold())
                    Text("Coming soon").font(.subheadline).foregroundColor(.secondary)
                }
                .frame(maxWidth: .infinity)
                .padding(.vertical, 36)
            }
        }
        .ignoresSafeArea(edges: .top)
        .refreshable {
            await state.refreshProfile()
        }
        .onChange(of: selectedAvatar) { _, item in
            Task {
                if let data = try? await item?.loadTransferable(type: Data.self) {
                    state.avatarImageData = data
                    state.persistProfileAndTokens(completed: true)
                }
            }
        }
        .sheet(isPresented: $showBannerSheet) {
            NavigationStack {
                List {
                    Section("\(state.backgroundPhotos.count)/\(TelefamAppState.maxBackgroundPhotos) photos") {
                        ForEach(state.backgroundPhotos) { item in
                            HStack(spacing: 12) {
                                if let ui = UIImage(data: item.imageData) {
                                    Image(uiImage: ui).resizable().scaledToFill()
                                        .frame(width: 96, height: 54).clipShape(RoundedRectangle(cornerRadius: 8))
                                }
                                Text("Slide \(item.slotIndex + 1)").font(.subheadline.weight(.medium))
                                Spacer()
                                Button(role: .destructive) { state.deleteBackgroundPhoto(id: item.id) } label: {
                                    Image(systemName: "trash").frame(width: 44, height: 44)
                                }
                            }
                        }
                        if state.backgroundPhotos.count < TelefamAppState.maxBackgroundPhotos {
                            PhotosPicker(selection: $selectedBanner, matching: .images) {
                                Label("Add Background Photo", systemImage: "plus.circle.fill")
                                    .foregroundColor(TelefamColors.crimsonBright)
                            }
                        }
                    }
                }
                .navigationTitle("Backgrounds")
                .toolbar {
                    ToolbarItem(placement: .confirmationAction) { Button("Done") { showBannerSheet = false } }
                }
                .onChange(of: selectedBanner) { _, item in
                    Task {
                        if let data = try? await item?.loadTransferable(type: Data.self) {
                            state.addBackgroundPhoto(rawData: data)
                            selectedBanner = nil
                        }
                    }
                }
            }
            .presentationDetents([.medium])
        }
        .task(id: state.backgroundPhotos.count) {
            guard state.backgroundPhotos.count >= 2 else { slideIndex = 0; slideProgress = 0; return }
            while !Task.isCancelled {
                slideProgress = 0
                try? await Task.sleep(for: .milliseconds(3800))
                let steps = 24
                for s in 1...steps {
                    guard !Task.isCancelled else { return }
                    slideProgress = Double(s) / Double(steps)
                    try? await Task.sleep(for: .milliseconds(50))
                }
                slideIndex = (slideIndex + 1) % max(1, state.backgroundPhotos.count)
            }
        }
    }

    private func contentPill(_ tab: TelefamAppState.ProfileContentTab, label: String, symbol: String) -> some View {
        let active = state.profileContentTab == tab
        return Button { state.profileContentTab = tab } label: {
            HStack(spacing: 6) {
                Image(systemName: symbol).font(.caption)
                Text(label).font(.subheadline.weight(.semibold))
            }
            .foregroundColor(active ? .white : .primary)
            .padding(.horizontal, 16).frame(height: 44)
            .background(active ? TelefamColors.crimsonBright : pillBg)
            .overlay(Capsule().stroke(active ? Color.clear : pillBorder, lineWidth: 1))
            .clipShape(Capsule())
        }
    }

    private func tabLabel(_ t: TelefamAppState.ProfileContentTab) -> String {
        switch t { case .posts: "Posts"; case .reposts: "Reposts"; case .locked: "Locked"; case .saved: "Saved" }
    }
    private func tabSymbol(_ t: TelefamAppState.ProfileContentTab) -> String {
        switch t { case .posts: "square.grid.2x2"; case .reposts: "arrow.2.squarepath"; case .locked: "lock"; case .saved: "bookmark" }
    }
}

struct AnimatedLandscapeBannerIOSView: View {
    let isDark: Bool
    let surfaceBg: Color

    var body: some View {
        TimelineView(.animation) { timeline in
            let t = timeline.date.timeIntervalSinceReferenceDate
            Canvas { ctx, size in
                let w = size.width
                let h = size.height
                let skyColors: [Color] = isDark
                    ? [Color(red: 0.14, green: 0.11, blue: 0.28), Color(red: 0.45, green: 0.20, blue: 0.36), Color(red: 0.85, green: 0.42, blue: 0.22)]
                    : [Color(red: 0.24, green: 0.28, blue: 0.62), Color(red: 0.82, green: 0.42, blue: 0.50), Color(red: 1.0, green: 0.72, blue: 0.28)]
                ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .linearGradient(Gradient(colors: skyColors), startPoint: .top, endPoint: CGPoint(x: w * 0.5, y: h * 0.66)))

                // Slowly rising glowing sun
                let sunPhase = (sin(t * 0.18) + 1.0) * 0.5
                let sunCenter = CGPoint(x: w * 0.36, y: h * (0.58 - 0.11 * sunPhase))
                ctx.fill(Path(ellipseIn: CGRect(x: sunCenter.x - 54, y: sunCenter.y - 54, width: 108, height: 108)), with: .color(Color.orange.opacity(0.32)))
                ctx.fill(Path(ellipseIn: CGRect(x: sunCenter.x - 22, y: sunCenter.y - 22, width: 44, height: 44)), with: .color(Color(red: 1.0, green: 0.96, blue: 0.78)))

                // Drifting clouds
                let cloudOffset = CGFloat((t * 14).truncatingRemainder(dividingBy: Double(w + 180))) - 90
                ctx.fill(Path(ellipseIn: CGRect(x: cloudOffset, y: h * 0.22, width: 108, height: 22)), with: .color(.white.opacity(0.28)))
                ctx.fill(Path(ellipseIn: CGRect(x: w - cloudOffset * 0.7, y: h * 0.30, width: 88, height: 18)), with: .color(.white.opacity(0.22)))

                // Distant mountain ridge
                var ridge = Path()
                ridge.move(to: CGPoint(x: 0, y: h * 0.62))
                ridge.addLine(to: CGPoint(x: w * 0.28, y: h * 0.48))
                ridge.addLine(to: CGPoint(x: w * 0.54, y: h * 0.56))
                ridge.addLine(to: CGPoint(x: w * 0.78, y: h * 0.36))
                ridge.addLine(to: CGPoint(x: w, y: h * 0.44))
                ridge.addLine(to: CGPoint(x: w, y: h * 0.66))
                ridge.addLine(to: CGPoint(x: 0, y: h * 0.66))
                ridge.closeSubpath()
                ctx.fill(ridge, with: .color(isDark ? Color(red: 0.16, green: 0.14, blue: 0.30) : Color(red: 0.30, green: 0.24, blue: 0.48)))

                // Shimmering ocean waves
                ctx.fill(Path(CGRect(x: 0, y: h * 0.63, width: w, height: h * 0.37)), with: .linearGradient(Gradient(colors: [Color(red: 0.96, green: 0.56, blue: 0.32), Color(red: 0.24, green: 0.16, blue: 0.42)]), startPoint: CGPoint(x: w * 0.5, y: h * 0.63), endPoint: CGPoint(x: w * 0.5, y: h)))
                for row in 0..<5 {
                    let y = h * (0.67 + CGFloat(row) * 0.055)
                    let shift = CGFloat(sin(t * 1.4 + Double(row))) * 16
                    ctx.fill(Path(roundedRect: CGRect(x: w * 0.20 + shift, y: y, width: w * 0.28, height: 2.5), cornerRadius: 2), with: .color(.yellow.opacity(0.45 - Double(row) * 0.06)))
                }

                // Swaying pine trees silhouette
                for i in 0..<6 {
                    let x = (i < 3) ? w * CGFloat(0.05 + Double(i) * 0.055) : w * CGFloat(0.82 + Double(i - 3) * 0.06)
                    let sway = CGFloat(sin(t * 1.2 + Double(i))) * 3.0
                    let treeH: CGFloat = (i % 2 == 0) ? 46 : 34
                    var p = Path()
                    p.move(to: CGPoint(x: x + sway, y: h * 0.80 - treeH))
                    p.addLine(to: CGPoint(x: x - 14, y: h * 0.80))
                    p.addLine(to: CGPoint(x: x + 14, y: h * 0.80))
                    p.closeSubpath()
                    ctx.fill(p, with: .color(Color(red: 0.06, green: 0.10, blue: 0.08)))
                }

                // Top crimson wave ribbon
                var ribbon = Path()
                ribbon.move(to: .zero)
                ribbon.addLine(to: CGPoint(x: w, y: 0))
                ribbon.addLine(to: CGPoint(x: w, y: h * 0.14))
                ribbon.addCurve(to: CGPoint(x: w * 0.18, y: h * 0.16), control1: CGPoint(x: w * 0.72, y: h * 0.24), control2: CGPoint(x: w * 0.48, y: h * 0.02))
                ribbon.addCurve(to: CGPoint(x: 0, y: h * 0.12), control1: CGPoint(x: w * 0.08, y: h * 0.21), control2: CGPoint(x: w * 0.03, y: h * 0.18))
                ribbon.closeSubpath()
                ctx.fill(ribbon, with: .linearGradient(Gradient(colors: [TelefamColors.crimsonBright, TelefamColors.crimsonDeep]), startPoint: .leading, endPoint: .trailing))

                // Bottom concave arc cutout matching Owner Profile reference
                var cutout = Path()
                cutout.move(to: CGPoint(x: 0, y: h * 0.83))
                cutout.addQuadCurve(to: CGPoint(x: w, y: h * 0.85), control: CGPoint(x: w * 0.5, y: h * 1.03))
                cutout.addLine(to: CGPoint(x: w, y: h))
                cutout.addLine(to: CGPoint(x: 0, y: h))
                cutout.closeSubpath()
                ctx.fill(cutout, with: .color(surfaceBg))
            }
        }
    }
}

struct DustSlideshowIOSView: View {
    let photos: [TelefamAppState.ProfileBannerItem]
    let surfaceBg: Color
    let currentIndex: Int
    let dustProgress: Double

    var body: some View {
        let safeCur = currentIndex % max(1, photos.count)
        let safeNext = (safeCur + 1) % max(1, photos.count)
        ZStack {
            if let img = UIImage(data: photos[safeNext].imageData) {
                Image(uiImage: img).resizable().scaledToFill().frame(height: 224).clipped()
            }
            if let img = UIImage(data: photos[safeCur].imageData) {
                Image(uiImage: img).resizable().scaledToFill().frame(height: 224).clipped()
                    .opacity(max(0, 1.0 - dustProgress * 1.15))
            }
            if dustProgress > 0 {
                Canvas { ctx, size in
                    for i in 0..<180 {
                        let fx = CGFloat((i * 73) % 100) / 100.0 * size.width
                        let fy = CGFloat((i * 41) % 100) / 100.0 * size.height
                        let driftX = CGFloat(dustProgress) * (36 + CGFloat(i % 24))
                        let driftY = CGFloat(dustProgress) * (-18 + CGFloat((i % 19) - 9))
                        let alpha = max(0, 1.0 - dustProgress)
                        ctx.fill(Path(ellipseIn: CGRect(x: fx + driftX, y: fy + driftY, width: 3.5, height: 3.5)), with: .color(.white.opacity(alpha * 0.72)))
                    }
                }
            }
            Canvas { ctx, size in
                let w = size.width; let h = size.height
                var ribbon = Path()
                ribbon.move(to: .zero); ribbon.addLine(to: CGPoint(x: w, y: 0)); ribbon.addLine(to: CGPoint(x: w, y: h * 0.14))
                ribbon.addCurve(to: CGPoint(x: w * 0.18, y: h * 0.16), control1: CGPoint(x: w * 0.72, y: h * 0.24), control2: CGPoint(x: w * 0.48, y: h * 0.02))
                ribbon.addCurve(to: CGPoint(x: 0, y: h * 0.12), control1: CGPoint(x: w * 0.08, y: h * 0.21), control2: CGPoint(x: w * 0.03, y: h * 0.18))
                ribbon.closeSubpath()
                ctx.fill(ribbon, with: .linearGradient(Gradient(colors: [TelefamColors.crimsonBright, TelefamColors.crimsonDeep]), startPoint: .leading, endPoint: .trailing))
                var cutout = Path()
                cutout.move(to: CGPoint(x: 0, y: h * 0.83))
                cutout.addQuadCurve(to: CGPoint(x: w, y: h * 0.85), control: CGPoint(x: w * 0.5, y: h * 1.03))
                cutout.addLine(to: CGPoint(x: w, y: h)); cutout.addLine(to: CGPoint(x: 0, y: h)); cutout.closeSubpath()
                ctx.fill(cutout, with: .color(surfaceBg))
            }
        }
    }
}

struct OtherUserProfileIOSView: View {
    @ObservedObject var state: TelefamAppState
    @Environment(\.colorScheme) var scheme
    @State private var confirmBlock = false
    @State private var showComingSoonSheet: String? = nil

    private var surfaceBg: Color { scheme == .dark ? TelefamColors.darkBackground : .white }
    private var pillBg: Color { scheme == .dark ? TelefamColors.darkField : .white }
    private var pillBorder: Color { scheme == .dark ? TelefamColors.darkBorder : Color.gray.opacity(0.3) }

    var body: some View {
        let profile = state.otherProfile
        ScrollView {
            VStack(alignment: .leading, spacing: 0) {
                // Panoramic animated landscape + Back & 3-dots translucent overlay buttons
                ZStack(alignment: .bottomLeading) {
                    ZStack(alignment: .top) {
                        AnimatedLandscapeBannerIOSView(isDark: scheme == .dark, surfaceBg: surfaceBg)
                            .frame(height: 224)

                        HStack {
                            Button { state.closeOtherProfile() } label: {
                                Circle().fill(Color.black.opacity(0.52))
                                    .frame(width: 44, height: 44)
                                    .overlay(Image(systemName: "chevron.left").font(.body.weight(.semibold)).foregroundColor(.white))
                            }
                            Spacer()
                            if let p = profile {
                                Menu {
                                    if let url = state.buildOtherProfileShareURL() {
                                        Button {
                                            UIPasteboard.general.string = url.absoluteString
                                            state.otherProfileNotice = "Link copied"
                                        } label: {
                                            Label("Copy profile link", systemImage: "doc.on.doc")
                                        }
                                    }
                                    if p.isBlockedByMe {
                                        Button { state.unblockOtherProfile() } label: {
                                            Label("Unblock", systemImage: "hand.raised.slash")
                                        }
                                    } else {
                                        Button(role: .destructive) { confirmBlock = true } label: {
                                            Label("Block", systemImage: "hand.raised")
                                        }
                                    }
                                    Button(role: .destructive) { state.openReportSheet() } label: {
                                        Label("Report", systemImage: "flag")
                                    }
                                } label: {
                                    Circle().fill(Color.black.opacity(0.52))
                                        .frame(width: 44, height: 44)
                                        .overlay(Image(systemName: "ellipsis").rotationEffect(.degrees(90)).font(.body.weight(.semibold)).foregroundColor(.white))
                                }
                            }
                        }
                        .padding(.horizontal, 14)
                        .padding(.top, 52)
                    }

                    // Overlapping circular avatar
                    let initial = String((profile?.fullName ?? "T").prefix(1)).uppercased()
                    Circle().fill(TelefamColors.crimson)
                        .frame(width: 112, height: 112)
                        .overlay(Text(initial.isEmpty ? "T" : initial).font(.largeTitle.bold()).foregroundColor(.white))
                        .overlay(Circle().stroke(surfaceBg, lineWidth: 4))
                        .shadow(color: .black.opacity(0.18), radius: 8, y: 3)
                        .offset(x: 18, y: 28)
                }
                .padding(.bottom, 16)

                if let p = profile {
                    // Identity block (NO verification badge yet)
                    VStack(alignment: .leading, spacing: 4) {
                        Text(p.fullName.isEmpty ? "@\(p.username)" : p.fullName)
                            .font(.title2.bold())
                        Text("@\(p.username)")
                            .font(.subheadline).foregroundColor(.secondary)
                    }
                    .padding(.horizontal, 18)
                    .padding(.top, 20)

                    if !state.isOnline {
                        HStack {
                            Image(systemName: "wifi.slash").foregroundColor(TelefamColors.crimsonBright)
                            Text("Connect internet").font(.subheadline.weight(.medium))
                            Spacer()
                        }
                        .padding(10)
                        .background(TelefamColors.crimsonBright.opacity(0.12))
                        .clipShape(RoundedRectangle(cornerRadius: 12))
                        .padding(.horizontal, 16).padding(.top, 12)
                    }

                    if let notice = state.otherProfileNotice {
                        Text(notice)
                            .font(.footnote.weight(.semibold))
                            .foregroundColor(.white)
                            .padding(.horizontal, 14).padding(.vertical, 8)
                            .background(TelefamColors.darkCircle)
                            .clipShape(Capsule())
                            .padding(.horizontal, 16).padding(.top, 10)
                    }

                    if let err = state.otherProfileError {
                        Text(err)
                            .font(.footnote.weight(.medium))
                            .foregroundColor(TelefamColors.crimsonBright)
                            .padding(.horizontal, 18).padding(.top, 8)
                    }

                    if p.isBlockedByMe {
                        VStack(spacing: 14) {
                            Image(systemName: "hand.raised.fill")
                                .font(.title).foregroundColor(TelefamColors.crimsonBright)
                            Text("Blocked")
                                .font(.title3.bold())
                            Button { state.unblockOtherProfile() } label: {
                                Text("Unblock")
                                    .font(.subheadline.weight(.semibold))
                                    .foregroundColor(.white)
                                    .padding(.horizontal, 26).frame(height: 46)
                                    .background(TelefamColors.crimsonBright)
                                    .clipShape(Capsule())
                            }
                        }
                        .frame(maxWidth: .infinity)
                        .padding(24)
                        .background(pillBg)
                        .overlay(RoundedRectangle(cornerRadius: 18).stroke(pillBorder, lineWidth: 1))
                        .padding(.horizontal, 16).padding(.top, 20)
                    } else if p.isBlockingMe {
                        VStack(spacing: 12) {
                            Image(systemName: "person.slash")
                                .font(.title).foregroundColor(.secondary)
                            Text("Profile unavailable")
                                .font(.headline.bold())
                        }
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 48)
                    } else {
                        if !p.bio.isEmpty {
                            Text(p.bio)
                                .font(.subheadline)
                                .padding(.horizontal, 18)
                                .padding(.top, 8)
                        }

                        // 3-column stats: Followers | Following | Subscribers (default 0)
                        HStack {
                            statColumn(count: p.followersCount, label: "Followers")
                            Rectangle().fill(pillBorder).frame(width: 1, height: 32)
                            statColumn(count: p.followingCount, label: "Following")
                            Rectangle().fill(pillBorder).frame(width: 1, height: 32)
                            statColumn(count: p.subscribersCount, label: "Subscribers")
                        }
                        .padding(.horizontal, 16)
                        .padding(.top, 18)

                        // Action row: Follow/Friends | Message (Coming soon) | Subscribe (Coming soon)
                        HStack(spacing: 8) {
                            Button { state.toggleOtherProfileFollow() } label: {
                                HStack(spacing: 6) {
                                    Image(systemName: followIcon(p.relationship)).font(.caption.weight(.semibold))
                                    Text(followLabel(p.relationship)).font(.subheadline.weight(.semibold)).lineLimit(1)
                                }
                                .foregroundColor(p.relationship == .following ? .primary : .white)
                                .frame(maxWidth: .infinity).frame(height: 46)
                                .background(followBg(p.relationship))
                                .overlay(Capsule().stroke(p.relationship == .following ? pillBorder : Color.clear, lineWidth: 1))
                                .clipShape(Capsule())
                            }

                            Button { showComingSoonSheet = "Message" } label: {
                                HStack(spacing: 6) {
                                    Image(systemName: "bubble.left").font(.caption.weight(.semibold))
                                    Text("Message").font(.subheadline.weight(.semibold)).lineLimit(1)
                                }
                                .foregroundColor(.primary)
                                .frame(maxWidth: .infinity).frame(height: 46)
                                .background(pillBg)
                                .overlay(Capsule().stroke(pillBorder, lineWidth: 1))
                                .clipShape(Capsule())
                            }

                            Button { showComingSoonSheet = "Subscribe" } label: {
                                HStack(spacing: 6) {
                                    Image(systemName: "crown").font(.caption.weight(.semibold))
                                    Text("Subscribe").font(.subheadline.weight(.semibold)).lineLimit(1)
                                }
                                .foregroundColor(.white)
                                .frame(maxWidth: .infinity).frame(height: 46)
                                .background(TelefamColors.crimsonBright)
                                .clipShape(Capsule())
                            }
                        }
                        .padding(.horizontal, 14)
                        .padding(.top, 16)

                        // Content tabs: Posts | Reels | Repost
                        HStack(spacing: 8) {
                            otherTabPill(.posts, label: "Posts", symbol: "square.grid.2x2")
                            otherTabPill(.reels, label: "Reels", symbol: "play.rectangle")
                            otherTabPill(.repost, label: "Repost", symbol: "arrow.2.squarepath")
                        }
                        .padding(.horizontal, 14)
                        .padding(.top, 14)

                        // Clean icon + short Coming soon label
                        VStack(spacing: 10) {
                            Circle().fill(TelefamColors.crimsonBright.opacity(0.14)).frame(width: 64, height: 64)
                                .overlay(Image(systemName: otherTabSymbol(state.otherProfileTab)).font(.title3).foregroundColor(TelefamColors.crimsonBright))
                            Text(otherTabLabel(state.otherProfileTab)).font(.headline.bold())
                            Text("Coming soon").font(.subheadline).foregroundColor(.secondary)
                        }
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 44)
                    }
                } else {
                    VStack(spacing: 12) {
                        Image(systemName: "person.slash").font(.title).foregroundColor(.secondary)
                        Text("Profile unavailable").font(.headline.bold())
                    }
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 64)
                }
            }
        }
        .background(surfaceBg)
        .ignoresSafeArea(edges: .top)
        .refreshable {
            await state.refreshOtherProfile()
        }
        .alert("Block @\(profile?.username ?? "")?", isPresented: $confirmBlock) {
            Button("Cancel", role: .cancel) {}
            Button("Block", role: .destructive) { state.blockOtherProfile() }
        }
        .alert(showComingSoonSheet ?? "", isPresented: Binding(
            get: { showComingSoonSheet != nil },
            set: { if !$0 { showComingSoonSheet = nil } }
        )) {
            Button("OK", role: .cancel) {}
        } message: {
            Text("Coming soon")
        }
        .sheet(isPresented: Binding(
            get: { state.reportDraft != nil },
            set: { if !$0 { state.dismissReportSheet() } }
        )) {
            ReportAccountSheetIOSView(state: state)
        }
    }

    private func statColumn(count: Int, label: String) -> some View {
        VStack(spacing: 2) {
            Text(TelefamAppState.formatCompactCount(count)).font(.title3.bold())
            Text(label).font(.caption).foregroundColor(.secondary)
        }
        .frame(maxWidth: .infinity)
    }

    private func otherTabPill(_ tab: TelefamAppState.OtherProfileTab, label: String, symbol: String) -> some View {
        let active = state.otherProfileTab == tab
        return Button { state.otherProfileTab = tab } label: {
            HStack(spacing: 6) {
                Image(systemName: symbol).font(.caption)
                Text(label).font(.subheadline.weight(.semibold))
            }
            .foregroundColor(active ? .white : .primary)
            .frame(maxWidth: .infinity).frame(height: 44)
            .background(active ? TelefamColors.crimsonBright : pillBg)
            .overlay(Capsule().stroke(active ? Color.clear : pillBorder, lineWidth: 1))
            .clipShape(Capsule())
        }
    }

    private func otherTabLabel(_ t: TelefamAppState.OtherProfileTab) -> String {
        switch t { case .posts: "Posts"; case .reels: "Reels"; case .repost: "Repost" }
    }
    private func otherTabSymbol(_ t: TelefamAppState.OtherProfileTab) -> String {
        switch t { case .posts: "square.grid.2x2"; case .reels: "play.rectangle"; case .repost: "arrow.2.squarepath" }
    }
    private func followLabel(_ r: TelefamAppState.RelationshipState) -> String {
        switch r { case .friends: "Friends"; case .followBack: "Follow Back"; case .following: "Following"; case .none: "Follow" }
    }
    private func followIcon(_ r: TelefamAppState.RelationshipState) -> String {
        switch r { case .friends: "person.2.fill"; case .followBack, .none: "person.badge.plus"; case .following: "checkmark" }
    }
    private func followBg(_ r: TelefamAppState.RelationshipState) -> Color {
        switch r { case .friends: TelefamColors.verified; case .followBack, .none: TelefamColors.crimsonBright; case .following: pillBg }
    }
}

struct ReportAccountSheetIOSView: View {
    @ObservedObject var state: TelefamAppState

    var body: some View {
        NavigationStack {
            if let draft = state.reportDraft {
                VStack(alignment: .leading, spacing: 14) {
                    switch draft.step {
                    case .reason:
                        Text("Reason").font(.headline.bold())
                        ForEach(TelefamAppState.ReportReason.allCases) { reason in
                            let selected = draft.reason == reason
                            Button {
                                state.reportDraft?.reason = reason
                                state.reportDraft?.error = nil
                            } label: {
                                HStack {
                                    Text(reason.title).foregroundColor(.primary)
                                    Spacer()
                                    Image(systemName: selected ? "checkmark.circle.fill" : "circle")
                                        .foregroundColor(selected ? TelefamColors.crimsonBright : .secondary)
                                }
                                .padding()
                                .background(Color(.secondarySystemBackground))
                                .clipShape(RoundedRectangle(cornerRadius: 12))
                            }
                        }

                    case .impersonation:
                        Text("Impersonated account").font(.headline.bold())
                        TextField("Search @username", text: Binding(
                            get: { state.reportDraft?.searchQuery ?? "" },
                            set: { state.updateReportSearchQuery($0) }
                        ))
                        .textInputAutocapitalization(.never)
                        .padding().background(Color(.secondarySystemBackground))
                        .clipShape(RoundedRectangle(cornerRadius: 12))

                        TextField("Selected username", text: Binding(
                            get: { state.reportDraft?.impersonatedUsername ?? "" },
                            set: { state.reportDraft?.impersonatedUsername = $0 }
                        ))
                        .textInputAutocapitalization(.never)
                        .padding().background(Color(.secondarySystemBackground))
                        .clipShape(RoundedRectangle(cornerRadius: 12))

                        List(draft.suggestions) { suggestion in
                            Button {
                                state.reportDraft?.impersonatedUsername = suggestion.username
                                state.reportDraft?.error = nil
                            } label: {
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(suggestion.fullName).foregroundColor(.primary).font(.subheadline.weight(.semibold))
                                    Text("@\(suggestion.username)").foregroundColor(.secondary).font(.caption)
                                }
                            }
                        }
                        .listStyle(.plain)

                    case .note:
                        Text("Note (optional)").font(.headline.bold())
                        TextField("Add details", text: Binding(
                            get: { state.reportDraft?.note ?? "" },
                            set: { state.reportDraft?.note = String($0.prefix(TelefamAppState.reportNoteMaxLength)) }
                        ), axis: .vertical)
                        .lineLimit(4...6)
                        .padding().background(Color(.secondarySystemBackground))
                        .clipShape(RoundedRectangle(cornerRadius: 12))
                        Text("\(draft.note.count)/\(TelefamAppState.reportNoteMaxLength)")
                            .font(.caption).foregroundColor(.secondary)

                    case .review:
                        Text("Review").font(.headline.bold())
                        VStack(alignment: .leading, spacing: 8) {
                            Text("Account: @\(state.otherProfile?.username ?? "")")
                            Text("Reason: \(draft.reason?.title ?? "")")
                            if !draft.impersonatedUsername.isEmpty {
                                Text("Impersonating: @\(draft.impersonatedUsername)")
                            }
                            if !draft.note.isEmpty {
                                Text("Note: \(draft.note)")
                            }
                        }
                        .font(.subheadline)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding()
                        .background(Color(.secondarySystemBackground))
                        .clipShape(RoundedRectangle(cornerRadius: 12))

                    case .done:
                        VStack(spacing: 12) {
                            Image(systemName: "checkmark.circle.fill").font(.largeTitle).foregroundColor(TelefamColors.verified)
                            Text("Submitted").font(.title3.bold())
                            if let ref = draft.referenceCode {
                                Text(ref).font(.subheadline.monospaced()).foregroundColor(.secondary)
                            }
                        }
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 24)
                    }

                    if let err = draft.error {
                        Text(err).font(.footnote.weight(.medium)).foregroundColor(TelefamColors.crimsonBright)
                    }

                    Spacer()

                    HStack(spacing: 12) {
                        if draft.step != .reason && draft.step != .done {
                            Button("Back") { state.prevReportStep() }
                                .frame(maxWidth: .infinity).frame(height: 48)
                                .background(Color(.secondarySystemBackground))
                                .foregroundColor(.primary)
                                .clipShape(Capsule())
                        }
                        if draft.step == .done {
                            Button("Done") { state.dismissReportSheet() }
                                .frame(maxWidth: .infinity).frame(height: 48)
                                .background(TelefamColors.crimsonBright)
                                .foregroundColor(.white)
                                .clipShape(Capsule())
                        } else if draft.step == .review {
                            Button("Submit") { state.submitReport() }
                                .frame(maxWidth: .infinity).frame(height: 48)
                                .background(TelefamColors.crimsonBright)
                                .foregroundColor(.white)
                                .clipShape(Capsule())
                        } else {
                            Button("Next") { state.nextReportStep() }
                                .frame(maxWidth: .infinity).frame(height: 48)
                                .background(TelefamColors.crimsonBright)
                                .foregroundColor(.white)
                                .clipShape(Capsule())
                        }
                    }
                }
                .padding()
                .navigationTitle("Report")
                .navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) {
                        Button("Close") { state.dismissReportSheet() }
                    }
                }
            }
        }
        .presentationDetents([.large])
    }
}

struct ChatWallpaperImageIOS: View {
    let themeId: TelefamAppState.ChatThemeId
    let isDark: Bool

    private var fallbackTint: Color {
        switch themeId {
        case .crimson: return isDark ? Color(red: 0.14, green: 0.04, blue: 0.06) : Color(red: 0.99, green: 0.94, blue: 0.95)
        case .magenta: return isDark ? Color(red: 0.16, green: 0.04, blue: 0.12) : Color(red: 0.99, green: 0.93, blue: 0.97)
        case .amber: return isDark ? Color(red: 0.16, green: 0.08, blue: 0.02) : Color(red: 1.0, green: 0.96, blue: 0.91)
        case .indigo: return isDark ? Color(red: 0.05, green: 0.06, blue: 0.16) : Color(red: 0.94, green: 0.95, blue: 1.0)
        }
    }

    var body: some View {
        let name = themeId.assetName(isDark: isDark)
        ZStack {
            fallbackTint
            if let ui = UIImage(named: name) {
                Image(uiImage: ui)
                    .resizable()
                    .scaledToFill()
            } else if let url = Bundle.main.url(forResource: name, withExtension: "webp"),
                      let data = try? Data(contentsOf: url),
                      let ui = UIImage(data: data) {
                Image(uiImage: ui)
                    .resizable()
                    .scaledToFill()
            }
        }
        .clipped()
    }
}

struct ChatsIOSView: View {
    @ObservedObject var state: TelefamAppState
    @Environment(\.colorScheme) var scheme

    var body: some View {
        let isDark = scheme == .dark
        VStack(spacing: 0) {
            HStack(spacing: 8) {
                Text("Telefam")
                    .font(.system(size: 24, weight: .bold))
                if !state.isOnline {
                    Image(systemName: "wifi.slash").font(.footnote).foregroundColor(.secondary)
                }
                Spacer()
                Button { state.activeTopRoute = .search } label: {
                    Image(systemName: "magnifyingglass")
                        .font(.title3.weight(.medium))
                        .foregroundColor(.primary)
                        .frame(width: 44, height: 44)
                }
                Menu {
                    Button { state.chatSubScreen = .privacy } label: {
                        Label("Privacy", systemImage: "shield")
                    }
                    Button { state.chatSubScreen = .requests } label: {
                        Label("Message Requests", systemImage: "tray")
                    }
                    Button { state.chatSubScreen = .theme } label: {
                        Label("Chat Theme", systemImage: "paintpalette")
                    }
                } label: {
                    Image(systemName: "ellipsis")
                        .rotationEffect(.degrees(90))
                        .font(.title3.weight(.medium))
                        .foregroundColor(.primary)
                        .frame(width: 44, height: 44)
                }
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 8)
            .background(isDark ? TelefamColors.darkBar : .white)

            ZStack {
                ChatWallpaperImageIOS(themeId: state.chatPrefs.chatThemeId, isDark: isDark)
                (isDark ? Color.black.opacity(0.62) : Color.white.opacity(0.78))
                VStack(spacing: 12) {
                    Circle().fill(TelefamColors.crimsonBright.opacity(0.14)).frame(width: 68, height: 68)
                        .overlay(Image(systemName: "bubble.left").font(.title2).foregroundColor(TelefamColors.crimsonBright))
                    Text("Chats").font(.title3.bold())
                    Text("Coming soon").font(.subheadline).foregroundColor(.secondary)
                }
                .padding(.horizontal, 36).padding(.vertical, 28)
                .background(isDark ? TelefamColors.darkField.opacity(0.86) : Color.white.opacity(0.9))
                .clipShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .clipped()
        }
    }
}

struct ChatPrivacyIOSView: View {
    @ObservedObject var state: TelefamAppState
    @Environment(\.colorScheme) var scheme

    private var cardBg: Color { scheme == .dark ? TelefamColors.darkField : Color(.secondarySystemBackground) }

    var body: some View {
        VStack(spacing: 0) {
            HStack {
                Button { state.chatSubScreen = .none } label: {
                    Image(systemName: "chevron.left").font(.title3.weight(.semibold)).frame(width: 44, height: 44)
                }
                Text("Privacy").font(.title3.bold())
                Spacer()
            }
            .padding(.horizontal, 8)

            ScrollView {
                VStack(spacing: 14) {
                    VStack(spacing: 0) {
                        indicatorRow("Online indicator", symbol: "eye", value: state.chatPrefs.onlineIndicator) { v in
                            var p = state.chatPrefs; p.onlineIndicator = v; state.updateChatPreferences(p)
                        }
                        Divider().padding(.leading, 48)
                        indicatorRow("Typing indicator", symbol: "keyboard", value: state.chatPrefs.typingIndicator) { v in
                            var p = state.chatPrefs; p.typingIndicator = v; state.updateChatPreferences(p)
                        }
                        Divider().padding(.leading, 48)
                        indicatorRow("Read receipts", symbol: "checkmark.circle", value: state.chatPrefs.readReceipts) { v in
                            var p = state.chatPrefs; p.readReceipts = v; state.updateChatPreferences(p)
                        }
                        Divider().padding(.leading, 48)
                        indicatorRow("Last seen", symbol: "clock", value: state.chatPrefs.lastSeen) { v in
                            var p = state.chatPrefs; p.lastSeen = v; state.updateChatPreferences(p)
                        }
                    }
                    .background(cardBg)
                    .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))

                    VStack(alignment: .leading, spacing: 10) {
                        Label("Who can message me", systemImage: "bubble.left")
                            .font(.body.weight(.medium))
                            .foregroundColor(.primary)
                        Picker("Who can message me", selection: Binding(
                            get: { state.chatPrefs.whoCanMessage },
                            set: { v in var p = state.chatPrefs; p.whoCanMessage = v; state.updateChatPreferences(p) }
                        )) {
                            Text("Anyone").tag(TelefamAppState.MessageAudience.anyone)
                            Text("Friends").tag(TelefamAppState.MessageAudience.friends)
                        }
                        .pickerStyle(.segmented)
                    }
                    .padding(16)
                    .background(cardBg)
                    .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
                }
                .padding(16)
                .frame(maxWidth: 600)
            }
        }
    }

    private func indicatorRow(
        _ title: String,
        symbol: String,
        value: TelefamAppState.ChatIndicatorVisibility,
        onChange: @escaping (TelefamAppState.ChatIndicatorVisibility) -> Void
    ) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            Label(title, systemImage: symbol)
                .font(.body.weight(.medium))
                .foregroundColor(.primary)
            Picker(title, selection: Binding(get: { value }, set: onChange)) {
                Text("Anyone").tag(TelefamAppState.ChatIndicatorVisibility.anyone)
                Text("Nobody").tag(TelefamAppState.ChatIndicatorVisibility.nobody)
            }
            .pickerStyle(.segmented)
        }
        .padding(16)
    }
}

struct MessageRequestsIOSView: View {
    @ObservedObject var state: TelefamAppState

    var body: some View {
        VStack(spacing: 0) {
            HStack {
                Button { state.chatSubScreen = .none } label: {
                    Image(systemName: "chevron.left").font(.title3.weight(.semibold)).frame(width: 44, height: 44)
                }
                Text("Message Requests").font(.title3.bold())
                Spacer()
            }
            .padding(.horizontal, 8)

            if !state.isOnline {
                HStack {
                    Image(systemName: "wifi.slash").foregroundColor(TelefamColors.crimsonBright)
                    Text("Connect internet").font(.subheadline.weight(.medium))
                    Spacer()
                }
                .padding(10)
                .background(TelefamColors.crimsonBright.opacity(0.12))
                .clipShape(RoundedRectangle(cornerRadius: 12))
                .padding(.horizontal, 16)
            }

            ScrollView {
                VStack(spacing: 12) {
                    Spacer(minLength: 110)
                    Circle().fill(TelefamColors.crimsonBright.opacity(0.14)).frame(width: 72, height: 72)
                        .overlay(Image(systemName: "tray").font(.title2).foregroundColor(TelefamColors.crimsonBright))
                    Text("No requests yet").font(.title3.bold())
                    Text("Coming soon").font(.subheadline).foregroundColor(.secondary)
                    Spacer()
                }
                .frame(maxWidth: .infinity)
            }
            .refreshable {
                await state.refreshMessageRequests()
            }
        }
    }
}

struct ChatThemeIOSView: View {
    @ObservedObject var state: TelefamAppState
    @Environment(\.colorScheme) var scheme

    var body: some View {
        let isDark = scheme == .dark
        let columns = [GridItem(.flexible(), spacing: 12), GridItem(.flexible(), spacing: 12)]

        VStack(spacing: 0) {
            HStack {
                Button { state.chatSubScreen = .none } label: {
                    Image(systemName: "chevron.left").font(.title3.weight(.semibold)).frame(width: 44, height: 44)
                }
                Text("Chat Theme").font(.title3.bold())
                Spacer()
            }
            .padding(.horizontal, 8)

            ScrollView {
                VStack(spacing: 18) {
                    ZStack(alignment: .bottomLeading) {
                        ChatWallpaperImageIOS(themeId: state.chatPrefs.chatThemeId, isDark: isDark)
                            .frame(height: 210)
                        HStack(spacing: 8) {
                            Image(systemName: "checkmark.circle.fill").foregroundColor(TelefamColors.crimsonBright)
                            Text(state.chatPrefs.chatThemeId.title).font(.subheadline.weight(.semibold))
                        }
                        .padding(.horizontal, 14).padding(.vertical, 8)
                        .background(.ultraThinMaterial)
                        .clipShape(Capsule())
                        .padding(14)
                    }
                    .clipShape(RoundedRectangle(cornerRadius: 22, style: .continuous))

                    LazyVGrid(columns: columns, spacing: 12) {
                        ForEach(TelefamAppState.ChatThemeId.allCases) { theme in
                            let selected = state.chatPrefs.chatThemeId == theme
                            Button {
                                var p = state.chatPrefs; p.chatThemeId = theme; state.updateChatPreferences(p)
                            } label: {
                                ZStack(alignment: .topTrailing) {
                                    ZStack(alignment: .bottom) {
                                        ChatWallpaperImageIOS(themeId: theme, isDark: isDark)
                                            .aspectRatio(0.78, contentMode: .fill)
                                        Text(theme.title)
                                            .font(.subheadline.weight(.semibold))
                                            .foregroundColor(.white)
                                            .frame(maxWidth: .infinity)
                                            .padding(.vertical, 10)
                                            .background(Color.black.opacity(0.56))
                                    }
                                    if selected {
                                        Image(systemName: "checkmark.circle.fill")
                                            .font(.title3)
                                            .foregroundColor(TelefamColors.crimsonBright)
                                            .background(Circle().fill(Color.white))
                                            .padding(10)
                                    }
                                }
                                .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
                                .overlay(
                                    RoundedRectangle(cornerRadius: 18, style: .continuous)
                                        .stroke(selected ? TelefamColors.crimsonBright : Color.gray.opacity(0.3), lineWidth: selected ? 2.5 : 1)
                                )
                            }
                            .buttonStyle(.plain)
                        }
                    }
                }
                .padding(16)
                .frame(maxWidth: 680)
            }
        }
    }
}
