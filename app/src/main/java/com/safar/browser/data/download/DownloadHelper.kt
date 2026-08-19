package com.safar.browser.data.download

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.webkit.CookieManager
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.net.URLDecoder

object DownloadHelper {

    /**
     * Resolves the best possible file name from URL + Content-Disposition + mimeType.
     * Fixes the broken extension issue (e.g. "download" → "download.mp4").
     */
    fun resolveFileName(url: String, contentDisposition: String?, mimeType: String?): String {
        var name = ""

        // 1. Try Content-Disposition: attachment; filename="video.mp4"
        if (!contentDisposition.isNullOrBlank()) {
            val filenameStarMatch = Regex("""filename\*=(?:utf-8'')?([^\s;]+)""", RegexOption.IGNORE_CASE)
                .find(contentDisposition)
            if (filenameStarMatch != null) {
                name = try { URLDecoder.decode(filenameStarMatch.groupValues[1], "UTF-8") } catch (e: Exception) { "" }
            }
            if (name.isBlank()) {
                val filenameMatch = Regex("""filename="?([^";\r\n]+)"?""", RegexOption.IGNORE_CASE)
                    .find(contentDisposition)
                if (filenameMatch != null) {
                    name = filenameMatch.groupValues[1].trim()
                }
            }
        }

        // 2. Try URL path segment
        if (name.isBlank()) {
            try {
                val decoded = URLDecoder.decode(url, "UTF-8")
                val pathSegment = Uri.parse(decoded).lastPathSegment ?: ""
                name = pathSegment.split("?").first().split("&").first()
            } catch (_: Exception) {}
        }

        // 3. Fallback name
        if (name.isBlank()) name = "download_${System.currentTimeMillis()}"

        // 4. Ensure correct extension based on MIME type
        name = ensureCorrectExtension(name, mimeType, url)

        // 5. Sanitize: remove illegal chars
        return name.replace(Regex("[\\\\/:*?\"<>|]"), "_").take(200)
    }

    private fun ensureCorrectExtension(name: String, mimeType: String?, url: String): String {
        val ext = name.substringAfterLast('.', "").lowercase()

        val mimeFromExt = if (ext.isNotBlank()) {
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
        } else null

        if (!mimeType.isNullOrBlank() && mimeType != "application/octet-stream" && mimeFromExt == mimeType) {
            return name
        }

        val correctExt = when {
            !mimeType.isNullOrBlank() && mimeType != "application/octet-stream" -> {
                MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
                    ?: getExtensionFromMimeManual(mimeType)
            }
            else -> {
                val urlExt = MimeTypeMap.getFileExtensionFromUrl(url).lowercase()
                if (urlExt.isNotBlank()) urlExt else null
            }
        }

        if (correctExt.isNullOrBlank()) return name

        return if (ext.isBlank()) {
            "$name.$correctExt"
        } else if (ext != correctExt && name.contains('.')) {
            "${name.substringBeforeLast('.')}.$correctExt"
        } else {
            name
        }
    }

    private fun getExtensionFromMimeManual(mime: String): String? = when (mime.lowercase()) {
        "video/mp4", "video/mpeg4" -> "mp4"
        "video/x-msvideo" -> "avi"
        "video/webm" -> "webm"
        "video/quicktime" -> "mov"
        "video/3gpp" -> "3gp"
        "video/x-matroska" -> "mkv"
        "audio/mpeg", "audio/mp3" -> "mp3"
        "audio/aac" -> "aac"
        "audio/ogg" -> "ogg"
        "audio/wav" -> "wav"
        "audio/flac" -> "flac"
        "audio/x-m4a", "audio/mp4" -> "m4a"
        "application/pdf" -> "pdf"
        "application/zip" -> "zip"
        "application/x-rar-compressed" -> "rar"
        "application/vnd.android.package-archive" -> "apk"
        "image/jpeg" -> "jpg"
        "image/png" -> "png"
        "image/gif" -> "gif"
        "image/webp" -> "webp"
        "image/svg+xml" -> "svg"
        "text/plain" -> "txt"
        "application/json" -> "json"
        else -> null
    }

