package com.safar.browser.data.model

import java.util.UUID

data class TabState(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "New Tab",
    val url: String = "",
    val faviconUrl: String = "",
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val isPrivate: Boolean = false,
    val isHome: Boolean = true,
    val isSecure: Boolean = false,
    val isDesktopMode: Boolean = false,
    val lastError: String? = null
) {
    val displayDomain: String
        get() {
            if (isHome || url.isBlank()) return "Safar Browser Home"
            return try {
                val uri = android.net.Uri.parse(url)
                uri.host ?: url
            } catch (e: Exception) {
                url
            }
        }
}
