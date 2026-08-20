package com.safar.browser

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.safar.browser.data.model.ProxyStatus
import com.safar.browser.ui.MainBrowserViewModel
import com.safar.browser.ui.components.AddEditProxySheet
import com.safar.browser.ui.components.BookmarksSheet
import com.safar.browser.ui.components.BrowserBottomBar
import com.safar.browser.ui.components.BrowserHomeScreen
import com.safar.browser.ui.components.BrowserTopBar
import com.safar.browser.ui.components.ClearBrowsingDataDialog
import com.safar.browser.ui.components.DownloadConfirmDialog
import com.safar.browser.ui.components.DownloadsSheet
import com.safar.browser.ui.components.ExternalAppConfirmDialog
import com.safar.browser.ui.components.ExternalRequestDialog
import com.safar.browser.ui.components.HistorySheet
import com.safar.browser.ui.components.LinkContextMenuSheet
import com.safar.browser.ui.components.ProxyDashboardScreen
import com.safar.browser.ui.components.ProxyDisconnectConfirmDialog
import com.safar.browser.ui.components.ProxyImportDialog
import com.safar.browser.ui.components.ProxySwitchConfirmDialog
import com.safar.browser.ui.components.SettingsScreen
import com.safar.browser.ui.components.TabSwitcherSheet
import com.safar.browser.ui.components.WebViewContainer
import com.safar.browser.ui.theme.MyApplicationTheme
import com.safar.browser.ui.theme.StatusConnected

class MainActivity : ComponentActivity() {
    private var browserViewModel: MainBrowserViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val vm: MainBrowserViewModel = viewModel()
            browserViewModel = vm

