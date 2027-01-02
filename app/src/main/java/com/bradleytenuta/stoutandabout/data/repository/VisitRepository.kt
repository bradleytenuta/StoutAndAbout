package com.bradleytenuta.stoutandabout.data.repository

import com.bradleytenuta.stoutandabout.data.local.PubVisitDao
import com.bradleytenuta.stoutandabout.data.local.PubVisitEntity
import com.bradleytenuta.stoutandabout.data.local.VisitedPubSummary
import com.bradleytenuta.stoutandabout.domain.Pub
import com.bradleytenuta.stoutandabout.util.AppClock
import kotlinx.coroutines.flow.Flow
import java.time.Clock
import java.time.LocalDate
import java.util.UUID

/**
 * Offline-first repository for recording confirmed pub entries and observing visited pubs.
 */
class VisitRepository(
    private val pubVisitDao: PubVisitDao,
    private val clockProvider: () -> Clock = { AppClock.clock },
    private val uuidProvider: () -> String = { UUID.randomUUID().toString() }
) {
    val visitedPubs: Flow<List<VisitedPubSummary>> = pubVisitDao.observeVisitedPubs()

    val uniqueVisitedPubCount: Flow<Int> = pubVisitDao.observeUniqueVisitedPubCount()

    val allVisits: Flow<List<PubVisitEntity>> = pubVisitDao.observeAllVisits()

    /**
     * Records every confirmed pub entry immediately (including all pubs when zones overlap).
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
}
