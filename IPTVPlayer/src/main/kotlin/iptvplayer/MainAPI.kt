package com.lagradost.cloudstream3.iptvplayer

import com.lagradost.cloudstream3.*
import com.lagradost.cloudstream3.utils.XKTS
import com.lagradost.cloudstream3.utils.Utils
import com.lagradost.cloudstream3.model.*
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class MainAPI : Plugin() {
    override val name = "BYOP IPTV Player"
    override val lang = Lang.ENGLISH
    override val hasMainPage = true
    override val tvTypes = setOf(TvType.Live)
    override val providers = setOf("IPTV")
    override val connectionType = ConnectionType.Direct

    /* In‑memory cache */
    companion object {
        @Volatile private var channelsCache: List<M3uParser.ChannelEntry>? = null
        @Volatile private var cacheTimestamp: Long = 0
        private const val CACHE_TTL_MS = 5 * 60 * 1000  // 5 minutes
    }

    private fun isCacheValid() = System.currentTimeMillis() - cacheTimestamp < CACHE_TTL_MS
    private suspend fun loadChannels(): List<M3uParser.ChannelEntry> {
        if (isCacheValid() && channelsCache != null) return channelsCache!!
        val parser = M3uParser()
        val raw = parser.fetchPlaylist(DEFAULT_M3U_URL)
        val channels = parser.parse(raw)
        channelsCache = channels
        cacheTimestamp = System.currentTimeMillis()
        return channels
    }

    override suspend fun mainPage(req: Request): PageList {
        val channels = loadChannels()
        val groups = channels.groupBy { it.groupTitle ?: "Unknown" }
        return PageList(groups.map { (g, list) ->
            PageListElement(g, list.map { it.name })
        })
    }

    override suspend fun search(query: String, page: Int): PageList {
        val channels = loadChannels()
        val matched = channels.filter {
            it.name.contains(query, true) ||
                    (it.groupTitle?.contains(query, true) ?: false)
        }
        val groups = matched.groupBy { it.groupTitle ?: "Unknown" }
        return PageList(groups.map { (g, list) ->
            PageListElement(g, list.map { it.name })
        })
    }

    override suspend fun resolve(id: String, url: String): LoadResponse {
        val channels = loadChannels()
        val ch = channels.find { it.name == id || it.tvgId == id }
            ?: throw Exception("Channel not found: $id")
        return LiveStreamLoadResponse(
            ch.name,
            ch.logoUrl,
            id = ch.tvgId,
            url = ch.url
        )
    }

    override suspend fun load(id: String, url: String): List<VideoLink> {
        val channels = loadChannels()
        val ch = channels.find { it.name == id || it.tvgId == id }
            ?: throw Exception("Channel not found: $id")
        return listOf(parseLink(ch))
    }

    /** Build proper CloudStream link object */
    private fun parseLink(ch: M3uParser.ChannelEntry): VideoLink {
        val url = ch.url
        val isDash = url.endsWith(".mpd", ignoreCase = true)
        val custom = mutableMapOf<String, String>()
        ch.userAgent?.let { custom["User-Agent"] = it }
        ch.referer?.let { custom["Referer"] = it }

        // ClearKey‑driven stream
        if (ch.keyId != null && ch.key != null) {
            val kid = Base64.encodeToString(ch.keyId, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
            val key = Base64.encodeToString(ch.key, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
            return newDrmExtractorLink(
                url,
                CLEARKEY_UUID,
                mapOf("kid" to kid, "key" to key),
                custom
            )
        }

        return if (isDash) newStreamingLink(url, custom) else streamingUrlLink(url, custom)
    }
}
