package com.bradleytenuta.stoutandabout.data.local

/**
 * Aggregated unique pub passport row produced by `GROUP BY pubId` over `pub_visits`.
 */
data class VisitedPubSummary(
    val pubId: String,
    val pubName: String,
    val brand: String?,
    val postcode: String?,
    val visitCount: Int,
    val firstVisitedAtEpochMs: Long,
    val lastVisitedAtEpochMs: Long,
    val firstVisitedLocalDate: String,
    val lastVisitedLocalDate: String
)
