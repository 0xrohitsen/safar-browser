package com.safar.browser.data.proxy

import android.util.Base64
import android.util.Log
import com.safar.browser.data.local.SecurityCryptoHelper
import com.safar.browser.data.model.ProxyProfile
import com.safar.browser.data.model.ProxyType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.InetSocketAddress
import java.net.Socket
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

data class ProxyTestResult(
    val isReachable: Boolean,
    val isAuthSuccess: Boolean,
    val isInternetAccessible: Boolean,
    val latencyMs: Long,
    val publicIp: String,
    val country: String = "",
    val countryCode: String = "",
    val city: String = "",
    val provider: String = "",
    val suggestedName: String = "",
    val suggestedLocation: String = "",
    val errorMessage: String? = null
)

data class GeoDetails(
    val country: String = "",
    val countryCode: String = "",
    val city: String = "",
    val isp: String = "",
    val org: String = ""
)

object ProxyTester {

    private const val TAG = "ProxyTester"

    /**
     * Converts a 2-letter ISO country code into the corresponding Unicode flag emoji.
     * e.g. "GB" -> "🇬🇧", "US" -> "🇺🇸", "IN" -> "🇮🇳"
     */
    fun countryCodeToEmoji(countryCode: String): String {
        if (countryCode.length != 2) return ""
        val upper = countryCode.uppercase()
        val firstChar = Character.codePointAt(upper, 0) - 0x41 + 0x1F1E6
        val secondChar = Character.codePointAt(upper, 1) - 0x41 + 0x1F1E6
        return if (firstChar in 0x1F1E6..0x1F1FF && secondChar in 0x1F1E6..0x1F1FF) {
            String(Character.toChars(firstChar)) + String(Character.toChars(secondChar))
        } else {
            ""
        }
    }

    /**
     * Auto-detects the proxy provider name from the host domain or ISP/Org name.
     */
    fun detectProviderName(host: String, ispOrOrg: String = ""): String {
        val h = host.lowercase()
        val org = ispOrOrg.lowercase()
        return when {
            h.contains("oxylabs") || org.contains("oxylabs") -> "Oxylabs"
            h.contains("webshare") || org.contains("webshare") -> "Webshare"
            h.contains("brightdata") || h.contains("luminati") || org.contains("bright data") -> "Bright Data"
            h.contains("smartproxy") || org.contains("smartproxy") -> "Smartproxy"
            h.contains("iproyal") || org.contains("iproyal") || h.contains("pawns") -> "IPRoyal"
            h.contains("packetstream") || org.contains("packetstream") -> "PacketStream"
            h.contains("proxy-seller") || h.contains("proxyseller") -> "Proxy-Seller"
            h.contains("soax") || org.contains("soax") -> "SOAX"
            h.contains("geonode") || org.contains("geonode") -> "Geonode"
            h.contains("proxyempire") || org.contains("proxyempire") -> "ProxyEmpire"
            h.contains("rayobyte") || org.contains("rayobyte") -> "Rayobyte"
            h.contains("ovh") || org.contains("ovh") -> "OVHcloud"
            h.contains("digitalocean") || org.contains("digitalocean") -> "DigitalOcean"
            h.contains("linode") || org.contains("linode") || org.contains("akamai") -> "Linode"
            h.contains("hetzner") || org.contains("hetzner") -> "Hetzner"
            h.contains("aws") || h.contains("amazon") || org.contains("amazon") -> "AWS"
            h.contains("azure") || org.contains("microsoft") -> "Azure"
            h.contains("google") || org.contains("google") -> "Google Cloud"
            ispOrOrg.isNotBlank() && !ispOrOrg.contains("unknown", ignoreCase = true) -> ispOrOrg
            host.contains(".") && !host.matches(Regex("\\d+\\.\\d+\\.\\d+\\.\\d+")) -> {
                val parts = host.split(".")
                if (parts.size >= 2) parts[parts.size - 2].replaceFirstChar { it.uppercase() } else host
            }
            else -> "Proxy Node"
        }
    }

