package com.safar.browser.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.safar.browser.ui.MainBrowserViewModel

@Composable
fun BrowserBottomBar(
    viewModel: MainBrowserViewModel,
    onBackClicked: () -> Unit,
    onForwardClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    var menuExpanded by remember { mutableStateOf(false) }

    val navBarPadding = max(WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(), 16.dp)

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = navBarPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
            // Back Button
            IconButton(
                onClick = onBackClicked,
                enabled = activeTab?.canGoBack == true,
                modifier = Modifier.testTag("nav_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = if (activeTab?.canGoBack == true) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                )
            }

            // Forward Button
            IconButton(
                onClick = onForwardClicked,
                enabled = activeTab?.canGoForward == true,
                modifier = Modifier.testTag("nav_forward_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Forward",
                    tint = if (activeTab?.canGoForward == true) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                )
            }

            // Home Button
            IconButton(
                onClick = { viewModel.goHome() },
                modifier = Modifier.testTag("nav_home_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Home,
                    contentDescription = "Home",
                    tint = if (activeTab?.isHome == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }

            // Tabs Counter Button
            IconButton(
                onClick = { viewModel.setShowTabSwitcher(true) },
                modifier = Modifier.testTag("nav_tabs_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .border(
                            width = 1.5.dp,
                            color = MaterialTheme.colorScheme.onSurface,
                            shape = RoundedCornerShape(6.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${tabs.size.coerceAtMost(99)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // More Menu Button & Dropdown (Section 31 minimal menu)
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("nav_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Menu",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier.testTag("browser_dropdown_menu")
                ) {
                    DropdownMenuItem(
                        text = { Text("New Tab") },
                        onClick = {
                            menuExpanded = false
                            viewModel.createNewTab()
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Tab, contentDescription = null)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("New Private Tab") },
                        onClick = {
                            menuExpanded = false
                            viewModel.createNewTab(isPrivate = true)
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Lock, contentDescription = null)
                        }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Bookmarks") },
                        onClick = {
                            menuExpanded = false
                            viewModel.setShowBookmarksSheet(true)
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Bookmark, contentDescription = null)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Add Bookmark") },
                        onClick = {
                            menuExpanded = false
                            viewModel.toggleBookmarkCurrentPage()
                        },
                        leadingIcon = {
                            Icon(Icons.Default.BookmarkBorder, contentDescription = null)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("History") },
                        onClick = {
                            menuExpanded = false
                            viewModel.setShowHistorySheet(true)
                        },
                        leadingIcon = {
                            Icon(Icons.Default.History, contentDescription = null)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Downloads") },
                        onClick = {
                            menuExpanded = false
                            viewModel.setShowDownloadsSheet(true)
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Download, contentDescription = null)
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Desktop Site")
                                androidx.compose.material3.Checkbox(
                                    checked = activeTab?.isDesktopMode == true,
                                    onCheckedChange = {
                                        menuExpanded = false
                                        viewModel.toggleDesktopModeForCurrentTab()
                                    }
                                )
                            }
                        },
                        onClick = {
                            menuExpanded = false
                            viewModel.toggleDesktopModeForCurrentTab()
                        },
                        leadingIcon = {
                            Icon(Icons.Default.DesktopWindows, contentDescription = null)
                        }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Clear Browsing Data") },
                        onClick = {
                            menuExpanded = false
                            viewModel.setShowClearDataDialog(true)
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Delete, contentDescription = null)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Proxy Settings") },
                        onClick = {
                            menuExpanded = false
                            viewModel.setSection(1)
                        },
                        leadingIcon = {
                            Icon(Icons.Default.VpnKey, contentDescription = null)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Settings") },
                        onClick = {
                            menuExpanded = false
                            viewModel.setSection(2)
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Settings, contentDescription = null)
                        }
                    )
                }
            }
        }
    }
}
}
