package com.bradleytenuta.stoutandabout.pages.pubs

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bradleytenuta.stoutandabout.R
import com.bradleytenuta.stoutandabout.data.local.VisitedPubSummary
import com.bradleytenuta.stoutandabout.data.repository.VisitHistoryPubGroup
import com.bradleytenuta.stoutandabout.data.repository.VisitRepository
import com.bradleytenuta.stoutandabout.domain.Branding
import com.bradleytenuta.stoutandabout.ui.components.RubberHoseCard
import com.bradleytenuta.stoutandabout.ui.components.RubberHoseStyle
import com.bradleytenuta.stoutandabout.ui.theme.RubberHoseBlack
import com.bradleytenuta.stoutandabout.ui.theme.RubberHoseParchment
import com.bradleytenuta.stoutandabout.ui.theme.RubberHoseWhite
import com.bradleytenuta.stoutandabout.util.AppClock
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

const val VISIT_HISTORY_SEARCH_INPUT_TEST_TAG = "visit_history_search_input"
const val VISIT_HISTORY_SEARCH_CLEAR_TEST_TAG = "visit_history_search_clear"
const val VISIT_HISTORY_STATS_CARD_TEST_TAG = "visit_history_stats_card"
const val VISIT_HISTORY_TOTAL_VISITS_TEST_TAG = "visit_history_total_visits"
const val VISIT_HISTORY_LIST_TEST_TAG = "visit_history_list"
const val VISIT_HISTORY_EMPTY_STATE_TEST_TAG = "visit_history_empty_state"
const val VISIT_HISTORY_NO_MATCHES_TEST_TAG = "visit_history_no_matches"

fun visitHistoryCardTestTag(pubId: String): String = "visit_history_card_$pubId"
fun visitHistoryCountTestTag(pubId: String): String = "visit_history_count_$pubId"
fun visitHistoryToggleTestTag(pubId: String): String = "visit_history_toggle_$pubId"
fun visitHistoryTimestampTestTag(pubId: String): String = "visit_history_timestamp_$pubId"

