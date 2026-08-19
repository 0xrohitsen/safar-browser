package com.safar.browser

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.safar.browser.data.local.AppDatabase
import com.safar.browser.data.local.SearchSuggestionEngine
import com.safar.browser.data.model.Bookmark
import com.safar.browser.data.model.HistoryItem
import com.safar.browser.data.model.SearchEngine
import com.safar.browser.data.model.SuggestionType
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SearchSuggestionEngineTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var suggestionEngine: SearchSuggestionEngine

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        suggestionEngine = SearchSuggestionEngine(context, database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `test prefix matching for popular web domains`() = runBlocking {
        val results = suggestionEngine.getSuggestions(
            query = "uni",
            isPrivate = false,
            searchEngine = SearchEngine.GOOGLE
        )

        assertTrue("Should return suggestions for 'uni'", results.isNotEmpty())
        val topPopular = results.find { it.type == SuggestionType.POPULAR }
        assertNotNull("Should contain Uniswap in popular suggestions", topPopular)
        assertTrue(
            "Expected uniswap.org domain",
            topPopular?.text?.contains("uniswap.org") == true || topPopular?.url?.contains("uniswap.org") == true
        )
    }

    @Test
    fun `test direct URL formatting when typing a full domain`() = runBlocking {
        val results = suggestionEngine.getSuggestions(
            query = "mydefiportal.io",
            isPrivate = false,
            searchEngine = SearchEngine.GOOGLE
        )

        val directUrlSuggestion = results.find { it.type == SuggestionType.DIRECT_URL }
        assertNotNull("Should generate direct URL suggestion", directUrlSuggestion)
        assertEquals("https://mydefiportal.io", directUrlSuggestion?.url)
    }

    @Test
    fun `test matching bookmarks and history items`() = runBlocking {
        // Insert a test bookmark and history item
        database.bookmarkDao().insertBookmark(
            Bookmark(title = "Ethereum Foundation", url = "https://ethereum.org")
        )
        database.historyDao().insertHistory(
            HistoryItem(title = "Antigravity Dev Docs", url = "https://antigravity.google.com/docs")
        )

        val bookmarkResults = suggestionEngine.getSuggestions(
            query = "ethereum",
            isPrivate = false,
            searchEngine = SearchEngine.GOOGLE
        )
        val bookmarkFound = bookmarkResults.find { it.type == SuggestionType.BOOKMARK }
        assertNotNull("Should find bookmarked Ethereum page", bookmarkFound)
        assertEquals("https://ethereum.org", bookmarkFound?.url)

        val historyResults = suggestionEngine.getSuggestions(
            query = "antigravity",
            isPrivate = false,
            searchEngine = SearchEngine.GOOGLE
        )
        val historyFound = historyResults.find { it.type == SuggestionType.HISTORY }
        assertNotNull("Should find visited Antigravity history page", historyFound)
        assertEquals("https://antigravity.google.com/docs", historyFound?.url)
    }

    @Test
    fun `test private mode excludes browsing history`() = runBlocking {
        database.historyDao().insertHistory(
            HistoryItem(title = "Secret Project History", url = "https://secretproject.org")
        )

        val privateResults = suggestionEngine.getSuggestions(
            query = "secret",
            isPrivate = true,
            searchEngine = SearchEngine.GOOGLE
        )

        val historyInPrivate = privateResults.find { it.type == SuggestionType.HISTORY }
        assertEquals("Private mode must not return history items", null, historyInPrivate)
    }

    @Test
    fun `test empty query returns default quick items`() = runBlocking {
        val emptyQueryResults = suggestionEngine.getSuggestions(
            query = "",
            isPrivate = false,
            searchEngine = SearchEngine.GOOGLE
        )

        assertTrue("Empty query should return default popular/recent suggestions", emptyQueryResults.isNotEmpty())
    }
}
