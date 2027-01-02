package com.bradleytenuta.stoutandabout.pages.map

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bradleytenuta.stoutandabout.PubDataStore
import com.bradleytenuta.stoutandabout.domain.Pub
import com.bradleytenuta.stoutandabout.domain.PuckModel
import com.bradleytenuta.stoutandabout.effects.FreeRoamEffect
import com.bradleytenuta.stoutandabout.effects.LocationVisitEffect
import com.bradleytenuta.stoutandabout.effects.PubPolygonsEffect
import com.bradleytenuta.stoutandabout.effects.StandardStyleEffect
import com.bradleytenuta.stoutandabout.geofencing.PubVisitTracker
import com.mapbox.maps.MapboxExperimental
import com.mapbox.maps.extension.compose.MapEffect
import com.mapbox.maps.extension.compose.MapboxMap
import com.mapbox.maps.extension.compose.animation.viewport.MapViewportState
import com.mapbox.maps.plugin.LocationPuck3D
import com.mapbox.maps.plugin.PuckBearing
import com.mapbox.maps.plugin.locationcomponent.location

@OptIn(MapboxExperimental::class)
@Composable
fun StoutAndAboutMap(
    mapViewportState: MapViewportState,
    isFreeRoam: Boolean,
    modifier: Modifier = Modifier,
    puckModel: PuckModel,
    onPubsEntered: (List<Pub>) -> Unit = {},
    visitTracker: PubVisitTracker = PubDataStore.visitTracker
) {
    MapboxMap(
        modifier = modifier.fillMaxSize(),
        mapViewportState = mapViewportState,
        compass = {},
        scaleBar = {},
        logo = {
            Logo(contentPadding = PaddingValues(start = 12.dp, bottom = 12.dp))
        },
        attribution = {
            Attribution(contentPadding = PaddingValues(start = 100.dp, bottom = 12.dp))
        }
    ) {
        StandardStyleEffect()
        PubPolygonsEffect()
        LocationVisitEffect(
            onPubsEntered = onPubsEntered,
            visitTracker = visitTracker
        )
        FreeRoamEffect(isFreeRoam = isFreeRoam, mapViewportState = mapViewportState)

        MapEffect(puckModel) { mapView ->
            mapView.location.updateSettings {
                enabled = true
                puckBearingEnabled = true
                puckBearing = PuckBearing.HEADING
                locationPuck = LocationPuck3D(
                    modelUri = puckModel.uri,
                    modelScale = puckModel.scale,
                    modelRotation = puckModel.rotation
                )
            }
        }
    }
}