@Composable
fun VisitHistoryTabContent(
    visitRepository: VisitRepository,
    allVisitedPubs: List<VisitedPubSummary>,
    totalVisits: Int,
    uniquePubCount: Int,
    brandBitmaps: Map<Branding, ImageBitmap?>,
    isNight: Boolean
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var expandedPubIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val historyFlow = remember(visitRepository, searchQuery) {
        visitRepository.observeVisitHistory(searchQuery)
    }
    val historyGroups by historyFlow.collectAsState(initial = emptyList())

    val topLocalPub = remember(allVisitedPubs) {
        allVisitedPubs.maxWithOrNull(
            compareBy<VisitedPubSummary> { it.visitCount }
                .thenBy { it.lastVisitedAtEpochMs }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        VisitHistorySearchBar(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            isNight = isNight
        )

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag(VISIT_HISTORY_LIST_TEST_TAG),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "visit_history_stats") {
                VisitHistoryStatsCard(
                    totalVisits = totalVisits,
                    uniquePubCount = uniquePubCount,
                    topLocalPub = topLocalPub,
                    isNight = isNight
                )
            }

            when {
                totalVisits == 0 -> {
                    item(key = "visit_history_empty") {
                        VisitHistoryEmptyCard(isNight = isNight)
                    }
                }

                historyGroups.isEmpty() && searchQuery.isNotBlank() -> {
                    item(key = "visit_history_no_matches") {
                        VisitHistoryNoMatchesCard(
                            query = searchQuery.trim(),
                            isNight = isNight
                        )
                    }
                }

                else -> {
                    items(
                        items = historyGroups,
                        key = { it.summary.pubId }
                    ) { group ->
                        val pubId = group.summary.pubId
                        val isExpanded = pubId in expandedPubIds
                        VisitHistoryPubCard(
                            group = group,
                            brandBitmap = brandBitmaps[Branding.fromBrandName(group.summary.brand)]
                                ?: brandBitmaps[Branding.DEFAULT],
                            isExpanded = isExpanded,
                            onToggleExpand = {
                                expandedPubIds = if (isExpanded) {
                                    expandedPubIds - pubId
                                } else {
                                    expandedPubIds + pubId
                                }
                            },
                            isNight = isNight
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VisitHistorySearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    isNight: Boolean
) {
    val containerColor = RubberHoseStyle.cardSurfaceColor(isNight)
    val inkColor = RubberHoseStyle.inkColor(isNight)
    val focusedBorder = if (isNight) RubberHoseParchment else RubberHoseBlack

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .border(
                width = RubberHoseStyle.BorderWidth,
                color = inkColor,
                shape = RubberHoseStyle.CardShape
            )
            .testTag(VISIT_HISTORY_SEARCH_INPUT_TEST_TAG),
        singleLine = true,
        shape = RubberHoseStyle.CardShape,
        textStyle = MaterialTheme.typography.bodyMedium.copy(
            color = inkColor,
            fontWeight = FontWeight.Bold
        ),
        placeholder = {
            Text(
                text = "Search pub, brand, or postcode...",
                style = MaterialTheme.typography.bodyMedium,
                color = inkColor.copy(alpha = 0.6f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search visit history",
                tint = inkColor
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.testTag(VISIT_HISTORY_SEARCH_CLEAR_TEST_TAG)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear search",
                        tint = inkColor
                    )
                }
            }
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = containerColor,
            unfocusedContainerColor = containerColor,
            focusedBorderColor = focusedBorder,
            unfocusedBorderColor = inkColor,
            focusedTextColor = inkColor,
            unfocusedTextColor = inkColor,
            cursorColor = focusedBorder
        )
    )
}

@Composable
private fun VisitHistoryStatsCard(
    totalVisits: Int,
    uniquePubCount: Int,
    topLocalPub: VisitedPubSummary?,
    isNight: Boolean
) {
    val inkColor = RubberHoseStyle.inkColor(isNight)

    RubberHoseCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = RubberHoseStyle.CelShadowOffset, bottom = RubberHoseStyle.CelShadowOffset)
            .testTag(VISIT_HISTORY_STATS_CARD_TEST_TAG)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Text(
                text = "VISIT STATS",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = if (isNight) RubberHoseParchment else RubberHoseBlack
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VisitStatBadge(
                    value = totalVisits.toString(),
                    label = if (totalVisits == 1) "TOTAL VISIT" else "TOTAL VISITS",
                    valueTestTag = VISIT_HISTORY_TOTAL_VISITS_TEST_TAG,
                    inkColor = inkColor,
                    modifier = Modifier.weight(1f)
                )

                VisitStatBadge(
                    value = uniquePubCount.toString(),
                    label = if (uniquePubCount == 1) "UNIQUE PUB" else "UNIQUE PUBS",
                    valueTestTag = null,
                    inkColor = inkColor,
                    modifier = Modifier.weight(1f)
                )
            }

            if (topLocalPub != null) {
                Spacer(modifier = Modifier.height(10.dp))
                val visitsLabel = formatVisitCountLabel(topLocalPub.visitCount)
                Text(
                    text = "Most visited: ${topLocalPub.pubName} ($visitsLabel)",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = inkColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun VisitStatBadge(
    value: String,
    label: String,
    valueTestTag: String?,
    inkColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = RubberHoseParchment,
        border = BorderStroke(RubberHoseStyle.BorderWidth, inkColor)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                modifier = if (valueTestTag != null) Modifier.testTag(valueTestTag) else Modifier,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = RubberHoseBlack
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = RubberHoseBlack,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun VisitHistoryPubCard(
    group: VisitHistoryPubGroup,
    brandBitmap: ImageBitmap?,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    isNight: Boolean
) {
    val summary = group.summary
    val inkColor = RubberHoseStyle.inkColor(isNight)
    val branding = Branding.fromBrandName(summary.brand)
    val subtitleParts = buildList {
        summary.brand?.takeIf { it.isNotBlank() }?.let { add(it) }
        summary.postcode?.takeIf { it.isNotBlank() }?.let { add(it) }
    }
    val latestTimestamp = remember(summary.lastVisitedAtEpochMs) {
        formatVisitTimestamp(summary.lastVisitedAtEpochMs)
    }
    val visitCountLabel = formatVisitCountLabel(summary.visitCount)

    RubberHoseCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = RubberHoseStyle.CelShadowOffset, bottom = RubberHoseStyle.CelShadowOffset)
            .testTag(visitHistoryCardTestTag(summary.pubId))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 76.dp)
                    .clickable(onClick = onToggleExpand)
                    .padding(14.dp)
                    .testTag(visitHistoryToggleTestTag(summary.pubId)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Circular inked pub brand emblem
                Box(
                    modifier = Modifier
                        .size(48.dp)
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
                                .size(36.dp)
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

                Spacer(modifier = Modifier.width(12.dp))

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
                        text = "Last visited: $latestTimestamp",
                        style = MaterialTheme.typography.labelMedium,
                        color = inkColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = RubberHoseStyle.PillShape,
                        color = RubberHoseParchment,
                        border = BorderStroke(RubberHoseStyle.BorderWidth, inkColor)
                    ) {
                        Text(
                            text = visitCountLabel,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                .testTag(visitHistoryCountTestTag(summary.pubId)),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = RubberHoseBlack
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) "Hide visit timestamps" else "Show visit timestamps",
                        tint = inkColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            if (isExpanded) {
                HorizontalDivider(
                    thickness = RubberHoseStyle.BorderWidth,
                    color = inkColor
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "CHRONOLOGICAL VISITS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isNight) RubberHoseParchment else RubberHoseBlack
                    )

                    val totalForPub = group.visits.size
                    group.visits.forEachIndexed { index, visit ->
                        val visitNumber = totalForPub - index
                        val formattedTimestamp = remember(visit.enteredAtEpochMs) {
                            formatVisitTimestamp(visit.enteredAtEpochMs)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = if (isNight) RubberHoseParchment else RubberHoseBlack,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Visit #$visitNumber",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (isNight) RubberHoseParchment else RubberHoseBlack
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = formattedTimestamp,
                                modifier = Modifier.testTag(visitHistoryTimestampTestTag(summary.pubId)),
                                style = MaterialTheme.typography.bodySmall,
                                color = inkColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VisitHistoryEmptyCard(isNight: Boolean) {
    val inkColor = RubberHoseStyle.inkColor(isNight)

    RubberHoseCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = RubberHoseStyle.CelShadowOffset, bottom = RubberHoseStyle.CelShadowOffset)
            .testTag(VISIT_HISTORY_EMPTY_STATE_TEST_TAG)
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
                text = "No Visits Logged Yet!",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = inkColor,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Oh boy! Step inside any pub on the Map and every visit—including repeats—gets timed and saved right here!",
                style = MaterialTheme.typography.bodyMedium,
                color = inkColor,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun VisitHistoryNoMatchesCard(
    query: String,
    isNight: Boolean
) {
    val inkColor = RubberHoseStyle.inkColor(isNight)

    RubberHoseCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = RubberHoseStyle.CelShadowOffset, bottom = RubberHoseStyle.CelShadowOffset)
            .testTag(VISIT_HISTORY_NO_MATCHES_TEST_TAG)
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
                modifier = Modifier.size(130.dp),
                contentScale = ContentScale.Fit
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "No Matching Pubs Found",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = inkColor,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Aw shucks, nothing in your history matched \"$query\". Try another pub name, brand, or postcode!",
                style = MaterialTheme.typography.bodyMedium,
                color = inkColor,
                textAlign = TextAlign.Center
            )
        }
    }
}

internal fun formatVisitCountLabel(visitCount: Int): String =
    if (visitCount == 1) "1 visit" else "$visitCount visits"

internal fun formatVisitTimestamp(
    epochMs: Long,
    zoneId: ZoneId = AppClock.clock.zone
): String {
    return Instant.ofEpochMilli(epochMs)
        .atZone(zoneId)
        .format(DateTimeFormatter.ofPattern("d MMM yyyy • HH:mm:ss", Locale.UK))
}
