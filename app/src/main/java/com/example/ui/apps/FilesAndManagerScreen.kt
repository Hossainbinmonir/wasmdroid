package com.example.ui.apps

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.WasmdroidProtocol
import com.example.model.SafDocumentItem
import com.example.model.VirtualFileEntry
import com.example.ui.WasmdroidUiState
import com.example.ui.theme.WasmdroidPalette

@Composable
fun FilesAndManagerScreen(
    isFileManagerMode: Boolean,
    uiState: WasmdroidUiState,
    onSafFolderGranted: (Uri) -> Unit,
    onRemoveSafFolder: (String) -> Unit
) {
    val context = LocalContext.current
    val safTreeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) onSafFolderGranted(uri)
    }

    var activeTreeUri by remember { mutableStateOf<Uri?>(null) }
    val dirStack = remember { mutableStateListOf<Uri>() }
    var safItems by remember { mutableStateOf<List<SafDocumentItem>>(emptyList()) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var reloadNonce by remember { mutableStateOf(0) }

    val currentFolderUri = dirStack.lastOrNull()
    LaunchedEffect(currentFolderUri, reloadNonce) {
        safItems = if (currentFolderUri != null && activeTreeUri != null) {
            querySafChildren(context, activeTreeUri!!, currentFolderUri)
        } else {
            emptyList()
        }
    }

    val prefix = "/${WasmdroidProtocol.DEFAULT_SET_PREFIX}/${uiState.resolution.label}/${uiState.look.key}"
    var rangeQuery by remember { mutableStateOf("bytes=0-65535") }
    var pathQuery by remember { mutableStateOf("/files/distros/android.erofs") }

    val parsedRange = remember(rangeQuery) { WasmdroidProtocol.parseRange(rangeQuery) }
    val resolvedKey = remember(pathQuery) { WasmdroidProtocol.keyFor(pathQuery) }
    val cookieNeeded = remember(pathQuery) { WasmdroidProtocol.needsSession(pathQuery) }

    val virtualEntries = remember(uiState.resolution, uiState.look, uiState.activeWorkUserId) {
        buildList {
            if (uiState.activeWorkUserId > 0) {
                add(
                    VirtualFileEntry(
                        name = "Work Profile Storage (User ${uiState.activeWorkUserId})",
                        path = "/storage/emulated/${uiState.activeWorkUserId}",
                        sizeLabel = "Isolated profile space",
                        isDirectory = true,
                        details = "Separated from primary User 0 apps; managed via Work Space"
                    )
                )
            }
            add(
                VirtualFileEntry(
                    name = "android.erofs",
                    path = "/files/distros/android.erofs",
                    sizeLabel = "900 MB (618 MB preloaded)",
                    isDirectory = false,
                    details = "LineageOS 24 arm64 read-only EROFS rootfs; Range-streamed via R2 Worker"
                )
            )
            add(
                VirtualFileEntry(
                    name = "unkernel.wasm",
                    path = "/_android/unkernel.wasm",
                    sizeLabel = "14 MB",
                    isDirectory = false,
                    details = "SHA-256: ${WasmdroidProtocol.EXPECTED_KERNEL_SHA256}"
                )
            )
            add(
                VirtualFileEntry(
                    name = "home.kwsnap.gz",
                    path = "$prefix/home.kwsnap.gz",
                    sizeLabel = "148 MB",
                    isDirectory = false,
                    details = "Warm-booted VM state snapshot (${uiState.resolution.label} ${uiState.look.key})"
                )
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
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
                            text = "Real SAF phone folders & container storage",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Button(
                    onClick = { safTreeLauncher.launch(null) },
                    modifier = Modifier.testTag("grant_saf_folder_button")
                ) {
                    Icon(Icons.Outlined.FolderOpen, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Folder")
                }
            }
        }

        if (currentFolderUri != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(onClick = {
                        if (dirStack.size > 1) {
                            dirStack.removeAt(dirStack.lastIndex)
                        } else {
                            dirStack.clear()
                            activeTreeUri = null
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Up")
                    }
                    OutlinedButton(onClick = { showNewFolderDialog = true }) {
                        Icon(Icons.Filled.CreateNewFolder, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New Folder")
                    }
                }
            }

            if (safItems.isEmpty()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Text(
                            text = "This folder is empty.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(safItems, key = { it.uriString }) { doc ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        onClick = {
                            val docUri = Uri.parse(doc.uriString)
                            if (doc.isDirectory) {
                                dirStack.add(docUri)
                            } else {
                                openSafDocument(context, docUri, doc.mimeType)
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (doc.isDirectory) Icons.Outlined.Folder else Icons.Outlined.Description,
                                contentDescription = null,
                                tint = WasmdroidPalette.OlivePrimary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(doc.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = if (doc.isDirectory) "Folder" else "${formatBytes(doc.sizeBytes)} • ${doc.mimeType}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = {
                                runCatching { DocumentsContract.deleteDocument(context.contentResolver, Uri.parse(doc.uriString)) }
                                reloadNonce++
                            }) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete file")
                            }
                        }
                    }
                }
            }
        } else {
            // Granted SAF root folders
            if (uiState.safTreeUris.isNotEmpty()) {
                item {
                    Text("Phone Storage Folders (SAF)", style = MaterialTheme.typography.titleMedium)
                }
                items(uiState.safTreeUris.toList(), key = { it }) { rawUri ->
                    val treeUri = Uri.parse(rawUri)
                    val folderLabel = remember(rawUri) {
                        Uri.decode(treeUri.lastPathSegment ?: rawUri)
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE7F2DF)),
                        onClick = {
                            val docId = DocumentsContract.getTreeDocumentId(treeUri)
                            val rootDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                            activeTreeUri = treeUri
                            dirStack.clear()
                            dirStack.add(rootDocUri)
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = WasmdroidPalette.OlivePrimary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(folderLabel, style = MaterialTheme.typography.titleMedium, color = Color(0xFF14210B))
                                Text("Tap to browse real phone files", style = MaterialTheme.typography.labelSmall, color = Color(0xFF3E4F33))
                            }
                            IconButton(onClick = { onRemoveSafFolder(rawUri) }) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Revoke folder", tint = Color(0xFF283A1E))
                            }
                        }
                    }
                }
            }

            item {
                Text("Container & Snapshot Artifacts", style = MaterialTheme.typography.titleMedium)
            }
            items(virtualEntries, key = { it.path }) { item ->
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
                            Text(item.path, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(item.details, style = MaterialTheme.typography.bodyMedium)
                            Text(item.sizeLabel, style = MaterialTheme.typography.labelMedium, color = WasmdroidPalette.OlivePrimary)
                        }
                    }
                }
            }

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

    if (showNewFolderDialog && currentFolderUri != null) {
        var folderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("Create Folder") },
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = { Text("Folder name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = folderName.trim()
                    if (clean.isNotEmpty()) {
                        runCatching {
                            DocumentsContract.createDocument(
                                context.contentResolver,
                                currentFolderUri,
                                DocumentsContract.Document.MIME_TYPE_DIR,
                                clean
                            )
                        }
                        reloadNonce++
                    }
                    showNewFolderDialog = false
                }) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel") }
            }
        )
    }
}

