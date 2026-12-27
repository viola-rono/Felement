package com.telefam.company.forrum.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.telefam.company.ui.TelefamScreen
import com.telefam.company.ui.TelefamViewModel
import com.telefam.company.ui.components.OfflineOverlay
import com.telefam.company.ui.screens.OtpVerifyScreen
import com.telefam.company.ui.screens.PhoneAuthScreen
import com.telefam.company.ui.screens.ProfileSetupScreen
import com.telefam.company.ui.screens.TelefamHomeScreen
import com.telefam.company.ui.theme.TelefamTheme

class MainActivity : ComponentActivity() {
    private val viewModel: TelefamViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val initialDeepLink = intent?.dataString
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            LaunchedEffect(initialDeepLink) {
                if (!initialDeepLink.isNullOrBlank()) {
                    viewModel.handleIncomingDeepLink(initialDeepLink)
                }
            }
            TelefamTheme(themeMode = state.themeMode) {
                TelefamAppRoot(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.handleIncomingDeepLink(intent.dataString)
    }
}

@Composable
private fun TelefamAppRoot(viewModel: TelefamViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Check & rotate refresh token seamlessly whenever user returns to the app
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onAppForegrounded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = state.screen,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "telefam_nav"
        ) { screen ->
            when (screen) {
                TelefamScreen.PHONE_AUTH -> PhoneAuthScreen(
                    state = state,
                    onPhoneChange = viewModel::updatePhoneInput,
                    onSendOtp = viewModel::sendOtp,
                    onGoogleSignIn = { viewModel.signInWithGoogle(context) },
                    onOpenCountryPicker = viewModel::openCountryPicker,
                    onCountryQueryChange = viewModel::updateCountryQuery,
                    onSelectCountry = viewModel::selectCountry,
                    onCycleTheme = viewModel::cycleThemeMode
                )

                TelefamScreen.OTP_VERIFY -> OtpVerifyScreen(
                    state = state,
                    onOtpChange = viewModel::updateOtpCode,
                    onVerify = viewModel::verifyOtp,
                    onResend = viewModel::resendOtp,
                    onChangePhone = viewModel::backToPhoneAuth,
                    onCycleTheme = viewModel::cycleThemeMode
                )

                TelefamScreen.PROFILE_SETUP -> ProfileSetupScreen(
                    state = state,
                    onBack = viewModel::backFromProfileSetup,
                    onSelectAvatarPreset = viewModel::selectAvatarPreset,
                    onToggleAllAvatars = viewModel::toggleAllAvatarsSheet,
                    onApplyCroppedAvatar = viewModel::applyCroppedAvatar,
                    onFullNameChange = viewModel::updateFullName,
                    onUsernameChange = viewModel::updateUsername,
                    onGenderChange = viewModel::updateGender,
                    onDobChange = viewModel::updateDob,
                    onLocationChange = viewModel::updateLocation,
                    onBioChange = viewModel::updateBio,
                    onSave = viewModel::saveProfile,
                    onCycleTheme = viewModel::cycleThemeMode
                )

                TelefamScreen.HOME -> TelefamHomeScreen(
                    state = state,
                    onSelectTab = viewModel::selectHomeTab,
                    onOpenTopRoute = viewModel::openTopRoute,
                    onCloseTopRoute = viewModel::closeTopRoute,
                    onSignOut = viewModel::signOut,
                    onSelectContactsTab = viewModel::selectContactsTab,
                    onContactsQueryChange = viewModel::updateContactsQuery,
                    onSelectContactsSort = viewModel::selectContactsSort,
                    onSelectContactsFilter = viewModel::selectContactsRelationshipFilter,
                    onToggleContactsFilterSheet = viewModel::toggleContactsFilterSheet,
                    onToggleContactFollow = viewModel::toggleContactFollow,
                    onRefreshContacts = viewModel::refreshContacts,
                    onLoadMoreContacts = viewModel::loadMoreContacts,
                    onRetryConnection = viewModel::retryConnection,
                    onDismissContactsError = viewModel::clearContactsError,
                    onSelectProfileContentTab = viewModel::selectProfileContentTab,
                    onRefreshProfile = { viewModel.refreshOwnerProfile(asPullRefresh = true) },
                    onEditProfile = viewModel::openEditProfile,
                    onToggleSettings = viewModel::toggleSettingsScreen,
                    onToggleBackgroundSheet = viewModel::toggleBackgroundSheet,
                    onApplyCroppedAvatar = viewModel::applyCroppedAvatar,
                    onAddBackgroundPhoto = viewModel::addBackgroundPhoto,
                    onDeleteBackgroundPhoto = viewModel::deleteBackgroundPhoto,
                    onDismissProfileError = viewModel::clearProfileActionError,
                    onOpenOtherProfile = viewModel::openUserProfileFromContacts,
                    onCloseOtherProfile = viewModel::closeOtherProfile,
                    onRefreshOtherProfile = viewModel::refreshOtherProfile,
                    onSelectOtherProfileTab = viewModel::selectOtherProfileTab,
                    onToggleOtherProfileFollow = viewModel::toggleOtherProfileFollow,
                    onBlockOtherProfile = viewModel::blockOtherProfile,
                    onUnblockOtherProfile = viewModel::unblockOtherProfile,
                    onDismissOtherProfileError = viewModel::clearOtherProfileError,
                    onOpenReportSheet = viewModel::openReportSheet,
                    onDismissReportSheet = viewModel::dismissReportSheet,
                    onSelectReportReason = viewModel::selectReportReason,
                    onReportSearchQueryChange = viewModel::updateReportSearchQuery,
                    onSelectReportImpersonated = viewModel::selectReportImpersonatedUsername,
                    onReportNoteChange = viewModel::updateReportNote,
                    onReportNextStep = viewModel::nextReportStep,
                    onReportPrevStep = viewModel::prevReportStep,
                    onReportSubmit = viewModel::submitReport,
                    onOpenChatSubScreen = viewModel::openChatSubScreen,
                    onCloseChatSubScreen = viewModel::closeChatSubScreen,
                    onUpdateChatPreferences = viewModel::updateChatPreferences,
                    onSelectChatTheme = viewModel::selectChatTheme,
                    onRefreshChatRequests = viewModel::refreshMessageRequests
                )
            }
        }

        // Signed-in users stay inside the cached Home shell with only a small offline icon;
        // unauthenticated screens show the full No Internet overlay.
        if (!state.isOnline && state.screen != TelefamScreen.HOME) {
            OfflineOverlay(onRetry = viewModel::retryConnection)
        }
    }
}
