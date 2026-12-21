package com.lagradost.cloudstream3.iptvplayer

import android.util.Base64
import com.lagradost.cloudstream3.*
import com.lagradost.cloudstream3.utils.*
import java.util.UUID

class IPTVPlayer : MainAPI() {
    override var name = "BYOP IPTV Player"
    override var lang = "en"
    override val hasMainPage = true
    override val supportedTypes = setOf(TvType.Live)

    companion object {
        private val CLEARKEY_SCHEME_UUID: UUID =
            UUID.fromString("e2719d58-a985-b3c9-781a-b030af78d30e")

        @Volatile
        private var channelsCache: List<M3uParser.ChannelEntry>? = null

        @Volatile
        private var cacheTimestamp: Long = 0L

        private const val CACHE_TTL_MS = 5 * 60 * 1000L // 5 minutes
    }

    private fun isCacheValid() =
        System.currentTimeMillis() - cacheTimestamp < CACHE_TTL_MS

    private suspend fun loadChannels(): List<M3uParser.ChannelEntry> {
        if (isCacheValid() && channelsCache != null) return channelsCache!!
        if (DEFAULT_M3U_URL.isBlank()) return emptyList()

        val parser = M3uParser()
        val raw = parser.fetchPlaylist(DEFAULT_M3U_URL)
        val channels = parser.parse(raw)
        channelsCache = channels
        cacheTimestamp = System.currentTimeMillis()
        return channels
    }

    private fun M3uParser.ChannelEntry.toSearchResponse(): LiveSearchResponse {
        return newLiveSearchResponse(
            name = this.name,
            url = this.url,
            type = TvType.Live
        ) {
            this.posterUrl = this@toSearchResponse.logoUrl
        }
    }

    override suspend fun getMainPage(
        page: Int,
        request: MainPageRequest
    ): HomePageResponse {
        val channels = loadChannels()
        val groups = channels.groupBy { it.groupTitle?.ifBlank { null } ?: "Channels" }
        val rows = groups.map { (group, list) ->
            HomePageList(
                name = group,
                list = list.map { it.toSearchResponse() },
                isHorizontalImages = true
            )
        }
        return newHomePageResponse(rows, hasNext = false)
    }

    override suspend fun search(query: String): List<SearchResponse> {
        val channels = loadChannels()
        return channels.filter {
            it.name.contains(query, ignoreCase = true) ||
                (it.groupTitle?.contains(query, ignoreCase = true) ?: false)
        }.map { it.toSearchResponse() }
    }

    private fun findChannel(
        channels: List<M3uParser.ChannelEntry>,
        id: String
    ): M3uParser.ChannelEntry? {
        val clean = id.replace(Regex("^(NONE/)+"), "").trim()
        return channels.find {
            it.url == id || it.url == clean || it.tvgId == clean || it.name == clean
        }
    }

    override suspend fun load(url: String): LoadResponse {
        val channels = loadChannels()
        val ch = findChannel(channels, url)
            ?: throw ErrorLoadingException("Channel not found: $url")

        return newLiveStreamLoadResponse(
            name = ch.name,
            url = ch.url,
            dataUrl = ch.url
        ) {
            this.posterUrl = ch.logoUrl
            this.plot = ch.groupTitle
        }
    }

    override suspend fun loadLinks(
        data: String,
        isCasting: Boolean,
        subtitleCallback: (SubtitleFile) -> Unit,
        callback: (ExtractorLink) -> Unit
    ): Boolean {
        val channels = loadChannels()
        val ch = findChannel(channels, data) ?: return false

        val streamUrl = ch.url
        val isDash = streamUrl.contains(".mpd", ignoreCase = true) ||
            ch.manifestType.equals("mpd", ignoreCase = true) ||
            (ch.keyId != null && ch.key != null)
        val linkType = if (isDash) ExtractorLinkType.DASH else ExtractorLinkType.M3U8

        val customHeaders = mutableMapOf<String, String>()
        ch.userAgent?.let { customHeaders["User-Agent"] = it }
        ch.referer?.let { customHeaders["Referer"] = it }

        val keyIdBytes = ch.keyId
        val keyBytes = ch.key
        if (keyIdBytes != null && keyIdBytes.isNotEmpty() && keyBytes != null && keyBytes.isNotEmpty()) {
            val kidB64 = Base64.encodeToString(
                keyIdBytes,
                Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
            )
            val keyB64 = Base64.encodeToString(
                keyBytes,
                Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
            )
            callback.invoke(
                newDrmExtractorLink(
                    source = name,
                    name = ch.name,
                    url = streamUrl,
                    type = linkType,
                    uuid = CLEARKEY_SCHEME_UUID
                ) {
                    this.referer = ch.referer ?: ""
                    this.headers = customHeaders
                    this.kid = kidB64
                    this.key = keyB64
                }
            )
        } else {
            callback.invoke(
                newExtractorLink(
                    source = name,
                    name = ch.name,
                    url = streamUrl,
                    type = linkType
                ) {
                    this.referer = ch.referer ?: ""
                    this.headers = customHeaders
                }
            )
        }
        return true
    }
}
