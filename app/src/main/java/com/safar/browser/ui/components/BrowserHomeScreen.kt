package com.safar.browser.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.safar.browser.R
import com.safar.browser.data.model.ProxyStatus
import com.safar.browser.data.model.QuickShortcut
import com.safar.browser.ui.MainBrowserViewModel

private sealed class ShortcutGridItem {
    data class Shortcut(val data: QuickShortcut) : ShortcutGridItem()
    object AddButton : ShortcutGridItem()
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BrowserHomeScreen(
    viewModel: MainBrowserViewModel,
    modifier: Modifier = Modifier
) {
    val rawShortcuts by viewModel.quickShortcuts.collectAsStateWithLifecycle()
    val bookmarksList by viewModel.bookmarksList.collectAsStateWithLifecycle()

    // Combined unified list of shortcuts & bookmarks into a single list
    val combinedShortcuts = remember(rawShortcuts, bookmarksList) {
        val result = mutableListOf<QuickShortcut>()
        val seenUrls = mutableSetOf<String>()

        // 1. Add default/saved quick shortcuts
        rawShortcuts.forEach { item ->
            val norm = item.url.trim().lowercase().removeSuffix("/")
            if (seenUrls.add(norm)) {
                result.add(item)
            }
        }

        // 2. Add bookmarks directly into the same list
        bookmarksList.forEach { b ->
            val norm = b.url.trim().lowercase().removeSuffix("/")
            if (seenUrls.add(norm)) {
                val domain = try {
                    android.net.Uri.parse(b.url).host?.removePrefix("www.")?.takeIf { it.isNotBlank() } ?: b.url
                } catch (_: Exception) {
                    b.url
                }
                val displayTitle = b.title.ifBlank { domain }
                val colorIndex = (b.url.hashCode() and 0x7FFFFFFF) % shortcutColors.size
                result.add(
                    QuickShortcut(
                        id = -b.id, // Negative ID marks bookmark item
                        title = displayTitle,
                        url = b.url,
                        category = "Bookmark",
                        colorHex = shortcutColors[colorIndex]
                    )
                )
            }
        }
        result
    }

    val showShortcutDialog by viewModel.showShortcutDialog.collectAsStateWithLifecycle()
    val editingShortcut by viewModel.editingShortcut.collectAsStateWithLifecycle()

    val activeProxy by viewModel.activeProxyProfile.collectAsStateWithLifecycle()
    val proxyStatus by viewModel.proxyStatus.collectAsStateWithLifecycle()
    val proxyLatency by viewModel.proxyLatency.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val autocompleteSuggestions by viewModel.autocompleteSuggestions.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current

    var searchInput by remember { mutableStateOf("") }
    var bookmarkToDelete by remember { mutableStateOf<QuickShortcut?>(null) }

    LaunchedEffect(searchInput) {
        if (searchInput.isNotBlank()) {
            viewModel.updateAutocompleteQuery(searchInput, isPrivate = activeTab?.isPrivate == true)
        } else {
            viewModel.clearAutocomplete()
        }
    }

    if (showShortcutDialog) {
        AddEditShortcutDialog(
            shortcut = editingShortcut,
            onSave = { title, url, category, colorHex ->
                viewModel.saveShortcut(title, url, category, colorHex, editingShortcut?.id ?: 0L)
            },
            onDelete = if (editingShortcut != null) {
                { id -> viewModel.deleteShortcut(id) }
            } else null,
            onDismiss = { viewModel.closeShortcutDialog() }
        )
    }

    // Long press confirmation dialog for bookmark items
    bookmarkToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { bookmarkToDelete = null },
            title = {
                Text(
                    text = "Remove from Home?",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = "Remove \"${item.title}\" from your home shortcuts & bookmarks?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (item.id < 0) {
                            viewModel.deleteBookmark(-item.id)
                        } else {
                            viewModel.deleteShortcut(item.id)
                        }
                        bookmarkToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Remove", color = MaterialTheme.colorScheme.onError)
                }
            },
            dismissButton = {
                TextButton(onClick = { bookmarkToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Brand & Header
        item {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_chrome_browser_icon_1787100782617),
                    contentDescription = "Safar Browser Logo",
                    modifier = Modifier
                        .width(46.dp)
                        .height(46.dp)
                        .clip(CircleShape)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Safar Browser",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (activeTab?.isPrivate == true) "🔒 Incognito Private Session" else "Secure Web3 & Multi-Proxy Browser",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (activeTab?.isPrivate == true) com.safar.browser.ui.theme.StatusPrivate else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Proxy Status Pill
            Surface(
                onClick = { viewModel.setSection(1) },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_proxy_status_pill")
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val statusDotColor = when (proxyStatus) {
                        ProxyStatus.CONNECTED -> Color(0xFF22C55E)
                        ProxyStatus.CONNECTING -> Color(0xFFEAB308)
                        ProxyStatus.ERROR -> Color(0xFFEF4444)
                        ProxyStatus.DIRECT -> Color(0xFF94A3B8)
                    }

                    Box(
                        modifier = Modifier
                            .width(10.dp)
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(statusDotColor)
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Text(
                        text = if (proxyStatus == ProxyStatus.CONNECTED && activeProxy != null) {
                            "Proxy: ${activeProxy?.name} (${activeProxy?.host}:${activeProxy?.port})"
                        } else if (proxyStatus == ProxyStatus.CONNECTING) {
                            "Connecting to Proxy..."
                        } else {
                            "Proxy: Direct Connection (No proxy)"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (proxyLatency > 0 && proxyStatus == ProxyStatus.CONNECTED) {
                        Text(
                            text = "${proxyLatency}ms",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF22C55E),
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }

                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Manage ›",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Google Search / URL Input Field
            OutlinedTextField(
                value = searchInput,
                onValueChange = { searchInput = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_search_input"),
                placeholder = {
                    Text(
                        if (activeTab?.isPrivate == true) "🔒 Search privately or type URL..." else "Search Google or type URL...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = if (activeTab?.isPrivate == true) Icons.Default.Lock else Icons.Default.Search,
                        contentDescription = "Search Icon",
                        tint = if (activeTab?.isPrivate == true) com.safar.browser.ui.theme.StatusPrivate else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.width(22.dp).height(22.dp)
                    )
                },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (searchInput.isNotBlank()) {
                            IconButton(
                                onClick = { searchInput = "" },
                                modifier = Modifier.width(32.dp).height(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(18.dp).height(18.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    viewModel.navigateTo(searchInput)
                                },
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(36.dp)
                                    .testTag("home_search_submit_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Search",
                                    tint = if (activeTab?.isPrivate == true) com.safar.browser.ui.theme.StatusPrivate else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.width(20.dp).height(20.dp)
                                )
                            }
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = if (activeTab?.isPrivate == true) com.safar.browser.ui.theme.StatusPrivate else MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = if (activeTab?.isPrivate == true) com.safar.browser.ui.theme.StatusPrivate.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Go,
                    autoCorrect = if (activeTab?.isPrivate == true) false else true,
                    platformImeOptions = if (activeTab?.isPrivate == true) {
                        androidx.compose.ui.text.input.PlatformImeOptions(
                            privateImeOptions = "nm,com.google.android.inputmethod.latin.noMicrophoneKey=true,noLearning=true"
                        )
                    } else null
                ),
                keyboardActions = KeyboardActions(
                    onGo = {
                        if (searchInput.isNotBlank()) {
                            focusManager.clearFocus()
                            viewModel.clearAutocomplete()
                            viewModel.navigateTo(searchInput)
                        }
                    }
                )
            )

            // Smart Autocomplete Suggestions Dropdown for Home Search
            if (searchInput.isNotBlank() && autocompleteSuggestions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                SmartAutocompleteDropdown(
                    suggestions = autocompleteSuggestions,
                    onSelect = { suggestion ->
                        focusManager.clearFocus()
                        viewModel.clearAutocomplete()
                        viewModel.onSelectSuggestion(suggestion)
                    },
                    onFillQuery = { newQuery ->
                        searchInput = newQuery
                        viewModel.updateAutocompleteQuery(newQuery, isPrivate = activeTab?.isPrivate == true)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        // --- Single Unified Shortcuts & Bookmarks Grid (Clean 4-Column Favicon Icon Style) ---
        item {
            val gridItems: List<ShortcutGridItem> = combinedShortcuts.map { ShortcutGridItem.Shortcut(it) } + listOf(ShortcutGridItem.AddButton)
            val rows = gridItems.chunked(4)

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        rowItems.forEach { item ->
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                when (item) {
                                    is ShortcutGridItem.Shortcut -> {
                                        val shortcut = item.data
                                        ShortcutIconItem(
                                            shortcut = shortcut,
                                            onClick = { viewModel.navigateTo(shortcut.url) },
                                            onLongClick = {
                                                if (shortcut.id < 0) {
                                                    bookmarkToDelete = shortcut
                                                } else {
                                                    viewModel.openEditShortcutDialog(shortcut)
                                                }
                                            }
                                        )
                                    }
                                    is ShortcutGridItem.AddButton -> {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { viewModel.openAddShortcutDialog() }
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                                .testTag("add_shortcut_grid_button"),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(48.dp)
                                                    .height(48.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Add,
                                                    contentDescription = "Add shortcut",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.width(22.dp).height(22.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "Add",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Medium,
                                                    fontSize = 11.5.sp
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        repeat(4 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShortcutIconItem(
    shortcut: QuickShortcut,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeColor = Color(shortcut.colorHex)
    val context = LocalContext.current
    var isImageError by remember(shortcut.url) { mutableStateOf(false) }

    val faviconUrl = remember(shortcut.url) {
        val domain = try {
            val uri = android.net.Uri.parse(shortcut.url)
            uri.host?.removePrefix("www.")?.takeIf { it.isNotBlank() } ?: shortcut.url
        } catch (_: Exception) {
            shortcut.url
        }
        "https://www.google.com/s2/favicons?sz=128&domain_url=$domain"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .testTag("quick_access_${shortcut.title}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .width(48.dp)
                .height(48.dp)
                .clip(CircleShape)
                .background(badgeColor.copy(alpha = 0.16f))
                .border(1.dp, badgeColor.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (!isImageError) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(faviconUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = shortcut.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .width(26.dp)
                        .height(26.dp)
                        .clip(CircleShape),
                    onError = { isImageError = true }
                )
            }

            if (isImageError) {
                Text(
                    text = shortcut.title.take(1).uppercase().ifBlank { "W" },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    ),
                    color = badgeColor
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = shortcut.title,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 11.5.sp
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
