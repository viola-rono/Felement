package com.telefam.company.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.telefam.company.core.TelefamCore
import com.telefam.company.data.PublicUserProfile
import com.telefam.company.data.RelationshipState
import com.telefam.company.ui.AvatarCatalog
import com.telefam.company.ui.OtherProfileTab
import com.telefam.company.ui.components.LucideIcons
import com.telefam.company.ui.components.ProfileAnimatedBanner
import com.telefam.company.ui.theme.LocalTelefamColors
import com.telefam.company.ui.theme.TelefamCrimsonBright
import kotlinx.coroutines.delay

private val FriendsBadgeEmerald = Color(0xFF19C358)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileScreen(
    profile: PublicUserProfile,
    activeTab: OtherProfileTab,
    isOnline: Boolean,
    isLoading: Boolean,
    isRefreshing: Boolean,
    isMutatingFollow: Boolean,
    isMutatingBlock: Boolean,
    errorMessage: String?,
    errorRef: String?,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onSelectTab: (OtherProfileTab) -> Unit,
    onToggleFollow: () -> Unit,
    onConfirmBlock: () -> Unit,
    onUnblock: () -> Unit,
    onOpenReport: () -> Unit,
    onRetryConnection: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalTelefamColors.current
    val context = LocalContext.current
    val surfaceBg = MaterialTheme.colorScheme.background
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val pillBg = if (ext.isDark) Color(0xFF15161B) else Color(0xFFFFFFFF)
    val pillBorder = if (ext.isDark) Color(0xFF2E313B) else Color(0xFFD6DAE2)

    var menuExpanded by remember { mutableStateOf(false) }
    var showBlockDialog by remember { mutableStateOf(false) }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(feedbackBanner) {
        if (feedbackBanner != null) {
            delay(2200L)
            feedbackBanner = null
        }
    }

    val comingSoonLabel = stringResource(R.string.state_coming_soon)
    val copiedLabel = stringResource(R.string.profile_link_copied)
    val unavailableLabel = stringResource(R.string.profile_deeplink_unavailable)
    val preset = AvatarCatalog.presets.find { it.id == profile.avatarPresetId }

    Box(modifier = modifier.fillMaxSize().background(surfaceBg)) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 32.dp)
            ) {
                // Full-bleed shared animated sunset / 5s dust slideshow banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(252.dp)
                ) {
                    val bannerPaths = remember(profile.backgroundPhotos, profile.isBlockedByMe, profile.isBlockingMe) {
                        if (profile.isBlockedByMe || profile.isBlockingMe) emptyList()
                        else profile.backgroundPhotos.mapNotNull { it.localPath }
                    }
                    ProfileAnimatedBanner(
                        photoPaths = bannerPaths,
                        isDark = ext.isDark,
                        surfaceColor = surfaceBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(228.dp)
                            .align(Alignment.TopCenter)
                    )

                    // Top overlay controls: Back (<) and 3-dots menu (⋮)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BannerOverlayCircleButton(
                            icon = LucideIcons.ChevronLeft,
                            contentDescription = stringResource(R.string.action_back),
                            testTag = "other_profile_back_button",
                            onClick = onBack
                        )

                        Box {
                            BannerOverlayCircleButton(
                                icon = LucideIcons.MoreVertical,
                                contentDescription = stringResource(R.string.profile_more_options),
                                testTag = "other_profile_more_button",
                                onClick = { menuExpanded = true }
                            )
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.profile_copy_link)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = LucideIcons.Copy,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        val link = TelefamCore.buildProfileShareUrl(profile.username)
                                        if (link != null) {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("telefam_profile_link", link))
                                            feedbackBanner = copiedLabel
                                        } else {
                                            feedbackBanner = unavailableLabel
                                        }
                                    },
                                    modifier = Modifier.testTag("other_profile_menu_copy")
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(if (profile.isBlockedByMe) R.string.profile_unblock else R.string.profile_block),
                                            color = if (profile.isBlockedByMe) textPrimary else TelefamCrimsonBright
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = LucideIcons.Ban,
                                            contentDescription = null,
                                            tint = if (profile.isBlockedByMe) textPrimary else TelefamCrimsonBright,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        if (profile.isBlockedByMe) onUnblock() else showBlockDialog = true
                                    },
                                    modifier = Modifier.testTag("other_profile_menu_block")
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.profile_report), color = TelefamCrimsonBright) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = LucideIcons.Flag,
                                            contentDescription = null,
                                            tint = TelefamCrimsonBright,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onOpenReport()
                                    },
                                    modifier = Modifier.testTag("other_profile_menu_report")
                                )
                            }
                        }
                    }

                    // Overlapping circular avatar
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 18.dp)
                            .offset(y = 20.dp)
                            .size(116.dp)
                            .shadow(10.dp, CircleShape)
                            .clip(CircleShape)
                            .background(surfaceBg)
                            .padding(4.dp)
                            .clip(CircleShape)
                            .background(Color(preset?.bgHex ?: 0xFFDC142B)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (preset?.drawableRes != null && !profile.isBlockedByMe && !profile.isBlockingMe) {
                            val pv = if (LocalInspectionMode.current) painterResource(preset.drawableRes) else null
                            AsyncImage(
                                model = preset.drawableRes,
                                contentDescription = profile.fullName,
                                placeholder = pv,
                                error = pv,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = profile.fullName.take(1).ifBlank { "T" }.uppercase(),
                                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(26.dp))

                // Display Name (NO verification badge yet) & @username
                Column(modifier = Modifier.padding(horizontal = 18.dp)) {
                    Text(
                        text = profile.fullName.ifBlank { stringResource(R.string.profile_default_name) },
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = 23.sp),
                        color = textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "@${profile.username}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
                        color = ext.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Offline banner when cached profile is viewed without internet
                if (!isOnline) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(TelefamCrimsonBright.copy(alpha = 0.12f))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("other_profile_offline_banner"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = LucideIcons.WifiOff,
                            contentDescription = stringResource(R.string.contacts_connect_internet),
                            tint = TelefamCrimsonBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.contacts_connect_internet),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onRetryConnection) {
                            Text(stringResource(R.string.contacts_retry), color = TelefamCrimsonBright)
                        }
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (errorRef.isNullOrBlank()) errorMessage else "$errorMessage ($errorRef)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onDismissError) {
                            Text(stringResource(R.string.action_close))
                        }
                    }
                }

                if (isLoading && profile.fullName.isBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = TelefamCrimsonBright, modifier = Modifier.size(28.dp))
                    }
                    return@Column
                }

                // Blocked state (hides bio, counts, actions, and content tabs until unblocked)
                if (profile.isBlockedByMe) {
                    Spacer(modifier = Modifier.height(24.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (ext.isDark) Color(0xFF17181E) else Color(0xFFF6F7FA))
                            .border(1.dp, pillBorder, RoundedCornerShape(18.dp))
                            .padding(vertical = 28.dp, horizontal = 20.dp)
                            .testTag("other_profile_blocked_banner"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(TelefamCrimsonBright.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = LucideIcons.Ban,
                                contentDescription = stringResource(R.string.profile_blocked_title),
                                tint = TelefamCrimsonBright,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.profile_blocked_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = textPrimary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Surface(
                            shape = CircleShape,
                            color = pillBg,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .border(1.dp, pillBorder, CircleShape)
                                .clip(CircleShape)
                                .clickable(enabled = !isMutatingBlock) { onUnblock() }
                                .testTag("other_profile_unblock_button")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 28.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.profile_unblock),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = textPrimary
                                )
                            }
                        }
                    }
                    return@Column
                }

                if (profile.isBlockingMe) {
                    Spacer(modifier = Modifier.height(36.dp))
                    Column(
                        modifier = Modifier.fillMaxWidth().testTag("other_profile_unavailable"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = LucideIcons.Ban,
                            contentDescription = stringResource(R.string.profile_blocked_by_other),
                            tint = ext.textMuted,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.profile_blocked_by_other),
                            style = MaterialTheme.typography.titleMedium,
                            color = ext.textSecondary
                        )
                    }
                    return@Column
                }

                // Bio
                if (profile.bio.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = profile.bio,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
                        color = textPrimary,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // 3-column Stats Row: Followers | Following | Subscribers (defaults to 0)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OtherStatColumn(
                        value = TelefamCore.formatCompactCount(profile.followersCount),
                        label = stringResource(R.string.profile_followers),
                        textPrimary = textPrimary,
                        textSecondary = ext.textSecondary,
                        testTag = "other_profile_followers_stat",
                        modifier = Modifier.weight(1f)
                    )
                    Box(modifier = Modifier.width(1.dp).height(34.dp).background(pillBorder))
                    OtherStatColumn(
                        value = TelefamCore.formatCompactCount(profile.followingCount),
                        label = stringResource(R.string.profile_following),
                        textPrimary = textPrimary,
                        textSecondary = ext.textSecondary,
                        testTag = "other_profile_following_stat",
                        modifier = Modifier.weight(1f)
                    )
                    Box(modifier = Modifier.width(1.dp).height(34.dp).background(pillBorder))
                    OtherStatColumn(
                        value = TelefamCore.formatCompactCount(profile.subscribersCount),
                        label = stringResource(R.string.profile_subscribers),
                        textPrimary = textPrimary,
                        textSecondary = ext.textSecondary,
                        testTag = "other_profile_subscribers_stat",
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Action Row: Follow/Friends | Message (Coming soon) | Subscribe (Coming soon)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val (fBg, fFg, fBorder, fIcon, fLabel) = when (profile.relationship) {
                        RelationshipState.FRIENDS -> ActionPillSpec(
                            FriendsBadgeEmerald, Color.White, Color.Transparent, LucideIcons.UserCheck, stringResource(R.string.contacts_friends)
                        )
                        RelationshipState.FOLLOW_BACK -> ActionPillSpec(
                            TelefamCrimsonBright, Color.White, Color.Transparent, LucideIcons.UserPlus, stringResource(R.string.contacts_follow_back)
                        )
                        RelationshipState.FOLLOWING -> ActionPillSpec(
                            pillBg, textPrimary, pillBorder, LucideIcons.Check, stringResource(R.string.contacts_following_btn)
                        )
                        RelationshipState.NONE -> ActionPillSpec(
                            TelefamCrimsonBright, Color.White, Color.Transparent, LucideIcons.UserPlus, stringResource(R.string.contacts_follow)
                        )
                    }

                    ActionPillButton(
                        label = fLabel,
                        icon = fIcon,
                        bg = fBg,
                        fg = fFg,
                        border = fBorder,
                        enabled = !isMutatingFollow,
                        testTag = "other_profile_follow_button",
                        modifier = Modifier.weight(1f),
                        onClick = onToggleFollow
                    )
                    ActionPillButton(
                        label = stringResource(R.string.profile_message),
                        icon = LucideIcons.MessageCircle,
                        bg = pillBg,
                        fg = textPrimary,
                        border = pillBorder,
                        enabled = true,
                        testTag = "other_profile_message_button",
                        modifier = Modifier.weight(1f),
                        onClick = { feedbackBanner = comingSoonLabel }
                    )
                    ActionPillButton(
                        label = stringResource(R.string.profile_subscribe),
                        icon = LucideIcons.Crown,
                        bg = TelefamCrimsonBright,
                        fg = Color.White,
                        border = Color.Transparent,
                        enabled = true,
                        testTag = "other_profile_subscribe_button",
                        modifier = Modifier.weight(1f),
                        onClick = { feedbackBanner = comingSoonLabel }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Content Tabs: Posts | Reels | Repost
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OtherContentTabPill(
                        label = stringResource(R.string.profile_posts),
                        icon = LucideIcons.LayoutGrid,
                        selected = activeTab == OtherProfileTab.POSTS,
                        pillBg = pillBg,
                        pillBorder = pillBorder,
                        testTag = "other_profile_tab_posts",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectTab(OtherProfileTab.POSTS) }
                    )
                    OtherContentTabPill(
                        label = stringResource(R.string.nav_reels),
                        icon = LucideIcons.Reels,
                        selected = activeTab == OtherProfileTab.REELS,
                        pillBg = pillBg,
                        pillBorder = pillBorder,
                        testTag = "other_profile_tab_reels",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectTab(OtherProfileTab.REELS) }
                    )
                    OtherContentTabPill(
                        label = stringResource(R.string.profile_repost),
                        icon = LucideIcons.Repeat2,
                        selected = activeTab == OtherProfileTab.REPOST,
                        pillBg = pillBg,
                        pillBorder = pillBorder,
                        testTag = "other_profile_tab_repost",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectTab(OtherProfileTab.REPOST) }
                    )
                }

                Spacer(modifier = Modifier.height(34.dp))

                // Clean Lucide icon + short Coming soon label (per confirmed preference)
                val (tabIcon, tabTitle) = when (activeTab) {
                    OtherProfileTab.POSTS -> LucideIcons.LayoutGrid to stringResource(R.string.profile_posts)
                    OtherProfileTab.REELS -> LucideIcons.Reels to stringResource(R.string.nav_reels)
                    OtherProfileTab.REPOST -> LucideIcons.Repeat2 to stringResource(R.string.profile_repost)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp)
                        .testTag("other_profile_coming_soon"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = tabIcon,
                            contentDescription = tabTitle,
                            tint = TelefamCrimsonBright,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = tabTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = comingSoonLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.textSecondary
                    )
                }
            }
        }

        // Transient feedback pill for Copy Link / Coming soon taps
        feedbackBanner?.let { msg ->
            Surface(
                shape = CircleShape,
                color = if (ext.isDark) Color(0xFF23252E) else Color(0xFF1A1B20),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp)
                    .testTag("other_profile_feedback_pill")
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }
    }

    if (showBlockDialog) {
        AlertDialog(
            onDismissRequest = { showBlockDialog = false },
            title = { Text(stringResource(R.string.profile_block_confirm_title)) },
            text = { Text("@${profile.username}") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBlockDialog = false
                        onConfirmBlock()
                    },
                    modifier = Modifier.testTag("block_confirm_button")
                ) {
                    Text(stringResource(R.string.profile_block_confirm_action), color = TelefamCrimsonBright)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBlockDialog = false }) {
                    Text(stringResource(R.string.crop_cancel))
                }
            }
        )
    }
}

