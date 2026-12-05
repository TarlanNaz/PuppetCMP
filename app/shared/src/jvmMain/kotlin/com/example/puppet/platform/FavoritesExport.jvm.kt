package com.example.puppet.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
internal actual fun rememberFavoritesExporter(): suspend (String, String) -> ExportResult = remember {
    { name, text ->
        withContext(Dispatchers.IO) {
            val file = File(System.getProperty("user.home"), name)
            runCatching {
                file.writeText(text)
                ExportResult.Saved(file.absolutePath)
            }.getOrElse { ExportResult.Failed }
        }
    }
}