    /**
     * Handles a download: checks for duplicates, enqueues via DownloadManager,
     * registers a one-shot receiver to auto-open the file on completion.
     */
    fun startDownload(
        context: Context,
        url: String,
        userAgent: String,
        contentDisposition: String?,
        mimeType: String?,
        contentLength: Long,
        onRecorded: (fileName: String, filePath: String, resolvedMime: String, size: Long, downloadManagerId: Long) -> Unit
    ) {
        val fileName = resolveFileName(url, contentDisposition, mimeType)

        val resolvedMime = when {
            !mimeType.isNullOrBlank() && mimeType != "application/octet-stream" -> mimeType
            else -> {
                val ext = fileName.substringAfterLast('.', "")
                if (ext.isNotBlank()) MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                    ?: "application/octet-stream"
                else "application/octet-stream"
            }
        }

        val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val destFile = File(downloadsDir, fileName)

        // --- Duplicate detection ---
        if (destFile.exists()) {
            val baseName = fileName.substringBeforeLast('.', fileName)
            val ext = fileName.substringAfterLast('.', "").let { if (it.isNotBlank()) ".$it" else "" }
            var counter = 1
            var uniqueFile = File(downloadsDir, "$baseName ($counter)$ext")
            while (uniqueFile.exists()) {
                counter++
                uniqueFile = File(downloadsDir, "$baseName ($counter)$ext")
            }
            enqueueDownload(context, url, userAgent, resolvedMime, uniqueFile.name, onRecorded, contentLength)
        } else {
            enqueueDownload(context, url, userAgent, resolvedMime, fileName, onRecorded, contentLength)
        }
    }

    private fun enqueueDownload(
        context: Context,
        url: String,
        userAgent: String,
        resolvedMime: String,
        finalFileName: String,
        onRecorded: (String, String, String, Long, Long) -> Unit,
        contentLength: Long
    ) {
        try {
            val cookies = CookieManager.getInstance().getCookie(url) ?: ""
            val request = DownloadManager.Request(Uri.parse(url)).apply {
                setMimeType(resolvedMime)
                setTitle(finalFileName)
                setDescription("Downloading...")
                if (cookies.isNotBlank()) addRequestHeader("Cookie", cookies)
                addRequestHeader("User-Agent", userAgent)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, finalFileName)
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            }

            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val downloadId = dm.enqueue(request)

            val filePath = "${Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)}/$finalFileName"
            onRecorded(finalFileName, filePath, resolvedMime, contentLength, downloadId)

            Toast.makeText(context, "⬇ Downloading: $finalFileName", Toast.LENGTH_SHORT).show()

            // Register one-shot BroadcastReceiver to auto-open file when done
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context, intent: Intent) {
                    val completedId = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
                    if (completedId == downloadId) {
                        try {
                            ctx.unregisterReceiver(this)
                        } catch (_: Exception) {}
                        openFileAfterDownload(ctx, finalFileName, resolvedMime)
                    }
                }
            }
            context.registerReceiver(
                receiver,
                IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
                Context.RECEIVER_NOT_EXPORTED
            )

        } catch (e: Exception) {
            Toast.makeText(context, "Download failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    /**
     * Auto-opens the file after download with the correct app:
     * - Video → Video Player
     * - Audio → Music App
     * - APK → Android Package Installer
     * - PDF/Image/etc → Best matching app
     */
    fun openFileAfterDownload(context: Context, fileName: String, mimeType: String) {
        val file = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            fileName
        )
        if (!file.exists()) {
            Toast.makeText(context, "File not found: $fileName", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val isApk = fileName.endsWith(".apk", ignoreCase = true) || mimeType == "application/vnd.android.package-archive"

            val resolvedMime = when {
                isApk -> "application/vnd.android.package-archive"
                !mimeType.isNullOrBlank() && mimeType != "application/octet-stream" -> mimeType
                else -> {
                    val ext = fileName.substringAfterLast('.', "").lowercase()
                    MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
                }
            }

            val uri: Uri = try {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            } catch (e: Exception) {
                Uri.fromFile(file)
            }

            // If APK on Android 8.0+ and cannot install unknown apps, prompt user to enable
            if (isApk && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (!context.packageManager.canRequestPackageInstalls()) {
                    Toast.makeText(context, "Please allow 'Install unknown apps' to install APK", Toast.LENGTH_LONG).show()
                    val manageIntent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                        data = Uri.parse("package:${context.packageName}")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try {
                        context.startActivity(manageIntent)
                    } catch (_: Exception) {}
                }
            }

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, resolvedMime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            try {
                context.startActivity(intent)
            } catch (e: Exception) {
                val chooser = Intent.createChooser(intent, "Open $fileName with").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Cannot open file: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }
}
