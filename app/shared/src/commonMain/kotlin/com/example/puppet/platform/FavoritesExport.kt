package com.example.puppet.platform

import androidx.compose.runtime.Composable

internal sealed interface ExportResult {
    data class Saved(val path: String) : ExportResult
    data object DownloadStarted : ExportResult
    data object Failed : ExportResult
}

@Composable
internal expect fun rememberFavoritesExporter(): suspend (String, String) -> ExportResult
