package com.nuvio.tv.ui.screens.stream

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.FilterChip
import androidx.tv.material3.FilterChipDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.domain.model.Stream
import com.nuvio.tv.ui.theme.NuvioTheme

enum class TvStreamLanguageOption(val label: String) {
    HINDI("Hindi"),
    ENGLISH("English"),
    DUAL_AUDIO("Dual Audio"),
    TAMIL("Tamil"),
    TELUGU("Telugu"),
    MALAYALAM("Malayalam"),
    KANNADA("Kannada"),
    JAPANESE("Japanese"),
    KOREAN("Korean"),
    SPANISH("Spanish"),
}

private val TV_HINDI_REGEX = Regex("""(\bhindi\b|\bhin\b|\bहिन्दी\b|\bहिंदी\b|🇮🇳)""", RegexOption.IGNORE_CASE)
private val TV_ENGLISH_REGEX = Regex("""(\benglish\b|\beng\b|🇺🇸|🇬🇧)""", RegexOption.IGNORE_CASE)
private val TV_DUAL_AUDIO_REGEX = Regex("""(\bdual[\s._-]?audio\b|\bmulti[\s._-]?audio\b|\bdual\b)""", RegexOption.IGNORE_CASE)
private val TV_TAMIL_REGEX = Regex("""(\btamil\b|\btam\b)""", RegexOption.IGNORE_CASE)
private val TV_TELUGU_REGEX = Regex("""(\btelugu\b|\btel\b)""", RegexOption.IGNORE_CASE)
private val TV_MALAYALAM_REGEX = Regex("""(\bmalayalam\b|\bmal\b)""", RegexOption.IGNORE_CASE)
private val TV_KANNADA_REGEX = Regex("""(\bkannada\b|\bkan\b)""", RegexOption.IGNORE_CASE)
private val TV_JAPANESE_REGEX = Regex("""(\bjapanese\b|\bjpn\b|\bjap\b|🇯🇵)""", RegexOption.IGNORE_CASE)
private val TV_KOREAN_REGEX = Regex("""(\bkorean\b|\bkor\b|🇰🇷)""", RegexOption.IGNORE_CASE)
private val TV_SPANISH_REGEX = Regex("""(\bspanish\b|\bespañol\b|\bspa\b|\blatino\b|\bcastellano\b|🇪🇸|🇲🇽)""", RegexOption.IGNORE_CASE)

internal fun detectTvStreamLanguages(stream: Stream): Set<TvStreamLanguageOption> {
    val haystack = buildString {
        stream.name?.let { append(it).append(' ') }
        stream.title?.let { append(it).append(' ') }
        stream.description?.let { append(it).append(' ') }
        stream.behaviorHints?.filename?.let { append(it).append(' ') }
    }
    if (haystack.isBlank()) return emptySet()

    val found = LinkedHashSet<TvStreamLanguageOption>()
    if (TV_HINDI_REGEX.containsMatchIn(haystack)) found += TvStreamLanguageOption.HINDI
    if (TV_ENGLISH_REGEX.containsMatchIn(haystack)) found += TvStreamLanguageOption.ENGLISH
    if (TV_DUAL_AUDIO_REGEX.containsMatchIn(haystack)) found += TvStreamLanguageOption.DUAL_AUDIO
    if (TV_TAMIL_REGEX.containsMatchIn(haystack)) found += TvStreamLanguageOption.TAMIL
    if (TV_TELUGU_REGEX.containsMatchIn(haystack)) found += TvStreamLanguageOption.TELUGU
    if (TV_MALAYALAM_REGEX.containsMatchIn(haystack)) found += TvStreamLanguageOption.MALAYALAM
    if (TV_KANNADA_REGEX.containsMatchIn(haystack)) found += TvStreamLanguageOption.KANNADA
    if (TV_JAPANESE_REGEX.containsMatchIn(haystack)) found += TvStreamLanguageOption.JAPANESE
    if (TV_KOREAN_REGEX.containsMatchIn(haystack)) found += TvStreamLanguageOption.KOREAN
    if (TV_SPANISH_REGEX.containsMatchIn(haystack)) found += TvStreamLanguageOption.SPANISH
    return found
}

