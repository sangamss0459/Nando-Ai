package com.example.nando.chat

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import com.example.nando.aiengine.MultimodalInlineAttachment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ChatAttachmentLoader {

    private const val MAX_TEXT_CHARS = 24_000
    private const val MAX_BINARY_BYTES = 16 * 1024 * 1024 // 16MB (< 20MB Gemini inline limit)

    suspend fun inspectUri(
        context: Context,
        uri: Uri,
        forceImage: Boolean = false
    ): ChatAttachmentMeta? = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri)
            ?: if (forceImage) "image/jpeg" else "application/octet-stream"
        val isImage = forceImage || mime.startsWith("image/")
        var displayName = "attached_file"
        var sizeBytes = 0L

        resolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) displayName = cursor.getString(nameIdx) ?: displayName
                if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
            }
        }

        val textExtract = if (!isImage && isTextReadable(mime, displayName)) {
            runCatching {
                resolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { reader ->
                    val content = reader.readText()
                    if (content.length > MAX_TEXT_CHARS) {
                        content.take(MAX_TEXT_CHARS) + "\n...[truncated]"
                    } else {
                        content
                    }
                }
            }.getOrNull()
        } else {
            null
        }

        ChatAttachmentMeta(
            displayName = displayName,
            mimeType = mime,
            isImage = isImage,
            uriString = uri.toString(),
            sizeBytes = sizeBytes,
            textExtract = textExtract
        )
    }

    suspend fun loadMultimodalPayload(
        context: Context,
        attachment: ChatAttachmentMeta
    ): MultimodalInlineAttachment? = withContext(Dispatchers.IO) {
        val uri = runCatching { Uri.parse(attachment.uriString) }.getOrNull() ?: return@withContext null
        val resolver = context.contentResolver

        if (attachment.isImage) {
            val bitmap = decodeScaledBitmap(resolver, uri, maxDim = 1280)
            if (bitmap != null) {
                return@withContext MultimodalInlineAttachment(
                    displayName = attachment.displayName,
                    mimeType = attachment.mimeType,
                    bitmap = bitmap
                )
            }
        }

        if (!attachment.textExtract.isNullOrBlank()) {
            return@withContext MultimodalInlineAttachment(
                displayName = attachment.displayName,
                mimeType = attachment.mimeType,
                textExtract = attachment.textExtract
            )
        }

        if (attachment.mimeType == "application/pdf") {
            val bytes = runCatching {
                resolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()
            if (bytes != null && bytes.size <= MAX_BINARY_BYTES) {
                return@withContext MultimodalInlineAttachment(
                    displayName = attachment.displayName,
                    mimeType = "application/pdf",
                    rawBytes = bytes
                )
            }
        }

        MultimodalInlineAttachment(
            displayName = attachment.displayName,
            mimeType = attachment.mimeType,
            textExtract = "File attached (${attachment.displayName}, ${attachment.mimeType}, ${attachment.sizeBytes} bytes)."
        )
    }

    private fun decodeScaledBitmap(
        resolver: android.content.ContentResolver,
        uri: Uri,
        maxDim: Int
    ): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
        val w = boundsOpts.outWidth
        val h = boundsOpts.outHeight
        if (w <= 0 || h <= 0) return null

        var sampleSize = 1
        while (w / sampleSize > maxDim || h / sampleSize > maxDim) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
    }

    private fun isTextReadable(mime: String, name: String): Boolean {
        if (mime.startsWith("text/") || mime == "application/json" || mime == "application/xml") return true
        val lower = name.lowercase()
        return listOf(
            ".txt", ".md", ".kt", ".java", ".py", ".js", ".ts", ".tsx",
            ".json", ".xml", ".yaml", ".yml", ".csv", ".log", ".sql", ".sh", ".html", ".css"
        ).any { lower.endsWith(it) }
    }
}
