package com.bradleytenuta.stoutandabout.pages.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.bradleytenuta.stoutandabout.AppDependencies
import com.bradleytenuta.stoutandabout.PubDataStore
import com.bradleytenuta.stoutandabout.data.repository.VisitRepository
import com.bradleytenuta.stoutandabout.domain.PuckModel
import com.bradleytenuta.stoutandabout.effects.SnackbarHost
import com.bradleytenuta.stoutandabout.geofencing.MrStoutCopy
import com.bradleytenuta.stoutandabout.geofencing.PubVisitTracker
import com.mapbox.maps.MapboxExperimental
import com.mapbox.maps.extension.compose.animation.viewport.rememberMapViewportState
import kotlinx.coroutines.launch

class MapScreen {
    @OptIn(MapboxExperimental::class)
    @Composable
    fun Content(
        puckModel: PuckModel = PuckModel.BEER_BOTTLE,
        visitTracker: PubVisitTracker = PubDataStore.visitTracker,
        visitRepository: VisitRepository? = null
    ) {
        val context = LocalContext.current
        val resolvedVisitRepository = remember(context, visitRepository) {
            visitRepository ?: AppDependencies.getVisitRepository(context)
        }
        val mapViewportState = rememberMapViewportState()
        var isFreeRoam by remember { mutableStateOf(false) }
        val snackbarHostState = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()

        Box(modifier = Modifier.fillMaxSize()) {
            StoutAndAboutMap(
                mapViewportState = mapViewportState,
                isFreeRoam = isFreeRoam,
                puckModel = puckModel,
                visitTracker = visitTracker,
                onPubsEntered = { newlyEnteredPubs ->
                    // Persist every confirmed pub entry immediately (including overlaps)
                    // on applicationScope so tab switches never cancel the Room write.
                    AppDependencies.applicationScope.launch {
                        resolvedVisitRepository.recordPubEntries(newlyEnteredPubs)
                    }

                    val message = MrStoutCopy.pubEntryMessage(newlyEnteredPubs)
                    if (message != null) {
                        scope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(
                                message = message,
                                duration = SnackbarDuration.Short
                            )
                        }
                    }
                }
            )

            FreeRoamButton(
                isFreeRoam = isFreeRoam,
                onClick = {
                    isFreeRoam = !isFreeRoam
                    scope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        val message = if (isFreeRoam) "Entering free roam" else "Entering follow"
                        snackbarHostState.showSnackbar(message)
                    }
                }
            )

            SnackbarHost(hostState = snackbarHostState)
        }
    }
}
