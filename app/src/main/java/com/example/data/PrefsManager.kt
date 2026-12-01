package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.PortalUiState
import com.example.utils.SecurityUtil
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode {
    SYSTEM,
    DARK,
    LIGHT
}

private val Context.portalDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cv666_portal_prefs"
)

class PrefsManager(private val context: Context) {
    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val passwordHashKey = stringPreferencesKey("admin_password_hash")
    private val noticeTextKey = stringPreferencesKey("admin_notice_text")
    private val portalUrlKey = stringPreferencesKey("admin_portal_url")

    val themeMode: Flow<ThemeMode> = context.portalDataStore.data.map { prefs ->
        val raw = prefs[themeModeKey]
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.SYSTEM
    }

    val adminPasswordHash: Flow<String?> = context.portalDataStore.data.map { prefs ->
        prefs[passwordHashKey]
    }

    val noticeText: Flow<String> = context.portalDataStore.data.map { prefs ->
        prefs[noticeTextKey] ?: ""
    }

    val portalUrl: Flow<String> = context.portalDataStore.data.map { prefs ->
        val saved = prefs[portalUrlKey]
        if (saved != null && SecurityUtil.isValidHttpsUrl(saved)) {
            saved
        } else {
            PortalUiState.DEFAULT_PORTAL_URL
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.portalDataStore.edit { prefs ->
            prefs[themeModeKey] = mode.name
        }
    }

    suspend fun saveAdminPassword(password: String) {
        val encoded = SecurityUtil.hashPassword(password)
        context.portalDataStore.edit { prefs ->
            prefs[passwordHashKey] = encoded
        }
    }

    suspend fun saveNoticeText(notice: String) {
        context.portalDataStore.edit { prefs ->
            prefs[noticeTextKey] = notice.trim()
        }
    }

    suspend fun savePortalUrl(url: String) {
        val clean = url.trim()
        if (!SecurityUtil.isValidHttpsUrl(clean)) return
        context.portalDataStore.edit { prefs ->
            prefs[portalUrlKey] = clean
        }
    }
}
