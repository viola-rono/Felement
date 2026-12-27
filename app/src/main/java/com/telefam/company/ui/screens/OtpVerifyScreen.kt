package com.telefam.company.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.telefam.company.ui.TelefamUiState
import com.telefam.company.ui.components.LucideIcons
import com.telefam.company.ui.components.TelefamWaveBackdrop
import com.telefam.company.ui.theme.LocalTelefamColors
import com.telefam.company.ui.theme.TelefamCrimson
import com.telefam.company.ui.theme.TelefamCrimsonBright
import com.telefam.company.ui.theme.TelefamCrimsonDeep
import kotlin.math.roundToInt

@Composable
fun OtpVerifyScreen(
    state: TelefamUiState,
    onOtpChange: (String) -> Unit,
    onVerify: () -> Unit,
    onResend: () -> Unit,
    onChangePhone: () -> Unit,
    onCycleTheme: () -> Unit
) {
    BackHandler { onChangePhone() }

    val ext = LocalTelefamColors.current
    val focusRequester = remember { FocusRequester() }
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }
    LaunchedEffect(state.otpShakeTrigger) {
        if (state.otpShakeTrigger > 0) {
            listOf(-18f, 18f, -12f, 12f, -6f, 0f).forEach { target ->
                shakeOffset.animateTo(target, spring(dampingRatio = 0.5f, stiffness = 900f))
            }
        }
    }

    val timerText = remember(state.resendSecondsLeft) {
        val m = state.resendSecondsLeft / 60
        val s = state.resendSecondsLeft % 60
        "%02d:%02d".format(m, s)
    }

    TelefamWaveBackdrop(showFlightPath = false) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
        ) {
            IconButton(
                onClick = onCycleTheme,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 8.dp)
            ) {
                Icon(
                    imageVector = if (ext.isDark) LucideIcons.Sun else LucideIcons.Moon,
                    contentDescription = "Toggle theme",
                    tint = if (ext.isDark) Color.White else TelefamCrimson,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .widthIn(max = 460.dp)
                    .align(Alignment.TopCenter),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(38.dp))
                TelefamBrandHeader()
                Spacer(modifier = Modifier.height(26.dp))

                Text(
                    text = stringResource(R.string.otp_sent_to),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.5.sp),
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = state.otpChallenge?.displayPhone ?: "${state.selectedCountry.dialCode} ${state.phoneInput}",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 23.sp
                    ),
                    color = TelefamCrimsonBright,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(22.dp))

                // 6-box masked OTP input backed by single hidden BasicTextField for flawless paste/backspace
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                        .clickable { runCatching { focusRequester.requestFocus() } },
                    contentAlignment = Alignment.Center
                ) {
                    BasicTextField(
                        value = state.otpCode,
                        onValueChange = onOtpChange,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier
                            .size(1.dp)
                            .alpha(0f)
                            .focusRequester(focusRequester)
                            .testTag("otp_hidden_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        repeat(6) { idx ->
                            val filled = idx < state.otpCode.length
                            val active = idx == state.otpCode.length
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(60.dp)
                                    .shadow(if (ext.isDark) 0.dp else 3.dp, RoundedCornerShape(14.dp))
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (ext.isDark) ext.fieldFill else Color(0xFFF3F5FA))
                                    .border(
                                        width = if (active) 1.8.dp else 1.2.dp,
                                        color = if (active) TelefamCrimsonBright else ext.fieldBorder,
                                        shape = RoundedCornerShape(14.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (filled) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.onBackground)
                                    )
                                }
                            }
                        }
                    }
                }

                if (!state.errorBanner.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    MaskedErrorInline(state.errorBanner, state.errorRef)
                }

                Spacer(modifier = Modifier.height(26.dp))

                // Gradient crimson Verify OTP pill button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .shadow(10.dp, RoundedCornerShape(28.dp), ambientColor = TelefamCrimson, spotColor = TelefamCrimson)
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(TelefamCrimsonDeep, TelefamCrimsonBright, TelefamCrimsonDeep)
                            )
                        )
                        .clickable(enabled = !state.isLoading) { onVerify() }
                        .testTag("verify_otp_button"),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.otp_verify),
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 18.sp),
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Icon(
                                imageVector = LucideIcons.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Server-controlled 2-resends-per-hour timer row
                if (state.resendSecondsLeft > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${stringResource(R.string.otp_resend_in)} ",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = timerText,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = TelefamCrimsonBright,
                            modifier = Modifier.testTag("otp_resend_timer")
                        )
                    }
                } else if (state.remainingResends > 0) {
                    Text(
                        text = stringResource(R.string.otp_resend_now),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TelefamCrimsonBright,
                        modifier = Modifier
                            .clickable { onResend() }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("otp_resend_button")
                    )
                } else {
                    Text(
                        text = stringResource(R.string.otp_rate_limited),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                OrDivider()
                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onChangePhone() }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("change_phone_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = LucideIcons.RefreshCw,
                        contentDescription = null,
                        tint = TelefamCrimsonBright,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.otp_change_phone),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TelefamCrimsonBright
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.ShieldCheck,
                        contentDescription = null,
                        tint = TelefamCrimsonBright,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.otp_security_note),
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.82f)
                    )
                }

                Spacer(modifier = Modifier.height(110.dp))
            }
        }
    }
}
