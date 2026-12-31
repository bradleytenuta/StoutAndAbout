package com.bradleytenuta.stoutandabout

import android.content.Context
import android.util.Log
import com.bradleytenuta.stoutandabout.domain.Pub
import com.bradleytenuta.stoutandabout.geofencing.PubVisitTracker
import com.bradleytenuta.stoutandabout.geofencing.SpatialPubIndex
import com.mapbox.geojson.Feature
import com.mapbox.geojson.FeatureCollection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.InputStreamReader

/**
 * Global singleton store for Pub data, its shared [SpatialPubIndex], and active pub visit state.
 */
object PubDataStore {
    private const val TAG = "PubDataStore"
    private val initMutex = Mutex()

    private val _pubs = MutableStateFlow<List<Pub>>(emptyList())
    val pubs: StateFlow<List<Pub>> = _pubs.asStateFlow()

    private val _spatialIndex = MutableStateFlow(SpatialPubIndex.EMPTY)
    val spatialIndex: StateFlow<SpatialPubIndex> = _spatialIndex.asStateFlow()

    val visitTracker: PubVisitTracker = PubVisitTracker()
    val activePubs: StateFlow<List<Pub>> = visitTracker.activePubs
    val activePubIds: StateFlow<Set<String>> = visitTracker.activePubIds

    /**
     * Initializes the store by reading the GeoJSON file from assets on [Dispatchers.IO]
     * and precomputing the buffered JTS [SpatialPubIndex] once on [Dispatchers.Default].
     */
    suspend fun initialize(context: Context, forceReload: Boolean = false) {
        initMutex.withLock {
            if (!forceReload && !_spatialIndex.value.isEmpty()) {
                return
            }
            try {
                val rawJson = withContext(Dispatchers.IO) {
                    context.assets.open("london-pubs.geojson").use { inputStream ->
                        InputStreamReader(inputStream).readText()
                    }
                }

                val (loadedPubs, builtIndex) = withContext(Dispatchers.Default) {
                    val featureCollection = FeatureCollection.fromJson(rawJson)
                    val pubsList = featureCollection.features()?.map { Pub(it) } ?: emptyList()
                    val index = SpatialPubIndex.build(pubsList)
                    pubsList to index
                }

                _pubs.value = loadedPubs
                _spatialIndex.value = builtIndex
                Log.d(
                    TAG,
                    "Successfully loaded ${loadedPubs.size} pubs and indexed ${builtIndex.size} zones."
                )
            } catch (e: Exception) {
                Log.e(TAG, "Error loading pubs GeoJSON", e)
            }
        }
    }

    /**
     * Replaces the loaded pubs and rebuilds [spatialIndex] from an explicit list of features.
     * Intended for instrumentation tests (e.g., synthetic overlapping pub zones).
     */
    internal fun setFeaturesForTesting(features: List<Feature>) {
        val loadedPubs = features.map { Pub(it) }
        val builtIndex = SpatialPubIndex.build(loadedPubs)
        _pubs.value = loadedPubs
        _spatialIndex.value = builtIndex
        visitTracker.reset()
    }
}
