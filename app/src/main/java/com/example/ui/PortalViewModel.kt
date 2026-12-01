package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.LobbyEntry
import com.example.data.PortalFirestoreRepository
import com.example.data.PrefsManager
import com.example.data.ThemeMode
import com.example.data.UserProfile
import com.example.utils.NetworkUtil
import com.example.utils.SecurityUtil
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PortalTab {
    OVERVIEW,
    PORTAL,
    PROFILE,
    DEVELOPER
}

enum class AppDestination {
    MAIN_HUB,
    PORTAL,
    PROFILE,
    DEVELOPER,
    ARCADE_GAME,
    ADMIN_LOGIN,
    ADMIN_DASHBOARD
}

enum class ArcadeGameType {
    LUCKY_WHEEL,
    DICE_CLASH,
    TREASURE_PICK
}

enum class SupportTopic {
    LOGIN,
    TECHNICAL,
    GENERAL
}

data class PortalUiState(
    val currentDestination: AppDestination = AppDestination.MAIN_HUB,
    val selectedTab: PortalTab = PortalTab.OVERVIEW,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isOnline: Boolean = true,
    val showConnectionRestoredBanner: Boolean = false,
    val portalUrl: String = DEFAULT_PORTAL_URL,
    val adminNotice: String = "",
    val isAdminConfigured: Boolean = false,
    val isAdminUnlocked: Boolean = false,
    val adminAuthErrorResId: Int? = null,
    val currentWebUrl: String = DEFAULT_PORTAL_URL,
    val pageTitle: String = "",
    val loadingProgress: Int = 0,
    val isLoading: Boolean = false,
    val hasError: Boolean = false,
    val errorMessage: String? = null,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val reloadSignal: Int = 0,
    val backSignal: Int = 0,
    val forwardSignal: Int = 0,
    val selectedTopic: SupportTopic = SupportTopic.LOGIN,
    val supportSubject: String = "",
    val supportMessage: String = "",
    val userDisplayName: String = "",
    val userEmail: String = "",
    val userProfile: UserProfile? = null,
    val isProfileLoading: Boolean = false,
    val lobbyEntries: List<LobbyEntry> = emptyList(),
    val isLobbyLoading: Boolean = false,
    val cloudSyncError: String? = null,
    val activeArcadeGame: ArcadeGameType = ArcadeGameType.LUCKY_WHEEL
) {
    companion object {
        const val APP_DOMAIN = "cv666-bdt.firebaseapp.com"
        const val SUPPORT_EMAIL = "cv666mjl@gmail.com"
        const val DEFAULT_PORTAL_URL = "https://cv666-portal.vercel.app/"
        const val LEGACY_LOGIN_URL = "https://www.cv666.net/m/login"
    }
}

