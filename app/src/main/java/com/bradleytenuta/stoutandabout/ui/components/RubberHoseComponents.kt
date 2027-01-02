package com.bradleytenuta.stoutandabout.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bradleytenuta.stoutandabout.ui.theme.LocalIsNightTheme
import com.bradleytenuta.stoutandabout.ui.theme.RubberHoseBlack
import com.bradleytenuta.stoutandabout.ui.theme.RubberHoseParchment
import com.bradleytenuta.stoutandabout.ui.theme.RubberHoseWhite

/**
 * Shared 1930s Rubber Hose visual tokens strictly derived from the 3-color brand palette.
 */
object RubberHoseStyle {
    val BorderWidth: Dp = 2.dp
    val CelShadowOffset: Dp = 3.dp
    val CardShape: RoundedCornerShape = RoundedCornerShape(16.dp)
    val PillShape: RoundedCornerShape = RoundedCornerShape(24.dp)

    fun cardSurfaceColor(isNight: Boolean): Color =
        if (isNight) RubberHoseBlack else RubberHoseWhite

    fun inkColor(isNight: Boolean): Color =
        if (isNight) RubberHoseWhite else RubberHoseBlack

    fun shadowColor(isNight: Boolean): Color =
        if (isNight) RubberHoseParchment else RubberHoseBlack

    fun accentBackgroundColor(): Color = RubberHoseParchment

    fun accentContentColor(): Color = RubberHoseBlack
}

/**
 * Rubber Hose card container with a crisp 2.dp ink outline and solid 3.dp bottom-right cel shadow.
 */
@Composable
fun RubberHoseCard(
    modifier: Modifier = Modifier,
    shape: Shape = RubberHoseStyle.CardShape,
    containerColor: Color? = null,
    borderColor: Color? = null,
    shadowColor: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isNight = LocalIsNightTheme.current
    val resolvedSurface = containerColor ?: RubberHoseStyle.cardSurfaceColor(isNight)
    val resolvedBorder = borderColor ?: RubberHoseStyle.inkColor(isNight)
    val resolvedShadow = shadowColor ?: RubberHoseStyle.shadowColor(isNight)

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = RubberHoseStyle.CelShadowOffset, y = RubberHoseStyle.CelShadowOffset)
                .background(color = resolvedShadow, shape = shape)
        )
        Surface(
            shape = shape,
            color = resolvedSurface,
            border = BorderStroke(RubberHoseStyle.BorderWidth, resolvedBorder),
            shadowElevation = 0.dp
        ) {
            Box(content = content)
        }
    }
}
