package com.lagradost.cloudstream3.iptvplayer

import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern
import android.util.Base64

class M3uParser {
    data class ChannelEntry(
        val name: String,
        val logoUrl: String? = null,
        val tvgId: String? = null,
        val groupTitle: String? = null,
        val url: String,
        val userAgent: String? = null,
        val referer: String? = null,
        val manifestType: String? = null,
        val keyId: ByteArray? = null,
        val key: ByteArray? = null
    )

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    /** Fetch the raw playlist text from a URL */
    fun fetchPlaylist(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", DEFAULT_USER_AGENT)
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw Exception("Failed to fetch playlist: ${response.code}")
            return response.body?.string() ?: throw Exception("Empty playlist body")
        }
    }

    /** Parse a M3U/M3U8 string into ChannelEntry objects */
    fun parse(content: String): List<ChannelEntry> {
        val lines = content.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val channels = mutableListOf<ChannelEntry>()
        var pendingTags = mutableMapOf<String, String>()
        var current: ChannelEntry? = null

        for (line in lines) {
            when {
                line.startsWith("#EXTINF") -> {
                    val tagPart = line.substringAfter(":").substringBefore(",")
                    val meta = parseMeta(tagPart)
                    val name = line.substringAfter(",").trim()
                    current = ChannelEntry(
                        name = name,
                        logoUrl = meta["tvg-logo"],
                        tvgId = meta["tvg-id"],
                        groupTitle = meta["group-title"],
                        url = "", // will set when URL line encountered
                        userAgent = pendingTags["http-user-agent"],
                        referer = pendingTags["http-referrer"],
                        manifestType = pendingTags["manifest_type"],
                        keyId = parseKeyId(pendingTags["license_key"]),
                        key = parseKey(pendingTags["license_key"])
                    )
                    pendingTags.clear()
                }
                line.startsWith("#EXTVLCOPT") -> {
                    val opt = line.substringAfter("#EXTVLCOPT:").trim()
                    if ("=" in opt) {
                        val (k, v) = opt.split("=", limit = 2)
                        pendingTags[k] = v
                    }
                }
                line.startsWith("#KODIPROP") -> {
                    val prop = line.substringAfter("#KODIPROP:").trim()
                    if ("=" in prop) {
                        val (k, v) = prop.split("=", limit = 2)
                        pendingTags[k] = v
                    }
                }
                line.startsWith("#") -> {
                    // other tag – ignore
                }
                current != null -> {
                    // This is the URL line
                    current = current!!.copy(url = line)
                    channels.add(current)
                    current = null
                }
            }
        }
        return channels
    }

    /** Simple regex parser for keyId/key key pairs */
    private fun parseMeta(str: String): MutableMap<String, String> {
        val map = mutableMapOf<String, String>()
        val regex = Pattern.compile("([A-Za-z0-9_-]+)=\"?([^\"\\s]+)\"?")
        val m = regex.matcher(str)
        while (m.find()) {
            map[m.group(1)] = m.group(2)
        }
        return map
    }

    /** Parse the first part of a hex "id:key" pair */
    private fun parseKeyId(data: String?): ByteArray? {
        return data?.split(":")?.getOrNull(0)?.let { hexStringToByteArray(it) }
    }

    /** Parse the second part of a hex "id:key" pair */
    private fun parseKey(data: String?): ByteArray? {
        return data?.split(":")?.getOrNull(1)?.let { hexStringToByteArray(it) }
    }

    private fun hexStringToByteArray(s: String): ByteArray {
        val clean = s.replace("\\s".toRegex(), "")
        val len = clean.length
        val data = ByteArray(len / 2)
        for (i in 0 until len step 2) {
            data[i / 2] = ((Character.digit(clean[i], 16) shl 4) + Character.digit(clean[i + 1], 16)).toByte()
        }
        return data
    }
}
