package com.safar.browser.data.local

import android.content.Context
import android.content.SharedPreferences
import com.safar.browser.data.model.Bookmark
import com.safar.browser.data.model.BrowserSettings
import com.safar.browser.data.model.DnsMode
import com.safar.browser.data.model.DownloadItem
import com.safar.browser.data.model.HistoryItem
import com.safar.browser.data.model.ProxyProfile
import com.safar.browser.data.model.ProxyType
import com.safar.browser.data.model.QuickShortcut
import com.safar.browser.data.model.SearchEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class BrowserRepository(private val context: Context, private val database: AppDatabase) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("proxyweb3_preferences", Context.MODE_PRIVATE)

    private val _settingsFlow = MutableStateFlow(loadSettings())
    val settingsFlow = _settingsFlow.asStateFlow()

    // Quick Shortcuts Operations
    val allShortcuts: Flow<List<QuickShortcut>> = database.quickShortcutDao().getAllShortcuts()

    suspend fun insertShortcut(shortcut: QuickShortcut): Long = database.quickShortcutDao().insertShortcut(shortcut)

    suspend fun updateShortcut(shortcut: QuickShortcut) = database.quickShortcutDao().updateShortcut(shortcut)

    suspend fun deleteShortcut(id: Long) = database.quickShortcutDao().deleteShortcutById(id)

    suspend fun ensureDefaultShortcuts() {
        val existing = database.quickShortcutDao().getAllShortcutsList()
        if (existing.isEmpty()) {
            val defaults = listOf(
                QuickShortcut(title = "Google", url = "https://www.google.com", category = "Search", colorHex = 0xFF4285F4, orderIndex = 0),
                QuickShortcut(title = "CoinMarketCap", url = "https://coinmarketcap.com", category = "Market", colorHex = 0xFF3861FB, orderIndex = 1),
                QuickShortcut(title = "Aave DeFi", url = "https://app.aave.com", category = "Lending", colorHex = 0xFFB6509E, orderIndex = 2),
                QuickShortcut(title = "Uniswap", url = "https://app.uniswap.org", category = "DEX", colorHex = 0xFFFF007A, orderIndex = 3),
                QuickShortcut(title = "OpenSea", url = "https://opensea.io", category = "NFTs", colorHex = 0xFF2081E2, orderIndex = 4),
                QuickShortcut(title = "Etherscan", url = "https://etherscan.io", category = "Explorer", colorHex = 0xFF627EEA, orderIndex = 5),
                QuickShortcut(title = "DeFiLlama", url = "https://defillama.com", category = "Analytics", colorHex = 0xFF00B4D8, orderIndex = 6),
                QuickShortcut(title = "DuckDuckGo", url = "https://duckduckgo.com", category = "Privacy", colorHex = 0xFFDE5833, orderIndex = 7)
            )
            database.quickShortcutDao().insertAll(defaults)
        } else {
            // Deduplicate any duplicates in database
            val seenUrls = mutableSetOf<String>()
            val duplicatesToDelete = mutableListOf<Long>()
            existing.forEach { shortcut ->
                val normalizedUrl = shortcut.url.trim().lowercase().removeSuffix("/")
                if (normalizedUrl in seenUrls) {
                    duplicatesToDelete.add(shortcut.id)
                } else {
                    seenUrls.add(normalizedUrl)
                }
            }
            duplicatesToDelete.forEach { id ->
                database.quickShortcutDao().deleteShortcutById(id)
            }
        }
    }

    suspend fun ensureDefaultProxies() {
        if (database.proxyDao().getCount() == 0) {
            val encryptedPass = SecurityCryptoHelper.encrypt("t1snvpyrdygw")
            database.proxyDao().insertProxy(
                ProxyProfile(
                    name = "Webshare Default",
                    type = ProxyType.HTTP,
                    host = "31.59.20.176",
                    port = 6754,
                    username = "qhkenlcu",
                    encryptedPassword = encryptedPass,
                    locationLabel = "Webshare Node",
                    isDefault = true,
                    notes = "Default HTTP proxy (31.59.20.176:6754)"
                )
            )
        }
    }

    // Proxy Operations
    val allProxies: Flow<List<ProxyProfile>> = database.proxyDao().getAllProxies()

    suspend fun insertProxy(proxy: ProxyProfile): Long = database.proxyDao().insertProxy(proxy)

    suspend fun updateProxy(proxy: ProxyProfile) = database.proxyDao().updateProxy(proxy)

    suspend fun deleteProxy(proxy: ProxyProfile) = database.proxyDao().deleteProxy(proxy)

    suspend fun deleteProxyById(id: Long) = database.proxyDao().deleteProxyById(id)

    suspend fun getProxyById(id: Long): ProxyProfile? = database.proxyDao().getProxyById(id)

    suspend fun setDefaultProxy(id: Long) {
        database.proxyDao().clearAllDefaults()
        database.proxyDao().setDefaultProxy(id)
    }

    suspend fun getDefaultProxy(): ProxyProfile? = database.proxyDao().getDefaultProxy()

    // History Operations
    val allHistory: Flow<List<HistoryItem>> = database.historyDao().getAllHistory()
    val recentHistory: Flow<List<HistoryItem>> = database.historyDao().getRecentHistory(10)

    suspend fun addHistory(url: String, title: String, isPrivate: Boolean) {
        if (isPrivate || url.isBlank() || url.startsWith("about:") || url.startsWith("data:")) return
        database.historyDao().insertHistory(
            HistoryItem(
                url = url,
                title = title.ifBlank { url },
                visitedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteHistory(id: Long) = database.historyDao().deleteHistoryById(id)

    suspend fun clearHistory() = database.historyDao().clearAllHistory()

    // Bookmarks Operations
    val allBookmarks: Flow<List<Bookmark>> = database.bookmarkDao().getAllBookmarks()

    suspend fun addBookmark(url: String, title: String): Long {
        return database.bookmarkDao().insertBookmark(
            Bookmark(
                url = url,
                title = title.ifBlank { url }
            )
        )
    }

    suspend fun isBookmarked(url: String): Boolean {
        return database.bookmarkDao().getBookmarkByUrl(url) != null
    }

    suspend fun deleteBookmark(id: Long) = database.bookmarkDao().deleteBookmarkById(id)

    suspend fun deleteBookmarkByUrl(url: String) = database.bookmarkDao().deleteBookmarkByUrl(url)

    // Downloads Operations
    val allDownloads: Flow<List<DownloadItem>> = database.downloadDao().getAllDownloads()

    suspend fun addDownload(download: DownloadItem): Long = database.downloadDao().insertDownload(download)

    suspend fun deleteDownload(id: Long) = database.downloadDao().deleteDownloadById(id)

    suspend fun clearDownloads() = database.downloadDao().clearAllDownloads()

    // Settings
    private fun loadSettings(): BrowserSettings {
        val searchEngineName = prefs.getString("pref_search_engine", SearchEngine.GOOGLE.name) ?: SearchEngine.GOOGLE.name
        val searchEngine = try {
            SearchEngine.valueOf(searchEngineName)
        } catch (e: Exception) {
            SearchEngine.GOOGLE
        }

        val dnsModeName = prefs.getString("pref_dns_mode", DnsMode.REMOTE_PROXY.name) ?: DnsMode.REMOTE_PROXY.name
        val dnsMode = try {
            DnsMode.valueOf(dnsModeName)
        } catch (e: Exception) {
            DnsMode.REMOTE_PROXY
        }

        return BrowserSettings(
            homepage = prefs.getString("pref_homepage", "safarweb3://home") ?: "safarweb3://home",
            searchEngine = searchEngine,
            askBeforeExternalWallet = prefs.getBoolean("pref_ask_wallet", true),
            askBeforeExternalApp = prefs.getBoolean("pref_ask_external_app", true),
            autoReturnToBrowser = prefs.getBoolean("pref_return_browser", true),
            proxyAutoConnect = prefs.getBoolean("pref_auto_connect", false),
            dnsMode = dnsMode,
            proxyFailureBehavior = prefs.getString("pref_failure_behavior", "ask") ?: "ask",
            themeMode = prefs.getString("pref_theme_mode", "system") ?: "system",
            themeAccent = prefs.getString("pref_theme_accent", "blue") ?: "blue",
            doNotTrack = prefs.getBoolean("pref_do_not_track", true),
            blockAds = prefs.getBoolean("pref_block_ads", true),
            blockPopups = prefs.getBoolean("pref_block_popups", true),
            blockTrackers = prefs.getBoolean("pref_block_trackers", true),
            cosmeticAdFilter = prefs.getBoolean("pref_cosmetic_ad_filter", true)
        )
    }

    fun updateSettings(newSettings: BrowserSettings) {
        prefs.edit()
            .putString("pref_homepage", newSettings.homepage)
            .putString("pref_search_engine", newSettings.searchEngine.name)
            .putBoolean("pref_ask_wallet", newSettings.askBeforeExternalWallet)
            .putBoolean("pref_ask_external_app", newSettings.askBeforeExternalApp)
            .putBoolean("pref_return_browser", newSettings.autoReturnToBrowser)
            .putBoolean("pref_auto_connect", newSettings.proxyAutoConnect)
            .putString("pref_dns_mode", newSettings.dnsMode.name)
            .putString("pref_failure_behavior", newSettings.proxyFailureBehavior)
            .putString("pref_theme_mode", newSettings.themeMode)
            .putString("pref_theme_accent", newSettings.themeAccent)
            .putBoolean("pref_do_not_track", newSettings.doNotTrack)
            .putBoolean("pref_block_ads", newSettings.blockAds)
            .putBoolean("pref_block_popups", newSettings.blockPopups)
            .putBoolean("pref_block_trackers", newSettings.blockTrackers)
            .putBoolean("pref_cosmetic_ad_filter", newSettings.cosmeticAdFilter)
            .apply()
        _settingsFlow.value = newSettings
    }
}
