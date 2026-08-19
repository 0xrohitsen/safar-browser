package com.safar.browser.ui.components

import android.app.DownloadManager
import android.content.Context
import android.database.Cursor
import android.os.Environment
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.safar.browser.ui.MainBrowserViewModel
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ─── Download progress data ───────────────────────────────────────────────────
data class DownloadProgress(
    val status: Int,           // DownloadManager.STATUS_*
    val bytesDownloaded: Long,
    val bytesTotal: Long,
    val reason: Int = 0        // error reason if failed
)

// ─── File type emoji + color ──────────────────────────────────────────────────
data class FileTypeInfo(val emoji: String, val color: Color)

fun fileTypeInfoFor(fileName: String, mimeType: String): FileTypeInfo {
    val ext = fileName.substringAfterLast('.', "").lowercase()
    val mime = mimeType.lowercase()
    return when {
        ext in listOf("mp4","mkv","avi","webm","mov","3gp","flv","wmv","m4v","ts") || mime.startsWith("video/") ->
            FileTypeInfo("🎬", Color(0xFFE53935))
        ext in listOf("mp3","aac","ogg","wav","flac","m4a","opus","wma","alac") || mime.startsWith("audio/") ->
            FileTypeInfo("🎵", Color(0xFF8E24AA))
        ext in listOf("jpg","jpeg","png","gif","webp","bmp","svg","heic","heif","tiff") || mime.startsWith("image/") ->
            FileTypeInfo("🖼️", Color(0xFF039BE5))
        ext == "pdf" || mime == "application/pdf" ->
            FileTypeInfo("📕", Color(0xFFD32F2F))
        ext == "apk" || mime == "application/vnd.android.package-archive" ->
            FileTypeInfo("📦", Color(0xFF43A047))
        ext in listOf("zip","rar","7z","tar","gz","bz2","xz") ->
            FileTypeInfo("🗜️", Color(0xFFFB8C00))
        ext in listOf("xls","xlsx","csv","ods") || mime.contains("spreadsheet") || mime.contains("excel") ->
            FileTypeInfo("📊", Color(0xFF2E7D32))
        ext in listOf("doc","docx","txt","rtf","odt","md") || mime.contains("document") || mime.startsWith("text/") ->
            FileTypeInfo("📝", Color(0xFF1565C0))
        ext in listOf("json","xml","html","htm","js","ts","py","kt","java","cpp","c","cs","php","css") ->
            FileTypeInfo("💻", Color(0xFF00897B))
        else ->
            FileTypeInfo("📁", Color(0xFF607D8B))
    }
}

