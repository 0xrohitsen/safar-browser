package com.safar.browser.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safar.browser.data.model.LinkContextMenuData
import com.safar.browser.ui.MainBrowserViewModel
import com.safar.browser.ui.theme.StatusConnected
import com.safar.browser.ui.theme.StatusPrivate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinkContextMenuSheet(
    data: LinkContextMenuData,
    viewModel: MainBrowserViewModel,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val cleanUrl = remember(data.url) { viewModel.cleanUrl(data.url) }
    val hasTracking = remember(data.url, cleanUrl) { data.url != cleanUrl }
    val displayHost = remember(data.url) {
        try {
            android.net.Uri.parse(data.url).host ?: data.url
        } catch (e: Exception) {
            data.url
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier.testTag("link_context_menu_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header: URL Preview Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp)),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (data.isImage) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.primaryContainer
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (data.isImage) Icons.Default.Image else Icons.Default.Language,
                                contentDescription = null,
                                tint = if (data.isImage) MaterialTheme.colorScheme.onSecondaryContainer
                                else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = data.title?.takeIf { it.isNotBlank() } ?: displayHost,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = data.url,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (hasTracking) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(StatusConnected.copy(alpha = 0.12f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = StatusConnected,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Tracking & UTM parameters detected",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = StatusConnected
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action Items
            MenuActionRow(
                icon = Icons.AutoMirrored.Filled.OpenInNew,
                title = "Open in New Tab",
                subtitle = "Open link in a new foreground tab",
                iconTint = MaterialTheme.colorScheme.primary,
                onClick = { viewModel.openLinkInNewTab(data.url, isPrivate = false, inBackground = false) }
            )

            MenuActionRow(
                icon = Icons.Default.Tab,
                title = "Open in Background Tab",
                subtitle = "Open in background without leaving this page",
                iconTint = MaterialTheme.colorScheme.secondary,
                onClick = { viewModel.openLinkInNewTab(data.url, isPrivate = false, inBackground = true) }
            )

            MenuActionRow(
                icon = Icons.Default.Lock,
                title = "Open in Private Tab",
                subtitle = "Open link in an isolated private tab",
                iconTint = StatusPrivate,
                onClick = { viewModel.openLinkInNewTab(data.url, isPrivate = true, inBackground = false) }
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            MenuActionRow(
                icon = Icons.Default.ContentCopy,
                title = "Copy Link Address",
                subtitle = "Copy standard link to clipboard",
                iconTint = MaterialTheme.colorScheme.onSurface,
                onClick = { viewModel.copyLinkToClipboard(context, data.url) }
            )

            MenuActionRow(
                icon = Icons.Default.CleaningServices,
                title = "Copy Clean Link",
                subtitle = if (hasTracking) "Copy URL with tracking & UTM tags stripped" else "Copy stripped clean URL",
                iconTint = StatusConnected,
                badge = if (hasTracking) "Recommended" else null,
                onClick = { viewModel.copyCleanLinkToClipboard(context, data.url) }
            )

            MenuActionRow(
                icon = Icons.Default.Share,
                title = "Share Link",
                subtitle = "Share link via other apps",
                iconTint = MaterialTheme.colorScheme.tertiary,
                onClick = { viewModel.shareLink(context, data.url) }
            )

            if (data.url.startsWith("http://") || data.url.startsWith("https://")) {
                MenuActionRow(
                    icon = Icons.Default.Download,
                    title = "Download Link Target",
                    subtitle = "Save file or target resource",
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = {
                        val fileName = data.url.substringAfterLast("/").takeIf { it.isNotBlank() && it.contains(".") } ?: "download"
                        viewModel.requestDownloadConfirmation(
                            com.safar.browser.ui.PendingDownload(
                                url = data.url,
                                fileName = fileName,
                                userAgent = "SafarBrowser/1.0",
                                contentDisposition = null,
                                mimeType = "application/octet-stream",
                                contentLength = -1L
                            )
                        )
                        viewModel.dismissLinkContextMenu()
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun MenuActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color,
    badge: String? = null,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                    if (badge != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(iconTint.copy(alpha = 0.2f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = iconTint
                            )
                        }
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
