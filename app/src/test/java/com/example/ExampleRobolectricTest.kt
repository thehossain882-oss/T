package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.core.AppLanguage
import com.example.core.BengaliStrings
import com.example.core.EnglishStrings
import com.example.core.LocalNovaStrings
import com.example.core.ThemeMode
import com.example.data.NoticeItem
import com.example.data.NovaCatalogDefaults
import com.example.data.StudentProgressItem
import com.example.data.UserProfile
import com.example.data.userFriendlyFirestoreError
import com.example.ui.screens.AboutAppScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.NovaTheme
import com.google.firebase.firestore.FirebaseFirestoreException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `app metadata and firestore config exist`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("NOVA-1.0", context.getString(R.string.app_name))
        assertTrue(context.getString(R.string.firestore_database_id).isNotBlank())
    }

    @Test
    fun `userFriendlyFirestoreError maps known codes`() {
        val denied = FirebaseFirestoreException("denied", FirebaseFirestoreException.Code.PERMISSION_DENIED)
        assertTrue(userFriendlyFirestoreError(denied, "fallback").contains("Permission denied"))

        val offline = FirebaseFirestoreException("offline", FirebaseFirestoreException.Code.UNAVAILABLE)
        assertTrue(userFriendlyFirestoreError(offline, "fallback").contains("Network unavailable"))

        val notFound = FirebaseFirestoreException("missing", FirebaseFirestoreException.Code.NOT_FOUND)
        assertTrue(userFriendlyFirestoreError(notFound, "fallback").contains("not found"))

        val quota = FirebaseFirestoreException("quota", FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED)
        assertTrue(userFriendlyFirestoreError(quota, "fallback").contains("quota"))
    }

    @Test
    fun `home screen renders exactly five primary navigation cards and dispatches clicks`() {
        val clicked = mutableListOf<String>()
        composeRule.setContent {
            NovaTheme(darkTheme = false) {
                CompositionLocalProvider(LocalNovaStrings provides EnglishStrings) {
                    HomeScreen(
                        userProfile = null,
                        selectedClassId = "class_8",
                        unreadNoticeCount = 2,
                        latestNotice = NoticeItem(
                            id = "n1",
                            title = "Unit Test Exam",
                            category = "Exam",
                            publishedDateLabel = "31 Dec 2026",
                            important = true
                        ),
                        recentActivity = listOf(
                            StudentProgressItem(
                                id = "lesson_l1",
                                itemId = "l1",
                                itemType = "lesson",
                                title = "Solar System",
                                subtitle = "Geography • Ch 1"
                            )
                        ),
                        onNavigateMaterials = { clicked += "materials" },
                        onNavigatePdfLibrary = { clicked += "pdfs" },
                        onNavigateLearning = { clicked += "learning" },
                        onNavigateVideos = { clicked += "videos" },
                        onNavigateNotices = { clicked += "notices" },
                        onNavigateProfile = { clicked += "profile" },
                        onNavigateSearch = { clicked += "search" }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        listOf(
            "card_study_materials",
            "card_pdf_library",
            "card_learning",
            "card_video_classes",
            "card_notice"
        ).forEach { tag ->
            composeRule.onNodeWithTag(tag).performScrollTo().assertIsDisplayed().performClick()
        }
        assertEquals(listOf("materials", "pdfs", "learning", "videos", "notices"), clicked)
    }

    @Test
    fun `splash screen displays official branding and exact founder name`() {
        composeRule.setContent {
            NovaTheme(darkTheme = true) {
                SplashScreen(onFinished = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("A Promise of Improvement").assertIsDisplayed()
        composeRule.onNodeWithText("Tuhin Hossain").assertIsDisplayed()
    }

    @Test
    fun `about app screen displays founder attribution and supports back navigation`() {
        var backPressed = false
        composeRule.setContent {
            NovaTheme(darkTheme = false) {
                CompositionLocalProvider(LocalNovaStrings provides BengaliStrings) {
                    AboutAppScreen(onBack = { backPressed = true })
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Tuhin Hossain").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("top_bar_back_button").performClick()
        assertTrue(backPressed)
    }

    @Test
    fun `profile screen hides admin panel for students`() {
        composeRule.setContent {
            NovaTheme(darkTheme = false) {
                CompositionLocalProvider(LocalNovaStrings provides EnglishStrings) {
                    ProfileScreen(
                        userProfile = UserProfile(
                            userId = "student_1",
                            displayName = "Alice",
                            email = "alice@example.com",
                            role = "student"
                        ),
                        classes = NovaCatalogDefaults.classes,
                        isAdmin = false,
                        language = AppLanguage.ENGLISH,
                        themeMode = ThemeMode.LIGHT,
                        bookmarks = emptyList(),
                        progressItems = emptyList(),
                        onLanguageChange = {},
                        onThemeChange = {},
                        onUpdateProfile = { _, _ -> },
                        onOpenAdminPanel = {},
                        onOpenAboutApp = {},
                        onNavigateRoute = {},
                        onSignOut = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Student").assertIsDisplayed()
        composeRule.onNodeWithTag("open_admin_panel_card").assertDoesNotExist()
    }

    @Test
    fun `profile screen shows admin panel and Admin badge for verified admins`() {
        composeRule.setContent {
            NovaTheme(darkTheme = false) {
                CompositionLocalProvider(LocalNovaStrings provides EnglishStrings) {
                    ProfileScreen(
                        userProfile = UserProfile(
                            userId = "admin_1",
                            displayName = "Tuhin",
                            email = "thehossain882@gmail.com",
                            role = "student"
                        ),
                        classes = NovaCatalogDefaults.classes,
                        isAdmin = true,
                        language = AppLanguage.ENGLISH,
                        themeMode = ThemeMode.LIGHT,
                        bookmarks = emptyList(),
                        progressItems = emptyList(),
                        onLanguageChange = {},
                        onThemeChange = {},
                        onUpdateProfile = { _, _ -> },
                        onOpenAdminPanel = {},
                        onOpenAboutApp = {},
                        onNavigateRoute = {},
                        onSignOut = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Admin").assertIsDisplayed()
        composeRule.onNodeWithTag("open_admin_panel_card").performScrollTo().assertIsDisplayed()
    }
}
