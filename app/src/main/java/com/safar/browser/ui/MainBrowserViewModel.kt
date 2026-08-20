package com.safar.browser.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.safar.browser.data.local.AppDatabase
import com.safar.browser.data.local.BrowserRepository
import com.safar.browser.data.local.SecurityCryptoHelper
import com.safar.browser.data.model.Bookmark
import com.safar.browser.data.model.BrowserSettings
import com.safar.browser.data.model.DownloadItem
import com.safar.browser.data.model.HistoryItem
import com.safar.browser.data.model.LinkContextMenuData
import com.safar.browser.data.model.ProxyProfile
import com.safar.browser.data.model.ProxyStatus
import com.safar.browser.data.model.ProxyType
import com.safar.browser.data.model.QuickShortcut
import com.safar.browser.data.model.TabState
import com.safar.browser.data.proxy.ProxyManager
import com.safar.browser.data.proxy.ProxyTestResult
import com.safar.browser.data.proxy.ProxyTester
import com.safar.browser.data.wallet.ExternalRequest
import com.safar.browser.data.wallet.WalletIntegrationHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.safar.browser.data.local.SearchSuggestionEngine
import com.safar.browser.data.model.SearchSuggestion
import com.safar.browser.data.model.SuggestionType

/** Holds metadata about a download waiting for user confirmation */
data class PendingDownload(
    val url: String,
    val fileName: String,
    val mimeType: String,
    val contentLength: Long,
    val userAgent: String,
    val contentDisposition: String?
)

class MainBrowserViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application)
    val repository = BrowserRepository(application, database)
    val proxyManager = ProxyManager(application)
    val suggestionEngine = SearchSuggestionEngine(application, database)

    // Current Bottom Navigation Section: 0 -> Browser, 1 -> Proxy, 2 -> Settings
    private val _currentSection = MutableStateFlow(0)
    val currentSection = _currentSection.asStateFlow()

    // Tabs Management
    private val _tabs = MutableStateFlow<List<TabState>>(listOf(TabState(isHome = true)))
    val tabs = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow(_tabs.value.first().id)
    val activeTabId = _activeTabId.asStateFlow()

    // Search / URL bar input
    private val _urlInputText = MutableStateFlow("")
    val urlInputText = _urlInputText.asStateFlow()

    private val _isSearchFocused = MutableStateFlow(false)
    val isSearchFocused = _isSearchFocused.asStateFlow()

    // Smart Autocomplete Suggestions
    private val _autocompleteSuggestions = MutableStateFlow<List<SearchSuggestion>>(emptyList())
    val autocompleteSuggestions = _autocompleteSuggestions.asStateFlow()
    private var suggestionDebounceJob: Job? = null

    fun updateAutocompleteQuery(query: String, isPrivate: Boolean = false) {
        suggestionDebounceJob?.cancel()
        suggestionDebounceJob = viewModelScope.launch {
            delay(120) // Fast non-blocking debounce
            val currentEngine = settings.value.searchEngine
            val results = suggestionEngine.getSuggestions(
                query = query,
                isPrivate = isPrivate,
                searchEngine = currentEngine,
                limit = 7
            )
            _autocompleteSuggestions.value = results
        }
    }

    // Link Long Press Context Menu State
    private val _linkContextMenuTarget = MutableStateFlow<LinkContextMenuData?>(null)
    val linkContextMenuTarget = _linkContextMenuTarget.asStateFlow()

    fun showLinkContextMenu(url: String, title: String? = null, isImage: Boolean = false, srcUrl: String? = null) {
        _linkContextMenuTarget.value = LinkContextMenuData(
            url = url,
            title = title,
            isImage = isImage,
            srcUrl = srcUrl
        )
    }

    fun dismissLinkContextMenu() {
        _linkContextMenuTarget.value = null
    }

    fun openLinkInNewTab(url: String, isPrivate: Boolean = false, inBackground: Boolean = false) {
        val defaultDesktop = settings.value.defaultDesktopMode
        val newTab = TabState(
            url = url,
            isHome = false,
            isPrivate = isPrivate,
            title = url,
            isLoading = true,
            isDesktopMode = defaultDesktop
        )
        _tabs.value = _tabs.value + newTab
        if (!inBackground) {
            _activeTabId.value = newTab.id
            _urlInputText.value = url
            _showTabSwitcher.value = false
            _currentSection.value = 0
            _snackbarMessage.value = if (isPrivate) "🔒 Opened in new private tab" else "🌐 Opened in new tab"
        } else {
            _snackbarMessage.value = if (isPrivate) "🔒 Opened in background private tab" else "🗂️ Opened in background tab"
        }
        dismissLinkContextMenu()
    }

    fun copyLinkToClipboard(context: Context, url: String) {
        try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val clip = ClipData.newPlainText("URL", url)
            clipboard?.setPrimaryClip(clip)
            _snackbarMessage.value = "📋 Link copied to clipboard"
        } catch (e: Exception) {
            _snackbarMessage.value = "Failed to copy link"
        }
        dismissLinkContextMenu()
    }

    fun copyCleanLinkToClipboard(context: Context, url: String) {
        try {
            val clean = cleanUrl(url)
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val clip = ClipData.newPlainText("Clean URL", clean)
            clipboard?.setPrimaryClip(clip)
            _snackbarMessage.value = "✨ Clean link copied (tracking removed)"
        } catch (e: Exception) {
            _snackbarMessage.value = "Failed to copy clean link"
        }
        dismissLinkContextMenu()
    }

    fun cleanUrl(rawUrl: String): String {
        return try {
            val uri = Uri.parse(rawUrl)
            val scheme = uri.scheme?.lowercase() ?: return rawUrl
            if (scheme != "http" && scheme != "https") return rawUrl

            val trackingParams = setOf(
                "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content", "utm_id", "utm_name", "utm_reader",
                "fbclid", "gclid", "gclsrc", "dclid", "msclkid", "twclid", "igshid", "yclid",
                "mc_eid", "_hsenc", "_hsmi", "vero_id", "mkt_tok", "si", "ref", "ref_src",
                "feature", "source", "_openstat", "wickedid", "zanpid", "sc_customer"
            )

            val queryParameterNames = uri.queryParameterNames
            if (queryParameterNames.isEmpty()) return rawUrl

            val builder = uri.buildUpon().clearQuery()
            for (param in queryParameterNames) {
                if (!trackingParams.contains(param.lowercase())) {
                    for (value in uri.getQueryParameters(param)) {
                        builder.appendQueryParameter(param, value)
                    }
                }
            }
            builder.build().toString()
        } catch (e: Exception) {
            rawUrl
        }
    }

    fun shareLink(context: Context, url: String) {
        try {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                putExtra(Intent.EXTRA_TEXT, url)
                type = "text/plain"
            }
            val shareIntent = Intent.createChooser(sendIntent, "Share Link via")
            shareIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(shareIntent)
        } catch (e: Exception) {
            _snackbarMessage.value = "Failed to share link"
        }
        dismissLinkContextMenu()
    }

    fun clearAutocomplete() {
        suggestionDebounceJob?.cancel()
        _autocompleteSuggestions.value = emptyList()
    }

    fun onSelectSuggestion(suggestion: SearchSuggestion) {
        clearAutocomplete()
        if (suggestion.url != null && !suggestion.isSearch) {
            navigateTo(suggestion.url)
        } else if (suggestion.isSearch) {
            val targetUrl = suggestion.url ?: settings.value.getSearchUrl(suggestion.text)
            navigateTo(targetUrl)
        } else {
            navigateTo(suggestion.text)
        }
    }

    // Active Tab StateFlow helper
    val activeTab: StateFlow<TabState?> = combine(_tabs, _activeTabId) { tabs, activeId ->
        tabs.find { it.id == activeId } ?: tabs.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, _tabs.value.firstOrNull())

    val currentActiveTab: TabState?
        get() = activeTab.value ?: _tabs.value.firstOrNull()

    // Proxy State
    val savedProxies: StateFlow<List<ProxyProfile>> = repository.allProxies.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )
    val activeProxyProfile = proxyManager.activeProfile
    val proxyStatus = proxyManager.status
    val proxyLatency = proxyManager.latencyMs
    val proxyPublicIp = proxyManager.publicIp
    val proxyError = proxyManager.errorMessage

    // Settings
    val settings: StateFlow<BrowserSettings> = repository.settingsFlow

    // Shield & Ad Blocking Stats
    val adsBlockedCount = com.safar.browser.data.adblock.AdBlockerEngine.totalBlockedCount
    fun resetBlockedCount() = com.safar.browser.data.adblock.AdBlockerEngine.resetCount()

    // History, Bookmarks, Downloads
    val historyList: StateFlow<List<HistoryItem>> = repository.allHistory.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )
    val recentHistory: StateFlow<List<HistoryItem>> = repository.recentHistory.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )
    val bookmarksList: StateFlow<List<Bookmark>> = repository.allBookmarks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )
    val downloadsList: StateFlow<List<DownloadItem>> = repository.allDownloads.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )
    val quickShortcuts: StateFlow<List<QuickShortcut>> = repository.allShortcuts
        .map { list ->
            val seen = mutableSetOf<String>()
            list.filter { item ->
                val norm = item.url.trim().lowercase().removeSuffix("/")
                seen.add(norm)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Dialog & Sheet States
    private val _showShortcutDialog = MutableStateFlow(false)
    val showShortcutDialog = _showShortcutDialog.asStateFlow()
    private val _editingShortcut = MutableStateFlow<QuickShortcut?>(null)
    val editingShortcut = _editingShortcut.asStateFlow()

    private val _showTabSwitcher = MutableStateFlow(false)
    val showTabSwitcher = _showTabSwitcher.asStateFlow()

    private val _editingProxy = MutableStateFlow<ProxyProfile?>(null)
    val editingProxy = _editingProxy.asStateFlow()
    private val _showAddEditProxySheet = MutableStateFlow(false)
    val showAddEditProxySheet = _showAddEditProxySheet.asStateFlow()

    private val _showImportProxyDialog = MutableStateFlow(false)
    val showImportProxyDialog = _showImportProxyDialog.asStateFlow()

    private val _showProxyDisconnectConfirm = MutableStateFlow(false)
    val showProxyDisconnectConfirm = _showProxyDisconnectConfirm.asStateFlow()

    private val _pendingProxySwitch = MutableStateFlow<ProxyProfile?>(null)
    val pendingProxySwitch = _pendingProxySwitch.asStateFlow()

    private val _showExternalRequest = MutableStateFlow<ExternalRequest?>(null)
    val showExternalRequest = _showExternalRequest.asStateFlow()

    private val _showClearDataDialog = MutableStateFlow(false)
    val showClearDataDialog = _showClearDataDialog.asStateFlow()

    private val _showHistorySheet = MutableStateFlow(false)
    val showHistorySheet = _showHistorySheet.asStateFlow()

    private val _showBookmarksSheet = MutableStateFlow(false)
    val showBookmarksSheet = _showBookmarksSheet.asStateFlow()

    private val _showDownloadsSheet = MutableStateFlow(false)
    val showDownloadsSheet = _showDownloadsSheet.asStateFlow()

    private val _showMenu = MutableStateFlow(false)
    val showMenu = _showMenu.asStateFlow()

    // Testing State
    private val _isTestingProxy = MutableStateFlow(false)
    val isTestingProxy = _isTestingProxy.asStateFlow()

    private val _proxyTestResult = MutableStateFlow<ProxyTestResult?>(null)
    val proxyTestResult = _proxyTestResult.asStateFlow()

    // Fullscreen Video State
    private val _isFullscreenVideo = MutableStateFlow(false)
    val isFullscreenVideo = _isFullscreenVideo.asStateFlow()

    fun setFullscreenVideo(isFullscreen: Boolean) {
        _isFullscreenVideo.value = isFullscreen
    }

    // Toast/Snackbar notification
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage = _snackbarMessage.asStateFlow()

    fun showSnackbar(message: String) {
        _snackbarMessage.value = message
    }

    // Download confirmation pending
    private val _pendingDownload = MutableStateFlow<PendingDownload?>(null)
    val pendingDownload = _pendingDownload.asStateFlow()

    fun requestDownloadConfirmation(pending: PendingDownload) {
        _pendingDownload.value = pending
    }

    fun cancelPendingDownload() {
        _pendingDownload.value = null
    }

    /** Called when user taps "Download" in the confirm dialog */
    fun confirmDownload(context: android.content.Context) {
        val pending = _pendingDownload.value ?: return
        _pendingDownload.value = null
        com.safar.browser.data.download.DownloadHelper.startDownload(
            context = context,
            url = pending.url,
            userAgent = pending.userAgent,
            contentDisposition = pending.contentDisposition,
            mimeType = pending.mimeType,
            contentLength = pending.contentLength
        ) { fileName, filePath, resolvedMime, size, downloadManagerId ->
            recordDownload(fileName, pending.url, filePath, size, resolvedMime, downloadManagerId)
        }
    }

    // External App Interception Confirmation
    private val _pendingExternalApp = MutableStateFlow<com.safar.browser.data.model.ExternalAppConfirmation?>(null)
    val pendingExternalApp = _pendingExternalApp.asStateFlow()

    fun requestExternalAppConfirmation(confirmation: com.safar.browser.data.model.ExternalAppConfirmation) {
        _pendingExternalApp.value = confirmation
    }

    fun cancelExternalApp() {
        _pendingExternalApp.value = null
    }

    fun confirmOpenExternalApp(context: android.content.Context) {
        val pending = _pendingExternalApp.value ?: return
        _pendingExternalApp.value = null

        try {
            val intent = if (pending.intentUri.isNotBlank()) {
                android.content.Intent.parseUri(pending.intentUri, android.content.Intent.URI_INTENT_SCHEME)
            } else {
                android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(pending.targetUrl))
            }
            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
            if (!pending.fallbackUrl.isNullOrBlank()) {
                navigateTo(pending.fallbackUrl)
            } else if (!pending.packageName.isNullOrBlank()) {
                try {
                    val marketIntent = android.content.Intent(
                        android.content.Intent.ACTION_VIEW,
                        Uri.parse("market://details?id=${pending.packageName}")
                    ).apply { addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK) }
                    context.startActivity(marketIntent)
                } catch (_: Exception) {
                    navigateTo("https://play.google.com/store/apps/details?id=${pending.packageName}")
                }
            } else {
                _snackbarMessage.value = "Unable to open ${pending.appName}"
            }
        }
    }

    init {
        viewModelScope.launch {
            repository.ensureDefaultShortcuts()
            repository.ensureDefaultProxies()
            if (settings.value.proxyAutoConnect) {
                repository.getDefaultProxy()?.let { defaultProxy ->
                    connectProxy(defaultProxy)
                }
            }
        }
    }

    fun setSection(sectionIndex: Int) {
        _currentSection.value = sectionIndex
    }

    fun setUrlInputText(text: String) {
        _urlInputText.value = text
    }

    fun setSearchFocused(focused: Boolean) {
        _isSearchFocused.value = focused
    }

    fun getDecryptedPassword(profile: ProxyProfile): String {
        return SecurityCryptoHelper.decrypt(profile.encryptedPassword)
    }

    // --- Tab Management ---
    fun createNewTab(url: String = "", isPrivate: Boolean = false) {
        val defaultDesktop = settings.value.defaultDesktopMode
        val newTab = TabState(
            url = url,
            isHome = url.isBlank(),
            isPrivate = isPrivate,
            title = if (url.isBlank()) (if (isPrivate) "Private Tab" else "New Tab") else url,
            isDesktopMode = defaultDesktop
        )
        _tabs.value = _tabs.value + newTab
        _activeTabId.value = newTab.id
        _urlInputText.value = url
        _showTabSwitcher.value = false
        _currentSection.value = 0
    }

    fun toggleDesktopModeForCurrentTab() {
        val currentTab = activeTab.value ?: return
        val newMode = !currentTab.isDesktopMode
        _tabs.value = _tabs.value.map { tab ->
            if (tab.id == currentTab.id) {
                tab.copy(isDesktopMode = newMode)
            } else tab
        }
        _snackbarMessage.value = if (newMode) "🖥️ Desktop site enabled" else "📱 Mobile site enabled"
    }

    fun selectTab(tabId: String) {
        _activeTabId.value = tabId
        _showTabSwitcher.value = false
        val tab = _tabs.value.find { it.id == tabId }
        tab?.let {
            _urlInputText.value = if (it.isHome) "" else it.url
        }
    }

    fun closeTab(tabId: String) {
        val currentTabs = _tabs.value
        val closingTab = currentTabs.find { it.id == tabId }
        val isPrivate = closingTab?.isPrivate == true

        if (currentTabs.size <= 1) {
            // Keep at least one tab, reset it to home
            val resetTab = TabState(isHome = true)
            _tabs.value = listOf(resetTab)
            _activeTabId.value = resetTab.id
            _urlInputText.value = ""
            _showTabSwitcher.value = false
            if (isPrivate) {
                // Wipe all private session data: cookies + DOM storage
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
                try { WebStorage.getInstance().deleteAllData() } catch (_: Exception) {}
                _snackbarMessage.value = "🔒 Private session ended & data cleared"
            }
            return
        }

        val remainingTabs = currentTabs.filter { it.id != tabId }
        _tabs.value = remainingTabs
        if (_activeTabId.value == tabId) {
            _activeTabId.value = remainingTabs.last().id
            _urlInputText.value = if (remainingTabs.last().isHome) "" else remainingTabs.last().url
        }
        if (isPrivate) {
            // Only purge cookies if there are no more private tabs remaining.
            // If other private tabs are still open, keep their session alive.
            val remainingPrivateTabs = remainingTabs.count { it.isPrivate }
            if (remainingPrivateTabs == 0) {
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
                try { WebStorage.getInstance().deleteAllData() } catch (_: Exception) {}
            }
            _snackbarMessage.value = "🔒 Private tab closed & data deleted"
        }
    }

    fun closeAllTabs() {
        val hadPrivate = _tabs.value.any { it.isPrivate }
        val newTab = TabState(isHome = true)
        _tabs.value = listOf(newTab)
        _activeTabId.value = newTab.id
        _urlInputText.value = ""
        _showTabSwitcher.value = false
        if (hadPrivate) {
            // All private tabs gone — wipe all private session data
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            try { WebStorage.getInstance().deleteAllData() } catch (_: Exception) {}
            _snackbarMessage.value = "🔒 All private tabs closed & data deleted"
        }
    }

    fun updateTabState(
        tabId: String,
        url: String? = null,
        title: String? = null,
        isLoading: Boolean? = null,
        progress: Int? = null,
        canGoBack: Boolean? = null,
        canGoForward: Boolean? = null,
        isSecure: Boolean? = null,
        error: String? = null
    ) {
        _tabs.value = _tabs.value.map { tab ->
            if (tab.id == tabId) {
                val updatedUrl = url ?: tab.url
                val isHome = updatedUrl.isBlank() || updatedUrl == "about:blank"
                val newTitle = title ?: tab.title
                val newLoading = isLoading ?: tab.isLoading
                val newProgress = progress ?: tab.progress
                val newCanGoBack = canGoBack ?: tab.canGoBack
                val newCanGoForward = canGoForward ?: tab.canGoForward
                val newSecure = isSecure ?: (updatedUrl.startsWith("https://"))
                val newError = error ?: tab.lastError

                if (tab.url != updatedUrl ||
                    tab.title != newTitle ||
                    tab.isLoading != newLoading ||
                    tab.progress != newProgress ||
                    tab.canGoBack != newCanGoBack ||
                    tab.canGoForward != newCanGoForward ||
                    tab.isHome != isHome ||
                    tab.isSecure != newSecure ||
                    tab.lastError != newError
                ) {
                    tab.copy(
                        url = updatedUrl,
                        title = newTitle,
                        isLoading = newLoading,
                        progress = newProgress,
                        canGoBack = newCanGoBack,
                        canGoForward = newCanGoForward,
                        isHome = isHome,
                        isSecure = newSecure,
                        lastError = newError
                    )
                } else tab
            } else tab
        }

        if (_activeTabId.value == tabId && url != null) {
            val formatted = if (url.isBlank() || url == "about:blank") "" else url
            if (_urlInputText.value != formatted && !_isSearchFocused.value) {
                _urlInputText.value = formatted
            }
        }
    }

    // --- Navigation ---
    fun navigateTo(queryOrUrl: String) {
        val resolvedUrl = settings.value.getSearchUrl(queryOrUrl)
        val active = currentActiveTab ?: return
        updateTabState(
            tabId = active.id,
            url = resolvedUrl,
            title = resolvedUrl,
            isLoading = true
        )
        _urlInputText.value = resolvedUrl
        _currentSection.value = 0
        _isSearchFocused.value = false
    }

    fun goHome() {
        val active = currentActiveTab ?: return
        updateTabState(
            tabId = active.id,
            url = "",
            title = if (active.isPrivate) "Private Tab" else "New Tab",
            isLoading = false
        )
        _urlInputText.value = ""
        _currentSection.value = 0
    }

    fun onPageFinished(tabId: String, url: String, title: String) {
        val tab = _tabs.value.find { it.id == tabId } ?: return
        updateTabState(
            tabId = tabId,
            url = url,
            title = title.ifBlank { url },
            isLoading = false
        )
        if (!tab.isPrivate && url.isNotBlank() && !url.startsWith("about:")) {
            viewModelScope.launch {
                repository.addHistory(url, title, tab.isPrivate)
            }
        }
    }

    // --- Proxy Actions ---
    fun toggleProxyMaster(enable: Boolean) {
        if (enable) {
            val target = activeProxyProfile.value 
                ?: savedProxies.value.find { it.isDefault }
                ?: savedProxies.value.firstOrNull()
            if (target != null) {
                connectProxy(target)
            } else {
                _snackbarMessage.value = "No proxy configured. Please add a proxy profile."
                openAddProxySheet()
            }
        } else {
            confirmDisconnectProxy()
        }
    }

    fun connectProxy(proxy: ProxyProfile) {
        viewModelScope.launch {
            val success = proxyManager.connect(proxy)
            if (success) {
                val detectedName = proxyManager.suggestedName.value
                val detectedLoc = proxyManager.suggestedLocation.value
                val finalName = if (proxy.name.startsWith("Imported") || proxy.name.endsWith("Proxy") || proxy.name == "Custom Proxy" || proxy.name == "Proxy Node") {
                    detectedName.ifBlank { proxy.name }
                } else proxy.name

                val finalLocation = if (proxy.locationLabel.isBlank() || proxy.locationLabel.contains("Node")) {
                    detectedLoc.ifBlank { proxy.locationLabel }
                } else proxy.locationLabel

                val updatedProfile = proxy.copy(
                    name = finalName,
                    locationLabel = finalLocation,
                    lastStatus = ProxyStatus.CONNECTED,
                    lastLatencyMs = proxyManager.latencyMs.value,
                    lastPublicIp = proxyManager.publicIp.value,
                    updatedAt = System.currentTimeMillis()
                )

                _snackbarMessage.value = "Connected to $finalName (Proxy Mode ON)"
                repository.updateProxy(updatedProfile)
                updateSettings(settings.value.copy(isProxyActive = true))
            } else {
                _snackbarMessage.value = "Failed to connect to ${proxy.name}"
            }
        }
    }

    fun confirmDisconnectProxy() {
        proxyManager.disconnect()
        _showProxyDisconnectConfirm.value = false
        updateSettings(settings.value.copy(isProxyActive = false))
        _snackbarMessage.value = "Normal Mode active (Direct + Encrypted DoH DNS)"
    }

    fun promptDisconnect() {
        _showProxyDisconnectConfirm.value = true
    }

    fun cancelDisconnect() {
        _showProxyDisconnectConfirm.value = false
    }

    fun requestSwitchProxy(newProxy: ProxyProfile) {
        if (proxyStatus.value == ProxyStatus.CONNECTED && activeProxyProfile.value?.id != newProxy.id) {
            _pendingProxySwitch.value = newProxy
        } else {
            connectProxy(newProxy)
        }
    }

    fun confirmProxySwitch() {
        val target = _pendingProxySwitch.value ?: return
        _pendingProxySwitch.value = null
        connectProxy(target)
    }

    fun cancelProxySwitch() {
        _pendingProxySwitch.value = null
    }

    fun testProxyConnection(profile: ProxyProfile) {
        viewModelScope.launch {
            _isTestingProxy.value = true
            _proxyTestResult.value = null
            val result = ProxyTester.testProxy(profile)
            _proxyTestResult.value = result
            _isTestingProxy.value = false
        }
    }

    fun clearTestResult() {
        _proxyTestResult.value = null
    }

    fun openAddProxySheet() {
        _editingProxy.value = null
        _proxyTestResult.value = null
        _showAddEditProxySheet.value = true
    }

    fun openEditProxySheet(proxy: ProxyProfile) {
        _editingProxy.value = proxy
        _proxyTestResult.value = null
        _showAddEditProxySheet.value = true
    }

    fun closeAddEditProxySheet() {
        _showAddEditProxySheet.value = false
        _editingProxy.value = null
        _proxyTestResult.value = null
    }

    fun saveProxy(
        name: String,
        type: ProxyType,
        host: String,
        port: Int,
        username: String,
        passwordPlain: String,
        location: String,
        notes: String
    ) {
        viewModelScope.launch {
            val encryptedPassword = if (passwordPlain.isNotBlank()) {
                SecurityCryptoHelper.encrypt(passwordPlain)
            } else {
                _editingProxy.value?.encryptedPassword ?: ""
            }

            val existing = _editingProxy.value
            if (existing != null) {
                val updated = existing.copy(
                    name = name,
                    type = type,
                    host = host,
                    port = port,
                    username = username,
                    encryptedPassword = encryptedPassword,
                    locationLabel = location,
                    notes = notes,
                    updatedAt = System.currentTimeMillis()
                )
                repository.updateProxy(updated)
                _snackbarMessage.value = "Updated proxy: $name"
            } else {
                val newProfile = ProxyProfile(
                    name = name,
                    type = type,
                    host = host,
                    port = port,
                    username = username,
                    encryptedPassword = encryptedPassword,
                    locationLabel = location,
                    notes = notes
                )
                repository.insertProxy(newProfile)
                _snackbarMessage.value = "Saved proxy: $name"
            }
            closeAddEditProxySheet()
        }
    }

    fun deleteProxy(proxy: ProxyProfile) {
        viewModelScope.launch {
            if (activeProxyProfile.value?.id == proxy.id) {
                proxyManager.disconnect()
            }
            repository.deleteProxy(proxy)
            _snackbarMessage.value = "Deleted proxy: ${proxy.name}"
            closeAddEditProxySheet()
        }
    }

    // --- Import Proxy ---
    fun openImportDialog() {
        _showImportProxyDialog.value = true
    }

    fun closeImportDialog() {
        _showImportProxyDialog.value = false
    }

    fun importProxyFromText(rawText: String) {
        viewModelScope.launch {
            try {
                val parsed = parseProxyString(rawText.trim())
                if (parsed != null) {
                    val id = repository.insertProxy(parsed)
                    _snackbarMessage.value = "Imported: ${parsed.name}"
                    _showImportProxyDialog.value = false

                    // Automatically test and resolve exact Country, Flag and Public IP in background
                    viewModelScope.launch(Dispatchers.IO) {
                        try {
                            val result = ProxyTester.testProxy(parsed)
                            if (result.isReachable && result.suggestedName.isNotBlank()) {
                                val updated = parsed.copy(
                                    id = id,
                                    name = result.suggestedName,
                                    locationLabel = result.suggestedLocation,
                                    lastPublicIp = result.publicIp,
                                    lastLatencyMs = result.latencyMs
                                )
                                repository.updateProxy(updated)
                            }
                        } catch (_: Exception) {}
                    }
                } else {
                    _snackbarMessage.value = "Invalid proxy format. Try socks5://host:port or host:port"
                }
            } catch (e: Exception) {
                _snackbarMessage.value = "Failed to import proxy: ${e.message}"
            }
        }
    }

    private fun parseProxyString(text: String): ProxyProfile? {
        // Supports URI schemas: socks5://user:pass@host:port or http://host:port or host:port:user:pass
        if (text.startsWith("safar://") || text.startsWith("proxyweb3://") || text.startsWith("socks5://") || text.startsWith("http://") || text.startsWith("https://")) {
            val uri = Uri.parse(text)
            val scheme = uri.scheme?.lowercase() ?: "socks5"
            val type = when {
                scheme.contains("socks") -> ProxyType.SOCKS5
                scheme.contains("https") -> ProxyType.HTTPS
                else -> ProxyType.HTTP
            }
            val host = uri.host ?: return null
            val port = if (uri.port > 0) uri.port else (if (type == ProxyType.SOCKS5) 1080 else 8080)
            val userInfo = uri.userInfo
            val username = userInfo?.substringBefore(":") ?: ""
            val password = if (userInfo != null && userInfo.contains(":")) userInfo.substringAfter(":") else ""

            val provider = ProxyTester.detectProviderName(host)
            val initialName = if (provider != "Proxy Node") "$provider Proxy" else "Proxy $host"

            return ProxyProfile(
                name = initialName,
                type = type,
                host = host,
                port = port,
                username = username,
                encryptedPassword = SecurityCryptoHelper.encrypt(password),
                locationLabel = "$provider Node"
            )
        }

        // Format: host:port or host:port:user:pass
        val parts = text.split(":")
        if (parts.size >= 2) {
            val host = parts[0].trim()
            val port = parts[1].trim().toIntOrNull() ?: 1080
            val username = if (parts.size >= 3) parts[2].trim() else ""
            val password = if (parts.size >= 4) parts[3].trim() else ""

            val provider = ProxyTester.detectProviderName(host)
            val initialName = if (provider != "Proxy Node") "$provider Proxy" else "Proxy $host"

            return ProxyProfile(
                name = initialName,
                type = ProxyType.SOCKS5,
                host = host,
                port = port,
                username = username,
                encryptedPassword = SecurityCryptoHelper.encrypt(password),
                locationLabel = "$provider Node"
            )
        }
        return null
    }

    // --- Web3 / Wallet Interception ---
    fun onExternalUrlIntercepted(uri: Uri, currentWebUrl: String) {
        val request = WalletIntegrationHandler.parseExternalRequest(uri, currentWebUrl)
        if (settings.value.askBeforeExternalWallet || settings.value.askBeforeExternalApp) {
            _showExternalRequest.value = request
        } else {
            // Auto open if disabled
            WalletIntegrationHandler.launchExternalApp(getApplication(), request)
        }
    }

    fun confirmExternalRequest(context: Context) {
        val req = _showExternalRequest.value ?: return
        _showExternalRequest.value = null
        val success = WalletIntegrationHandler.launchExternalApp(context, req)
        if (!success) {
            _snackbarMessage.value = "Could not open ${req.appName}. Please ensure the app is installed."
        }
    }

    fun cancelExternalRequest() {
        _showExternalRequest.value = null
    }

    // --- Bookmarks & History ---
    fun toggleBookmarkCurrentPage() {
        val tab = currentActiveTab ?: return
        if (tab.url.isBlank()) return
        viewModelScope.launch {
            if (repository.isBookmarked(tab.url)) {
                repository.deleteBookmarkByUrl(tab.url)
                _snackbarMessage.value = "Removed from bookmarks"
            } else {
                repository.addBookmark(tab.url, tab.title)
                _snackbarMessage.value = "Added to bookmarks"
            }
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch {
            repository.deleteBookmark(id)
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            repository.deleteHistory(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            _snackbarMessage.value = "History cleared"
        }
    }

    // --- Downloads ---
    fun recordDownload(fileName: String, url: String, filePath: String, fileSize: Long, mimeType: String, downloadManagerId: Long = -1L) {
        viewModelScope.launch {
            repository.addDownload(
                DownloadItem(
                    fileName = fileName,
                    url = url,
                    filePath = filePath,
                    fileSize = fileSize,
                    mimeType = mimeType,
                    downloadedAt = System.currentTimeMillis(),
                    isComplete = false,
                    downloadManagerId = downloadManagerId
                )
            )
        }
    }

    fun deleteDownload(id: Long) {
        viewModelScope.launch {
            repository.deleteDownload(id)
        }
    }

    // --- Clear Browsing Data ---
    fun clearBrowsingData(
        clearHistory: Boolean,
        clearCookies: Boolean,
        clearCache: Boolean,
        clearStorage: Boolean,
        clearDownloads: Boolean,
        webView: WebView?
    ) {
        viewModelScope.launch {
            if (clearHistory) {
                repository.clearHistory()
            }
            if (clearDownloads) {
                repository.clearDownloads()
            }
            if (clearCookies) {
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
            }
            if (clearStorage) {
                WebStorage.getInstance().deleteAllData()
            }
            if (clearCache) {
                webView?.clearCache(true)
            }
            _showClearDataDialog.value = false
            _snackbarMessage.value = "Browsing data cleared successfully"
        }
    }

    // --- Shortcut Management ---
    fun openAddShortcutDialog() {
        _editingShortcut.value = null
        _showShortcutDialog.value = true
    }

    fun openEditShortcutDialog(shortcut: QuickShortcut) {
        _editingShortcut.value = shortcut
        _showShortcutDialog.value = true
    }

    fun closeShortcutDialog() {
        _showShortcutDialog.value = false
        _editingShortcut.value = null
    }

    fun saveShortcut(title: String, url: String, category: String, colorHex: Long, id: Long = 0) {
        viewModelScope.launch {
            if (id > 0) {
                repository.updateShortcut(
                    QuickShortcut(
                        id = id,
                        title = title,
                        url = url,
                        category = category,
                        colorHex = colorHex
                    )
                )
                _snackbarMessage.value = "Updated shortcut $title"
            } else {
                repository.insertShortcut(
                    QuickShortcut(
                        title = title,
                        url = url,
                        category = category,
                        colorHex = colorHex
                    )
                )
                _snackbarMessage.value = "Added shortcut $title"
            }
            closeShortcutDialog()
        }
    }

    fun deleteShortcut(id: Long) {
        viewModelScope.launch {
            repository.deleteShortcut(id)
            _snackbarMessage.value = "Shortcut removed"
            closeShortcutDialog()
        }
    }

    // --- UI Dialog Toggles ---
    fun setShowTabSwitcher(show: Boolean) { _showTabSwitcher.value = show }
    fun setShowHistorySheet(show: Boolean) { _showHistorySheet.value = show }
    fun setShowBookmarksSheet(show: Boolean) { _showBookmarksSheet.value = show }
    fun setShowDownloadsSheet(show: Boolean) { _showDownloadsSheet.value = show }
    fun setShowClearDataDialog(show: Boolean) { _showClearDataDialog.value = show }
    fun setShowMenu(show: Boolean) { _showMenu.value = show }
    fun clearSnackbar() { _snackbarMessage.value = null }

    fun updateSettings(newSettings: BrowserSettings) {
        repository.updateSettings(newSettings)
    }
}
