package com.nuvio.tv.ui.screens.home

import com.nuvio.tv.domain.model.CatalogRow
import com.nuvio.tv.domain.model.MetaPreview
import kotlin.random.Random

private val TV_HERO_YEAR_REGEX = Regex("(19|20)\\d{2}")

private val TV_INDIAN_CATALOG_MARKERS = listOf(
    "india",
    "indian",
    "hindi",
    "bollywood",
    "bharat",
    "desicine",
    "mediafusion",
    "indiastreams",
    "tollywood",
    "kollywood",
    "punjabi",
    "marathi",
    "tamil",
    "telugu",
    "malayalam",
)

private val TV_INDIAN_LANGUAGE_MARKERS = setOf(
    "hi", "hin", "hindi",
    "ta", "tam", "tamil",
    "te", "tel", "telugu",
    "ml", "mal", "malayalam",
    "pa", "pan", "punjabi",
    "mr", "mar", "marathi",
    "bn", "ben", "bengali",
    "kn", "kan", "kannada",
)

internal fun isIndianOrHindiTvCandidate(item: MetaPreview, row: CatalogRow): Boolean {
    val lang = item.language?.trim()?.lowercase().orEmpty()
    if (lang.isNotEmpty()) {
        val tokens = lang.split(',', '/', '|', ' ').map { it.trim() }.filter { it.isNotEmpty() }
        if (tokens.any { it in TV_INDIAN_LANGUAGE_MARKERS }) return true
    }
    val country = item.country?.trim()?.lowercase().orEmpty()
    if (country.contains("india")) return true
    if (item.genres.any { g ->
            val gl = g.lowercase()
            gl.contains("bollywood") || gl.contains("indian") || gl.contains("hindi")
        }
    ) {
        return true
    }
    val sourceText = "${row.addonName} ${row.catalogName} ${row.catalogId}".lowercase()
    return TV_INDIAN_CATALOG_MARKERS.any { marker -> sourceText.contains(marker) }
}

internal fun extractTvHeroReleaseYear(item: MetaPreview): Int? {
    val raw = item.released ?: item.releaseInfo ?: return null
    return TV_HERO_YEAR_REGEX.find(raw)?.value?.toIntOrNull()
}

internal fun selectRandomizedMixedTvHeroItems(
    rows: List<CatalogRow>,
    filter: (MetaPreview) -> Boolean,
    currentOrder: List<String>,
    watchedIds: Set<String>,
    currentYear: Int,
    limit: Int = 7,
    random: Random,
): List<MetaPreview> {
    if (rows.isEmpty() || limit <= 0) return emptyList()

    val candidates = rows.flatMap { row ->
        row.items.filter(filter).map { item -> item to row }
    }.distinctBy { (item, _) -> item.id }

    if (candidates.isEmpty()) return emptyList()

    val unwatched = if (watchedIds.isEmpty()) {
        candidates
    } else {
        candidates.filterNot { (item, _) -> item.id in watchedIds }.ifEmpty { candidates }
    }

    val byId = unwatched.associate { (item, _) -> item.id to item }
    val preserved = currentOrder.mapNotNull { id -> byId[id] }
    if (preserved.size >= limit) {
        return preserved.take(limit)
    }

    val preservedIds = preserved.mapTo(HashSet()) { it.id }
    val remaining = unwatched.filterNot { (item, _) -> item.id in preservedIds }

    val recentThresholdYear = currentYear - 2
    val indianRecent = mutableListOf<MetaPreview>()
    val indianClassic = mutableListOf<MetaPreview>()
    val globalRecent = mutableListOf<MetaPreview>()
    val globalClassic = mutableListOf<MetaPreview>()

    for ((item, row) in remaining) {
        val isIndian = isIndianOrHindiTvCandidate(item, row)
        val year = extractTvHeroReleaseYear(item)
        val isRecent = year != null && year >= recentThresholdYear
        when {
            isIndian && isRecent -> indianRecent += item
            isIndian -> indianClassic += item
            isRecent -> globalRecent += item
            else -> globalClassic += item
        }
    }

    fun List<MetaPreview>.shuffledClassicPool(): MutableList<MetaPreview> {
        val topPool = sortedByDescending { it.imdbRating?.toDouble() ?: 0.0 }
            .take((size / 2).coerceAtLeast(limit * 2))
            .shuffled(random)
        val rest = filterNot { it in topPool }.shuffled(random)
        return (topPool + rest).toMutableList()
    }

    val buckets = listOf(
        indianRecent.shuffled(random).toMutableList(),
        globalRecent.shuffled(random).toMutableList(),
        indianClassic.shuffledClassicPool(),
        globalClassic.shuffledClassicPool(),
    ).filter { it.isNotEmpty() }

    val newlyPicked = mutableListOf<MetaPreview>()
    val seenIds = HashSet(preservedIds)
    val indices = IntArray(buckets.size)
    val needed = (limit - preserved.size).coerceAtLeast(0)

    var madeProgress = true
    while (newlyPicked.size < needed && madeProgress) {
        madeProgress = false
        for (bIndex in buckets.indices) {
            if (newlyPicked.size >= needed) break
            val bucket = buckets[bIndex]
            while (indices[bIndex] < bucket.size) {
                val candidate = bucket[indices[bIndex]++]
                if (seenIds.add(candidate.id)) {
                    newlyPicked += candidate
                    madeProgress = true
                    break
                }
            }
        }
    }

    return preserved + newlyPicked.shuffled(random)
}
