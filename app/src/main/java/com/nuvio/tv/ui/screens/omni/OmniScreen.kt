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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import coil.compose.AsyncImage
import com.nuvio.tv.ui.theme.NuvioTheme

@Composable
fun OmniScreen(
    onPlayLink: (title: String, link: OmniStreamLink, posterUrl: String?) -> Unit,
    viewModel: OmniViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    var queryInput by remember(uiState.activeQuery) { mutableStateOf(uiState.activeQuery) }

    BackHandler(enabled = uiState.activeItem != null) {
        viewModel.dismissDetail()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NuvioTheme.colors.Background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = NuvioTheme.spacing.xxl, vertical = NuvioTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header + Search + Refresh
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Omni",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = NuvioTheme.colors.TextPrimary,
                    )
                    Text(
                        text = "Cloudstream Direct Home & Search",
                        style = MaterialTheme.typography.bodySmall,
                        color = NuvioTheme.colors.TextSecondary,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .width(340.dp)
                            .background(NuvioTheme.colors.BackgroundElevated, RoundedCornerShape(12.dp)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = NuvioTheme.colors.TextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                            BasicTextField(
                                value = queryInput,
                                onValueChange = { queryInput = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = NuvioTheme.colors.TextPrimary),
                                cursorBrush = SolidColor(NuvioTheme.colors.Secondary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { viewModel.search(queryInput) }),
                                modifier = Modifier.weight(1f),
                                decorationBox = { inner ->
                                    if (queryInput.isEmpty()) {
                                        Text(
                                            text = uiState.selectedProvider?.let { "Search ${it.name}..." } ?: "Search Cloudstream...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = NuvioTheme.colors.TextSecondary,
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
                            containerColor = NuvioTheme.colors.BackgroundElevated,
                            focusedContainerColor = Color.White,
                            contentColor = NuvioTheme.colors.TextPrimary,
                            focusedContentColor = Color.Black,
                        ),
                    ) {
                        Text("Search")
                    }

                    Button(
                        onClick = { viewModel.refreshProviders() },
                        colors = ButtonDefaults.colors(
                            containerColor = NuvioTheme.colors.BackgroundElevated,
                            focusedContainerColor = Color.White,
                            contentColor = NuvioTheme.colors.TextPrimary,
                            focusedContentColor = Color.Black,
                        ),
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Provider Chips
            if (uiState.providers.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp),
                ) {
                    items(uiState.providers, key = { it.scraperId }) { provider ->
                        val selected = provider.scraperId == uiState.selectedProvider?.scraperId
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectProvider(provider) },
                            colors = FilterChipDefaults.colors(
                                containerColor = NuvioTheme.colors.BackgroundElevated,
                                focusedContainerColor = Color.White,
                                selectedContainerColor = NuvioTheme.colors.Secondary,
                                focusedSelectedContainerColor = Color.White,
                                contentColor = NuvioTheme.colors.TextPrimary,
                                focusedContentColor = Color.Black,
                                selectedContentColor = NuvioTheme.colors.OnSecondary,
                                focusedSelectedContentColor = Color.Black,
                            ),
                        ) {
                            Text(provider.name, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // Body
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    !uiState.isSupported -> {
                        TvOmniEmptyState(
                            title = "Omni requires Full Android TV Build",
                            subtitle = "Cloudstream .cs3 extensions run on Full builds.",
                        )
                    }
                    uiState.providers.isEmpty() -> {
                        TvOmniEmptyState(
                            title = "No Cloudstream Extensions Active",
                            subtitle = "Push a Cloudstream repo from MaxStreamDashboard or enable plugins in Settings.",
                        )
                    }
                    uiState.isLoading -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    uiState.errorMessage != null -> {
                        TvOmniEmptyState(
                            title = "Unable to load ${uiState.selectedProvider?.name ?: "provider"}",
                            subtitle = uiState.errorMessage.orEmpty(),
                        )
                    }
                    uiState.activeQuery.isNotBlank() -> {
                        if (uiState.searchResults.isEmpty()) {
                            TvOmniEmptyState(
                                title = "No results for \"${uiState.activeQuery}\"",
                                subtitle = "Try another Cloudstream provider chip above or a different query.",
                            )
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 136.dp),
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
                            title = "No home catalog rows",
                            subtitle = "Try searching above or selecting another Cloudstream extension.",
                        )
                    }
                    else -> {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                            items(uiState.homeRows, key = { it.title }) { row ->
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = row.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = NuvioTheme.colors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                        items(row.items, key = { it.url }) { item ->
                                            TvOmniPosterCard(
                                                item = item,
                                                modifier = Modifier.width(136.dp),
                                                onClick = { viewModel.openItem(item) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Detail + Episodes + Stream Links Modal Overlay
        val currentItem = uiState.activeItem
        if (currentItem != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(NuvioTheme.colors.BackgroundElevated)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        AsyncImage(
                            model = uiState.activeDetail?.posterUrl ?: currentItem.posterUrl,
                            contentDescription = currentItem.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(100.dp)
                                .aspectRatio(2f / 3f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black.copy(alpha = 0.3f)),
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = uiState.activeDetail?.title ?: currentItem.title,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = NuvioTheme.colors.TextPrimary,
                            )
                            (uiState.activeDetail?.year ?: currentItem.year)?.let { yr ->
                                Text(
                                    text = yr.toString(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NuvioTheme.colors.TextSecondary,
                                )
                            }
                            uiState.activeDetail?.plot?.takeIf { it.isNotBlank() }?.let { plot ->
                                Text(
                                    text = plot,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NuvioTheme.colors.TextSecondary,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Button(
                            onClick = { viewModel.dismissDetail() },
                            colors = ButtonDefaults.colors(
                                containerColor = Color.White.copy(alpha = 0.1f),
                                focusedContainerColor = Color.White,
                                contentColor = NuvioTheme.colors.TextPrimary,
                                focusedContentColor = Color.Black,
                            ),
                        ) {
                            Text("Close")
                        }
                    }

                    when {
                        uiState.loadingDetail -> {
                            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        uiState.detailError != null -> {
                            Text(
                                text = uiState.detailError.orEmpty(),
                                color = Color(0xFFFF6E6E),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        else -> {
                            val detail = uiState.activeDetail
                            if (detail != null && detail.episodes.isNotEmpty() && uiState.streamLinks.isEmpty() && !uiState.loadingLinks) {
                                Text(
                                    text = "Episodes (${detail.episodes.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NuvioTheme.colors.TextPrimary,
                                )
                                LazyColumn(
                                    modifier = Modifier.height(230.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(detail.episodes, key = { it.dataUrl }) { ep ->
                                        Button(
                                            onClick = { viewModel.loadEpisodeLinks(currentItem.scraperId, ep.dataUrl) },
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = ButtonDefaults.colors(
                                                containerColor = Color.White.copy(alpha = 0.08f),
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
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Extracting stream links...", color = NuvioTheme.colors.TextPrimary)
                                }
                            } else if (uiState.streamLinks.isNotEmpty()) {
                                Text(
                                    text = "Available Streams (${uiState.streamLinks.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NuvioTheme.colors.TextPrimary,
                                )
                                LazyColumn(
                                    modifier = Modifier.height(220.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(uiState.streamLinks, key = { "${it.url}_${it.name}" }) { link ->
                                        Button(
                                            onClick = {
                                                val playTitle = detail?.title ?: currentItem.title
                                                val playPoster = detail?.posterUrl ?: currentItem.posterUrl
                                                viewModel.dismissDetail()
                                                onPlayLink(playTitle, link, playPoster)
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = ButtonDefaults.colors(
                                                containerColor = Color.White.copy(alpha = 0.1f),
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
                                                Text(
                                                    text = listOfNotNull(
                                                        link.name,
                                                        link.quality.takeIf { it.isNotBlank() },
                                                    ).joinToString(" • "),
                                                    modifier = Modifier.weight(1f),
                                                )
                                                Text("Play", fontWeight = FontWeight.Bold)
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
