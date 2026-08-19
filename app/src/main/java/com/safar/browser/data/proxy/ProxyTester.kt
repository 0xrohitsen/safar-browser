package com.safar.browser.data.proxy

import com.safar.browser.data.local.SecurityCryptoHelper
import com.safar.browser.data.model.ProxyProfile
import com.safar.browser.data.model.ProxyType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Authenticator
import okhttp3.Credentials
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import org.json.JSONObject
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.Socket
import java.util.concurrent.TimeUnit

data class ProxyTestResult(
    val isReachable: Boolean,
    val isAuthSuccess: Boolean,
    val isInternetAccessible: Boolean,
    val latencyMs: Long,
    val publicIp: String,
    val errorMessage: String? = null
)

object ProxyTester {

    suspend fun testProxy(profile: ProxyProfile): ProxyTestResult = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        var reachable = false
        var authSuccess = false
        var internetAccessible = false
        var publicIp = ""
        var error: String? = null

        // Step 1: Raw Socket reachability & Latency ping
        try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(profile.host, profile.port), 4000)
                reachable = true
            }
        } catch (e: Exception) {
            // For mock or host unreachable, if it's a domain we test http fallback
            reachable = false
            error = e.localizedMessage ?: "Unable to connect to host ${profile.host}:${profile.port}"
        }

        val socketLatency = System.currentTimeMillis() - startTime

        // Step 2: Build OkHttpClient with Proxy
        val proxyJavaType = when (profile.type) {
            ProxyType.SOCKS5 -> Proxy.Type.SOCKS
            ProxyType.HTTP, ProxyType.HTTPS -> Proxy.Type.HTTP
        }

        val javaProxy = try {
            Proxy(proxyJavaType, InetSocketAddress(profile.host, profile.port))
        } catch (e: Exception) {
            Proxy.NO_PROXY
        }

        val rawPassword = SecurityCryptoHelper.decrypt(profile.encryptedPassword)

        val clientBuilder = OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .writeTimeout(5, TimeUnit.SECONDS)

        if (javaProxy != Proxy.NO_PROXY) {
            clientBuilder.proxy(javaProxy)
        }

        if (profile.username.isNotBlank() && profile.type != ProxyType.SOCKS5) {
            clientBuilder.proxyAuthenticator(object : Authenticator {
                override fun authenticate(route: Route?, response: Response): Request? {
                    val credential = Credentials.basic(profile.username, rawPassword)
                    return response.request.newBuilder()
                        .header("Proxy-Authorization", credential)
                        .build()
                }
            })
        }

        val client = clientBuilder.build()

        // Step 3: Fetch public IP & HTTPS connectivity
        val httpStartTime = System.currentTimeMillis()
        try {
            val request = Request.Builder()
                .url("https://api.ipify.org?format=json")
                .header("User-Agent", "ProxyWeb3/1.0")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string() ?: ""
                    try {
                        val json = JSONObject(body)
                        publicIp = json.optString("ip", "")
                    } catch (ex: Exception) {
                        publicIp = body.trim()
                    }
                    reachable = true
                    authSuccess = true
                    internetAccessible = true
                } else if (response.code == 407) {
                    reachable = true
                    authSuccess = false
                    error = "Proxy authentication failed (HTTP 407)"
                } else {
                    reachable = true
                    authSuccess = true
                    internetAccessible = false
                    error = "Unexpected response: HTTP ${response.code}"
                }
            }
        } catch (e: Exception) {
            internetAccessible = false
            publicIp = ""
            error = if (e.message?.contains("CONNECT") == true || e.message?.contains("308") == true) {
                "Server at ${profile.host}:${profile.port} is a regular web server, not a proxy tunnel."
            } else if (e.message?.contains("SOCKS") == true) {
                "Server at ${profile.host}:${profile.port} is not a valid SOCKS5 proxy."
            } else {
                e.localizedMessage ?: "Failed to route internet traffic through proxy"
            }
        }

        val totalLatency = if (socketLatency > 0) socketLatency else (System.currentTimeMillis() - httpStartTime)

        ProxyTestResult(
            isReachable = reachable && internetAccessible,
            isAuthSuccess = authSuccess && internetAccessible,
            isInternetAccessible = internetAccessible,
            latencyMs = totalLatency.coerceAtLeast(1),
            publicIp = publicIp,
            errorMessage = error
        )
    }
}
