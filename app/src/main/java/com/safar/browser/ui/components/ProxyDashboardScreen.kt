package com.safar.browser.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.safar.browser.data.model.ProxyProfile
import com.safar.browser.data.model.ProxyStatus
import com.safar.browser.data.model.ProxyType
import com.safar.browser.ui.MainBrowserViewModel
import com.safar.browser.ui.theme.StatusConnected
import com.safar.browser.ui.theme.StatusConnecting
import com.safar.browser.ui.theme.StatusDirect
import com.safar.browser.ui.theme.StatusError

@Composable
fun ProxyDashboardScreen(
    viewModel: MainBrowserViewModel,
    modifier: Modifier = Modifier
) {
    val savedProxies by viewModel.savedProxies.collectAsStateWithLifecycle()
    val activeProxy by viewModel.activeProxyProfile.collectAsStateWithLifecycle()
    val proxyStatus by viewModel.proxyStatus.collectAsStateWithLifecycle()
    val proxyLatency by viewModel.proxyLatency.collectAsStateWithLifecycle()
    val proxyPublicIp by viewModel.proxyPublicIp.collectAsStateWithLifecycle()
    val proxyError by viewModel.proxyError.collectAsStateWithLifecycle()

    val settings by viewModel.settings.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Proxy Management",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Configure SOCKS5, HTTP, and HTTPS routing",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedButton(
                    onClick = { viewModel.openImportDialog() },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("import_proxy_button")
                ) {
                    Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Import", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // Section 1: CURRENT CONNECTION Card
        item {
            Text(
                text = "CURRENT CONNECTION & ROUTING",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(6.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("current_connection_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = when (proxyStatus) {
                        ProxyStatus.CONNECTED -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                        ProxyStatus.ERROR -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
                        else -> MaterialTheme.colorScheme.surface
                    }
                ),
                border = CardDefaults.outlinedCardBorder()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    // Status row with Master Switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val dotColor = when (proxyStatus) {
                                ProxyStatus.CONNECTED -> StatusConnected
                                ProxyStatus.CONNECTING -> StatusConnecting
                                ProxyStatus.ERROR -> StatusError
                                ProxyStatus.DIRECT -> StatusDirect
                            }
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = when (proxyStatus) {
                                        ProxyStatus.CONNECTED -> "Proxy Mode (ON)"
                                        ProxyStatus.CONNECTING -> "Connecting Proxy..."
                                        ProxyStatus.ERROR -> "Proxy Error"
                                        ProxyStatus.DIRECT -> "Normal Mode (Direct + DoH)"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (proxyStatus == ProxyStatus.DIRECT && settings.enableDoh) {
                                    Text(
                                        text = "Encrypted DNS: ${settings.dohProvider.displayName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        if (proxyStatus == ProxyStatus.CONNECTING) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Switch(
                                checked = proxyStatus == ProxyStatus.CONNECTED,
                                onCheckedChange = { viewModel.toggleProxyMaster(it) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (proxyStatus == ProxyStatus.CONNECTED && activeProxy != null) {
                        val active = activeProxy!!
                        Text(
                            text = active.name,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = active.type.name,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (proxyLatency > 0) {
                                Text(
                                    text = "${proxyLatency} ms",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = StatusConnected
                                )
                            }
                        }

                        if (proxyPublicIp.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Public IP: $proxyPublicIp",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { viewModel.promptDisconnect() },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("disconnect_proxy_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Turn Proxy OFF")
                            }

                            OutlinedButton(
                                onClick = { viewModel.testProxyConnection(active) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("test_current_proxy_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Test Ping")
                            }
                        }
                    } else if (proxyStatus == ProxyStatus.ERROR) {
                        Text(
                            text = proxyError ?: "Unable to connect to this proxy. Check host, port, credentials, or server availability.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { activeProxy?.let { viewModel.connectProxy(it) } },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Try Again")
                            }
                            OutlinedButton(
                                onClick = { viewModel.confirmDisconnectProxy() },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Use Direct")
                            }
                        }
                    } else {
                        // Direct connection / Normal Mode
                        Text(
                            text = "Normal Mode: Browser is connected directly to internet with Encrypted DNS (${settings.dohProvider.displayName}) active. ISP DNS spoofing is blocked.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        if (savedProxies.isNotEmpty()) {
                            Button(
                                onClick = { viewModel.toggleProxyMaster(true) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Turn Proxy ON")
                            }
                        } else {
                            OutlinedButton(
                                onClick = { viewModel.openAddProxySheet() },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Proxy Profile")
                            }
                        }
                    }
                }
            }
        }

        // Section 2: SAVED PROXIES List
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SAVED PROXIES (${savedProxies.size})",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                TextButton(
                    onClick = { viewModel.openAddProxySheet() },
                    modifier = Modifier.testTag("add_proxy_header_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("+ Add Proxy", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (savedProxies.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.VpnKey,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No saved proxies",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = "Add a SOCKS5, HTTP, or HTTPS proxy profile to start secure Web3 browsing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = { viewModel.openAddProxySheet() },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Add Proxy")
                        }
                    }
                }
            }
        } else {
            items(savedProxies, key = { it.id }) { proxy ->
                val isCurrentActive = activeProxy?.id == proxy.id && proxyStatus == ProxyStatus.CONNECTED

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("saved_proxy_card_${proxy.id}"),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isCurrentActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface
                    ),
                    border = if (isCurrentActive) CardDefaults.outlinedCardBorder().copy(
                        brush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary)
                    ) else CardDefaults.outlinedCardBorder()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = proxy.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isCurrentActive) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(StatusConnected.copy(alpha = 0.2f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "ACTIVE",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 9.sp
                                                ),
                                                color = StatusConnected
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${proxy.type.name} • ${proxy.host}:${proxy.port}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (proxy.locationLabel.isNotBlank()) {
                                    Text(
                                        text = proxy.locationLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            // Actions
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { viewModel.openEditProxySheet(proxy) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit Proxy",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isCurrentActive) {
                                OutlinedButton(
                                    onClick = { viewModel.promptDisconnect() },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Disconnect", color = MaterialTheme.colorScheme.error)
                                }
                            } else {
                                Button(
                                    onClick = { viewModel.requestSwitchProxy(proxy) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("connect_proxy_btn_${proxy.id}"),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(if (proxyStatus == ProxyStatus.CONNECTED) "Switch" else "Connect")
                                }
                            }

                            OutlinedButton(
                                onClick = { viewModel.testProxyConnection(proxy) },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Test")
                            }
                        }
                    }
                }
            }
        }

        // Bottom Add Proxy Big Button
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { viewModel.openAddProxySheet() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("add_proxy_bottom_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("+ Add Proxy Profile", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
            }
        }
    }
}
