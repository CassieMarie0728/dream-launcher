package com.example.core.vault

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

object PromptImageStorage {
    private const val DIR_NAME = "prompt_refs"

    suspend fun copyFromPickerUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, DIR_NAME).apply { if (!exists()) mkdirs() }
            val ext = when (context.contentResolver.getType(uri)?.lowercase()) {
                "image/png" -> "png"
                "image/webp" -> "webp"
                else -> "jpg"
            }
            val dest = File(dir, "ref_${UUID.randomUUID()}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return@runCatching null
            dest.absolutePath
        }.getOrNull()
    }

    fun deleteIfOwned(context: Context, path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val dir = File(context.filesDir, DIR_NAME).canonicalFile
            val target = File(path).canonicalFile
            if (target.path.startsWith(dir.path + File.separator) && target.exists()) {
                target.delete()
            }
        }
    }
}