internal fun mapTvPlaybackLanguageCode(code: String?): TvStreamLanguageOption? {
    return when (code?.trim()?.lowercase()) {
        "hi", "hin", "hindi" -> TvStreamLanguageOption.HINDI
        "en", "eng", "english" -> TvStreamLanguageOption.ENGLISH
        "ta", "tam", "tamil" -> TvStreamLanguageOption.TAMIL
        "te", "tel", "telugu" -> TvStreamLanguageOption.TELUGU
        "ml", "mal", "malayalam" -> TvStreamLanguageOption.MALAYALAM
        "kn", "kan", "kannada" -> TvStreamLanguageOption.KANNADA
        "ja", "jpn", "japanese" -> TvStreamLanguageOption.JAPANESE
        "ko", "kor", "korean" -> TvStreamLanguageOption.KOREAN
        "es", "spa", "spanish" -> TvStreamLanguageOption.SPANISH
        else -> null
    }
}

internal fun collectTvLanguageCounts(streams: List<Stream>): Map<TvStreamLanguageOption, Int> {
    val counts = LinkedHashMap<TvStreamLanguageOption, Int>()
    streams.forEach { stream ->
        detectTvStreamLanguages(stream).forEach { lang ->
            counts[lang] = (counts[lang] ?: 0) + 1
        }
    }
    return counts
}

private val TV_FAST_CACHED_REGEX = Regex("""(\[RD\+\]|\[AD\+\]|\[PM\+\]|\[TB\+\]|\[DL\+\]|⚡|\bcached\b|\binstant\b)""", RegexOption.IGNORE_CASE)
private val TV_SEEDER_COUNT_REGEX = Regex("""(?:👤|👥|seeders?:?)\s*(\d+)""", RegexOption.IGNORE_CASE)

internal fun isTvFastLink(stream: Stream): Boolean {
    val url = stream.url.orEmpty()
    if (url.startsWith("http", ignoreCase = true) && stream.infoHash.isNullOrBlank()) {
        return true
    }
    val text = listOfNotNull(stream.name, stream.title, stream.description).joinToString(" ")
    if (TV_FAST_CACHED_REGEX.containsMatchIn(text)) return true
    val seeders = TV_SEEDER_COUNT_REGEX.find(text)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
    return seeders >= 15
}

internal fun isTvVerifiedLink(stream: Stream): Boolean {
    if (isTvFastLink(stream)) return true
    val source = stream.addonName.lowercase()
    return source.contains("torrentio") ||
        source.contains("mediafusion") ||
        source.contains("comet") ||
        source.contains("knightcrawler") ||
        source.contains("nuvio") ||
        source.contains("maxstream")
}

internal fun applyTvLanguageSortAndFilter(
    streams: List<Stream>,
    selectedLanguage: TvStreamLanguageOption?,
    preferredAudioCode: String?,
    secondaryAudioCode: String?,
): List<Stream> {
    val primary = mapTvPlaybackLanguageCode(preferredAudioCode)
    val secondary = mapTvPlaybackLanguageCode(secondaryAudioCode)

    val filtered = if (selectedLanguage == null) {
        streams
    } else {
        streams.filter { selectedLanguage in detectTvStreamLanguages(it) }
    }

    return filtered.sortedBy { stream ->
        val langs = detectTvStreamLanguages(stream)
        val langRank = when {
            primary != null && primary in langs -> 0
            secondary != null && secondary in langs -> 1
            TvStreamLanguageOption.DUAL_AUDIO in langs -> 2
            else -> 3
        }
        val speedRank = when {
            isTvFastLink(stream) -> 0
            isTvVerifiedLink(stream) -> 1
            else -> 2
        }
        langRank * 10 + speedRank
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun LanguageFilterChipsRow(
    languageCounts: Map<TvStreamLanguageOption, Int>,
    selectedLanguage: TvStreamLanguageOption?,
    onLanguageSelected: (TvStreamLanguageOption?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = TvStreamLanguageOption.entries.filter { (languageCounts[it] ?: 0) > 0 }
    if (options.isEmpty()) return

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        contentPadding = PaddingValues(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "lang_all") {
            TvLanguageChip(
                label = "All Languages",
                selected = selectedLanguage == null,
                onClick = { onLanguageSelected(null) },
            )
        }
        items(options, key = { it.name }) { option ->
            val count = languageCounts[option] ?: 0
            TvLanguageChip(
                label = "${option.label} ($count)",
                selected = selectedLanguage == option,
                onClick = {
                    onLanguageSelected(if (selectedLanguage == option) null else option)
                },
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvLanguageChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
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
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
}
