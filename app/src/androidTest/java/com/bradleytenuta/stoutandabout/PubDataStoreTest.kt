package com.bradleytenuta.stoutandabout

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bradleytenuta.stoutandabout.domain.Pub
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PubDataStoreTest {
    @Test
    fun testPubDataStoreInitialization() = runBlocking {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        PubDataStore.initialize(appContext)

        val pubs = PubDataStore.pubs.value
        val spatialIndex = PubDataStore.spatialIndex.value

        assertTrue("Pubs should not be empty", pubs.isNotEmpty())
        assertEquals("Spatial index should index every loaded pub", pubs.size, spatialIndex.size)

        val firstPub = pubs.first()
        assertTrue("First pub should have a non-blank displayName", firstPub.displayName.isNotBlank())

        // Verify null-name safety across all 23 unnamed pubs in london-pubs.geojson
        val unnamedPubs = pubs.filter { it.name.isNullOrBlank() }
        assertTrue("Expected unnamed pubs in dataset to test fallback", unnamedPubs.isNotEmpty())
        assertTrue(
            "Unnamed pubs must safely fallback to '${Pub.UNNAMED_PUB_DISPLAY_NAME}'",
            unnamedPubs.all { it.displayName == Pub.UNNAMED_PUB_DISPLAY_NAME }
        )

        val pubWithPostcode = pubs.find { it.postcode != null }
        assertNotNull("Should find at least one pub with a postcode", pubWithPostcode)
    }
}
