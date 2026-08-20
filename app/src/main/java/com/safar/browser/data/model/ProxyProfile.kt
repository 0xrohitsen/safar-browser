package com.safar.browser.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ProxyType {
    SOCKS5,
    HTTP,
    HTTPS
}

enum class ProxyStatus {
    DIRECT,
    CONNECTING,
    CONNECTED,
    ERROR
}

@Entity(tableName = "proxy_profiles")
data class ProxyProfile(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val type: ProxyType,
    val host: String,
    val port: Int,
    val username: String = "",
    val encryptedPassword: String = "",
    val notes: String = "",
    val locationLabel: String = "",
    val lastLatencyMs: Long = -1,
    val lastPublicIp: String = "",
    val lastStatus: ProxyStatus = ProxyStatus.DIRECT,
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
