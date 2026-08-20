package com.safar.browser.ui.components

import android.app.role.RoleManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.VpnLock
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.safar.browser.data.model.BrowserSettings
import com.safar.browser.data.model.DnsMode
import com.safar.browser.data.model.DohProvider
import com.safar.browser.data.model.SearchEngine
import com.safar.browser.ui.MainBrowserViewModel

@Composable
fun SettingsScreen(
    viewModel: MainBrowserViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var searchEngineDropdownOpen by remember { mutableStateOf(false) }
    var dnsModeDropdownOpen by remember { mutableStateOf(false) }
    var dohDropdownOpen by remember { mutableStateOf(false) }
    var showCustomDohDialog by remember { mutableStateOf(false) }
    var customDohInput by remember { mutableStateOf(settings.customDohUrl) }
    var themeDropdownOpen by remember { mutableStateOf(false) }

    // Official Android Default Browser Role Manager & Launcher
    val roleManager = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.getSystemService(RoleManager::class.java)
        } else null
    }

    val defaultBrowserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && roleManager?.isRoleHeld(RoleManager.ROLE_BROWSER) == true) {
            viewModel.showSnackbar("Safar Browser set as Default Browser! 🌐")
        }
    }

    fun requestDefaultBrowser() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && roleManager != null) {
            if (roleManager.isRoleAvailable(RoleManager.ROLE_BROWSER)) {
                if (!roleManager.isRoleHeld(RoleManager.ROLE_BROWSER)) {
                    val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_BROWSER)
                    defaultBrowserLauncher.launch(intent)
                    return
                } else {
                    viewModel.showSnackbar("Safar Browser is already your default browser! 🎉")
                    return
                }
            }
        }

        // Fallback for Android 9 and lower: Open Default Apps Settings or App Details
        try {
            val intent = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Exception) {
                viewModel.showSnackbar("Please select Safar Browser as default browser in Android Settings.")
            }
        }
    }

    val isDefaultBrowser = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && roleManager != null) {
            roleManager.isRoleHeld(RoleManager.ROLE_BROWSER)
        } else false
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header
        item {
            Column {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Browser preferences, Web3 wallet guards, and proxy defaults",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Set as Default Browser Banner Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { requestDefaultBrowser() }
                    .testTag("set_default_browser_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isDefaultBrowser) Icons.Default.CheckCircle else Icons.Default.Language,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Set as Default Browser",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Open web links from Telegram, WhatsApp, Gmail & other apps in Safar Browser",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = { requestDefaultBrowser() },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text(
                            text = if (isDefaultBrowser) "Default ✓" else "Set",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        // Section 1: General Search & Browsing
        item {
            SettingsCategoryHeader("APPEARANCE & BROWSING")
            Spacer(modifier = Modifier.height(6.dp))
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = CardDefaults.outlinedCardBorder()
            ) {
                Column {
                    // Set as Default Browser Row inside list
                    SettingsClickableRow(
                        icon = Icons.Default.Language,
                        title = "Default Browser",
                        subtitle = if (isDefaultBrowser) "Safar Browser is your default browser ✓" else "Tap to set as device default browser",
                        onClick = { requestDefaultBrowser() }
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    // Theme Mode
                    Box {
                        SettingsClickableRow(
                            icon = Icons.Default.Palette,
                            title = "Theme Mode",
                            subtitle = when (settings.themeMode) {
                                "dark" -> "Dark Theme"
                                "light" -> "Light Theme"
                                else -> "System Default (Auto)"
                            },
                            onClick = { themeDropdownOpen = true }
                        )

                        DropdownMenu(
                            expanded = themeDropdownOpen,
                            onDismissRequest = { themeDropdownOpen = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("System Default (Auto)") },
                                onClick = {
                                    viewModel.updateSettings(settings.copy(themeMode = "system"))
                                    themeDropdownOpen = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Light Theme") },
                                onClick = {
                                    viewModel.updateSettings(settings.copy(themeMode = "light"))
                                    themeDropdownOpen = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Dark Theme") },
                                onClick = {
                                    viewModel.updateSettings(settings.copy(themeMode = "dark"))
                                    themeDropdownOpen = false
                                }
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    // Theme Accent Color Swatches (5 Color Themes)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = "Theme Accent Color",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = "Select your browser accent color",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val colorOptions = listOf(
                                Triple("blue", "Sapphire Blue", Color(0xFF3B82F6)),
                                Triple("emerald", "Emerald Green", Color(0xFF10B981)),
                                Triple("violet", "Royal Violet", Color(0xFF8B5CF6)),
                                Triple("crimson", "Crimson Ruby", Color(0xFFEF4444)),
                                Triple("amber", "Sunset Amber", Color(0xFFF59E0B))
                            )
                            colorOptions.forEach { (code, label, color) ->
                                val isSelected = settings.themeAccent == code
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clickable {
                                            viewModel.updateSettings(settings.copy(themeAccent = code))
                                        }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                            .border(
                                                width = if (isSelected) 3.dp else 0.dp,
                                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                                shape = CircleShape
                                            )
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = label.split(" ").first(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    // Search Engine
                    Box {
                        SettingsClickableRow(
                            icon = Icons.Default.Search,
                            title = "Default Search Engine",
                            subtitle = settings.searchEngine.displayName,
                            onClick = { searchEngineDropdownOpen = true }
                        )

                        DropdownMenu(
                            expanded = searchEngineDropdownOpen,
                            onDismissRequest = { searchEngineDropdownOpen = false }
                        ) {
                            SearchEngine.entries.forEach { engine ->
                                DropdownMenuItem(
                                    text = { Text(engine.displayName) },
                                    onClick = {
                                        viewModel.updateSettings(settings.copy(searchEngine = engine))
                                        searchEngineDropdownOpen = false
                                    }
                                )
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    // Desktop Mode by Default Switch
                    SettingsSwitchRow(
                        icon = Icons.Default.DesktopWindows,
                        title = "Desktop Site by Default",
                        subtitle = "Request desktop version of websites (default is Mobile)",
                        checked = settings.defaultDesktopMode,
                        onCheckedChange = { viewModel.updateSettings(settings.copy(defaultDesktopMode = it)) }
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    // Webpage Zoom Controls Switch
                    SettingsSwitchRow(
                        icon = Icons.Default.ZoomIn,
                        title = "Webpage Zoom & Scaling",
                        subtitle = "Enable multi-touch pinch-to-zoom on all webpages",
                        checked = settings.enableZoom,
                        onCheckedChange = { viewModel.updateSettings(settings.copy(enableZoom = it)) }
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    // Clear Browsing Data Row
                    SettingsClickableRow(
                        icon = Icons.Default.Delete,
                        title = "Clear Browsing Data",
                        subtitle = "History, cache, cookies, local storage",
                        onClick = { viewModel.setShowClearDataDialog(true) }
                    )
                }
            }
        }

        // Section 2: Ad, Tracker & Popup Shield
        item {
            SettingsCategoryHeader("AD BLOCKER & POPUP SHIELD")
            Spacer(modifier = Modifier.height(6.dp))
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = CardDefaults.outlinedCardBorder()
            ) {
                Column {
                    // Shield summary badge
                    val blockedCount by viewModel.adsBlockedCount.collectAsStateWithLifecycle()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Shield Active",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "$blockedCount ads & popups blocked",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    // Block Ads & Banners
                    SettingsSwitchRow(
                        icon = Icons.Default.Security,
                        title = "Block Ads & Video Banners",
                        subtitle = "Intercepts ad networks, banner scripts, and video commercials",
                        checked = settings.blockAds,
                        onCheckedChange = { viewModel.updateSettings(settings.copy(blockAds = it)) }
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    // Block Pop-ups & Redirects
                    SettingsSwitchRow(
                        icon = Icons.Default.Lock,
                        title = "Block Pop-ups & Redirects",
                        subtitle = "Prevents spam pop-ups, pop-unders, and automatic new tab spam",
                        checked = settings.blockPopups,
                        onCheckedChange = { viewModel.updateSettings(settings.copy(blockPopups = it)) }
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    // Block Trackers & Telemetry
                    SettingsSwitchRow(
                        icon = Icons.Default.Security,
                        title = "Block Trackers & Analytics",
                        subtitle = "Stops third-party user tracking, telemetry, and tracking pixels",
                        checked = settings.blockTrackers,
                        onCheckedChange = { viewModel.updateSettings(settings.copy(blockTrackers = it)) }
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    // Cosmetic Ad Cleaner
                    SettingsSwitchRow(
                        icon = Icons.Default.Palette,
                        title = "Cosmetic Banner Cleaner",
                        subtitle = "Removes empty ad spaces and collapses banner placeholders on web pages",
                        checked = settings.cosmeticAdFilter,
                        onCheckedChange = { viewModel.updateSettings(settings.copy(cosmeticAdFilter = it)) }
                    )
                }
            }
        }

        // Section 3: Web3 Wallet & External App Protection
        item {
            SettingsCategoryHeader("WEB3 & EXTERNAL APPS")
            Spacer(modifier = Modifier.height(6.dp))
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = CardDefaults.outlinedCardBorder()
            ) {
                Column {
                    SettingsSwitchRow(
                        icon = Icons.Default.AccountBalanceWallet,
                        title = "Ask Before Opening Wallet",
                        subtitle = "Show confirmation sheet when dApps request MetaMask or Rabby",
                        checked = settings.askBeforeExternalWallet,
                        onCheckedChange = { viewModel.updateSettings(settings.copy(askBeforeExternalWallet = it)) }
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    SettingsSwitchRow(
                        icon = Icons.Default.Security,
                        title = "External Browser Protection",
                        subtitle = "Confirm before allowing links to open other browser apps",
                        checked = settings.askBeforeExternalApp,
                        onCheckedChange = { viewModel.updateSettings(settings.copy(askBeforeExternalApp = it)) }
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    SettingsSwitchRow(
                        icon = Icons.Default.Lock,
                        title = "Auto-Return to Browser",
                        subtitle = "Seamlessly restore dApp tab state after wallet signature",
                        checked = settings.autoReturnToBrowser,
                        onCheckedChange = { viewModel.updateSettings(settings.copy(autoReturnToBrowser = it)) }
                    )
                }
            }
        }

        // Section 4: Encrypted DNS (DoH) & DNS Leak Protection
        item {
            SettingsCategoryHeader("ENCRYPTED DNS (DoH) & PRIVACY")
            Spacer(modifier = Modifier.height(6.dp))
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = CardDefaults.outlinedCardBorder()
            ) {
                Column {
                    // Encrypted DNS (DoH) Switch
                    SettingsSwitchRow(
                        icon = Icons.Default.Dns,
                        title = "Encrypted DNS (DoH)",
                        subtitle = "Encrypt domain queries with DNS-over-HTTPS to prevent ISP monitoring",
                        checked = settings.enableDoh,
                        onCheckedChange = { viewModel.updateSettings(settings.copy(enableDoh = it)) }
                    )

                    if (settings.enableDoh) {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                        // DoH Provider Dropdown (Cloudflare, Google, Quad9, AdGuard, Custom)
                        Box {
                            SettingsClickableRow(
                                icon = Icons.Default.Shield,
                                title = "DoH DNS Provider",
                                subtitle = if (settings.dohProvider == DohProvider.CUSTOM) {
                                    if (settings.customDohUrl.isNotBlank()) "Custom: ${settings.customDohUrl}" else "Custom DoH (Tap to configure)"
                                } else {
                                    "${settings.dohProvider.displayName} - ${settings.dohProvider.description}"
                                },
                                onClick = { dohDropdownOpen = true }
                            )

                            DropdownMenu(
                                expanded = dohDropdownOpen,
                                onDismissRequest = { dohDropdownOpen = false }
                            ) {
                                DohProvider.entries.forEach { provider ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(
                                                    text = provider.displayName,
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                                )
                                                Text(
                                                    text = provider.description,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        },
                                        onClick = {
                                            dohDropdownOpen = false
                                            if (provider == DohProvider.CUSTOM) {
                                                customDohInput = settings.customDohUrl
                                                showCustomDohDialog = true
                                            } else {
                                                viewModel.updateSettings(settings.copy(dohProvider = provider))
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        // If Custom DoH is active, show button to edit URL
                        if (settings.dohProvider == DohProvider.CUSTOM) {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            SettingsClickableRow(
                                icon = Icons.Default.Edit,
                                title = "Edit Custom DoH URL",
                                subtitle = settings.customDohUrl.ifBlank { "https://your-doh-endpoint.com/dns-query" },
                                onClick = {
                                    customDohInput = settings.customDohUrl
                                    showCustomDohDialog = true
                                }
                            )
                        }

                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                        // DNS Leak Protection Switch
                        SettingsSwitchRow(
                            icon = Icons.Default.Security,
                            title = "DNS Leak Protection",
                            subtitle = "Enforce encrypted DNS resolution and prevent unencrypted ISP fallback",
                            checked = settings.enableDnsLeakProtection,
                            onCheckedChange = { viewModel.updateSettings(settings.copy(enableDnsLeakProtection = it)) }
                        )
                    }
                }
            }
        }

        // Section 5: Proxy Tunneling & Mode Controls
        item {
            SettingsCategoryHeader("PROXY TUNNELING & PROXY MODE")
            Spacer(modifier = Modifier.height(6.dp))
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = CardDefaults.outlinedCardBorder()
            ) {
                Column {
                    // Proxy Master Toggle Switch
                    SettingsSwitchRow(
                        icon = Icons.Default.VpnLock,
                        title = "Proxy Routing Mode",
                        subtitle = if (settings.isProxyActive) "Proxy ON: Browser traffic is encrypted and routed via proxy" else "Proxy OFF: Normal Mode (Direct Internet + DoH DNS)",
                        checked = settings.isProxyActive,
                        onCheckedChange = { viewModel.toggleProxyMaster(it) }
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    // Auto-Connect Default Proxy
                    SettingsSwitchRow(
                        icon = Icons.Default.VpnKey,
                        title = "Auto-Connect Default Proxy",
                        subtitle = "Automatically connect to default proxy profile on browser launch",
                        checked = settings.proxyAutoConnect,
                        onCheckedChange = { viewModel.updateSettings(settings.copy(proxyAutoConnect = it)) }
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                    // DNS Resolution Mode in Proxy
                    Box {
                        SettingsClickableRow(
                            icon = Icons.Default.Security,
                            title = "Proxy DNS Resolution",
                            subtitle = when (settings.dnsMode) {
                                DnsMode.REMOTE_PROXY -> "Remote DNS via Proxy (Zero Leak)"
                                DnsMode.LOCAL_FALLBACK -> "Local Fallback"
                            },
                            onClick = { dnsModeDropdownOpen = true }
                        )

                        DropdownMenu(
                            expanded = dnsModeDropdownOpen,
                            onDismissRequest = { dnsModeDropdownOpen = false }
                        ) {
                            DnsMode.entries.forEach { mode ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            when (mode) {
                                                DnsMode.REMOTE_PROXY -> "Remote DNS via Proxy (Zero Leak)"
                                                DnsMode.LOCAL_FALLBACK -> "Local Fallback"
                                            }
                                        )
                                    },
                                    onClick = {
                                        viewModel.updateSettings(settings.copy(dnsMode = mode))
                                        dnsModeDropdownOpen = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section 4: Privacy & Keystore Security
        item {
            SettingsCategoryHeader("SECURITY & HARDWARE KEYSTORE")
            Spacer(modifier = Modifier.height(6.dp))
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = CardDefaults.outlinedCardBorder()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Hardware Keystore Encryption",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Proxy passwords and sensitive credentials are encrypted using AES-256-GCM via AndroidKeyStore.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Section 5: About & Version
        item {
            SettingsCategoryHeader("ABOUT")
            Spacer(modifier = Modifier.height(6.dp))
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = CardDefaults.outlinedCardBorder()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Safar Browser",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Version 1.0.0 Premium (com.safar.browser)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Safar Browser — Premium, fast, and private Web3 browser with built-in proxy engine, dApp connectivity, and wallet security.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    // Custom DoH Endpoint URL Dialog
    if (showCustomDohDialog) {
        AlertDialog(
            onDismissRequest = { showCustomDohDialog = false },
            title = {
                Text("Custom DoH Endpoint", fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    Text(
                        "Enter your custom DNS-over-HTTPS endpoint URL (e.g. NextDNS, Pi-hole, AdGuard, ControlD):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = customDohInput,
                        onValueChange = { customDohInput = it },
                        label = { Text("DoH URL") },
                        placeholder = { Text("https://dns.nextdns.io/...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = customDohInput.trim()
                        if (trimmed.isNotBlank() && trimmed.startsWith("https://")) {
                            viewModel.updateSettings(
                                settings.copy(
                                    dohProvider = DohProvider.CUSTOM,
                                    customDohUrl = trimmed
                                )
                            )
                            showCustomDohDialog = false
                            viewModel.showSnackbar("Custom DoH DNS applied!")
                        } else {
                            viewModel.showSnackbar("Please enter a valid https:// DoH URL")
                        }
                    }
                ) {
                    Text("Save & Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDohDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsCategoryHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun SettingsSwitchRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun SettingsClickableRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp)
        )
    }
}
