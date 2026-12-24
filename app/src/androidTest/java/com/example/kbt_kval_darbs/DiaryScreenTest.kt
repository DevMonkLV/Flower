package com.example.kbt_kval_darbs

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import java.io.File
import java.util.Locale
import android.os.SystemClock
import android.net.Uri
import com.example.kbt_kval_darbs.data.transfer.DiaryCsv
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.room.Room
import androidx.lifecycle.viewModelScope
import com.example.kbt_kval_darbs.data.models.DiaryTheme
import kotlinx.coroutines.cancel
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.kbt_kval_darbs.data.models.Body
import com.example.kbt_kval_darbs.data.models.CbtEntry
import com.example.kbt_kval_darbs.data.models.SafetyBehavior
import com.example.kbt_kval_darbs.data.models.DiarySettings
import com.example.kbt_kval_darbs.data.repository.CbtRepository
import com.example.kbt_kval_darbs.data.transfer.DiaryDocuments
import com.example.kbt_kval_darbs.database.CbtDatabase
import com.example.kbt_kval_darbs.ui.screens.HomeScreen
import com.example.kbt_kval_darbs.ui.theme.KBT_Kval_DarbsTheme
import com.example.kbt_kval_darbs.ui.viewmodels.CbtViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DiaryScreenTest {
    @get:Rule val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var prefs: android.content.SharedPreferences
    private lateinit var database: CbtDatabase
    private lateinit var repository: CbtRepository
    private lateinit var diary: CbtViewModel

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(context, CbtDatabase::class.java).build()
        repository = CbtRepository(database.cbtEntryDao())
        prefs = context.getSharedPreferences("isolated_diary_ui_test", Context.MODE_PRIVATE)
        diary = CbtViewModel(repository, prefs, DiaryDocuments(context.contentResolver, repository))
        diary.setWelcomeVisible(false)
        diary.updateSettings { DiarySettings() }
    }

    @After
    fun closeDatabase() {
        diary.viewModelScope.cancel()
        database.close()
    }

    private fun setContent(restoration: StateRestorationTester = StateRestorationTester(compose)) {
        restoration.setContent {
            KBT_Kval_DarbsTheme(darkTheme = false) {
                KBT_Kval_DarbsApp(diary, onExport = {}, onImport = {})
            }
        }
    }

    @Test
    fun switchingAwayFromDirtyCaptureRequiresDiscardAndCleanBackDoesNot() {
        val restoration = StateRestorationTester(compose)
        setContent(restoration)
        val newEntry = compose.onNodeWithText(context.getString(R.string.nav_new_entry))
        val back = compose.onNodeWithContentDescription(context.getString(R.string.back_action))
        val discardTitle = compose.onNodeWithText(context.getString(R.string.discard_draft_title))

        newEntry.performClick()
        back.performClick()
        discardTitle.assertDoesNotExist()
        newEntry.performClick()
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextReplacement("Synthetic unsaved draft")
        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithContentDescription(context.getString(R.string.flower_title)).performClick()
        discardTitle.assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.keep_editing)).performClick()
        compose.onNodeWithText("Synthetic unsaved draft").assertIsDisplayed()

        back.performClick()
        discardTitle.assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.discard_draft)).performClick()
        newEntry.performClick()
        compose.onNodeWithText("Synthetic unsaved draft").assertDoesNotExist()
        assertTrue(runBlocking { repository.snapshot().isEmpty() })
    }

    @Test
    fun emptyEntriesGuideNewCapture() {
        setContent()
        compose.onNodeWithText(context.getString(R.string.nav_entries)).performClick()
        compose.onNodeWithText(context.getString(R.string.no_saved_entries)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.nav_new_entry)).performClick()
        compose.onAllNodes(hasSetTextAction()).onFirst().assertIsDisplayed()
    }

    @Test
    fun entriesDistinguishEmptyPendingFromEmptySearch() {
        runBlocking {
            repository.insert(CbtEntry(situation = "Synthetic completed entry", prediction = "", isPending = false))
        }
        setContent()
        compose.onNodeWithText(context.getString(R.string.nav_finish_entries)).performClick()
        compose.onNodeWithText(context.getString(R.string.no_pending_entries)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.view_all_entries)).performClick()
        compose.onNodeWithText("Synthetic completed entry").assertIsDisplayed()

        compose.onNodeWithContentDescription(context.getString(R.string.search_action)).performClick()
        compose.onNode(hasSetTextAction()).performTextInput("No matching synthetic item")
        val noMatches = context.getString(R.string.no_matching_entries)
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText(noMatches).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(noMatches).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.clear_entry_search)).performScrollTo().assertIsDisplayed().performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Synthetic completed entry").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Synthetic completed entry").assertIsDisplayed()
    }

    @Test
    fun otherReactionSearchRespectsStatusAndDeletionConfirmation() {
        val title = "Bus ride"
        runBlocking {
            repository.insert(CbtEntry(situation = "Unrelated", prediction = ""))
            repository.insert(CbtEntry(
                situation = title, prediction = "", isPending = false,
                safetyBehaviors = setOf(SafetyBehavior.OTHER),
                otherBehavior = "Piezvanīju draugam"
            ))
        }
        setContent()
        compose.onNodeWithText(context.getString(R.string.nav_finish_entries)).performClick()
        compose.onNodeWithContentDescription(context.getString(R.string.search_action)).performClick()
        compose.onNode(hasSetTextAction()).performTextInput("  ZVANĪJU  ")
        val empty = context.getString(R.string.no_matching_entries)
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText(empty).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("${context.getString(R.string.completed_tab)} (1)").performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(title).assertIsDisplayed()
        compose.onNodeWithText("${context.getString(R.string.filter_all)} (2)").performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Unrelated").assertDoesNotExist()
        val delete = context.getString(R.string.delete_entry)
        compose.onNodeWithContentDescription(delete).performClick()
        compose.onNodeWithText(context.getString(R.string.cancel)).performClick()
        compose.onNodeWithText(title).assertExists()
        assertEquals(2, runBlocking { repository.snapshot().size })
        compose.onNodeWithContentDescription(delete).performClick()
        compose.onNodeWithText(delete).performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText(empty).fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals("Unrelated", runBlocking { repository.snapshot().single().situation })
    }

    @Test
    fun completedEntryEditSurvivesRestorationAndKeepsReflection() {
        runBlocking {
            repository.insert(CbtEntry(
                situation = "Synthetic completed", prediction = "Synthetic fear", isPending = false,
                actualOutcome = "Synthetic reflection", learnedLesson = "Synthetic lesson",
                finalAnxiety = 0, completedAt = 42L,
                safetyBehaviors = setOf(SafetyBehavior.CHECKED_BODY, SafetyBehavior.OTHER),
                otherBehavior = "Synthetic other response"
            ))
        }
        val restoration = StateRestorationTester(compose)
        setContent(restoration)
        compose.onNodeWithText(context.getString(R.string.nav_entries)).performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Synthetic completed").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Synthetic completed").performClick()
        compose.onAllNodesWithText("Synthetic completed").assertCountEquals(1)
        compose.onNodeWithText(context.getString(R.string.completed_entry_status)).assertIsDisplayed()
        File(context.cacheDir, "flower-completed-summary.png").outputStream().use { output ->
            assertTrue(compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, output))
        }
        compose.onNodeWithText("Synthetic reflection").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Synthetic lesson").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Synthetic other response", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.confirm_final_anxiety, 0)).performScrollTo().assertIsDisplayed()
        File(context.cacheDir, "flower-saved-reflection.png").outputStream().use { output ->
            assertTrue(compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, output))
        }
        compose.onNodeWithText(context.getString(R.string.edit_capture)).performScrollTo().performClick()
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextReplacement("Synthetic revised")
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Synthetic revised").assertExists()
        compose.onNodeWithText(context.getString(R.string.save_and_close)).performClick()
        compose.waitUntil(5_000) {
            runBlocking { repository.snapshot().single().situation == "Synthetic revised" }
        }
        val saved = runBlocking { repository.snapshot().single() }
        assertFalse(saved.isPending)
        assertEquals("Synthetic reflection", saved.actualOutcome)
        assertEquals("Synthetic lesson", saved.learnedLesson)
        assertEquals(0, saved.finalAnxiety)
        assertEquals(42L, saved.completedAt)
    }

    @Test
    fun homeFinishEntriesFiltersOutCompletedRecords() {
        runBlocking {
            repository.insert(CbtEntry(situation = "Synthetic pending", prediction = ""))
            repository.insert(CbtEntry(situation = "Synthetic completed", prediction = "", isPending = false, completedAt = 42L))
        }
        setContent()
        compose.onNodeWithText(context.getString(R.string.nav_finish_entries)).performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Synthetic pending").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Synthetic completed").assertDoesNotExist()
    }

    @Test
    fun pendingEntryOpensReflectionAndCanEditCaptureWithoutChangingItsIdentity() {
        val id = runBlocking {
            repository.insert(CbtEntry(situation = "Synthetic pending", prediction = "", createdAt = 42L))
        }
        setContent()
        compose.onNodeWithText(context.getString(R.string.nav_entries)).performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Synthetic pending").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(context.getString(R.string.edit_capture)).assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.complete_entry_title)).assertDoesNotExist()
        compose.onNodeWithText("Synthetic pending").performClick()
        compose.onNodeWithText(context.getString(R.string.complete_entry_title)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.edit_capture)).performScrollTo().performClick()
        compose.onAllNodes(hasSetTextAction()).onFirst().assertIsDisplayed()
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextReplacement("Synthetic saved before reflection")
        compose.onNodeWithText(context.getString(R.string.save_and_return_to_reflection)).performScrollTo().performClick()
        compose.onNodeWithText(context.getString(R.string.complete_entry_title)).assertIsDisplayed()
        assertEquals("Synthetic saved before reflection", runBlocking { repository.snapshot().single().situation })
        compose.onAllNodesWithText("Synthetic saved before reflection").assertCountEquals(1)
        compose.onNodeWithText(context.getString(R.string.what_afraid_label)).assertDoesNotExist()
        File(context.cacheDir, "flower-pending-summary.png").outputStream().use { output ->
            assertTrue(compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, output))
        }
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("Unsaved reflection")
        compose.onNodeWithText(context.getString(R.string.edit_capture)).performScrollTo().performClick()
        compose.onNodeWithText(context.getString(R.string.discard_draft_title)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.discard_draft)).performClick()
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextReplacement("Synthetic pending revised")
        compose.onNodeWithText(context.getString(R.string.save_and_close)).performClick()
        compose.waitUntil(5_000) {
            runBlocking { repository.snapshot().single().situation == "Synthetic pending revised" }
        }
        val saved = runBlocking { repository.snapshot().single() }
        assertEquals(id, saved.id)
        assertEquals(42L, saved.createdAt)
        assertTrue(saved.isPending)
        assertNull(saved.completedAt)
    }

    @Test
    fun completedReflectionIsEditableWithoutChangingCaptureOrCompletionTime() {
        val original = CbtEntry(
            situation = "Synthetic completed entry", prediction = "Synthetic prediction",
            isPending = false, actualOutcome = "Original outcome", learnedLesson = "Original lesson",
            initialAnxiety = 85, finalAnxiety = 13, createdAt = 42L, completedAt = 43L
        )
        val id = runBlocking { repository.insert(original) }
        setContent()
        compose.onNodeWithText(context.getString(R.string.nav_entries)).performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText(original.situation).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(original.situation).performClick()
        compose.onNodeWithText(context.getString(R.string.confirm_final_anxiety, 13))
            .performScrollTo().assertIsOn()
        compose.onNodeWithText(original.actualOutcome).performScrollTo().performTextReplacement("Revised outcome")
        compose.onNodeWithText(original.learnedLesson).performScrollTo().performTextReplacement("Revised lesson")
        compose.onNodeWithText(context.getString(R.string.save_setting)).performScrollTo().assertIsEnabled().performClick()
        compose.waitUntil(5_000) {
            runBlocking { repository.snapshot().single().actualOutcome == "Revised outcome" }
        }
        assertEquals(
            original.copy(id = id, actualOutcome = "Revised outcome", learnedLesson = "Revised lesson"),
            runBlocking { repository.snapshot().single() }
        )
    }

    @Test
    fun finishEntryAndEditThroughPrimarySave() {
        runBlocking {
            repository.insert(CbtEntry(situation = "Synthetic capture", prediction = "Synthetic prediction"))
        }
        setContent()
        compose.onNodeWithText(context.getString(R.string.nav_finish_entries)).performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Synthetic capture").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Synthetic capture").performClick()
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("Synthetic outcome")
        val complete = compose.onNodeWithText(context.getString(R.string.mark_as_completed))
        complete.performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText(context.getString(R.string.confirm_final_anxiety, 50)).performScrollTo().performClick()
        complete.assertIsEnabled()
        compose.onNodeWithContentDescription(context.getString(R.string.current_anxiety_level))
            .performScrollTo().performSemanticsAction(SemanticsActions.SetProgress) { it(72f) }
        complete.performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText(context.getString(R.string.confirm_final_anxiety, 72)).performScrollTo().performClick()
        complete.performScrollTo().assertIsEnabled()
        File(context.cacheDir, "flower-confirmed-anxiety.png").outputStream().use { output ->
            assertTrue(compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, output))
        }
        complete.performClick()
        compose.waitUntil(5_000) { runBlocking { !repository.snapshot().single().isPending } }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Synthetic capture").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Synthetic capture").performClick()
        compose.onNodeWithText(context.getString(R.string.edit_capture)).performScrollTo().performClick()
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextReplacement("Synthetic change")
        compose.onNodeWithText(context.getString(R.string.save_entry)).performScrollTo().performClick()
        compose.waitUntil(5_000) {
            runBlocking { repository.snapshot().single().situation == "Synthetic change" }
        }
        val saved = runBlocking { repository.snapshot().single() }
        assertFalse(saved.isPending)
        assertEquals("Synthetic outcome", saved.actualOutcome)
        assertEquals(72, saved.finalAnxiety)
        assertNotNull(saved.completedAt)
    }

    @Test
    fun deleteAllRequiresConfirmationAndCanBeCancelled() {
        runBlocking {
            repository.insert(CbtEntry(situation = "First", prediction = ""))
            repository.insert(CbtEntry(situation = "Second", prediction = "", isPending = false))
        }
        setContent()
        compose.onNodeWithContentDescription(context.getString(R.string.nav_settings)).performClick()
        val deleteAll = compose.onNodeWithText(context.getString(R.string.delete_all_data))
        deleteAll.performScrollTo().performClick()
        compose.onNodeWithText(context.getString(R.string.cancel)).performClick()
        assertEquals(2, runBlocking { repository.snapshot().size })

        deleteAll.performScrollTo().performClick()
        compose.onNodeWithText(context.getString(R.string.delete_entry)).performClick()
        compose.waitUntil(5_000) {
            runBlocking { repository.snapshot().isEmpty() }
        }
    }

    @Test
    fun diarySwitchAndThemeSelectionPersistInSettings() {
        setContent()
        compose.onNodeWithContentDescription(context.getString(R.string.nav_settings)).performClick()
        compose.onNodeWithText(context.getString(R.string.theme_setting)).performClick()
        compose.onNodeWithText(context.getString(R.string.theme_dark)).performClick()
        compose.onNodeWithText(context.getString(R.string.body_area_setting)).performScrollTo().performClick()
        assertEquals(DiaryTheme.DARK, diary.settings.value.theme)
        assertFalse(diary.settings.value.showBodyAreas)
        val persisted = DiarySettings.readFrom(prefs)
        assertEquals(DiaryTheme.DARK, persisted.theme)
        assertFalse(persisted.showBodyAreas)
        compose.onNodeWithText(context.getString(R.string.body_area_setting_explanation)).assertExists()
    }

    @Test
    fun scrollsThroughTwoHundredSyntheticEntries() {
        runBlocking {
            repository.importMissing((0 until 200).map { index ->
                CbtEntry(situation = "Synthetic bulk " + index, prediction = "", createdAt = index.toLong())
            })
        }
        setContent()
        compose.onNodeWithText(context.getString(R.string.nav_entries)).performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Synthetic bulk 199").fetchSemanticsNodes().isNotEmpty()
        }
        val started = SystemClock.elapsedRealtime()
        compose.onNode(hasScrollAction()).performScrollToIndex(151)
        compose.onNodeWithText("Synthetic bulk 49").assertIsDisplayed()
        Log.i("FlowerVerification", "200-entry synthetic jump plus assertion: " +
            (SystemClock.elapsedRealtime() - started) + " ms")
    }

    @Test
    fun homeUsesThePortraitViewportForFlowerNavigation() {
        compose.setContent {
            KBT_Kval_DarbsTheme(darkTheme = false) {
                Box(Modifier.size(width = 360.dp, height = 640.dp)) {
                    HomeScreen(
                        onNavigateToNewEntry = {},
                        onNavigateToFinishEntries = {},
                        onNavigateToEntries = {},
                        onNavigateToSettings = {},
                        onNavigateToStatistics = {}
                    )
                }
            }
        }

        val viewport = compose.onNode(hasScrollAction()).getUnclippedBoundsInRoot()
        val viewportHeight = viewport.bottom - viewport.top
        val title = compose.onNodeWithText(context.getString(R.string.flower_title))
        val statistics = compose.onNodeWithText(context.getString(R.string.nav_stats))
        title.assertIsDisplayed()
        statistics.assertIsDisplayed()

        val titleTop = title.getUnclippedBoundsInRoot().top - viewport.top
        val statisticsBottom = statistics.getUnclippedBoundsInRoot().bottom - viewport.top
        assertTrue("The title sits near the top of Home", titleTop < viewportHeight * 0.15f)
        assertTrue("The petals reach into the lower quarter of Home", statisticsBottom > viewportHeight * 0.73f)
    }

    @Test
    fun flowerIsTheOnlyHomeNavigationAndSettingsCanReturnHomeAtLargeText() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.65f)) {
                KBT_Kval_DarbsTheme(darkTheme = true) {
                    KBT_Kval_DarbsApp(diary, onExport = {}, onImport = {})
                }
            }
        }
        compose.onNodeWithContentDescription(context.getString(R.string.flower_title)).assertDoesNotExist()
        File(context.cacheDir, "flower-home-refined-dark.png").outputStream().use { output ->
            assertTrue(compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, output))
        }

        val statistics = context.getString(R.string.nav_stats)
        compose.onNodeWithText(statistics).performScrollTo().performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText(statistics).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(statistics).assertIsDisplayed()
        compose.onNodeWithContentDescription(context.getString(R.string.flower_title)).performClick()
        compose.onNodeWithContentDescription(context.getString(R.string.nav_settings)).performScrollTo().performClick()
        compose.onNodeWithText(context.getString(R.string.settings_text)).assertIsDisplayed()
        compose.onNodeWithContentDescription(context.getString(R.string.flower_title)).performClick()
        compose.onNodeWithText(context.getString(R.string.flower_title)).assertIsDisplayed()
    }

    @Test
    fun regionChipRestoresItsSelectionAndCanBeSavedWithoutText() {
        val restoration = StateRestorationTester(compose)
        setContent(restoration)
        compose.onNodeWithText(context.getString(R.string.nav_new_entry)).performClick()
        val chest = context.getString(Body.CHEST.labelRes)
        val arm = context.getString(Body.LEFT_ARM.labelRes)
        val addAreas = compose.onNodeWithText(context.getString(R.string.add_body_areas))
        val areas = compose.onNodeWithText(context.getString(R.string.body_area_optional))

        compose.onNodeWithText(chest).assertDoesNotExist()
        addAreas.performScrollTo().performClick()
        compose.onNodeWithText(chest).performScrollTo().assertIsNotSelected().performClick().assertIsSelected()
        compose.onNodeWithText(arm).performScrollTo().performClick().assertIsSelected()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText(chest).assertIsSelected()
        compose.onNodeWithText(arm).assertIsSelected()
        areas.performScrollTo().performClick()
        compose.onNodeWithText("$chest, $arm").assertIsDisplayed()
        areas.performClick()
        compose.onNodeWithText(arm).performScrollTo().performClick().assertIsNotSelected()
        compose.onNodeWithText(context.getString(R.string.save_and_close)).performClick()
        compose.waitUntil(5_000) {
            runBlocking { repository.snapshot().singleOrNull()?.bodyParts == setOf(Body.CHEST) }
        }
    }

    @Test
    fun regionSettingHidesChipsInNewEntriesButKeepsSavedRegionsEditable() {
        diary.updateSettings { it.copy(showBodyAreas = false) }
        runBlocking {
            repository.insert(CbtEntry(
                situation = "Synthetic saved regions", prediction = "", bodyParts = setOf(Body.CHEST),
                isPending = false, completedAt = 42L
            ))
        }
        setContent()
        compose.onNodeWithText(context.getString(R.string.nav_new_entry)).performClick()
        compose.onNodeWithText(context.getString(R.string.add_body_areas)).assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.body_area_optional)).assertDoesNotExist()
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("Synthetic with no regions")
        compose.onNodeWithText(context.getString(R.string.save_and_close)).performClick()
        compose.waitUntil(5_000) {
            runBlocking { repository.snapshot().any { it.situation == "Synthetic with no regions" && it.bodyParts.isEmpty() } }
        }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Synthetic saved regions").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Synthetic saved regions").performClick()
        compose.onNodeWithText(context.getString(R.string.edit_capture)).performScrollTo().performClick()
        val areas = compose.onNodeWithText(context.getString(R.string.body_area_optional))
        areas.performScrollTo().assertIsDisplayed()
        val chest = compose.onNodeWithText(context.getString(Body.CHEST.labelRes))
        chest.assertIsDisplayed()
        areas.performClick()
        chest.performScrollTo().assertIsSelected()
    }

    @Test
    fun reminderTimeAndDefaultAnxietyPersistAfterDialogConfirmation() {
        setContent()
        compose.onNodeWithContentDescription(context.getString(R.string.nav_settings)).performClick()
        compose.onNodeWithText(context.getString(R.string.reminder_time)).performScrollTo().performClick()
        compose.onAllNodes(hasSetTextAction()).onLast().performTextReplacement("35")
        compose.onNodeWithText(context.getString(R.string.save_setting)).performClick()
        assertEquals(20 * 60 + 35, DiarySettings.readFrom(prefs).reminderMinutes)

        compose.onNodeWithText(context.getString(R.string.default_anxiety_setting)).performScrollTo().performClick()
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))
            .performSemanticsAction(SemanticsActions.SetProgress) { it(62f) }
        compose.onNodeWithText(context.getString(R.string.save_setting)).performClick()
        assertEquals(62, DiarySettings.readFrom(prefs).defaultAnxiety)
    }

    @Test
    fun englishDarkSettingsAndEntryRenderOnDevice() {
        val english = context.createConfigurationContext(
            Configuration(context.resources.configuration).apply { setLocale(Locale.ENGLISH) }
        ).resources
        compose.setContent {
            CompositionLocalProvider(LocalResources provides english) {
                KBT_Kval_DarbsTheme(darkTheme = true) {
                    KBT_Kval_DarbsApp(diary, onExport = {}, onImport = {})
                }
            }
        }
        compose.onNodeWithContentDescription(english.getString(R.string.nav_settings)).performClick()
        compose.onNodeWithText(english.getString(R.string.settings_text)).assertIsDisplayed()
        compose.onNodeWithText(english.getString(R.string.body_area_setting_explanation))
            .performScrollTo().assertIsDisplayed()
        File(context.cacheDir, "flower-settings-dark.png").outputStream().use { output ->
            assertTrue(compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, output))
        }

        compose.onNodeWithContentDescription(english.getString(R.string.nav_new_entry)).performClick()
        compose.onNodeWithText(english.getString(R.string.add_body_areas)).performScrollTo().performClick()
        val region = compose.onNodeWithText(english.getString(Body.CHEST.labelRes))
        region.performScrollTo().performClick().assertIsSelected()
    }

    @Test
    fun importRequiresConfirmationAndCancelDoesNotWrite() {
        val file = File.createTempFile("flower-import-test", ".csv", context.cacheDir)
        try {
            file.writeText(DiaryCsv.encode(listOf(CbtEntry(situation = "Synthetic preview entry", prediction = ""))))
            setContent()
            val title = context.getString(R.string.import_preview_title)
            fun openPreview() {
                compose.runOnIdle { diary.previewImport(Uri.fromFile(file)) }
                compose.waitUntil(5_000) {
                    compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()
                }
                compose.onNodeWithText("Synthetic preview entry").performScrollTo().assertIsDisplayed()
                assertTrue(runBlocking { repository.snapshot().isEmpty() })
            }
            openPreview()
            compose.onNodeWithText(context.getString(R.string.cancel)).performClick()
            compose.onNodeWithText(title).assertDoesNotExist()
            assertTrue(runBlocking { repository.snapshot().isEmpty() })

            openPreview()
            compose.onNodeWithText(context.getString(R.string.import_preview_confirm)).performClick()
            compose.waitUntil(5_000) {
                runBlocking { repository.snapshot().singleOrNull()?.situation == "Synthetic preview entry" }
            }
        } finally {
            file.delete()
        }
    }
}
