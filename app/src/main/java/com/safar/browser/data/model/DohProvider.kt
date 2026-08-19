package com.safar.browser.data.model

enum class DohProvider(
    val displayName: String,
    val defaultUrl: String,
    val description: String,
    val bootstrapIps: List<String>
) {
    CLOUDFLARE(
        displayName = "Cloudflare (1.1.1.1)",
        defaultUrl = "https://cloudflare-dns.com/dns-query",
        description = "Fast, privacy-first encrypted DNS by Cloudflare",
        bootstrapIps = listOf("1.1.1.1", "1.0.0.1")
    ),
    GOOGLE(
        displayName = "Google Public DNS",
        defaultUrl = "https://dns.google/dns-query",
        description = "Global high-performance encrypted DNS by Google",
        bootstrapIps = listOf("8.8.8.8", "8.8.4.4")
    ),
    QUAD9(
        displayName = "Quad9 (Malware Blocking)",
        defaultUrl = "https://dns.quad9.net/dns-query",
        description = "Encrypted DNS with real-time malware and threat blocking",
        bootstrapIps = listOf("9.9.9.9", "149.112.112.112")
    ),
    ADGUARD(
        displayName = "AdGuard DNS",
        defaultUrl = "https://dns.adguard-dns.com/dns-query",
        description = "Encrypted DNS with ad & tracker domain blocking",
        bootstrapIps = listOf("94.140.14.14", "94.140.15.15")
    ),
    CUSTOM(
        displayName = "Custom DoH Endpoint",
        defaultUrl = "",
        description = "User-defined HTTPS URL (e.g. NextDNS, Pi-hole, ControlD)",
        bootstrapIps = emptyList()
    )
}
