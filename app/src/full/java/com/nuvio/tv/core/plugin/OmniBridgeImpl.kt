package com.nuvio.tv.core.plugin

import android.util.Log
import com.lagradost.cloudstream3.AnimeLoadResponse
import com.lagradost.cloudstream3.AnimeSearchResponse
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.MainPageRequest
import com.lagradost.cloudstream3.MovieLoadResponse
import com.lagradost.cloudstream3.MovieSearchResponse
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.TvSeriesLoadResponse
import com.lagradost.cloudstream3.TvSeriesSearchResponse
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.lagradost.cloudstream3.utils.Qualities
import com.nuvio.tv.core.plugin.cloudstream.ExternalExtensionLoader
import com.nuvio.tv.data.local.PluginDataStore
import com.nuvio.tv.ui.screens.omni.OmniBridge
import com.nuvio.tv.ui.screens.omni.OmniCatalogRow
import com.nuvio.tv.ui.screens.omni.OmniEpisodeItem
import com.nuvio.tv.ui.screens.omni.OmniMediaDetail
import com.nuvio.tv.ui.screens.omni.OmniMediaItem
import com.nuvio.tv.ui.screens.omni.OmniProviderInfo
import com.nuvio.tv.ui.screens.omni.OmniStreamLink
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Collections
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OmniBridgeImpl @Inject constructor(
    private val pluginDataStore: PluginDataStore,
    private val externalExtensionLoader: ExternalExtensionLoader,
) : OmniBridge {
    override val isSupported: Boolean = true

    private suspend fun resolveApi(scraperId: String): MainAPI? {
        val enabledCs3Ids = pluginDataStore.scrapers.first()
            .filter { it.enabled && it.filename.endsWith(".cs3", ignoreCase = true) }
            .map { it.id }
        val orderedIds = buildList {
            add(scraperId)
            enabledCs3Ids.forEach { if (it != scraperId) add(it) }
        }
        externalExtensionLoader.ensureExtractorsLoaded(orderedIds)
        return externalExtensionLoader.getApi(scraperId)
    }

    override suspend fun listProviders(): List<OmniProviderInfo> = withContext(Dispatchers.IO) {
        pluginDataStore.scrapers.first()
            .filter { it.enabled && it.filename.endsWith(".cs3", ignoreCase = true) }
            .map { scraper ->
                OmniProviderInfo(
                    scraperId = scraper.id,
                    name = scraper.name,
                    language = scraper.contentLanguage.firstOrNull().orEmpty(),
                    iconUrl = scraper.logo,
                    repositoryId = scraper.repositoryId,
                )
            }
    }

    override suspend fun loadHome(scraperId: String): Result<List<OmniCatalogRow>> = withContext(Dispatchers.IO) {
        runCatching {
            val api = resolveApi(scraperId) ?: error("Extension not loaded")
            val mainPages = api.mainPage
            if (mainPages.isEmpty()) {
                val resp = api.getMainPage(1, MainPageRequest(name = api.name, data = api.mainUrl, horizontalImages = false))
                return@runCatching resp?.items.orEmpty().mapNotNull { list ->
                    val mapped = list.list.map { it.toOmniItem(scraperId) }
                    if (mapped.isEmpty()) null else OmniCatalogRow(title = list.name, items = mapped)
                }
            }
            val rows = mutableListOf<OmniCatalogRow>()
            for (pageData in mainPages.take(4)) {
                val resp = runCatching {
                    api.getMainPage(1, MainPageRequest(name = pageData.name, data = pageData.data, horizontalImages = pageData.horizontalImages))
                }.getOrNull() ?: continue
                resp.items.forEach { list ->
                    val mapped = list.list.map { it.toOmniItem(scraperId) }
                    if (mapped.isNotEmpty()) {
                        rows += OmniCatalogRow(title = list.name.ifBlank { pageData.name }, items = mapped)
                    }
                }
            }
            rows
        }
    }

    override suspend fun search(scraperId: String, query: String): Result<List<OmniMediaItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val api = resolveApi(scraperId) ?: error("Extension not loaded")
            api.search(query.trim(), 1)?.items.orEmpty().map { it.toOmniItem(scraperId) }
        }
    }

    override suspend fun loadDetail(scraperId: String, url: String): Result<OmniMediaDetail> = withContext(Dispatchers.IO) {
        runCatching {
            val api = resolveApi(scraperId) ?: error("Extension not loaded")
            val resp = api.load(url) ?: error("No detail returned")
            when (resp) {
                is MovieLoadResponse -> OmniMediaDetail(
                    title = resp.name,
                    url = resp.url,
                    posterUrl = resp.posterUrl,
                    plot = resp.plot,
                    year = resp.year,
                    directDataUrl = resp.dataUrl,
                )
                is TvSeriesLoadResponse -> OmniMediaDetail(
                    title = resp.name,
                    url = resp.url,
                    posterUrl = resp.posterUrl,
                    plot = resp.plot,
                    year = resp.year,
                    episodes = resp.episodes.mapIndexed { idx, ep ->
                        OmniEpisodeItem(
                            name = ep.name ?: "Episode ${ep.episode ?: (idx + 1)}",
                            dataUrl = ep.data,
                            season = ep.season,
                            episode = ep.episode,
                        )
                    },
                )
                is AnimeLoadResponse -> {
                    val eps = resp.episodes.values.flatten()
                    OmniMediaDetail(
                        title = resp.name,
                        url = resp.url,
                        posterUrl = resp.posterUrl,
                        plot = resp.plot,
                        year = resp.year,
                        episodes = eps.mapIndexed { idx, ep ->
                            OmniEpisodeItem(
                                name = ep.name ?: "Episode ${ep.episode ?: (idx + 1)}",
                                dataUrl = ep.data,
                                season = ep.season,
                                episode = ep.episode,
                            )
                        },
                    )
                }
                else -> OmniMediaDetail(
                    title = resp.name,
                    url = resp.url,
                    posterUrl = resp.posterUrl,
                    plot = resp.plot,
                    year = resp.year,
                    directDataUrl = resp.url,
                )
            }
        }
    }

    override suspend fun loadLinks(scraperId: String, dataUrl: String): Result<List<OmniStreamLink>> = withContext(Dispatchers.IO) {
        runCatching {
            val api = resolveApi(scraperId) ?: error("Extension not loaded — refresh plugins in Settings to download it.")
            val links = Collections.synchronizedList(mutableListOf<ExtractorLink>())
            val completed = withTimeoutOrNull(30_000L) {
                try {
                    api.loadLinks(
                        data = dataUrl,
                        isCasting = false,
                        subtitleCallback = {},
                        callback = { links.add(it) },
                    )
                } catch (e: Throwable) {
                    Log.w("OmniBridgeImpl", "loadLinks error for $scraperId (${api.name}): ${e.javaClass.simpleName}: ${e.message} (partial=${links.size})")
                    false
                }
            }
            if (completed == null) {
                Log.w("OmniBridgeImpl", "loadLinks timed out for $scraperId (${api.name}) after 30s (partial=${links.size})")
            }
            val validLinks = links
                .filter { link ->
                    val url = link.url.trim()
                    url.isNotBlank() &&
                        url != "error" &&
                        url != "null" &&
                        (url.startsWith("http://") || url.startsWith("https://"))
                }
                .distinctBy { it.url.trim() }
            if (validLinks.isEmpty()) {
                Log.w("OmniBridgeImpl", "loadLinks returned 0 valid links for $scraperId (${api.name}) raw=${links.size}")
            }
            validLinks.map { link ->
                val headers = buildMap {
                    if (link.referer.isNotBlank()) put("Referer", link.referer)
                    putAll(link.headers)
                }
                val qualityLabel = Qualities.getStringByInt(link.quality)
                    .takeIf { it.isNotBlank() && !it.equals("Unknown", ignoreCase = true) }
                    .orEmpty()
                OmniStreamLink(
                    name = link.name.ifBlank { api.name },
                    source = link.source.ifBlank { api.name },
                    url = link.url.trim(),
                    quality = qualityLabel,
                    headers = headers,
                )
            }
        }
    }

    private fun SearchResponse.toOmniItem(scraperId: String): OmniMediaItem {
        val yearVal = when (this) {
            is MovieSearchResponse -> year
            is TvSeriesSearchResponse -> year
            is AnimeSearchResponse -> year
            else -> null
        }
        return OmniMediaItem(
            scraperId = scraperId,
            title = name,
            url = url,
            posterUrl = posterUrl,
            type = type?.name?.lowercase() ?: "movie",
            year = yearVal,
        )
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class OmniBridgeModule {
    @Binds
    @Singleton
    abstract fun bindOmniBridge(impl: OmniBridgeImpl): OmniBridge
}
