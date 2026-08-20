package com.safar.browser.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.safar.browser.data.model.HistoryItem
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history_items WHERE isPrivate = 0 ORDER BY visitedAt DESC")
    fun getAllHistory(): Flow<List<HistoryItem>>

    @Query("SELECT * FROM history_items WHERE isPrivate = 0 ORDER BY visitedAt DESC LIMIT :limit")
    fun getRecentHistory(limit: Int): Flow<List<HistoryItem>>

    @Query("SELECT * FROM history_items WHERE isPrivate = 0 AND (url LIKE '%' || :query || '%' OR title LIKE '%' || :query || '%') ORDER BY visitedAt DESC LIMIT :limit")
    suspend fun searchHistory(query: String, limit: Int = 10): List<HistoryItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(item: HistoryItem): Long

    @Query("DELETE FROM history_items WHERE id = :id")
    suspend fun deleteHistoryById(id: Long)

    @Query("DELETE FROM history_items")
    suspend fun clearAllHistory()
}
