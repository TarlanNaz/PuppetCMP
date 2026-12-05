package com.example.puppet.store

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

@Composable
internal actual fun rememberKeyValueStore(): KeyValueStore =
    remember { FileKeyValueStore(Path.of(System.getProperty("user.home"), ".puppet-forge")) }

private class FileKeyValueStore(private val directory: Path) : KeyValueStore {
    override fun getString(key: String): String? {
        val file = directory.resolve("$key.txt")
        return if (Files.exists(file)) Files.readString(file) else null
    }

    override fun putString(key: String, value: String) {
        Files.createDirectories(directory)
        val file = directory.resolve("$key.txt")
        val temporary = Files.createTempFile(directory, "$key-", ".tmp")
        try {
            Files.writeString(temporary, value)
            try {
                Files.move(temporary, file, ATOMIC_MOVE, REPLACE_EXISTING)
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temporary, file, REPLACE_EXISTING)
            }
        } finally {
            Files.deleteIfExists(temporary)
        }
    }
}
