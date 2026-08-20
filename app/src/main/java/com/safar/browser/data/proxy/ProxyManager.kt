package com.safar.browser.data.proxy

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature
import com.safar.browser.data.local.SecurityCryptoHelper
import com.safar.browser.data.model.ProxyProfile
import com.safar.browser.data.model.ProxyStatus
import com.safar.browser.data.model.ProxyType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.Executor

class ProxyManager(private val context: Context) {
    private val TAG = "ProxyManager"
    private val scope = CoroutineScope(Dispatchers.IO)
    private var pingJob: Job? = null

    private val _activeProfile = MutableStateFlow<ProxyProfile?>(null)
    val activeProfile = _activeProfile.asStateFlow()

    private val _status = MutableStateFlow(ProxyStatus.DIRECT)
    val status = _status.asStateFlow()

    private val _latencyMs = MutableStateFlow<Long>(-1)
    val latencyMs = _latencyMs.asStateFlow()

    private val _publicIp = MutableStateFlow("")
    val publicIp = _publicIp.asStateFlow()

    private val _suggestedName = MutableStateFlow("")
    val suggestedName = _suggestedName.asStateFlow()

    private val _suggestedLocation = MutableStateFlow("")
    val suggestedLocation = _suggestedLocation.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    private val mainExecutor = Executor { command ->
        Handler(Looper.getMainLooper()).post(command)
    }

    suspend fun connect(profile: ProxyProfile): Boolean {
        _status.value = ProxyStatus.CONNECTING
        _errorMessage.value = null
        _activeProfile.value = profile

        // 1. Run live connection test before applying to WebView
        val testResult = ProxyTester.testProxy(profile)
        if (!testResult.isReachable) {
            _status.value = ProxyStatus.ERROR
            _errorMessage.value = testResult.errorMessage ?: "Proxy server unreachable (${profile.host}:${profile.port})"
            clearProxyFromWebView()
            return false
        }

        _latencyMs.value = testResult.latencyMs
        _publicIp.value = testResult.publicIp
        _suggestedName.value = testResult.suggestedName
        _suggestedLocation.value = testResult.suggestedLocation

        val updatedProfile = profile.copy(
            name = if (profile.name.startsWith("Imported") || profile.name.endsWith("Proxy") || profile.name == "Custom Proxy" || profile.name == "Proxy Node") {
                testResult.suggestedName.ifBlank { profile.name }
            } else profile.name,
            locationLabel = if (profile.locationLabel.isBlank() || profile.locationLabel.contains("Node")) {
                testResult.suggestedLocation.ifBlank { profile.locationLabel }
            } else profile.locationLabel
        )
        _activeProfile.value = updatedProfile

        // 2. Apply Proxy Override to Chromium WebView
        applyProxyToWebView(updatedProfile)

        _status.value = ProxyStatus.CONNECTED
        startPeriodicPing(profile)
        return true
    }

    fun disconnect() {
        pingJob?.cancel()
        pingJob = null
        clearProxyFromWebView()
        _status.value = ProxyStatus.DIRECT
        _activeProfile.value = null
        _latencyMs.value = -1
        _publicIp.value = ""
        _errorMessage.value = null
    }

    private fun applyProxyToWebView(profile: ProxyProfile) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            Log.w(TAG, "WebView PROXY_OVERRIDE not supported on this engine")
            return
        }

        try {
            val scheme = when (profile.type) {
                ProxyType.SOCKS5 -> "socks5://"
                ProxyType.HTTPS  -> "https://"
                ProxyType.HTTP   -> "http://"
            }

            // Chromium ProxyConfig only accepts standard "scheme://host:port" or "host:port".
            // Credentials must NOT be embedded in the URL (Chromium throws IllegalArgumentException).
            // When proxy challenges with HTTP 407, WebViewClient.onReceivedHttpAuthRequest supplies credentials.
            val proxyUrl = "$scheme${profile.host}:${profile.port}"

            val proxyConfig = ProxyConfig.Builder()
                .addProxyRule(proxyUrl)
                .addBypassRule("<-loopback>")
                .build()

            ProxyController.getInstance().setProxyOverride(
                proxyConfig,
                mainExecutor
            ) {
                Log.d(TAG, "Proxy override successfully applied to WebView: $proxyUrl")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to apply proxy override", e)
            _status.value = ProxyStatus.ERROR
            _errorMessage.value = "Failed to apply proxy override: ${e.localizedMessage}"
            clearProxyFromWebView()
        }
    }

    private fun clearProxyFromWebView() {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) return

        try {
            ProxyController.getInstance().clearProxyOverride(mainExecutor) {
                Log.d(TAG, "Proxy override cleared from WebView")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to clear proxy override", e)
        }
    }

    private fun startPeriodicPing(profile: ProxyProfile) {
        pingJob?.cancel()
        pingJob = scope.launch {
            while (isActive && _status.value == ProxyStatus.CONNECTED) {
                delay(30_000) // Ping every 30s
                val result = ProxyTester.testProxy(profile)
                if (result.isReachable) {
                    _latencyMs.value = result.latencyMs
                    if (result.publicIp.isNotBlank()) {
                        _publicIp.value = result.publicIp
                    }
                } else {
                    _status.value = ProxyStatus.ERROR
                    _errorMessage.value = "Proxy connection dropped (${profile.host}:${profile.port})"
                    clearProxyFromWebView()
                }
            }
        }
    }
}
