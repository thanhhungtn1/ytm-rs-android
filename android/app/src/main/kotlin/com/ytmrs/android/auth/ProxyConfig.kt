package com.ytmrs.android.auth

import android.content.Context
import android.net.ConnectivityManager
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.URI

/** The HTTP proxy for app requests, from the saved proxy mode and custom address. */
fun proxyForRequest(context: Context, sessionStore: SessionStore): Proxy {
    val mode = runCatching { sessionStore.getProxyMode() }.getOrDefault("off")
    val spec = when (mode) {
        "custom" -> runCatching { sessionStore.getProxyUrl() }.getOrDefault("")
        "system" -> systemProxySpec(context)
        else -> null
    }
    return parseProxySpec(spec) ?: Proxy.NO_PROXY
}

private fun systemProxySpec(context: Context): String? = runCatching {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    @Suppress("DEPRECATION")
    val proxy = cm.defaultProxy ?: return null
    val host = proxy.host ?: return null
    if (proxy.port > 0) "http://$host:${proxy.port}" else null
}.getOrNull()

internal fun parseProxySpec(spec: String?): Proxy? {
    val text = spec?.trim().orEmpty()
    if (text.isEmpty()) return null
    val withScheme = if (text.contains("://")) text else "http://$text"
    return runCatching {
        val uri = URI(withScheme)
        val host = uri.host ?: return null
        val port = if (uri.port > 0) uri.port else 80
        Proxy(Proxy.Type.HTTP, InetSocketAddress(host, port))
    }.getOrNull()
}