// ─── Downloads Sheet ──────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsSheet(
    viewModel: MainBrowserViewModel,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val downloadsList by viewModel.downloadsList.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val timeFormat = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
    val context = LocalContext.current
    val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager

    // Live progress map: downloadManagerId → DownloadProgress
    val progressMap = remember { mutableStateMapOf<Long, DownloadProgress>() }

    // Poll DownloadManager every second for active downloads
    LaunchedEffect(downloadsList) {
        val activeIds = downloadsList
            .filter { it.downloadManagerId > 0 && !it.isComplete }
            .map { it.downloadManagerId }

        if (activeIds.isEmpty()) return@LaunchedEffect

        while (true) {
            activeIds.forEach { dmId ->
                val progress = queryProgress(dm, dmId)
                if (progress != null) {
                    progressMap[dmId] = progress
                }
            }
            // Stop polling if all are done
            val allDone = activeIds.all { dmId ->
                val p = progressMap[dmId]
                p != null && p.status in listOf(
                    DownloadManager.STATUS_SUCCESSFUL,
                    DownloadManager.STATUS_FAILED
                )
            }
            if (allDone) break
            delay(1000)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier.testTag("downloads_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            // Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Download, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Downloads", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                Spacer(Modifier.weight(1f))
                Text("${downloadsList.size} files", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Spacer(Modifier.height(14.dp))

            if (downloadsList.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.Download, contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(56.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("No downloaded files", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Files you download will appear here", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(downloadsList, key = { it.id }) { item ->
                        val progress = if (item.downloadManagerId > 0)
                            progressMap[item.downloadManagerId] else null

                        val diskFile = File(
                            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                            item.fileName
                        )

                        // Determine real status from DM or disk
                        val isSuccessful = progress?.status == DownloadManager.STATUS_SUCCESSFUL
                            || diskFile.exists()
                        val isRunning = progress?.status == DownloadManager.STATUS_RUNNING
                            || progress?.status == DownloadManager.STATUS_PENDING
                        val isFailed = progress?.status == DownloadManager.STATUS_FAILED

                        val typeInfo = fileTypeInfoFor(item.fileName, item.mimeType)

                        // Compute size label
                        val fileSizeLabel = when {
                            isSuccessful && diskFile.exists() && diskFile.length() > 0 -> formatFileSize(diskFile.length())
                            progress != null && progress.bytesTotal > 0 -> formatFileSize(progress.bytesTotal)
                            item.fileSize > 0 -> formatFileSize(item.fileSize)
                            else -> "Unknown size"
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("download_item_${item.id}")
                                .clickable {
                                    com.safar.browser.data.download.DownloadHelper
                                        .openFileAfterDownload(context, item.fileName, item.mimeType)
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    // Emoji icon bubble
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = typeInfo.color.copy(alpha = if (isSuccessful) 0.15f else 0.08f),
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                            Text(
                                                text = typeInfo.emoji,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontSize = androidx.compose.ui.unit.TextUnit(
                                                        22f, androidx.compose.ui.unit.TextUnitType.Sp
                                                    )
                                                )
                                            )
                                        }
                                    }

                                    Spacer(Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.fileName,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1, overflow = TextOverflow.Ellipsis
                                        )
                                        // Status line
                                        when {
                                            isRunning && progress != null -> {
                                                val downloaded = formatFileSize(progress.bytesDownloaded)
                                                val total = if (progress.bytesTotal > 0) formatFileSize(progress.bytesTotal) else "?"
                                                val pct = if (progress.bytesTotal > 0)
                                                    (progress.bytesDownloaded * 100 / progress.bytesTotal).toInt() else 0
                                                Text(
                                                    text = "⬇ $downloaded / $total  ($pct%)",
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                                    color = typeInfo.color
                                                )
                                            }
                                            isFailed -> {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.ErrorOutline, contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(13.dp))
                                                    Spacer(Modifier.width(3.dp))
                                                    Text("Download failed", style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.error)
                                                }
                                            }
                                            isSuccessful -> {
                                                Text(
                                                    text = "${timeFormat.format(Date(item.downloadedAt))}  •  $fileSizeLabel",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            else -> {
                                                Text(
                                                    text = "${timeFormat.format(Date(item.downloadedAt))}  •  $fileSizeLabel",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text("File not found on device",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }

                                    // Open / Remove buttons
                                    if (isSuccessful) {
                                        IconButton(
                                            onClick = { com.safar.browser.data.download.DownloadHelper
                                                .openFileAfterDownload(context, item.fileName, item.mimeType) },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.OpenInNew,
                                                contentDescription = "Open",
                                                tint = typeInfo.color,
                                                modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    IconButton(
                                        onClick = { viewModel.deleteDownload(item.id) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Remove",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp))
                                    }
                                }

                                // Progress bar (shown while downloading)
                                if (isRunning && progress != null) {
                                    Spacer(Modifier.height(8.dp))
                                    if (progress.bytesTotal > 0) {
                                        val animPct by animateFloatAsState(
                                            targetValue = progress.bytesDownloaded.toFloat() / progress.bytesTotal.toFloat(),
                                            animationSpec = tween(800, easing = LinearEasing),
                                            label = "dl_progress"
                                        )
                                        LinearProgressIndicator(
                                            progress = { animPct },
                                            modifier = Modifier.fillMaxWidth().height(5.dp),
                                            color = typeInfo.color,
                                            trackColor = typeInfo.color.copy(alpha = 0.2f)
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = estimateTimeLeft(
                                                progress.bytesDownloaded,
                                                progress.bytesTotal
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        // Indeterminate progress (size unknown)
                                        LinearProgressIndicator(
                                            modifier = Modifier.fillMaxWidth().height(5.dp),
                                            color = typeInfo.color,
                                            trackColor = typeInfo.color.copy(alpha = 0.2f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─── Helpers ──────────────────────────────────────────────────────────────────
private fun queryProgress(dm: DownloadManager, downloadId: Long): DownloadProgress? {
    val query = DownloadManager.Query().setFilterById(downloadId)
    var cursor: Cursor? = null
    return try {
        cursor = dm.query(query)
        if (cursor != null && cursor.moveToFirst()) {
            val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
            val bytesDownloaded = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
            val bytesTotal = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
            val reason = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
            DownloadProgress(status, bytesDownloaded, bytesTotal.coerceAtLeast(0), reason)
        } else null
    } catch (_: Exception) {
        null
    } finally {
        cursor?.close()
    }
}

// Simple speed-agnostic "time left" based on a naive average (refreshes every poll)
private val downloadStartTimes = mutableMapOf<Long, Long>()
private val downloadStartBytes = mutableMapOf<Long, Long>()

private fun estimateTimeLeft(bytesDownloaded: Long, bytesTotal: Long): String {
    if (bytesTotal <= 0 || bytesDownloaded <= 0) return "Calculating..."
    val remaining = bytesTotal - bytesDownloaded
    if (remaining <= 0) return "Almost done..."
    // Can't measure real speed here without state, so show remaining size
    return "${formatFileSize(remaining)} remaining"
}

private fun formatFileSize(bytes: Long): String = when {
    bytes >= 1_073_741_824 -> "%.1f GB".format(bytes / 1_073_741_824.0)
    bytes >= 1_048_576     -> "%.1f MB".format(bytes / 1_048_576.0)
    bytes >= 1024          -> "%.1f KB".format(bytes / 1024.0)
    else                   -> "$bytes B"
}
