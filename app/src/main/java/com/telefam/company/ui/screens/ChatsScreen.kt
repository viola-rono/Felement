package com.telefam.company.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.telefam.company.core.ChatThemeId
import com.telefam.company.ui.components.LucideIcons
import com.telefam.company.ui.theme.LocalTelefamColors
import com.telefam.company.ui.theme.TelefamCrimsonBright

fun chatThemeDrawableRes(themeId: ChatThemeId, isDark: Boolean): Int = when (themeId) {
    ChatThemeId.CRIMSON -> if (isDark) R.drawable.chat_bg_crimson_dark else R.drawable.chat_bg_crimson_light
    ChatThemeId.MAGENTA -> if (isDark) R.drawable.chat_bg_magenta_dark else R.drawable.chat_bg_magenta_light
    ChatThemeId.AMBER -> if (isDark) R.drawable.chat_bg_amber_dark else R.drawable.chat_bg_amber_light
    ChatThemeId.INDIGO -> if (isDark) R.drawable.chat_bg_indigo_dark else R.drawable.chat_bg_indigo_light
}

@Composable
fun chatThemeLabel(themeId: ChatThemeId): String = when (themeId) {
    ChatThemeId.CRIMSON -> stringResource(R.string.chats_theme_crimson)
    ChatThemeId.MAGENTA -> stringResource(R.string.chats_theme_magenta)
    ChatThemeId.AMBER -> stringResource(R.string.chats_theme_amber)
    ChatThemeId.INDIGO -> stringResource(R.string.chats_theme_indigo)
}

@Composable
fun ChatsScreen(
    activeThemeId: ChatThemeId,
    isOnline: Boolean,
    onOpenSearch: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenRequests: () -> Unit,
    onOpenTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalTelefamColors.current
    val bgColor = if (ext.isDark) Color(0xFF0A0A0C) else Color(0xFFFFFFFF)
    val headerBg = if (ext.isDark) Color(0xFF101114) else Color(0xFFFFFFFF)
    val iconColor = if (ext.isDark) Color.White else MaterialTheme.colorScheme.onBackground
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        // Reference-matched Chats header: bold Telefam title, Search, and 3-dots menu
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerBg)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = 18.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = iconColor
            )
            if (!isOnline) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = LucideIcons.WifiOff,
                    contentDescription = stringResource(R.string.offline_title),
                    tint = ext.textMuted,
                    modifier = Modifier
                        .size(16.dp)
                        .testTag("chats_offline_icon")
                )
            }
            Spacer(modifier = Modifier.weight(1f))

            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier.testTag("chats_search_button")
            ) {
                Icon(
                    imageVector = LucideIcons.Search,
                    contentDescription = stringResource(R.string.action_search),
                    tint = iconColor,
                    modifier = Modifier.size(23.dp)
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("chats_more_button")
                ) {
                    Icon(
                        imageVector = LucideIcons.MoreVertical,
                        contentDescription = stringResource(R.string.profile_more_options),
                        tint = iconColor,
                        modifier = Modifier.size(23.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.chats_menu_privacy)) },
                        leadingIcon = {
                            Icon(
                                imageVector = LucideIcons.Shield,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onOpenPrivacy()
                        },
                        modifier = Modifier.testTag("chats_menu_privacy")
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.chats_menu_requests)) },
                        leadingIcon = {
                            Icon(
                                imageVector = LucideIcons.Inbox,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onOpenRequests()
                        },
                        modifier = Modifier.testTag("chats_menu_requests")
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.chats_menu_theme)) },
                        leadingIcon = {
                            Icon(
                                imageVector = LucideIcons.Palette,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onOpenTheme()
                        },
                        modifier = Modifier.testTag("chats_menu_theme")
                    )
                }
            }
        }

        // Full-screen Coming soon placeholder over the selected adaptive wallpaper
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("chats_coming_soon_body"),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(chatThemeDrawableRes(activeThemeId, ext.isDark)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (ext.isDark) Color.Black.copy(alpha = 0.62f)
                        else Color.White.copy(alpha = 0.78f)
                    )
            )
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = if (ext.isDark) Color(0xCC14151B) else Color(0xE6FFFFFF),
                tonalElevation = 2.dp,
                modifier = Modifier.padding(horizontal = 32.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 36.dp, vertical = 28.dp)
                        .clickable(enabled = false) {},
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(TelefamCrimsonBright.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.MessageCircle,
                            contentDescription = stringResource(R.string.nav_chats),
                            tint = TelefamCrimsonBright,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.nav_chats),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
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
}
