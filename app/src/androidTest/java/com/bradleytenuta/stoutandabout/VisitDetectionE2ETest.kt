package com.bradleytenuta.stoutandabout

import android.Manifest
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.location.provider.ProviderProperties
import android.os.SystemClock
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import com.bradleytenuta.stoutandabout.effects.MR_STOUT_SNACKBAR_TEST_TAG
import com.google.gson.JsonObject
import com.mapbox.geojson.Feature
import com.mapbox.geojson.Point
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Automated Android Emulator E2E tests for Requirement R5 (Full-coverage instant pub visit
 * detection via shared JTS STRtree, overlap dual-credit, and Mr Stout Snackbar acknowledgement).
 *
 * Uses verified London pub coordinates from `assets/london-pubs.geojson`:
 * - Polygon pub: The Railway Tavern (`way/31235539`) at (-0.083403, 51.517498)
 * - Point-only pub: King of Prussia (`node/451152`) at (-0.194608, 51.600840)
 * - Control outside all pubs: Hyde Park at (-0.165730, 51.507268)
 */
@RunWith(AndroidJUnit4::class)
class VisitDetectionE2ETest {

    @get:Rule(order = 0)
    val locationPermissionRule: GrantPermissionRule = GrantPermissionRule.grant(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    private lateinit var appContext: Context
    private lateinit var locationManager: LocationManager
    private val registeredProviders = mutableListOf<String>()

    @Before
    fun setUp() {
        appContext = InstrumentationRegistry.getInstrumentation().targetContext
        locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager

        // Allow this test process to push mock GPS locations to the emulator's LocationManager.
        InstrumentationRegistry.getInstrumentation().uiAutomation
            .executeShellCommand("appops set ${appContext.packageName} android:mock_location allow")
            .close()

        registerMockProvider(LocationManager.GPS_PROVIDER)
        registerMockProvider(LocationManager.FUSED_PROVIDER)

        // Ensure london-pubs.geojson and SpatialPubIndex are fully initialized.
        runBlocking {
            if (PubDataStore.spatialIndex.value.isEmpty()) {
                PubDataStore.initialize(appContext)
            }
        }
        PubDataStore.visitTracker.reset()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            !PubDataStore.spatialIndex.value.isEmpty()
        }
    }

    @After
    fun tearDown() {
        registeredProviders.forEach { provider ->
            runCatching { locationManager.removeTestProvider(provider) }
        }
        registeredProviders.clear()
        runBlocking {
            PubDataStore.initialize(appContext)
        }
        PubDataStore.visitTracker.reset()
    }

    @Test
    fun polygonPubFix_triggersInstantMrStoutAcknowledgement() {
        // The Railway Tavern (way/31235539) — Polygon pub
        injectGpsFix(longitude = -0.083403, latitude = 51.517498)

        composeRule.waitUntil(timeoutMillis = 10_000) {
            PubDataStore.activePubs.value.any { it.id == "way/31235539" }
        }

        composeRule.onNodeWithTag(MR_STOUT_SNACKBAR_TEST_TAG)
            .assertIsDisplayed()
            .assertTextContains("The Railway Tavern", substring = true)
    }

    @Test
    fun pointOnlyPubFix_triggersInstantMrStoutAcknowledgement() {
        // King of Prussia (node/451152) — Point-only pub
        injectGpsFix(longitude = -0.194608, latitude = 51.600840)

        composeRule.waitUntil(timeoutMillis = 10_000) {
            PubDataStore.activePubs.value.any { it.id == "node/451152" }
        }

        composeRule.onNodeWithTag(MR_STOUT_SNACKBAR_TEST_TAG)
            .assertIsDisplayed()
            .assertTextContains("King of Prussia", substring = true)
    }

    @Test
    fun overlappingPubsFix_creditsBothPubsSimultaneously_andHydeParkClearsActivePubs() {
        val pubA = Feature.fromGeometry(
            Point.fromLngLat(-0.120000, 51.510000),
            JsonObject().apply { addProperty("name", "The Crown") },
            "node/synthetic-crown"
        )
        val pubB = Feature.fromGeometry(
            Point.fromLngLat(-0.120040, 51.510000),
            JsonObject().apply { addProperty("name", "The Anchor") },
            "node/synthetic-anchor"
        )
        PubDataStore.setFeaturesForTesting(listOf(pubA, pubB))

        // Inject coordinate overlapping both buffered Point zones simultaneously.
        injectGpsFix(longitude = -0.120020, latitude = 51.510000)

        composeRule.waitUntil(timeoutMillis = 10_000) {
            PubDataStore.activePubIds.value == setOf("node/synthetic-crown", "node/synthetic-anchor")
        }

        composeRule.onNodeWithTag(MR_STOUT_SNACKBAR_TEST_TAG)
            .assertIsDisplayed()
            .assertTextContains("The Crown", substring = true)
            .assertTextContains("The Anchor", substring = true)

        // Move outside all pubs to Hyde Park control point and assert activePubs clears cleanly.
        injectGpsFix(longitude = -0.165730, latitude = 51.507268)

        composeRule.waitUntil(timeoutMillis = 10_000) {
            PubDataStore.activePubs.value.isEmpty()
        }
        assertTrue(PubDataStore.activePubIds.value.isEmpty())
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
