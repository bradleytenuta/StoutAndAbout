package com.bradleytenuta.stoutandabout.effects

import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.bradleytenuta.stoutandabout.PubDataStore
import com.bradleytenuta.stoutandabout.domain.Branding
import com.mapbox.maps.MapboxDelicateApi
import com.mapbox.maps.MapboxExperimental
import com.mapbox.maps.extension.compose.annotation.generated.PointAnnotationGroup
import com.mapbox.maps.extension.compose.style.ColorValue
import com.mapbox.maps.extension.compose.style.DoubleValue
import com.mapbox.maps.extension.compose.style.layers.generated.FillExtrusionLayer
import com.mapbox.maps.extension.compose.style.sources.GeoJSONData
import com.mapbox.maps.extension.compose.style.sources.generated.GeoJsonSourceState
import com.mapbox.maps.plugin.annotation.generated.PointAnnotationOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(MapboxExperimental::class, MapboxDelicateApi::class)
@Composable
fun PubPolygonsEffect() {
    val spatialIndex by PubDataStore.spatialIndex.collectAsState()
    // Avoid rememberGeoJsonSourceState() here: it uses rememberSaveable and tries to parcel
    // ~9.8 MB of buffered GeoJSON features into SavedInstanceState on Activity stop, causing
    // TransactionTooLargeException (1 MB Binder limit). PubDataStore already retains the data.
    val sourceState = remember { GeoJsonSourceState(sourceId = "pubs-geojson-source") }
    val context = LocalContext.current

    val brandingIcons = remember(context) {
        Branding.entries.associateWith { branding ->
            context.assets.open(branding.iconPath).use {
                BitmapFactory.decodeStream(it)
            }
        }
    }

    var iconMarkers by remember { mutableStateOf<List<PointAnnotationOptions>>(emptyList()) }

    LaunchedEffect(spatialIndex, brandingIcons) {
        val (displayFeatures, computedIcons) = withContext(Dispatchers.Default) {
            val tempIconMarkers = ArrayList<PointAnnotationOptions>(spatialIndex.indexedPubs.size)

            spatialIndex.indexedPubs.forEach { indexed ->
                val markerPoint = indexed.centroid ?: return@forEach
                val brandEnum = Branding.fromBrandName(indexed.pub.brand)
                val iconBitmap = brandingIcons[brandEnum] ?: return@forEach

                tempIconMarkers.add(
                    PointAnnotationOptions()
                        .withPoint(markerPoint)
                        .withIconImage(iconBitmap)
                        .withIconSize(0.5)
                )
            }

            spatialIndex.displayFeatures to tempIconMarkers
        }

        sourceState.data = GeoJSONData(displayFeatures)
        iconMarkers = computedIcons
        Log.d(
            "PubPolygonsEffect",
            "Rendered ${displayFeatures.size} buffered pub zones and ${iconMarkers.size} brand icons"
        )
    }

    FillExtrusionLayer(
        sourceState = sourceState,
        layerId = "pubs-extrusion-layer"
    ) {
        fillExtrusionColor = ColorValue(Color(0xFFD8BFD8))
        fillExtrusionHeight = DoubleValue(100.0)
        fillExtrusionOpacity = DoubleValue(0.9)
        fillExtrusionBase = DoubleValue(0.0)
    }

    PointAnnotationGroup(
        annotations = iconMarkers,
        annotationConfig = null
    ) {
        maxZoom = 20.0
    }
}
