package com.lagradost.cloudstream3.iptvplayer

import android.content.Context
import com.lagradost.cloudstream3.plugins.CloudstreamPlugin
import com.lagradost.cloudstream3.plugins.Plugin

@CloudstreamPlugin
class IPTVPlayerPlugin : Plugin() {
    override fun load(context: Context) {
        registerMainAPI(IPTVPlayer())
    }
}
