package com.nuvio.tv.ui.screens.home

import com.nuvio.tv.domain.model.CatalogRow
import com.nuvio.tv.domain.model.ContentType
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.domain.model.PosterShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class HeroSelectionTest {
    private fun item(id: String, year: String, language: String?, rating: Float = 7.5f): MetaPreview = MetaPreview(
        id = id,
        type = ContentType.MOVIE,
        name = "Movie $id",
        poster = "https://example.com/$id.jpg",
        posterShape = PosterShape.POSTER,
        background = "https://example.com/$id-bg.jpg",
        logo = null,
        description = "Desc $id",
        releaseInfo = year,
        imdbRating = rating,
        genres = emptyList(),
        language = language,
    )

    private fun row(addon: String, catalog: String, items: List<MetaPreview>): CatalogRow = CatalogRow(
        addonId = addon.lowercase(),
        addonName = addon,
        addonBaseUrl = "https://example.com",
        catalogId = catalog.lowercase(),
        catalogName = catalog,
        type = ContentType.MOVIE,
        items = items,
    )

    @Test
    fun excludesWatchedAndMixesIndianGlobalRecentAndClassic() {
        val rows = listOf(
            row(
                "IndiaStreams",
                "Bollywood Hits",
                listOf(
                    item("in_recent", "2026", "hi"),
                    item("in_watched", "2025", "hi"),
                    item("in_classic", "2010", "hi", 8.5f),
                ),
            ),
            row(
                "Cinemeta",
                "Popular",
                listOf(
                    item("gl_recent", "2025", "en"),
                    item("gl_classic", "2005", "en", 8.8f),
                ),
            ),
        )

        val selected = selectRandomizedMixedTvHeroItems(
            rows = rows,
            filter = { true },
            currentOrder = emptyList(),
            watchedIds = setOf("in_watched"),
            currentYear = 2026,
            limit = 4,
            random = Random(99L),
        )

        val ids = selected.map { it.id }.toSet()
        assertEquals(4, selected.size)
        assertFalse("in_watched" in ids)
        assertTrue("in_recent" in ids)
        assertTrue("in_classic" in ids)
        assertTrue("gl_recent" in ids)
        assertTrue("gl_classic" in ids)
    }
}
