package com.lagradost.cloudstream3.iptvplayer

import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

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
        val licenseType: String? = null,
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

    /** Parse an M3U/M3U8 string into ChannelEntry objects */
    fun parse(content: String): List<ChannelEntry> {
        val lines = content
            .removePrefix("\uFEFF")
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val channels = mutableListOf<ChannelEntry>()
        val pendingTags = mutableMapOf<String, String>()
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
                        url = ""
                    )
                    // Do NOT clear pendingTags if tags came before #EXTINF,
                    // normally they come between #EXTINF and the URL line.
                }
                line.startsWith("#EXTVLCOPT") -> {
                    val opt = line.substringAfter("#EXTVLCOPT:").trim()
                    if ("=" in opt) {
                        val (k, v) = opt.split("=", limit = 2)
                        pendingTags[k.trim().lowercase()] = v.trim()
                    }
                }
                line.startsWith("#KODIPROP") -> {
                    val prop = line.substringAfter("#KODIPROP:").trim()
                    if ("=" in prop) {
                        val (k, v) = prop.split("=", limit = 2)
                        pendingTags[k.trim().lowercase()] = v.trim()
                    }
                }
                line.startsWith("#") -> {
                    // Other tags – ignore
                }
                current != null -> {
                    // Split optional inline pipe headers (url|User-Agent=...&Referer=...)
                    val parts = line.split("|", limit = 2)
                    val streamUrl = parts[0].trim()
                    if (parts.size == 2) {
                        parts[1].split("&").forEach { pair ->
                            if ("=" in pair) {
                                val (k, v) = pair.split("=", limit = 2)
                                when (k.trim().lowercase()) {
                                    "user-agent" -> pendingTags["http-user-agent"] = v.trim()
                                    "referer", "referrer" -> pendingTags["http-referrer"] = v.trim()
                                }
                            }
                        }
                    }

                    val licenseKey = pendingTags["inputstream.adaptive.license_key"]
                        ?: pendingTags["license_key"]
                    val licenseType = pendingTags["inputstream.adaptive.license_type"]
                        ?: pendingTags["license_type"]
                    val manifestType = pendingTags["inputstream.adaptive.manifest_type"]
                        ?: pendingTags["manifest_type"]

                    val isClearKey = licenseType.isNullOrBlank() ||
                        licenseType.contains("clearkey", ignoreCase = true)

                    val finalKeyId = if (isClearKey) parseKeyId(licenseKey) else null
                    val finalKey = if (isClearKey) parseKey(licenseKey) else null

                    channels.add(
                        current!!.copy(
                            url = streamUrl,
                            userAgent = pendingTags["http-user-agent"],
                            referer = pendingTags["http-referrer"],
                            manifestType = manifestType,
                            licenseType = licenseType,
                            keyId = finalKeyId,
                            key = finalKey
                        )
                    )
                    current = null
                    pendingTags.clear()
                }
            }
        }
        return channels
    }

    /** Parse EXTINF key="value" attributes, preserving spaces inside quotes */
    private fun parseMeta(str: String): MutableMap<String, String> {
        val map = mutableMapOf<String, String>()
        val regex = Pattern.compile("""([A-Za-z0-9_-]+)=(?:"([^"]*)"|([^\s"]*))""")
        val m = regex.matcher(str)
        while (m.find()) {
            val value = m.group(2) ?: m.group(3) ?: ""
            map[m.group(1)] = value
        }
        return map
    }

    /** Parse the first part of a hex "kid:key" pair */
    private fun parseKeyId(data: String?): ByteArray? {
        if (data.isNullOrBlank() || ":" !in data) return null
        val hex = data.substringBefore(":").trim()
        return hexStringToByteArray(hex)
    }

    /** Parse the second part of a hex "kid:key" pair */
    private fun parseKey(data: String?): ByteArray? {
        if (data.isNullOrBlank() || ":" !in data) return null
        val hex = data.substringAfter(":").trim()
        return hexStringToByteArray(hex)
    }

    private fun hexStringToByteArray(s: String): ByteArray? {
        val clean = s.replace("-", "").replace("\\s".toRegex(), "")
        if (clean.isEmpty() || clean.length % 2 != 0) return null
        return try {
            ByteArray(clean.length / 2) { i ->
                clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
        } catch (_: Exception) {
            null
        }
    }
}
