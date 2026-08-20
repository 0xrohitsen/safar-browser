package com.safar.browser.data.wallet

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log

enum class ExternalRequestType {
    WALLET_CONNECT,
    METAMASK,
    RABBY,
    GENERIC_WALLET,
    EXTERNAL_APP,
    EXTERNAL_BROWSER
}

data class ExternalRequest(
    val type: ExternalRequestType,
    val appName: String,
    val targetUri: Uri,
    val sourceUrl: String,
    val packageName: String? = null
)

object WalletIntegrationHandler {
    private const val TAG = "WalletHandler"

    fun isWalletOrExternalUrl(url: String): Boolean {
        val lower = url.trim().lowercase()
        return lower.startsWith("wc:") ||
                lower.startsWith("ethereum:") ||
                lower.startsWith("metamask:") ||
                lower.startsWith("trust:") ||
                lower.startsWith("rainbow:") ||
                lower.startsWith("cbwallet:") ||
                lower.startsWith("intent:") ||
                lower.startsWith("https://metamask.app.link/dapp/") ||
                lower.startsWith("https://link.trustwallet.com/open_url")
    }

    fun parseExternalRequest(uri: Uri, currentWebUrl: String): ExternalRequest {
        val scheme = uri.scheme?.lowercase() ?: ""
        val host = uri.host?.lowercase() ?: ""
        val fullUrl = uri.toString().lowercase()

        return when {
            scheme == "metamask" || fullUrl.startsWith("https://metamask.app.link") -> {
                ExternalRequest(
                    type = ExternalRequestType.METAMASK,
                    appName = "MetaMask",
                    targetUri = uri,
                    sourceUrl = currentWebUrl,
                    packageName = "io.metamask"
                )
            }
            scheme == "wc" -> {
                ExternalRequest(
                    type = ExternalRequestType.WALLET_CONNECT,
                    appName = "WalletConnect",
                    targetUri = uri,
                    sourceUrl = currentWebUrl
                )
            }
            scheme.contains("rabby") -> {
                ExternalRequest(
                    type = ExternalRequestType.RABBY,
                    appName = "Rabby Wallet",
                    targetUri = uri,
                    sourceUrl = currentWebUrl,
                    packageName = "com.rabby.wallet"
                )
            }
            scheme == "ethereum" || scheme == "trust" || scheme == "rainbow" || scheme == "cbwallet" -> {
                val name = when (scheme) {
                    "trust" -> "Trust Wallet"
                    "rainbow" -> "Rainbow"
                    "cbwallet" -> "Coinbase Wallet"
                    else -> "Web3 Wallet"
                }
                ExternalRequest(
                    type = ExternalRequestType.GENERIC_WALLET,
                    appName = name,
                    targetUri = uri,
                    sourceUrl = currentWebUrl
                )
            }
            scheme == "intent" -> {
                ExternalRequest(
                    type = ExternalRequestType.EXTERNAL_APP,
                    appName = "External App",
                    targetUri = uri,
                    sourceUrl = currentWebUrl
                )
            }
            else -> {
                ExternalRequest(
                    type = ExternalRequestType.EXTERNAL_BROWSER,
                    appName = "External Browser",
                    targetUri = uri,
                    sourceUrl = currentWebUrl
                )
            }
        }
    }

    fun launchExternalApp(context: Context, request: ExternalRequest): Boolean {
        return try {
            val intent = if (request.targetUri.scheme?.lowercase() == "intent") {
                Intent.parseUri(request.targetUri.toString(), Intent.URI_INTENT_SCHEME).apply {
                    addCategory(Intent.CATEGORY_BROWSABLE)
                    component = null
                    selector = null
                }
            } else {
                Intent(Intent.ACTION_VIEW, request.targetUri).apply {
                    addCategory(Intent.CATEGORY_BROWSABLE)
                    component = null
                    selector = null
                }
            }

            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

            if (request.packageName != null) {
                val isInstalled = isPackageInstalled(context, request.packageName)
                if (isInstalled) {
                    intent.setPackage(request.packageName)
                }
            }

            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error launching external app: ${e.message}")
            try {
                val fallbackIntent = Intent(Intent.ACTION_VIEW, request.targetUri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallbackIntent)
                true
            } catch (fallbackEx: Exception) {
                Log.e(TAG, "Fallback launch failed: ${fallbackEx.message}")
                false
            }
        }
    }

    private fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(packageName, PackageManager.GET_ACTIVITIES)
            true
        } catch (e: Exception) {
            false
        }
    }
}
