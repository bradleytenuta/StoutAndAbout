package com.bradleytenuta.stoutandabout.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.SportsBar
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bradleytenuta.stoutandabout.domain.PuckModel
import com.bradleytenuta.stoutandabout.pages.leaderboard.LeaderboardScreen
import com.bradleytenuta.stoutandabout.pages.map.MapScreen
import com.bradleytenuta.stoutandabout.pages.pubs.PubsAndHistoryScreen
import com.bradleytenuta.stoutandabout.ui.components.RubberHoseStyle
import com.bradleytenuta.stoutandabout.ui.theme.LocalIsNightTheme
import com.bradleytenuta.stoutandabout.ui.theme.RubberHoseBlack
import com.bradleytenuta.stoutandabout.ui.theme.RubberHoseParchment
import com.bradleytenuta.stoutandabout.ui.theme.RubberHoseWhite

const val NAV_TAB_MAP_TEST_TAG = "nav_tab_map"
const val NAV_TAB_PUBS_TEST_TAG = "nav_tab_pubs"
const val NAV_TAB_LEADERBOARD_TEST_TAG = "nav_tab_leaderboard"

enum class MainTab(
    val label: String,
    val icon: ImageVector,
    val testTag: String
) {
    MAP("Map", Icons.Default.Map, NAV_TAB_MAP_TEST_TAG),
    PUBS_AND_HISTORY("Pubs & History", Icons.Default.SportsBar, NAV_TAB_PUBS_TEST_TAG),
    LEADERBOARD("Leaderboard", Icons.Default.EmojiEvents, NAV_TAB_LEADERBOARD_TEST_TAG)
}

/**
 * Main post-onboarding scaffold hosting the Google Maps-style Bottom Navigation Bar
 * above system navigation insets without obscuring Mapbox Logo or Attribution.
 */
@Composable
fun MainScaffold(
    selectedPuckModel: PuckModel
) {
    var selectedTab by rememberSaveable { mutableStateOf(MainTab.MAP) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            StoutBottomNavigationBar(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            when (selectedTab) {
                MainTab.MAP -> MapScreen().Content(puckModel = selectedPuckModel)
                MainTab.PUBS_AND_HISTORY -> PubsAndHistoryScreen()
                MainTab.LEADERBOARD -> LeaderboardScreen()
            }
        }
    }
}

@Composable
private fun StoutBottomNavigationBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    val isNight = LocalIsNightTheme.current
    val containerColor = RubberHoseStyle.cardSurfaceColor(isNight)
    val inkColor = RubberHoseStyle.inkColor(isNight)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = containerColor,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            HorizontalDivider(
                thickness = RubberHoseStyle.BorderWidth,
                color = inkColor
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val pillColor = if (isSelected) RubberHoseParchment else containerColor
                    val itemContentColor = when {
                        isSelected -> RubberHoseBlack
                        isNight -> RubberHoseWhite
                        else -> RubberHoseBlack
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clip(RubberHoseStyle.CardShape)
                            .background(pillColor)
                            .then(
                                if (isSelected) {
                                    Modifier.border(
                                        width = RubberHoseStyle.BorderWidth,
                                        color = inkColor,
                                        shape = RubberHoseStyle.CardShape
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .clickable { onSelectTab(tab) }
                            .testTag(tab.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = itemContentColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold
                            ),
                            color = itemContentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