private data class ActionPillSpec(
    val bg: Color,
    val fg: Color,
    val border: Color,
    val icon: ImageVector,
    val label: String
)

@Composable
private fun BannerOverlayCircleButton(
    icon: ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.56f))
            .clickable { onClick() }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun OtherStatColumn(
    value: String,
    label: String,
    textPrimary: Color,
    textSecondary: Color,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 19.sp),
            color = textPrimary,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
            color = textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ActionPillButton(
    label: String,
    icon: ImageVector,
    bg: Color,
    fg: Color,
    border: Color,
    enabled: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(bg)
            .border(
                width = if (border != Color.Transparent) 1.dp else 0.dp,
                color = border,
                shape = CircleShape
            )
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = fg, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun OtherContentTabPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    pillBg: Color,
    pillBorder: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val fg = if (selected) Color.White else MaterialTheme.colorScheme.onBackground
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(CircleShape)
                .background(if (selected) TelefamCrimsonBright else pillBg)
                .border(
                    width = if (selected) 0.dp else 1.dp,
                    color = if (selected) Color.Transparent else pillBorder,
                    shape = CircleShape
                )
                .clickable { onClick() }
                .padding(horizontal = 10.dp, vertical = 10.dp)
                .testTag(testTag),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = fg, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 36.dp else 0.dp)
                .height(2.5.dp)
                .clip(CircleShape)
                .background(if (selected) TelefamCrimsonBright else Color.Transparent)
        )
    }
}
