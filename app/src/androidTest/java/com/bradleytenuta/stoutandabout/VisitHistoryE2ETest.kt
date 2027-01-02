package com.bradleytenuta.stoutandabout

import android.Manifest
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.location.provider.ProviderProperties
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import com.bradleytenuta.stoutandabout.domain.PuckModel
import com.bradleytenuta.stoutandabout.pages.NAV_TAB_PUBS_TEST_TAG
import com.bradleytenuta.stoutandabout.pages.pubs.VISITED_PUBS_UNIQUE_COUNT_TEST_TAG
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
 * Automated Android Emulator E2E tests for Requirement R7 (Local Room persistence,
 * Preferences DataStore, Bottom Navigation Bar, and Visited Pubs passport list).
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
                hasRecordedPubInRoom("way/31235539")
        }

        // 3. Inject GPS fix for King of Prussia (node/451152, non-overlapping Point pub)
        injectGpsFixUntil(longitude = -0.194608, latitude = 51.600840) {
            PubDataStore.activePubs.value.any { it.id == "node/451152" } &&
                hasRecordedPubInRoom("node/451152")
        }

        // 4. Navigate to Pubs & History -> Visited Pubs and assert both pubs + unique count = 2
        composeRule.onNodeWithTag(NAV_TAB_PUBS_TEST_TAG)
            .assertIsDisplayed()
            .performClick()

        assertTwoDistinctVisitedPubsDisplayed()

        // 5. Simulate app kill & cold relaunch in Guest mode:
        //    - Close MainActivity
        //    - Close Room DB & drop in-memory repository cache so SQLite reopens cold from disk
        //    - Reset in-memory visit tracker and park GPS in Hyde Park (outside all pubs)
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
            hasRecordedPubInRoom("relation/7037852") && hasRecordedPubInRoom("way/220287079")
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

    private fun hasRecordedPubInRoom(pubId: String): Boolean {
        return runBlocking {
            AppDependencies.getVisitRepository(appContext)
                .getAllVisitsOnce()
                .any { it.pubId == pubId }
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
