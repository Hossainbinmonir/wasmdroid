package com.example.ui.apps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.WasmdroidProtocol
import com.example.model.SnapshotLook
import com.example.model.SnapshotResolution
import com.example.ui.WasmdroidUiState
import com.example.ui.theme.WasmdroidPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: WasmdroidUiState,
    onUpdateProfile: (SnapshotResolution, SnapshotLook) -> Unit,
    onUpdateServerUrl: (String) -> Unit,
    onToggleWisp: (Boolean) -> Unit,
    onRunSmokeSuite: () -> Unit,
    onClearCache: () -> Unit,
    onPowerOff: () -> Unit
) {
    var serverDraft by remember(uiState.serverBaseUrl) { mutableStateOf(uiState.serverBaseUrl) }
    var ipInput by remember { mutableStateOf("2001:db8:1:2:aaaa::1") }
    val canonicalLimitKey = remember(ipInput) { WasmdroidProtocol.limitKey(ipInput.trim()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "LineageOS 24 (Android 17) • unkernel wasmdroid/v3",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // System Hardware & Kernel Info
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Memory, contentDescription = null, tint = WasmdroidPalette.OlivePrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Virtual Device Specs", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "Guest OS: Android 17 / LineageOS 24 (arm64)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "Compute: ${uiState.look.cpuCount} shared-memory CPUs • ${uiState.resolution.widthPx}×${uiState.resolution.heightPx}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "Graphics: OpenGL ES via Mesa virgl -> WebGL2",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "Kernel SHA-256: ${WasmdroidProtocol.EXPECTED_KERNEL_SHA256}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Snapshot Profile Switcher
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Snapshot Profile", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SnapshotResolution.entries.forEach { res ->
                            FilterChip(
                                selected = uiState.resolution == res,
                                onClick = { onUpdateProfile(res, uiState.look) },
                                label = { Text("${res.label}p") }
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SnapshotLook.entries.forEach { look ->
                            FilterChip(
                                selected = uiState.look == look,
                                onClick = { onUpdateProfile(uiState.resolution, look) },
                                label = { Text(look.displayName) }
                            )
                        }
                    }
                }
            }
        }

        // Wisp Network Proxy & IPv6 /64 Rate Limit Preview
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Security, contentDescription = null, tint = WasmdroidPalette.OlivePrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Wisp Network Proxy (/wisp/)", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "TCP web ports • 1 MB/s cap • no UDP",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        Switch(
                            checked = uiState.wispEnabled,
                            onCheckedChange = onToggleWisp,
                            modifier = Modifier.testTag("settings_wisp_switch")
                        )
                    }
                    Text(
                        text = "Session cookie: ${uiState.sessionCookie?.take(28)?.plus("…") ?: "unauthenticated"}",
                        style = MaterialTheme.typography.labelSmall
                    )
                    OutlinedTextField(
                        value = ipInput,
                        onValueChange = { ipInput = it },
                        label = { Text("Visitor IP (X-Real-IP /64 normalizer)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "limitKey() -> $canonicalLimitKey",
                        style = MaterialTheme.typography.labelSmall,
                        color = WasmdroidPalette.OlivePrimary
                    )
                }
            }
        }

        // Live Worker Smoke Probe (deploy/smoke.sh)
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.NetworkCheck, contentDescription = null, tint = WasmdroidPalette.OlivePrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Worker Endpoint Smoke Check", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedTextField(
                        value = serverDraft,
                        onValueChange = { serverDraft = it },
                        label = { Text("Base URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onUpdateServerUrl(serverDraft)
                                onRunSmokeSuite()
                            },
                            enabled = !uiState.isRunningSmoke,
                            modifier = Modifier.testTag("run_smoke_button")
                        ) {
                            if (uiState.isRunningSmoke) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text("Run smoke.sh checks")
                        }
                        OutlinedButton(onClick = {
                            serverDraft = WasmdroidProtocol.LOCAL_DEV_BASE_URL
                            onUpdateServerUrl(serverDraft)
                        }) {
                            Text("Local :8497")
                        }
                    }
                }
            }
        }

        items(uiState.smokeResults, key = { it.name }) { res ->
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (res.passed) Color(0xFFE7F2DF) else Color(0xFFFCE8E6)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (res.passed) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                        contentDescription = null,
                        tint = if (res.passed) WasmdroidPalette.OlivePrimary else MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(res.name, style = MaterialTheme.typography.titleMedium, color = Color(0xFF1A1C22))
                        Text(
                            "Expected: ${res.expected} • Got: ${res.actual}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF424650)
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onClearCache,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Clear 618 MB Cache")
                }
                Button(
                    onClick = onPowerOff,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Suspend VM")
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
