package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AuthManager
import com.example.data.GoogleSignInResult
import com.example.data.PrefsManager
import com.example.data.ThemeMode
import com.example.data.authStateFlow
import com.example.ui.AppDestination
import com.example.ui.PortalTab
import com.example.ui.PortalUiState
import com.example.ui.PortalViewModel
import com.example.ui.SupportTopic
import com.example.ui.auth.AdminLoginScreen
import com.example.ui.auth.GoogleAuthScreen
import com.example.ui.components.NetworkConnectivityBanner
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.launchSupportEmail
import com.example.ui.components.openExternalUrl
import com.example.ui.dashboard.AdminDashboardScreen
import com.example.ui.developer.DeveloperInfoScreen
import com.example.ui.games.ArcadeGamesScreen
import com.example.ui.main.MainHubScreen
import com.example.ui.profile.ProfileWalletScreen
import com.example.ui.splash.SplashScreen
import com.example.ui.theme.CV666PortalTheme
import com.example.ui.web.WebPortalScreen
import com.example.utils.NetworkUtil
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CV666AuthGatedRoot(showSplashOnLaunch = true)
        }
    }
}

private data class NavDestination(
    val tab: PortalTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val portalDestinations = listOf(
    NavDestination(
        tab = PortalTab.OVERVIEW,
        labelRes = R.string.nav_overview,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_tab_overview"
    ),
    NavDestination(
        tab = PortalTab.PORTAL,
        labelRes = R.string.nav_portal,
        selectedIcon = Icons.Rounded.Public,
        unselectedIcon = Icons.Outlined.Public,
        testTag = "nav_tab_portal"
    ),
    NavDestination(
        tab = PortalTab.PROFILE,
        labelRes = R.string.nav_profile,
        selectedIcon = Icons.Rounded.AccountCircle,
        unselectedIcon = Icons.Outlined.AccountCircle,
        testTag = "nav_tab_profile"
    ),
    NavDestination(
        tab = PortalTab.DEVELOPER,
        labelRes = R.string.nav_developer,
        selectedIcon = Icons.Rounded.Info,
        unselectedIcon = Icons.Outlined.Info,
        testTag = "nav_tab_developer"
    )
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun CV666AuthGatedRoot(showSplashOnLaunch: Boolean = true) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val auth = remember { runCatching { Firebase.auth }.getOrNull() }
    val authManager = remember(auth) { AuthManager(auth) }
    val prefsManager = remember(context) { PrefsManager(context.applicationContext) }
    val networkUtil = remember(context) { NetworkUtil(context.applicationContext) }

    val currentUser by remember(auth) {
        auth?.authStateFlow() ?: flowOf(null)
    }.collectAsStateWithLifecycle(initialValue = auth?.currentUser)
    val themeMode by prefsManager.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
    val isOnline by networkUtil.isOnline.collectAsStateWithLifecycle(initialValue = true)

    val systemDark = isSystemInDarkTheme()
    val isDarkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    var showSplash by rememberSaveable { mutableStateOf(showSplashOnLaunch) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authErrorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val cancelledToast = stringResource(R.string.auth_cancelled_toast)

    LaunchedEffect(showSplash) {
        if (!showSplash && activity != null && auth?.currentUser == null) {
            delay(250L)
            authManager.attemptAutoSignIn(activity)
        }
    }

    CV666PortalTheme(darkTheme = isDarkTheme) {
        Crossfade(
            targetState = showSplash,
            label = "splash_to_content"
        ) { splashVisible ->
            if (splashVisible) {
                SplashScreen(
                    isOnline = isOnline,
                    onFinished = { showSplash = false }
                )
            } else {
                val user = currentUser
                if (user == null) {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets.safeDrawing
                    ) { innerPadding ->
                        GoogleAuthScreen(
                            isSigningIn = isSigningIn,
                            errorMessage = authErrorMessage,
                            onGoogleSignInClick = {
                                if (activity == null || isSigningIn) return@GoogleAuthScreen
                                isSigningIn = true
                                authErrorMessage = null
                                scope.launch {
                                    when (val result = authManager.signInWithGoogle(activity)) {
                                        GoogleSignInResult.Success -> Unit
                                        GoogleSignInResult.Cancelled -> authErrorMessage = cancelledToast
                                        is GoogleSignInResult.Error -> authErrorMessage = result.message
                                    }
                                    isSigningIn = false
                                }
                            },
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                } else {
                    key(user.uid) {
                        val viewModel: PortalViewModel = viewModel(
                            key = user.uid,
                            factory = PortalViewModel.provideFactory(
                                context = context.applicationContext,
                                currentUserId = user.uid,
                                userDisplayName = user.displayName.orEmpty(),
                                userEmail = user.email.orEmpty()
                            )
                        )
                        CV666PortalApp(
                            viewModel = viewModel,
                            isDarkTheme = isDarkTheme,
                            onSignOut = {
                                scope.launch {
                                    authManager.signOut(context.applicationContext)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CV666PortalApp(
    viewModel: PortalViewModel,
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    onSignOut: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun showMessage(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    val copiedDomainMsg = stringResource(R.string.copied_domain_toast)
    val copiedEmailMsg = stringResource(R.string.copied_email_toast)
    val copiedUrlMsg = stringResource(R.string.copied_url_toast)
    val noEmailAppMsg = stringResource(R.string.no_email_app_toast)
    val noBrowserAppMsg = stringResource(R.string.no_browser_app_toast)
    val emptyComposerMsg = stringResource(R.string.error_empty_message)
    val noticeSavedMsg = stringResource(R.string.notice_saved_toast)
    val noticeClearedMsg = stringResource(R.string.notice_cleared_toast)
    val urlUpdatedMsg = stringResource(R.string.url_updated_toast)
    val urlResetMsg = stringResource(R.string.url_reset_toast)
    val shortcutAddedMsg = stringResource(R.string.shortcut_added_toast)
    val shortcutDeletedMsg = stringResource(R.string.shortcut_deleted_toast)
    val bonusClaimedMsg = stringResource(R.string.bonus_claimed_toast)

    val isAdminFlow = uiState.currentDestination == AppDestination.ADMIN_LOGIN ||
        uiState.currentDestination == AppDestination.ADMIN_DASHBOARD

    BackHandler(
        enabled = !isAdminFlow && uiState.currentDestination != AppDestination.MAIN_HUB
    ) {
        viewModel.navigateBackToHome()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TopAppBar(
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .combinedClickable(
                                        onClick = { },
                                        onLongClick = { viewModel.openAdminFlow() }
                                    )
                                    .padding(vertical = 6.dp, horizontal = 4.dp)
                                    .testTag("top_bar_brand")
                            ) {
                                Image(
                                    painter = painterResource(
                                        id = R.drawable.ic_portal_emblem_1796143742853
                                    ),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                        },
                        actions = {
                            Surface(
                                shape = CircleShape,
                                color = if (uiState.isOnline) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.errorContainer
                                },
                                modifier = Modifier.padding(end = 4.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        if (uiState.isOnline) {
                                            R.string.network_status_online
                                        } else {
                                            R.string.network_status_offline
                                        }
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (uiState.isOnline) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    },
                                    modifier = Modifier.padding(
                                        horizontal = 8.dp,
                                        vertical = 4.dp
                                    )
                                )
                            }

                            IconButton(
                                onClick = { viewModel.toggleDarkLightTheme(isDarkTheme) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("theme_toggle_button")
                            ) {
                                Icon(
                                    imageVector = if (isDarkTheme) {
                                        Icons.Rounded.LightMode
                                    } else {
                                        Icons.Rounded.DarkMode
                                    },
                                    contentDescription = stringResource(
                                        if (isDarkTheme) {
                                            R.string.cd_toggle_light_mode
                                        } else {
                                            R.string.cd_toggle_dark_mode
                                        }
                                    ),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NetworkConnectivityBanner(
                        isOnline = uiState.isOnline,
                        showConnectionRestored = uiState.showConnectionRestoredBanner,
                        onRetry = { viewModel.triggerReload() }
                    )
                }
            },
            bottomBar = {
                if (!useNavRail && !isAdminFlow) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        portalDestinations.forEach { destination ->
                            val selected = uiState.selectedTab == destination.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(destination.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                        contentDescription = stringResource(destination.labelRes)
                                    )
                                },
                                label = { Text(stringResource(destination.labelRes)) },
                                modifier = Modifier.testTag(destination.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail && !isAdminFlow) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        portalDestinations.forEach { destination ->
                            val selected = uiState.selectedTab == destination.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(destination.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                        contentDescription = stringResource(destination.labelRes)
                                    )
                                },
                                label = { Text(stringResource(destination.labelRes)) },
                                modifier = Modifier.testTag(destination.testTag)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = if (uiState.currentDestination == AppDestination.PORTAL) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp)
                    }

                    when (uiState.currentDestination) {
                        AppDestination.MAIN_HUB -> MainHubScreen(
                            portalUrl = uiState.portalUrl,
                            adminNotice = uiState.adminNotice,
                            userProfile = uiState.userProfile,
                            lobbyEntries = uiState.lobbyEntries,
                            onOpenPortal = { viewModel.openPortal() },
                            onOpenArcadeGame = { gameType ->
                                viewModel.openArcadeGame(gameType)
                            },
                            onOpenLobbyUrl = { url, entryId ->
                                viewModel.openPortalUrl(url, entryId)
                            },
                            onAddLobbyEntry = { title, subtitle, url, category ->
                                viewModel.addLobbyEntry(title, subtitle, url, category) { result ->
                                    result.onSuccess {
                                        showMessage(shortcutAddedMsg)
                                    }.onFailure { err ->
                                        showMessage(err.localizedMessage ?: "Failed to save shortcut")
                                    }
                                }
                            },
                            onDeleteLobbyEntry = { entryId ->
                                viewModel.deleteLobbyEntry(entryId) { result ->
                                    result.onSuccess {
                                        showMessage(shortcutDeletedMsg)
                                    }.onFailure { err ->
                                        showMessage(err.localizedMessage ?: "Failed to remove shortcut")
                                    }
                                }
                            },
                            onOpenProfileTab = { viewModel.selectTab(PortalTab.PROFILE) },
                            onOpenAdminControl = { viewModel.openAdminFlow() },
                            onOpenExternalBrowser = {
                                val opened = openExternalUrl(context, uiState.portalUrl)
                                if (!opened) showMessage(noBrowserAppMsg)
                            },
                            onEmailSupport = {
                                val launched = launchSupportEmail(
                                    context = context,
                                    email = PortalUiState.SUPPORT_EMAIL,
                                    subject = "Support Inquiry - ${PortalUiState.APP_DOMAIN}",
                                    body = ""
                                )
                                if (!launched) {
                                    copyTextToClipboard(
                                        context,
                                        "Support Email",
                                        PortalUiState.SUPPORT_EMAIL
                                    )
                                    showMessage(noEmailAppMsg)
                                }
                            },
                            onOpenDeveloperTab = { viewModel.selectTab(PortalTab.DEVELOPER) },
                            onCopyDomain = {
                                copyTextToClipboard(
                                    context,
                                    "App Domain",
                                    PortalUiState.APP_DOMAIN
                                )
                                showMessage(copiedDomainMsg)
                            },
                            onCopyEmail = {
                                copyTextToClipboard(
                                    context,
                                    "Support Email",
                                    PortalUiState.SUPPORT_EMAIL
                                )
                                showMessage(copiedEmailMsg)
                            },
                            onCopyUrl = {
                                copyTextToClipboard(
                                    context,
                                    "Portal URL",
                                    uiState.portalUrl
                                )
                                showMessage(copiedUrlMsg)
                            },
                            modifier = contentModifier
                        )

                        AppDestination.PORTAL -> WebPortalScreen(
                            uiState = uiState,
                            onPageStarted = viewModel::onPageStarted,
                            onProgressChanged = viewModel::onProgressChanged,
                            onPageFinished = viewModel::onPageFinished,
                            onPageTitleChanged = viewModel::onPageTitleChanged,
                            onWebError = viewModel::onWebError,
                            onUpdateHistory = viewModel::updateNavigationHistory,
                            onBackClick = viewModel::triggerWebBack,
                            onForwardClick = viewModel::triggerWebForward,
                            onReloadClick = viewModel::triggerReload,
                            onOpenExternalBrowser = { url ->
                                val opened = openExternalUrl(context, url)
                                if (!opened) showMessage(noBrowserAppMsg)
                            },
                            onCopyUrl = { url ->
                                copyTextToClipboard(context, "Portal URL", url)
                                showMessage(copiedUrlMsg)
                            },
                            modifier = contentModifier
                        )

                        AppDestination.PROFILE -> ProfileWalletScreen(
                            displayName = uiState.userDisplayName,
                            email = uiState.userEmail,
                            userProfile = uiState.userProfile,
                            isProfileLoading = uiState.isProfileLoading,
                            themeMode = uiState.themeMode,
                            onClaimDailyBonus = {
                                viewModel.claimDailyBonus { result ->
                                    result.onSuccess {
                                        showMessage(bonusClaimedMsg)
                                    }.onFailure { err ->
                                        showMessage(err.localizedMessage ?: "Failed to claim bonus")
                                    }
                                }
                            },
                            onThemeModeSelected = viewModel::setThemeMode,
                            onSignOut = onSignOut,
                            modifier = contentModifier
                        )

                        AppDestination.ARCADE_GAME -> ArcadeGamesScreen(
                            activeGame = uiState.activeArcadeGame,
                            userProfile = uiState.userProfile,
                            onSelectGame = viewModel::selectArcadeGame,
                            onRewardEarned = { coins, score ->
                                viewModel.recordArcadeGameResult(coins, score) { result ->
                                    result.onSuccess {
                                        if (coins > 0L) {
                                            showMessage(context.getString(R.string.arcade_reward_toast, coins, score))
                                        }
                                    }
                                }
                            },
                            onBackToLobby = { viewModel.navigateBackToHome() },
                            modifier = contentModifier
                        )

                        AppDestination.DEVELOPER -> DeveloperInfoScreen(
                            uiState = uiState,
                            onThemeModeSelected = viewModel::setThemeMode,
                            onOpenAdminPanel = { viewModel.openAdminFlow() },
                            onCopyDomain = {
                                copyTextToClipboard(
                                    context,
                                    "App Domain",
                                    PortalUiState.APP_DOMAIN
                                )
                                showMessage(copiedDomainMsg)
                            },
                            onCopyEmail = {
                                copyTextToClipboard(
                                    context,
                                    "Support Email",
                                    PortalUiState.SUPPORT_EMAIL
                                )
                                showMessage(copiedEmailMsg)
                            },
                            onCopyUrl = {
                                copyTextToClipboard(
                                    context,
                                    "Portal URL",
                                    uiState.portalUrl
                                )
                                showMessage(copiedUrlMsg)
                            },
                            onOpenUrl = { viewModel.openPortal() },
                            onTopicSelected = viewModel::updateSupportTopic,
                            onSubjectChanged = viewModel::updateSupportSubject,
                            onMessageChanged = viewModel::updateSupportMessage,
                            onComposeEmail = {
                                if (uiState.supportSubject.isBlank() && uiState.supportMessage.isBlank()) {
                                    showMessage(emptyComposerMsg)
                                } else {
                                    val topicLabel = when (uiState.selectedTopic) {
                                        SupportTopic.LOGIN -> "Login Access"
                                        SupportTopic.TECHNICAL -> "Technical Issue"
                                        SupportTopic.GENERAL -> "General Inquiry"
                                    }
                                    val fullSubject = "[${topicLabel}] ${uiState.supportSubject.ifBlank { PortalUiState.APP_DOMAIN }}"
                                    val fullBody = buildString {
                                        appendLine("App: ${PortalUiState.APP_DOMAIN}")
                                        appendLine("Topic: $topicLabel")
                                        appendLine("Version: ${BuildConfig.VERSION_NAME}")
                                        appendLine()
                                        append(uiState.supportMessage)
                                    }
                                    val launched = launchSupportEmail(
                                        context = context,
                                        email = PortalUiState.SUPPORT_EMAIL,
                                        subject = fullSubject,
                                        body = fullBody
                                    )
                                    if (!launched) {
                                        copyTextToClipboard(
                                            context,
                                            "Support Email",
                                            PortalUiState.SUPPORT_EMAIL
                                        )
                                        showMessage(noEmailAppMsg)
                                    } else {
                                        viewModel.clearSupportComposer()
                                    }
                                }
                            },
                            modifier = contentModifier
                        )

                        AppDestination.ADMIN_LOGIN -> AdminLoginScreen(
                            isAdminConfigured = uiState.isAdminConfigured,
                            authErrorResId = uiState.adminAuthErrorResId,
                            onBack = { viewModel.navigateBackToHome() },
                            onSetupPassword = { pass, confirm ->
                                viewModel.setupAdminPassword(pass, confirm)
                            },
                            onVerifyLogin = { pass ->
                                viewModel.verifyAdminLogin(pass)
                            },
                            modifier = contentModifier
                        )

                        AppDestination.ADMIN_DASHBOARD -> AdminDashboardScreen(
                            uiState = uiState,
                            onSaveNotice = { notice ->
                                viewModel.saveAdminNotice(notice)
                                showMessage(noticeSavedMsg)
                            },
                            onClearNotice = {
                                viewModel.saveAdminNotice("")
                                showMessage(noticeClearedMsg)
                            },
                            onUpdatePortalUrl = { url ->
                                val ok = viewModel.updateAdminPortalUrl(url)
                                if (ok) showMessage(urlUpdatedMsg)
                                ok
                            },
                            onResetPortalUrl = {
                                viewModel.resetAdminPortalUrl()
                                showMessage(urlResetMsg)
                            },
                            onThemeModeSelected = viewModel::setThemeMode,
                            onLockAdminAndGoHome = { viewModel.lockAdminSessionAndGoHome() },
                            modifier = contentModifier
                        )
                    }
                }
            }
        }
    }
}
