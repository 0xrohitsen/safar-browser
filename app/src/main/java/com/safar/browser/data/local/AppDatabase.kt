package com.safar.browser.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.safar.browser.data.model.Bookmark
import com.safar.browser.data.model.DownloadItem
import com.safar.browser.data.model.HistoryItem
import com.safar.browser.data.model.ProxyProfile
import com.safar.browser.data.model.ProxyType
import com.safar.browser.data.model.QuickShortcut
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        ProxyProfile::class,
        HistoryItem::class,
        Bookmark::class,
        DownloadItem::class,
        QuickShortcut::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun proxyDao(): ProxyDao
    abstract fun historyDao(): HistoryDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun downloadDao(): DownloadDao
    abstract fun quickShortcutDao(): QuickShortcutDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "proxyweb3_database.db"
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                val database = getDatabase(context)
                                
                                // Default Quick Access Shortcuts with official URLs
                                val defaultShortcuts = listOf(
                                    QuickShortcut(
                                        title = "Google",
                                        url = "https://www.google.com",
                                        category = "Search",
                                        colorHex = 0xFF4285F4,
                                        orderIndex = 0
                                    ),
                                    QuickShortcut(
                                        title = "CoinMarketCap",
                                        url = "https://coinmarketcap.com",
                                        category = "Market",
                                        colorHex = 0xFF3861FB,
                                        orderIndex = 1
                                    ),
                                    QuickShortcut(
                                        title = "Aave DeFi",
                                        url = "https://app.aave.com",
                                        category = "Lending",
                                        colorHex = 0xFFB6509E,
                                        orderIndex = 2
                                    ),
                                    QuickShortcut(
                                        title = "Uniswap",
                                        url = "https://app.uniswap.org",
                                        category = "DEX",
                                        colorHex = 0xFFFF007A,
                                        orderIndex = 3
                                    ),
                                    QuickShortcut(
                                        title = "OpenSea",
                                        url = "https://opensea.io",
                                        category = "NFTs",
                                        colorHex = 0xFF2081E2,
                                        orderIndex = 4
                                    ),
                                    QuickShortcut(
                                        title = "Etherscan",
                                        url = "https://etherscan.io",
                                        category = "Explorer",
                                        colorHex = 0xFF627EEA,
                                        orderIndex = 5
                                    ),
                                    QuickShortcut(
                                        title = "DeFiLlama",
                                        url = "https://defillama.com",
                                        category = "Analytics",
                                        colorHex = 0xFF00B4D8,
                                        orderIndex = 6
                                    ),
                                    QuickShortcut(
                                        title = "DuckDuckGo",
                                        url = "https://duckduckgo.com",
                                        category = "Privacy",
                                        colorHex = 0xFFDE5833,
                                        orderIndex = 7
                                    )
                                )
                                database.quickShortcutDao().insertAll(defaultShortcuts)

                                // Initial bookmarks
                                database.bookmarkDao().insertBookmark(Bookmark(title = "Google", url = "https://www.google.com"))
                                database.bookmarkDao().insertBookmark(Bookmark(title = "CoinMarketCap", url = "https://coinmarketcap.com"))
                                database.bookmarkDao().insertBookmark(Bookmark(title = "Aave DeFi", url = "https://app.aave.com"))
                                database.bookmarkDao().insertBookmark(Bookmark(title = "Uniswap", url = "https://app.uniswap.org"))
                                database.bookmarkDao().insertBookmark(Bookmark(title = "OpenSea", url = "https://opensea.io"))
                                database.bookmarkDao().insertBookmark(Bookmark(title = "Etherscan", url = "https://etherscan.io"))

                                // Default Proxy configuration
                                val encryptedPass = SecurityCryptoHelper.encrypt("t1snvpyrdygw")
                                database.proxyDao().insertProxy(
                                    ProxyProfile(
                                        name = "Webshare Default",
                                        type = ProxyType.HTTP,
                                        host = "31.59.20.176",
                                        port = 6754,
                                        username = "qhkenlcu",
                                        encryptedPassword = encryptedPass,
                                        locationLabel = "Webshare Node",
                                        isDefault = true,
                                        notes = "Default HTTP proxy (31.59.20.176:6754)"
                                    )
                                )
                            }
                        }
                    })
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
