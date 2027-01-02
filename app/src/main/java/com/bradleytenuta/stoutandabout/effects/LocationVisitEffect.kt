package com.bradleytenuta.stoutandabout.effects

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import com.bradleytenuta.stoutandabout.PubDataStore
import com.bradleytenuta.stoutandabout.domain.Pub
import com.bradleytenuta.stoutandabout.geofencing.PubVisitTracker
import com.mapbox.geojson.Point
import com.mapbox.maps.MapboxExperimental
import com.mapbox.maps.MapView
import com.mapbox.maps.extension.compose.MapEffect
import com.mapbox.maps.plugin.locationcomponent.OnIndicatorPositionChangedListener
import com.mapbox.maps.plugin.locationcomponent.location

@OptIn(MapboxExperimental::class)
@Composable
fun LocationVisitEffect(
    onPubsEntered: (List<Pub>) -> Unit,
    visitTracker: PubVisitTracker = PubDataStore.visitTracker
) {
    val spatialIndex by PubDataStore.spatialIndex.collectAsState()
    val currentSpatialIndex by rememberUpdatedState(spatialIndex)
    val currentOnPubsEntered by rememberUpdatedState(onPubsEntered)
    var lastKnownPoint by remember { mutableStateOf<Point?>(null) }

    // Capture the MapView instance
    var mapViewInstance by remember { mutableStateOf<MapView?>(null) }
    MapEffect(Unit) { mapView ->
        mapViewInstance = mapView
    }

    // Re-evaluate the latest GPS fix once the spatial index finishes loading or updates.
    LaunchedEffect(spatialIndex, visitTracker) {
        val point = lastKnownPoint
        if (point != null && !spatialIndex.isEmpty()) {
            val update = visitTracker.onLocationUpdate(point, spatialIndex)
            if (update.newlyEnteredPubs.isNotEmpty()) {
                currentOnPubsEntered(update.newlyEnteredPubs)
            }
        }
    }

    val mapView = mapViewInstance ?: return

    DisposableEffect(mapView, visitTracker) {
        val listener = OnIndicatorPositionChangedListener { point ->
            lastKnownPoint = point
            val index = currentSpatialIndex
            if (!index.isEmpty()) {
                val update = visitTracker.onLocationUpdate(point, index)
                if (update.newlyEnteredPubs.isNotEmpty()) {
                    Log.d(
                        "LocationVisitEffect",
                        "Entered pubs: ${update.newlyEnteredPubs.joinToString { it.displayName }}"
                    )
                    currentOnPubsEntered(update.newlyEnteredPubs)
                }
            }
        }

        mapView.location.addOnIndicatorPositionChangedListener(listener)

        onDispose {
            mapView.location.removeOnIndicatorPositionChangedListener(listener)
        }
    }
}
