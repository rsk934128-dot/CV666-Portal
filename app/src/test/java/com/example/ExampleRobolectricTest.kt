package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.ThemeMode
import com.example.ui.AppDestination
import com.example.ui.PortalTab
import com.example.ui.PortalUiState
import com.example.ui.PortalViewModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun readAppNameFromContext() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("CV666 Portal", appName)
    }

    @Test
    fun mainHubDisplaysDeveloperIdentityAndNavigatesToDeveloperTab() {
        val viewModel = PortalViewModel()
        composeRule.setContent {
            CV666PortalApp(viewModel = viewModel)
        }

        composeRule.onNodeWithTag("main_hub_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("main_hub_screen")
            .performScrollToNode(hasTestTag("overview_domain_row"))
        composeRule.onNodeWithTag("overview_domain_row").assertIsDisplayed()
        composeRule.onNodeWithTag("main_hub_screen")
            .performScrollToNode(hasTestTag("overview_email_row"))
        composeRule.onNodeWithText(PortalUiState.SUPPORT_EMAIL).assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_developer").performClick()

        composeRule.onNodeWithTag("developer_screen").assertIsDisplayed()
        assertEquals(PortalTab.DEVELOPER, viewModel.uiState.value.selectedTab)
    }

    @Test
    fun openPortalButtonSwitchesToPortalTab() {
        val viewModel = PortalViewModel()
        composeRule.setContent {
            CV666PortalApp(viewModel = viewModel)
        }

        composeRule.onNodeWithTag("open_portal_button").performClick()

        assertEquals(PortalTab.PORTAL, viewModel.uiState.value.selectedTab)
        composeRule.onNodeWithTag("portal_screen").assertIsDisplayed()
    }

    @Test
    fun adminControlButtonOpensAdminLoginScreen() {
        val viewModel = PortalViewModel()
        composeRule.setContent {
            CV666PortalApp(viewModel = viewModel)
        }

        composeRule.onNodeWithTag("main_hub_admin_button").performClick()

        assertEquals(AppDestination.ADMIN_LOGIN, viewModel.uiState.value.currentDestination)
        composeRule.onNodeWithTag("admin_login_screen").assertIsDisplayed()
    }

    @Test
    fun themeToggleSwitchesBetweenLightAndDarkMode() {
        val viewModel = PortalViewModel()
        composeRule.setContent {
            CV666PortalApp(viewModel = viewModel, isDarkTheme = false)
        }

        composeRule.onNodeWithTag("theme_toggle_button").performClick()
        assertEquals(ThemeMode.DARK, viewModel.uiState.value.themeMode)
    }
}
