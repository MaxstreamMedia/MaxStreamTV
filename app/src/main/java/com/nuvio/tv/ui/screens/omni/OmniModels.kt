package com.nuvio.tv.ui.screens.omni

data class OmniProviderInfo(
    val scraperId: String,
    val name: String,
    val language: String = "",
    val iconUrl: String? = null,
    val repositoryId: String? = null,
)

data class OmniMediaItem(
    val scraperId: String,
    val title: String,
    val url: String,
    val posterUrl: String? = null,
    val type: String = "movie",
    val year: Int? = null,
)

data class OmniCatalogRow(
    val title: String,
    val items: List<OmniMediaItem>,
)

data class OmniEpisodeItem(
    val name: String,
    val dataUrl: String,
    val season: Int? = null,
    val episode: Int? = null,
)

data class OmniMediaDetail(
    val title: String,
    val url: String,
    val posterUrl: String? = null,
    val plot: String? = null,
    val year: Int? = null,
    val episodes: List<OmniEpisodeItem> = emptyList(),
    val directDataUrl: String? = null,
)

data class OmniStreamLink(
    val name: String,
    val source: String,
    val url: String,
    val quality: String = "",
    val headers: Map<String, String> = emptyMap(),
)

interface OmniBridge {
    val isSupported: Boolean
    suspend fun listProviders(): List<OmniProviderInfo>
    suspend fun loadHome(scraperId: String): Result<List<OmniCatalogRow>>
    suspend fun search(scraperId: String, query: String): Result<List<OmniMediaItem>>
    suspend fun loadDetail(scraperId: String, url: String): Result<OmniMediaDetail>
    suspend fun loadLinks(scraperId: String, dataUrl: String): Result<List<OmniStreamLink>>
}