private fun querySafChildren(
    context: Context,
    treeUri: Uri,
    parentDocUri: Uri
): List<SafDocumentItem> {
    val parentDocId = runCatching { DocumentsContract.getDocumentId(parentDocUri) }
        .getOrElse { DocumentsContract.getTreeDocumentId(treeUri) }
    val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
    val projection = arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
        DocumentsContract.Document.COLUMN_SIZE
    )
    val result = mutableListOf<SafDocumentItem>()
    runCatching {
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
            val sizeCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_SIZE)
            while (cursor.moveToNext()) {
                val docId = cursor.getString(idCol)
                val name = cursor.getString(nameCol) ?: "Unnamed"
                val mime = cursor.getString(mimeCol) ?: "application/octet-stream"
                val size = if (cursor.isNull(sizeCol)) 0L else cursor.getLong(sizeCol)
                val childUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                result.add(
                    SafDocumentItem(
                        uriString = childUri.toString(),
                        name = name,
                        mimeType = mime,
                        sizeBytes = size,
                        isDirectory = mime == DocumentsContract.Document.MIME_TYPE_DIR
                    )
                )
            }
        }
    }
    return result.sortedWith(compareByDescending<SafDocumentItem> { it.isDirectory }.thenBy { it.name.lowercase() })
}

private fun openSafDocument(context: Context, uri: Uri, mimeType: String) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mimeType)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(Intent.createChooser(intent, "Open with")) }
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1_048_576L -> "%.1f MB".format(bytes / 1_048_576.0)
    bytes >= 1024L -> "%.1f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}
