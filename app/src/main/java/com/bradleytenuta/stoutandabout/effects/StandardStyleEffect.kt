package com.bradleytenuta.stoutandabout.effects

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.bradleytenuta.stoutandabout.util.AppClock
import com.mapbox.maps.extension.compose.style.BooleanValue
import com.mapbox.maps.extension.compose.style.standard.LightPresetValue
import com.mapbox.maps.extension.compose.style.standard.MapboxStandardStyle
import com.mapbox.maps.extension.compose.style.standard.rememberStandardStyleState

@Composable
fun StandardStyleEffect() {
    val lightPreset = remember {
        val hour = AppClock.currentLocalTime().hour
        when (hour) {
            in 6..8 -> LightPresetValue.DAWN
            in 9..17 -> LightPresetValue.DAY
            in 18..20 -> LightPresetValue.DUSK
            else -> LightPresetValue.NIGHT
        }
    }

    val standardStyleState = rememberStandardStyleState {
        configurationsState.lightPreset = lightPreset
        configurationsState.show3dObjects = BooleanValue(true)
    }

    MapboxStandardStyle(standardStyleState = standardStyleState)
}
