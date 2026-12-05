@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.example.puppet.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
internal actual fun rememberFavoritesExporter(): suspend (String, String) -> ExportResult = remember {
    { name, text ->
        runCatching {
            downloadFile(name, text)
            ExportResult.DownloadStarted
        }.getOrElse { ExportResult.Failed }
    }
}

private fun downloadFile(name: String, text: String) {
    js(
        """{
        const href = URL.createObjectURL(new Blob([text], {type: 'text/plain;charset=utf-8'}));
        const link = document.createElement('a');
        try {
            link.href = href;
            link.download = name;
            document.body.appendChild(link);
            link.click();
        } finally {
            link.remove();
            setTimeout(() => URL.revokeObjectURL(href), 1000);
        }
        }"""
    )
}
