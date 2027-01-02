package com.bradleytenuta.stoutandabout.data.repository

import com.bradleytenuta.stoutandabout.data.local.PubVisitDao
import com.bradleytenuta.stoutandabout.data.local.PubVisitEntity
import com.bradleytenuta.stoutandabout.data.local.VisitedPubSummary
import com.bradleytenuta.stoutandabout.domain.Pub
import com.bradleytenuta.stoutandabout.util.AppClock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.Clock
import java.time.LocalDate
import java.util.UUID

/**
 * Offline-first repository for recording confirmed pub entries and observing both the
 * unique Visited Pubs passport (R7) and searchable chronological Visit History (R8).
 */
class VisitRepository(
    private val pubVisitDao: PubVisitDao,
    private val clockProvider: () -> Clock = { AppClock.clock },
    private val uuidProvider: () -> String = { UUID.randomUUID().toString() }
) {
    val visitedPubs: Flow<List<VisitedPubSummary>> = pubVisitDao.observeVisitedPubs()

    val uniqueVisitedPubCount: Flow<Int> = pubVisitDao.observeUniqueVisitedPubCount()

    val totalVisitCount: Flow<Int> = pubVisitDao.observeTotalVisitCount()

    val allVisits: Flow<List<PubVisitEntity>> = pubVisitDao.observeAllVisits()

    /**
     * Observes searchable chronological Visit History grouped by pub (ordered by most recent visit
     * first), with live filtering across `pubName`, `brand`, and `postcode`.
     */
    fun observeVisitHistory(searchQuery: String = ""): Flow<List<VisitHistoryPubGroup>> {
        val escaped = escapeLikeQuery(searchQuery)
        return combine(
            pubVisitDao.searchVisitedPubs(escaped),
            pubVisitDao.searchAllVisits(escaped)
        ) { summaries, matchingVisits ->
            val visitsByPubId = matchingVisits.groupBy { it.pubId }
            summaries.map { summary ->
                VisitHistoryPubGroup(
                    summary = summary,
                    visits = visitsByPubId[summary.pubId]
                        ?.sortedByDescending { it.enteredAtEpochMs }
                        .orEmpty()
                )
            }
        }
    }

    fun observeVisitsForPub(pubId: String): Flow<List<PubVisitEntity>> =
        pubVisitDao.observeVisitsForPub(pubId)

    /**
     * Records every confirmed pub entry immediately (including all pubs when zones overlap
     * and repeat same-day visits after leaving and re-entering a pub zone).
     */
    suspend fun recordPubEntries(pubs: List<Pub>): List<PubVisitEntity> {
        if (pubs.isEmpty()) return emptyList()

        val activeClock = clockProvider()
        val enteredAtEpochMs = activeClock.millis()
        val localDate = LocalDate.now(activeClock).toString()

        val entities = pubs.map { pub ->
            PubVisitEntity(
                visitId = uuidProvider(),
                pubId = pub.canonicalId,
                pubName = pub.displayName,
                brand = pub.brand?.trim()?.takeIf { it.isNotEmpty() },
                postcode = pub.postcode?.trim()?.takeIf { it.isNotEmpty() },
                enteredAtEpochMs = enteredAtEpochMs,
                localDate = localDate,
                synced = false
            )
        }

        pubVisitDao.insertVisits(entities)
        return entities
    }

    suspend fun getAllVisitsOnce(): List<PubVisitEntity> = pubVisitDao.getAllVisitsOnce()

    suspend fun clearAllVisits() {
        pubVisitDao.clearAllVisits()
    }

    companion object {
        internal fun escapeLikeQuery(rawQuery: String): String {
            return rawQuery
                .trim()
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_")
        }
    }
}