class PortalViewModel(
    private val prefsManager: PrefsManager? = null,
    private val networkUtil: NetworkUtil? = null,
    private val repository: PortalFirestoreRepository? = null,
    private val currentUserId: String = "",
    userDisplayName: String = "",
    userEmail: String = ""
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        PortalUiState(
            isOnline = networkUtil?.isNetworkAvailable() ?: true,
            userDisplayName = userDisplayName,
            userEmail = userEmail,
            isProfileLoading = repository != null && currentUserId.isNotBlank(),
            isLobbyLoading = repository != null && currentUserId.isNotBlank()
        )
    )
    val uiState: StateFlow<PortalUiState> = _uiState.asStateFlow()

    private var storedPasswordHash: String? = null

    init {
        prefsManager?.let { prefs ->
            viewModelScope.launch {
                prefs.themeMode.collect { mode ->
                    _uiState.update { it.copy(themeMode = mode) }
                }
            }
            viewModelScope.launch {
                prefs.adminPasswordHash.collect { hash ->
                    storedPasswordHash = hash
                    _uiState.update { it.copy(isAdminConfigured = !hash.isNullOrBlank()) }
                }
            }
            viewModelScope.launch {
                prefs.noticeText.collect { notice ->
                    _uiState.update { it.copy(adminNotice = notice) }
                }
            }
            viewModelScope.launch {
                prefs.portalUrl.collect { url ->
                    _uiState.update {
                        it.copy(
                            portalUrl = url,
                            currentWebUrl = if (it.currentDestination != AppDestination.PORTAL) url else it.currentWebUrl
                        )
                    }
                }
            }
        }

        if (repository != null && currentUserId.isNotBlank()) {
            viewModelScope.launch {
                repository.ensureUserProfileExists(
                    userId = currentUserId,
                    displayName = userDisplayName,
                    email = userEmail
                ).onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isProfileLoading = false,
                            cloudSyncError = error.localizedMessage
                        )
                    }
                }
            }

            viewModelScope.launch {
                repository.observeUserProfile(currentUserId)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing user profile", rootError)
                        _uiState.update {
                            it.copy(
                                isProfileLoading = false,
                                cloudSyncError = rootError.localizedMessage
                            )
                        }
                    }
                    .collect { profile ->
                        _uiState.update {
                            it.copy(
                                userProfile = profile,
                                isProfileLoading = false,
                                cloudSyncError = null
                            )
                        }
                    }
            }

            viewModelScope.launch {
                repository.observeLobbyEntries(currentUserId)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing lobby entries", rootError)
                        _uiState.update {
                            it.copy(
                                isLobbyLoading = false,
                                cloudSyncError = rootError.localizedMessage
                            )
                        }
                    }
                    .collect { entries ->
                        _uiState.update {
                            it.copy(
                                lobbyEntries = entries,
                                isLobbyLoading = false
                            )
                        }
                    }
            }
        }

        networkUtil?.let { monitor ->
            viewModelScope.launch {
                var wasOffline = !monitor.isNetworkAvailable()
                monitor.isOnline.collect { online ->
                    if (!online) {
                        wasOffline = true
                        _uiState.update {
                            it.copy(
                                isOnline = false,
                                showConnectionRestoredBanner = false
                            )
                        }
                    } else {
                        val shouldAutoReload = wasOffline && _uiState.value.hasError
                        val showRestored = wasOffline
                        wasOffline = false
                        _uiState.update {
                            it.copy(
                                isOnline = true,
                                showConnectionRestoredBanner = showRestored
                            )
                        }
                        if (shouldAutoReload) {
                            triggerReload()
                        }
                        if (showRestored) {
                            launch {
                                delay(2800L)
                                _uiState.update { it.copy(showConnectionRestoredBanner = false) }
                            }
                        }
                    }
                }
            }
        }
    }

    fun selectTab(tab: PortalTab) {
        val destination = when (tab) {
            PortalTab.OVERVIEW -> AppDestination.MAIN_HUB
            PortalTab.PORTAL -> AppDestination.PORTAL
            PortalTab.PROFILE -> AppDestination.PROFILE
            PortalTab.DEVELOPER -> AppDestination.DEVELOPER
        }
        _uiState.update {
            it.copy(
                selectedTab = tab,
                currentDestination = destination
            )
        }
    }

    fun openPortal() {
        openPortalUrl(_uiState.value.portalUrl, lobbyEntryId = null)
    }

    fun openPortalUrl(rawUrl: String, lobbyEntryId: String? = null) {
        val target = rawUrl.trim()
        if (!SecurityUtil.isValidHttpsUrl(target)) return
        _uiState.update {
            it.copy(
                selectedTab = PortalTab.PORTAL,
                currentDestination = AppDestination.PORTAL,
                currentWebUrl = target,
                hasError = false,
                errorMessage = null
            )
        }
        if (repository != null && currentUserId.isNotBlank()) {
            viewModelScope.launch {
                repository.recordPortalLaunch(
                    userId = currentUserId,
                    entryId = lobbyEntryId
                )
            }
        }
    }

    fun addLobbyEntry(
        title: String,
        subtitle: String,
        targetUrl: String,
        category: String,
        onComplete: (Result<Unit>) -> Unit
    ) {
        val repo = repository
        if (repo == null || currentUserId.isBlank()) {
            onComplete(Result.failure(IllegalStateException("Not authenticated")))
            return
        }
        viewModelScope.launch {
            val result = repo.addLobbyEntry(
                userId = currentUserId,
                title = title,
                subtitle = subtitle,
                targetUrl = targetUrl,
                category = category
            )
            onComplete(result)
        }
    }

    fun deleteLobbyEntry(entryId: String, onComplete: (Result<Unit>) -> Unit) {
        val repo = repository ?: return
        if (currentUserId.isBlank()) return
        viewModelScope.launch {
            val result = repo.deleteLobbyEntry(currentUserId, entryId)
            onComplete(result)
        }
    }

    fun claimDailyBonus(onComplete: (Result<Unit>) -> Unit) {
        val repo = repository ?: return
        if (currentUserId.isBlank()) return
        viewModelScope.launch {
            val result = repo.claimDailyBonus(currentUserId)
            onComplete(result)
        }
    }

    fun openArcadeGame(gameType: ArcadeGameType) {
        _uiState.update {
            it.copy(
                activeArcadeGame = gameType,
                currentDestination = AppDestination.ARCADE_GAME
            )
        }
    }

    fun selectArcadeGame(gameType: ArcadeGameType) {
        _uiState.update { it.copy(activeArcadeGame = gameType) }
    }

    fun recordArcadeGameResult(
        coinsWon: Long,
        scoreEarned: Long,
        onComplete: (Result<Unit>) -> Unit = {}
    ) {
        val repo = repository ?: return
        if (currentUserId.isBlank()) return
        viewModelScope.launch {
            val result = repo.recordArcadeGameResult(currentUserId, coinsWon, scoreEarned)
            onComplete(result)
        }
    }

    fun openAdminFlow() {
        _uiState.update {
            val destination = if (it.isAdminUnlocked) {
                AppDestination.ADMIN_DASHBOARD
            } else {
                AppDestination.ADMIN_LOGIN
            }
            it.copy(
                currentDestination = destination,
                adminAuthErrorResId = null
            )
        }
    }

    fun navigateBackToHome() {
        _uiState.update {
            it.copy(
                selectedTab = PortalTab.OVERVIEW,
                currentDestination = AppDestination.MAIN_HUB,
                adminAuthErrorResId = null
            )
        }
    }

    fun setupAdminPassword(password: String, confirmPassword: String) {
        if (password.length < 6) {
            _uiState.update { it.copy(adminAuthErrorResId = R.string.error_password_too_short) }
            return
        }
        if (password != confirmPassword) {
            _uiState.update { it.copy(adminAuthErrorResId = R.string.error_password_mismatch) }
            return
        }

        if (prefsManager != null) {
            viewModelScope.launch {
                prefsManager.saveAdminPassword(password)
            }
        } else {
            storedPasswordHash = SecurityUtil.hashPassword(password)
        }

        _uiState.update {
            it.copy(
                isAdminConfigured = true,
                isAdminUnlocked = true,
                currentDestination = AppDestination.ADMIN_DASHBOARD,
                adminAuthErrorResId = null
            )
        }
    }

    fun verifyAdminLogin(password: String) {
        val hash = storedPasswordHash
        val valid = !hash.isNullOrBlank() && SecurityUtil.verifyPassword(password, hash)
        if (valid) {
            _uiState.update {
                it.copy(
                    isAdminUnlocked = true,
                    currentDestination = AppDestination.ADMIN_DASHBOARD,
                    adminAuthErrorResId = null
                )
            }
        } else {
            _uiState.update {
                it.copy(adminAuthErrorResId = R.string.error_invalid_password)
            }
        }
    }

    fun lockAdminSessionAndGoHome() {
        _uiState.update {
            it.copy(
                isAdminUnlocked = false,
                selectedTab = PortalTab.OVERVIEW,
                currentDestination = AppDestination.MAIN_HUB,
                adminAuthErrorResId = null
            )
        }
    }

    fun saveAdminNotice(notice: String) {
        val clean = notice.trim()
        _uiState.update { it.copy(adminNotice = clean) }
        prefsManager?.let { prefs ->
            viewModelScope.launch {
                prefs.saveNoticeText(clean)
            }
        }
    }

    fun updateAdminPortalUrl(rawUrl: String): Boolean {
        val clean = rawUrl.trim()
        if (!SecurityUtil.isValidHttpsUrl(clean)) {
            return false
        }
        _uiState.update {
            it.copy(
                portalUrl = clean,
                currentWebUrl = clean,
                hasError = false,
                errorMessage = null
            )
        }
        prefsManager?.let { prefs ->
            viewModelScope.launch {
                prefs.savePortalUrl(clean)
            }
        }
        return true
    }

    fun resetAdminPortalUrl() {
        updateAdminPortalUrl(PortalUiState.DEFAULT_PORTAL_URL)
    }

    fun setThemeMode(mode: ThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
        prefsManager?.let { prefs ->
            viewModelScope.launch {
                prefs.setThemeMode(mode)
            }
        }
    }

    fun toggleDarkLightTheme(currentlyDark: Boolean) {
        val nextMode = if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
        setThemeMode(nextMode)
    }

    fun setOnlineStatusForTest(online: Boolean) {
        _uiState.update {
            it.copy(
                isOnline = online,
                showConnectionRestoredBanner = false
            )
        }
    }

    fun onPageStarted(url: String?) {
        _uiState.update {
            it.copy(
                isLoading = true,
                hasError = false,
                errorMessage = null,
                currentWebUrl = url ?: it.currentWebUrl
            )
        }
    }

    fun onProgressChanged(progress: Int) {
        _uiState.update {
            it.copy(
                loadingProgress = progress,
                isLoading = progress < 100
            )
        }
    }

    fun onPageFinished(url: String?, canGoBack: Boolean, canGoForward: Boolean) {
        _uiState.update {
            it.copy(
                isLoading = false,
                loadingProgress = 100,
                currentWebUrl = url ?: it.currentWebUrl,
                canGoBack = canGoBack,
                canGoForward = canGoForward
            )
        }
    }

    fun onPageTitleChanged(title: String?) {
        if (!title.isNullOrBlank()) {
            _uiState.update { it.copy(pageTitle = title) }
        }
    }

    fun onWebError(description: String?) {
        _uiState.update {
            it.copy(
                isLoading = false,
                hasError = true,
                errorMessage = description
            )
        }
    }

    fun updateNavigationHistory(canGoBack: Boolean, canGoForward: Boolean) {
        _uiState.update {
            it.copy(
                canGoBack = canGoBack,
                canGoForward = canGoForward
            )
        }
    }

    fun triggerReload() {
        _uiState.update {
            it.copy(
                hasError = false,
                errorMessage = null,
                isLoading = true,
                reloadSignal = it.reloadSignal + 1
            )
        }
    }

    fun triggerWebBack() {
        _uiState.update { it.copy(backSignal = it.backSignal + 1) }
    }

    fun triggerWebForward() {
        _uiState.update { it.copy(forwardSignal = it.forwardSignal + 1) }
    }

    fun updateSupportTopic(topic: SupportTopic) {
        _uiState.update { it.copy(selectedTopic = topic) }
    }

    fun updateSupportSubject(subject: String) {
        _uiState.update { it.copy(supportSubject = subject) }
    }

    fun updateSupportMessage(message: String) {
        _uiState.update { it.copy(supportMessage = message) }
    }

    fun clearSupportComposer() {
        _uiState.update {
            it.copy(
                supportSubject = "",
                supportMessage = ""
            )
        }
    }

    companion object {
        private const val TAG = "PortalViewModel"

        fun provideFactory(
            context: Context,
            currentUserId: String,
            userDisplayName: String,
            userEmail: String
        ): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            val databaseId = appContext.getString(R.string.firestore_database_id)
            val firestore = FirebaseFirestore.getInstance(databaseId)
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return PortalViewModel(
                        prefsManager = PrefsManager(appContext),
                        networkUtil = NetworkUtil(appContext),
                        repository = PortalFirestoreRepository(firestore),
                        currentUserId = currentUserId,
                        userDisplayName = userDisplayName,
                        userEmail = userEmail
                    ) as T
                }
            }
        }
    }
}
