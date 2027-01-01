package com.nuvio.tv.ui.screens.stream

import com.nuvio.tv.domain.model.Stream

internal val TV_DEFAULT_PREFERRED_AUDIO_LANGUAGES: List<String> = listOf("hi", "en")
internal const val TV_DEFAULT_MAX_LINKS_PER_PROVIDER = 3
internal const val TV_DEFAULT_MAX_TOTAL_CURATED_LINKS = 8

internal const val TV_FOUR_K_DISCLAIMER_MESSAGE =
    "4K may take longer to load and can buffer depending on your network."

enum class TvStreamQualityTier(val sortOrder: Int) {
    UHD_4K(0),
    FHD_1080P(1),
    HD_720P(2),
    SD(3),
    OTHER(4),
}

private val TV_FOUR_K_REGEX = Regex("""(\b4k\b|\b2160p\b|\buhd\b)""", RegexOption.IGNORE_CASE)
private val TV_FHD_1080P_REGEX = Regex("""(\b1080p\b|\bfhd\b|\bfull[\s._-]?hd\b)""", RegexOption.IGNORE_CASE)
private val TV_HD_720P_REGEX = Regex("""(\b720p\b|\bhd\b)""", RegexOption.IGNORE_CASE)
private val TV_SD_REGEX = Regex("""(\b480p\b|\b360p\b|\bsd\b)""", RegexOption.IGNORE_CASE)

private fun Stream.tvQualitySearchText(): String = listOfNotNull(
    name,
    title,
    description,
    quality,
    behaviorHints?.filename,
).joinToString(" ")

internal fun isTvFourKStream(stream: Stream): Boolean =
    TV_FOUR_K_REGEX.containsMatchIn(stream.tvQualitySearchText())

internal fun detectTvStreamQualityTier(stream: Stream): TvStreamQualityTier {
    val text = stream.tvQualitySearchText()
    return when {
        TV_FOUR_K_REGEX.containsMatchIn(text) -> TvStreamQualityTier.UHD_4K
        TV_FHD_1080P_REGEX.containsMatchIn(text) -> TvStreamQualityTier.FHD_1080P
        TV_HD_720P_REGEX.containsMatchIn(text) -> TvStreamQualityTier.HD_720P
        TV_SD_REGEX.containsMatchIn(text) -> TvStreamQualityTier.SD
        else -> TvStreamQualityTier.OTHER
    }
}

internal fun resolveTvPreferredAudioCodes(
    preferredAudioCode: String?,
    secondaryAudioCode: String?,
): List<String> {
    val saved = listOfNotNull(
        preferredAudioCode?.trim()?.lowercase()?.takeIf { it.isNotEmpty() },
        secondaryAudioCode?.trim()?.lowercase()?.takeIf { it.isNotEmpty() },
    ).distinct()
    return saved.ifEmpty { TV_DEFAULT_PREFERRED_AUDIO_LANGUAGES }
}

internal fun tvStreamDedupKey(stream: Stream): String {
    val url = stream.url?.lowercase()?.trim()
    val hash = stream.infoHash?.lowercase()?.trim()
    val quality = detectTvStreamQualityTier(stream).name
    val langs = detectTvStreamLanguages(stream).map { it.name }.sorted().joinToString(",")
    return when {
        !url.isNullOrEmpty() -> "u|$url"
        !hash.isNullOrEmpty() -> "h|$hash|${stream.fileIdx ?: -1}"
        else -> "t|${stream.title?.trim()?.lowercase().orEmpty()}|${stream.name?.trim()?.lowercase().orEmpty()}|$quality|$langs"
    }
}

internal data class TvCuratedStreamsResult(
    val streams: List<Stream>,
    val totalAvailableCount: Int,
    val hiddenCount: Int,
    val hasFourKVisible: Boolean,
)

internal fun curateTvStreams(
    streams: List<Stream>,
    selectedLanguage: TvStreamLanguageOption?,
    preferredAudioCode: String?,
    secondaryAudioCode: String?,
    expanded: Boolean,
    maxPerProvider: Int = TV_DEFAULT_MAX_LINKS_PER_PROVIDER,
    maxTotal: Int = TV_DEFAULT_MAX_TOTAL_CURATED_LINKS,
): TvCuratedStreamsResult {
    val preferredOptions = resolveTvPreferredAudioCodes(preferredAudioCode, secondaryAudioCode)
        .mapNotNull(::mapTvPlaybackLanguageCode)
        .distinct()
    val preferredSet = preferredOptions.toSet()

    val hasFastPreferredMatch = selectedLanguage == null &&
        preferredSet.isNotEmpty() &&
        streams.any { stream ->
            isTvFastLink(stream) && detectTvStreamLanguages(stream).any { it in preferredSet }
        }

    val filtered = when {
        selectedLanguage != null ->
            streams.filter { selectedLanguage in detectTvStreamLanguages(it) }
        hasFastPreferredMatch ->
            streams.filter { stream ->
                detectTvStreamLanguages(stream).any { it in preferredSet }
            }
        else -> streams
    }

    val ranked = filtered.sortedBy { stream ->
        val langs = detectTvStreamLanguages(stream)
        val prefIdx = preferredOptions.indexOfFirst { it in langs }
        val langRank = when {
            prefIdx >= 0 -> prefIdx
            TvStreamLanguageOption.DUAL_AUDIO in langs -> preferredOptions.size
            else -> preferredOptions.size + 1
        }
        val speedRank = when {
            isTvFastLink(stream) -> 0
            isTvVerifiedLink(stream) -> 1
            else -> 2
        }
        val tierRank = detectTvStreamQualityTier(stream).sortOrder
        speedRank * 1000 + langRank * 100 + tierRank
    }

    val seenKeys = LinkedHashSet<String>()
    val deduped = ranked.filter { seenKeys.add(tvStreamDedupKey(it)) }
    val totalAvailable = deduped.size

    if (expanded || deduped.size <= maxTotal) {
        return TvCuratedStreamsResult(
            streams = deduped,
            totalAvailableCount = totalAvailable,
            hiddenCount = 0,
            hasFourKVisible = deduped.any(::isTvFourKStream),
        )
    }

    val byProvider = deduped.groupBy { it.addonName }
    val picked = ArrayList<Stream>(maxTotal)
    for ((_, providerStreams) in byProvider) {
        if (picked.size >= maxTotal) break
        val seenTiers = HashSet<TvStreamQualityTier>()
        val providerPicked = ArrayList<Stream>(maxPerProvider)
        for (stream in providerStreams) {
            if (providerPicked.size >= maxPerProvider || picked.size + providerPicked.size >= maxTotal) break
            if (seenTiers.add(detectTvStreamQualityTier(stream))) providerPicked += stream
        }
        if (providerPicked.size < maxPerProvider && picked.size + providerPicked.size < maxTotal) {
            for (stream in providerStreams) {
                if (providerPicked.size >= maxPerProvider || picked.size + providerPicked.size >= maxTotal) break
                if (stream !in providerPicked) providerPicked += stream
            }
        }
        picked.addAll(providerPicked)
    }

    return TvCuratedStreamsResult(
        streams = picked,
        totalAvailableCount = totalAvailable,
        hiddenCount = (totalAvailable - picked.size).coerceAtLeast(0),
        hasFourKVisible = picked.any(::isTvFourKStream),
    )
}
