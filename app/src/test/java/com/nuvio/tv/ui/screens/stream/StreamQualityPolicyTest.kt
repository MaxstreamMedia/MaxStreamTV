package com.nuvio.tv.ui.screens.stream

import com.nuvio.tv.domain.model.Stream
import com.nuvio.tv.ui.components.StartupDestination
import com.nuvio.tv.ui.components.resolveTvLandingRoute
import com.nuvio.tv.ui.components.startupDestinationForRoute
import com.nuvio.tv.ui.navigation.Screen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamQualityPolicyTest {

    private fun tvStream(
        title: String,
        name: String = "1080p",
        url: String? = "https://example.com/${title.hashCode()}.mp4",
        infoHash: String? = null,
        addonName: String = "ProviderA",
    ) = Stream(
        name = name,
        title = title,
        description = null,
        url = url,
        ytId = null,
        infoHash = infoHash,
        fileIdx = null,
        externalUrl = null,
        behaviorHints = null,
        addonName = addonName,
        addonLogo = null,
        quality = name,
    )

    @Test
    fun `tv landing route swaps to omni when available and treats omni as home startup`() {
        assertEquals(Screen.Omni.route, resolveTvLandingRoute(Screen.Home.route, omniAvailable = true))
        assertEquals(Screen.Home.route, resolveTvLandingRoute(Screen.Home.route, omniAvailable = false))
        assertEquals(Screen.Home.route, resolveTvLandingRoute(Screen.Omni.route, omniAvailable = false))
        assertEquals(StartupDestination.Home, startupDestinationForRoute(Screen.Omni.route))
    }

    @Test
    fun `default preferred audio codes are hindi then english`() {
        assertEquals(listOf("hi", "en"), resolveTvPreferredAudioCodes(null, null))
        assertEquals(listOf("ta", "en"), resolveTvPreferredAudioCodes("ta", "en"))
    }

    @Test
    fun `tv keeps 4k streams deduplicates caps and expands`() {
        val list = (1..12).map { i ->
            tvStream(
                title = "Hindi Movie $i",
                name = if (i == 1) "2160p" else if (i % 2 == 0) "1080p" else "720p",
                url = "https://cdn.example.com/tv-$i.mp4",
            )
        } + tvStream(
            title = "Dup Hindi 4K",
            name = "2160p",
            url = "https://cdn.example.com/tv-1.mp4",
        )
        val curated = curateTvStreams(list, null, null, null, expanded = false)
        assertEquals(12, curated.totalAvailableCount)
        assertTrue(curated.hasFourKVisible)
        assertEquals(3, curated.streams.size)
        assertEquals(9, curated.hiddenCount)

        val expanded = curateTvStreams(list, null, null, null, expanded = true)
        assertEquals(12, expanded.streams.size)
        assertEquals(0, expanded.hiddenCount)
    }

    @Test
    fun `fast link aware fallback prevents p2p match from hiding direct http link`() {
        val list = listOf(
            tvStream(title = "Hindi P2P Torrent", name = "1080p", url = null, infoHash = "abcdef1234567890"),
            tvStream(title = "Direct Stream", name = "1080p", url = "https://cdn.example.com/direct.mp4"),
        )
        val result = curateTvStreams(list, null, "hi", null, expanded = true)
        assertEquals(2, result.streams.size)
        assertEquals("https://cdn.example.com/direct.mp4", result.streams.first().url)
        assertFalse(result.hasFourKVisible)
    }
}
