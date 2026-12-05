package com.example.puppet.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal actual fun rememberFavoritesExporter(): suspend (String, String) -> ExportResult {
    val directory = LocalContext.current.applicationContext.filesDir
    return remember(directory) {
        { name, text ->
            withContext(Dispatchers.IO) {
                val file = directory.resolve(name)
                runCatching {
                    file.writeText(text)
                    ExportResult.Saved(file.absolutePath)
                }.getOrElse { ExportResult.Failed }
            }
        }
    }
}
