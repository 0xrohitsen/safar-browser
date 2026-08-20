package com.safar.browser.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "quick_shortcuts")
data class QuickShortcut(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val url: String,
    val category: String = "Web",
    val colorHex: Long = 0xFF2563EB,
    val orderIndex: Int = 0
)
