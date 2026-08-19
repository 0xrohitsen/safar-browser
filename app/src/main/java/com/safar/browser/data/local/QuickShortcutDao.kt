package com.safar.browser.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.safar.browser.data.model.QuickShortcut
import kotlinx.coroutines.flow.Flow

@Dao
interface QuickShortcutDao {
    @Query("SELECT * FROM quick_shortcuts ORDER BY orderIndex ASC, id ASC")
    fun getAllShortcuts(): Flow<List<QuickShortcut>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShortcut(shortcut: QuickShortcut): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(shortcuts: List<QuickShortcut>)

    @Update
    suspend fun updateShortcut(shortcut: QuickShortcut)

    @Delete
    suspend fun deleteShortcut(shortcut: QuickShortcut)

    @Query("DELETE FROM quick_shortcuts WHERE id = :id")
    suspend fun deleteShortcutById(id: Long)

    @Query("SELECT * FROM quick_shortcuts ORDER BY orderIndex ASC, id ASC")
    suspend fun getAllShortcutsList(): List<QuickShortcut>

    @Query("DELETE FROM quick_shortcuts")
    suspend fun clearAllShortcuts()

    @Query("SELECT COUNT(*) FROM quick_shortcuts")
    suspend fun getCount(): Int
}
