package com.example

import com.example.data.ThemeMode
import com.example.ui.AppDestination
import com.example.ui.ArcadeGameType
import com.example.ui.PortalTab
import com.example.ui.PortalUiState
import com.example.ui.PortalViewModel
import com.example.utils.SecurityUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun themeToggleSwitchesBetweenLightAndDarkMode() {
        val viewModel = PortalViewModel()
        assertEquals(ThemeMode.SYSTEM, viewModel.uiState.value.themeMode)

        viewModel.toggleDarkLightTheme(currentlyDark = false)
        assertEquals(ThemeMode.DARK, viewModel.uiState.value.themeMode)

        viewModel.toggleDarkLightTheme(currentlyDark = true)
        assertEquals(ThemeMode.LIGHT, viewModel.uiState.value.themeMode)
    }

    @Test
    fun connectivityStateUpdatesOnlineStatus() {
        val viewModel = PortalViewModel()
        assertTrue(viewModel.uiState.value.isOnline)

        viewModel.setOnlineStatusForTest(false)
        assertFalse(viewModel.uiState.value.isOnline)

        viewModel.setOnlineStatusForTest(true)
        assertTrue(viewModel.uiState.value.isOnline)
    }

    @Test
    fun openPortalSwitchesToPortalDestinationAndClearsErrors() {
        val viewModel = PortalViewModel()
        viewModel.onWebError("Network error")
        assertTrue(viewModel.uiState.value.hasError)

        viewModel.openPortal()
        assertEquals(PortalTab.PORTAL, viewModel.uiState.value.selectedTab)
        assertEquals(AppDestination.PORTAL, viewModel.uiState.value.currentDestination)
        assertFalse(viewModel.uiState.value.hasError)
    }

    @Test
    fun securityUtilAcceptsHttpsAndRejectsUnsafeSchemes() {
        assertEquals("https://cv666-portal.vercel.app/", PortalUiState.DEFAULT_PORTAL_URL)
        assertTrue(SecurityUtil.isValidHttpsUrl("https://cv666-portal.vercel.app/"))
        assertTrue(SecurityUtil.isValidHttpsUrl("https://www.cv666.net/m/login"))
        assertTrue(SecurityUtil.isValidHttpsUrl("https://cv666-bdt.firebaseapp.com"))
        assertFalse(SecurityUtil.isValidHttpsUrl("http://www.cv666.net/m/login"))
        assertFalse(SecurityUtil.isValidHttpsUrl("javascript:alert(1)"))
        assertFalse(SecurityUtil.isValidHttpsUrl("file:///etc/passwd"))
        assertFalse(SecurityUtil.isValidHttpsUrl("https://"))
    }

    @Test
    fun adminFlowRoutesToLoginAndMasterControlDashboard() {
        val viewModel = PortalViewModel()
        assertFalse(viewModel.uiState.value.isAdminConfigured)

        viewModel.openAdminFlow()
        assertEquals(AppDestination.ADMIN_LOGIN, viewModel.uiState.value.currentDestination)

        viewModel.setupAdminPassword("123", "123")
        assertNotNull(viewModel.uiState.value.adminAuthErrorResId)
        assertFalse(viewModel.uiState.value.isAdminUnlocked)

        viewModel.setupAdminPassword("securePass99", "mismatch")
        assertNotNull(viewModel.uiState.value.adminAuthErrorResId)
        assertFalse(viewModel.uiState.value.isAdminUnlocked)

        viewModel.setupAdminPassword("securePass99", "securePass99")
        assertTrue(viewModel.uiState.value.isAdminConfigured)
        assertTrue(viewModel.uiState.value.isAdminUnlocked)
        assertEquals(AppDestination.ADMIN_DASHBOARD, viewModel.uiState.value.currentDestination)
        assertNull(viewModel.uiState.value.adminAuthErrorResId)

        viewModel.saveAdminNotice("Scheduled maintenance tonight")
        assertEquals("Scheduled maintenance tonight", viewModel.uiState.value.adminNotice)

        assertFalse(viewModel.updateAdminPortalUrl("javascript:alert(1)"))
        assertEquals(PortalUiState.DEFAULT_PORTAL_URL, viewModel.uiState.value.portalUrl)

        assertTrue(viewModel.updateAdminPortalUrl("https://cv666-bdt.firebaseapp.com/login"))
        assertEquals("https://cv666-bdt.firebaseapp.com/login", viewModel.uiState.value.portalUrl)

        viewModel.lockAdminSessionAndGoHome()
        assertFalse(viewModel.uiState.value.isAdminUnlocked)
        assertEquals(AppDestination.MAIN_HUB, viewModel.uiState.value.currentDestination)
    }

    @Test
    fun openPortalUrlAcceptsHttpsAndSwitchesToPortal() {
        val viewModel = PortalViewModel()
        viewModel.openPortalUrl("http://insecure.example.com", lobbyEntryId = "entry1")
        assertEquals(AppDestination.MAIN_HUB, viewModel.uiState.value.currentDestination)

        viewModel.openPortalUrl("https://cv666-bdt.firebaseapp.com/game", lobbyEntryId = "entry1")
        assertEquals(AppDestination.PORTAL, viewModel.uiState.value.currentDestination)
        assertEquals("https://cv666-bdt.firebaseapp.com/game", viewModel.uiState.value.currentWebUrl)

        viewModel.selectTab(PortalTab.PROFILE)
        assertEquals(AppDestination.PROFILE, viewModel.uiState.value.currentDestination)
        assertEquals(PortalTab.PROFILE, viewModel.uiState.value.selectedTab)
    }

    @Test
    fun arcadeGameNavigationSwitchesGameAndReturnsHome() {
        val viewModel = PortalViewModel()
        assertEquals(ArcadeGameType.LUCKY_WHEEL, viewModel.uiState.value.activeArcadeGame)

        viewModel.openArcadeGame(ArcadeGameType.DICE_CLASH)
        assertEquals(AppDestination.ARCADE_GAME, viewModel.uiState.value.currentDestination)
        assertEquals(ArcadeGameType.DICE_CLASH, viewModel.uiState.value.activeArcadeGame)

        viewModel.selectArcadeGame(ArcadeGameType.TREASURE_PICK)
        assertEquals(AppDestination.ARCADE_GAME, viewModel.uiState.value.currentDestination)
        assertEquals(ArcadeGameType.TREASURE_PICK, viewModel.uiState.value.activeArcadeGame)

        viewModel.navigateBackToHome()
        assertEquals(AppDestination.MAIN_HUB, viewModel.uiState.value.currentDestination)
        assertEquals(PortalTab.OVERVIEW, viewModel.uiState.value.selectedTab)
    }
}
