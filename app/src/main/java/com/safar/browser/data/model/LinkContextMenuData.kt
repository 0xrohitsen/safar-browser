package com.safar.browser.data.model

data class LinkContextMenuData(
    val url: String,
    val title: String? = null,
    val isImage: Boolean = false,
    val srcUrl: String? = null
)
