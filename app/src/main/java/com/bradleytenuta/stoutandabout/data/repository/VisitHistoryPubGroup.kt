package com.bradleytenuta.stoutandabout.data.repository

import com.bradleytenuta.stoutandabout.data.local.PubVisitEntity
import com.bradleytenuta.stoutandabout.data.local.VisitedPubSummary

/**
 * Aggregated Visit History entry for a single pub pairing its [VisitedPubSummary] stats
 * (`visitCount`, `lastVisitedAtEpochMs`, etc.) with its reverse-chronological visit timestamps.
 */
data class VisitHistoryPubGroup(
    val summary: VisitedPubSummary,
    val visits: List<PubVisitEntity>
)
