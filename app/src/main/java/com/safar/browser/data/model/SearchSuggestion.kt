package com.safar.browser.data.model

enum class SuggestionType {
    HISTORY,
    BOOKMARK,
    POPULAR,
    SEARCH_QUERY,
    DIRECT_URL
}

data class SearchSuggestion(
    val id: String,
    val text: String,
    val title: String? = null,
    val url: String? = null,
    val type: SuggestionType,
    val isSearch: Boolean = false,
    val relevance: Int = 0,
    val timestamp: Long? = null
)
