package com.bradleytenuta.stoutandabout.pages.leaderboard

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bradleytenuta.stoutandabout.R
import com.bradleytenuta.stoutandabout.ui.components.RubberHoseCard
import com.bradleytenuta.stoutandabout.ui.components.RubberHoseStyle
import com.bradleytenuta.stoutandabout.ui.theme.LocalIsNightTheme

const val LEADERBOARD_GUEST_CARD_TEST_TAG = "leaderboard_guest_card"

@Composable
fun LeaderboardScreen() {
    val isNight = LocalIsNightTheme.current
    val inkColor = RubberHoseStyle.inkColor(isNight)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.Top
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Leaderboard",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(24.dp))

        RubberHoseCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = RubberHoseStyle.CelShadowOffset, bottom = RubberHoseStyle.CelShadowOffset)
                .testTag(LEADERBOARD_GUEST_CARD_TEST_TAG)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.mr_stout_talking),
                    contentDescription = "Mr Stout mascot",
                    modifier = Modifier.size(160.dp),
                    contentScale = ContentScale.Fit
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Global Rankings",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = inkColor,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Gosh, you're racking up points! Sign in to put your name on the board!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = inkColor,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
