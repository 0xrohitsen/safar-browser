package com.safar.browser.data.model

/**
 * Encapsulates metadata for an external app launch request intercepted by WebView.
 */
data class ExternalAppConfirmation(
    val targetUrl: String,
    val appName: String,
    val packageName: String? = null,
    val scheme: String = "",
    val intentUri: String = "",
    val fallbackUrl: String? = null
)
