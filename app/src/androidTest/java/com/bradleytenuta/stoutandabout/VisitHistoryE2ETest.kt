package com.bradleytenuta.stoutandabout

import android.Manifest
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.location.provider.ProviderProperties
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import com.bradleytenuta.stoutandabout.domain.PuckModel
import com.bradleytenuta.stoutandabout.pages.NAV_TAB_PUBS_TEST_TAG
import com.bradleytenuta.stoutandabout.pages.pubs.PUBS_TAB_HISTORY_TEST_TAG
import com.bradleytenuta.stoutandabout.pages.pubs.VISITED_PUBS_UNIQUE_COUNT_TEST_TAG
import com.bradleytenuta.stoutandabout.pages.pubs.VISIT_HISTORY_SEARCH_CLEAR_TEST_TAG
import com.bradleytenuta.stoutandabout.pages.pubs.VISIT_HISTORY_SEARCH_INPUT_TEST_TAG
import com.bradleytenuta.stoutandabout.pages.pubs.VISIT_HISTORY_TOTAL_VISITS_TEST_TAG
import com.bradleytenuta.stoutandabout.pages.pubs.visitHistoryCardTestTag
import com.bradleytenuta.stoutandabout.pages.pubs.visitHistoryCountTestTag
import com.bradleytenuta.stoutandabout.pages.pubs.visitHistoryTimestampTestTag
import com.bradleytenuta.stoutandabout.pages.pubs.visitHistoryToggleTestTag
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith

/**
 * Automated Android Emulator E2E tests for Requirements R7 (Local Room persistence,
 * Preferences DataStore, Bottom Navigation Bar, Visited Pubs passport) and R8 (Searchable
 * chronological Visit History with repeat-visit counters and local timestamps).
 *
 * Verified London pub coordinates from `assets/london-pubs.geojson`:
 * - The Railway Tavern (`way/31235539`, EC2M 7NX, Greene King, non-overlapping Polygon): (-0.083403, 51.517498)
 * - King of Prussia (`node/451152`, N3 1DH, Default, non-overlapping Point): (-0.194608, 51.600840)
 * - Punch Tavern (`relation/7037852`, EC4Y 8DT) overlapping `The Punch Tavern` (`way/220287079`, EC4Y 1DE): (-0.104902, 51.513985)
 * - Control outside all pubs (Hyde Park): (-0.165730, 51.507268)
 */
@RunWith(AndroidJUnit4::class)
class VisitHistoryE2ETest {

    private lateinit var appContext: Context
    private lateinit var locationManager: LocationManager
    private val registeredProviders = mutableListOf<String>()
    private var activeScenario: ActivityScenario<MainActivity>? = null

