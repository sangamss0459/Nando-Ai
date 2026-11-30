package com.example.nando.filemanager

import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class WorkspaceDocument(
    val id: String = UUID.randomUUID().toString(),
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val textContent: String,
    val isImportedFromSaf: Boolean,
    val isSelectedForZip: Boolean = true,
    val addedAtMillis: Long = System.currentTimeMillis()
)

object WorkspaceFileHelpers {

    fun formatFileSize(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(java.util.Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        return String.format(java.util.Locale.US, "%.2f MB", mb)
    }

    fun sanitizeZipEntryName(rawName: String): String {
        val stripped = rawName.trim()
            .replace('\\', '_')
            .replace('/', '_')
            .replace("..", "")
        return stripped.ifBlank { "nando_file.txt" }
    }

    fun buildZipArchiveBytes(documents: List<WorkspaceDocument>): ByteArray {
        val baos = ByteArrayOutputStream()
        val usedNames = mutableSetOf<String>()
        ZipOutputStream(baos).use { zos ->
            documents.forEachIndexed { idx, doc ->
                var entryName = sanitizeZipEntryName(doc.displayName)
                if (!usedNames.add(entryName)) {
                    val base = entryName.substringBeforeLast('.', entryName)
                    val ext = entryName.substringAfterLast('.', "")
                    entryName = if (ext.isNotEmpty() && base != entryName) {
                        "${base}_${idx + 1}.$ext"
                    } else {
                        "${entryName}_${idx + 1}"
                    }
                    usedNames.add(entryName)
                }
                val entry = ZipEntry(entryName)
                zos.putNextEntry(entry)
                val bytes = doc.textContent.toByteArray(Charsets.UTF_8)
                zos.write(bytes)
                zos.closeEntry()
            }
        }
        return baos.toByteArray()
    }
}
