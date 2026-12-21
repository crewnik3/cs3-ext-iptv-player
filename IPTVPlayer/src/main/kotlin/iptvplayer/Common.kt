package com.lagradost.cloudstream3.iptvplayer

import com.lagradost.cloudstream3.TvType

// UUID for W3C ClearKey DRM
const val CLEARKEY_UUID = "org.w3.clearkey"

// Alternative ClearKey identifier
const val CLEARKEY_ALTERNATIVE = "clearkey"

// Sample public DASH-IF / HLS test streams
val FASTMTRACKER_TEST_STREAMS = listOf(
    "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
    "https://test-streams.mux.dev/mpd/the-orange-blinding.mpd"
)

// Shaka Laboratory ClearKey test streams
val SHAKA_CLEARKEY_TEST_STREAMS = emptyList<String>()

// Default fallback M3U playlist URL (replace with your own)
const val DEFAULT_M3U_URL = "https://raw.githubusercontent.com/sani3122/sanify/refs/heads/main/live_matches.m3u"

// Default headers
const val DEFAULT_USER_AGENT = "CloudStream3/1.0 (BYOP IPTV Player)"
val DEFAULT_HEADERS = mapOf("User-Agent" to DEFAULT_USER_AGENT)
val TMP_HEADERS = mapOf("Referer" to "https://example.com/")

val EMPTY_LIST = emptyList<String>()
val EMPTY_SET = emptySet<String>()

val GROUP_LIST = mapOf(
    "Movies" to "Movies and TV Shows",
    "Series" to "TV Series and Dramas",
    "Sports" to "Live Sports Events",
    "News" to "News Channels",
    "Kids" to "Children's Programming"
)

val DEFAULT_LIST = emptyList<String>()
