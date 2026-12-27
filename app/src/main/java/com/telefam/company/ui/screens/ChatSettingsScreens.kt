package com.telefam.company.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.telefam.company.core.ChatIndicatorVisibility
import com.telefam.company.core.ChatPreferences
import com.telefam.company.core.ChatThemeId
import com.telefam.company.core.MessageAudience
import com.telefam.company.core.TelefamCore
import com.telefam.company.ui.components.LucideIcons
import com.telefam.company.ui.theme.LocalTelefamColors
import com.telefam.company.ui.theme.TelefamCrimsonBright

@Composable
private fun ChatSubHeader(
    title: String,
    isOnline: Boolean,
    onBack: () -> Unit
) {
    val ext = LocalTelefamColors.current
    val iconColor = if (ext.isDark) Color.White else MaterialTheme.colorScheme.onBackground
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("chat_sub_back_button")
        ) {
            Icon(
                imageVector = LucideIcons.ChevronLeft,
                contentDescription = stringResource(R.string.action_back),
                tint = iconColor,
                modifier = Modifier.size(25.dp)
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        if (!isOnline) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = LucideIcons.WifiOff,
                contentDescription = stringResource(R.string.offline_title),
                tint = ext.textMuted,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun ChatPrivacyScreen(
    prefs: ChatPreferences,
    isOnline: Boolean,
    errorMessage: String?,
    onBack: () -> Unit,
    onUpdatePrefs: (ChatPreferences) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalTelefamColors.current
    val cardBg = if (ext.isDark) Color(0xFF14151B) else Color(0xFFF6F7FA)
    val dividerColor = if (ext.isDark) Color(0xFF23252F) else Color(0xFFE5E8EF)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ChatSubHeader(
            title = stringResource(R.string.chats_privacy_title),
            isOnline = isOnline,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = TelefamCrimsonBright.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = TelefamCrimsonBright,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            // Activity indicators group (all default to Anyone)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cardBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    PrivacyOptionRow(
                        icon = LucideIcons.Eye,
                        label = stringResource(R.string.chats_privacy_online),
                        selectedValue = prefs.onlineIndicator,
                        firstValue = ChatIndicatorVisibility.ANYONE.wire,
                        firstLabel = stringResource(R.string.chats_option_anyone),
                        secondValue = ChatIndicatorVisibility.NOBODY.wire,
                        secondLabel = stringResource(R.string.chats_option_nobody),
                        testTagPrefix = "privacy_online",
                        onSelect = { onUpdatePrefs(prefs.copy(onlineIndicator = it)) }
                    )
                    HorizontalDivider(color = dividerColor, thickness = 0.8.dp, modifier = Modifier.padding(start = 56.dp))
                    PrivacyOptionRow(
                        icon = LucideIcons.Keyboard,
                        label = stringResource(R.string.chats_privacy_typing),
                        selectedValue = prefs.typingIndicator,
                        firstValue = ChatIndicatorVisibility.ANYONE.wire,
                        firstLabel = stringResource(R.string.chats_option_anyone),
                        secondValue = ChatIndicatorVisibility.NOBODY.wire,
                        secondLabel = stringResource(R.string.chats_option_nobody),
                        testTagPrefix = "privacy_typing",
                        onSelect = { onUpdatePrefs(prefs.copy(typingIndicator = it)) }
                    )
                    HorizontalDivider(color = dividerColor, thickness = 0.8.dp, modifier = Modifier.padding(start = 56.dp))
                    PrivacyOptionRow(
                        icon = LucideIcons.CheckCheck,
                        label = stringResource(R.string.chats_privacy_read_receipts),
                        selectedValue = prefs.readReceipts,
                        firstValue = ChatIndicatorVisibility.ANYONE.wire,
                        firstLabel = stringResource(R.string.chats_option_anyone),
                        secondValue = ChatIndicatorVisibility.NOBODY.wire,
                        secondLabel = stringResource(R.string.chats_option_nobody),
                        testTagPrefix = "privacy_receipts",
                        onSelect = { onUpdatePrefs(prefs.copy(readReceipts = it)) }
                    )
                    HorizontalDivider(color = dividerColor, thickness = 0.8.dp, modifier = Modifier.padding(start = 56.dp))
                    PrivacyOptionRow(
                        icon = LucideIcons.Clock,
                        label = stringResource(R.string.chats_privacy_last_seen),
                        selectedValue = prefs.lastSeen,
                        firstValue = ChatIndicatorVisibility.ANYONE.wire,
                        firstLabel = stringResource(R.string.chats_option_anyone),
                        secondValue = ChatIndicatorVisibility.NOBODY.wire,
                        secondLabel = stringResource(R.string.chats_option_nobody),
                        testTagPrefix = "privacy_last_seen",
                        onSelect = { onUpdatePrefs(prefs.copy(lastSeen = it)) }
                    )
                }
            }

            // Who can message me (Anyone / Friends, default Anyone)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cardBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                PrivacyOptionRow(
                    icon = LucideIcons.MessageCircle,
                    label = stringResource(R.string.chats_privacy_who_can_message),
                    selectedValue = prefs.whoCanMessage,
                    firstValue = MessageAudience.ANYONE.wire,
                    firstLabel = stringResource(R.string.chats_option_anyone),
                    secondValue = MessageAudience.FRIENDS.wire,
                    secondLabel = stringResource(R.string.chats_option_friends),
                    testTagPrefix = "privacy_who_message",
                    onSelect = { onUpdatePrefs(prefs.copy(whoCanMessage = it)) }
                )
            }
        }
    }
}

