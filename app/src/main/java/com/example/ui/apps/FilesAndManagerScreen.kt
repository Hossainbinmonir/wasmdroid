package com.example.ui.apps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.core.WasmdroidProtocol
import com.example.model.VirtualFileEntry
import com.example.ui.WasmdroidUiState
import com.example.ui.theme.WasmdroidPalette

@Composable
fun FilesAndManagerScreen(
    isFileManagerMode: Boolean,
    uiState: WasmdroidUiState
) {
    val prefix = "/${WasmdroidProtocol.DEFAULT_SET_PREFIX}/${uiState.resolution.label}/${uiState.look.key}"
    var rangeQuery by remember { mutableStateOf("bytes=0-65535") }
    var pathQuery by remember { mutableStateOf("/files/distros/android.erofs") }

    val parsedRange = remember(rangeQuery) { WasmdroidProtocol.parseRange(rangeQuery) }
    val resolvedKey = remember(pathQuery) { WasmdroidProtocol.keyFor(pathQuery) }
    val cookieNeeded = remember(pathQuery) { WasmdroidProtocol.needsSession(pathQuery) }

    val entries = remember(uiState.resolution, uiState.look, uiState.artifacts) {
        listOf(
            VirtualFileEntry(
                name = "android.erofs",
                path = "/files/distros/android.erofs",
                sizeLabel = "900 MB (618 MB preloaded)",
                isDirectory = false,
                details = "LineageOS 24 arm64 read-only EROFS rootfs; Range-streamed via R2 Worker"
            ),
            VirtualFileEntry(
                name = "unkernel.wasm",
                path = "/_android/unkernel.wasm",
                sizeLabel = "14 MB",
                isDirectory = false,
                details = "SHA-256: ${WasmdroidProtocol.EXPECTED_KERNEL_SHA256}"
            ),
            VirtualFileEntry(
                name = "home.kwsnap.gz",
                path = "$prefix/home.kwsnap.gz",
                sizeLabel = "148 MB",
                isDirectory = false,
                details = "Warm-booted VM state snapshot (${uiState.resolution.label} ${uiState.look.key})"
            ),
            VirtualFileEntry(
                name = "data.kwsparse.gz",
                path = "$prefix/data.kwsparse.gz",
                sizeLabel = "210 MB",
                isDirectory = false,
                details = "Sparse /data filesystem overlay with 7 bundled F-Droid apps"
            ),
            VirtualFileEntry(
                name = "set.json",
                path = "/${WasmdroidProtocol.DEFAULT_SET_PREFIX}/${uiState.resolution.label}/set.json",
                sizeLabel = "2 KB (Public asset)",
                isDirectory = false,
                details = "Snapshot manifest served without wd session cookie"
            ),
            VirtualFileEntry(
                name = "opfs-cache/",
                path = "/mnt/opfs/wasmdroid",
                sizeLabel = "${uiState.downloadedMb} MB cached",
                isDirectory = true,
                details = "Verified chunk cache retained across sessions"
            )
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isFileManagerMode) Icons.Outlined.Folder else Icons.Outlined.Storage,
                    contentDescription = null,
                    tint = WasmdroidPalette.OlivePrimary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (isFileManagerMode) "File Manager" else "Files",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Virtual storage & R2 Worker byte-range inspector",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(entries, key = { it.path }) { item ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                onClick = { pathQuery = item.path }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (item.isDirectory) Icons.Outlined.Folder else Icons.Outlined.Description,
                        contentDescription = null,
                        tint = WasmdroidPalette.OlivePrimary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            item.path,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(item.details, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            item.sizeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = WasmdroidPalette.OlivePrimary
                        )
                    }
                }
            }
        }

        // Interactive R2 Range & Key Parser Sandbox (from worker.mjs)
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = WasmdroidPalette.OlivePrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Worker Range & Key Validator", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedTextField(
                        value = pathQuery,
                        onValueChange = { pathQuery = it },
                        label = { Text("Request pathname") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = rangeQuery,
                        onValueChange = { rangeQuery = it },
                        label = { Text("HTTP Range header") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "R2 Key: ${resolvedKey ?: "404 (blocked / invalid)"} • Cookie required: $cookieNeeded",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        text = "Parsed Range: $parsedRange",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}
