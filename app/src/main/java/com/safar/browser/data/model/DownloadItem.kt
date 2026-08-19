package com.safar.browser.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "download_items")
data class DownloadItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val fileName: String,
    val url: String,
    val filePath: String = "",
    val fileSize: Long = 0L,
    val mimeType: String = "",
    val downloadedAt: Long = System.currentTimeMillis(),
    val isComplete: Boolean = false,
    val downloadManagerId: Long = -1L   // Android DownloadManager enqueue ID
)
