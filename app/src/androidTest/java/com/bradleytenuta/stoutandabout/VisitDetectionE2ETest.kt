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
import org.junit.rules.ExternalResource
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

    private lateinit var appContext: Context
    private lateinit var locationManager: LocationManager
    private val registeredProviders = mutableListOf<String>()
    private var modifiedPubStore = false

    @get:Rule(order = 0)
    val locationPermissionRule: GrantPermissionRule = GrantPermissionRule.grant(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    /**
     * Configure mock GPS providers and initialize PubDataStore BEFORE MainActivity launches
     * so Mapbox's LocationComponentPlugin attaches directly to mock providers on the first test.
     */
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

            // Seed initial location outside all pubs (Hyde Park) before MainActivity launches so
            // subsequent pub-entry fixes always represent a genuine movement transition.
            injectGpsFix(longitude = -0.165730, latitude = 51.507268)

            runBlocking {
                PubDataStore.initialize(appContext)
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
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        modifiedPubStore = false
        PubDataStore.visitTracker.reset()
        composeRule.waitUntil(timeoutMillis = 20_000) {
            !PubDataStore.spatialIndex.value.isEmpty()
        }
    }

    @After
    fun tearDown() {
        if (modifiedPubStore) {
            runBlocking {
                PubDataStore.initialize(appContext, forceReload = true)
            }
        }
        PubDataStore.visitTracker.reset()
    }

    @Test
    fun polygonPubFix_triggersInstantMrStoutAcknowledgement() {
        // The Railway Tavern (way/31235539) — Polygon pub
        injectGpsFixUntil(longitude = -0.083403, latitude = 51.517498) {
            PubDataStore.activePubs.value.any { it.id == "way/31235539" }
        }

        composeRule.onNodeWithTag(MR_STOUT_SNACKBAR_TEST_TAG)
            .assertIsDisplayed()
            .assertTextContains("The Railway Tavern", substring = true)
    }

    @Test
    fun pointOnlyPubFix_triggersInstantMrStoutAcknowledgement() {
        // King of Prussia (node/451152) — Point-only pub
        injectGpsFixUntil(longitude = -0.194608, latitude = 51.600840) {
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
        modifiedPubStore = true
        PubDataStore.setFeaturesForTesting(listOf(pubA, pubB))

        // Inject coordinate overlapping both buffered Point zones simultaneously.
        injectGpsFixUntil(longitude = -0.120020, latitude = 51.510000) {
            PubDataStore.activePubIds.value == setOf("node/synthetic-crown", "node/synthetic-anchor")
        }

        composeRule.onNodeWithTag(MR_STOUT_SNACKBAR_TEST_TAG)
            .assertIsDisplayed()
            .assertTextContains("The Crown", substring = true)
            .assertTextContains("The Anchor", substring = true)

        // Move outside all pubs to Hyde Park control point and assert activePubs clears cleanly.
        injectGpsFixUntil(longitude = -0.165730, latitude = 51.507268) {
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
                // Alternate by ~1 cm so LocationManager/Mapbox do not suppress identical retries.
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
