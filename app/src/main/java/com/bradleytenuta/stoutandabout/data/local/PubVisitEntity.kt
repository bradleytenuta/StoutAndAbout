package com.bradleytenuta.stoutandabout.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Local offline-first record of a single confirmed pub zone entry.
 * Powers both the Visited Pubs passport (`GROUP BY pubId`, R7) and chronological Visit History (R8).
 */
@Entity(
    tableName = "pub_visits",
    indices = [
        Index(value = ["pubId"]),
        Index(value = ["enteredAtEpochMs"]),
        Index(value = ["localDate"])
    ]
)
data class PubVisitEntity(
    @PrimaryKey
    val visitId: String,
    val pubId: String,
    val pubName: String,
    val brand: String?,
    val postcode: String?,
    val enteredAtEpochMs: Long,
    val localDate: String,
    val synced: Boolean = false
)
