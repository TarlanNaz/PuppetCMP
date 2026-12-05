@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.example.puppet.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUserDomainMask
import platform.Foundation.writeToFile

@Composable
internal actual fun rememberFavoritesExporter(): suspend (String, String) -> ExportResult = remember {
    { name, text ->
        withContext(Dispatchers.Default) {
            val directory = NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true)
                .firstOrNull() as? String ?: return@withContext ExportResult.Failed
            val path = "$directory/$name"
            @Suppress("CAST_NEVER_SUCCEEDS")
            val written = (text as NSString).writeToFile(path, true, NSUTF8StringEncoding, null)
            if (written) ExportResult.Saved(path) else ExportResult.Failed
        }
    }
}
