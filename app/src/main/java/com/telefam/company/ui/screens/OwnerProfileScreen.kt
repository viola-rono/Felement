package com.telefam.company.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.telefam.company.core.AvatarPipeline
import com.telefam.company.core.TelefamCore
import com.telefam.company.data.ProfileBannerItem
import com.telefam.company.data.UserProfile
import com.telefam.company.ui.AvatarCatalog
import com.telefam.company.ui.ProfileContentTab
import com.telefam.company.ui.components.LucideIcons
import com.telefam.company.ui.components.ProfileAnimatedBanner
import com.telefam.company.ui.theme.LocalTelefamColors
import com.telefam.company.ui.theme.TelefamCrimsonBright
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerProfileScreen(
    profile: UserProfile,
    activeContentTab: ProfileContentTab,
    isOnline: Boolean,
    isRefreshing: Boolean,
    isUploadingBackground: Boolean,
    showBackgroundSheet: Boolean,
    errorMessage: String?,
    errorRef: String?,
    onSelectContentTab: (ProfileContentTab) -> Unit,
    onRefresh: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleBackgroundSheet: (Boolean) -> Unit,
    onApplyCroppedAvatar: (String, ByteArray) -> Unit,
    onAddBackgroundPhoto: (String, ByteArray, String) -> Unit,
    onDeleteBackgroundPhoto: (ProfileBannerItem) -> Unit,
    onRetryConnection: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalTelefamColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val surfaceBg = MaterialTheme.colorScheme.background
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val pillBorder = if (ext.isDark) Color(0xFF2E313B) else Color(0xFFD6DAE2)
    val pillBg = if (ext.isDark) Color(0xFF141519) else Color(0xFFFFFFFF)

    var pendingCropBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var mediaError by remember { mutableStateOf<String?>(null) }

    // Zero-permission Photo Picker for profile avatar (crop + re-encode)
    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) { AvatarPipeline.decodeForCrop(context, uri) }
                res.onSuccess {
                    mediaError = null
                    pendingCropBitmap = it
                }.onFailure {
                    mediaError = "Invalid image file. Choose JPEG, PNG, or WebP."
                }
            }
        }
    }

    // Zero-permission Photo Picker for up to 5 background slideshow photos
    val backgroundPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) { AvatarPipeline.processAndSaveBanner(context, uri) }
                res.onSuccess { out ->
                    mediaError = null
                    onAddBackgroundPhoto(out.filePath, out.bytes, out.encodedSha256)
                }.onFailure {
                    mediaError = "Invalid image file. Choose JPEG, PNG, or WebP under 5 MB."
                }
            }
        }
    }

    val bannerLocalPaths = remember(profile.backgroundPhotos) {
        profile.backgroundPhotos.mapNotNull { it.localPath }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier
            .fillMaxSize()
            .background(surfaceBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp)
                .testTag("owner_profile_scroll")
        ) {
            // Header Box: full-bleed animated landscape / 5-photo dust slideshow + overlapping avatar + Edit/Settings
            Box(modifier = Modifier.fillMaxWidth()) {
                ProfileAnimatedBanner(
                    photoPaths = bannerLocalPaths,
                    isDark = ext.isDark,
                    surfaceColor = surfaceBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(238.dp)
                )

                // Floating Change Background pill on bottom-right of banner
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 14.dp, bottom = 58.dp)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.Black.copy(alpha = 0.62f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(22.dp))
                        .clickable { onToggleBackgroundSheet(true) }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                        .testTag("profile_change_background_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = LucideIcons.Camera,
                        contentDescription = stringResource(R.string.profile_change_background),
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.profile_change_background),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 13.sp,
                            fontSize = 11.sp
                        )
                    )
                }

                // Bottom row overlapping the curved banner cutout: Avatar + Edit Profile + Settings
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 148.dp, start = 16.dp, end = 14.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    // Overlapping circular avatar with camera badge
                    Box(modifier = Modifier.size(120.dp)) {
                        val preset = AvatarCatalog.presets.find { it.id == profile.avatarPresetId }
                        Box(
                            modifier = Modifier
                                .size(116.dp)
                                .shadow(elevation = 6.dp, shape = CircleShape)
                                .clip(CircleShape)
                                .background(Color(preset?.bgHex ?: 0xFFDC142B))
                                .border(4.dp, surfaceBg, CircleShape)
                                .clickable {
                                    avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                                .testTag("owner_profile_avatar"),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                !profile.avatarLocalPath.isNullOrBlank() && File(profile.avatarLocalPath).exists() -> AsyncImage(
                                    model = File(profile.avatarLocalPath),
                                    contentDescription = profile.fullName.ifBlank { stringResource(R.string.nav_profile) },
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                preset?.drawableRes != null -> {
                                    val pv = if (LocalInspectionMode.current) painterResource(preset.drawableRes) else null
                                    AsyncImage(
                                        model = preset.drawableRes,
                                        contentDescription = profile.fullName.ifBlank { stringResource(R.string.nav_profile) },
                                        placeholder = pv,
                                        error = pv,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                else -> Text(
                                    text = profile.fullName.take(1).ifBlank { "T" }.uppercase(),
                                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }

                        // Camera badge with full 48dp touch area
                        IconButton(
                            onClick = {
                                avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .minimumInteractiveComponentSize()
                                .testTag("owner_avatar_camera_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .shadow(4.dp, CircleShape)
                                    .clip(CircleShape)
                                    .background(if (ext.isDark) Color(0xFF1F2128) else Color.White)
                                    .border(1.5.dp, surfaceBg, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = LucideIcons.Camera,
                                    contentDescription = stringResource(R.string.profile_photo_camera),
                                    tint = textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Edit Profile & Settings pill buttons
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProfileOutlinePill(
                            label = stringResource(R.string.profile_edit),
                            icon = LucideIcons.EditPencil,
                            bg = pillBg,
                            border = pillBorder,
                            textColor = textPrimary,
                            testTag = "profile_edit_button",
                            modifier = Modifier.weight(1.15f),
                            onClick = onEditProfile
                        )
                        ProfileOutlinePill(
                            label = stringResource(R.string.profile_settings),
                            icon = LucideIcons.Settings,
                            bg = pillBg,
                            border = pillBorder,
                            textColor = textPrimary,
                            testTag = "profile_settings_button",
                            modifier = Modifier.weight(0.95f),
                            onClick = onOpenSettings
                        )
                    }
                }
            }

            // Offline "Connect internet" pill (cached profile remains visible)
            if (!isOnline) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (ext.isDark) Color(0xFF1F1618) else Color(0xFFFFF1F2))
                        .border(1.dp, TelefamCrimsonBright.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .testTag("profile_offline_banner"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = LucideIcons.WifiOff,
                        contentDescription = stringResource(R.string.contacts_connect_internet),
                        tint = TelefamCrimsonBright,
                        modifier = Modifier.size(16.dp)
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

            // Display Name (strictly NO verification badge) & @username
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)) {
                Text(
                    text = profile.fullName.ifBlank { stringResource(R.string.profile_default_name) },
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 23.sp
                    ),
                    color = textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("owner_profile_name")
                )
                if (profile.username.isNotBlank()) {
                    Text(
                        text = "@${profile.username}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                        color = ext.textSecondary,
                        modifier = Modifier.testTag("owner_profile_username")
                    )
                }

                // Quoted bio block matching reference
                if (profile.bio.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            text = "“",
                            fontFamily = FontFamily.Serif,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Text(
                            text = profile.bio,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 15.sp,
                                lineHeight = 21.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = textPrimary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            // Inline masked errors if upload/refresh/share failed
            val displayError = mediaError ?: errorMessage
            if (!displayError.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (ext.isDark) Color(0xFF23181A) else Color(0xFFFFF1F2))
                        .border(1.dp, TelefamCrimsonBright.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(displayError, style = MaterialTheme.typography.bodySmall, color = textPrimary)
                        if (!errorRef.isNullOrBlank() && mediaError == null) {
                            Text(errorRef, style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                        }
                    }
                    IconButton(onClick = {
                        mediaError = null
                        onDismissError()
                    }) {
                        Icon(LucideIcons.Close, contentDescription = stringResource(R.string.action_close), tint = ext.textMuted, modifier = Modifier.size(16.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Followers | Following | Share Profile crimson pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatCounter(
                    value = TelefamCore.formatCompactCount(profile.followersCount),
                    label = stringResource(R.string.profile_followers),
                    textPrimary = textPrimary,
                    textSecondary = ext.textSecondary,
                    testTag = "owner_followers_count",
                    modifier = Modifier.weight(0.9f)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(34.dp)
                        .background(pillBorder)
                )
                StatCounter(
                    value = TelefamCore.formatCompactCount(profile.followingCount),
                    label = stringResource(R.string.profile_following),
                    textPrimary = textPrimary,
                    textSecondary = ext.textSecondary,
                    testTag = "owner_following_count",
                    modifier = Modifier.weight(0.9f)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Row(
                    modifier = Modifier
                        .weight(1.45f)
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .background(TelefamCrimsonBright)
                        .clickable {
                            val shareUrl = TelefamCore.buildProfileShareUrl(profile.username)
                            if (shareUrl != null) {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareUrl)
                                }
                                context.startActivity(Intent.createChooser(intent, context.getString(R.string.profile_share_chooser)))
                            } else {
                                mediaError = context.getString(R.string.profile_deeplink_unavailable)
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("profile_share_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Share2,
                        contentDescription = stringResource(R.string.profile_share),
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.profile_share),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 4 Content Filter Pills: Posts, Reposts, Locked, Saved
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProfileContentPill(
                    label = stringResource(R.string.profile_posts),
                    icon = LucideIcons.LayoutGrid,
                    selected = activeContentTab == ProfileContentTab.POSTS,
                    pillBg = pillBg,
                    pillBorder = pillBorder,
                    testTag = "profile_tab_posts",
                    onClick = { onSelectContentTab(ProfileContentTab.POSTS) }
                )
                ProfileContentPill(
                    label = stringResource(R.string.profile_reposts),
                    icon = LucideIcons.Repeat2,
                    selected = activeContentTab == ProfileContentTab.REPOSTS,
                    pillBg = pillBg,
                    pillBorder = pillBorder,
                    testTag = "profile_tab_reposts",
                    onClick = { onSelectContentTab(ProfileContentTab.REPOSTS) }
                )
                ProfileContentPill(
                    label = stringResource(R.string.profile_locked),
                    icon = LucideIcons.Lock,
                    selected = activeContentTab == ProfileContentTab.LOCKED,
                    pillBg = pillBg,
                    pillBorder = pillBorder,
                    testTag = "profile_tab_locked",
                    onClick = { onSelectContentTab(ProfileContentTab.LOCKED) }
                )
                ProfileContentPill(
                    label = stringResource(R.string.profile_saved),
                    icon = LucideIcons.Bookmark,
                    selected = activeContentTab == ProfileContentTab.SAVED,
                    pillBg = pillBg,
                    pillBorder = pillBorder,
                    testTag = "profile_tab_saved",
                    onClick = { onSelectContentTab(ProfileContentTab.SAVED) }
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Native Coming Soon content state for all 4 tabs (zero fake demo media)
            val (tabIcon, tabLabel) = when (activeContentTab) {
                ProfileContentTab.POSTS -> LucideIcons.LayoutGrid to stringResource(R.string.profile_posts)
                ProfileContentTab.REPOSTS -> LucideIcons.Repeat2 to stringResource(R.string.profile_reposts)
                ProfileContentTab.LOCKED -> LucideIcons.Lock to stringResource(R.string.profile_locked)
                ProfileContentTab.SAVED -> LucideIcons.Bookmark to stringResource(R.string.profile_saved)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 36.dp)
                    .testTag("profile_tab_coming_soon"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = tabIcon,
                        contentDescription = tabLabel,
                        tint = TelefamCrimsonBright,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = tabLabel,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.state_coming_soon),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.textSecondary
                )
            }
        }
    }

    // Interactive circular crop dialog for Owner Profile avatar upload
    pendingCropBitmap?.let { bmp ->
        AvatarCropDialog(
            bitmap = bmp,
            onCancel = { pendingCropBitmap = null },
            onApply = { scale, ox, oy ->
                pendingCropBitmap = null
                scope.launch {
                    val out = withContext(Dispatchers.IO) {
                        AvatarPipeline.cropReencodeAndSave(context, bmp, scale, ox, oy)
                    }
                    out.onSuccess { onApplyCroppedAvatar(it.filePath, it.bytes) }
                        .onFailure { mediaError = "Could not process cropped photo." }
                }
            }
        )
    }

    // Background Photos Manager Bottom Sheet (max 5 photos with dust-disintegration slideshow)
    if (showBackgroundSheet) {
        ModalBottomSheet(
            onDismissRequest = { onToggleBackgroundSheet(false) },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
                    .testTag("background_manager_sheet")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.profile_backgrounds_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${profile.backgroundPhotos.size} / ${TelefamCore.MAX_BACKGROUND_PHOTOS}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = TelefamCrimsonBright
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (profile.backgroundPhotos.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ext.fieldFill)
                            .border(1.dp, ext.fieldBorder, RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(LucideIcons.ImageFrame, contentDescription = null, tint = TelefamCrimsonBright, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.profile_landscape_active),
                            style = MaterialTheme.typography.bodyMedium,
                            color = textPrimary
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        profile.backgroundPhotos.forEach { item ->
                            Box(
                                modifier = Modifier
                                    .width(124.dp)
                                    .height(78.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ext.fieldFill)
                                    .border(1.dp, ext.fieldBorder, RoundedCornerShape(14.dp))
                                    .testTag("background_slot_${item.id}")
                            ) {
                                if (!item.localPath.isNullOrBlank() && File(item.localPath).exists()) {
                                    AsyncImage(
                                        model = File(item.localPath),
                                        contentDescription = stringResource(R.string.profile_backgrounds_title),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteBackgroundPhoto(item) },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .minimumInteractiveComponentSize()
                                        .testTag("background_delete_${item.id}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.7f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = LucideIcons.Trash2,
                                            contentDescription = stringResource(R.string.profile_remove_photo),
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                val canAdd = profile.backgroundPhotos.size < TelefamCore.MAX_BACKGROUND_PHOTOS && !isUploadingBackground
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .clip(CircleShape)
                        .background(if (canAdd) TelefamCrimsonBright else ext.fieldFill)
                        .clickable(enabled = canAdd) {
                            backgroundPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        .padding(vertical = 12.dp)
                        .testTag("background_add_photo_button"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isUploadingBackground) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = LucideIcons.Plus,
                                contentDescription = null,
                                tint = if (canAdd) Color.White else ext.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (profile.backgroundPhotos.size >= TelefamCore.MAX_BACKGROUND_PHOTOS) {
                                    stringResource(R.string.profile_max_backgrounds)
                                } else {
                                    stringResource(R.string.profile_add_photo)
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = if (canAdd) Color.White else ext.textMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsComingSoonScreen(
    onBack: () -> Unit,
    onSignOut: () -> Unit
) {
    val ext = LocalTelefamColors.current
    val textPrimary = MaterialTheme.colorScheme.onBackground
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("settings_coming_soon_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("settings_back_button")
            ) {
                Icon(
                    imageVector = LucideIcons.ChevronLeft,
                    contentDescription = stringResource(R.string.action_back),
                    tint = textPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = stringResource(R.string.profile_settings),
                style = MaterialTheme.typography.titleLarge,
                color = textPrimary,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onSignOut,
                modifier = Modifier.testTag("settings_sign_out_icon_button")
            ) {
                Icon(
                    imageVector = LucideIcons.LogOut,
                    contentDescription = stringResource(R.string.action_sign_out),
                    tint = TelefamCrimsonBright,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Settings,
                        contentDescription = stringResource(R.string.profile_settings),
                        tint = TelefamCrimsonBright,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.profile_settings),
                    style = MaterialTheme.typography.titleLarge,
                    color = textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.state_coming_soon),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.textSecondary
                )
            }
        }
    }
}

@Composable
private fun ProfileOutlinePill(
    label: String,
    icon: ImageVector,
    bg: Color,
    border: Color,
    textColor: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = bg,
        modifier = modifier
            .heightIn(min = 48.dp)
            .border(1.dp, border, CircleShape)
            .clip(CircleShape)
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = textColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StatCounter(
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
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 20.sp),
            color = textPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
            color = textSecondary
        )
    }
}

@Composable
private fun ProfileContentPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    pillBg: Color,
    pillBorder: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val fg = if (selected) Color.White else MaterialTheme.colorScheme.onBackground
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(if (selected) TelefamCrimsonBright else pillBg)
            .border(
                width = if (selected) 0.dp else 1.dp,
                color = if (selected) Color.Transparent else pillBorder,
                shape = CircleShape
            )
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = fg,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            color = fg,
            maxLines = 1
        )
    }
}
