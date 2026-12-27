package com.telefam.company.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.telefam.company.core.TelefamCore
import com.telefam.company.data.ReportReason
import com.telefam.company.data.UserSuggestion
import com.telefam.company.ui.AvatarCatalog
import com.telefam.company.ui.ReportDraftState
import com.telefam.company.ui.ReportStep
import com.telefam.company.ui.components.LucideIcons
import com.telefam.company.ui.theme.LocalTelefamColors
import com.telefam.company.ui.theme.TelefamCrimsonBright

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportAccountSheet(
    draft: ReportDraftState,
    onDismiss: () -> Unit,
    onSelectReason: (ReportReason) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectImpersonatedUsername: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onNextStep: () -> Unit,
    onPrevStep: () -> Unit,
    onSubmit: () -> Unit
) {
    val ext = LocalTelefamColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val cardBorder = if (ext.isDark) Color(0xFF2B2D38) else Color(0xFFE0E4EC)
    val cardBg = if (ext.isDark) Color(0xFF16171D) else Color(0xFFF6F7FA)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("report_account_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp)
        ) {
            // Header row with optional Back arrow and step indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (draft.step != ReportStep.REASON && draft.step != ReportStep.DONE) {
                    IconButton(
                        onClick = onPrevStep,
                        modifier = Modifier.testTag("report_prev_step_button")
                    ) {
                        Icon(
                            imageVector = LucideIcons.ChevronLeft,
                            contentDescription = stringResource(R.string.action_back),
                            tint = textPrimary
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.report_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = textPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("report_close_button")) {
                    Icon(
                        imageVector = LucideIcons.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = ext.textSecondary
                    )
                }
            }

            if (draft.step != ReportStep.DONE) {
                val totalSteps = if (draft.selectedReason == ReportReason.IMPERSONATION) 4 else 3
                val currentIdx = when (draft.step) {
                    ReportStep.REASON -> 1
                    ReportStep.IMPERSONATION -> 2
                    ReportStep.NOTE -> if (draft.selectedReason == ReportReason.IMPERSONATION) 3 else 2
                    ReportStep.REVIEW -> totalSteps
                    ReportStep.DONE -> totalSteps
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (i in 1..totalSteps) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(if (i <= currentIdx) TelefamCrimsonBright else cardBorder)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            if (!draft.errorMessage.isNullOrBlank()) {
                Text(
                    text = if (draft.errorRef.isNullOrBlank()) draft.errorMessage else "${draft.errorMessage} (${draft.errorRef})",
                    style = MaterialTheme.typography.bodySmall,
                    color = TelefamCrimsonBright,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .testTag("report_error_text")
                )
            }

            when (draft.step) {
                ReportStep.REASON -> {
                    Text(
                        text = stringResource(R.string.report_step_reason),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = textPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ReportReason.entries.forEach { reason ->
                        val selected = draft.selectedReason == reason
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .heightIn(min = 50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) TelefamCrimsonBright.copy(alpha = 0.12f) else cardBg)
                                .border(
                                    width = 1.dp,
                                    color = if (selected) TelefamCrimsonBright else cardBorder,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onSelectReason(reason) }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("report_reason_${reason.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = reasonLabel(reason),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                Icon(
                                    imageVector = LucideIcons.Check,
                                    contentDescription = null,
                                    tint = TelefamCrimsonBright,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onNextStep,
                        enabled = draft.selectedReason != null,
                        colors = ButtonDefaults.buttonColors(containerColor = TelefamCrimsonBright),
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("report_next_button")
                    ) {
                        Text(stringResource(R.string.report_next), color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }

                ReportStep.IMPERSONATION -> {
                    Text(
                        text = stringResource(R.string.report_step_impersonation),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = textPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(cardBg)
                            .border(1.dp, cardBorder, CircleShape)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = LucideIcons.Search,
                            contentDescription = stringResource(R.string.action_search),
                            tint = ext.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (draft.searchQuery.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.report_search_user_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ext.textMuted
                                )
                            }
                            BasicTextField(
                                value = draft.searchQuery,
                                onValueChange = onSearchQueryChange,
                                singleLine = true,
                                cursorBrush = SolidColor(TelefamCrimsonBright),
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = textPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("report_impersonation_search_input")
                            )
                        }
                        if (draft.isSearchingUsers) {
                            CircularProgressIndicator(
                                color = TelefamCrimsonBright,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    val manualClean = draft.searchQuery.trim().removePrefix("@").lowercase()
                    val canUseManual = TelefamCore.isValidUsername(manualClean) &&
                        manualClean != draft.targetUsername.lowercase() &&
                        draft.suggestions.none { it.username.equals(manualClean, ignoreCase = true) }

                    if (canUseManual) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(TelefamCrimsonBright.copy(alpha = 0.08f))
                                .border(1.dp, TelefamCrimsonBright, RoundedCornerShape(12.dp))
                                .clickable { onSelectImpersonatedUsername(manualClean) }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("report_use_manual_handle"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${stringResource(R.string.report_use_handle)} @$manualClean",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = TelefamCrimsonBright,
                                modifier = Modifier.weight(1f)
                            )
                            if (draft.selectedImpersonatedUsername.equals(manualClean, ignoreCase = true)) {
                                Icon(
                                    imageVector = LucideIcons.Check,
                                    contentDescription = null,
                                    tint = TelefamCrimsonBright,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (draft.suggestions.isEmpty() && !canUseManual && !draft.isSearchingUsers) {
                        Text(
                            text = stringResource(R.string.report_no_matches),
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.textSecondary,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp)
                                .testTag("report_impersonation_list"),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(draft.suggestions, key = { it.username }) { user ->
                                SuggestionRow(
                                    user = user,
                                    selected = draft.selectedImpersonatedUsername.equals(user.username, ignoreCase = true),
                                    cardBg = cardBg,
                                    cardBorder = cardBorder,
                                    onClick = { onSelectImpersonatedUsername(user.username) }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onNextStep,
                        enabled = !draft.selectedImpersonatedUsername.isNullOrBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = TelefamCrimsonBright),
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("report_next_button")
                    ) {
                        Text(stringResource(R.string.report_next), color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }

                ReportStep.NOTE -> {
                    Text(
                        text = stringResource(R.string.report_step_note),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = textPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = draft.note,
                        onValueChange = { onNoteChange(it.take(TelefamCore.REPORT_NOTE_MAX_LEN)) },
                        placeholder = { Text(stringResource(R.string.report_note_hint)) },
                        minLines = 3,
                        maxLines = 5,
                        supportingText = {
                            Text("${draft.note.length}/${TelefamCore.REPORT_NOTE_MAX_LEN}")
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("report_note_input")
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onNextStep,
                        colors = ButtonDefaults.buttonColors(containerColor = TelefamCrimsonBright),
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("report_next_button")
                    ) {
                        Text(stringResource(R.string.report_next), color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }

                ReportStep.REVIEW -> {
                    Text(
                        text = stringResource(R.string.report_step_review),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = textPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(cardBg)
                            .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("@${draft.targetUsername}", fontWeight = FontWeight.Bold, color = textPrimary)
                        draft.selectedReason?.let {
                            Text(reasonLabel(it), color = ext.textSecondary, fontSize = 14.sp)
                        }
                        if (!draft.selectedImpersonatedUsername.isNullOrBlank()) {
                            Text(
                                "${stringResource(R.string.report_selected_prefix)}: @${draft.selectedImpersonatedUsername}",
                                color = TelefamCrimsonBright,
                                fontSize = 14.sp
                            )
                        }
                        if (draft.note.isNotBlank()) {
                            Text(draft.note, color = textPrimary, fontSize = 14.sp)
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onSubmit,
                        enabled = !draft.isSubmitting,
                        colors = ButtonDefaults.buttonColors(containerColor = TelefamCrimsonBright),
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("report_submit_button")
                    ) {
                        if (draft.isSubmitting) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Text(stringResource(R.string.report_submit), color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                ReportStep.DONE -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp)
                            .testTag("report_done_state"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF19C358).copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = LucideIcons.Check,
                                contentDescription = null,
                                tint = Color(0xFF19C358),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.report_done_title),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = textPrimary
                        )
                        if (!draft.confirmationRef.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = draft.confirmationRef,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ext.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("report_done_button")
                        ) {
                            Text(stringResource(R.string.report_done))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SuggestionRow(
    user: UserSuggestion,
    selected: Boolean,
    cardBg: Color,
    cardBorder: Color,
    onClick: () -> Unit
) {
    val ext = LocalTelefamColors.current
    val preset = AvatarCatalog.presets.find { it.id == user.avatarPresetId }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) TelefamCrimsonBright.copy(alpha = 0.12f) else cardBg)
            .border(1.dp, if (selected) TelefamCrimsonBright else cardBorder, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("report_suggestion_${user.username}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color(preset?.bgHex ?: 0xFFDC142B)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = user.fullName.take(1).ifBlank { "T" }.uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = user.fullName,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "@${user.username}",
                style = MaterialTheme.typography.bodySmall,
                color = ext.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (selected) {
            Icon(
                imageVector = LucideIcons.Check,
                contentDescription = null,
                tint = TelefamCrimsonBright,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun reasonLabel(reason: ReportReason): String = when (reason) {
    ReportReason.IMPERSONATION -> stringResource(R.string.report_reason_impersonation)
    ReportReason.SPAM -> stringResource(R.string.report_reason_spam)
    ReportReason.HARASSMENT -> stringResource(R.string.report_reason_harassment)
    ReportReason.INAPPROPRIATE -> stringResource(R.string.report_reason_inappropriate)
    ReportReason.SCAM -> stringResource(R.string.report_reason_scam)
    ReportReason.OTHER -> stringResource(R.string.report_reason_other)
}
