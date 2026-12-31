package com.bradleytenuta.stoutandabout.geofencing

import com.bradleytenuta.stoutandabout.domain.Pub
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import com.mapbox.geojson.Feature
import com.mapbox.geojson.FeatureCollection
import com.mapbox.geojson.LineString
import com.mapbox.geojson.MultiPolygon
import com.mapbox.geojson.Point
import com.mapbox.geojson.Polygon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SpatialPubIndexAndVisitTrackerTest {

    private fun loadLondonPubs(): List<Pub> {
        val candidates = listOf(
            File("src/main/assets/london-pubs.geojson"),
            File("app/src/main/assets/london-pubs.geojson")
        )
        val geoJsonFile = candidates.firstOrNull { it.exists() }
            ?: error("Could not locate london-pubs.geojson from ${File(".").absolutePath}")

        val collection = FeatureCollection.fromJson(geoJsonFile.readText(Charsets.UTF_8))
        return collection.features()?.map { Pub(it) } ?: emptyList()
    }

    private fun pubFeature(
        id: String,
        name: String?,
        geometry: com.mapbox.geojson.Geometry
    ): Pub {
        val props = JsonObject()
        if (name != null) {
            props.addProperty("name", name)
        } else {
            props.add("name", JsonNull.INSTANCE)
        }
        return Pub(Feature.fromGeometry(geometry, props, id))
    }

    @Test
    fun londonDataset_indexesAllGeometryTypesAndMatchesVerifiedCoordinates() {
        val pubs = loadLondonPubs()
        assertEquals("Expected all 3,182 London pubs", 3182, pubs.size)

        val index = SpatialPubIndex.build(pubs)
        assertEquals("All 3,182 pubs should be spatially indexed", 3182, index.size)
        assertEquals(3182, index.displayFeatures.size)

        // 1. Branded Polygon: The Railway Tavern (way/31235539)
        val railwayMatches = index.queryContaining(-0.083403, 51.517498)
        assertTrue(
            "Expected The Railway Tavern at verified Polygon coordinate, got $railwayMatches",
            railwayMatches.any { it.id == "way/31235539" && it.displayName == "The Railway Tavern" }
        )

        // 2. Point-only pub: King of Prussia (node/451152)
        val kingOfPrussiaMatches = index.queryContaining(-0.194608, 51.600840)
        assertTrue(
            "Expected King of Prussia at verified Point coordinate, got $kingOfPrussiaMatches",
            kingOfPrussiaMatches.any { it.id == "node/451152" && it.displayName == "King of Prussia" }
        )

        // 3. LineString pub (also unnamed): way/347634187 first coordinate (-0.3450649, 51.4442872)
        val lineStringMatches = index.queryContaining(-0.3450649, 51.4442872)
        assertTrue(
            "Expected LineString pub way/347634187 to match buffered first coordinate",
            lineStringMatches.any {
                it.id == "way/347634187" && it.displayName == Pub.UNNAMED_PUB_DISPLAY_NAME
            }
        )

        // 4. MultiPolygon pub from real dataset
        val multiPolygonIndexed = index.indexedPubs.first { it.pub.feature.geometry() is MultiPolygon }
        val interior = multiPolygonIndexed.bufferedJts.interiorPoint
        val multiPolygonMatches = index.queryContaining(interior.x, interior.y)
        assertTrue(
            "Expected MultiPolygon pub ${multiPolygonIndexed.key} to match its interior point",
            multiPolygonMatches.any { it.id == multiPolygonIndexed.pub.id }
        )

        // 5. Control point outside all pubs: Hyde Park
        val hydeParkMatches = index.queryContaining(-0.165730, 51.507268)
        assertTrue("Expected no pub matches in Hyde Park, got $hydeParkMatches", hydeParkMatches.isEmpty())

        // 6. Null-name safety across all 3,182 pubs (including 23 unnamed features)
        val unnamedCount = pubs.count { it.name.isNullOrBlank() }
        assertEquals(23, unnamedCount)
        assertTrue(pubs.all { it.displayName.isNotBlank() })
        assertTrue(
            pubs.filter { it.name.isNullOrBlank() }
                .all { it.displayName == Pub.UNNAMED_PUB_DISPLAY_NAME }
        )
    }

    @Test
    fun syntheticGeometryTypes_respectSpecBufferDistances() {
        val pointPub = pubFeature(
            id = "node/test-point",
            name = "The Point Arms",
            geometry = Point.fromLngLat(-0.100000, 51.500000)
        )
        val lineStringPub = pubFeature(
            id = "way/test-line",
            name = "   ",
            geometry = LineString.fromLngLats(
                listOf(
                    Point.fromLngLat(-0.200000, 51.500000),
                    Point.fromLngLat(-0.201000, 51.501000)
                )
            )
        )
        val polygonPub = pubFeature(
            id = "way/test-poly",
            name = "The Polygon Inn",
            geometry = Polygon.fromLngLats(
                listOf(
                    listOf(
                        Point.fromLngLat(-0.30010, 51.50000),
                        Point.fromLngLat(-0.30000, 51.50000),
                        Point.fromLngLat(-0.30000, 51.50010),
                        Point.fromLngLat(-0.30010, 51.50010),
                        Point.fromLngLat(-0.30010, 51.50000)
                    )
                )
            )
        )
        val multiPolygonPub = pubFeature(
            id = "relation/test-multi",
            name = "The Twin Taps",
            geometry = MultiPolygon.fromPolygons(
                listOf(
                    Polygon.fromLngLats(
                        listOf(
                            listOf(
                                Point.fromLngLat(-0.40010, 51.50000),
                                Point.fromLngLat(-0.40000, 51.50000),
                                Point.fromLngLat(-0.40000, 51.50010),
                                Point.fromLngLat(-0.40010, 51.50010),
                                Point.fromLngLat(-0.40010, 51.50000)
                            )
                        )
                    )
                )
            )
        )

        val index = SpatialPubIndex.build(listOf(pointPub, lineStringPub, polygonPub, multiPolygonPub))

        // Inside 0.00010° buffer for Point
        assertEquals(listOf("node/test-point"), index.queryContaining(-0.100050, 51.500000).map { it.id })
        // Outside 0.00010° buffer for Point
        assertTrue(index.queryContaining(-0.100150, 51.500000).isEmpty())

        // Inside 0.00010° buffer around first coordinate of LineString, with blank name fallback
        val lineMatches = index.queryContaining(-0.200050, 51.500000)
        assertEquals(1, lineMatches.size)
        assertEquals("way/test-line", lineMatches.first().id)
        assertEquals(Pub.UNNAMED_PUB_DISPLAY_NAME, lineMatches.first().displayName)

        // Inside 0.00001° buffer just outside raw Polygon edge
        assertEquals(listOf("way/test-poly"), index.queryContaining(-0.299995, 51.50005).map { it.id })
        // Outside 0.00001° buffer
        assertTrue(index.queryContaining(-0.299980, 51.50005).isEmpty())

        // Inside MultiPolygon
        assertEquals(listOf("relation/test-multi"), index.queryContaining(-0.40005, 51.50005).map { it.id })
    }

    @Test
    fun visitTracker_creditsAllOverlappingPubsAndClearsOnExit() {
        val pubA = pubFeature(
            id = "node/overlap-a",
            name = "The Crown",
            geometry = Point.fromLngLat(-0.120000, 51.510000)
        )
        val pubB = pubFeature(
            id = "node/overlap-b",
            name = "The Anchor",
            geometry = Point.fromLngLat(-0.120050, 51.510000)
        )
        val index = SpatialPubIndex.build(listOf(pubA, pubB))
        val tracker = PubVisitTracker()

        // 1. Jump directly into the overlap between Pub A and Pub B -> both credited simultaneously
        val overlapEntry = tracker.onLocationUpdate(-0.120025, 51.510000, index)
        assertEquals(listOf("node/overlap-a", "node/overlap-b"), overlapEntry.newlyEnteredPubs.map { it.id })
        assertEquals(setOf("node/overlap-a", "node/overlap-b"), tracker.activePubIds.value)
        assertEquals(2, tracker.activePubs.value.size)

        // 2. Staying in the same overlap does not re-emit newly entered pubs
        val stayInOverlap = tracker.onLocationUpdate(-0.120026, 51.510000, index)
        assertTrue(stayInOverlap.newlyEnteredPubs.isEmpty())
        assertEquals(setOf("node/overlap-a", "node/overlap-b"), tracker.activePubIds.value)

        // 3. Stepping out of Pub B while remaining in Pub A keeps Pub A active
        val onlyA = tracker.onLocationUpdate(-0.119930, 51.510000, index)
        assertTrue(onlyA.newlyEnteredPubs.isEmpty())
        assertEquals(setOf("node/overlap-a"), tracker.activePubIds.value)
        assertEquals(listOf("The Crown"), tracker.activePubs.value.map { it.displayName })

        // 4. Stepping back into the overlap triggers ONLY Pub B as newly entered
        val reEnterB = tracker.onLocationUpdate(-0.120025, 51.510000, index)
        assertEquals(listOf("node/overlap-b"), reEnterB.newlyEnteredPubs.map { it.id })
        assertEquals(setOf("node/overlap-a", "node/overlap-b"), tracker.activePubIds.value)

        // 5. Moving outside all pubs clears activePubIds and activePubs cleanly
        val exitAll = tracker.onLocationUpdate(-0.165730, 51.507268, index)
        assertTrue(exitAll.newlyEnteredPubs.isEmpty())
        assertTrue(tracker.activePubIds.value.isEmpty())
        assertTrue(tracker.activePubs.value.isEmpty())
    }

    @Test
    fun mrStoutCopy_formatsSingleOverlappingAndUnnamedPubs() {
        val railway = pubFeature("way/1", "The Railway Tavern", Point.fromLngLat(0.0, 0.0))
        val anchor = pubFeature("way/2", "The Anchor", Point.fromLngLat(0.0, 0.0))
        val unnamed = pubFeature("way/3", null, Point.fromLngLat(0.0, 0.0))

        assertNull(MrStoutCopy.pubEntryMessage(emptyList()))
        assertEquals(
            "Oh boy! You made it to The Railway Tavern!",
            MrStoutCopy.pubEntryMessage(listOf(railway))
        )
        assertEquals(
            "Oh boy! You made it to The Railway Tavern & The Anchor!",
            MrStoutCopy.pubEntryMessage(listOf(railway, anchor))
        )
        assertEquals(
            "Oh boy! You made it to Unnamed Local Pub!",
            MrStoutCopy.pubEntryMessage(listOf(unnamed))
        )
        assertEquals(
            "Oh boy! You made it to The Railway Tavern, The Anchor, Unnamed Local Pub!",
            MrStoutCopy.pubEntryMessage(listOf(railway, anchor, unnamed))
        )
    }
}
