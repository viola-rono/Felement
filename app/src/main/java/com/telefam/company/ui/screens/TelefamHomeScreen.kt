package com.telefam.company.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.telefam.company.core.ChatPreferences
import com.telefam.company.core.ChatThemeId
import com.telefam.company.core.TelefamCore
import com.telefam.company.data.ContactUser
import com.telefam.company.data.ProfileBannerItem
import com.telefam.company.data.RelationshipState
import com.telefam.company.data.ReportReason
import com.telefam.company.ui.AvatarCatalog
import com.telefam.company.ui.ChatSubScreen
import com.telefam.company.ui.ContactsSort
import com.telefam.company.ui.ContactsTab
import com.telefam.company.ui.HomeTab
import com.telefam.company.ui.HomeTopRoute
import com.telefam.company.ui.OtherProfileTab
import com.telefam.company.ui.ProfileContentTab
import com.telefam.company.ui.TelefamUiState
import com.telefam.company.ui.components.LucideIcons
import com.telefam.company.ui.components.TelefamLogoBadge
import com.telefam.company.ui.theme.LocalTelefamColors
import com.telefam.company.ui.theme.TelefamCrimsonBright
import com.telefam.company.ui.theme.TelefamCrimsonDeep
import java.io.File

@Composable
fun TelefamHomeScreen(
    state: TelefamUiState,
    onSelectTab: (HomeTab) -> Unit,
    onOpenTopRoute: (HomeTopRoute) -> Unit,
    onCloseTopRoute: () -> Unit,
    onSignOut: () -> Unit,
    onSelectContactsTab: (ContactsTab) -> Unit = {},
    onContactsQueryChange: (String) -> Unit = {},
    onSelectContactsSort: (ContactsSort) -> Unit = {},
    onSelectContactsFilter: (RelationshipState?) -> Unit = {},
    onToggleContactsFilterSheet: (Boolean) -> Unit = {},
    onToggleContactFollow: (ContactUser) -> Unit = {},
    onRefreshContacts: () -> Unit = {},
    onLoadMoreContacts: () -> Unit = {},
    onRetryConnection: () -> Unit = {},
    onDismissContactsError: () -> Unit = {},
    onSelectProfileContentTab: (ProfileContentTab) -> Unit = {},
    onRefreshProfile: () -> Unit = {},
    onEditProfile: () -> Unit = {},
    onToggleSettings: (Boolean) -> Unit = {},
    onToggleBackgroundSheet: (Boolean) -> Unit = {},
    onApplyCroppedAvatar: (String, ByteArray) -> Unit = { _, _ -> },
    onAddBackgroundPhoto: (String, ByteArray, String) -> Unit = { _, _, _ -> },
    onDeleteBackgroundPhoto: (ProfileBannerItem) -> Unit = {},
    onDismissProfileError: () -> Unit = {},
    onOpenOtherProfile: (ContactUser) -> Unit = {},
    onCloseOtherProfile: () -> Unit = {},
    onRefreshOtherProfile: () -> Unit = {},
    onSelectOtherProfileTab: (OtherProfileTab) -> Unit = {},
    onToggleOtherProfileFollow: () -> Unit = {},
    onBlockOtherProfile: () -> Unit = {},
    onUnblockOtherProfile: () -> Unit = {},
    onDismissOtherProfileError: () -> Unit = {},
    onOpenReportSheet: () -> Unit = {},
    onDismissReportSheet: () -> Unit = {},
    onSelectReportReason: (ReportReason) -> Unit = {},
    onReportSearchQueryChange: (String) -> Unit = {},
    onSelectReportImpersonated: (String) -> Unit = {},
    onReportNoteChange: (String) -> Unit = {},
    onReportNextStep: () -> Unit = {},
    onReportPrevStep: () -> Unit = {},
    onReportSubmit: () -> Unit = {},
    onOpenChatSubScreen: (ChatSubScreen) -> Unit = {},
    onCloseChatSubScreen: () -> Unit = {},
    onUpdateChatPreferences: (ChatPreferences) -> Unit = {},
    onSelectChatTheme: (ChatThemeId) -> Unit = {},
    onRefreshChatRequests: () -> Unit = {}
) {
    val ext = LocalTelefamColors.current
    val navBg = if (ext.isDark) Color(0xFF0E0E11) else Color(0xFFFFFFFF)
    val circleBtnBg = if (ext.isDark) Color(0xFF1A1B20) else Color(0xFFF3F5F9)
    val iconColor = if (ext.isDark) Color.White else MaterialTheme.colorScheme.onBackground
    val isProfileTab = state.activeTopRoute == null && state.activeHomeTab == HomeTab.PROFILE
    val isChatsTab = state.activeTopRoute == null && state.activeHomeTab == HomeTab.CHATS
    val isOtherProfileOpen = state.otherProfile.isOpen

    BackHandler(enabled = state.reportDraft != null || isOtherProfileOpen || (isChatsTab && state.activeChatSubScreen != ChatSubScreen.NONE) || state.showSettingsScreen || state.activeTopRoute != null || state.activeHomeTab != HomeTab.HOME) {
        when {
            state.reportDraft != null -> onDismissReportSheet()
            isOtherProfileOpen -> onCloseOtherProfile()
            isChatsTab && state.activeChatSubScreen != ChatSubScreen.NONE -> onCloseChatSubScreen()
            state.showSettingsScreen -> onToggleSettings(false)
            state.activeTopRoute != null -> onCloseTopRoute()
            else -> onSelectTab(HomeTab.HOME)
        }
    }

    if (isOtherProfileOpen) {
        Box(modifier = Modifier.fillMaxSize()) {
            UserProfileScreen(
                profile = state.otherProfile.profile,
                activeTab = state.otherProfile.activeTab,
                isOnline = state.isOnline,
                isLoading = state.otherProfile.isLoading,
                isRefreshing = state.otherProfile.isRefreshing,
                isMutatingFollow = state.otherProfile.isMutatingFollow,
                isMutatingBlock = state.otherProfile.isMutatingBlock,
                errorMessage = state.otherProfile.errorMessage,
                errorRef = state.otherProfile.errorRef,
                onBack = onCloseOtherProfile,
                onRefresh = onRefreshOtherProfile,
                onSelectTab = onSelectOtherProfileTab,
                onToggleFollow = onToggleOtherProfileFollow,
                onConfirmBlock = onBlockOtherProfile,
                onUnblock = onUnblockOtherProfile,
                onOpenReport = onOpenReportSheet,
                onRetryConnection = onRetryConnection,
                onDismissError = onDismissOtherProfileError,
                modifier = Modifier.fillMaxSize()
            )
            state.reportDraft?.let { draft ->
                ReportAccountSheet(
                    draft = draft,
                    onDismiss = onDismissReportSheet,
                    onSelectReason = onSelectReportReason,
                    onSearchQueryChange = onReportSearchQueryChange,
                    onSelectImpersonatedUsername = onSelectReportImpersonated,
                    onNoteChange = onReportNoteChange,
                    onNextStep = onReportNextStep,
                    onPrevStep = onReportPrevStep,
                    onSubmit = onReportSubmit
                )
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Standard top bar hidden on Profile & Chats tabs so each renders its dedicated header.
        if (!isProfileTab && !isChatsTab) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.activeTopRoute != null) {
                    IconButton(
                        onClick = onCloseTopRoute,
                        modifier = Modifier.testTag("home_top_back_button")
                    ) {
                        Icon(
                            imageVector = LucideIcons.ChevronLeft,
                            contentDescription = stringResource(R.string.action_back),
                            tint = iconColor,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = topRouteTitle(state.activeTopRoute),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    TelefamLogoBadge(size = 42.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = iconColor, fontWeight = FontWeight.Bold)) {
                                append("Tele")
                            }
                            withStyle(SpanStyle(color = TelefamCrimsonBright, fontWeight = FontWeight.Bold)) {
                                append("fam")
                            }
                        },
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp)
                    )

                    // Small offline icon only when cached signed-in user has no internet
                    if (!state.isOnline) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = LucideIcons.WifiOff,
                            contentDescription = stringResource(R.string.offline_title),
                            tint = ext.textMuted,
                            modifier = Modifier
                                .size(16.dp)
                                .testTag("home_offline_icon")
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    TopCircleActionButton(
                        icon = LucideIcons.Search,
                        contentDescription = stringResource(R.string.action_search),
                        bgColor = circleBtnBg,
                        iconTint = iconColor,
                        testTag = "top_search_button",
                        onClick = { onOpenTopRoute(HomeTopRoute.SEARCH) }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    // Clean Notifications bell icon with zero badge count
                    TopCircleActionButton(
                        icon = LucideIcons.Bell,
                        contentDescription = stringResource(R.string.action_notifications),
                        bgColor = circleBtnBg,
                        iconTint = iconColor,
                        testTag = "top_notifications_button",
                        onClick = { onOpenTopRoute(HomeTopRoute.NOTIFICATIONS) }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TopCircleActionButton(
                        icon = LucideIcons.Users,
                        contentDescription = stringResource(R.string.action_contacts),
                        bgColor = circleBtnBg,
                        iconTint = iconColor,
                        testTag = "top_contacts_button",
                        onClick = { onOpenTopRoute(HomeTopRoute.CONTACTS) }
                    )
                }
            }
        }

        // Main Content — real Contacts / Owner Profile / Settings or pure native Coming Soon states
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                state.activeTopRoute == HomeTopRoute.CONTACTS -> ContactsScreen(
                    contacts = state.contacts,
                    isOnline = state.isOnline,
                    onSelectTab = onSelectContactsTab,
                    onQueryChange = onContactsQueryChange,
                    onSelectSort = onSelectContactsSort,
                    onSelectRelationshipFilter = onSelectContactsFilter,
                    onToggleFilterSheet = onToggleContactsFilterSheet,
                    onToggleFollow = onToggleContactFollow,
                    onRefresh = onRefreshContacts,
                    onLoadMore = onLoadMoreContacts,
                    onRetryConnection = onRetryConnection,
                    onDismissError = onDismissContactsError,
                    onOpenProfile = onOpenOtherProfile,
                    modifier = Modifier.fillMaxSize()
                )

                isProfileTab && state.showSettingsScreen -> SettingsComingSoonScreen(
                    onBack = { onToggleSettings(false) },
                    onSignOut = onSignOut
                )

                isProfileTab -> OwnerProfileScreen(
                    profile = state.profile,
                    activeContentTab = state.profileContentTab,
                    isOnline = state.isOnline,
                    isRefreshing = state.isRefreshingProfile,
                    isUploadingBackground = state.isUploadingBackground,
                    showBackgroundSheet = state.showBackgroundSheet,
                    errorMessage = state.profileActionError,
                    errorRef = state.profileActionRef,
                    onSelectContentTab = onSelectProfileContentTab,
                    onRefresh = onRefreshProfile,
                    onEditProfile = onEditProfile,
                    onOpenSettings = { onToggleSettings(true) },
                    onToggleBackgroundSheet = onToggleBackgroundSheet,
                    onApplyCroppedAvatar = onApplyCroppedAvatar,
                    onAddBackgroundPhoto = onAddBackgroundPhoto,
                    onDeleteBackgroundPhoto = onDeleteBackgroundPhoto,
                    onRetryConnection = onRetryConnection,
                    onDismissError = onDismissProfileError,
                    modifier = Modifier.fillMaxSize()
                )

                isChatsTab && state.activeChatSubScreen == ChatSubScreen.PRIVACY -> ChatPrivacyScreen(
                    prefs = state.chatPrefs,
                    isOnline = state.isOnline,
                    errorMessage = state.chatPrefsError,
                    onBack = onCloseChatSubScreen,
                    onUpdatePrefs = onUpdateChatPreferences,
                    modifier = Modifier.fillMaxSize()
                )

                isChatsTab && state.activeChatSubScreen == ChatSubScreen.REQUESTS -> MessageRequestsScreen(
                    isOnline = state.isOnline,
                    isRefreshing = state.isRefreshingChatRequests,
                    errorMessage = state.chatRequestsError,
                    onBack = onCloseChatSubScreen,
                    onRefresh = onRefreshChatRequests,
                    onRetryConnection = onRetryConnection,
                    modifier = Modifier.fillMaxSize()
                )

                isChatsTab && state.activeChatSubScreen == ChatSubScreen.THEME -> ChatThemeScreen(
                    activeThemeId = TelefamCore.parseChatThemeId(state.chatPrefs.chatThemeId),
                    isOnline = state.isOnline,
                    onBack = onCloseChatSubScreen,
                    onSelectTheme = onSelectChatTheme,
                    modifier = Modifier.fillMaxSize()
                )

                isChatsTab -> ChatsScreen(
                    activeThemeId = TelefamCore.parseChatThemeId(state.chatPrefs.chatThemeId),
                    isOnline = state.isOnline,
                    onOpenSearch = { onOpenTopRoute(HomeTopRoute.SEARCH) },
                    onOpenPrivacy = { onOpenChatSubScreen(ChatSubScreen.PRIVACY) },
                    onOpenRequests = { onOpenChatSubScreen(ChatSubScreen.REQUESTS) },
                    onOpenTheme = { onOpenChatSubScreen(ChatSubScreen.THEME) },
                    modifier = Modifier.fillMaxSize()
                )

                else -> {
                    val (icon, title) = when (state.activeTopRoute) {
                        HomeTopRoute.SEARCH -> LucideIcons.Search to stringResource(R.string.action_search)
                        HomeTopRoute.NOTIFICATIONS -> LucideIcons.Bell to stringResource(R.string.action_notifications)
                        HomeTopRoute.CONTACTS -> LucideIcons.Users to stringResource(R.string.action_contacts)
                        null -> when (state.activeHomeTab) {
                            HomeTab.HOME -> LucideIcons.Home to stringResource(R.string.nav_home)
                            HomeTab.REELS -> LucideIcons.Reels to stringResource(R.string.nav_reels)
                            HomeTab.POST -> LucideIcons.Plus to stringResource(R.string.nav_post)
                            HomeTab.CHATS -> LucideIcons.MessageCircle to stringResource(R.string.nav_chats)
                            HomeTab.PROFILE -> LucideIcons.User to stringResource(R.string.nav_profile)
                        }
                    }

                    ComingSoonState(
                        icon = icon,
                        title = title,
                        showAvatar = false,
                        state = state,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }

        // Bottom Navigation Bar matching Reference Image 3 with raised floating crimson + button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(navBg)
        ) {
            HorizontalDivider(
                thickness = 0.8.dp,
                color = if (ext.isDark) Color(0xFF1F2128) else Color(0xFFE5E8EF),
                modifier = Modifier.align(Alignment.TopCenter)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .height(68.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                BottomNavItem(
                    label = stringResource(R.string.nav_home),
                    selected = state.activeTopRoute == null && state.activeHomeTab == HomeTab.HOME,
                    onClick = { onSelectTab(HomeTab.HOME) },
                    testTag = "nav_tab_home"
                ) { isSelected, tint ->
                    Icon(
                        imageVector = if (isSelected) LucideIcons.HomeFilled else LucideIcons.Home,
                        contentDescription = stringResource(R.string.nav_home),
                        tint = tint,
                        modifier = Modifier.size(24.dp)
                    )
                }

                BottomNavItem(
                    label = stringResource(R.string.nav_reels),
                    selected = state.activeTopRoute == null && state.activeHomeTab == HomeTab.REELS,
                    onClick = { onSelectTab(HomeTab.REELS) },
                    testTag = "nav_tab_reels"
                ) { _, tint ->
                    Icon(
                        imageVector = LucideIcons.Reels,
                        contentDescription = stringResource(R.string.nav_reels),
                        tint = tint,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Spacer column for raised center Post button + label beneath
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelectTab(HomeTab.POST) }
                        .padding(top = 28.dp, bottom = 6.dp)
                        .testTag("nav_tab_post_label"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.nav_post),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (state.activeHomeTab == HomeTab.POST && state.activeTopRoute == null) {
                                FontWeight.SemiBold
                            } else FontWeight.Medium,
                            fontSize = 11.5.sp
                        ),
                        color = if (state.activeHomeTab == HomeTab.POST && state.activeTopRoute == null) {
                            TelefamCrimsonBright
                        } else ext.textSecondary
                    )
                }

                BottomNavItem(
                    label = stringResource(R.string.nav_chats),
                    selected = state.activeTopRoute == null && state.activeHomeTab == HomeTab.CHATS,
                    onClick = { onSelectTab(HomeTab.CHATS) },
                    testTag = "nav_tab_chats"
                ) { _, tint ->
                    Icon(
                        imageVector = LucideIcons.MessageCircle,
                        contentDescription = stringResource(R.string.nav_chats),
                        tint = tint,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Profile tab displays the user's real circular avatar
                BottomNavItem(
                    label = stringResource(R.string.nav_profile),
                    selected = state.activeTopRoute == null && state.activeHomeTab == HomeTab.PROFILE,
                    onClick = { onSelectTab(HomeTab.PROFILE) },
                    testTag = "nav_tab_profile"
                ) { isSelected, _ ->
                    UserAvatarCircle(
                        state = state,
                        sizeDp = 28,
                        borderColor = if (isSelected) TelefamCrimsonBright else if (ext.isDark) Color(0xFF343640) else Color(0xFFD1D5DB),
                        borderWidthDp = if (isSelected) 2f else 1.2f
                    )
                }
            }

            // Raised circular crimson + button matching Image 3
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-18).dp)
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(navBg)
                    .padding(3.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(TelefamCrimsonBright, TelefamCrimsonDeep))
                    )
                    .clickable { onSelectTab(HomeTab.POST) }
                    .testTag("nav_tab_post"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = LucideIcons.Plus,
                    contentDescription = stringResource(R.string.nav_post),
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
private fun topRouteTitle(route: HomeTopRoute): String = when (route) {
    HomeTopRoute.SEARCH -> stringResource(R.string.action_search)
    HomeTopRoute.NOTIFICATIONS -> stringResource(R.string.action_notifications)
    HomeTopRoute.CONTACTS -> stringResource(R.string.action_contacts)
}

@Composable
private fun TopCircleActionButton(
    icon: ImageVector,
    contentDescription: String,
    bgColor: Color,
    iconTint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = bgColor,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.BottomNavItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    iconContent: @Composable (selected: Boolean, tint: Color) -> Unit
) {
    val ext = LocalTelefamColors.current
    val tint = if (selected) TelefamCrimsonBright else if (ext.isDark) Color(0xFFE4E4E7) else Color(0xFF4B5563)
    Column(
        modifier = Modifier
            .weight(1f)
            .height(56.dp)
            .clickable { onClick() }
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
            iconContent(selected, tint)
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 11.5.sp
            ),
            color = if (selected) TelefamCrimsonBright else ext.textSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun UserAvatarCircle(
    state: TelefamUiState,
    sizeDp: Int,
    borderColor: Color,
    borderWidthDp: Float
) {
    val preset = AvatarCatalog.presets.find { it.id == state.profile.avatarPresetId }
    val localPath = state.profile.avatarLocalPath

    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(Color(preset?.bgHex ?: 0xFFDC142B))
            .border(borderWidthDp.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        when {
            !localPath.isNullOrBlank() && File(localPath).exists() -> AsyncImage(
                model = File(localPath),
                contentDescription = stringResource(R.string.nav_profile),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            preset?.drawableRes != null -> {
                val pv = if (LocalInspectionMode.current) painterResource(preset.drawableRes) else null
                AsyncImage(
                    model = preset.drawableRes,
                    contentDescription = stringResource(R.string.nav_profile),
                    placeholder = pv,
                    error = pv,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> Text(
                text = (state.profile.fullName.take(1).ifBlank { "T" }).uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
    }
}

@Composable
private fun ComingSoonState(
    icon: ImageVector,
    title: String,
    showAvatar: Boolean,
    state: TelefamUiState,
    modifier: Modifier = Modifier
) {
    val ext = LocalTelefamColors.current
    Column(
        modifier = modifier
            .padding(horizontal = 32.dp)
            .testTag("coming_soon_state"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (showAvatar) {
            UserAvatarCircle(
                state = state,
                sizeDp = 76,
                borderColor = TelefamCrimsonBright,
                borderWidthDp = 2.5f
            )
        } else {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = TelefamCrimsonBright,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.state_coming_soon),
            style = MaterialTheme.typography.bodyMedium,
            color = ext.textSecondary
        )
    }
}
