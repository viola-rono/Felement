package com.telefam.company.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.telefam.company.core.AvatarPipeline
import com.telefam.company.ui.AvatarCatalog
import com.telefam.company.ui.AvatarPreset
import com.telefam.company.ui.TelefamUiState
import com.telefam.company.ui.UsernameStatus
import com.telefam.company.ui.components.LucideIcons
import com.telefam.company.ui.theme.LocalTelefamColors
import com.telefam.company.ui.theme.TelefamCrimsonBright
import com.telefam.company.ui.theme.VerifiedEmerald
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSetupScreen(
    state: TelefamUiState,
    onBack: () -> Unit,
    onSelectAvatarPreset: (String) -> Unit,
    onToggleAllAvatars: (Boolean) -> Unit,
    onApplyCroppedAvatar: (String, ByteArray) -> Unit,
    onFullNameChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onGenderChange: (String) -> Unit,
    onDobChange: (Int, Int, Int) -> Unit,
    onLocationChange: (String) -> Unit,
    onBioChange: (String) -> Unit,
    onSave: () -> Unit,
    onCycleTheme: () -> Unit
) {
    BackHandler { onBack() }

    val ext = LocalTelefamColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pendingCropBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showGenderSheet by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var photoError by remember { mutableStateOf<String?>(null) }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) { AvatarPipeline.decodeForCrop(context, uri) }
                res.onSuccess {
                    photoError = null
                    pendingCropBitmap = it
                }.onFailure {
                    photoError = "Invalid image file. Choose JPEG, PNG, or WebP."
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top navigation row matching Image 2
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("profile_back_button")
                ) {
                    Icon(
                        imageVector = LucideIcons.ChevronLeft,
                        contentDescription = stringResource(R.string.action_back),
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(26.dp)
                    )
                }
                IconButton(
                    onClick = onCycleTheme,
                    modifier = Modifier.testTag("profile_theme_toggle")
                ) {
                    Icon(
                        imageVector = if (ext.isDark) LucideIcons.Sun else LucideIcons.Moon,
                        contentDescription = "Toggle theme",
                        tint = if (ext.isDark) Color.White else TelefamCrimsonBright,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            // Scrollable setup form
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Dashed crimson circular avatar uploader matching Image 2
                Box(
                    modifier = Modifier
                        .size(128.dp)
                        .clickable {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        .testTag("upload_avatar_circle"),
                    contentAlignment = Alignment.Center
                ) {
                    val localPath = state.profile.avatarLocalPath
                    val selectedPreset = AvatarCatalog.presets.find { it.id == state.profile.avatarPresetId }

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = TelefamCrimsonBright,
                            style = Stroke(
                                width = 6f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f))
                            )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(114.dp)
                            .clip(CircleShape)
                            .background(if (ext.isDark) Color(0xFF1F0C0F) else Color(0xFFFDEEEF)),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            !localPath.isNullOrBlank() -> AsyncImage(
                                model = File(localPath),
                                contentDescription = stringResource(R.string.profile_upload_title),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            else -> Icon(
                                imageVector = LucideIcons.Camera,
                                contentDescription = stringResource(R.string.profile_upload_title),
                                tint = TelefamCrimsonBright,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }

                    // Bottom-right floating red + badge
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(TelefamCrimsonBright)
                            .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.Plus,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    // Keep lint happy if unused
                    @Suppress("UNUSED_EXPRESSION") selectedPreset
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.profile_upload_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.profile_upload_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.textSecondary,
                    textAlign = TextAlign.Center
                )
                photoError?.let {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Avatar Suggestions header matching Image 2
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = LucideIcons.Sparkle,
                            contentDescription = null,
                            tint = TelefamCrimsonBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.profile_avatar_suggestions),
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onToggleAllAvatars(true) }
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                            .testTag("see_all_avatars_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.profile_see_all),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            ),
                            color = TelefamCrimsonBright
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = LucideIcons.ChevronRight,
                            contentDescription = null,
                            tint = TelefamCrimsonBright,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(AvatarCatalog.presets.take(5), key = { it.id }) { preset ->
                        AvatarPresetTile(
                            preset = preset,
                            selected = state.profile.avatarLocalPath == null && state.profile.avatarPresetId == preset.id,
                            onClick = { onSelectAvatarPreset(preset.id) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Form fields matching Image 2
                ProfileTextFieldBlock(
                    icon = LucideIcons.User,
                    label = stringResource(R.string.profile_full_name),
                    value = state.profile.fullName,
                    placeholder = stringResource(R.string.profile_full_name_hint),
                    onValueChange = onFullNameChange,
                    errorText = state.formErrors["fullName"],
                    testTag = "profile_fullname_input"
                )
                Spacer(modifier = Modifier.height(14.dp))

                ProfileTextFieldBlock(
                    icon = LucideIcons.AtSign,
                    label = stringResource(R.string.profile_username),
                    value = state.profile.username,
                    placeholder = stringResource(R.string.profile_username_hint),
                    onValueChange = onUsernameChange,
                    errorText = state.formErrors["username"] ?: when (state.usernameStatus) {
                        UsernameStatus.TAKEN -> "Username is already taken."
                        UsernameStatus.INVALID -> "3–30 chars: letters, numbers, _ or ."
                        else -> null
                    },
                    testTag = "profile_username_input",
                    trailing = {
                        when (state.usernameStatus) {
                            UsernameStatus.AVAILABLE -> Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(VerifiedEmerald),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = LucideIcons.Check,
                                    contentDescription = "Available",
                                    tint = Color.Black,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            UsernameStatus.CHECKING -> CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = TelefamCrimsonBright,
                                modifier = Modifier.size(18.dp)
                            )
                            else -> Unit
                        }
                    }
                )
                Spacer(modifier = Modifier.height(14.dp))

                ProfileDropdownBlock(
                    icon = LucideIcons.Gender,
                    label = stringResource(R.string.profile_gender),
                    value = state.profile.gender.replace("_", " ").replaceFirstChar(Char::uppercase),
                    placeholder = stringResource(R.string.profile_gender_hint),
                    errorText = state.formErrors["gender"],
                    onClick = { showGenderSheet = true },
                    testTag = "profile_gender_dropdown"
                )
                Spacer(modifier = Modifier.height(14.dp))

                ProfileDropdownBlock(
                    icon = LucideIcons.Calendar,
                    label = stringResource(R.string.profile_dob),
                    value = state.profile.dateOfBirth,
                    placeholder = stringResource(R.string.profile_dob_hint),
                    errorText = state.dobError ?: state.formErrors["dob"],
                    onClick = { showDatePicker = true },
                    testTag = "profile_dob_dropdown"
                )
                Spacer(modifier = Modifier.height(14.dp))

                ProfileTextFieldBlock(
                    icon = LucideIcons.MapPin,
                    label = stringResource(R.string.profile_location),
                    value = state.profile.location,
                    placeholder = stringResource(R.string.profile_location_hint),
                    onValueChange = onLocationChange,
                    testTag = "profile_location_input"
                )
                Spacer(modifier = Modifier.height(14.dp))

                ProfileTextFieldBlock(
                    icon = LucideIcons.MessageSquare,
                    label = stringResource(R.string.profile_bio),
                    value = state.profile.bio,
                    placeholder = stringResource(R.string.profile_bio_hint),
                    onValueChange = onBioChange,
                    singleLine = false,
                    minHeightDp = 96,
                    testTag = "profile_bio_input"
                )

                if (!state.errorBanner.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    MaskedErrorInline(state.errorBanner, state.errorRef)
                }

                Spacer(modifier = Modifier.height(24.dp))
            }

            // Sticky bottom Save Changes CTA matching Image 2
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(TelefamCrimsonBright)
                        .clickable(enabled = !state.isLoading) { onSave() }
                        .testTag("save_profile_button"),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                    } else {
                        Text(
                            text = stringResource(R.string.profile_save_changes),
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 17.sp),
                            color = Color.White
                        )
                    }
                }
            }
        }
    }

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
                        .onFailure { photoError = "Could not process cropped photo." }
                }
            }
        )
    }

    if (showGenderSheet) {
        val options = listOf("male" to "Male", "female" to "Female", "non_binary" to "Non-binary", "prefer_not_to_say" to "Prefer not to say")
        ModalBottomSheet(
            onDismissRequest = { showGenderSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text(stringResource(R.string.profile_gender), style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(10.dp))
                options.forEach { (key, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onGenderChange(key)
                                showGenderSheet = false
                            }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                        if (state.profile.gender == key) {
                            Icon(LucideIcons.Check, null, tint = TelefamCrimsonBright, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { ms ->
                        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = ms }
                        onDobChange(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
                    }
                    showDatePicker = false
                }) { Text("OK", color = TelefamCrimsonBright) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (state.showAllAvatarsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { onToggleAllAvatars(false) },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
                Text(stringResource(R.string.profile_avatar_suggestions), style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(14.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    modifier = Modifier.height(240.dp)
                ) {
                    items(AvatarCatalog.presets, key = { it.id }) { preset ->
                        AvatarPresetTile(
                            preset = preset,
                            selected = state.profile.avatarLocalPath == null && state.profile.avatarPresetId == preset.id,
                            onClick = { onSelectAvatarPreset(preset.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AvatarPresetTile(preset: AvatarPreset, selected: Boolean, onClick: () -> Unit) {
    val previewPainter = if (LocalInspectionMode.current && preset.drawableRes != null) {
        painterResource(preset.drawableRes)
    } else null

    Box(
        modifier = Modifier
            .size(72.dp)
            .clickable { onClick() }
            .testTag("avatar_preset_${preset.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(preset.bgHex))
                .border(
                    width = if (selected) 2.2.dp else 1.dp,
                    color = if (selected) Color.White else Color.Transparent,
                    shape = RoundedCornerShape(16.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (preset.drawableRes != null) {
                AsyncImage(
                    model = preset.drawableRes,
                    contentDescription = preset.label,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = preset.initials,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White
                )
            }
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = LucideIcons.Check,
                    contentDescription = "Selected",
                    tint = Color.Black,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun ProfileTextFieldBlock(
    icon: ImageVector,
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    singleLine: Boolean = true,
    minHeightDp: Int = 54,
    errorText: String? = null,
    testTag: String,
    trailing: (@Composable () -> Unit)? = null
) {
    val ext = LocalTelefamColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = null, tint = TelefamCrimsonBright, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = label, style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp), color = MaterialTheme.colorScheme.onBackground)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(minHeightDp.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(ext.fieldFill)
                .border(
                    1.dp,
                    if (errorText != null) MaterialTheme.colorScheme.error else ext.fieldBorder,
                    RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 16.dp, vertical = if (singleLine) 0.dp else 14.dp),
            contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
        ) {
            Row(
                verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = singleLine,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(TelefamCrimsonBright),
                    modifier = Modifier
                        .weight(1f)
                        .testTag(testTag),
                    decorationBox = { inner ->
                        if (value.isEmpty()) {
                            Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = ext.textMuted)
                        }
                        inner()
                    }
                )
                if (trailing != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    trailing()
                }
            }
        }
        if (errorText != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(errorText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun ProfileDropdownBlock(
    icon: ImageVector,
    label: String,
    value: String,
    placeholder: String,
    errorText: String? = null,
    onClick: () -> Unit,
    testTag: String
) {
    val ext = LocalTelefamColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = null, tint = TelefamCrimsonBright, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = label, style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp), color = MaterialTheme.colorScheme.onBackground)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = ext.fieldFill,
            border = BorderStroke(1.dp, if (errorText != null) MaterialTheme.colorScheme.error else ext.fieldBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clickable { onClick() }
                .testTag(testTag)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = value.ifBlank { placeholder },
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                    color = if (value.isBlank()) ext.textMuted else MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = LucideIcons.ChevronDown,
                    contentDescription = null,
                    tint = ext.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (errorText != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(errorText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
        }
    }
}
