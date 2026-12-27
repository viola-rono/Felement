package com.telefam.company.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.telefam.company.core.CountryCatalog
import com.telefam.company.core.CountryItem
import com.telefam.company.ui.TelefamUiState
import com.telefam.company.ui.components.GoogleLogoIcon
import com.telefam.company.ui.components.LucideIcons
import com.telefam.company.ui.components.TelefamLogoBadge
import com.telefam.company.ui.components.TelefamWaveBackdrop
import com.telefam.company.ui.theme.LocalTelefamColors
import com.telefam.company.ui.theme.TelefamCrimson
import com.telefam.company.ui.theme.TelefamCrimsonBright
import com.telefam.company.ui.theme.TelefamCrimsonDeep
import com.telefam.company.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneAuthScreen(
    state: TelefamUiState,
    onPhoneChange: (String) -> Unit,
    onSendOtp: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onOpenCountryPicker: (Boolean) -> Unit,
    onCountryQueryChange: (String) -> Unit,
    onSelectCountry: (CountryItem) -> Unit,
    onCycleTheme: () -> Unit
) {
    val ext = LocalTelefamColors.current
    val scroll = rememberScrollState()

    TelefamWaveBackdrop(showFlightPath = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
        ) {
            // Subtle theme toggle in top-right safe area
            IconButton(
                onClick = onCycleTheme,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 8.dp)
                    .testTag("theme_toggle_button")
            ) {
                Icon(
                    imageVector = if (ext.isDark) LucideIcons.Sun else LucideIcons.Moon,
                    contentDescription = "Theme mode: ${state.themeMode.name}",
                    tint = if (ext.isDark) Color.White else TelefamCrimson,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll)
                    .padding(horizontal = 20.dp)
                    .widthIn(max = 460.dp)
                    .align(Alignment.TopCenter),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(38.dp))
                TelefamBrandHeader()
                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = stringResource(R.string.auth_headline),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        lineHeight = 24.sp
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(TelefamCrimsonBright)
                )
                Spacer(modifier = Modifier.height(18.dp))

                // Card matching Image 1 Left
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = ext.cardSurface.copy(alpha = if (ext.isDark) 0.94f else 0.97f),
                    shadowElevation = if (ext.isDark) 0.dp else 14.dp,
                    border = if (ext.isDark) BorderStroke(1.dp, ext.fieldBorder) else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(listOf(TelefamCrimsonBright, TelefamCrimsonDeep))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = LucideIcons.Phone,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.auth_enter_phone),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.auth_phone_subtitle),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                                    color = ext.textSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Country picker + Phone input row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = ext.fieldFill,
                                border = BorderStroke(1.dp, ext.fieldBorder),
                                modifier = Modifier
                                    .height(52.dp)
                                    .clickable { onOpenCountryPicker(true) }
                                    .testTag("country_picker_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = state.selectedCountry.flagEmoji,
                                        fontSize = 20.sp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = state.selectedCountry.dialCode,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = LucideIcons.ChevronDown,
                                        contentDescription = stringResource(R.string.country_picker_title),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(26.dp))
                                    .background(ext.fieldFill)
                                    .border(1.dp, ext.fieldBorder, RoundedCornerShape(26.dp))
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.User,
                                        contentDescription = null,
                                        tint = ext.textMuted,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    BasicTextField(
                                        value = state.phoneInput,
                                        onValueChange = onPhoneChange,
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(TelefamCrimson),
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Phone,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(onDone = { onSendOtp() }),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("phone_number_input"),
                                        decorationBox = { inner ->
                                            if (state.phoneInput.isEmpty()) {
                                                Text(
                                                    text = stringResource(R.string.auth_phone_hint),
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = ext.textMuted
                                                )
                                            }
                                            inner()
                                        }
                                    )
                                }
                            }
                        }

                        if (!state.errorBanner.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            MaskedErrorInline(state.errorBanner, state.errorRef)
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Gradient crimson Send OTP pill
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .shadow(10.dp, RoundedCornerShape(28.dp), ambientColor = TelefamCrimson, spotColor = TelefamCrimson)
                                .clip(RoundedCornerShape(28.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(TelefamCrimsonDeep, TelefamCrimsonBright, TelefamCrimsonDeep)
                                    )
                                )
                                .clickable(enabled = !state.isLoading) { onSendOtp() }
                                .testTag("send_otp_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (state.isLoading) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = stringResource(R.string.auth_send_otp),
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 18.sp),
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Icon(
                                        imageVector = LucideIcons.SendPlane,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        OrDivider()
                        Spacer(modifier = Modifier.height(14.dp))

                        // Real Google logo outlined pill button
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = if (ext.isDark) ext.fieldFill else Color.White,
                            border = BorderStroke(1.3.dp, TelefamCrimsonBright),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .clickable(enabled = !state.isLoading) { onGoogleSignIn() }
                                .testTag("google_sign_in_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                GoogleLogoIcon(size = 22.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = stringResource(R.string.auth_continue_google),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 16.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(104.dp))
            }
        }
    }

    if (state.showCountryPicker) {
        CountryPickerSheet(
            query = state.countryQuery,
            selectedIso = state.selectedCountry.isoCode,
            onQueryChange = onCountryQueryChange,
            onSelect = onSelectCountry,
            onDismiss = { onOpenCountryPicker(false) }
        )
    }
}

@Composable
fun TelefamBrandHeader() {
    val ext = LocalTelefamColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        TelefamLogoBadge(size = 86.dp)
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.ExtraBold)) {
                    append("Tele")
                }
                withStyle(SpanStyle(color = TelefamCrimsonBright, fontWeight = FontWeight.ExtraBold)) {
                    append("fam")
                }
            },
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 42.sp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .height(1.5.dp)
                    .background(TelefamCrimsonBright)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.tagline_connect),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                ),
                color = ext.textSecondary
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .height(1.5.dp)
                    .background(TelefamCrimsonBright)
            )
        }
    }
}

@Composable
fun OrDivider() {
    val ext = LocalTelefamColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = ext.divider)
        Text(
            text = stringResource(R.string.auth_or),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = ext.textSecondary,
            modifier = Modifier.padding(horizontal = 14.dp)
        )
        HorizontalDivider(modifier = Modifier.weight(1f), color = ext.divider)
    }
}

@Composable
fun MaskedErrorInline(message: String, refCode: String?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f)
        )
        if (!refCode.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = refCode,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CountryPickerSheet(
    query: String,
    selectedIso: String,
    onQueryChange: (String) -> Unit,
    onSelect: (CountryItem) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalTelefamColors.current
    val results = remember(query) { CountryCatalog.search(query) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp)
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = stringResource(R.string.country_picker_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ext.fieldFill)
                    .border(1.dp, ext.fieldBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = LucideIcons.Search,
                        contentDescription = null,
                        tint = ext.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(TelefamCrimson),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("country_search_input"),
                        decorationBox = { inner ->
                            if (query.isEmpty()) {
                                Text(
                                    stringResource(R.string.country_search_hint),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = ext.textMuted
                                )
                            }
                            inner()
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(results, key = { it.isoCode }) { item ->
                    val isSelected = item.isoCode == selectedIso
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .clickable { onSelect(item) }
                            .padding(horizontal = 12.dp)
                            .testTag("country_item_${item.isoCode}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(item.flagEmoji, fontSize = 22.sp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = item.dialCode,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isSelected) TelefamCrimsonBright else ext.textSecondary
                        )
                    }
                }
            }
        }
    }
}
