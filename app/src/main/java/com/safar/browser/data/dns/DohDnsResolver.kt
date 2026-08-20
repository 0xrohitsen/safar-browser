package com.safar.browser.data.dns

import android.util.Log
import com.safar.browser.data.model.BrowserSettings
import com.safar.browser.data.model.DohProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class DohDnsResolver(
    private val settingsProvider: () -> BrowserSettings
) : Dns {
    private val TAG = "DohDnsResolver"

    private val cache = ConcurrentHashMap<String, CacheEntry>()

    private data class CacheEntry(
        val addresses: List<InetAddress>,
        val expiresAtMs: Long
    )

    // Dedicated bootstrap OkHttpClient that uses system DNS to connect to DoH bootstrap endpoints
    private val bootstrapHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    override fun lookup(hostname: String): List<InetAddress> {
        val settings = settingsProvider()

        // 1. If DoH is disabled, use standard system DNS
        if (!settings.enableDoh) {
            return Dns.SYSTEM.lookup(hostname)
        }

        // 2. Check local memory cache first
        val now = System.currentTimeMillis()
        cache[hostname]?.let { entry ->
            if (entry.expiresAtMs > now && entry.addresses.isNotEmpty()) {
                return entry.addresses
            } else {
                cache.remove(hostname)
            }
        }

        // 3. Resolve via DoH
        val dohUrl = settings.getEffectiveDohUrl()
        if (dohUrl.isBlank()) {
            return Dns.SYSTEM.lookup(hostname)
        }

        try {
            val addresses = resolveViaDohJson(hostname, dohUrl)
            if (addresses.isNotEmpty()) {
                // Cache for 5 minutes (300,000 ms)
                cache[hostname] = CacheEntry(addresses, now + 300_000L)
                return addresses
            }
        } catch (e: Exception) {
            Log.w(TAG, "DoH lookup failed for $hostname via $dohUrl: ${e.message}. Falling back to system DNS.")
        }

        // Fallback to system lookup if DoH fails
        val fallback = Dns.SYSTEM.lookup(hostname)
        if (fallback.isNotEmpty()) {
            cache[hostname] = CacheEntry(fallback, now + 60_000L)
        }
        return fallback
    }

    private fun resolveViaDohJson(hostname: String, dohUrl: String): List<InetAddress> {
        val queryUrl = if (dohUrl.contains("?")) {
            "$dohUrl&name=$hostname&type=A"
        } else {
            "$dohUrl?name=$hostname&type=A"
        }

        val request = Request.Builder()
            .url(queryUrl)
            .header("Accept", "application/dns-json")
            .header("User-Agent", "SafarBrowser-DoH-Client/1.0")
            .build()

        return bootstrapHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw UnknownHostException("DoH server returned HTTP ${response.code}")
            }

            val body = response.body?.string() ?: throw UnknownHostException("Empty DoH response")
            val json = JSONObject(body)
            val status = json.optInt("Status", -1)

            if (status != 0) { // 0 = NOERROR (DNS Success)
                throw UnknownHostException("DNS query returned status code $status for $hostname")
            }

            val answers = json.optJSONArray("Answer") ?: return emptyList()
            val addresses = mutableListOf<InetAddress>()

            for (i in 0 until answers.length()) {
                val answer = answers.optJSONObject(i) ?: continue
                val type = answer.optInt("type", 0)
                val data = answer.optString("data", "")

                // Type 1 = A record (IPv4), Type 28 = AAAA record (IPv6)
                if ((type == 1 || type == 28) && data.isNotBlank()) {
                    try {
                        addresses.add(InetAddress.getByName(data))
                    } catch (_: Exception) {}
                }
            }

            addresses
        }
    }

    fun clearCache() {
        cache.clear()
    }
}
