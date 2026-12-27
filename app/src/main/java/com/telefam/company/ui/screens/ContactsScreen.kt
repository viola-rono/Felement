package com.telefam.company.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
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
import com.telefam.company.data.ContactUser
import com.telefam.company.data.RelationshipState
import com.telefam.company.ui.AvatarCatalog
import com.telefam.company.ui.ContactsSort
import com.telefam.company.ui.ContactsTab
import com.telefam.company.ui.ContactsUiState
import com.telefam.company.ui.components.LucideIcons
import com.telefam.company.ui.theme.LocalTelefamColors
import com.telefam.company.ui.theme.TelefamCrimsonBright

private val FriendsEmerald = Color(0xFF19C358)
private val FollowCrimson = Color(0xFFF20028)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsScreen(
    contacts: ContactsUiState,
    isOnline: Boolean,
    onSelectTab: (ContactsTab) -> Unit,
    onQueryChange: (String) -> Unit,
    onSelectSort: (ContactsSort) -> Unit,
    onSelectRelationshipFilter: (RelationshipState?) -> Unit,
    onToggleFilterSheet: (Boolean) -> Unit,
    onToggleFollow: (ContactUser) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onRetryConnection: () -> Unit,
    onDismissError: () -> Unit,
    onOpenProfile: (ContactUser) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val ext = LocalTelefamColors.current
    val cardBg = if (ext.isDark) Color(0xFF131418) else Color(0xFFF3F5F9)
    val cardBorder = if (ext.isDark) Color(0xFF23252D) else Color(0xFFE1E5EE)
    val searchBg = if (ext.isDark) Color(0xFF16171C) else Color(0xFFF1F3F7)
    val textPrimary = MaterialTheme.colorScheme.onBackground

    var sortMenuExpanded by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val shouldLoadMore by remember(contacts.nextCursor, contacts.isLoadingMore, contacts.items.size) {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            contacts.nextCursor != null && !contacts.isLoadingMore && total > 0 && lastVisible >= total - 3
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) onLoadMore()
    }

    val filteredUsers = remember(contacts.items, contacts.relationshipFilter, contacts.tab, contacts.query, contacts.sort) {
        var list = contacts.items
        when (contacts.tab) {
            ContactsTab.FOLLOWERS -> list = list.filter {
                it.relationship == RelationshipState.FOLLOW_BACK || it.relationship == RelationshipState.FRIENDS
            }
            ContactsTab.FOLLOWING -> list = list.filter {
                it.relationship == RelationshipState.FOLLOWING || it.relationship == RelationshipState.FRIENDS
            }
            else -> Unit
        }
        contacts.relationshipFilter?.let { filter ->
            list = list.filter { it.relationship == filter }
        }
        val q = contacts.query.trim()
        if (q.isNotEmpty()) {
            list = list.filter {
                it.fullName.contains(q, ignoreCase = true) ||
                    it.username.contains(q, ignoreCase = true)
            }
        }
        when (contacts.sort) {
            ContactsSort.DEFAULT -> list
            ContactsSort.NEARBY -> list.sortedByDescending { it.nearbyScore }
            ContactsSort.NEWEST -> list.sortedByDescending { it.createdAtEpochSec }
            ContactsSort.NAME -> list.sortedBy { it.fullName.lowercase() }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 14.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        // 5 category filter cards matching Screenshot_20261226-161844
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val compactWidth = maxWidth < 380.dp
            val rowModifier = if (compactWidth) {
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            } else {
                Modifier.fillMaxWidth()
            }
            Row(
                modifier = rowModifier,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val cardMod = if (compactWidth) Modifier.width(74.dp) else Modifier.weight(1f)
                ContactsCategoryCard(
                    label = stringResource(R.string.contacts_all),
                    icon = LucideIcons.Users,
                    selected = contacts.tab == ContactsTab.ALL,
                    bg = cardBg,
                    border = cardBorder,
                    testTag = "contacts_tab_all",
                    modifier = cardMod,
                    onClick = { onSelectTab(ContactsTab.ALL) }
                )
                ContactsCategoryCard(
                    label = stringResource(R.string.contacts_followers),
                    icon = LucideIcons.Star,
                    selected = contacts.tab == ContactsTab.FOLLOWERS,
                    bg = cardBg,
                    border = cardBorder,
                    testTag = "contacts_tab_followers",
                    modifier = cardMod,
                    onClick = { onSelectTab(ContactsTab.FOLLOWERS) }
                )
                ContactsCategoryCard(
                    label = stringResource(R.string.contacts_following),
                    icon = LucideIcons.UserPlus,
                    selected = contacts.tab == ContactsTab.FOLLOWING,
                    bg = cardBg,
                    border = cardBorder,
                    testTag = "contacts_tab_following",
                    modifier = cardMod,
                    onClick = { onSelectTab(ContactsTab.FOLLOWING) }
                )
                ContactsCategoryCard(
                    label = stringResource(R.string.contacts_groups),
                    icon = LucideIcons.Users,
                    selected = contacts.tab == ContactsTab.GROUPS,
                    bg = cardBg,
                    border = cardBorder,
                    testTag = "contacts_tab_groups",
                    modifier = cardMod,
                    onClick = { onSelectTab(ContactsTab.GROUPS) }
                )
                ContactsCategoryCard(
                    label = stringResource(R.string.contacts_channels),
                    icon = LucideIcons.SendPlane,
                    selected = contacts.tab == ContactsTab.CHANNELS,
                    bg = cardBg,
                    border = cardBorder,
                    testTag = "contacts_tab_channels",
                    modifier = cardMod,
                    onClick = { onSelectTab(ContactsTab.CHANNELS) }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Search pill + circular filter/sliders button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(searchBg)
                    .border(1.dp, cardBorder, CircleShape)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = LucideIcons.Search,
                    contentDescription = stringResource(R.string.action_search),
                    tint = ext.textMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (contacts.query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.contacts_search_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = contacts.query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = textPrimary),
                        cursorBrush = SolidColor(TelefamCrimsonBright),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("contacts_search_input")
                    )
                }
                if (contacts.query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("contacts_search_clear")
                    ) {
                        Icon(
                            imageVector = LucideIcons.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = ext.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = searchBg,
                modifier = Modifier
                    .size(48.dp)
                    .border(
                        width = 1.dp,
                        color = if (contacts.relationshipFilter != null) TelefamCrimsonBright else cardBorder,
                        shape = CircleShape
                    )
                    .clip(CircleShape)
                    .clickable { onToggleFilterSheet(true) }
                    .testTag("contacts_filter_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = LucideIcons.SlidersHorizontal,
                        contentDescription = stringResource(R.string.contacts_filter_title),
                        tint = if (contacts.relationshipFilter != null) TelefamCrimsonBright else textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Offline "Connect internet" banner (still keeps cached contacts visible beneath)
        if (!isOnline) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (ext.isDark) Color(0xFF1F1618) else Color(0xFFFFF1F2))
                    .border(1.dp, TelefamCrimsonBright.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("contacts_offline_banner"),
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
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = textPrimary,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onRetryConnection,
                    modifier = Modifier.testTag("contacts_offline_retry")
                ) {
                    Text(
                        text = stringResource(R.string.contacts_retry),
                        color = TelefamCrimsonBright,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Rate-limit / masked error banner
        contacts.errorMessage?.let { msg ->
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (ext.isDark) Color(0xFF23181A) else Color(0xFFFFF1F2))
                    .border(1.dp, TelefamCrimsonBright.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("contacts_error_banner"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = LucideIcons.ShieldCheck,
                    contentDescription = null,
                    tint = TelefamCrimsonBright,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = textPrimary
                    )
                    contacts.errorRef?.takeIf { it.isNotBlank() }?.let { ref ->
                        Text(
                            text = ref,
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.textMuted
                        )
                    }
                }
                IconButton(onClick = onDismissError) {
                    Icon(
                        imageVector = LucideIcons.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = ext.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Groups and Channels tabs are pure native Coming Soon views
        if (contacts.tab == ContactsTab.GROUPS || contacts.tab == ContactsTab.CHANNELS) {
            val (icon, title) = if (contacts.tab == ContactsTab.GROUPS) {
                LucideIcons.Users to stringResource(R.string.contacts_groups)
            } else {
                LucideIcons.SendPlane to stringResource(R.string.contacts_channels)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.testTag("contacts_coming_soon")
                ) {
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
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.state_coming_soon),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.textSecondary
                    )
                }
            }
            return@Column
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Section Header + Sort Dropdown
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val sectionTitle = when (contacts.tab) {
                ContactsTab.FOLLOWERS -> stringResource(R.string.contacts_followers)
                ContactsTab.FOLLOWING -> stringResource(R.string.contacts_following)
                else -> stringResource(R.string.contacts_discover_people)
            }
            Text(
                text = sectionTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp),
                color = textPrimary,
                modifier = Modifier.weight(1f)
            )
            Box {
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { sortMenuExpanded = true }
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                        .testTag("contacts_sort_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${stringResource(R.string.contacts_sort_by)} ${sortLabel(contacts.sort)}",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        color = ext.textSecondary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = LucideIcons.ChevronDown,
                        contentDescription = stringResource(R.string.contacts_sort_by),
                        tint = ext.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                DropdownMenu(
                    expanded = sortMenuExpanded,
                    onDismissRequest = { sortMenuExpanded = false }
                ) {
                    ContactsSort.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(sortLabel(option)) },
                            onClick = {
                                sortMenuExpanded = false
                                onSelectSort(option)
                            },
                            modifier = Modifier.testTag("contacts_sort_${option.name.lowercase()}")
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        PullToRefreshBox(
            isRefreshing = contacts.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                contacts.isLoading && filteredUsers.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = TelefamCrimsonBright, modifier = Modifier.size(28.dp))
                    }
                }
                filteredUsers.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("contacts_empty_state"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = LucideIcons.Users,
                                    contentDescription = stringResource(R.string.contacts_empty_title),
                                    tint = TelefamCrimsonBright,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.contacts_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = textPrimary
                            )
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(top = 6.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("contacts_list")
                    ) {
                        items(filteredUsers, key = { it.id }) { user ->
                            ContactUserRow(
                                user = user,
                                isMutating = user.id in contacts.pendingUserIds,
                                onOpenProfile = { onOpenProfile(user) },
                                onActionClick = { onToggleFollow(user) }
                            )
                        }
                        if (contacts.isLoadingMore) {
                            item(key = "loading_more") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = TelefamCrimsonBright,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        } else if (contacts.nextCursor != null) {
                            item(key = "load_more_btn") {
                                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    TextButton(
                                        onClick = onLoadMore,
                                        modifier = Modifier.testTag("contacts_load_more")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.contacts_load_more),
                                            color = TelefamCrimsonBright
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (contacts.showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { onToggleFilterSheet(false) },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = stringResource(R.string.contacts_filter_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = textPrimary
                )
                Spacer(modifier = Modifier.height(14.dp))
                val filters = listOf<Pair<RelationshipState?, String>>(
                    null to stringResource(R.string.contacts_show_all),
                    RelationshipState.FRIENDS to stringResource(R.string.contacts_friends),
                    RelationshipState.FOLLOW_BACK to stringResource(R.string.contacts_follow_back),
                    RelationshipState.FOLLOWING to stringResource(R.string.contacts_following_btn),
                    RelationshipState.NONE to stringResource(R.string.contacts_follow)
                )
                filters.forEach { (rel, label) ->
                    val active = contacts.relationshipFilter == rel
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .clickable {
                                onSelectRelationshipFilter(rel)
                                onToggleFilterSheet(false)
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("contacts_filter_${rel?.name?.lowercase() ?: "all"}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (active) TelefamCrimsonBright else textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (active) {
                            Icon(
                                imageVector = LucideIcons.Check,
                                contentDescription = null,
                                tint = TelefamCrimsonBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactsCategoryCard(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    bg: Color,
    border: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val ext = LocalTelefamColors.current
    val shape = RoundedCornerShape(16.dp)
    val contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onBackground
    Surface(
        shape = shape,
        color = if (selected) FollowCrimson else bg,
        modifier = modifier
            .heightIn(min = 66.dp)
            .border(
                width = if (selected) 0.dp else 1.dp,
                color = if (selected) Color.Transparent else border,
                shape = shape
            )
            .clip(shape)
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = 11.sp
                ),
                color = if (selected) Color.White else ext.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ContactUserRow(
    user: ContactUser,
    isMutating: Boolean,
    onOpenProfile: () -> Unit,
    onActionClick: () -> Unit
) {
    val ext = LocalTelefamColors.current
    val preset = AvatarCatalog.presets.find { it.id == user.avatarPresetId }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .testTag("contact_row_${user.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable { onOpenProfile() }
                .padding(vertical = 4.dp, horizontal = 2.dp)
                .testTag("contact_open_profile_${user.id}"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(preset?.bgHex ?: 0xFFDC142B)),
                contentAlignment = Alignment.Center
            ) {
                if (preset?.drawableRes != null) {
                    val pv = if (LocalInspectionMode.current) painterResource(preset.drawableRes) else null
                    AsyncImage(
                        model = preset.drawableRes,
                        contentDescription = user.fullName,
                        placeholder = pv,
                        error = pv,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = user.fullName.take(1).ifBlank { "T" }.uppercase(),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = user.fullName,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "@${user.username}",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = ext.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        val (bgColor, fgColor, borderCol, iconVec, textRes) = when (user.relationship) {
            RelationshipState.FRIENDS -> ActionStyle(
                FriendsEmerald, Color.White, Color.Transparent, LucideIcons.UserCheck, R.string.contacts_friends
            )
            RelationshipState.FOLLOW_BACK -> ActionStyle(
                FollowCrimson, Color.White, Color.Transparent, LucideIcons.UserPlus, R.string.contacts_follow_back
            )
            RelationshipState.FOLLOWING -> ActionStyle(
                if (ext.isDark) Color(0xFF1A1B20) else Color(0xFFF3F5F9),
                MaterialTheme.colorScheme.onBackground,
                if (ext.isDark) Color(0xFF343640) else Color(0xFFD5DAE3),
                LucideIcons.Check,
                R.string.contacts_following_btn
            )
            RelationshipState.NONE -> ActionStyle(
                FollowCrimson, Color.White, Color.Transparent, LucideIcons.UserPlus, R.string.contacts_follow
            )
        }

        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(14.dp))
                .background(bgColor)
                .border(if (borderCol != Color.Transparent) 1.dp else 0.dp, borderCol, RoundedCornerShape(14.dp))
                .clickable(enabled = !isMutating) { onActionClick() }
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .testTag("contact_action_${user.id}"),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = iconVec,
                    contentDescription = stringResource(textRes),
                    tint = fgColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(textRes),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                    color = fgColor,
                    maxLines = 1
                )
            }
        }
    }
}

private data class ActionStyle(
    val bg: Color,
    val fg: Color,
    val border: Color,
    val icon: ImageVector,
    val labelRes: Int
)

@Composable
private fun sortLabel(sort: ContactsSort): String = when (sort) {
    ContactsSort.DEFAULT -> stringResource(R.string.contacts_sort_default)
    ContactsSort.NEARBY -> stringResource(R.string.contacts_sort_nearby)
    ContactsSort.NEWEST -> stringResource(R.string.contacts_sort_newest)
    ContactsSort.NAME -> stringResource(R.string.contacts_sort_name)
}
