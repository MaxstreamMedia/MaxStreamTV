@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.omni

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.FilterChip
import androidx.tv.material3.FilterChipDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.nuvio.tv.domain.model.CatalogRow
import com.nuvio.tv.domain.model.ContentType
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.domain.model.PosterShape
import com.nuvio.tv.domain.model.Stream
import com.nuvio.tv.core.streams.StreamBadgePlacement
import com.nuvio.tv.ui.components.CatalogRowSection
import com.nuvio.tv.ui.components.HeroCarousel
import com.nuvio.tv.ui.screens.stream.LanguageFilterChipsRow
import com.nuvio.tv.ui.screens.stream.StreamCard
import com.nuvio.tv.ui.screens.stream.TvStreamLanguageOption
import com.nuvio.tv.ui.screens.stream.TV_DEFAULT_MAX_TOTAL_CURATED_LINKS
import com.nuvio.tv.ui.screens.stream.TV_FOUR_K_DISCLAIMER_MESSAGE
import com.nuvio.tv.ui.screens.stream.applyTvLanguageSortAndFilter
import com.nuvio.tv.ui.screens.stream.curateTvStreams
import com.nuvio.tv.ui.screens.stream.collectTvLanguageCounts
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.StableList

@Composable
fun OmniScreen(
    onPlayLink: (title: String, link: OmniStreamLink, posterUrl: String?) -> Unit,
    viewModel: OmniViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    var queryInput by remember(uiState.activeQuery) { mutableStateOf(uiState.activeQuery) }
    var isSearchOpen by remember { mutableStateOf(false) }
    var showServerDialog by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }

    val selectedIndex = remember(uiState.providers, uiState.selectedProvider) {
        val idx = uiState.providers.indexOfFirst { it.scraperId == uiState.selectedProvider?.scraperId }
        if (idx >= 0) idx else 0
    }
    val selectedServerLabel = remember(uiState.providers, selectedIndex, uiState.overrides) {
        val current = uiState.providers.getOrNull(selectedIndex)
        if (current == null) {
            "Server 1"
        } else {
            OmniSourceOverridesRepository.findOverride(current.scraperId, current.name, uiState.overrides)
                ?.displayAlias
                ?.takeIf { it.isNotBlank() }
                ?: "Server ${selectedIndex + 1}"
        }
    }

    LaunchedEffect(isSearchOpen) {
        if (isSearchOpen) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    BackHandler(enabled = showServerDialog) {
        showServerDialog = false
    }
    BackHandler(enabled = (isSearchOpen || uiState.activeQuery.isNotBlank()) && uiState.activeItem == null && !showServerDialog) {
        queryInput = ""
        isSearchOpen = false
        viewModel.search("")
    }
    BackHandler(enabled = uiState.activeItem != null) {
        viewModel.dismissDetail()
    }

    val currentItem = uiState.activeItem
    if (currentItem != null) {
        var selectedLanguageFilter by remember(currentItem.url, uiState.streamLinks.size) {
            mutableStateOf<TvStreamLanguageOption?>(null)
        }
        val firstStreamFocusRequester = remember { FocusRequester() }
        val firstEpisodeFocusRequester = remember { FocusRequester() }
        val backFocusRequester = remember { FocusRequester() }

        LaunchedEffect(
            currentItem.url,
            uiState.loadingDetail,
            uiState.loadingLinks,
            uiState.streamLinks.size,
            uiState.activeDetail?.episodes?.size,
        ) {
            when {
                uiState.streamLinks.isNotEmpty() && !uiState.loadingLinks ->
                    runCatching { firstStreamFocusRequester.requestFocus() }
                (uiState.activeDetail?.episodes?.isNotEmpty() == true) && !uiState.loadingDetail && !uiState.loadingLinks ->
                    runCatching { firstEpisodeFocusRequester.requestFocus() }
                !uiState.loadingDetail && !uiState.loadingLinks ->
                    runCatching { backFocusRequester.requestFocus() }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(NuvioTheme.colors.Background),
        ) {
            AsyncImage(
                model = uiState.activeDetail?.posterUrl ?: currentItem.posterUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to NuvioTheme.colors.Background.copy(alpha = 0.94f),
                            0.45f to NuvioTheme.colors.Background.copy(alpha = 0.85f),
                            1.0f to NuvioTheme.colors.Background.copy(alpha = 0.92f),
                        ),
                    ),
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = NuvioTheme.spacing.xxxl, vertical = NuvioTheme.spacing.xxxl),
                horizontalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                // Left: Title + Year + Plot (matching LeftContentSection)
                Column(
                    modifier = Modifier.weight(0.4f).fillMaxHeight(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.Start,
                ) {
                    Text(
                        text = uiState.activeDetail?.title ?: currentItem.title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = NuvioTheme.colors.TextPrimary,
                    )
                    (uiState.activeDetail?.year ?: currentItem.year)?.let { yr ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = yr.toString(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = NuvioTheme.colors.TextSecondary,
                        )
                    }
                    uiState.activeDetail?.plot?.takeIf { it.isNotBlank() }?.let { plot ->
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = plot,
                            style = MaterialTheme.typography.bodySmall,
                            color = NuvioTheme.colors.TextSecondary,
                            maxLines = 5,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Right: Sources / Episodes Panel (matching RightStreamSection)
                Column(
                    modifier = Modifier
                        .weight(0.6f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(NuvioTheme.radii.xl))
                        .background(NuvioTheme.colors.BackgroundCard.copy(alpha = 0.65f))
                        .padding(NuvioTheme.spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (uiState.streamLinks.isNotEmpty()) {
                                "Sources (${uiState.streamLinks.size})"
                            } else {
                                "Episodes & Sources"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = NuvioTheme.colors.TextPrimary,
                        )
                        Button(
                            onClick = { viewModel.dismissDetail() },
                            modifier = Modifier.focusRequester(backFocusRequester),
                            colors = ButtonDefaults.colors(
                                containerColor = Color.White.copy(alpha = 0.1f),
                                focusedContainerColor = Color.White,
                                contentColor = NuvioTheme.colors.TextPrimary,
                                focusedContentColor = Color.Black,
                            ),
                        ) {
                            Text("Back")
                        }
                    }

                    when {
                        uiState.loadingDetail -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        uiState.detailError != null -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = uiState.detailError.orEmpty(),
                                    color = Color(0xFFFF6E6E),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Button(
                                        onClick = {
                                            val retryUrl = uiState.lastDataUrl
                                            if (!retryUrl.isNullOrBlank()) {
                                                viewModel.loadEpisodeLinks(currentItem.scraperId, retryUrl)
                                            } else {
                                                viewModel.openItem(currentItem)
                                            }
                                        },
                                    ) {
                                        Text("Retry")
                                    }
                                    Button(
                                        onClick = {
                                            viewModel.dismissDetail()
                                            showServerDialog = true
                                        },
                                    ) {
                                        Text("Switch Server")
                                    }
                                }
                            }
                        }
                        else -> {
                            val detail = uiState.activeDetail
                            if (detail != null && detail.episodes.isNotEmpty() && uiState.streamLinks.isEmpty() && !uiState.loadingLinks) {
                                if (uiState.linksAttempted) {
                                    Text(
                                        text = "No playable sources found from $selectedServerLabel. Try another episode or switch servers.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NuvioTheme.colors.TextSecondary,
                                    )
                                }
                                LazyColumn(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    itemsIndexed(detail.episodes, key = { _, ep -> ep.dataUrl }) { idx, ep ->
                                        Button(
                                            onClick = { viewModel.loadEpisodeLinks(currentItem.scraperId, ep.dataUrl) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .then(if (idx == 0) Modifier.focusRequester(firstEpisodeFocusRequester) else Modifier),
                                            colors = ButtonDefaults.colors(
                                                containerColor = NuvioTheme.colors.BackgroundElevated,
                                                focusedContainerColor = Color.White,
                                                contentColor = NuvioTheme.colors.TextPrimary,
                                                focusedContentColor = Color.Black,
                                            ),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(ep.name, modifier = Modifier.weight(1f))
                                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                            }
                                        }
                                    }
                                }
                            }

                            if (uiState.loadingLinks) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text("Finding sources...", color = NuvioTheme.colors.TextPrimary)
                                    }
                                }
                            } else if (uiState.streamLinks.isNotEmpty()) {
                                val tvStreamPairs = remember(uiState.streamLinks, selectedServerLabel) {
                                    uiState.streamLinks.map { link ->
                                        val stream = Stream(
                                            name = link.quality.ifBlank { selectedServerLabel },
                                            title = link.name,
                                            description = null,
                                            url = link.url,
                                            ytId = null,
                                            infoHash = null,
                                            fileIdx = null,
                                            externalUrl = null,
                                            behaviorHints = null,
                                            addonName = selectedServerLabel,
                                            addonLogo = null,
                                            quality = link.quality.takeIf { it.isNotBlank() },
                                        )
                                        stream to link
                                    }
                                }
                                val linkByUrl = remember(tvStreamPairs) {
                                    tvStreamPairs.associate { (stream, link) -> (stream.url ?: stream.title.orEmpty()) to link }
                                }
                                var showAllOmniLinks by remember(uiState.streamLinks, selectedLanguageFilter) { mutableStateOf(false) }
                                val tvStreams = remember(tvStreamPairs) { tvStreamPairs.map { it.first } }
                                val languageCounts = remember(tvStreams) { collectTvLanguageCounts(tvStreams) }
                                val curation = remember(tvStreams, selectedLanguageFilter, showAllOmniLinks) {
                                    curateTvStreams(
                                        streams = tvStreams,
                                        selectedLanguage = selectedLanguageFilter,
                                        preferredAudioCode = null,
                                        secondaryAudioCode = null,
                                        expanded = showAllOmniLinks,
                                    )
                                }
                                val visibleStreams = curation.streams

                                LanguageFilterChipsRow(
                                    languageCounts = languageCounts,
                                    selectedLanguage = selectedLanguageFilter,
                                    onLanguageSelected = { selectedLanguageFilter = it },
                                )
                                if (curation.hasFourKVisible) {
                                    Text(
                                        text = TV_FOUR_K_DISCLAIMER_MESSAGE,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NuvioTheme.extendedColors.textSecondary,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                    )
                                }

                                LazyColumn(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm),
                                ) {
                                    itemsIndexed(visibleStreams, key = { _, s -> "${s.url}_${s.title}" }) { idx, stream ->
                                        val link = linkByUrl[stream.url ?: stream.title.orEmpty()] ?: return@itemsIndexed
                                        StreamCard(
                                            stream = stream,
                                            showFileSizeBadges = false,
                                            showAddonLogo = false,
                                            badgePlacement = StreamBadgePlacement.BOTTOM,
                                            focusRequester = if (idx == 0) firstStreamFocusRequester else null,
                                            onClick = {
                                                val playTitle = detail?.title ?: currentItem.title
                                                val playPoster = detail?.posterUrl ?: currentItem.posterUrl
                                                viewModel.dismissDetail()
                                                onPlayLink(playTitle, link, playPoster)
                                            },
                                        )
                                    }
                                    if (curation.hiddenCount > 0 || (showAllOmniLinks && curation.totalAvailableCount > TV_DEFAULT_MAX_TOTAL_CURATED_LINKS)) {
                                        item(key = "tv_omni_toggle_all_links") {
                                            androidx.tv.material3.Button(
                                                onClick = { showAllOmniLinks = !showAllOmniLinks },
                                            ) {
                                                Text(
                                                    text = if (showAllOmniLinks) {
                                                        "Show fewer links"
                                                    } else {
                                                        "Show all links (${curation.totalAvailableCount})"
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            } else if (uiState.linksAttempted && (detail == null || detail.episodes.isEmpty())) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = "No playable sources found from $selectedServerLabel",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = NuvioTheme.colors.TextPrimary,
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "This source may be blocked, offline, or missing an extractor. Try retrying or switching servers.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NuvioTheme.colors.TextSecondary,
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Button(
                                            onClick = {
                                                val retryUrl = uiState.lastDataUrl
                                                if (!retryUrl.isNullOrBlank()) {
                                                    viewModel.loadEpisodeLinks(currentItem.scraperId, retryUrl)
                                                } else {
                                                    viewModel.openItem(currentItem)
                                                }
                                            },
                                        ) {
                                            Text("Retry")
                                        }
                                        Button(
                                            onClick = {
                                                viewModel.dismissDetail()
                                                showServerDialog = true
                                            },
                                        ) {
                                            Text("Switch Server")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NuvioTheme.colors.Background),
    ) {
        // Main Full-Bleed Content (matching TV Home)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = NuvioTheme.spacing.xxl, vertical = NuvioTheme.spacing.lg),
        ) {
            when {
                !uiState.isSupported -> {
                    TvOmniEmptyState(
                        title = "Omni requires Full Android TV Build",
                        subtitle = "Extensions run on Full builds.",
                    )
                }
                uiState.providers.isEmpty() -> {
                    TvOmniEmptyState(
                        title = "No Servers Active",
                        subtitle = "Contact your service provider to add sync profiles.",
                    )
                }
                uiState.isLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                uiState.errorMessage != null -> {
                    TvOmniEmptyState(
                        title = "Unable to load $selectedServerLabel",
                        subtitle = "Source temporarily unavailable. Try switching servers.",
                    )
                }
                uiState.activeQuery.isNotBlank() -> {
                    if (uiState.searchResults.isEmpty()) {
                        TvOmniEmptyState(
                            title = "No results for \"${uiState.activeQuery}\"",
                            subtitle = "Try another server or a different search query.",
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 136.dp),
                            contentPadding = PaddingValues(top = 60.dp, bottom = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            items(uiState.searchResults, key = { it.url }) { item ->
                                TvOmniPosterCard(item = item, onClick = { viewModel.openItem(item) })
                            }
                        }
                    }
                }
                uiState.homeRows.isEmpty() -> {
                    TvOmniEmptyState(
                        title = "No catalog rows available",
                        subtitle = "Try searching or switching servers.",
                    )
                }
                else -> {
                    val itemsByUrl = remember(uiState.homeRows) {
                        uiState.homeRows.flatMap { it.items }.associateBy { it.url }
                    }
                    val providerName = uiState.selectedProvider?.name.orEmpty()
                    val tvCatalogRows = remember(uiState.homeRows, uiState.selectedProvider, selectedServerLabel) {
                        uiState.homeRows.mapIndexed { idx, row ->
                            val cleanTitle = sanitizeTvOmniTitle(row.title, providerName)
                            CatalogRow(
                                addonId = uiState.selectedProvider?.scraperId ?: "omni",
                                addonName = selectedServerLabel,
                                addonBaseUrl = "omni://${uiState.selectedProvider?.scraperId ?: "default"}",
                                catalogId = "${cleanTitle}_$idx",
                                catalogName = cleanTitle,
                                type = ContentType.MOVIE,
                                items = row.items.map { it.toTvMetaPreview() },
                                hasMore = false,
                            )
                        }
                    }
                    val heroItems = remember(tvCatalogRows) {
                        StableList(tvCatalogRows.firstOrNull()?.items?.take(6).orEmpty())
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(top = 0.dp, bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        if (heroItems.isNotEmpty()) {
                            item(key = "tv_omni_hero") {
                                HeroCarousel(
                                    items = heroItems,
                                    showImdbRatings = false,
                                    showBackdrop = true,
                                    onItemClick = { meta ->
                                        itemsByUrl[meta.id]?.let { viewModel.openItem(it) }
                                    },
                                )
                            }
                        }
                        items(tvCatalogRows, key = { it.catalogId }) { catalogRow ->
                            CatalogRowSection(
                                catalogRow = catalogRow,
                                showSeeAll = false,
                                showAddonName = false,
                                showCatalogTypeSuffix = false,
                                showImdbRatings = false,
                                onItemClick = { id, _, _ ->
                                    itemsByUrl[id]?.let { viewModel.openItem(it) }
                                },
                            )
                        }
                    }
                }
            }
        }

        // Top-Right Floating Controls (Search + Server Pill)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(horizontal = NuvioTheme.spacing.xxl, vertical = NuvioTheme.spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isSearchOpen || uiState.activeQuery.isNotBlank()) {
                Surface(
                    shape = CircleShape,
                    modifier = Modifier
                        .width(340.dp)
                        .background(Color.Black.copy(alpha = 0.72f), CircleShape),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.75f),
                            modifier = Modifier.size(18.dp),
                        )
                        BasicTextField(
                            value = queryInput,
                            onValueChange = { queryInput = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                            cursorBrush = SolidColor(NuvioTheme.colors.Secondary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { viewModel.search(queryInput) }),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(searchFocusRequester),
                            decorationBox = { inner ->
                                if (queryInput.isEmpty()) {
                                    Text(
                                        text = "Search $selectedServerLabel...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.6f),
                                    )
                                }
                                inner()
                            },
                        )
                    }
                }

                Button(
                    onClick = { viewModel.search(queryInput) },
                    colors = ButtonDefaults.colors(
                        containerColor = Color.Black.copy(alpha = 0.64f),
                        focusedContainerColor = Color.White,
                        contentColor = Color.White,
                        focusedContentColor = Color.Black,
                    ),
                ) {
                    Text("Search")
                }

                Button(
                    onClick = {
                        queryInput = ""
                        isSearchOpen = false
                        viewModel.search("")
                    },
                    colors = ButtonDefaults.colors(
                        containerColor = Color.Black.copy(alpha = 0.64f),
                        focusedContainerColor = Color.White,
                        contentColor = Color.White,
                        focusedContentColor = Color.Black,
                    ),
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close Search", modifier = Modifier.size(18.dp))
                }
            } else {
                Button(
                    onClick = { isSearchOpen = true },
                    colors = ButtonDefaults.colors(
                        containerColor = Color.Black.copy(alpha = 0.54f),
                        focusedContainerColor = Color.White,
                        contentColor = Color.White,
                        focusedContentColor = Color.Black,
                    ),
                ) {
                    Icon(Icons.Default.Search, contentDescription = "Search", modifier = Modifier.size(18.dp))
                }
            }

            if (uiState.providers.isNotEmpty()) {
                Button(
                    onClick = { showServerDialog = true },
                    colors = ButtonDefaults.colors(
                        containerColor = Color.Black.copy(alpha = 0.54f),
                        focusedContainerColor = Color.White,
                        contentColor = Color.White,
                        focusedContentColor = Color.Black,
                    ),
                ) {
                    Text(selectedServerLabel, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Switch Server", modifier = Modifier.size(18.dp))
                }
            }
        }

        // Server Switcher Dialog / Overlay (D-pad focusable, neutral aliases)
        if (showServerDialog) {
            val serverFirstFocusRequester = remember { FocusRequester() }
            LaunchedEffect(Unit) {
                runCatching { serverFirstFocusRequester.requestFocus() }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .width(if (uiState.isIconGridMode) 480.dp else 380.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(NuvioTheme.colors.BackgroundElevated)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Select Server",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = NuvioTheme.colors.TextPrimary,
                        )
                        Button(
                            onClick = {
                                viewModel.refreshProviders()
                                showServerDialog = false
                            },
                            colors = ButtonDefaults.colors(
                                containerColor = Color.White.copy(alpha = 0.1f),
                                focusedContainerColor = Color.White,
                                contentColor = NuvioTheme.colors.TextPrimary,
                                focusedContentColor = Color.Black,
                            ),
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh", modifier = Modifier.size(18.dp))
                        }
                    }

                    if (uiState.isIconGridMode) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 340.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            gridItemsIndexed(uiState.providers, key = { _, p -> p.scraperId }) { idx, provider ->
                                val isSelected = provider.scraperId == uiState.selectedProvider?.scraperId
                                val override = OmniSourceOverridesRepository.findOverride(provider.scraperId, provider.name, uiState.overrides)
                                val resolvedIcon = override?.iconUrl?.takeIf { it.isNotBlank() } ?: provider.iconUrl
                                val fallbackLabel = override?.displayAlias?.takeIf { it.isNotBlank() } ?: "S${idx + 1}"
                                Surface(
                                    onClick = {
                                        viewModel.selectProvider(provider)
                                        showServerDialog = false
                                    },
                                    modifier = Modifier
                                        .aspectRatio(1f)
                                        .then(if (idx == 0) Modifier.focusRequester(serverFirstFocusRequester) else Modifier),
                                    shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(14.dp)),
                                    border = ClickableSurfaceDefaults.border(
                                        border = if (isSelected) Border(BorderStroke(2.dp, NuvioTheme.colors.Secondary)) else Border.None,
                                        focusedBorder = Border(BorderStroke(2.dp, Color.White)),
                                    ),
                                    colors = ClickableSurfaceDefaults.colors(
                                        containerColor = if (isSelected) {
                                            NuvioTheme.colors.Secondary.copy(alpha = 0.22f)
                                        } else {
                                            Color.White.copy(alpha = 0.08f)
                                        },
                                        focusedContainerColor = Color.White.copy(alpha = 0.2f),
                                    ),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(12.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (!resolvedIcon.isNullOrBlank()) {
                                            AsyncImage(
                                                model = resolvedIcon,
                                                contentDescription = fallbackLabel,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(8.dp)),
                                            )
                                        } else {
                                            Text(
                                                text = fallbackLabel.take(3).uppercase(),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = NuvioTheme.colors.TextPrimary,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 340.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            itemsIndexed(uiState.providers, key = { _, p -> p.scraperId }) { idx, provider ->
                                val isSelected = provider.scraperId == uiState.selectedProvider?.scraperId
                                val override = OmniSourceOverridesRepository.findOverride(provider.scraperId, provider.name, uiState.overrides)
                                val label = override?.displayAlias?.takeIf { it.isNotBlank() } ?: "Server ${idx + 1}"
                                val tags = override?.tags?.takeIf { it.isNotBlank() }
                                Button(
                                    onClick = {
                                        viewModel.selectProvider(provider)
                                        showServerDialog = false
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(if (idx == 0) Modifier.focusRequester(serverFirstFocusRequester) else Modifier),
                                    colors = ButtonDefaults.colors(
                                        containerColor = if (isSelected) {
                                            NuvioTheme.colors.Secondary.copy(alpha = 0.25f)
                                        } else {
                                            Color.White.copy(alpha = 0.08f)
                                        },
                                        focusedContainerColor = Color.White,
                                        contentColor = NuvioTheme.colors.TextPrimary,
                                        focusedContentColor = Color.Black,
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(label, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium)
                                            if (tags != null) {
                                                Text(
                                                    text = tags,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = NuvioTheme.colors.TextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        if (isSelected) {
                                            Icon(Icons.Default.Check, contentDescription = "Selected", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun OmniMediaItem.toTvMetaPreview(): MetaPreview {
    val contentType = if (type.equals("series", ignoreCase = true) || type.equals("tv", ignoreCase = true)) {
        ContentType.SERIES
    } else {
        ContentType.MOVIE
    }
    return MetaPreview(
        id = url,
        type = contentType,
        name = title,
        poster = posterUrl,
        posterShape = PosterShape.POSTER,
        background = posterUrl,
        logo = null,
        description = null,
        releaseInfo = year?.toString(),
        imdbRating = null,
        genres = emptyList(),
    )
}

private fun sanitizeTvOmniTitle(rawTitle: String, providerName: String): String {
    if (providerName.isBlank()) return rawTitle
    val prefixes = listOf(
        "$providerName - ",
        "$providerName — ",
        "$providerName: ",
        "$providerName | ",
    )
    for (p in prefixes) {
        if (rawTitle.startsWith(p, ignoreCase = true)) {
            return rawTitle.drop(p.length).trim().ifBlank { rawTitle }
        }
    }
    return rawTitle
}

@Composable
private fun TvOmniHeroBanner(
    item: OmniMediaItem,
    providerName: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(230.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(NuvioTheme.colors.BackgroundElevated),
    ) {
        AsyncImage(
            model = item.posterUrl,
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color.Black.copy(alpha = 0.88f),
                        0.65f to Color.Black.copy(alpha = 0.45f),
                        1.0f to Color.Transparent,
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (providerName.isNotBlank()) {
                Text(
                    text = providerName.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = NuvioTheme.colors.Secondary,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Button(
                onClick = onClick,
                colors = ButtonDefaults.colors(
                    containerColor = Color.White,
                    focusedContainerColor = NuvioTheme.colors.Secondary,
                    contentColor = Color.Black,
                    focusedContentColor = NuvioTheme.colors.OnSecondary,
                ),
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Watch Now", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun TvOmniPosterCard(
    item: OmniMediaItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.aspectRatio(2f / 3f),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = NuvioTheme.colors.BackgroundElevated,
            focusedContainerColor = NuvioTheme.colors.BackgroundElevated,
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))),
            focusedBorder = Border(BorderStroke(2.5.dp, Color.White)),
        ),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = item.posterUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.45f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.85f),
                        ),
                    ),
            )
            Text(
                text = item.title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp),
            )
        }
    }
}

@Composable
private fun TvOmniEmptyState(
    title: String,
    subtitle: String,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Default.Explore,
            contentDescription = null,
            tint = NuvioTheme.colors.Secondary,
            modifier = Modifier.size(44.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = NuvioTheme.colors.TextPrimary,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = NuvioTheme.colors.TextSecondary,
        )
    }
}
