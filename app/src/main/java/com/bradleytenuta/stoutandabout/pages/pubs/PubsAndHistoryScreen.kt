package com.bradleytenuta.stoutandabout.pages.pubs

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bradleytenuta.stoutandabout.AppDependencies
import com.bradleytenuta.stoutandabout.PubDataStore
import com.bradleytenuta.stoutandabout.R
import com.bradleytenuta.stoutandabout.data.local.VisitedPubSummary
import com.bradleytenuta.stoutandabout.data.repository.VisitRepository
import com.bradleytenuta.stoutandabout.domain.Branding
import com.bradleytenuta.stoutandabout.ui.components.RubberHoseCard
import com.bradleytenuta.stoutandabout.ui.components.RubberHoseStyle
import com.bradleytenuta.stoutandabout.ui.theme.LocalIsNightTheme
import com.bradleytenuta.stoutandabout.ui.theme.RubberHoseBlack
import com.bradleytenuta.stoutandabout.ui.theme.RubberHoseParchment
import com.bradleytenuta.stoutandabout.ui.theme.RubberHoseWhite
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

const val PUBS_TAB_VISITED_TEST_TAG = "pubs_tab_visited"
const val PUBS_TAB_HISTORY_TEST_TAG = "pubs_tab_history"
const val VISITED_PUBS_UNIQUE_COUNT_TEST_TAG = "visited_pubs_unique_count"
const val VISITED_PUBS_PROGRESS_TEST_TAG = "visited_pubs_progress_text"
const val VISITED_PUBS_LIST_TEST_TAG = "visited_pubs_list"
const val VISITED_PUBS_EMPTY_STATE_TEST_TAG = "visited_pubs_empty_state"

enum class PubsSubTab(val label: String, val testTag: String) {
    VISITED_PUBS("Visited Pubs", PUBS_TAB_VISITED_TEST_TAG),
    VISIT_HISTORY("Visit History", PUBS_TAB_HISTORY_TEST_TAG)
}

