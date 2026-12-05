package com.example.puppet.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.HTMLAnchorElement
import org.w3c.dom.url.URL
import org.w3c.files.Blob
import org.w3c.files.BlobPropertyBag

@Composable
internal actual fun rememberFavoritesExporter(): suspend (String, String) -> ExportResult = remember {
    { name, text ->
        runCatching {
            val href = URL.createObjectURL(Blob(arrayOf(text), BlobPropertyBag(type = "text/plain;charset=utf-8")))
            val link = document.createElement("a") as HTMLAnchorElement
            try {
                link.href = href
                link.download = name
                document.body?.appendChild(link)
                link.click()
            } finally {
                link.remove()
                window.setTimeout({ URL.revokeObjectURL(href) }, 1000)
            }
            ExportResult.DownloadStarted
        }.getOrElse { ExportResult.Failed }
    }
}