            val settings by vm.settings.collectAsStateWithLifecycle()
            val isDark = when (settings.themeMode) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }

            MyApplicationTheme(
                darkTheme = isDark,
                themeAccent = settings.themeAccent
            ) {
                LaunchedEffect(intent) {
                    handleIntent(intent, vm)
                }

                MainScreen(viewModel = vm)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        browserViewModel?.let { handleIntent(intent, it) }
    }

    private fun handleIntent(intent: Intent?, vm: MainBrowserViewModel) {
        val data: Uri? = intent?.data
        if (data != null) {
            val urlString = data.toString()
            if (urlString.startsWith("safar://import") || urlString.startsWith("safarweb3://import") || urlString.startsWith("proxyweb3://import")) {
                val proxyUri = data.getQueryParameter("uri") ?: urlString.substringAfter("import?uri=")
                if (proxyUri.isNotBlank()) {
                    vm.importProxyFromText(proxyUri)
                }
            } else if (urlString.startsWith("http://") || urlString.startsWith("https://")) {
                vm.setSection(0) // Instantly show browser view
                val activeTab = vm.currentActiveTab
                if (activeTab != null && (activeTab.isHome || activeTab.url.isBlank())) {
                    vm.navigateTo(urlString)
                } else {
                    vm.createNewTab(url = urlString)
                }
            } else {
                vm.onExternalUrlIntercepted(data, vm.currentActiveTab?.url ?: "")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: MainBrowserViewModel) {
    val currentSection by viewModel.currentSection.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    val activeProxy by viewModel.activeProxyProfile.collectAsStateWithLifecycle()
    val proxyStatus by viewModel.proxyStatus.collectAsStateWithLifecycle()

    // Sheet / Dialog states
    val showTabSwitcher by viewModel.showTabSwitcher.collectAsStateWithLifecycle()
    val showAddEditProxySheet by viewModel.showAddEditProxySheet.collectAsStateWithLifecycle()
    val editingProxy by viewModel.editingProxy.collectAsStateWithLifecycle()
    val showImportProxyDialog by viewModel.showImportProxyDialog.collectAsStateWithLifecycle()
    val showProxyDisconnectConfirm by viewModel.showProxyDisconnectConfirm.collectAsStateWithLifecycle()
    val pendingProxySwitch by viewModel.pendingProxySwitch.collectAsStateWithLifecycle()
    val showExternalRequest by viewModel.showExternalRequest.collectAsStateWithLifecycle()
    val showClearDataDialog by viewModel.showClearDataDialog.collectAsStateWithLifecycle()
    val showHistorySheet by viewModel.showHistorySheet.collectAsStateWithLifecycle()
    val showBookmarksSheet by viewModel.showBookmarksSheet.collectAsStateWithLifecycle()
    val showDownloadsSheet by viewModel.showDownloadsSheet.collectAsStateWithLifecycle()
    val pendingDownload by viewModel.pendingDownload.collectAsStateWithLifecycle()
    val pendingExternalApp by viewModel.pendingExternalApp.collectAsStateWithLifecycle()
    val linkContextMenuTarget by viewModel.linkContextMenuTarget.collectAsStateWithLifecycle()
    val isFullscreenVideo by viewModel.isFullscreenVideo.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var activeWebView by remember { mutableStateOf<WebView?>(null) }

    // Immersive System Bars and Screen-On controller for Universal Fullscreen Video
    val activity = context as? android.app.Activity
    LaunchedEffect(isFullscreenVideo) {
        activity?.let { act ->
            val window = act.window
            val insetsController = androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
            if (isFullscreenVideo) {
                insetsController.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                insetsController.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
                window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                act.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR
            } else {
                insetsController.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
                window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                act.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    LaunchedEffect(snackbarMsg) {
        snackbarMsg?.let {
            snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Short)
            viewModel.clearSnackbar()
        }
    }

    // Android Back Button Handler
    BackHandler {
        when {
            isFullscreenVideo -> {
                activeWebView?.webChromeClient?.onHideCustomView()
                viewModel.setFullscreenVideo(false)
            }
            currentSection != 0 -> viewModel.setSection(0)
            pendingExternalApp != null -> viewModel.cancelExternalApp()
            linkContextMenuTarget != null -> viewModel.dismissLinkContextMenu()
            showTabSwitcher -> viewModel.setShowTabSwitcher(false)
            showHistorySheet -> viewModel.setShowHistorySheet(false)
            showBookmarksSheet -> viewModel.setShowBookmarksSheet(false)
            showDownloadsSheet -> viewModel.setShowDownloadsSheet(false)
            pendingDownload != null -> viewModel.cancelPendingDownload()
            activeTab?.canGoBack == true && activeWebView?.canGoBack() == true -> activeWebView?.goBack()
            activeTab?.isHome == false -> viewModel.goHome()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { if (!isFullscreenVideo) SnackbarHost(snackbarHostState) },
        topBar = {
            if (!isFullscreenVideo) {
                if (currentSection == 0) {
                    BrowserTopBar(
                        viewModel = viewModel,
                        onReload = { activeWebView?.reload() }
                    )
                } else {
                    TopAppBar(
                        title = {
                            Text(
                                text = if (currentSection == 1) "Proxy Management" else "Settings",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = { viewModel.setSection(0) },
                                modifier = Modifier.testTag("section_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back to Browser"
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                }
            }
        },
        bottomBar = {
            if (!isFullscreenVideo) {
                if (currentSection == 0) {
                    BrowserBottomBar(
                        viewModel = viewModel,
                        onBackClicked = { activeWebView?.goBack() },
                        onForwardClicked = { activeWebView?.goForward() }
                    )
                } else {
                // Secondary navigation bar when viewing Proxy or Settings
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp
                ) {
                    NavigationBarItem(
                        selected = currentSection == 0,
                        onClick = { viewModel.setSection(0) },
                        icon = { Icon(Icons.Default.Public, contentDescription = "Browser") },
                        label = { Text("Browser") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary
                        )
                    )
                    NavigationBarItem(
                        selected = currentSection == 1,
                        onClick = { viewModel.setSection(1) },
                        icon = {
                            Box {
                                Icon(Icons.Default.VpnKey, contentDescription = "Proxy")
                                if (proxyStatus == ProxyStatus.CONNECTED) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(StatusConnected)
                                            .align(Alignment.TopEnd)
                                    )
                                }
                            }
                        },
                        label = { Text("Proxy") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary
                        )
                    )
                    NavigationBarItem(
                        selected = currentSection == 2,
                        onClick = { viewModel.setSection(2) },
                        icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                        label = { Text("Settings") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        }
    }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // 1. Permanent Browser Section (Always preserved in composition so WebViews never reload)
            val currentTab = activeTab
            val isHome = currentTab == null || currentTab.isHome
            val isBrowserActive = currentSection == 0

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (isBrowserActive) 1f else 0f)
                    .zIndex(if (isBrowserActive) 1f else 0f)
            ) {
                // Retain WebViews for all open non-home tabs to keep DOM, JS, scroll, and media loaded
                tabs.filter { !it.isHome }.forEach { tab ->
                    val isSelected = isBrowserActive && tab.id == currentTab?.id && !isHome
                    key(tab.id) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(if (isSelected) 1f else 0f)
                                .zIndex(if (isSelected) 1f else 0f)
                        ) {
                            WebViewContainer(
                                tab = tab,
                                isSelected = isSelected,
                                viewModel = viewModel,
                                onWebViewCreated = { if (isSelected) activeWebView = it }
                            )
                        }
                    }
                }

                if (isHome) {
                    BrowserHomeScreen(
                        viewModel = viewModel,
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(2f)
                    )
                }
            }

            // 2. Proxy Dashboard Overlay (Section 1)
            if (currentSection == 1) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .zIndex(10f)
                ) {
                    ProxyDashboardScreen(viewModel = viewModel)
                }
            }

            // 3. Settings Screen Overlay (Section 2)
            if (currentSection == 2) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .zIndex(10f)
                ) {
                    SettingsScreen(viewModel = viewModel)
                }
            }
        }
    }

    // --- Overlay Bottom Sheets & Dialogs ---

    if (showTabSwitcher) {
        TabSwitcherSheet(
            viewModel = viewModel,
            onDismiss = { viewModel.setShowTabSwitcher(false) }
        )
    }

    if (showAddEditProxySheet) {
        AddEditProxySheet(
            viewModel = viewModel,
            editingProxy = editingProxy,
            onDismiss = { viewModel.closeAddEditProxySheet() }
        )
    }

    if (showImportProxyDialog) {
        ProxyImportDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.closeImportDialog() }
        )
    }

    if (showProxyDisconnectConfirm) {
        ProxyDisconnectConfirmDialog(
            onConfirm = { viewModel.confirmDisconnectProxy() },
            onDismiss = { viewModel.cancelDisconnect() }
        )
    }

    if (pendingProxySwitch != null) {
        ProxySwitchConfirmDialog(
            currentProxyName = activeProxy?.name ?: "Direct",
            newProxy = pendingProxySwitch!!,
            onConfirm = { viewModel.confirmProxySwitch() },
            onDismiss = { viewModel.cancelProxySwitch() }
        )
    }

    if (showExternalRequest != null) {
        ExternalRequestDialog(
            request = showExternalRequest!!,
            onConfirm = { viewModel.confirmExternalRequest(context) },
            onDismiss = { viewModel.cancelExternalRequest() }
        )
    }

    if (showClearDataDialog) {
        ClearBrowsingDataDialog(
            viewModel = viewModel,
            activeWebView = activeWebView,
            onDismiss = { viewModel.setShowClearDataDialog(false) }
        )
    }

    if (showHistorySheet) {
        HistorySheet(
            viewModel = viewModel,
            onDismiss = { viewModel.setShowHistorySheet(false) }
        )
    }

    if (showBookmarksSheet) {
        BookmarksSheet(
            viewModel = viewModel,
            onDismiss = { viewModel.setShowBookmarksSheet(false) }
        )
    }

    if (showDownloadsSheet) {
        DownloadsSheet(
            viewModel = viewModel,
            onDismiss = { viewModel.setShowDownloadsSheet(false) }
        )
    }

    pendingDownload?.let { pending ->
        DownloadConfirmDialog(
            pending = pending,
            viewModel = viewModel,
            onDismiss = { viewModel.cancelPendingDownload() }
        )
    }

    pendingExternalApp?.let { confirmation ->
        ExternalAppConfirmDialog(
            confirmation = confirmation,
            onConfirm = { viewModel.confirmOpenExternalApp(context) },
            onCancel = { viewModel.cancelExternalApp() }
        )
    }

    linkContextMenuTarget?.let { linkData ->
        LinkContextMenuSheet(
            data = linkData,
            viewModel = viewModel,
            onDismiss = { viewModel.dismissLinkContextMenu() }
        )
    }
}
