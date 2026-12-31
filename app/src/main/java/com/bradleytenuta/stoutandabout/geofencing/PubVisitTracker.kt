package com.bradleytenuta.stoutandabout.geofencing

import com.bradleytenuta.stoutandabout.domain.Pub
import com.mapbox.geojson.Point
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Result of evaluating a single GPS fix against the [SpatialPubIndex].
 */
data class PubVisitUpdate(
    val newlyEnteredPubs: List<Pub>,
    val activePubs: List<Pub>,
    val activePubIds: Set<String>
)

/**
 * Tracks all currently active pub zones for the user's location and emits newly entered pubs
 * immediately with no dwell timer. Overlapping zones credit all matching pubs simultaneously.
 */
class PubVisitTracker {
    private val _activePubIds = MutableStateFlow<Set<String>>(emptySet())
    val activePubIds: StateFlow<Set<String>> = _activePubIds.asStateFlow()

    private val _activePubs = MutableStateFlow<List<Pub>>(emptyList())
    val activePubs: StateFlow<List<Pub>> = _activePubs.asStateFlow()

    fun onLocationUpdate(
        longitude: Double,
        latitude: Double,
        spatialIndex: SpatialPubIndex
    ): PubVisitUpdate {
        val matchingIndexed = spatialIndex.queryIndexedContaining(longitude, latitude)
        val newActiveIds = matchingIndexed.map { it.key }.toSet()
        val previousIds = _activePubIds.value

        val newlyEntered = matchingIndexed
            .filter { it.key !in previousIds }
            .map { it.pub }
        val currentActivePubs = matchingIndexed.map { it.pub }

        _activePubIds.value = newActiveIds
        _activePubs.value = currentActivePubs

        return PubVisitUpdate(
            newlyEnteredPubs = newlyEntered,
            activePubs = currentActivePubs,
            activePubIds = newActiveIds
        )
    }

    fun onLocationUpdate(
        point: Point,
        spatialIndex: SpatialPubIndex
    ): PubVisitUpdate = onLocationUpdate(point.longitude(), point.latitude(), spatialIndex)

    fun reset() {
        _activePubIds.value = emptySet()
        _activePubs.value = emptyList()
    }
}