    /**
     * Resolves country, city, and ISP information for the given IP.
     */
    private fun fetchGeoDetails(publicIp: String): GeoDetails? {
        if (publicIp.isBlank() || publicIp.contains(" ")) return null
        return try {
            val client = OkHttpClient.Builder()
                .connectTimeout(3, TimeUnit.SECONDS)
                .readTimeout(3, TimeUnit.SECONDS)
                .build()

            val request = Request.Builder()
                .url("http://ip-api.com/json/$publicIp?fields=status,country,countryCode,city,isp,org")
                .header("User-Agent", "SafarBrowser/1.0")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string() ?: ""
                    val json = org.json.JSONObject(body)
                    if (json.optString("status") == "success") {
                        GeoDetails(
                            country = json.optString("country", ""),
                            countryCode = json.optString("countryCode", ""),
                            city = json.optString("city", ""),
                            isp = json.optString("isp", ""),
                            org = json.optString("org", "")
                        )
                    } else null
                } else null
            }
        } catch (e: Exception) {
            Log.w(TAG, "Geo lookup error for $publicIp: ${e.message}")
            null
        }
    }

    suspend fun testProxy(profile: ProxyProfile): ProxyTestResult = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        var reachable = false
        var authSuccess = false
        var internetAccessible = false
        var publicIp = ""
        var error: String? = null

        val rawPassword = SecurityCryptoHelper.decrypt(profile.encryptedPassword)
        val hasAuth = profile.username.isNotBlank() && rawPassword.isNotBlank() &&
                      profile.type != ProxyType.SOCKS5

        if (profile.type == ProxyType.SOCKS5) {
            try {
                Socket().use { s ->
                    s.connect(InetSocketAddress(profile.host, profile.port), 6000)
                    reachable = true
                    authSuccess = true
                    internetAccessible = true
                    publicIp = "SOCKS5 proxy reached"
                }
            } catch (e: Exception) {
                error = "Cannot reach SOCKS5 proxy ${profile.host}:${profile.port} — ${e.localizedMessage}"
                Log.e(TAG, "SOCKS5 connect failed", e)
            }
        } else {
            // HTTP / HTTPS proxy — raw CONNECT tunnel test
            val targetHost = "api.ipify.org"
            val targetPort = 443

            try {
                val socket = Socket()
                socket.connect(InetSocketAddress(profile.host, profile.port), 8000)
                socket.soTimeout = 10_000
                reachable = true

                val writer = PrintWriter(socket.getOutputStream(), true)
                val reader = BufferedReader(InputStreamReader(socket.getInputStream()))

                val connectReq = buildString {
                    append("CONNECT $targetHost:$targetPort HTTP/1.1\r\n")
                    append("Host: $targetHost:$targetPort\r\n")
                    if (hasAuth) {
                        val cred = Base64.encodeToString(
                            "${profile.username}:$rawPassword".toByteArray(Charsets.UTF_8),
                            Base64.NO_WRAP
                        )
                        append("Proxy-Authorization: Basic $cred\r\n")
                    }
                    append("Proxy-Connection: Keep-Alive\r\n")
                    append("\r\n")
                }

                writer.print(connectReq)
                writer.flush()

                val statusLine = reader.readLine() ?: ""
                Log.d(TAG, "CONNECT response: $statusLine")

                var line = reader.readLine()
                while (!line.isNullOrBlank()) {
                    line = reader.readLine()
                }

                when {
                    statusLine.contains("200") -> {
                        authSuccess = true
                        Log.d(TAG, "CONNECT tunnel established, fetching public IP")

                        val tlsSocket = buildTrustAllSslContext()
                            .socketFactory
                            .createSocket(socket, targetHost, targetPort, true)
                            .also { (it as javax.net.ssl.SSLSocket).startHandshake() }

                        val tlsWriter = PrintWriter(tlsSocket.outputStream, true)
                        val tlsReader = BufferedReader(InputStreamReader(tlsSocket.inputStream))

                        tlsWriter.print(
                            "GET /?format=json HTTP/1.1\r\n" +
                            "Host: $targetHost\r\n" +
                            "User-Agent: SafarBrowser/1.0\r\n" +
                            "Connection: close\r\n\r\n"
                        )
                        tlsWriter.flush()

                        val httpStatus = tlsReader.readLine() ?: ""
                        Log.d(TAG, "IP fetch status: $httpStatus")

                        var contentLength = -1
                        var isChunked = false
                        var hdr = tlsReader.readLine()
                        while (!hdr.isNullOrBlank()) {
                            val lowerHdr = hdr.lowercase()
                            if (lowerHdr.startsWith("content-length:")) {
                                contentLength = lowerHdr.substringAfter(":").trim().toIntOrNull() ?: -1
                            }
                            if (lowerHdr.startsWith("transfer-encoding:") && lowerHdr.contains("chunked")) {
                                isChunked = true
                            }
                            hdr = tlsReader.readLine()
                        }

                        val body = when {
                            contentLength > 0 -> {
                                val buffer = CharArray(contentLength)
                                var totalRead = 0
                                while (totalRead < contentLength) {
                                    val read = tlsReader.read(buffer, totalRead, contentLength - totalRead)
                                    if (read == -1) break
                                    totalRead += read
                                }
                                String(buffer, 0, totalRead)
                            }
                            isChunked -> {
                                val sb = StringBuilder()
                                while (true) {
                                    val sizeLine = tlsReader.readLine()?.trim() ?: break
                                    val size = sizeLine.toIntOrNull(16) ?: break
                                    if (size == 0) break
                                    val chunkBuf = CharArray(size)
                                    var read = 0
                                    while (read < size) {
                                        val r = tlsReader.read(chunkBuf, read, size - read)
                                        if (r == -1) break
                                        read += r
                                    }
                                    sb.append(chunkBuf, 0, read)
                                    tlsReader.readLine()
                                }
                                sb.toString()
                            }
                            else -> {
                                tlsReader.readLine() ?: ""
                            }
                        }
                        Log.d(TAG, "IP fetch body: $body")

                        publicIp = try {
                            org.json.JSONObject(body).optString("ip", "").ifBlank { body.trim().take(40) }
                        } catch (_: Exception) {
                            body.trim().take(40)
                        }

                        internetAccessible = publicIp.isNotBlank()
                        if (!internetAccessible) {
                            error = "Proxy tunnel established but could not fetch public IP"
                        }

                        try { tlsSocket.close() } catch (_: Exception) {}
                    }
                    statusLine.contains("407") -> {
                        authSuccess = false
                        error = "Proxy authentication failed (HTTP 407) — check username and password"
                        Log.w(TAG, "Proxy returned 407 despite sending credentials")
                    }
                    statusLine.isBlank() -> {
                        error = "Proxy closed connection without responding to CONNECT"
                    }
                    else -> {
                        error = "Unexpected proxy CONNECT response: $statusLine"
                    }
                }

                try { socket.close() } catch (_: Exception) {}

            } catch (e: Exception) {
                Log.e(TAG, "Proxy test exception", e)
                error = when {
                    e.message?.contains("timeout", ignoreCase = true) == true ->
                        "Connection timed out reaching ${profile.host}:${profile.port}"
                    e.message?.contains("refused", ignoreCase = true) == true ->
                        "Connection refused by ${profile.host}:${profile.port}"
                    else -> e.localizedMessage ?: "Failed to connect to proxy"
                }
            }
        }

        val totalLatency = (System.currentTimeMillis() - startTime).coerceAtLeast(1)

        // Auto-detect Geo & Provider details
        val geo = if (internetAccessible && publicIp.isNotBlank()) fetchGeoDetails(publicIp) else null
        val provider = detectProviderName(profile.host, geo?.isp ?: geo?.org ?: "")
        val country = geo?.country ?: ""
        val countryCode = geo?.countryCode ?: ""
        val city = geo?.city ?: ""
        val flag = if (countryCode.isNotBlank()) countryCodeToEmoji(countryCode) else ""

        val suggestedName = buildString {
            append(provider)
            if (country.isNotBlank()) {
                append(" - ")
                append(country)
                if (flag.isNotBlank()) {
                    append(" ")
                    append(flag)
                }
            }
        }

        val suggestedLocation = buildString {
            if (city.isNotBlank()) {
                append(city)
                append(", ")
            }
            if (country.isNotBlank()) {
                append(country)
            }
            if (flag.isNotBlank()) {
                append(" ")
                append(flag)
            }
        }.ifBlank { geo?.org ?: "Remote Node" }

        Log.d(TAG, "Test result: reachable=$reachable auth=$authSuccess internet=$internetAccessible ip=$publicIp provider=$provider country=$country suggestedName=$suggestedName")

        ProxyTestResult(
            isReachable = reachable && internetAccessible,
            isAuthSuccess = authSuccess && internetAccessible,
            isInternetAccessible = internetAccessible,
            latencyMs = totalLatency,
            publicIp = publicIp,
            country = country,
            countryCode = countryCode,
            city = city,
            provider = provider,
            suggestedName = suggestedName,
            suggestedLocation = suggestedLocation,
            errorMessage = error
        )
    }

    private fun buildTrustAllSslContext(): SSLContext {
        val trustAll = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) {}
            override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {}
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
        return SSLContext.getInstance("TLS").apply {
            init(null, arrayOf<TrustManager>(trustAll), SecureRandom())
        }
    }
}
