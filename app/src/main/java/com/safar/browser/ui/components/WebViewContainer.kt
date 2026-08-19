package com.safar.browser.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Message
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.HttpAuthHandler
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.safar.browser.data.adblock.AdBlockerEngine
import com.safar.browser.data.model.TabState
import com.safar.browser.data.wallet.WalletIntegrationHandler
import com.safar.browser.ui.MainBrowserViewModel
import kotlin.math.min
import kotlin.math.roundToInt

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebViewContainer(
    tab: TabState,
    isSelected: Boolean = true,
    viewModel: MainBrowserViewModel,
    modifier: Modifier = Modifier,
    onWebViewCreated: (WebView) -> Unit = {}
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var lastDispatchedUrl by remember(tab.id) { mutableStateOf<String?>(null) }

    // Edge Swipe Gesture States
    var leftEdgeDragDistance by remember { mutableFloatStateOf(0f) }
    var isLeftEdgeDragging by remember { mutableStateOf(false) }

    var rightEdgeDragDistance by remember { mutableFloatStateOf(0f) }
    var isRightEdgeDragging by remember { mutableStateOf(false) }

    val swipeThresholdPx = 180f // Drag distance required to trigger navigation

    // WebRTC / Geolocation / File Chooser / Fullscreen States
    var pendingFilePathCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var pendingWebPermissionRequest by remember { mutableStateOf<PermissionRequest?>(null) }
    var pendingGeoCallback by remember { mutableStateOf<Pair<String, GeolocationPermissions.Callback>?>(null) }
    var customViewContainer by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    // File Chooser Launcher (<input type="file">)
    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val callback = pendingFilePathCallback
        pendingFilePathCallback = null
        if (callback != null) {
            val intent = result.data
            val uris: Array<Uri>? = when {
                result.resultCode != Activity.RESULT_OK -> null
                intent?.data != null -> arrayOf(intent.data!!)
                intent?.clipData != null -> {
                    val clip = intent.clipData!!
                    val list = mutableListOf<Uri>()
                    for (i in 0 until clip.itemCount) {
                        list.add(clip.getItemAt(i).uri)
                    }
                    list.toTypedArray()
                }
                else -> null
            }
            callback.onReceiveValue(uris)
        }
    }

    // WebRTC Video/Audio Call Permission Launcher (Camera & Microphone)
    val webRtcPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val request = pendingWebPermissionRequest
        pendingWebPermissionRequest = null
        if (request != null) {
            val grantedResources = mutableListOf<String>()
            val hasCamera = permissions[Manifest.permission.CAMERA] == true ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
            val hasAudio = permissions[Manifest.permission.RECORD_AUDIO] == true ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

            request.resources.forEach { res ->
                if (res == PermissionRequest.RESOURCE_VIDEO_CAPTURE && hasCamera) {
                    grantedResources.add(res)
                } else if (res == PermissionRequest.RESOURCE_AUDIO_CAPTURE && hasAudio) {
                    grantedResources.add(res)
                } else if (res == PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID) {
                    grantedResources.add(res)
                }
            }

            if (grantedResources.isNotEmpty()) {
                request.grant(grantedResources.toTypedArray())
            } else {
                request.deny()
            }
        }
    }

    // Geolocation API Permission Launcher
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val pair = pendingGeoCallback
        pendingGeoCallback = null
        if (pair != null) {
            val (origin, callback) = pair
            val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            callback.invoke(origin, granted, false)
        }
    }

    val webView = remember(tab.id) {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )

            isNestedScrollingEnabled = true

            this.settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = !tab.isPrivate
                useWideViewPort = true
                loadWithOverviewMode = true
                setSupportZoom(true)
                builtInZoomControls = true
                displayZoomControls = false
                allowFileAccess = true
                allowContentAccess = true
                setGeolocationEnabled(true)
                saveFormData = !tab.isPrivate
                javaScriptCanOpenWindowsAutomatically = !settings.blockPopups
                setSupportMultipleWindows(true)
                mediaPlaybackRequiresUserGesture = false
                userAgentString = "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Mobile Safari/537.36 SafarBrowser/1.0"
                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                cacheMode = if (tab.isPrivate) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
            }

            CookieManager.getInstance().setAcceptCookie(true)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            }
        }
    }

    // Pull-to-refresh swipe layout wrapping WebView
    val swipeRefreshLayout = remember(tab.id) {
        object : SwipeRefreshLayout(context) {
            override fun canChildScrollUp(): Boolean {
                return webView.scrollY > 0
            }
        }.apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setColorSchemeColors(
                android.graphics.Color.parseColor("#3B82F6"),
                android.graphics.Color.parseColor("#8B5CF6"),
                android.graphics.Color.parseColor("#10B981")
            )
            setProgressBackgroundColorSchemeColor(android.graphics.Color.parseColor("#1E293B"))
            addView(webView)
            setOnRefreshListener {
                webView.reload()
            }
        }
    }

    // Configure Clients on webView
    LaunchedEffect(tab.id) {
        webView.apply {
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?
                ): WebResourceResponse? {
                    val requestUri = request?.url ?: return super.shouldInterceptRequest(view, request)
                    val currentSettings = viewModel.settings.value

                    if (currentSettings.blockAds && AdBlockerEngine.isAd(requestUri)) {
                        AdBlockerEngine.incrementBlockedCount()
                        return AdBlockerEngine.createEmptyResponse()
                    }

                    if (currentSettings.blockTrackers && AdBlockerEngine.isTracker(requestUri)) {
                        AdBlockerEngine.incrementBlockedCount()
                        return AdBlockerEngine.createEmptyResponse()
                    }

                    return super.shouldInterceptRequest(view, request)
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val url = request?.url?.toString() ?: return false
                    val uri = request.url
                    val scheme = uri.scheme?.lowercase() ?: ""
                    val currentSettings = viewModel.settings.value

                    // 1. Ignore internal browser and safe protocol schemes
                    if (scheme in listOf("about", "javascript", "data", "blob", "file")) {
                        return false
                    }

                    // 2. Prevent popups in new tabs unless user initiated
                    if (currentSettings.blockPopups && request?.hasGesture() == false && url.startsWith("http")) {
                        if (AdBlockerEngine.isAd(uri)) {
                            AdBlockerEngine.incrementBlockedCount()
                            return true
                        }
                    }

                    // 3. Check for Web3 / Wallet deep-links
                    if (WalletIntegrationHandler.isWalletOrExternalUrl(url) ||
                        scheme in listOf("wc", "ethereum", "metamask", "trust", "rainbow", "cbwallet")
                    ) {
                        viewModel.onExternalUrlIntercepted(uri, view?.url ?: "")
                        return true
                    }

                    // 4. Handle intent:// and intent: URLs
                    if (url.startsWith("intent://", ignoreCase = true) || url.startsWith("intent:", ignoreCase = true)) {
                        try {
                            val intent = Intent.parseUri(url, Intent.URI_INTENT_SCHEME)
                            val confirmation = resolveExternalAppDetails(context, url, uri, intent)
                            if (currentSettings.askBeforeExternalApp) {
                                viewModel.requestExternalAppConfirmation(confirmation)
                            } else {
                                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(intent)
                            }
                        } catch (_: Exception) {
                            val fallbackUrl = try {
                                Intent.parseUri(url, Intent.URI_INTENT_SCHEME)
                                    .getStringExtra("browser_fallback_url")
                            } catch (_: Exception) { null }

                            if (!fallbackUrl.isNullOrBlank()) {
                                viewModel.navigateTo(fallbackUrl)
                            } else {
                                viewModel.requestExternalAppConfirmation(
                                    com.safar.browser.data.model.ExternalAppConfirmation(
                                        targetUrl = url,
                                        appName = "External Application",
                                        scheme = "intent"
                                    )
                                )
                            }
                        }
                        return true
                    }

                    // 5. Handle custom non-http(s) app schemes (e.g. market://, tg://, whatsapp://, vnd.youtube://, tel:, mailto:, sms:, twitter:, etc.)
                    if (scheme.isNotBlank() && scheme != "http" && scheme != "https") {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, uri)
                            val confirmation = resolveExternalAppDetails(context, url, uri, intent)
                            if (currentSettings.askBeforeExternalApp) {
                                viewModel.requestExternalAppConfirmation(confirmation)
                            } else {
                                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(intent)
                            }
                        } catch (_: Exception) {
                            viewModel.requestExternalAppConfirmation(
                                com.safar.browser.data.model.ExternalAppConfirmation(
                                    targetUrl = url,
                                    appName = scheme.replaceFirstChar { it.uppercase() },
                                    scheme = scheme
                                )
                            )
                        }
                        return true
                    }

                    // 6. Handle direct Play Store links (e.g. https://play.google.com/store/apps/details?id=...)
                    if ((uri.host == "play.google.com" || uri.host == "market.android.com") && uri.path?.startsWith("/store/apps") == true) {
                        val confirmation = resolveExternalAppDetails(context, url, uri, null)
                        if (currentSettings.askBeforeExternalApp) {
                            viewModel.requestExternalAppConfirmation(confirmation)
                            return true
                        }
                    }

                    // 7. Standard http / https web browsing links continue loading natively
                    return false
                }

                override fun onReceivedHttpAuthRequest(
                    view: WebView?,
                    handler: HttpAuthHandler?,
                    host: String?,
                    realm: String?
                ) {
                    val activeProfile = viewModel.activeProxyProfile.value
                    if (activeProfile != null && activeProfile.username.isNotBlank()) {
                        val password = viewModel.getDecryptedPassword(activeProfile)
                        handler?.proceed(activeProfile.username, password)
                    } else {
                        super.onReceivedHttpAuthRequest(view, handler, host, realm)
                    }
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    url?.let {
                        lastDispatchedUrl = it
                        viewModel.updateTabState(
                            tabId = tab.id,
                            url = it,
                            isLoading = true,
                            canGoBack = view?.canGoBack() ?: false,
                            canGoForward = view?.canGoForward() ?: false,
                            isSecure = it.startsWith("https://")
                        )
                    }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    swipeRefreshLayout.isRefreshing = false
                    val currentUrl = url ?: view?.url ?: ""
                    val title = view?.title ?: ""
                    if (currentUrl.isNotBlank()) {
                        lastDispatchedUrl = currentUrl
                    }

                    // Inject cosmetic ad blocker styles and anti-popup JS
                    val currentSettings = viewModel.settings.value
                    if (currentSettings.blockAds && currentSettings.cosmeticAdFilter) {
                        view?.evaluateJavascript(AdBlockerEngine.COSMETIC_ADBLOCK_JS, null)
                    }

                    // For Desktop Mode, ensure the page scales down and zooms out to fit the full 1280px desktop layout
                    val isDesktopModeTab = tab.isDesktopMode || currentSettings.defaultDesktopMode
                    if (isDesktopModeTab) {
                        val desktopViewportJs = """
                            (function() {
                                var meta = document.querySelector('meta[name="viewport"]');
                                if (meta) {
                                    meta.setAttribute('content', 'width=1280, initial-scale=0.1, maximum-scale=5.0, user-scalable=yes');
                                } else {
                                    meta = document.createElement('meta');
                                    meta.name = 'viewport';
                                    meta.content = 'width=1280, initial-scale=0.1, maximum-scale=5.0, user-scalable=yes';
                                    document.getElementsByTagName('head')[0].appendChild(meta);
                                }
                            })();
                        """.trimIndent()
                        view?.evaluateJavascript(desktopViewportJs, null)
                    }

                    viewModel.onPageFinished(tab.id, currentUrl, title)
                    viewModel.updateTabState(
                        tabId = tab.id,
                        canGoBack = view?.canGoBack() ?: false,
                        canGoForward = view?.canGoForward() ?: false,
                        isLoading = false
                    )
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    super.onReceivedError(view, request, error)
                    swipeRefreshLayout.isRefreshing = false
                    if (request?.isForMainFrame == true) {
                        viewModel.updateTabState(
                            tabId = tab.id,
                            isLoading = false,
                            error = error?.description?.toString() ?: "Connection error"
                        )
                    }
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onCreateWindow(
                    view: WebView?,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: Message?
                ): Boolean {
                    val currentSettings = viewModel.settings.value
                    if (currentSettings.blockPopups && !isUserGesture) {
                        AdBlockerEngine.incrementBlockedCount()
                        return false
                    }
                    return super.onCreateWindow(view, isDialog, isUserGesture, resultMsg)
                }

                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    super.onProgressChanged(view, newProgress)
                    if (newProgress >= 100) {
                        swipeRefreshLayout.isRefreshing = false
                    }
                    viewModel.updateTabState(
                        tabId = tab.id,
                        progress = newProgress,
                        isLoading = newProgress < 100
                    )
                }

                override fun onReceivedTitle(view: WebView?, title: String?) {
                    super.onReceivedTitle(view, title)
                    title?.let {
                        viewModel.updateTabState(tabId = tab.id, title = it)
                    }
                }

                // WebRTC Video and Audio Call Permission (Meet, Zoom, WhatsApp Web, Discord, Jitsi)
                override fun onPermissionRequest(request: PermissionRequest?) {
                    if (request == null) return
                    val neededAndroidPermissions = mutableListOf<String>()
                    request.resources.forEach { res ->
                        if (res == PermissionRequest.RESOURCE_VIDEO_CAPTURE) {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                                neededAndroidPermissions.add(Manifest.permission.CAMERA)
                            }
                        } else if (res == PermissionRequest.RESOURCE_AUDIO_CAPTURE) {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                                neededAndroidPermissions.add(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    }

                    if (neededAndroidPermissions.isNotEmpty()) {
                        pendingWebPermissionRequest = request
                        webRtcPermissionLauncher.launch(neededAndroidPermissions.toTypedArray())
                    } else {
                        request.grant(request.resources)
                    }
                }

                override fun onPermissionRequestCanceled(request: PermissionRequest?) {
                    if (pendingWebPermissionRequest == request) {
                        pendingWebPermissionRequest = null
                    }
                }

                // Geolocation API Prompt
                override fun onGeolocationPermissionsShowPrompt(
                    origin: String?,
                    callback: GeolocationPermissions.Callback?
                ) {
                    if (origin == null || callback == null) return
                    val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

                    if (hasFine || hasCoarse) {
                        callback.invoke(origin, true, false)
                    } else {
                        pendingGeoCallback = Pair(origin, callback)
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                }

                // File Upload / File Chooser (<input type="file">)
                override fun onShowFileChooser(
                    webView: WebView?,
                    filePathCallback: ValueCallback<Array<Uri>>?,
                    fileChooserParams: FileChooserParams?
                ): Boolean {
                    pendingFilePathCallback?.onReceiveValue(null)
                    pendingFilePathCallback = filePathCallback

                    try {
                        val intent = fileChooserParams?.createIntent() ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                            type = "*/*"
                            addCategory(Intent.CATEGORY_OPENABLE)
                        }
                        if (fileChooserParams?.mode == FileChooserParams.MODE_OPEN_MULTIPLE) {
                            intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                        }
                        fileChooserLauncher.launch(intent)
                        return true
                    } catch (_: Exception) {
                        try {
                            val fallbackIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
                                type = "*/*"
                                addCategory(Intent.CATEGORY_OPENABLE)
                            }
                            fileChooserLauncher.launch(Intent.createChooser(fallbackIntent, "Select File"))
                            return true
                        } catch (_: Exception) {
                            pendingFilePathCallback?.onReceiveValue(null)
                            pendingFilePathCallback = null
                            return false
                        }
                    }
                }

                // HTML5 Universal Fullscreen Video Support
                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                    if (customViewContainer != null) {
                        onHideCustomView()
                        return
                    }
                    if (view == null) return

                    // Configure hardware acceleration and universal centering layout params
                    view.layoutParams = FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        Gravity.CENTER
                    )
                    view.setBackgroundColor(android.graphics.Color.BLACK)
                    view.setLayerType(View.LAYER_TYPE_HARDWARE, null)

                    customViewContainer = view
                    customViewCallback = callback
                    viewModel.setFullscreenVideo(true)
                }

                override fun onHideCustomView() {
                    customViewContainer?.let { v ->
                        (v.parent as? ViewGroup)?.removeView(v)
                    }
                    customViewCallback?.onCustomViewHidden()
                    customViewContainer = null
                    customViewCallback = null
                    viewModel.setFullscreenVideo(false)
                }
            }

            setDownloadListener { url, userAgent, contentDisposition, mimetype, contentLength ->
                val fileName = com.safar.browser.data.download.DownloadHelper.resolveFileName(
                    url, contentDisposition, mimetype
                )
                viewModel.requestDownloadConfirmation(
                    com.safar.browser.ui.PendingDownload(
                        url = url,
                        fileName = fileName,
                        mimeType = mimetype ?: "",
                        contentLength = contentLength,
                        userAgent = userAgent ?: "",
                        contentDisposition = contentDisposition
                    )
                )
            }
        }
    }

    // Handle Active/Inactive state transitions
    LaunchedEffect(isSelected) {
        if (isSelected) {
            onWebViewCreated(webView)
            webView.onResume()
        } else {
            webView.onPause()
        }
    }

    DisposableEffect(tab.id) {
        if (isSelected) {
            onWebViewCreated(webView)
            webView.onResume()
        }
        onDispose {
            webView.onPause()
            if (tab.isPrivate) {
                webView.clearCache(true)
                webView.clearFormData()
                webView.clearHistory()
                webView.clearSslPreferences()
                try {
                    android.webkit.WebStorage.getInstance().deleteAllData()
                } catch (_: Exception) {}
            }
            try {
                swipeRefreshLayout.removeView(webView)
            } catch (_: Exception) {}
            webView.destroy()
        }
    }

    // Safely load URL without infinite reload cycles
    LaunchedEffect(tab.url, tab.isHome) {
        if (tab.url.isNotBlank() && !tab.isHome) {
            val currentWebUrl = webView.url ?: ""
            val normTab = tab.url.trimEnd('/')
            val normCurrent = currentWebUrl.trimEnd('/')

            if (tab.url != lastDispatchedUrl && normTab != normCurrent) {
                lastDispatchedUrl = tab.url
                webView.loadUrl(tab.url)
            } else if (tab.url != lastDispatchedUrl) {
                lastDispatchedUrl = tab.url
            }
        }
    }

    // Dynamic Desktop Mode & Multi-Touch Webpage Zoom In / Zoom Out Support
    val isDesktopActive = tab.isDesktopMode || (settings.defaultDesktopMode && !tab.isHome)
    val mobileUserAgent = "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Mobile Safari/537.36 SafarBrowser/1.0"
    val desktopUserAgent = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36 SafarBrowser/1.0"

    LaunchedEffect(isDesktopActive, settings.enableZoom) {
        val targetUA = if (isDesktopActive) desktopUserAgent else mobileUserAgent
        var changed = false
        if (webView.settings.userAgentString != targetUA) {
            webView.settings.userAgentString = targetUA
            changed = true
        }
        webView.settings.useWideViewPort = true
        webView.settings.loadWithOverviewMode = true
        webView.settings.setSupportZoom(settings.enableZoom)
        webView.settings.builtInZoomControls = settings.enableZoom
        webView.settings.displayZoomControls = false
        val currentUrl = webView.url
        if (changed && !currentUrl.isNullOrBlank() && !tab.isHome) {
            webView.reload()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Main Web View wrapped in SwipeRefreshLayout
        AndroidView(
            factory = {
                swipeRefreshLayout.apply {
                    if (tab.url.isNotBlank() && !tab.isHome && (webView.url == null || webView.url.isNullOrBlank())) {
                        lastDispatchedUrl = tab.url
                        webView.loadUrl(tab.url)
                    }
                }
            },
            update = { view ->
                view.visibility = if (isSelected) android.view.View.VISIBLE else android.view.View.INVISIBLE
            },
            modifier = Modifier.fillMaxSize()
        )

        // Universal Fullscreen Video Overlay (Aspect Ratio Fit, Hardware Acceleration & Back Button Exit)
        if (customViewContainer != null) {
            BackHandler {
                customViewContainer?.let { v ->
                    (v.parent as? ViewGroup)?.removeView(v)
                }
                customViewCallback?.onCustomViewHidden()
                customViewContainer = null
                customViewCallback = null
                viewModel.setFullscreenVideo(false)
            }

            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setBackgroundColor(android.graphics.Color.BLACK)
                        customViewContainer?.let { cv ->
                            (cv.parent as? ViewGroup)?.removeView(cv)
                            addView(
                                cv,
                                FrameLayout.LayoutParams(
                                    FrameLayout.LayoutParams.MATCH_PARENT,
                                    FrameLayout.LayoutParams.MATCH_PARENT,
                                    Gravity.CENTER
                                )
                            )
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .zIndex(999f)
            )
        }

        // --- Left Edge Swipe Gesture Detection (Go Back ⬅️) ---
        if (isSelected && webView.canGoBack()) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(28.dp)
                    .pointerInput(tab.id) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                isLeftEdgeDragging = true
                                leftEdgeDragDistance = 0f
                            },
                            onDragEnd = {
                                if (leftEdgeDragDistance >= swipeThresholdPx) {
                                    if (webView.canGoBack()) {
                                        webView.goBack()
                                    }
                                }
                                isLeftEdgeDragging = false
                                leftEdgeDragDistance = 0f
                            },
                            onDragCancel = {
                                isLeftEdgeDragging = false
                                leftEdgeDragDistance = 0f
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                if (dragAmount > 0 || leftEdgeDragDistance > 0) {
                                    leftEdgeDragDistance = (leftEdgeDragDistance + dragAmount).coerceAtLeast(0f)
                                }
                            }
                        )
                    }
            )
        }

        // Left Swipe Visual Indicator (Animated Back Bubble)
        AnimatedVisibility(
            visible = isLeftEdgeDragging && leftEdgeDragDistance > 20f,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            val progress = min(1f, leftEdgeDragDistance / swipeThresholdPx)
            val reachedThreshold = leftEdgeDragDistance >= swipeThresholdPx
            val bubbleOffset by animateFloatAsState(
                targetValue = min(80f, leftEdgeDragDistance * 0.4f),
                animationSpec = spring(),
                label = "back_bubble_offset"
            )

            Surface(
                shape = CircleShape,
                color = if (reachedThreshold) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .offset { IntOffset(bubbleOffset.roundToInt(), 0) }
                    .padding(8.dp)
                    .size((42 + (progress * 10)).dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Go Back",
                        tint = if (reachedThreshold) Color.White else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // --- Right Edge Swipe Gesture Detection (Go Forward ➡️) ---
        if (isSelected && webView.canGoForward()) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(28.dp)
                    .pointerInput(tab.id) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                isRightEdgeDragging = true
                                rightEdgeDragDistance = 0f
                            },
                            onDragEnd = {
                                if (rightEdgeDragDistance >= swipeThresholdPx) {
                                    if (webView.canGoForward()) {
                                        webView.goForward()
                                    }
                                }
                                isRightEdgeDragging = false
                                rightEdgeDragDistance = 0f
                            },
                            onDragCancel = {
                                isRightEdgeDragging = false
                                rightEdgeDragDistance = 0f
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                if (dragAmount < 0 || rightEdgeDragDistance > 0) {
                                    rightEdgeDragDistance = (rightEdgeDragDistance - dragAmount).coerceAtLeast(0f)
                                }
                            }
                        )
                    }
            )
        }

        // Right Swipe Visual Indicator (Animated Forward Bubble)
        AnimatedVisibility(
            visible = isRightEdgeDragging && rightEdgeDragDistance > 20f,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            val progress = min(1f, rightEdgeDragDistance / swipeThresholdPx)
            val reachedThreshold = rightEdgeDragDistance >= swipeThresholdPx
            val bubbleOffset by animateFloatAsState(
                targetValue = min(80f, rightEdgeDragDistance * 0.4f),
                animationSpec = spring(),
                label = "forward_bubble_offset"
            )

            Surface(
                shape = CircleShape,
                color = if (reachedThreshold) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .offset { IntOffset(-bubbleOffset.roundToInt(), 0) }
                    .padding(8.dp)
                    .size((42 + (progress * 10)).dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Go Forward",
                        tint = if (reachedThreshold) Color.White else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

private fun resolveExternalAppDetails(
    context: Context,
    rawUrl: String,
    uri: Uri,
    intent: Intent?
): com.safar.browser.data.model.ExternalAppConfirmation {
    val pm = context.packageManager
    var appName = ""
    var packageName = intent?.`package`

    // Check resolveActivity on intent
    if (intent != null) {
        try {
            val resolveInfo = pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            if (resolveInfo != null && resolveInfo.activityInfo.packageName != context.packageName) {
                appName = resolveInfo.loadLabel(pm).toString()
                packageName = resolveInfo.activityInfo.packageName
            }
        } catch (_: Exception) {}
    }

    if (appName.isBlank() && !packageName.isNullOrBlank()) {
        try {
            val appInfo = pm.getApplicationInfo(packageName, 0)
            appName = pm.getApplicationLabel(appInfo).toString()
        } catch (_: Exception) {}
    }

    val scheme = uri.scheme?.lowercase() ?: ""
    val host = uri.host?.lowercase() ?: ""

    if (appName.isBlank()) {
        appName = when {
            scheme == "market" || host.contains("play.google.com") || host.contains("market.android.com") -> "Google Play Store"
            scheme == "tg" || host == "t.me" || host.endsWith(".t.me") -> "Telegram"
            scheme == "whatsapp" || host == "wa.me" || host.contains("whatsapp.com") -> "WhatsApp"
            scheme in listOf("vnd.youtube", "youtube") || host.contains("youtube.com") || host == "youtu.be" -> "YouTube"
            scheme == "tel" -> "Phone"
            scheme == "mailto" -> "Email"
            scheme in listOf("sms", "smsto") -> "Messages"
            scheme in listOf("twitter", "x") || host.contains("twitter.com") || host == "x.com" -> "X (Twitter)"
            scheme == "instagram" || host.contains("instagram.com") -> "Instagram"
            scheme in listOf("fb", "fb-messenger") || host.contains("facebook.com") -> "Facebook"
            scheme == "spotify" || host.contains("spotify.com") -> "Spotify"
            scheme == "discord" || host.contains("discord.com") || host == "discord.gg" -> "Discord"
            scheme.isNotBlank() && scheme != "http" && scheme != "https" -> "${scheme.replaceFirstChar { it.uppercase() }} App"
            else -> "External Application"
        }
    }

    val fallbackUrl = intent?.getStringExtra("browser_fallback_url")

    return com.safar.browser.data.model.ExternalAppConfirmation(
        targetUrl = rawUrl,
        appName = appName,
        packageName = packageName,
        scheme = scheme,
        intentUri = intent?.toUri(Intent.URI_INTENT_SCHEME) ?: rawUrl,
        fallbackUrl = fallbackUrl
    )
}
