package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.eclipse.data.EclipseDatabase
import com.example.eclipse.data.SaveRepository
import com.example.eclipse.data.SaveSlotEntity
import com.example.eclipse.ui.TitleScreen
import com.example.ui.theme.EclipseTheme
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
    val composeRule = createComposeRule()

    @Test
    fun appNameMatchesEclipse() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Eclipse", context.getString(R.string.app_name))
    }

    @Test
    fun roomPersistence_savesAndLoadsProgressOffline() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, EclipseDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = SaveRepository(db.eclipseDao())

        val slot = SaveSlotEntity(
            hasStarted = true,
            currentArea = "UNDERGROUND_FOREST",
            currentRoomId = "uf_canopy",
            checkpointRoomId = "uf_descent",
            maxHealth = 6,
            health = 5,
            unlockedAbilitiesCsv = "SHADOW_CLOAK",
            discoveredRoomsCsv = "fk_courtyard,fk_colonnade,uf_descent,uf_canopy"
        )
        repo.saveProgress(slot)
        val loaded = repo.loadSave()
        assertNotNull(loaded)
        assertEquals("uf_canopy", loaded?.currentRoomId)
        assertEquals(6, loaded?.maxHealth)
        assertTrue(loaded?.unlockedAbilitiesCsv?.contains("SHADOW_CLOAK") == true)
        db.close()
    }

    @Test
    fun titleScreen_rendersNewAndContinueActions() {
        var newClicked = false
        var contClicked = false
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            EclipseTheme {
                TitleScreen(
                    saveSlot = SaveSlotEntity(hasStarted = true, currentArea = "FORGOTTEN_KINGDOM"),
                    onContinue = { contClicked = true },
                    onNewGame = { newClicked = true },
                    onOpenSettings = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(50)
        composeRule.onNodeWithTag("continue_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("new_game_button").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(50)
        assertTrue(contClicked)
        assertTrue(newClicked)
    }
}