    @get:Rule(order = 0)
    val locationPermissionRule: GrantPermissionRule = GrantPermissionRule.grant(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    @get:Rule(order = 1)
    val mockLocationRule = object : ExternalResource() {
        override fun before() {
            appContext = InstrumentationRegistry.getInstrumentation().targetContext
            locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager

            val pfd = InstrumentationRegistry.getInstrumentation().uiAutomation
                .executeShellCommand("appops set ${appContext.packageName} android:mock_location allow")
            ParcelFileDescriptor.AutoCloseInputStream(pfd).use { it.readBytes() }

            registerMockProvider(LocationManager.GPS_PROVIDER)
            registerMockProvider(LocationManager.FUSED_PROVIDER)
            assertTrue(
                "At least one mock location provider must be registered",
                registeredProviders.isNotEmpty()
            )

            // Start outside all pub zones (Hyde Park)
            injectGpsFix(longitude = -0.165730, latitude = 51.507268)

            runBlocking {
                PubDataStore.initialize(appContext)
                AppDependencies.getVisitRepository(appContext).clearAllVisits()
            }
            PubDataStore.visitTracker.reset()
        }

        override fun after() {
            registeredProviders.forEach { provider ->
                runCatching { locationManager.removeTestProvider(provider) }
            }
            registeredProviders.clear()
        }
    }

    @get:Rule(order = 2)
    val composeRule = createEmptyComposeRule()

    @Before
    fun setUp() {
        runBlocking {
            AppDependencies.getVisitRepository(appContext).clearAllVisits()
        }
        PubDataStore.visitTracker.reset()
        injectGpsFix(longitude = -0.165730, latitude = 51.507268)
    }

    @After
    fun tearDown() {
        activeScenario?.close()
        activeScenario = null
        runBlocking {
            AppDependencies.getVisitRepository(appContext).clearAllVisits()
        }
        PubDataStore.visitTracker.reset()
    }

    @Test
    fun visitingTwoDistinctPubs_populatesVisitedPubsPassport_andPersistsAcrossColdRelaunch() {
        // 1. Launch app in Guest mode
        activeScenario = ActivityScenario.launch(MainActivity::class.java)

        composeRule.waitUntil(timeoutMillis = 20_000) {
            !PubDataStore.spatialIndex.value.isEmpty()
        }

        // 2. Inject GPS fix for The Railway Tavern (way/31235539, non-overlapping Greene King Polygon)
        injectGpsFixUntil(longitude = -0.083403, latitude = 51.517498) {
            PubDataStore.activePubs.value.any { it.id == "way/31235539" } &&
                recordedVisitCountInRoom("way/31235539") >= 1
        }

        // 3. Inject GPS fix for King of Prussia (node/451152, non-overlapping Point pub)
        injectGpsFixUntil(longitude = -0.194608, latitude = 51.600840) {
            PubDataStore.activePubs.value.any { it.id == "node/451152" } &&
                recordedVisitCountInRoom("node/451152") >= 1
        }

        // 4. Navigate to Pubs & History -> Visited Pubs and assert both pubs + unique count = 2
        composeRule.onNodeWithTag(NAV_TAB_PUBS_TEST_TAG)
            .assertIsDisplayed()
            .performClick()

        assertTwoDistinctVisitedPubsDisplayed()

        // 5. Simulate app kill & cold relaunch in Guest mode
        activeScenario?.close()
        activeScenario = null
        AppDependencies.resetForColdRestartTesting()
        PubDataStore.visitTracker.reset()
        injectGpsFix(longitude = -0.165730, latitude = 51.507268)

        // 6. Relaunch MainActivity and verify both visited pubs persist locally in Guest mode
        activeScenario = ActivityScenario.launch(MainActivity::class.java)

        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag(NAV_TAB_PUBS_TEST_TAG).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag(NAV_TAB_PUBS_TEST_TAG).performClick()

        assertTwoDistinctVisitedPubsDisplayed()
    }

    @Test
    fun visitingOverlappingPunchTavernCoordinate_persistsAllOverlappingPubsInVisitedPubs() {
        activeScenario = ActivityScenario.launch(MainActivity::class.java)

        composeRule.waitUntil(timeoutMillis = 20_000) {
            !PubDataStore.spatialIndex.value.isEmpty()
        }

        // In london-pubs.geojson, Punch Tavern (relation/7037852) and The Punch Tavern (way/220287079)
        // share overlapping polygons at (-0.104902, 51.513985); both must be recorded immediately.
        injectGpsFixUntil(longitude = -0.104902, latitude = 51.513985) {
            recordedVisitCountInRoom("relation/7037852") >= 1 &&
                recordedVisitCountInRoom("way/220287079") >= 1
        }

        composeRule.onNodeWithTag(NAV_TAB_PUBS_TEST_TAG)
            .assertIsDisplayed()
            .performClick()

        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("visited_pub_card_relation/7037852")
                .fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithTag("visited_pub_card_way/220287079")
                    .fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag(VISITED_PUBS_UNIQUE_COUNT_TEST_TAG)
            .assertIsDisplayed()
            .assertTextEquals("2")

        composeRule.onNodeWithTag("visited_pub_card_relation/7037852")
            .assertIsDisplayed()
            .assertTextContains("Punch Tavern", substring = true)
            .assertTextContains("EC4Y 8DT", substring = true)

        composeRule.onNodeWithTag("visited_pub_card_way/220287079")
            .assertIsDisplayed()
            .assertTextContains("The Punch Tavern", substring = true)
            .assertTextContains("EC4Y 1DE", substring = true)
    }

    @Test
    fun repeatVisitSameDay_displaysTwoVisitsWithTwoDistinctTimestamps_inVisitHistory() {
        activeScenario = ActivityScenario.launch(MainActivity::class.java)

        composeRule.waitUntil(timeoutMillis = 20_000) {
            !PubDataStore.spatialIndex.value.isEmpty()
        }

        // 1. First visit to The Railway Tavern (way/31235539)
        injectGpsFixUntil(longitude = -0.083403, latitude = 51.517498) {
            PubDataStore.activePubs.value.any { it.id == "way/31235539" } &&
                recordedVisitCountInRoom("way/31235539") == 1
        }
        val firstVisitEpochMs = runBlocking {
            AppDependencies.getVisitRepository(appContext)
                .getAllVisitsOnce()
                .first { it.pubId == "way/31235539" }
                .enteredAtEpochMs
        }

        // 2. Exit to Hyde Park so activePubIds clears completely
        injectGpsFixUntil(longitude = -0.165730, latitude = 51.507268) {
            PubDataStore.activePubs.value.isEmpty()
        }

        // Wait at least 1.1 seconds past the first visit so HH:mm:ss timestamps are visibly distinct
        composeRule.waitUntil(timeoutMillis = 5_000) {
            System.currentTimeMillis() - firstVisitEpochMs >= 1_100L
        }

        // 3. Re-enter The Railway Tavern on the same day -> must record a 2nd visit
        injectGpsFixUntil(longitude = -0.083403, latitude = 51.517498) {
            PubDataStore.activePubs.value.any { it.id == "way/31235539" } &&
                recordedVisitCountInRoom("way/31235539") == 2
        }

        // 4. Open Pubs & History -> Visit History tab
        composeRule.onNodeWithTag(NAV_TAB_PUBS_TEST_TAG)
            .assertIsDisplayed()
            .performClick()

        composeRule.onNodeWithTag(PUBS_TAB_HISTORY_TEST_TAG)
            .assertIsDisplayed()
            .performClick()

        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag(visitHistoryCardTestTag("way/31235539"))
                .fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag(VISIT_HISTORY_TOTAL_VISITS_TEST_TAG)
            .assertIsDisplayed()
            .assertTextEquals("2")

        composeRule.onNodeWithTag(
            visitHistoryCountTestTag("way/31235539"),
            useUnmergedTree = true
        )
            .assertIsDisplayed()
            .assertTextEquals("2 visits")

        // 5. Expand the card to verify 2 distinct chronological local-time timestamps
        composeRule.onNodeWithTag(visitHistoryToggleTestTag("way/31235539"))
            .performClick()

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag(visitHistoryTimestampTestTag("way/31235539"))
                .fetchSemanticsNodes().size == 2
        }

        val timestampNodes = composeRule
            .onAllNodesWithTag(visitHistoryTimestampTestTag("way/31235539"))
        timestampNodes.assertCountEquals(2)

        val renderedTimestamps = timestampNodes.fetchSemanticsNodes().map { node ->
            node.config[SemanticsProperties.Text].joinToString("") { it.text }
        }
        assertEquals(2, renderedTimestamps.size)
        assertTrue("Timestamps must be non-blank", renderedTimestamps.all { it.isNotBlank() })
        assertEquals(
            "Expected 2 distinct timestamps in Visit History, got $renderedTimestamps",
            2,
            renderedTimestamps.toSet().size
        )
    }