@Composable
private fun PrivacyOptionRow(
    icon: ImageVector,
    label: String,
    selectedValue: String,
    firstValue: String,
    firstLabel: String,
    secondValue: String,
    secondLabel: String,
    testTagPrefix: String,
    onSelect: (String) -> Unit
) {
    val ext = LocalTelefamColors.current
    val pillTrack = if (ext.isDark) Color(0xFF1F212B) else Color(0xFFE7EAF2)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = TelefamCrimsonBright,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(pillTrack)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(firstValue to firstLabel, secondValue to secondLabel).forEach { (value, text) ->
                val active = selectedValue == value
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (active) TelefamCrimsonBright else Color.Transparent)
                        .clickable { if (!active) onSelect(value) }
                        .testTag("${testTagPrefix}_${value.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 14.sp
                        ),
                        color = if (active) Color.White else ext.textSecondary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageRequestsScreen(
    isOnline: Boolean,
    isRefreshing: Boolean,
    errorMessage: String?,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onRetryConnection: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalTelefamColors.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ChatSubHeader(
            title = stringResource(R.string.chats_requests_title),
            isOnline = isOnline,
            onBack = onBack
        )

        if (!isOnline) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = TelefamCrimsonBright.copy(alpha = 0.12f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clickable { onRetryConnection() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(LucideIcons.WifiOff, contentDescription = null, tint = TelefamCrimsonBright, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.contacts_connect_internet),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = TelefamCrimsonBright,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
            )
        }

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(TelefamCrimsonBright.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Inbox,
                        contentDescription = stringResource(R.string.chats_requests_title),
                        tint = TelefamCrimsonBright,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.chats_requests_empty),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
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
    }
}

@Composable
fun ChatThemeScreen(
    activeThemeId: ChatThemeId,
    isOnline: Boolean,
    onBack: () -> Unit,
    onSelectTheme: (ChatThemeId) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalTelefamColors.current
    val themes = ChatThemeId.entries

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ChatSubHeader(
            title = stringResource(R.string.chats_theme_title),
            isOnline = isOnline,
            onBack = onBack
        )

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val isWide = maxWidth >= 600.dp
            val previewHeight = if (isWide) 240.dp else 210.dp

            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Live aspect-ratio-safe wallpaper preview matching current Light/Dark mode
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(previewHeight)
                        .clip(RoundedCornerShape(22.dp))
                        .border(
                            width = 1.dp,
                            color = if (ext.isDark) Color(0xFF2B2E3A) else Color(0xFFE2E6EF),
                            shape = RoundedCornerShape(22.dp)
                        )
                ) {
                    Image(
                        painter = painterResource(chatThemeDrawableRes(activeThemeId, ext.isDark)),
                        contentDescription = chatThemeLabel(activeThemeId),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (ext.isDark) Color(0xCC111218) else Color(0xE6FFFFFF),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(TelefamCrimsonBright),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = LucideIcons.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = chatThemeLabel(activeThemeId),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }

                // 2x2 responsive gallery grid (Crimson first & default)
                val rows = themes.chunked(2)
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { themeId ->
                            val selected = themeId == activeThemeId
                            val label = chatThemeLabel(themeId)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(if (isWide) 1.35f else 0.78f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) TelefamCrimsonBright else if (ext.isDark) Color(0xFF2B2E3A) else Color(0xFFDCE0EA),
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .clickable { onSelectTheme(themeId) }
                                    .testTag("chat_theme_option_${themeId.wire}")
                            ) {
                                Image(
                                    painter = painterResource(chatThemeDrawableRes(themeId, ext.isDark)),
                                    contentDescription = label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .background(Color.Black.copy(alpha = 0.56f))
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White
                                    )
                                }
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(10.dp)
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(TelefamCrimsonBright),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = LucideIcons.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
