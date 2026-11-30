package ru.dejaview.image.presentation

import android.net.Uri
import android.provider.OpenableColumns
import android.text.format.Formatter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun rejectedImageLabel(uri: Uri?) =
    with(LocalContext.current) {
        produceState<String?>(null, uri) {
            value = null
            if (uri == null || uri.scheme != "content") return@produceState
            value =
                withContext(Dispatchers.IO) {
                    val columns = arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
                    try {
                        contentResolver.query(uri, columns, null, null, null)?.use { cursor ->
                            if (!cursor.moveToFirst()) return@use null
                            val name = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            val size = cursor.getColumnIndex(OpenableColumns.SIZE)
                            val displayName = if (name >= 0) cursor.getString(name)?.take(160) else null
                            val byteCount = if (size >= 0 && !cursor.isNull(size)) cursor.getLong(size) else null
                            listOfNotNull(
                                displayName?.takeIf(String::isNotBlank),
                                byteCount?.takeIf { it > 0 }?.let { Formatter.formatShortFileSize(this@with, it) },
                            ).joinToString(" · ").takeIf(String::isNotBlank)
                        }
                    } catch (_: SecurityException) {
                        null
                    } catch (_: IllegalArgumentException) {
                        null
                    }
                }
        }
    }
