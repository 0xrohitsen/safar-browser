package com.safar.browser.data.local

import android.content.Context
import android.net.Uri
import android.util.LruCache
import com.safar.browser.data.model.SearchEngine
import com.safar.browser.data.model.SearchSuggestion
import com.safar.browser.data.model.SuggestionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class SearchSuggestionEngine(
    private val context: Context,
    private val database: AppDatabase
) {
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(2500, TimeUnit.MILLISECONDS)
        .readTimeout(2500, TimeUnit.MILLISECONDS)
        .build()

    // In-memory cache for live search suggestions: Query -> List of suggestions
    private val searchSuggestCache = LruCache<String, List<String>>(120)

    // Curated Popular Web & Web3 Sites
    private data class PopularSite(
        val domain: String,
        val title: String,
        val url: String,
        val tags: List<String> = emptyList()
    )

    private val popularDirectory = listOf(
        // Web3 & Crypto Essentials
        PopularSite("uniswap.org", "Uniswap DEX", "https://app.uniswap.org", listOf("swap", "dex", "ethereum", "crypto")),
        PopularSite("etherscan.io", "Etherscan Blockchain Explorer", "https://etherscan.io", listOf("eth", "explorer", "tx", "contract", "gas")),
        PopularSite("coinmarketcap.com", "CoinMarketCap", "https://coinmarketcap.com", listOf("crypto", "price", "market", "bitcoin", "btc")),
        PopularSite("coingecko.com", "CoinGecko", "https://coingecko.com", listOf("crypto", "price", "market", "charts")),
        PopularSite("defillama.com", "DeFiLlama Analytics", "https://defillama.com", listOf("tvl", "defi", "analytics", "yields")),
        PopularSite("opensea.io", "OpenSea NFT Marketplace", "https://opensea.io", listOf("nft", "collectibles", "market")),
        PopularSite("binance.com", "Binance Crypto Exchange", "https://binance.com", listOf("exchange", "trade", "btc", "bnb")),
        PopularSite("aave.com", "Aave Liquidity Protocol", "https://app.aave.com", listOf("lending", "borrow", "defi", "yield")),
        PopularSite("curve.fi", "Curve Finance", "https://curve.fi", listOf("stablecoin", "dex", "defi")),
        PopularSite("1inch.io", "1inch DEX Aggregator", "https://app.1inch.io", listOf("aggregator", "swap", "defi")),
        PopularSite("dexscreener.com", "DEX Screener Live Charts", "https://dexscreener.com", listOf("charts", "tokens", "pairs")),
        PopularSite("dune.com", "Dune Analytics", "https://dune.com", listOf("dashboards", "crypto", "sql")),
        PopularSite("chainlist.org", "ChainList EVM Networks", "https://chainlist.org", listOf("rpc", "chainid", "network", "evm")),
        PopularSite("polygonscan.com", "PolygonScan Explorer", "https://polygonscan.com", listOf("matic", "polygon", "explorer")),
        PopularSite("bscscan.com", "BscScan Binance Explorer", "https://bscscan.com", listOf("bnb", "bsc", "explorer")),
        PopularSite("solscan.io", "Solscan Solana Explorer", "https://solscan.io", listOf("solana", "sol", "explorer")),
        PopularSite("metamask.io", "MetaMask Web3 Wallet", "https://metamask.io", listOf("wallet", "extension", "eth")),
        PopularSite("phantom.app", "Phantom Solana & Multichain Wallet", "https://phantom.app", listOf("wallet", "solana")),
        PopularSite("lido.fi", "Lido Liquid Staking", "https://stake.lido.fi", listOf("staking", "steth", "eth")),
        PopularSite("compound.finance", "Compound Lending Protocol", "https://compound.finance", listOf("lending", "defi")),
        PopularSite("base.org", "Base Network L2", "https://base.org", listOf("coinbase", "l2", "base")),
        PopularSite("arbitrum.io", "Arbitrum One L2", "https://arbitrum.io", listOf("arb", "l2", "layer2")),
        PopularSite("optimism.io", "Optimism OP Mainnet", "https://optimism.io", listOf("op", "superchain", "layer2")),
        PopularSite("zapper.xyz", "Zapper Web3 Asset Tracker", "https://zapper.xyz", listOf("portfolio", "nft", "defi")),
        PopularSite("zerion.io", "Zerion Smart Wallet & Tracker", "https://zerion.io", listOf("portfolio", "wallet", "defi")),

        // Top Global Sites
        PopularSite("google.com", "Google Search", "https://www.google.com", listOf("search", "google", "web")),
        PopularSite("youtube.com", "YouTube", "https://www.youtube.com", listOf("videos", "music", "stream")),
        PopularSite("github.com", "GitHub", "https://github.com", listOf("code", "git", "repo", "developer")),
        PopularSite("reddit.com", "Reddit", "https://www.reddit.com", listOf("forum", "community", "posts")),
        PopularSite("x.com", "X (formerly Twitter)", "https://x.com", listOf("twitter", "tweets", "social")),
        PopularSite("wikipedia.org", "Wikipedia", "https://wikipedia.org", listOf("wiki", "encyclopedia", "info")),
        PopularSite("duckduckgo.com", "DuckDuckGo Privacy Search", "https://duckduckgo.com", listOf("privacy", "search")),
        PopularSite("chatgpt.com", "ChatGPT AI", "https://chatgpt.com", listOf("openai", "ai", "chat", "llm")),
        PopularSite("claude.ai", "Claude AI", "https://claude.ai", listOf("anthropic", "ai", "chat")),
        PopularSite("stackoverflow.com", "Stack Overflow", "https://stackoverflow.com", listOf("code", "questions", "programming")),
        PopularSite("amazon.com", "Amazon", "https://www.amazon.com", listOf("shopping", "store")),
        PopularSite("netflix.com", "Netflix", "https://www.netflix.com", listOf("movies", "shows", "stream")),
        PopularSite("twitch.tv", "Twitch", "https://www.twitch.tv", listOf("live", "stream", "gaming")),
        PopularSite("medium.com", "Medium", "https://medium.com", listOf("articles", "blog", "reading"))
    )

    /**
     * Get suggestions for the current search/address query.
     */
    suspend fun getSuggestions(
        query: String,
        isPrivate: Boolean = false,
        searchEngine: SearchEngine = SearchEngine.GOOGLE,
        limit: Int = 8
    ): List<SearchSuggestion> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        val results = mutableListOf<SearchSuggestion>()
        val seenKeys = mutableSetOf<String>()

        fun addIfUnique(suggestion: SearchSuggestion): Boolean {
            val key = suggestion.url?.lowercase()?.removeSuffix("/") ?: suggestion.text.lowercase()
            if (seenKeys.add(key)) {
                results.add(suggestion)
                return true
            }
            return false
        }

        // Empty query: Show recent history items & top popular shortcuts
        if (trimmed.isEmpty()) {
            if (!isPrivate) {
                val recentHistory = try {
                    database.historyDao().searchHistory("", 4)
                } catch (_: Exception) {
                    emptyList()
                }
                recentHistory.forEach { item ->
                    addIfUnique(
                        SearchSuggestion(
                            id = "hist_${item.id}",
                            text = item.title.ifBlank { item.url },
                            title = item.title.takeIf { it.isNotBlank() },
                            url = item.url,
                            type = SuggestionType.HISTORY,
                            relevance = 80,
                            timestamp = item.visitedAt
                        )
                    )
                }
            }

            // Bookmarks
            val bookmarks = try {
                database.bookmarkDao().searchBookmarks("", 4)
            } catch (_: Exception) {
                emptyList()
            }
            bookmarks.forEach { item ->
                addIfUnique(
                    SearchSuggestion(
                        id = "bm_${item.id}",
                        text = item.title.ifBlank { item.url },
                        title = item.title.takeIf { it.isNotBlank() },
                        url = item.url,
                        type = SuggestionType.BOOKMARK,
                        relevance = 90
                    )
                )
            }

            // Top popular items
            popularDirectory.take(4).forEach { site ->
                addIfUnique(
                    SearchSuggestion(
                        id = "pop_${site.domain}",
                        text = site.domain,
                        title = site.title,
                        url = site.url,
                        type = SuggestionType.POPULAR,
                        relevance = 60
                    )
                )
            }
            return@withContext results.take(limit)
        }

        val lowerQuery = trimmed.lowercase()

        // 1. Direct URL Action (if query looks like a full URL or domain with extension)
        val looksLikeUrl = lowerQuery.startsWith("http://") ||
                lowerQuery.startsWith("https://") ||
                (lowerQuery.contains(".") && !lowerQuery.contains(" ") && lowerQuery.length > 3)

        if (looksLikeUrl) {
            val fullUrl = if (lowerQuery.startsWith("http://") || lowerQuery.startsWith("https://")) {
                trimmed
            } else {
                "https://$trimmed"
            }
            addIfUnique(
                SearchSuggestion(
                    id = "direct_url",
                    text = fullUrl,
                    title = "Open website",
                    url = fullUrl,
                    type = SuggestionType.DIRECT_URL,
                    relevance = 100
                )
            )
        }

        // 2. Exact / Prefix Matches from Popular Web3 & Global Directory
        popularDirectory.forEach { site ->
            val domain = site.domain.lowercase()
            val matchesDomainPrefix = domain.startsWith(lowerQuery) || domain.removePrefix("www.").startsWith(lowerQuery)
            val matchesTag = site.tags.any { it.startsWith(lowerQuery) }
            val matchesTitle = site.title.lowercase().contains(lowerQuery)

            if (matchesDomainPrefix) {
                addIfUnique(
                    SearchSuggestion(
                        id = "pop_${site.domain}",
                        text = site.domain,
                        title = site.title,
                        url = site.url,
                        type = SuggestionType.POPULAR,
                        relevance = if (domain == lowerQuery) 110 else 95
                    )
                )
            } else if (matchesTag || matchesTitle) {
                addIfUnique(
                    SearchSuggestion(
                        id = "pop_${site.domain}",
                        text = site.domain,
                        title = site.title,
                        url = site.url,
                        type = SuggestionType.POPULAR,
                        relevance = 75
                    )
                )
            }
        }

        // 3. User Bookmarks Matching Query
        try {
            val matchedBookmarks = database.bookmarkDao().searchBookmarks(lowerQuery, 5)
            matchedBookmarks.forEach { b ->
                addIfUnique(
                    SearchSuggestion(
                        id = "bm_${b.id}",
                        text = b.title.ifBlank { b.url },
                        title = b.title,
                        url = b.url,
                        type = SuggestionType.BOOKMARK,
                        relevance = 90
                    )
                )
            }
        } catch (_: Exception) {}

        // 4. User History Matching Query (only in non-private mode)
        if (!isPrivate) {
            try {
                val matchedHistory = database.historyDao().searchHistory(lowerQuery, 5)
                matchedHistory.forEach { h ->
                    addIfUnique(
                        SearchSuggestion(
                            id = "hist_${h.id}",
                            text = h.title.ifBlank { h.url },
                            title = h.title,
                            url = h.url,
                            type = SuggestionType.HISTORY,
                            relevance = 85,
                            timestamp = h.visitedAt
                        )
                    )
                }
            } catch (_: Exception) {}
        }

        // 5. Live Search Engine Query Suggestions (Google Suggest API with in-memory caching)
        if (trimmed.isNotBlank() && !looksLikeUrl) {
            val liveSuggestions = fetchLiveSearchSuggestions(trimmed)
            liveSuggestions.forEach { suggestText ->
                if (!suggestText.equals(trimmed, ignoreCase = true)) {
                    addIfUnique(
                        SearchSuggestion(
                            id = "sug_${suggestText.hashCode()}",
                            text = suggestText,
                            title = null,
                            url = null,
                            type = SuggestionType.SEARCH_QUERY,
                            isSearch = true,
                            relevance = 70
                        )
                    )
                }
            }
        }

        // 6. Default "Search for '[query]' with [searchEngine.displayName]" Action Item
        val searchEngineName = searchEngine.displayName
        results.add(
            SearchSuggestion(
                id = "search_action",
                text = trimmed,
                title = "Search $searchEngineName for \"$trimmed\"",
                url = searchEngine.searchUrl + URLEncoder.encode(trimmed, "UTF-8"),
                type = SuggestionType.SEARCH_QUERY,
                isSearch = true,
                relevance = 50
            )
        )

        // Sort by relevance descending and take limit
        results.sortedByDescending { it.relevance }.take(limit)
    }

    /**
     * Fetch live query completion suggestions from search engine API with LRU cache.
     */
    private suspend fun fetchLiveSearchSuggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        val cached = searchSuggestCache.get(query)
        if (cached != null) {
            return@withContext cached
        }

        try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            // Google Suggest API (Firefox client format returns standard JSON array: ["query", ["s1", "s2", ...]])
            val url = "https://suggestqueries.google.com/complete/search?client=firefox&q=$encoded"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string()
                    if (!body.isNullOrBlank()) {
                        val jsonArray = JSONArray(body)
                        if (jsonArray.length() >= 2) {
                            val suggestionsArray = jsonArray.getJSONArray(1)
                            val list = mutableListOf<String>()
                            for (i in 0 until suggestionsArray.length()) {
                                val item = suggestionsArray.optString(i)
                                if (item.isNotBlank()) {
                                    list.add(item)
                                }
                            }
                            searchSuggestCache.put(query, list)
                            return@withContext list
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Fallback or network offline gracefully
        }
        emptyList()
    }
}