    @Test
    fun visitHistorySearch_filtersLiveByPubNameBrandAndPostcode() {
        activeScenario = ActivityScenario.launch(MainActivity::class.java)

        composeRule.waitUntil(timeoutMillis = 20_000) {
            !PubDataStore.spatialIndex.value.isEmpty()
        }

        // Visit 2 distinct pubs with different names, brands, and postcodes
        injectGpsFixUntil(longitude = -0.083403, latitude = 51.517498) {
            recordedVisitCountInRoom("way/31235539") >= 1
        }
        injectGpsFixUntil(longitude = -0.194608, latitude = 51.600840) {
            recordedVisitCountInRoom("node/451152") >= 1
        }

        // Navigate to Pubs & History -> Visit History tab
        composeRule.onNodeWithTag(NAV_TAB_PUBS_TEST_TAG)
            .assertIsDisplayed()
            .performClick()
        composeRule.onNodeWithTag(PUBS_TAB_HISTORY_TEST_TAG)
            .assertIsDisplayed()
            .performClick()

        // Initially both pubs appear
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag(visitHistoryCardTestTag("way/31235539"))
                .fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithTag(visitHistoryCardTestTag("node/451152"))
                    .fetchSemanticsNodes().isNotEmpty()
        }

        // 1. Search by pub name: "Railway" -> only The Railway Tavern remains
        composeRule.onNodeWithTag(VISIT_HISTORY_SEARCH_INPUT_TEST_TAG)
            .assertIsDisplayed()
            .performTextInput("Railway")

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag(visitHistoryCardTestTag("node/451152"))
                .fetchSemanticsNodes().isEmpty() &&
                composeRule.onAllNodesWithTag(visitHistoryCardTestTag("way/31235539"))
                    .fetchSemanticsNodes().size == 1
        }
        composeRule.onNodeWithTag(visitHistoryCardTestTag("way/31235539")).assertIsDisplayed()

        // 2. Clear and search by postcode: "N3 1DH" -> only King of Prussia remains
        composeRule.onNodeWithTag(VISIT_HISTORY_SEARCH_CLEAR_TEST_TAG).performClick()
        composeRule.onNodeWithTag(VISIT_HISTORY_SEARCH_INPUT_TEST_TAG).performTextInput("N3 1DH")

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag(visitHistoryCardTestTag("way/31235539"))
                .fetchSemanticsNodes().isEmpty() &&
                composeRule.onAllNodesWithTag(visitHistoryCardTestTag("node/451152"))
                    .fetchSemanticsNodes().size == 1
        }
        composeRule.onNodeWithTag(visitHistoryCardTestTag("node/451152")).assertIsDisplayed()

        // 3. Clear and search by brand: "Greene King" -> only The Railway Tavern remains
        composeRule.onNodeWithTag(VISIT_HISTORY_SEARCH_CLEAR_TEST_TAG).performClick()
        composeRule.onNodeWithTag(VISIT_HISTORY_SEARCH_INPUT_TEST_TAG).performTextInput("Greene King")

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag(visitHistoryCardTestTag("node/451152"))
                .fetchSemanticsNodes().isEmpty() &&
                composeRule.onAllNodesWithTag(visitHistoryCardTestTag("way/31235539"))
                    .fetchSemanticsNodes().size == 1
        }
        composeRule.onNodeWithTag(visitHistoryCardTestTag("way/31235539")).assertIsDisplayed()
    }

    @Test
    fun userPreferencesDataStore_persistsSelectedModelWelcomeAndBackgroundNudges() = runBlocking {
        val prefsRepo = AppDependencies.getUserPreferencesRepository(appContext)
        prefsRepo.clear()

        prefsRepo.setSelectedPuckModel(PuckModel.BEER_BOTTLE)
        prefsRepo.setWelcomeCompleted(true)
        prefsRepo.setBackgroundNudgesEnabled(true)

        // Drop repository cache and re-read from DataStore to verify persistence
        AppDependencies.resetForColdRestartTesting()
        val reloaded = AppDependencies.getUserPreferencesRepository(appContext)
            .userPreferences
            .first()

        assertEquals(PuckModel.BEER_BOTTLE, reloaded.selectedPuckModel)
        assertTrue(reloaded.isWelcomeCompleted)
        assertTrue(reloaded.backgroundNudgesEnabled)
    }

    private fun assertTwoDistinctVisitedPubsDisplayed() {
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("visited_pub_card_way/31235539")
                .fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithTag("visited_pub_card_node/451152")
                    .fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag(VISITED_PUBS_UNIQUE_COUNT_TEST_TAG)
            .assertIsDisplayed()
            .assertTextEquals("2")

        composeRule.onNodeWithTag("visited_pub_card_way/31235539")
            .assertIsDisplayed()
            .assertTextContains("The Railway Tavern", substring = true)
            .assertTextContains("EC2M 7NX", substring = true)
            .assertTextContains("First visited:", substring = true)

        composeRule.onNodeWithTag("visited_pub_card_node/451152")
            .assertIsDisplayed()
            .assertTextContains("King of Prussia", substring = true)
            .assertTextContains("N3 1DH", substring = true)
            .assertTextContains("First visited:", substring = true)
    }

    private fun recordedVisitCountInRoom(pubId: String): Int {
        return runBlocking {
            AppDependencies.getVisitRepository(appContext)
                .getAllVisitsOnce()
                .count { it.pubId == pubId }
        }
    }

    private fun registerMockProvider(providerName: String) {
        runCatching { locationManager.removeTestProvider(providerName) }
        runCatching {
            locationManager.addTestProvider(
                providerName,
                false,
                false,
                false,
                false,
                true,
                true,
                true,
                ProviderProperties.POWER_USAGE_LOW,
                ProviderProperties.ACCURACY_FINE
            )
            locationManager.setTestProviderEnabled(providerName, true)
            registeredProviders.add(providerName)
        }
    }

    private fun injectGpsFixUntil(
        longitude: Double,
        latitude: Double,
        timeoutMillis: Long = 45_000,
        condition: () -> Boolean
    ) {
        var lastInjectedMs = 0L
        var attempt = 0
        composeRule.waitUntil(timeoutMillis = timeoutMillis) {
            val now = SystemClock.elapsedRealtime()
            if (now - lastInjectedMs >= 500L) {
                val microOffset = if (attempt % 2 == 0) 0.0 else 1e-7
                injectGpsFix(longitude + microOffset, latitude)
                attempt++
                lastInjectedMs = now
            }
            condition()
        }
    }

    private fun injectGpsFix(longitude: Double, latitude: Double) {
        registeredProviders.forEach { provider ->
            val location = Location(provider).apply {
                this.longitude = longitude
                this.latitude = latitude
                accuracy = 3.0f
                time = System.currentTimeMillis()
                elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
            }
            locationManager.setTestProviderLocation(provider, location)
        }
    }
}