@Composable
fun PubsAndHistoryScreen(
    visitRepository: VisitRepository? = null
) {
    val context = LocalContext.current
    val resolvedRepository = remember(context, visitRepository) {
        visitRepository ?: AppDependencies.getVisitRepository(context)
    }
    val visitedPubs by resolvedRepository.visitedPubs.collectAsState(initial = emptyList())
    val uniqueCount by resolvedRepository.uniqueVisitedPubCount.collectAsState(initial = 0)
    val allVisits by resolvedRepository.allVisits.collectAsState(initial = emptyList())
    val totalKnownPubs by PubDataStore.pubs.collectAsState()

    var selectedSubTab by rememberSaveable { mutableStateOf(PubsSubTab.VISITED_PUBS) }
    val isNight = LocalIsNightTheme.current

    val brandBitmaps = remember(context) {
        Branding.entries.associateWith { branding ->
            runCatching {
                context.assets.open(branding.iconPath).use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Pubs & History",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(12.dp))

        PubsSegmentedTabs(
            selectedTab = selectedSubTab,
            isNight = isNight,
            onSelectTab = { selectedSubTab = it }
        )

        Spacer(modifier = Modifier.height(16.dp))

        when (selectedSubTab) {
            PubsSubTab.VISITED_PUBS -> {
                VisitedPubsPassportContent(
                    visitedPubs = visitedPubs,
                    uniqueCount = uniqueCount,
                    totalKnownPubs = totalKnownPubs.size,
                    brandBitmaps = brandBitmaps,
                    isNight = isNight
                )
            }

            PubsSubTab.VISIT_HISTORY -> {
                VisitHistoryComingSoonContent(
                    totalVisitEvents = allVisits.size,
                    isNight = isNight
                )
            }
        }
    }
}

@Composable
private fun PubsSegmentedTabs(
    selectedTab: PubsSubTab,
    isNight: Boolean,
    onSelectTab: (PubsSubTab) -> Unit
) {
    val borderColor = RubberHoseStyle.inkColor(isNight)
    val trackColor = RubberHoseStyle.cardSurfaceColor(isNight)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RubberHoseStyle.CardShape,
        color = trackColor,
        border = BorderStroke(RubberHoseStyle.BorderWidth, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PubsSubTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val pillColor = if (isSelected) RubberHoseParchment else trackColor
                val textColor = when {
                    isSelected -> RubberHoseBlack
                    isNight -> RubberHoseWhite
                    else -> RubberHoseBlack
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(pillColor)
                        .then(
                            if (isSelected) {
                                Modifier.border(
                                    width = RubberHoseStyle.BorderWidth,
                                    color = borderColor,
                                    shape = RoundedCornerShape(12.dp)
                                )
                            } else {
                                Modifier
                            }
                        )
                        .clickable { onSelectTab(tab) }
                        .testTag(tab.testTag),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun VisitedPubsPassportContent(
    visitedPubs: List<VisitedPubSummary>,
    uniqueCount: Int,
    totalKnownPubs: Int,
    brandBitmaps: Map<Branding, ImageBitmap?>,
    isNight: Boolean
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag(VISITED_PUBS_LIST_TEST_TAG),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "passport_summary") {
            PassportDiscoveryCard(
                uniqueCount = uniqueCount,
                totalKnownPubs = totalKnownPubs,
                isNight = isNight
            )
        }

        if (visitedPubs.isEmpty()) {
            item(key = "empty_passport") {
                VisitedPubsEmptyStateCard(isNight = isNight)
            }
        } else {
            items(
                items = visitedPubs,
                key = { it.pubId }
            ) { summary ->
                VisitedPubPassportRow(
                    summary = summary,
                    brandBitmap = brandBitmaps[Branding.fromBrandName(summary.brand)]
                        ?: brandBitmaps[Branding.DEFAULT],
                    isNight = isNight
                )
            }
        }
    }
}

@Composable
private fun PassportDiscoveryCard(
    uniqueCount: Int,
    totalKnownPubs: Int,
    isNight: Boolean
) {
    val inkColor = RubberHoseStyle.inkColor(isNight)
    val progressFraction = if (totalKnownPubs > 0) {
        (uniqueCount.toFloat() / totalKnownPubs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val progressSummary = if (totalKnownPubs > 0) {
        "$uniqueCount of %,d pubs discovered".format(Locale.UK, totalKnownPubs)
    } else {
        "$uniqueCount pubs discovered"
    }
    val mrStoutNote = if (uniqueCount == 0) {
        "Oh boy! Step inside any pub on the map to stamp your passport!"
    } else {
        "Gosh, look at that collection! Keep exploring to fill your passport!"
    }

    RubberHoseCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = RubberHoseStyle.CelShadowOffset, bottom = RubberHoseStyle.CelShadowOffset)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PUB PASSPORT",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isNight) RubberHoseParchment else RubberHoseBlack
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = progressSummary,
                        modifier = Modifier.testTag(VISITED_PUBS_PROGRESS_TEST_TAG),
                        style = MaterialTheme.typography.bodyMedium,
                        color = inkColor
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RubberHoseParchment,
                    border = BorderStroke(RubberHoseStyle.BorderWidth, inkColor)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = uniqueCount.toString(),
                            modifier = Modifier.testTag(VISITED_PUBS_UNIQUE_COUNT_TEST_TAG),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = RubberHoseBlack
                        )
                        Text(
                            text = if (uniqueCount == 1) "PUB" else "PUBS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = RubberHoseBlack
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Inked Rubber Hose discovery progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isNight) RubberHoseBlack else RubberHoseWhite)
                    .border(
                        width = RubberHoseStyle.BorderWidth,
                        color = inkColor,
                        shape = RoundedCornerShape(8.dp)
                    )
            ) {
                val visualFill = when {
                    uniqueCount == 0 -> 0f
                    progressFraction < 0.04f -> 0.04f
                    else -> progressFraction
                }
                if (visualFill > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(visualFill)
                            .background(RubberHoseParchment)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = mrStoutNote,
                style = MaterialTheme.typography.bodySmall,
                color = inkColor
            )
        }
    }
}

