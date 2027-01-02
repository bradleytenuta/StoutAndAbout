package com.bradleytenuta.stoutandabout.data.repository

import com.bradleytenuta.stoutandabout.data.local.PubVisitDao
import com.bradleytenuta.stoutandabout.data.local.PubVisitEntity
import com.bradleytenuta.stoutandabout.data.local.VisitedPubSummary
import com.bradleytenuta.stoutandabout.domain.Pub
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import com.mapbox.geojson.Feature
import com.mapbox.geojson.Point
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class VisitRepositoryTest {

    private class FakePubVisitDao : PubVisitDao {
        private val visits = MutableStateFlow<List<PubVisitEntity>>(emptyList())

        override suspend fun insertVisit(visit: PubVisitEntity) {
            visits.value = visits.value + visit
        }

        override suspend fun insertVisits(visits: List<PubVisitEntity>) {
            this.visits.value = this.visits.value + visits
        }

        private fun matchesEscapedQuery(visit: PubVisitEntity, escapedQuery: String): Boolean {
            if (escapedQuery.isEmpty()) return true
            val needle = escapedQuery
                .replace("\\%", "%")
                .replace("\\_", "_")
                .replace("\\\\", "\\")
                .lowercase()
            return visit.pubName.lowercase().contains(needle) ||
                (visit.brand?.lowercase()?.contains(needle) == true) ||
                (visit.postcode?.lowercase()?.contains(needle) == true)
        }

        private fun summarize(list: List<PubVisitEntity>): List<VisitedPubSummary> {
            return list.groupBy { it.pubId }
                .values
                .map { group ->
                    val latest = group.maxBy { it.enteredAtEpochMs }
                    VisitedPubSummary(
                        pubId = latest.pubId,
                        pubName = latest.pubName,
                        brand = latest.brand,
                        postcode = latest.postcode,
                        visitCount = group.size,
                        firstVisitedAtEpochMs = group.minOf { it.enteredAtEpochMs },
                        lastVisitedAtEpochMs = group.maxOf { it.enteredAtEpochMs },
                        firstVisitedLocalDate = group.minOf { it.localDate },
                        lastVisitedLocalDate = group.maxOf { it.localDate }
                    )
                }
                .sortedWith(
                    compareByDescending<VisitedPubSummary> { it.lastVisitedAtEpochMs }
                        .thenBy { it.pubName }
                )
        }

        override fun observeVisitedPubs(): Flow<List<VisitedPubSummary>> =
            visits.map { summarize(it) }

        override fun searchVisitedPubs(escapedQuery: String): Flow<List<VisitedPubSummary>> =
            visits.map { list -> summarize(list.filter { matchesEscapedQuery(it, escapedQuery) }) }

        override fun observeUniqueVisitedPubCount(): Flow<Int> =
            visits.map { list -> list.map { it.pubId }.distinct().size }

        override fun observeTotalVisitCount(): Flow<Int> =
            visits.map { it.size }

        override fun observeAllVisits(): Flow<List<PubVisitEntity>> =
            visits.map { list -> list.sortedByDescending { it.enteredAtEpochMs } }

        override fun searchAllVisits(escapedQuery: String): Flow<List<PubVisitEntity>> =
            visits.map { list ->
                list.filter { matchesEscapedQuery(it, escapedQuery) }
                    .sortedByDescending { it.enteredAtEpochMs }
            }

        override fun observeVisitsForPub(pubId: String): Flow<List<PubVisitEntity>> =
            visits.map { list ->
                list.filter { it.pubId == pubId }
                    .sortedByDescending { it.enteredAtEpochMs }
            }

        override suspend fun getAllVisitsOnce(): List<PubVisitEntity> =
            visits.value.sortedByDescending { it.enteredAtEpochMs }

        override suspend fun clearAllVisits() {
            visits.value = emptyList()
        }
    }

    private fun pub(
        id: String,
        name: String?,
        brand: String? = null,
        postcode: String? = null
    ): Pub {
        val props = JsonObject()
        if (name != null) props.addProperty("name", name) else props.add("name", JsonNull.INSTANCE)
        if (brand != null) props.addProperty("brand", brand)
        if (postcode != null) props.addProperty("addr:postcode", postcode)
        return Pub(Feature.fromGeometry(Point.fromLngLat(-0.1, 51.5), props, id))
    }

    @Test
    fun recordPubEntries_persistsCanonicalIdMetadataAndLocalDateFromInjectedClock() = runTest {
        val dao = FakePubVisitDao()
        val fixedInstant = Instant.parse("2027-01-02T14:30:00Z")
        val fixedClock = Clock.fixed(fixedInstant, ZoneOffset.UTC)
        var counter = 0
        val repository = VisitRepository(
            pubVisitDao = dao,
            clockProvider = { fixedClock },
            uuidProvider = { "visit-${++counter}" }
        )

        val railway = pub(
            id = "way/31235539",
            name = "The Railway Tavern",
            brand = "Greene King",
            postcode = "EC2M 7NX"
        )

        val inserted = repository.recordPubEntries(listOf(railway))

        assertEquals(1, inserted.size)
        val row = inserted.first()
        assertEquals("visit-1", row.visitId)
        assertEquals("way/31235539", row.pubId)
        assertEquals("The Railway Tavern", row.pubName)
        assertEquals("Greene King", row.brand)
        assertEquals("EC2M 7NX", row.postcode)
        assertEquals(fixedInstant.toEpochMilli(), row.enteredAtEpochMs)
        assertEquals("2027-01-02", row.localDate)
        assertFalse(row.synced)
    }

    @Test
    fun recordPubEntries_fallsBackToUnnamedLocalPubWhenNameMissing() = runTest {
        val dao = FakePubVisitDao()
        val fixedClock = Clock.fixed(Instant.parse("2027-01-02T18:00:00Z"), ZoneOffset.UTC)
        val repository = VisitRepository(pubVisitDao = dao, clockProvider = { fixedClock })

        val unnamed = pub(id = "way/347634187", name = null, brand = "   ", postcode = "")
        val inserted = repository.recordPubEntries(listOf(unnamed))

        assertEquals(1, inserted.size)
        assertEquals(Pub.UNNAMED_PUB_DISPLAY_NAME, inserted.first().pubName)
        assertNull(inserted.first().brand)
        assertNull(inserted.first().postcode)
    }

    @Test
    fun recordPubEntries_overlappingPubsRecordsAllPubsSimultaneously() = runTest {
        val dao = FakePubVisitDao()
        val fixedClock = Clock.fixed(Instant.parse("2027-01-02T19:00:00Z"), ZoneOffset.UTC)
        val repository = VisitRepository(pubVisitDao = dao, clockProvider = { fixedClock })

        val crown = pub(id = "node/1", name = "The Crown", postcode = "WC2N 5DU")
        val anchor = pub(id = "node/2", name = "The Anchor", postcode = "SE1 9EF")

        val inserted = repository.recordPubEntries(listOf(crown, anchor))

        assertEquals(2, inserted.size)
        assertEquals(2, repository.uniqueVisitedPubCount.first())
        assertEquals(2, repository.totalVisitCount.first())
        assertEquals(setOf("node/1", "node/2"), repository.visitedPubs.first().map { it.pubId }.toSet())
    }

    @Test
    fun observeVisitedPubs_groupsRepeatVisitsByPubIdAndPreservesFirstVisitedDate() = runTest {
        val dao = FakePubVisitDao()
        var currentClock = Clock.fixed(Instant.parse("2027-01-02T12:00:00Z"), ZoneOffset.UTC)
        val repository = VisitRepository(pubVisitDao = dao, clockProvider = { currentClock })

        val railway = pub(id = "way/31235539", name = "The Railway Tavern", brand = "Greene King", postcode = "EC2M 7NX")
        val punch = pub(id = "relation/7037852", name = "Punch Tavern", postcode = "EC4Y 8DT")

        repository.recordPubEntries(listOf(railway))

        currentClock = Clock.fixed(Instant.parse("2027-01-03T15:00:00Z"), ZoneOffset.UTC)
        repository.recordPubEntries(listOf(punch))

        currentClock = Clock.fixed(Instant.parse("2027-01-04T21:30:00Z"), ZoneOffset.UTC)
        repository.recordPubEntries(listOf(railway))

        assertEquals(2, repository.uniqueVisitedPubCount.first())
        assertEquals(3, repository.totalVisitCount.first())
        assertEquals(3, repository.allVisits.first().size)

        val summaries = repository.visitedPubs.first()
        assertEquals(2, summaries.size)

        val railwaySummary = summaries.first { it.pubId == "way/31235539" }
        assertEquals(2, railwaySummary.visitCount)
        assertEquals("2027-01-02", railwaySummary.firstVisitedLocalDate)
        assertEquals("2027-01-04", railwaySummary.lastVisitedLocalDate)
    }

    @Test
    fun observeVisitHistory_recordsSameDayRepeatVisitsInReverseChronologicalOrder() = runTest {
        val dao = FakePubVisitDao()
        val firstTime = Instant.parse("2027-01-02T14:00:00Z")
        val secondTime = Instant.parse("2027-01-02T16:15:30Z")
        var currentClock = Clock.fixed(firstTime, ZoneOffset.UTC)
        val repository = VisitRepository(pubVisitDao = dao, clockProvider = { currentClock })

        val railway = pub(
            id = "way/31235539",
            name = "The Railway Tavern",
            brand = "Greene King",
            postcode = "EC2M 7NX"
        )

        repository.recordPubEntries(listOf(railway))
        currentClock = Clock.fixed(secondTime, ZoneOffset.UTC)
        repository.recordPubEntries(listOf(railway))

        val history = repository.observeVisitHistory().first()
        assertEquals(1, history.size)
        val group = history.first()
        assertEquals(2, group.summary.visitCount)
        assertEquals(2, group.visits.size)
        assertEquals(secondTime.toEpochMilli(), group.visits[0].enteredAtEpochMs)
        assertEquals(firstTime.toEpochMilli(), group.visits[1].enteredAtEpochMs)
        assertEquals("2027-01-02", group.visits[0].localDate)
        assertEquals("2027-01-02", group.visits[1].localDate)
    }

    @Test
    fun observeVisitHistory_filtersByPubNameBrandAndPostcode() = runTest {
        val dao = FakePubVisitDao()
        var currentClock = Clock.fixed(Instant.parse("2027-01-02T12:00:00Z"), ZoneOffset.UTC)
        val repository = VisitRepository(pubVisitDao = dao, clockProvider = { currentClock })

        val railway = pub(
            id = "way/31235539",
            name = "The Railway Tavern",
            brand = "Greene King",
            postcode = "EC2M 7NX"
        )
        val kingOfPrussia = pub(
            id = "node/451152",
            name = "King of Prussia",
            brand = null,
            postcode = "N3 1DH"
        )
        val gilpinsBell = pub(
            id = "relation/2981008",
            name = "The Gilpin's Bell",
            brand = "Wetherspoon",
            postcode = "N18 2XF"
        )

        repository.recordPubEntries(listOf(railway))
        currentClock = Clock.fixed(Instant.parse("2027-01-02T13:00:00Z"), ZoneOffset.UTC)
        repository.recordPubEntries(listOf(kingOfPrussia))
        currentClock = Clock.fixed(Instant.parse("2027-01-02T14:00:00Z"), ZoneOffset.UTC)
        repository.recordPubEntries(listOf(gilpinsBell))

        assertEquals(
            listOf("way/31235539"),
            repository.observeVisitHistory("Railway").first().map { it.summary.pubId }
        )
        assertEquals(
            listOf("relation/2981008"),
            repository.observeVisitHistory("wetherspoon").first().map { it.summary.pubId }
        )
        assertEquals(
            listOf("node/451152"),
            repository.observeVisitHistory("n3 1dh").first().map { it.summary.pubId }
        )
        assertTrue(repository.observeVisitHistory("DoesNotExist").first().isEmpty())
    }

    @Test
    fun escapeLikeQuery_escapesSqlWildcardsAndTrimsWhitespace() {
        assertEquals("", VisitRepository.escapeLikeQuery("   "))
        assertEquals("50\\%\\_\\\\pub", VisitRepository.escapeLikeQuery("  50%_\\pub  "))
    }
}
