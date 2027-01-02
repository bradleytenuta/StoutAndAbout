package com.bradleytenuta.stoutandabout.pages.map

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bradleytenuta.stoutandabout.ui.components.RubberHoseStyle
import com.bradleytenuta.stoutandabout.ui.theme.LocalIsNightTheme
import com.bradleytenuta.stoutandabout.ui.theme.RubberHoseBlack
import com.bradleytenuta.stoutandabout.ui.theme.RubberHoseParchment
import com.bradleytenuta.stoutandabout.ui.theme.RubberHoseWhite

@Composable
fun BoxScope.FreeRoamButton(
    isFreeRoam: Boolean,
    onClick: () -> Unit
) {
    val isNight = LocalIsNightTheme.current
    val containerColor = when {
        isFreeRoam -> RubberHoseParchment
        isNight -> RubberHoseBlack
        else -> RubberHoseWhite
    }
    val contentColor = when {
        isFreeRoam -> RubberHoseBlack
        isNight -> RubberHoseWhite
        else -> RubberHoseBlack
    }
    val borderColor = RubberHoseStyle.inkColor(isNight)

    FloatingActionButton(
        onClick = onClick,
        shape = CircleShape,
        containerColor = containerColor,
        contentColor = contentColor,
        elevation = FloatingActionButtonDefaults.elevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp
        ),
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(16.dp)
            .size(56.dp)
            .border(
                width = RubberHoseStyle.BorderWidth,
                color = borderColor,
                shape = CircleShape
            )
    ) {
        Icon(
            imageVector = if (isFreeRoam) Icons.Default.MyLocation else Icons.Default.Explore,
            contentDescription = if (isFreeRoam) "Reset to Follow Mode" else "Enter Free Roam"
        )
    }
}