@Composable
private fun VisitedPubPassportRow(
    summary: VisitedPubSummary,
    brandBitmap: ImageBitmap?,
    isNight: Boolean
) {
    val inkColor = RubberHoseStyle.inkColor(isNight)
    val branding = Branding.fromBrandName(summary.brand)
    val subtitleParts = buildList {
        summary.brand?.takeIf { it.isNotBlank() }?.let { add(it) }
        summary.postcode?.takeIf { it.isNotBlank() }?.let { add(it) }
    }
    val formattedFirstDate = remember(summary.firstVisitedLocalDate) {
        formatPassportDate(summary.firstVisitedLocalDate)
    }

    RubberHoseCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = RubberHoseStyle.CelShadowOffset, bottom = RubberHoseStyle.CelShadowOffset)
            .semantics(mergeDescendants = true) {}
            .testTag("visited_pub_card_${summary.pubId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Circular inked pub brand emblem
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(RubberHoseWhite)
                    .border(
                        width = RubberHoseStyle.BorderWidth,
                        color = inkColor,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (brandBitmap != null) {
                    Image(
                        bitmap = brandBitmap,
                        contentDescription = branding.brandName.ifEmpty { "Local Pub" } + " brand icon",
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Text(
                        text = summary.pubName.take(1).uppercase(Locale.UK),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = RubberHoseBlack
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary.pubName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = inkColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (subtitleParts.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitleParts.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isNight) RubberHoseParchment else RubberHoseBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "First visited: $formattedFirstDate",
                    modifier = Modifier.testTag("visited_pub_first_date_${summary.pubId}"),
                    style = MaterialTheme.typography.labelMedium,
                    color = inkColor
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Surface(
                shape = RubberHoseStyle.PillShape,
                color = RubberHoseParchment,
                border = BorderStroke(RubberHoseStyle.BorderWidth, inkColor)
            ) {
                Text(
                    text = if (summary.visitCount == 1) "1 visit" else "${summary.visitCount} visits",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = RubberHoseBlack
                )
            }
        }
    }
}

@Composable
private fun VisitedPubsEmptyStateCard(isNight: Boolean) {
    val inkColor = RubberHoseStyle.inkColor(isNight)

    RubberHoseCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = RubberHoseStyle.CelShadowOffset, bottom = RubberHoseStyle.CelShadowOffset)
            .testTag(VISITED_PUBS_EMPTY_STATE_TEST_TAG)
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
                modifier = Modifier.size(140.dp),
                contentScale = ContentScale.Fit
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "No Pubs Stamped Yet!",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = inkColor,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Oh boy! Head to the Map tab and step inside a pub zone — every pub you discover gets stamped right here!",
                style = MaterialTheme.typography.bodyMedium,
                color = inkColor,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun VisitHistoryComingSoonContent(
    totalVisitEvents: Int,
    isNight: Boolean
) {
    val inkColor = RubberHoseStyle.inkColor(isNight)

    RubberHoseCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = RubberHoseStyle.CelShadowOffset, bottom = RubberHoseStyle.CelShadowOffset)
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
                modifier = Modifier.size(140.dp),
                contentScale = ContentScale.Fit
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Searchable Visit History Coming Soon!",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = inkColor,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (totalVisitEvents == 0) {
                    "Every pub visit is already being saved locally — searchable visit timestamps will appear here soon!"
                } else {
                    "Good news, pal! $totalVisitEvents local visit(s) are already safely logged and ready for full Visit History!"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = inkColor,
                textAlign = TextAlign.Center
            )
        }
    }
}

internal fun formatPassportDate(localDateIso: String): String {
    return runCatching {
        val parsed = LocalDate.parse(localDateIso)
        parsed.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.UK))
    }.getOrDefault(localDateIso)
}
