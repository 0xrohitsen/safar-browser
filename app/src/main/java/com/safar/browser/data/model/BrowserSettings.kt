package com.safar.browser.data.model

enum class SearchEngine(val displayName: String, val searchUrl: String) {
    GOOGLE("Google", "https://www.google.com/search?q="),
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q="),
    BRAVE("Brave Search", "https://search.brave.com/search?q="),
    BING("Bing", "https://www.bing.com/search?q="),
    ECOSIA("Ecosia", "https://www.ecosia.org/search?q=")
}

enum class DnsMode {
    REMOTE_PROXY,
    LOCAL_FALLBACK
}

data class BrowserSettings(
    val homepage: String = "safarweb3://home",
    val searchEngine: SearchEngine = SearchEngine.GOOGLE,
    val askBeforeExternalWallet: Boolean = true,
    val askBeforeExternalApp: Boolean = true,
    val autoReturnToBrowser: Boolean = true,
    val proxyAutoConnect: Boolean = false,
    val dnsMode: DnsMode = DnsMode.REMOTE_PROXY,
    val proxyFailureBehavior: String = "ask", // "ask", "stop", "direct"
    val themeMode: String = "system", // "system", "dark", "light"
    val themeAccent: String = "blue", // "blue", "emerald", "violet", "crimson", "amber"
    val doNotTrack: Boolean = true,
    val blockAds: Boolean = true,
    val blockPopups: Boolean = true,
    val blockTrackers: Boolean = true,
    val cosmeticAdFilter: Boolean = true,
    val defaultDesktopMode: Boolean = false,
    val enableZoom: Boolean = true,
    
    // DNS + Proxy System
    val enableDoh: Boolean = true,
    val dohProvider: DohProvider = DohProvider.CLOUDFLARE,
    val customDohUrl: String = "",
    val enableDnsLeakProtection: Boolean = true,
    val isProxyActive: Boolean = false
) {
    fun getSearchUrl(query: String): String {
        val trimmed = query.trim()
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return trimmed
        }
        if (trimmed.contains(".") && !trimmed.contains(" ")) {
            return "https://$trimmed"
        }
        return "${searchEngine.searchUrl}${java.net.URLEncoder.encode(trimmed, "UTF-8")}"
    }

    fun getEffectiveDohUrl(): String {
        return if (dohProvider == DohProvider.CUSTOM && customDohUrl.isNotBlank()) {
            customDohUrl.trim()
        } else {
            dohProvider.defaultUrl
        }
    }
}
