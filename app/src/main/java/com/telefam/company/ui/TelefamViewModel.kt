package com.telefam.company.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.telefam.company.core.AvatarPipeline
import com.telefam.company.core.ChatPreferences
import com.telefam.company.core.ChatThemeId
import com.telefam.company.core.CountryCatalog
import com.telefam.company.core.CountryItem
import com.telefam.company.core.NetworkMonitor
import com.telefam.company.core.TelefamCore
import com.telefam.company.data.ContactUser
import com.telefam.company.data.OtpChallengeState
import com.telefam.company.data.ProfileBannerItem
import com.telefam.company.data.PublicUserProfile
import com.telefam.company.data.RefreshResult
import com.telefam.company.data.RelationshipState
import com.telefam.company.data.RepoResult
import com.telefam.company.data.ReportReason
import com.telefam.company.data.TelefamRepository
import com.telefam.company.data.UserProfile
import com.telefam.company.data.UserSuggestion
import com.telefam.company.ui.theme.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TelefamScreen {
    PHONE_AUTH,
    OTP_VERIFY,
    PROFILE_SETUP,
    HOME
}

enum class HomeTab {
    HOME,
    REELS,
    POST,
    CHATS,
    PROFILE
}

enum class HomeTopRoute {
    SEARCH,
    NOTIFICATIONS,
    CONTACTS
}

enum class ChatSubScreen {
    NONE,
    PRIVACY,
    REQUESTS,
    THEME
}

enum class ProfileContentTab {
    POSTS,
    REPOSTS,
    LOCKED,
    SAVED
}

enum class OtherProfileTab {
    POSTS,
    REELS,
    REPOST
}

enum class ReportStep {
    REASON,
    IMPERSONATION,
    NOTE,
    REVIEW,
    DONE
}

data class OtherProfileUiState(
    val isOpen: Boolean = false,
    val profile: PublicUserProfile = PublicUserProfile(),
    val activeTab: OtherProfileTab = OtherProfileTab.POSTS,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isMutatingFollow: Boolean = false,
    val isMutatingBlock: Boolean = false,
    val errorMessage: String? = null,
    val errorRef: String? = null
)

data class ReportDraftState(
    val targetUserId: String,
    val targetUsername: String,
    val step: ReportStep = ReportStep.REASON,
    val selectedReason: ReportReason? = null,
    val searchQuery: String = "",
    val suggestions: List<UserSuggestion> = emptyList(),
    val isSearchingUsers: Boolean = false,
    val selectedImpersonatedUsername: String? = null,
    val note: String = "",
    val isSubmitting: Boolean = false,
    val confirmationRef: String? = null,
    val errorMessage: String? = null,
    val errorRef: String? = null
)

enum class ContactsTab(val wire: String) {
    ALL("all"),
    FOLLOWERS("followers"),
    FOLLOWING("following"),
    GROUPS("groups"),
    CHANNELS("channels")
}

enum class ContactsSort(val wire: String) {
    DEFAULT("default"),
    NEARBY("nearby"),
    NEWEST("newest"),
    NAME("name")
}

data class ContactsUiState(
    val tab: ContactsTab = ContactsTab.ALL,
    val query: String = "",
    val sort: ContactsSort = ContactsSort.DEFAULT,
    val relationshipFilter: RelationshipState? = null,
    val showFilterSheet: Boolean = false,
    val items: List<ContactUser> = emptyList(),
    val nextCursor: String? = null,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
    val errorRef: String? = null,
    val pendingUserIds: Set<String> = emptySet(),
    val lastDirSyncSec: Long = 0L,
    val lastSuggestSyncSec: Long = 0L
)

data class AvatarPreset(
    val id: String,
    val label: String,
    val drawableRes: Int? = null,
    val bgHex: Long = 0xFFDC142B,
    val initials: String = "TF"
)

object AvatarCatalog {
    val presets: List<AvatarPreset> = listOf(
        AvatarPreset("crimson", "Crimson", drawableRes = R.drawable.img_avatar_crimson, bgHex = 0xFFDC142B),
        AvatarPreset("silver", "Silver", drawableRes = R.drawable.img_avatar_silver, bgHex = 0xFF1A1D24),
        AvatarPreset("shades", "Shades", drawableRes = R.drawable.img_avatar_shades, bgHex = 0xFFDC142B),
        AvatarPreset("studio", "Studio", drawableRes = R.drawable.img_avatar_studio, bgHex = 0xFFE88EB8),
        AvatarPreset("azure", "Azure", drawableRes = null, bgHex = 0xFF1E88E5, initials = "AZ"),
        AvatarPreset("emerald", "Emerald", drawableRes = null, bgHex = 0xFF16A34A, initials = "EM"),
        AvatarPreset("violet", "Violet", drawableRes = null, bgHex = 0xFF7C3AED, initials = "VL"),
        AvatarPreset("amber", "Amber", drawableRes = null, bgHex = 0xFFD97706, initials = "AM")
    )
}

enum class UsernameStatus { IDLE, CHECKING, AVAILABLE, TAKEN, INVALID }

data class TelefamUiState(
    val screen: TelefamScreen = TelefamScreen.PHONE_AUTH,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isOnline: Boolean = true,
    val isLoading: Boolean = false,
    val errorBanner: String? = null,
    val errorRef: String? = null,
    val successToast: String? = null,

    // Phone Auth
    val selectedCountry: CountryItem = CountryCatalog.defaultKenya,
    val phoneInput: String = "",
    val showCountryPicker: Boolean = false,
    val countryQuery: String = "",

    // OTP
    val otpChallenge: OtpChallengeState? = null,
    val otpCode: String = "",
    val resendSecondsLeft: Long = 0L,
    val remainingResends: Int = TelefamCore.MAX_RESENDS_PER_HOUR,
    val otpShakeTrigger: Int = 0,

    // Profile Setup
    val profile: UserProfile = UserProfile(),
    val usernameStatus: UsernameStatus = UsernameStatus.IDLE,
    val dobYear: Int? = null,
    val dobMonth: Int? = null,
    val dobDay: Int? = null,
    val dobError: String? = null,
    val formErrors: Map<String, String> = emptyMap(),
    val showAllAvatarsSheet: Boolean = false,

    // Home shell navigation
    val activeHomeTab: HomeTab = HomeTab.HOME,
    val activeTopRoute: HomeTopRoute? = null,

    // Owner Profile state
    val profileContentTab: ProfileContentTab = ProfileContentTab.POSTS,
    val showSettingsScreen: Boolean = false,
    val showBackgroundSheet: Boolean = false,
    val isRefreshingProfile: Boolean = false,
    val isUploadingBackground: Boolean = false,
    val isEditingExistingProfile: Boolean = false,
    val profileActionError: String? = null,
    val profileActionRef: String? = null,

    // Contacts directory
    val contacts: ContactsUiState = ContactsUiState(),

    // Other User Profile & Multi-Step Report
    val otherProfile: OtherProfileUiState = OtherProfileUiState(),
    val reportDraft: ReportDraftState? = null,

    // Chats settings, requests & adaptive wallpaper theme
    val chatPrefs: ChatPreferences = ChatPreferences(),
    val activeChatSubScreen: ChatSubScreen = ChatSubScreen.NONE,
    val chatPrefsError: String? = null,
    val isRefreshingChatRequests: Boolean = false,
    val chatRequestsError: String? = null,

    // Background token refresh telemetry
    val lastTokenRefreshLabel: String = "Active",
    val isLiveApiConnected: Boolean = false
)

class TelefamViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = TelefamRepository(application)
    private val networkMonitor = NetworkMonitor(application)
    private val _state = MutableStateFlow(
        TelefamUiState(
            selectedCountry = TelefamCore.detectSuggestedCountry(application),
            isLiveApiConnected = repository.isLiveApiConnected
        )
    )
    val state: StateFlow<TelefamUiState> = _state.asStateFlow()

    private var screenOpenedAtMs: Long = System.currentTimeMillis()
    private var countdownJob: Job? = null
    private var usernameJob: Job? = null
    private var refreshJob: Job? = null
    private var contactsSearchJob: Job? = null
    private var reportSearchJob: Job? = null

    init {
        observeConnectivity()
        observeTheme()
        restoreExistingSession()
        startBackgroundTokenRefreshLoop()
    }

    private fun observeConnectivity() {
        viewModelScope.launch {
            networkMonitor.isOnline.collect { online ->
                _state.update { it.copy(isOnline = online) }
            }
        }
    }

    private fun observeTheme() {
        viewModelScope.launch {
            repository.sessionStore.themeMode.collect { mode ->
                _state.update { it.copy(themeMode = mode) }
            }
        }
    }

    private fun restoreExistingSession() {
        viewModelScope.launch {
            val session = repository.sessionStore.readSession() ?: return@launch
            val (completed, cachedProfile) = repository.loadSavedProfile()
            val cachedChatPrefs = repository.loadCachedChatPreferences()
            // Hydrate immediately from encrypted cache so offline signed-in users open straight into Home
            _state.update {
                it.copy(
                    screen = if (completed) TelefamScreen.HOME else TelefamScreen.PROFILE_SETUP,
                    profile = cachedProfile ?: it.profile,
                    chatPrefs = cachedChatPrefs,
                    activeHomeTab = HomeTab.HOME,
                    activeTopRoute = null,
                    lastTokenRefreshLabel = if (networkMonitor.isOnline.value) "Encrypted • Active" else "Cached offline"
                )
            }
            // Refresh access token in background once hydrated
            if (networkMonitor.isOnline.value) {
                runTokenRefresh(force = false)
            }
        }
    }

    fun onAppForegrounded() {
        viewModelScope.launch {
            if (repository.sessionStore.readSession() != null) {
                runTokenRefresh(force = false)
            }
        }
    }

    private suspend fun runTokenRefresh(force: Boolean) {
        when (repository.refreshAccessTokenIfNeeded(force = force, isOnline = networkMonitor.isOnline.value)) {
            RefreshResult.VALID -> _state.update { it.copy(lastTokenRefreshLabel = "Encrypted • Active") }
            RefreshResult.ROTATED -> _state.update { it.copy(lastTokenRefreshLabel = "Rotated in background") }
            RefreshResult.DEFERRED_OFFLINE -> _state.update { it.copy(lastTokenRefreshLabel = "Cached offline") }
            RefreshResult.REVOKED -> signOut()
        }
    }

    private fun startBackgroundTokenRefreshLoop() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            while (true) {
                delay(120_000L) // Check every 2 minutes in background
                if (repository.sessionStore.readSession() != null) {
                    runTokenRefresh(force = false)
                }
            }
        }
    }

    fun selectHomeTab(tab: HomeTab) {
        _state.update {
            it.copy(
                activeHomeTab = tab,
                activeTopRoute = null,
                showSettingsScreen = false,
                activeChatSubScreen = ChatSubScreen.NONE,
                chatPrefsError = null,
                chatRequestsError = null,
                otherProfile = OtherProfileUiState(),
                reportDraft = null
            )
        }
        if (tab == HomeTab.PROFILE) {
            refreshOwnerProfile(asPullRefresh = false)
        } else if (tab == HomeTab.CHATS) {
            refreshChatPreferences()
        }
    }

    fun openChatSubScreen(sub: ChatSubScreen) {
        _state.update {
            it.copy(
                activeChatSubScreen = sub,
                chatPrefsError = null,
                chatRequestsError = null
            )
        }
        when (sub) {
            ChatSubScreen.PRIVACY, ChatSubScreen.THEME -> refreshChatPreferences()
            ChatSubScreen.REQUESTS -> refreshMessageRequests()
            ChatSubScreen.NONE -> Unit
        }
    }

    fun closeChatSubScreen() {
        _state.update {
            it.copy(
                activeChatSubScreen = ChatSubScreen.NONE,
                chatPrefsError = null,
                chatRequestsError = null
            )
        }
    }

    private fun refreshChatPreferences() {
        viewModelScope.launch {
            when (val res = repository.fetchChatPreferences(_state.value.isOnline)) {
                is RepoResult.Success -> _state.update { it.copy(chatPrefs = res.data) }
                is RepoResult.Failure -> Unit
            }
        }
    }

    fun updateChatPreferences(next: ChatPreferences) {
        val prev = _state.value.chatPrefs
        _state.update { it.copy(chatPrefs = next, chatPrefsError = null) }
        viewModelScope.launch {
            when (val res = repository.updateChatPreferences(next, _state.value.isOnline)) {
                is RepoResult.Success -> _state.update { it.copy(chatPrefs = res.data, chatPrefsError = null) }
                is RepoResult.Failure -> _state.update { it.copy(chatPrefs = prev, chatPrefsError = res.maskedMessage) }
            }
        }
    }

    fun selectChatTheme(themeId: ChatThemeId) {
        updateChatPreferences(_state.value.chatPrefs.copy(chatThemeId = themeId.wire))
    }

    fun refreshMessageRequests() {
        if (_state.value.isRefreshingChatRequests) return
        _state.update { it.copy(isRefreshingChatRequests = true, chatRequestsError = null) }
        viewModelScope.launch {
            when (val res = repository.fetchMessageRequests(_state.value.isOnline)) {
                is RepoResult.Success -> _state.update { it.copy(isRefreshingChatRequests = false, chatRequestsError = null) }
                is RepoResult.Failure -> _state.update {
                    it.copy(isRefreshingChatRequests = false, chatRequestsError = res.maskedMessage)
                }
            }
        }
    }

    fun selectProfileContentTab(tab: ProfileContentTab) {
        _state.update { it.copy(profileContentTab = tab) }
    }

    fun toggleSettingsScreen(open: Boolean) {
        _state.update { it.copy(showSettingsScreen = open) }
    }

    fun toggleBackgroundSheet(open: Boolean) {
        _state.update { it.copy(showBackgroundSheet = open) }
    }

    fun clearProfileActionError() {
        _state.update { it.copy(profileActionError = null, profileActionRef = null) }
    }

    fun refreshOwnerProfile(asPullRefresh: Boolean = true) {
        if (_state.value.isRefreshingProfile) return
        _state.update {
            it.copy(
                isRefreshingProfile = asPullRefresh,
                profileActionError = if (asPullRefresh) null else it.profileActionError,
                profileActionRef = if (asPullRefresh) null else it.profileActionRef
            )
        }
        viewModelScope.launch {
            when (val res = repository.fetchOwnerProfile(_state.value.isOnline)) {
                is RepoResult.Success -> _state.update {
                    it.copy(
                        profile = res.data,
                        isRefreshingProfile = false
                    )
                }
                is RepoResult.Failure -> _state.update {
                    it.copy(
                        isRefreshingProfile = false,
                        profileActionError = res.maskedMessage,
                        profileActionRef = res.referenceCode
                    )
                }
            }
        }
    }

    fun addBackgroundPhoto(localPath: String, bytes: ByteArray, sha256: String) {
        val current = _state.value.profile.backgroundPhotos
        if (current.size >= TelefamCore.MAX_BACKGROUND_PHOTOS || _state.value.isUploadingBackground) return
        _state.update { it.copy(isUploadingBackground = true, profileActionError = null, profileActionRef = null) }
        viewModelScope.launch {
            when (val res = repository.uploadBackgroundPhoto(localPath, bytes, sha256, current.size, _state.value.isOnline)) {
                is RepoResult.Success -> {
                    val updatedList = (_state.value.profile.backgroundPhotos + res.data).take(TelefamCore.MAX_BACKGROUND_PHOTOS)
                    val updatedProfile = _state.value.profile.copy(backgroundPhotos = updatedList)
                    repository.persistProfileSnapshot(updatedProfile)
                    _state.update {
                        it.copy(
                            profile = updatedProfile,
                            isUploadingBackground = false,
                            successToast = "Background added"
                        )
                    }
                }
                is RepoResult.Failure -> _state.update {
                    it.copy(
                        isUploadingBackground = false,
                        profileActionError = res.maskedMessage,
                        profileActionRef = res.referenceCode
                    )
                }
            }
        }
    }

    fun deleteBackgroundPhoto(item: ProfileBannerItem) {
        viewModelScope.launch {
            when (val res = repository.deleteBackgroundPhoto(item, _state.value.isOnline)) {
                is RepoResult.Success -> {
                    val updatedList = _state.value.profile.backgroundPhotos
                        .filterNot { it.id == item.id }
                        .mapIndexed { idx, b -> b.copy(slotIndex = idx) }
                    val updatedProfile = _state.value.profile.copy(backgroundPhotos = updatedList)
                    repository.persistProfileSnapshot(updatedProfile)
                    _state.update { it.copy(profile = updatedProfile) }
                }
                is RepoResult.Failure -> _state.update {
                    it.copy(profileActionError = res.maskedMessage, profileActionRef = res.referenceCode)
                }
            }
        }
    }

    fun handleIncomingDeepLink(url: String?) {
        val targetUsername = TelefamCore.parseProfileDeepLink(url) ?: return
        viewModelScope.launch {
            if (repository.sessionStore.readSession() == null) return@launch
            val (_, cached) = repository.loadSavedProfile()
            val mine = cached?.username?.lowercase()
            if (mine == targetUsername.lowercase()) {
                _state.update {
                    it.copy(
                        screen = TelefamScreen.HOME,
                        activeHomeTab = HomeTab.PROFILE,
                        activeTopRoute = null,
                        showSettingsScreen = false,
                        otherProfile = OtherProfileUiState(),
                        reportDraft = null
                    )
                }
                refreshOwnerProfile(asPullRefresh = false)
            } else {
                openUserProfileByUsername(targetUsername, fallbackContact = null)
            }
        }
    }

    fun openUserProfileFromContacts(user: ContactUser) {
        val mine = _state.value.profile.username.lowercase()
        if (mine.isNotBlank() && mine == user.username.lowercase()) {
            selectHomeTab(HomeTab.PROFILE)
            return
        }
        openUserProfileByUsername(user.username, fallbackContact = user)
    }

    private fun openUserProfileByUsername(rawUsername: String, fallbackContact: ContactUser?) {
        val clean = rawUsername.trim().lowercase()
        if (!TelefamCore.isValidUsername(clean)) return
        val initial = PublicUserProfile(
            id = fallbackContact?.id.orEmpty(),
            fullName = fallbackContact?.fullName.orEmpty(),
            username = clean,
            location = fallbackContact?.location.orEmpty(),
            avatarPresetId = fallbackContact?.avatarPresetId,
            avatarAssetId = fallbackContact?.avatarAssetId,
            subscribersCount = 0,
            relationship = fallbackContact?.relationship ?: RelationshipState.NONE
        )
        _state.update {
            it.copy(
                screen = TelefamScreen.HOME,
                otherProfile = OtherProfileUiState(
                    isOpen = true,
                    profile = initial,
                    activeTab = OtherProfileTab.POSTS,
                    isLoading = true
                ),
                reportDraft = null
            )
        }
        viewModelScope.launch {
            when (val res = repository.fetchPublicProfile(clean, fallbackContact, _state.value.isOnline)) {
                is RepoResult.Success -> _state.update { s ->
                    s.copy(
                        otherProfile = s.otherProfile.copy(
                            profile = res.data,
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = null,
                            errorRef = null
                        )
                    )
                }
                is RepoResult.Failure -> _state.update { s ->
                    s.copy(
                        otherProfile = s.otherProfile.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = res.maskedMessage,
                            errorRef = res.referenceCode
                        )
                    )
                }
            }
        }
    }

    fun closeOtherProfile() {
        reportSearchJob?.cancel()
        _state.update { it.copy(otherProfile = OtherProfileUiState(), reportDraft = null) }
    }

    fun selectOtherProfileTab(tab: OtherProfileTab) {
        _state.update { it.copy(otherProfile = it.otherProfile.copy(activeTab = tab)) }
    }

    fun clearOtherProfileError() {
        _state.update { it.copy(otherProfile = it.otherProfile.copy(errorMessage = null, errorRef = null)) }
    }

    fun refreshOtherProfile() {
        val op = _state.value.otherProfile
        if (!op.isOpen || op.isRefreshing) return
        _state.update { it.copy(otherProfile = it.otherProfile.copy(isRefreshing = true, errorMessage = null, errorRef = null)) }
        viewModelScope.launch {
            val fallback = _state.value.contacts.items.find { it.username.equals(op.profile.username, ignoreCase = true) }
            when (val res = repository.fetchPublicProfile(op.profile.username, fallback, _state.value.isOnline)) {
                is RepoResult.Success -> _state.update { s ->
                    s.copy(
                        otherProfile = s.otherProfile.copy(profile = res.data, isRefreshing = false)
                    )
                }
                is RepoResult.Failure -> _state.update { s ->
                    s.copy(
                        otherProfile = s.otherProfile.copy(
                            isRefreshing = false,
                            errorMessage = res.maskedMessage,
                            errorRef = res.referenceCode
                        )
                    )
                }
            }
        }
    }

    fun toggleOtherProfileFollow() {
        val op = _state.value.otherProfile
        val p = op.profile
        if (!op.isOpen || op.isMutatingFollow || p.isBlockedByMe || p.isBlockingMe || p.id.isBlank()) return
        val shouldFollow = p.relationship == RelationshipState.NONE || p.relationship == RelationshipState.FOLLOW_BACK
        val prevRel = p.relationship
        val optimisticRel = if (shouldFollow) prevRel.nextAfterFollow() else prevRel.nextAfterUnfollow()
        val delta = if (shouldFollow) 1 else -1

        _state.update { s ->
            s.copy(
                otherProfile = s.otherProfile.copy(
                    profile = p.copy(
                        relationship = optimisticRel,
                        followersCount = (p.followersCount + delta).coerceAtLeast(0)
                    ),
                    isMutatingFollow = true,
                    errorMessage = null,
                    errorRef = null
                ),
                contacts = s.contacts.copy(
                    items = s.contacts.items.map { if (it.id == p.id) it.copy(relationship = optimisticRel) else it }
                ),
                profile = s.profile.copy(
                    followingCount = (s.profile.followingCount + delta).coerceAtLeast(0)
                )
            )
        }
        viewModelScope.launch {
            when (val res = repository.setFollowState(p.id, shouldFollow, _state.value.isOnline)) {
                is RepoResult.Success -> {
                    val authoritative = res.data ?: optimisticRel
                    val updatedProfile = _state.value.otherProfile.profile.copy(relationship = authoritative)
                    _state.update { s ->
                        s.copy(
                            otherProfile = s.otherProfile.copy(profile = updatedProfile, isMutatingFollow = false),
                            contacts = s.contacts.copy(
                                items = s.contacts.items.map { if (it.id == p.id) it.copy(relationship = authoritative) else it }
                            )
                        )
                    }
                    repository.cachePublicProfile(updatedProfile)
                    repository.saveContactsCacheItems(_state.value.contacts.items, updateDirectoryTs = false, updateSuggestTs = false)
                    repository.persistProfileSnapshot(_state.value.profile)
                }
                is RepoResult.Failure -> _state.update { s ->
                    s.copy(
                        otherProfile = s.otherProfile.copy(
                            profile = p.copy(relationship = prevRel),
                            isMutatingFollow = false,
                            errorMessage = res.maskedMessage,
                            errorRef = res.referenceCode
                        ),
                        contacts = s.contacts.copy(
                            items = s.contacts.items.map { if (it.id == p.id) it.copy(relationship = prevRel) else it }
                        ),
                        profile = s.profile.copy(
                            followingCount = (s.profile.followingCount - delta).coerceAtLeast(0)
                        )
                    )
                }
            }
        }
    }

    fun blockOtherProfile() {
        val op = _state.value.otherProfile
        if (!op.isOpen || op.isMutatingBlock) return
        val wasFollowing = op.profile.relationship == RelationshipState.FOLLOWING || op.profile.relationship == RelationshipState.FRIENDS
        _state.update { it.copy(otherProfile = it.otherProfile.copy(isMutatingBlock = true, errorMessage = null, errorRef = null)) }
        viewModelScope.launch {
            when (val res = repository.blockUser(op.profile, _state.value.isOnline)) {
                is RepoResult.Success -> _state.update { s ->
                    val nextOwnerFollowing = if (wasFollowing) (s.profile.followingCount - 1).coerceAtLeast(0) else s.profile.followingCount
                    s.copy(
                        otherProfile = s.otherProfile.copy(profile = res.data, isMutatingBlock = false),
                        contacts = s.contacts.copy(
                            items = s.contacts.items.map {
                                if (it.id == res.data.id) it.copy(relationship = RelationshipState.NONE) else it
                            }
                        ),
                        profile = s.profile.copy(followingCount = nextOwnerFollowing)
                    )
                }
                is RepoResult.Failure -> _state.update { s ->
                    s.copy(
                        otherProfile = s.otherProfile.copy(
                            isMutatingBlock = false,
                            errorMessage = res.maskedMessage,
                            errorRef = res.referenceCode
                        )
                    )
                }
            }
        }
    }

    fun unblockOtherProfile() {
        val op = _state.value.otherProfile
        if (!op.isOpen || op.isMutatingBlock) return
        _state.update { it.copy(otherProfile = it.otherProfile.copy(isMutatingBlock = true, errorMessage = null, errorRef = null)) }
        viewModelScope.launch {
            when (val res = repository.unblockUser(op.profile, _state.value.isOnline)) {
                is RepoResult.Success -> _state.update { s ->
                    s.copy(otherProfile = s.otherProfile.copy(profile = res.data, isMutatingBlock = false))
                }
                is RepoResult.Failure -> _state.update { s ->
                    s.copy(
                        otherProfile = s.otherProfile.copy(
                            isMutatingBlock = false,
                            errorMessage = res.maskedMessage,
                            errorRef = res.referenceCode
                        )
                    )
                }
            }
        }
    }

    // Multi-step Report sheet handlers (Reason -> Impersonation Search -> Note -> Submit)
    fun openReportSheet() {
        val p = _state.value.otherProfile.profile
        if (!_state.value.otherProfile.isOpen || p.username.isBlank()) return
        _state.update {
            it.copy(reportDraft = ReportDraftState(targetUserId = p.id, targetUsername = p.username))
        }
    }

    fun dismissReportSheet() {
        reportSearchJob?.cancel()
        _state.update { it.copy(reportDraft = null) }
    }

    fun selectReportReason(reason: ReportReason) {
        _state.update { s ->
            val d = s.reportDraft ?: return@update s
            s.copy(
                reportDraft = d.copy(
                    selectedReason = reason,
                    selectedImpersonatedUsername = if (reason == ReportReason.IMPERSONATION) d.selectedImpersonatedUsername else null,
                    errorMessage = null,
                    errorRef = null
                )
            )
        }
    }

    fun updateReportSearchQuery(query: String) {
        val clean = query.take(40)
        _state.update { s ->
            val d = s.reportDraft ?: return@update s
            s.copy(reportDraft = d.copy(searchQuery = clean, isSearchingUsers = true, errorMessage = null))
        }
        reportSearchJob?.cancel()
        reportSearchJob = viewModelScope.launch {
            delay(250L)
            val d = _state.value.reportDraft ?: return@launch
            val results = repository.searchProfileSuggestions(
                query = clean,
                excludeUserId = d.targetUserId,
                localContacts = _state.value.contacts.items,
                isOnline = _state.value.isOnline
            )
            _state.update { s ->
                val cur = s.reportDraft ?: return@update s
                s.copy(reportDraft = cur.copy(suggestions = results, isSearchingUsers = false))
            }
        }
    }

    fun selectReportImpersonatedUsername(username: String) {
        val clean = username.trim().removePrefix("@").lowercase()
        _state.update { s ->
            val d = s.reportDraft ?: return@update s
            s.copy(reportDraft = d.copy(selectedImpersonatedUsername = clean, errorMessage = null))
        }
    }

    fun updateReportNote(note: String) {
        _state.update { s ->
            val d = s.reportDraft ?: return@update s
            s.copy(reportDraft = d.copy(note = note.take(TelefamCore.REPORT_NOTE_MAX_LEN)))
        }
    }

    fun nextReportStep() {
        val d = _state.value.reportDraft ?: return
        val next = when (d.step) {
            ReportStep.REASON -> {
                if (d.selectedReason == null) return
                if (d.selectedReason == ReportReason.IMPERSONATION) ReportStep.IMPERSONATION else ReportStep.NOTE
            }
            ReportStep.IMPERSONATION -> {
                if (d.selectedImpersonatedUsername.isNullOrBlank()) return
                ReportStep.NOTE
            }
            ReportStep.NOTE -> ReportStep.REVIEW
            ReportStep.REVIEW, ReportStep.DONE -> return
        }
        _state.update { s ->
            s.reportDraft?.let { s.copy(reportDraft = it.copy(step = next, errorMessage = null)) } ?: s
        }
        if (next == ReportStep.IMPERSONATION && d.suggestions.isEmpty()) {
            updateReportSearchQuery(d.searchQuery)
        }
    }

    fun prevReportStep() {
        val d = _state.value.reportDraft ?: return
        val prev = when (d.step) {
            ReportStep.IMPERSONATION -> ReportStep.REASON
            ReportStep.NOTE -> if (d.selectedReason == ReportReason.IMPERSONATION) ReportStep.IMPERSONATION else ReportStep.REASON
            ReportStep.REVIEW -> ReportStep.NOTE
            ReportStep.REASON, ReportStep.DONE -> return
        }
        _state.update { s ->
            s.reportDraft?.let { s.copy(reportDraft = it.copy(step = prev, errorMessage = null)) } ?: s
        }
    }

    fun submitReport() {
        val d = _state.value.reportDraft ?: return
        val reason = d.selectedReason ?: return
        if (d.isSubmitting) return
        _state.update { s ->
            s.reportDraft?.let { s.copy(reportDraft = it.copy(isSubmitting = true, errorMessage = null, errorRef = null)) } ?: s
        }
        viewModelScope.launch {
            when (val res = repository.submitReport(
                targetUserId = d.targetUserId,
                reason = reason,
                impersonatedUsername = d.selectedImpersonatedUsername,
                note = d.note,
                isOnline = _state.value.isOnline
            )) {
                is RepoResult.Success -> _state.update { s ->
                    s.reportDraft?.let {
                        s.copy(
                            reportDraft = it.copy(
                                isSubmitting = false,
                                step = ReportStep.DONE,
                                confirmationRef = res.data
                            )
                        )
                    } ?: s
                }
                is RepoResult.Failure -> _state.update { s ->
                    s.reportDraft?.let {
                        s.copy(
                            reportDraft = it.copy(
                                isSubmitting = false,
                                errorMessage = res.maskedMessage,
                                errorRef = res.referenceCode
                            )
                        )
                    } ?: s
                }
            }
        }
    }

    fun openTopRoute(route: HomeTopRoute) {
        _state.update { it.copy(activeTopRoute = route, otherProfile = OtherProfileUiState(), reportDraft = null) }
        if (route == HomeTopRoute.CONTACTS) {
            hydrateAndRefreshContacts(forceRefresh = false)
        }
    }

    fun closeTopRoute() {
        _state.update { it.copy(activeTopRoute = null, otherProfile = OtherProfileUiState(), reportDraft = null) }
    }

    // Contacts handlers
    private fun hydrateAndRefreshContacts(forceRefresh: Boolean) {
        viewModelScope.launch {
            val cached = repository.loadCachedContacts()
            _state.update { s ->
                s.copy(
                    contacts = s.contacts.copy(
                        items = if (s.contacts.items.isEmpty()) cached.items else s.contacts.items,
                        lastDirSyncSec = cached.lastDirSyncSec,
                        lastSuggestSyncSec = cached.lastSuggestSyncSec
                    )
                )
            }
            if (forceRefresh || cached.items.isEmpty() || cached.suggestionRefreshDue || cached.directoryRefreshDue) {
                loadContactsPage(reset = true, forceRefresh = forceRefresh)
            }
        }
    }

    fun selectContactsTab(tab: ContactsTab) {
        _state.update { it.copy(contacts = it.contacts.copy(tab = tab, errorMessage = null, errorRef = null)) }
        if (tab != ContactsTab.GROUPS && tab != ContactsTab.CHANNELS) {
            loadContactsPage(reset = true, forceRefresh = false)
        }
    }

    fun updateContactsQuery(q: String) {
        val clean = q.take(64)
        _state.update { it.copy(contacts = it.contacts.copy(query = clean)) }
        contactsSearchJob?.cancel()
        contactsSearchJob = viewModelScope.launch {
            delay(320L)
            if (_state.value.contacts.tab != ContactsTab.GROUPS && _state.value.contacts.tab != ContactsTab.CHANNELS) {
                loadContactsPage(reset = true, forceRefresh = true)
            }
        }
    }

    fun selectContactsSort(sort: ContactsSort) {
        _state.update { it.copy(contacts = it.contacts.copy(sort = sort)) }
        loadContactsPage(reset = true, forceRefresh = true)
    }

    fun selectContactsRelationshipFilter(filter: RelationshipState?) {
        _state.update { it.copy(contacts = it.contacts.copy(relationshipFilter = filter)) }
    }

    fun toggleContactsFilterSheet(show: Boolean) {
        _state.update { it.copy(contacts = it.contacts.copy(showFilterSheet = show)) }
    }

    fun refreshContacts() {
        loadContactsPage(reset = true, forceRefresh = true, asPullRefresh = true)
    }

    fun loadMoreContacts() {
        val c = _state.value.contacts
        if (c.isLoadingMore || c.nextCursor == null) return
        loadContactsPage(reset = false, forceRefresh = false)
    }

    fun clearContactsError() {
        _state.update { it.copy(contacts = it.contacts.copy(errorMessage = null, errorRef = null)) }
    }

    private fun loadContactsPage(reset: Boolean, forceRefresh: Boolean, asPullRefresh: Boolean = false) {
        val c = _state.value.contacts
        if (c.tab == ContactsTab.GROUPS || c.tab == ContactsTab.CHANNELS) return
        val cursor = if (reset) null else c.nextCursor

        _state.update {
            it.copy(
                contacts = it.contacts.copy(
                    isLoading = reset && !asPullRefresh && it.contacts.items.isEmpty(),
                    isRefreshing = asPullRefresh,
                    isLoadingMore = !reset,
                    errorMessage = if (reset) null else it.contacts.errorMessage,
                    errorRef = if (reset) null else it.contacts.errorRef
                )
            )
        }
        viewModelScope.launch {
            when (
                val res = repository.fetchContacts(
                    tab = c.tab.wire,
                    query = c.query,
                    sort = c.sort.wire,
                    cursor = cursor,
                    isOnline = _state.value.isOnline,
                    forceRefresh = forceRefresh
                )
            ) {
                is RepoResult.Success -> _state.update { s ->
                    val merged = if (reset) {
                        res.data.items
                    } else {
                        (s.contacts.items + res.data.items).distinctBy { it.id }
                    }
                    s.copy(
                        contacts = s.contacts.copy(
                            items = merged,
                            nextCursor = res.data.nextCursor,
                            isLoading = false,
                            isRefreshing = false,
                            isLoadingMore = false,
                            lastDirSyncSec = res.data.lastDirSyncSec,
                            lastSuggestSyncSec = res.data.lastSuggestSyncSec
                        )
                    )
                }
                is RepoResult.Failure -> _state.update { s ->
                    s.copy(
                        contacts = s.contacts.copy(
                            isLoading = false,
                            isRefreshing = false,
                            isLoadingMore = false,
                            errorMessage = res.maskedMessage,
                            errorRef = res.referenceCode
                        )
                    )
                }
            }
        }
    }

    fun toggleContactFollow(user: ContactUser) {
        val current = _state.value
        if (user.id in current.contacts.pendingUserIds) return
        val shouldFollow = user.relationship == RelationshipState.NONE || user.relationship == RelationshipState.FOLLOW_BACK
        val previous = user.relationship
        val optimistic = if (shouldFollow) previous.nextAfterFollow() else previous.nextAfterUnfollow()

        // Instant optimistic UI update
        _state.update { s ->
            s.copy(
                contacts = s.contacts.copy(
                    items = s.contacts.items.map { if (it.id == user.id) it.copy(relationship = optimistic) else it },
                    pendingUserIds = s.contacts.pendingUserIds + user.id,
                    errorMessage = null,
                    errorRef = null
                )
            )
        }
        viewModelScope.launch {
            when (val res = repository.setFollowState(user.id, shouldFollow, _state.value.isOnline)) {
                is RepoResult.Success -> {
                    val authoritative = res.data ?: optimistic
                    _state.update { s ->
                        val updated = s.contacts.items.map {
                            if (it.id == user.id) it.copy(relationship = authoritative) else it
                        }
                        s.copy(
                            contacts = s.contacts.copy(
                                items = updated,
                                pendingUserIds = s.contacts.pendingUserIds - user.id
                            )
                        )
                    }
                    repository.saveContactsCacheItems(_state.value.contacts.items, updateDirectoryTs = false, updateSuggestTs = false)
                }
                is RepoResult.Failure -> {
                    // Rollback cleanly on failure or rate limit
                    _state.update { s ->
                        s.copy(
                            contacts = s.contacts.copy(
                                items = s.contacts.items.map {
                                    if (it.id == user.id) it.copy(relationship = previous) else it
                                },
                                pendingUserIds = s.contacts.pendingUserIds - user.id,
                                errorMessage = res.maskedMessage,
                                errorRef = res.referenceCode
                            )
                        )
                    }
                }
            }
        }
    }

    fun retryConnection() {
        val online = networkMonitor.refreshNow()
        if (online) {
            onAppForegrounded()
            if (_state.value.activeTopRoute == HomeTopRoute.CONTACTS) {
                loadContactsPage(reset = true, forceRefresh = true)
            }
        }
    }

    fun cycleThemeMode() {
        val next = when (_state.value.themeMode) {
            ThemeMode.SYSTEM -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.SYSTEM
        }
        viewModelScope.launch { repository.sessionStore.setThemeMode(next) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.sessionStore.setThemeMode(mode) }
    }

    fun clearBanner() {
        _state.update { it.copy(errorBanner = null, errorRef = null, successToast = null) }
    }

    fun openCountryPicker(open: Boolean) {
        _state.update { it.copy(showCountryPicker = open, countryQuery = if (open) it.countryQuery else "") }
    }

    fun updateCountryQuery(q: String) {
        _state.update { it.copy(countryQuery = q) }
    }

    fun selectCountry(country: CountryItem) {
        _state.update { it.copy(selectedCountry = country, showCountryPicker = false, countryQuery = "") }
    }

    fun updatePhoneInput(raw: String) {
        val digitsOnly = raw.filter { it.isDigit() || it == ' ' || it == '-' }.take(18)
        _state.update { it.copy(phoneInput = digitsOnly, errorBanner = null, errorRef = null) }
    }

    fun sendOtp() {
        val current = _state.value
        if (current.isLoading) return
        if (!current.isOnline) {
            _state.update { it.copy(errorBanner = "No internet connection.") }
            return
        }
        val check = TelefamCore.normalizePhone(current.selectedCountry.dialCode, current.phoneInput)
        if (!check.valid) {
            _state.update { it.copy(errorBanner = "Enter a valid phone number.") }
            return
        }
        val display = TelefamCore.formatDisplayPhone(current.selectedCountry.dialCode, current.phoneInput)
        val elapsed = (System.currentTimeMillis() - screenOpenedAtMs).coerceAtLeast(350L)

        _state.update { it.copy(isLoading = true, errorBanner = null, errorRef = null) }
        viewModelScope.launch {
            when (val res = repository.sendOtp(check.e164, display, elapsed)) {
                is RepoResult.Success -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            screen = TelefamScreen.OTP_VERIFY,
                            otpChallenge = res.data,
                            otpCode = "",
                            resendSecondsLeft = res.data.cooldownSeconds,
                            remainingResends = res.data.remainingResends
                        )
                    }
                    startCountdown(res.data.cooldownSeconds)
                }
                is RepoResult.Failure -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            errorBanner = res.maskedMessage,
                            errorRef = res.referenceCode,
                            resendSecondsLeft = res.retryAfterSeconds ?: it.resendSecondsLeft
                        )
                    }
                    res.retryAfterSeconds?.let(::startCountdown)
                }
            }
        }
    }

    fun resendOtp() {
        val current = _state.value
        val challenge = current.otpChallenge ?: return
        if (current.isLoading || current.resendSecondsLeft > 0) return
        _state.update { it.copy(isLoading = true, errorBanner = null, errorRef = null) }
        viewModelScope.launch {
            val elapsed = 1200L
            when (val res = repository.sendOtp(challenge.phoneE164, challenge.displayPhone, elapsed)) {
                is RepoResult.Success -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            otpChallenge = res.data,
                            resendSecondsLeft = res.data.cooldownSeconds,
                            remainingResends = res.data.remainingResends,
                            successToast = "Code resent"
                        )
                    }
                    startCountdown(res.data.cooldownSeconds)
                }
                is RepoResult.Failure -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            errorBanner = res.maskedMessage,
                            errorRef = res.referenceCode,
                            remainingResends = 0,
                            resendSecondsLeft = res.retryAfterSeconds ?: 0L
                        )
                    }
                    res.retryAfterSeconds?.let(::startCountdown)
                }
            }
        }
    }

    private fun startCountdown(seconds: Long) {
        countdownJob?.cancel()
        if (seconds <= 0) return
        countdownJob = viewModelScope.launch {
            var left = seconds
            while (left > 0) {
                _state.update { it.copy(resendSecondsLeft = left) }
                delay(1000L)
                left--
            }
            _state.update { it.copy(resendSecondsLeft = 0L) }
        }
    }

    fun updateOtpCode(raw: String) {
        val clean = raw.filter(Char::isDigit).take(6)
        _state.update { it.copy(otpCode = clean, errorBanner = null, errorRef = null) }
    }

    fun verifyOtp() {
        val current = _state.value
        val challenge = current.otpChallenge ?: return
        if (current.isLoading) return
        if (current.otpCode.length != 6) {
            _state.update { it.copy(otpShakeTrigger = it.otpShakeTrigger + 1, errorBanner = "Enter all 6 digits.") }
            return
        }
        _state.update { it.copy(isLoading = true, errorBanner = null, errorRef = null) }
        viewModelScope.launch {
            when (val res = repository.verifyOtp(challenge, current.otpCode)) {
                is RepoResult.Success -> {
                    countdownJob?.cancel()
                    val (completed, savedProfile) = repository.loadSavedProfile()
                    val nextScreen = if (res.data.profileCompleted || completed) {
                        TelefamScreen.HOME
                    } else {
                        TelefamScreen.PROFILE_SETUP
                    }
                    _state.update {
                        it.copy(
                            isLoading = false,
                            screen = nextScreen,
                            profile = savedProfile ?: it.profile
                        )
                    }
                }
                is RepoResult.Failure -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            otpShakeTrigger = it.otpShakeTrigger + 1,
                            errorBanner = res.maskedMessage,
                            errorRef = res.referenceCode
                        )
                    }
                }
            }
        }
    }

    fun backToPhoneAuth() {
        countdownJob?.cancel()
        screenOpenedAtMs = System.currentTimeMillis()
        _state.update {
            it.copy(
                screen = TelefamScreen.PHONE_AUTH,
                otpCode = "",
                errorBanner = null,
                errorRef = null
            )
        }
    }

    fun signInWithGoogle(activityContext: Context) {
        val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        if (webClientId.isEmpty()) {
            _state.update {
                it.copy(
                    errorBanner = "Google Sign-In requires GOOGLE_WEB_CLIENT_ID in Secrets.",
                    errorRef = "CFG-OAUTH"
                )
            }
            return
        }
        if (_state.value.isLoading) return
        _state.update { it.copy(isLoading = true, errorBanner = null, errorRef = null) }
        viewModelScope.launch {
            runCatching {
                val cm = CredentialManager.create(activityContext)
                val option = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(webClientId)
                    .setAutoSelectEnabled(false)
                    .build()
                val req = GetCredentialRequest.Builder().addCredentialOption(option).build()
                val result = cm.getCredential(activityContext, req)
                val cred = GoogleIdTokenCredential.createFrom(result.credential.data)
                repository.verifyGoogleToken(cred.idToken, cred.id)
            }.onSuccess { repoRes ->
                when (repoRes) {
                    is RepoResult.Success -> {
                        val suggested = repoRes.data.suggestedUsername
                        val nextScreen = if (repoRes.data.profileCompleted) TelefamScreen.HOME else TelefamScreen.PROFILE_SETUP
                        _state.update {
                            val updatedProfile = if (!suggested.isNullOrBlank()) {
                                it.profile.copy(
                                    username = suggested,
                                    fullName = it.profile.fullName.ifBlank { suggested.replaceFirstChar(Char::uppercase) }
                                )
                            } else it.profile
                            it.copy(isLoading = false, screen = nextScreen, profile = updatedProfile)
                        }
                        if (!suggested.isNullOrBlank()) checkUsernameDebounced(suggested)
                    }
                    is RepoResult.Failure -> {
                        _state.update { it.copy(isLoading = false, errorBanner = repoRes.maskedMessage, errorRef = repoRes.referenceCode) }
                    }
                }
            }.onFailure {
                _state.update { it.copy(isLoading = false, errorBanner = "Google Sign-In cancelled or unavailable.") }
            }
        }
    }

    // Profile Setup handlers
    fun selectAvatarPreset(presetId: String) {
        _state.update {
            it.copy(
                profile = it.profile.copy(avatarPresetId = presetId, avatarLocalPath = null),
                showAllAvatarsSheet = false
            )
        }
    }

    fun toggleAllAvatarsSheet(show: Boolean) {
        _state.update { it.copy(showAllAvatarsSheet = show) }
    }

    fun applyCroppedAvatar(localPath: String, bytes: ByteArray) {
        val updated = _state.value.profile.copy(avatarLocalPath = localPath, avatarPresetId = null)
        _state.update { it.copy(profile = updated) }
        viewModelScope.launch {
            repository.persistProfileSnapshot(updated)
            when (val res = repository.uploadAvatarBytes(localPath, bytes)) {
                is RepoResult.Success -> {
                    val saved = _state.value.profile.copy(avatarAssetId = res.data)
                    repository.persistProfileSnapshot(saved)
                    _state.update { it.copy(profile = saved, successToast = "Photo verified & saved") }
                }
                is RepoResult.Failure -> _state.update {
                    it.copy(
                        errorBanner = res.maskedMessage,
                        errorRef = res.referenceCode,
                        profileActionError = res.maskedMessage,
                        profileActionRef = res.referenceCode
                    )
                }
            }
        }
    }

    fun updateFullName(v: String) {
        val clean = v.take(60)
        _state.update {
            it.copy(
                profile = it.profile.copy(fullName = clean),
                formErrors = it.formErrors - "fullName"
            )
        }
    }

    fun updateUsername(v: String) {
        val clean = TelefamCore.sanitizeUsername(v)
        _state.update {
            it.copy(
                profile = it.profile.copy(username = clean),
                formErrors = it.formErrors - "username"
            )
        }
        checkUsernameDebounced(clean)
    }

    private fun checkUsernameDebounced(username: String) {
        usernameJob?.cancel()
        if (username.isEmpty()) {
            _state.update { it.copy(usernameStatus = UsernameStatus.IDLE) }
            return
        }
        if (!TelefamCore.isValidUsername(username)) {
            _state.update { it.copy(usernameStatus = UsernameStatus.INVALID) }
            return
        }
        _state.update { it.copy(usernameStatus = UsernameStatus.CHECKING) }
        usernameJob = viewModelScope.launch {
            delay(280L)
            val (valid, available) = repository.checkUsernameAvailability(username)
            _state.update {
                it.copy(
                    usernameStatus = when {
                        !valid -> UsernameStatus.INVALID
                        available -> UsernameStatus.AVAILABLE
                        else -> UsernameStatus.TAKEN
                    }
                )
            }
        }
    }

    fun updateGender(gender: String) {
        _state.update { it.copy(profile = it.profile.copy(gender = gender), formErrors = it.formErrors - "gender") }
    }

    fun updateDob(year: Int, monthOneBased: Int, day: Int) {
        val iso = "%04d-%02d-%02d".format(year, monthOneBased, day)
        val ok = TelefamCore.isAgeAtLeast13(year, monthOneBased, day)
        _state.update {
            it.copy(
                dobYear = year,
                dobMonth = monthOneBased,
                dobDay = day,
                dobError = if (ok) null else "You must be at least 13 years old.",
                profile = it.profile.copy(dateOfBirth = iso),
                formErrors = if (ok) it.formErrors - "dob" else it.formErrors + ("dob" to "Must be 13+ years old.")
            )
        }
    }

    fun updateLocation(v: String) {
        _state.update { it.copy(profile = it.profile.copy(location = v.take(80))) }
    }

    fun updateBio(v: String) {
        _state.update { it.copy(profile = it.profile.copy(bio = v.take(160))) }
    }

    fun saveProfile() {
        val current = _state.value
        if (current.isLoading) return
        val errors = mutableMapOf<String, String>()
        val cleanName = TelefamCore.sanitizePlainText(current.profile.fullName, 60)
        val cleanUser = TelefamCore.sanitizeUsername(current.profile.username)

        if (cleanName.length < 2) errors["fullName"] = "Enter your full name."
        if (!TelefamCore.isValidUsername(cleanUser) || current.usernameStatus == UsernameStatus.TAKEN) {
            errors["username"] = "Choose a valid, available username."
        }
        if (current.profile.gender.isBlank()) errors["gender"] = "Select your gender."
        val dobOk = current.dobYear != null && current.dobMonth != null && current.dobDay != null &&
            TelefamCore.isAgeAtLeast13(current.dobYear, current.dobMonth, current.dobDay)
        if (!dobOk) errors["dob"] = "You must be at least 13 years old."

        if (errors.isNotEmpty()) {
            _state.update { it.copy(formErrors = errors, errorBanner = "Please complete required fields.") }
            return
        }

        _state.update { it.copy(isLoading = true, errorBanner = null, errorRef = null) }
        viewModelScope.launch {
            when (val res = repository.saveProfile(current.profile.copy(fullName = cleanName, username = cleanUser))) {
                is RepoResult.Success -> _state.update {
                    val returnToProfile = it.isEditingExistingProfile
                    it.copy(
                        isLoading = false,
                        profile = res.data,
                        screen = TelefamScreen.HOME,
                        activeHomeTab = if (returnToProfile) HomeTab.PROFILE else HomeTab.HOME,
                        activeTopRoute = null,
                        isEditingExistingProfile = false,
                        successToast = "Profile saved"
                    )
                }
                is RepoResult.Failure -> _state.update {
                    it.copy(isLoading = false, errorBanner = res.maskedMessage, errorRef = res.referenceCode)
                }
            }
        }
    }

    fun openEditProfile() {
        val dob = _state.value.profile.dateOfBirth
        val parts = dob.split('-')
        val py = parts.getOrNull(0)?.toIntOrNull()
        val pm = parts.getOrNull(1)?.toIntOrNull()
        val pd = parts.getOrNull(2)?.toIntOrNull()
        _state.update {
            it.copy(
                screen = TelefamScreen.PROFILE_SETUP,
                isEditingExistingProfile = true,
                dobYear = py ?: it.dobYear,
                dobMonth = pm ?: it.dobMonth,
                dobDay = pd ?: it.dobDay,
                errorBanner = null,
                formErrors = emptyMap()
            )
        }
    }

    fun backFromProfileSetup() {
        if (_state.value.isEditingExistingProfile) {
            _state.update {
                it.copy(
                    screen = TelefamScreen.HOME,
                    activeHomeTab = HomeTab.PROFILE,
                    isEditingExistingProfile = false,
                    errorBanner = null
                )
            }
        } else {
            backToPhoneAuth()
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.signOut()
            countdownJob?.cancel()
            screenOpenedAtMs = System.currentTimeMillis()
            _state.update {
                TelefamUiState(
                    screen = TelefamScreen.PHONE_AUTH,
                    themeMode = it.themeMode,
                    isOnline = it.isOnline,
                    selectedCountry = it.selectedCountry,
                    isLiveApiConnected = it.isLiveApiConnected
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        countdownJob?.cancel()
        usernameJob?.cancel()
        refreshJob?.cancel()
        contactsSearchJob?.cancel()
        reportSearchJob?.cancel()
        networkMonitor.dispose()
    }
}
