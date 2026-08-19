package com.safar.browser.data.adblock

import android.net.Uri
import android.webkit.WebResourceResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets

object AdBlockerEngine {

    private val _totalBlockedCount = MutableStateFlow(0L)
    val totalBlockedCount = _totalBlockedCount.asStateFlow()

    fun incrementBlockedCount() {
        _totalBlockedCount.value += 1
    }

    fun resetCount() {
        _totalBlockedCount.value = 0
    }

    // Comprehensive list of top advertising domains & CDN networks
    private val adDomains = hashSetOf(
        "doubleclick.net",
        "googleadservices.com",
        "googlesyndication.com",
        "adservice.google.com",
        "pagead2.googlesyndication.com",
        "partner.googleadservices.com",
        "tpc.googlesyndication.com",
        "adnxs.com",
        "criteo.com",
        "criteo.net",
        "outbrain.com",
        "taboola.com",
        "adroll.com",
        "coinzilla.com",
        "a-ads.com",
        "propellerads.com",
        "exoclick.com",
        "trafficjunky.com",
        "adsterra.com",
        "buysellads.com",
        "bidvertiser.com",
        "zergnet.com",
        "juicyads.com",
        "carbonads.net",
        "inmobi.com",
        "applovin.com",
        "unityads.unity3d.com",
        "vungle.com",
        "chartboost.com",
        "zedo.com",
        "revcontent.com",
        "mgid.com",
        "amazon-adsystem.com",
        "casalemedia.com",
        "rubiconproject.com",
        "pubmatic.com",
        "openx.net",
        "smartadserver.com",
        "yieldmo.com",
        "sharethrough.com",
        "sovrn.com",
        "lijit.com",
        "moatads.com",
        "media.net",
        "advertising.com",
        "adcolony.com",
        "ironsrc.com",
        "admob.com",
        "popads.net",
        "popcash.net",
        "adxpose.com",
        "exponential.com",
        "trafficfactory.biz",
        "clickadu.com",
        "hilltopads.net",
        "richpush.co",
        "richads.com"
    )

    // Tracking & user telemetry domains
    private val trackerDomains = hashSetOf(
        "google-analytics.com",
        "hotjar.com",
        "clarity.ms",
        "mixpanel.com",
        "segment.io",
        "segment.com",
        "amplitude.com",
        "scorecardresearch.com",
        "quantserve.com",
        "statcounter.com",
        "pixel.wp.com",
        "stats.wp.com",
        "yandex.ru/metrika",
        "mc.yandex.ru",
        "ad-delivery.net",
        "newrelic.com",
        "mouseflow.com",
        "crazyegg.com"
    )

    // Popup & aggressive redirect path keywords
    private val popupKeywords = listOf(
        "popunder",
        "pop-up",
        "popupad",
        "onclickads",
        "onclickmega",
        "deloton",
        "adsterra",
        "hilltopads",
        "exosrv",
        "bet365",
        "1xbet"
    )

    fun isAd(uri: Uri): Boolean {
        val host = uri.host?.lowercase() ?: return false
        val path = uri.path?.lowercase() ?: ""
        val url = uri.toString().lowercase()

        // Check domain and parent domain
        for (adDomain in adDomains) {
            if (host == adDomain || host.endsWith(".$adDomain")) {
                return true
            }
        }

        // Check common ad paths on main domains
        if (path.startsWith("/ads/") || path.startsWith("/pagead/") || path.contains("adsense") || path.contains("google_ads")) {
            return true
        }

        return false
    }

    fun isTracker(uri: Uri): Boolean {
        val host = uri.host?.lowercase() ?: return false
        for (tracker in trackerDomains) {
            if (host == tracker || host.endsWith(".$tracker")) {
                return true
            }
        }
        return false
    }

    fun isPopupUrl(url: String): Boolean {
        val lower = url.lowercase()
        for (keyword in popupKeywords) {
            if (lower.contains(keyword)) {
                return true
            }
        }
        return false
    }

    fun createEmptyResponse(): WebResourceResponse {
        return WebResourceResponse(
            "text/plain",
            "UTF-8",
            200,
            "OK",
            mapOf(
                "Access-Control-Allow-Origin" to "*",
                "Cache-Control" to "no-store"
            ),
            ByteArrayInputStream(ByteArray(0))
        )
    }

    // Cosmetic stylesheet & DOM cleaner injected into websites on load
    val COSMETIC_ADBLOCK_JS = """
        (function() {
            var css = `
                .ad, .ads, .adsbox, .ad-placement, .ad-placeholder, .ad-container,
                .adsbygoogle, .advertisement, .ad-banner, .banner-ad, .sponsor-post,
                [id*='google_ads'], [id*='div-gpt-ad'], [class*='ad-banner'],
                iframe[src*='doubleclick.net'], iframe[src*='googlesyndication.com'],
                iframe[src*='adnxs.com'], iframe[src*='amazon-adsystem'],
                .taboola-placeholder, #taboola-below-article-thumbnails,
                .outbrain-container, #outbrain_widget_0,
                div[data-ad-unit], div[data-ad-slot], div[data-google-query-id] {
                    display: none !important;
                    visibility: hidden !important;
                    height: 0 !important;
                    width: 0 !important;
                    opacity: 0 !important;
                    pointer-events: none !important;
                }
            `;
            var style = document.createElement('style');
            style.type = 'text/css';
            style.appendChild(document.createTextNode(css));
            (document.head || document.documentElement).appendChild(style);

            // Override window.open popup triggers
            var originalOpen = window.open;
            window.open = function(url, target, features) {
                if (url && (url.indexOf('pop') !== -1 || url.indexOf('ad') !== -1 || url.indexOf('bet') !== -1)) {
                    console.log('SafarWeb3 blocked popup: ' + url);
                    return null;
                }
                return originalOpen.apply(this, arguments);
            };
        })();
    """.trimIndent()
}
