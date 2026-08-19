package com.safar.browser.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "history_items")
data class HistoryItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val url: String,
    val title: String,
    val faviconUrl: String = "",
    val visitedAt: Long = System.currentTimeMillis(),
    val isPrivate: Boolean = false
)
