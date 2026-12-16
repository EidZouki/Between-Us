package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.model.AvatarOption
import com.example.model.GameRoom
import com.example.model.RoomPlayer
import com.example.model.UserProfile
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.WelcomeHomeScreen
import com.example.ui.theme.BetweenUsTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `app name and firestore database id resources are configured`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Between Us", context.getString(R.string.app_name))
        val dbId = context.getString(R.string.firestore_database_id)
        assertTrue(dbId.isNotBlank() && dbId != "(default)")
    }

    @Test
    fun `welcome home screen renders primary actions and tagline`() {
        val profile = UserProfile(
            userId = "user_1",
            displayName = "Elena",
            avatarId = AvatarOption.CELESTIAL_ROSE.id,
            partnerNickname = "Mateo",
            totalSparks = 45L
        )

        composeTestRule.setContent {
            BetweenUsTheme {
                WelcomeHomeScreen(
                    profile = profile,
                    coupleSpace = null,
                    dailyQuestion = null,
                    dailyPrompt = "What made you smile today?",
                    activeRooms = emptyList(),
                    animationsEnabled = false,
                    onCreateRoomClick = {},
                    onJoinRoomClick = {},
                    onContinueRoomClick = {},
                    onProfileClick = {},
                    onMemoryBookClick = {},
                    onOurStoryClick = {},
                    onDailyQuestionClick = {},
                    onSettingsClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("create_room_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("join_room_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("What made you smile today?").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `results screen renders truthful stats without fake metrics`() {
        val room = GameRoom(
            code = "A7B9K2",
            hostId = "u1",
            playerIds = listOf("u1", "u2"),
            currentRoundNumber = 10L,
            totalSparks = 65L,
            matchesCount = 4L,
            challengesCompleted = 2L,
            memoriesSavedCount = 3L
        )
        val host = RoomPlayer(userId = "u1", displayName = "Elena", sparks = 35L)
        val guest = RoomPlayer(userId = "u2", displayName = "Mateo", sparks = 30L)

        composeTestRule.setContent {
            BetweenUsTheme {
                ResultsScreen(
                    room = room,
                    hostPlayer = host,
                    guestPlayer = guest,
                    animationsEnabled = false,
                    onPlayAgain = {},
                    onViewMemories = {},
                    onViewOurStory = {},
                    onReturnHome = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("play_again_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("return_home_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("65").performScrollTo().assertIsDisplayed()
    }
}
