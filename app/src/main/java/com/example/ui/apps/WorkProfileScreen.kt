package com.example.ui.apps

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ShizukuConnectionState
import com.example.model.WorkAppEntry
import com.example.ui.WasmdroidUiState
import com.example.ui.WasmdroidViewModel
import com.example.ui.theme.WasmdroidPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkProfileScreen(
    uiState: WasmdroidUiState,
    viewModel: WasmdroidViewModel
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var showCloneSheet by remember { mutableStateOf(false) }
    var showRemoveConfirm by remember { mutableStateOf(false) }

    val workApps = remember(uiState.workApps, searchQuery) {
        uiState.workApps
            .filter { it.isInstalledInWork }
            .filter {
                searchQuery.isBlank() ||
                    it.label.contains(searchQuery.trim(), ignoreCase = true) ||
                    it.packageName.contains(searchQuery.trim(), ignoreCase = true)
            }
    }
    val cloneableApps = remember(uiState.workApps) {
        uiState.workApps.filter { !it.isInstalledInWork && !it.isSystemCore }
    }
    val activeUser = remember(uiState.androidUsers, uiState.activeWorkUserId) {
        uiState.androidUsers.firstOrNull { it.id == uiState.activeWorkUserId && it.isManaged }
    }
    var localNotice by remember { mutableStateOf<String?>(null) }

    val officialProvisionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            localNotice = "Official Android Work Profile provisioned! Refreshing status..."
        } else {
            localNotice = "Official setup closed (code ${result.resultCode}). If FlymeOS blocked it, use Create Managed Profile via Shizuku."
        }
        viewModel.refreshShizukuAndWork()
    }

    val launchOfficialProvisioning: () -> Unit = {
        runCatching {
            officialProvisionLauncher.launch(viewModel.shizukuController.buildOfficialProvisionIntent())
        }.onFailure { err ->
            localNotice = "System Work Profile wizard unavailable on this ROM (${err.localizedMessage ?: "error"}). Use Shizuku Managed Profile instead."
        }
    }

    Scaffold(
        floatingActionButton = {
            if (uiState.shizukuState == ShizukuConnectionState.CONNECTED && uiState.activeWorkUserId > 0 && activeUser != null) {
                FloatingActionButton(
                    onClick = { showCloneSheet = true },
                    containerColor = WasmdroidPalette.OlivePrimary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("clone_app_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Clone app to Work Profile")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (uiState.isWorkBusy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            // Header + Shizuku Banner
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Work Space", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = if (activeUser != null) {
                                "User ${activeUser.id} (${activeUser.name}) • ${activeUser.userType} • ${if (activeUser.isRunning) "Running" else "Stopped"}"
                            } else {
                                "Original Android Work Profile & FlymeOS Repair"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = viewModel::refreshShizukuAndWork) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh Shizuku status")
                    }
                }

                ShizukuStatusCard(
                    state = uiState.shizukuState,
                    serviceUid = uiState.shizukuServiceUid,
                    onRequestPermission = viewModel::requestShizukuPermission,
                    onOpenShizukuApp = {
                        val intent = context.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
                        if (intent != null) {
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(intent)
                        }
                    },
                    onRefresh = viewModel::refreshShizukuAndWork
                )

                val bannerMessage = localNotice ?: uiState.workStatusMessage
                if (bannerMessage.isNotBlank()) {
                    Text(
                        text = bannerMessage,
                        style = MaterialTheme.typography.labelMedium,
                        color = WasmdroidPalette.OlivePrimary
                    )
                }
            }

            if (uiState.shizukuState != ShizukuConnectionState.CONNECTED) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AdminPanelSettings,
                        contentDescription = null,
                        tint = WasmdroidPalette.OlivePrimary,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Original Android Work Profile",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "You can launch Android's official Work Profile wizard (like Island/Shelter) directly, or authorize Shizuku above to create a Managed Profile, clone apps with Google Play Services, and fix keyboards on Meizu/FlymeOS.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = launchOfficialProvisioning,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("official_provision_no_shizuku_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Create Original Work Profile (Official Android)")
                    }
                }
            } else if (uiState.activeWorkUserId <= 0 || activeUser == null) {
                // No genuine Managed Work Profile yet -> Create one (never pick Dual App / Clone user!)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        Icon(
                            imageVector = Icons.Outlined.AdminPanelSettings,
                            contentDescription = null,
                            tint = WasmdroidPalette.OlivePrimary,
                            modifier = Modifier.size(56.dp)
                        )
                    }
                    item {
                        Text(
                            text = "No Original Work Profile Detected",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    item {
                        Text(
                            text = "Create a real Android Managed Work Profile (with DeviceAdmin Profile Owner, separate storage & work badge) — never a phone Dual App / Clone user.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    item {
                        Button(
                            onClick = launchOfficialProvisioning,
                            enabled = !uiState.isWorkBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("official_provision_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Create Original Work Profile (Official Android)")
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = { viewModel.createWorkProfile("WasmdroidWork") },
                            enabled = !uiState.isWorkBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_work_profile_button")
                        ) {
                            Icon(Icons.Filled.Build, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Create Managed Profile via Shizuku (FlymeOS Fallback)")
                        }
                    }
                    if (uiState.androidUsers.isNotEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Detected Device Users (Diagnostics)",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    uiState.androidUsers.forEach { user ->
                                        val isIgnoredClone = !user.isManaged && user.id > 0
                                        Text(
                                            text = buildString {
                                                append("User ${user.id}: ${user.name.ifBlank { "Unnamed" }} — ${user.userType}")
                                                if (isIgnoredClone) append(" (Ignored — not a Work Profile)")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isIgnoredClone) Color(0xFFB45309) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Profile switcher strictly filtered to genuine Managed Work Profiles
                val managedUsers = uiState.androidUsers.filter { it.isManaged && it.id > 0 }
                if (managedUsers.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        managedUsers.forEach { user ->
                            FilterChip(
                                selected = user.id == uiState.activeWorkUserId,
                                onClick = { viewModel.selectWorkUser(user.id) },
                                label = { Text("Work User ${user.id} (${user.name})") }
                            )
                        }
                    }
                }

                TabRow(selectedTabIndex = selectedTab) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Work Apps (${workApps.size})") })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("GMS & IME Fix") })
                    Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Log") })
                }

                when (selectedTab) {
                    0 -> WorkAppsTab(
                        apps = workApps,
                        searchQuery = searchQuery,
                        onSearchChange = { searchQuery = it },
                        onLaunch = viewModel::launchWorkApp,
                        onToggleFreeze = viewModel::toggleFreezeWorkApp,
                        onRemove = viewModel::removeAppFromWork
                    )
                    1 -> RepairAndImeTab(
                        uiState = uiState,
                        activeUserType = activeUser.userType,
                        activeProfileOwner = activeUser.profileOwner,
                        activeUserRunning = activeUser.isRunning,
                        onBindProfileOwner = viewModel::bindAsProfileOwner,
                        onRepairAll = viewModel::repairWorkEnvironment,
                        onToggleUserRunning = viewModel::toggleWorkUserRunning,
                        onClonePackage = viewModel::cloneAppToWork,
                        onEnableIme = viewModel::enableImeForWork,
                        onRequestRemoveProfile = { showRemoveConfirm = true }
                    )
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        item {
                            Text(
                                text = uiState.workActionLog.ifBlank { "No Shizuku commands run yet." },
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCloneSheet) {
        var sheetQuery by remember { mutableStateOf("") }
        val filteredCloneable = remember(cloneableApps, sheetQuery) {
            if (sheetQuery.isBlank()) cloneableApps
            else cloneableApps.filter {
                it.label.contains(sheetQuery.trim(), ignoreCase = true) ||
                    it.packageName.contains(sheetQuery.trim(), ignoreCase = true)
            }
        }
        ModalBottomSheet(onDismissRequest = { showCloneSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Clone App to User ${uiState.activeWorkUserId}", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = sheetQuery,
                    onValueChange = { sheetQuery = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    placeholder = { Text("Search installed apps") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier.height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredCloneable, key = { it.packageName }) { app ->
                        Card(
                            onClick = {
                                viewModel.cloneAppToWork(app.packageName)
                                showCloneSheet = false
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppIconBitmap(app)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("Clone", color = WasmdroidPalette.OlivePrimary, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRemoveConfirm) {
        AlertDialog(
            onDismissRequest = { showRemoveConfirm = false },
            title = { Text("Remove Work Profile ${uiState.activeWorkUserId}?") },
            text = { Text("This deletes all cloned apps and data stored inside User ${uiState.activeWorkUserId}. Primary User 0 data is untouched.") },
            confirmButton = {
                TextButton(onClick = {
                    showRemoveConfirm = false
                    viewModel.removeCurrentWorkProfile()
                }) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ShizukuStatusCard(
    state: ShizukuConnectionState,
    serviceUid: Int?,
    onRequestPermission: () -> Unit,
    onOpenShizukuApp: () -> Unit,
    onRefresh: () -> Unit
) {
    val isOk = state == ShizukuConnectionState.CONNECTED
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isOk) Color(0xFFE7F2DF) else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = if (isOk) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                    contentDescription = null,
                    tint = if (isOk) WasmdroidPalette.OlivePrimary else Color(0xFFD97706)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = when (state) {
                            ShizukuConnectionState.CONNECTED -> "Shizuku Connected (UID ${serviceUid ?: "?"})"
                            ShizukuConnectionState.PERMISSION_REQUIRED -> "Shizuku Permission Needed"
                            ShizukuConnectionState.CONNECTING -> "Binding Shizuku UserService…"
                            ShizukuConnectionState.NOT_RUNNING -> "Shizuku Not Running"
                            ShizukuConnectionState.CHECKING -> "Checking Shizuku…"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFF1A1C22)
                    )
                    Text(
                        text = when (state) {
                            ShizukuConnectionState.CONNECTED -> "Privileged pm / am / ime / appops bridge active"
                            ShizukuConnectionState.PERMISSION_REQUIRED -> "Tap Allow to grant Shizuku API access"
                            else -> "Start Shizuku via Wireless Debugging, then tap Retry"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF424650)
                    )
                }
            }
            when (state) {
                ShizukuConnectionState.PERMISSION_REQUIRED -> {
                    Button(onClick = onRequestPermission) { Text("Allow") }
                }
                ShizukuConnectionState.NOT_RUNNING -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = onOpenShizukuApp) { Text("Open") }
                        Button(onClick = onRefresh) { Text("Retry") }
                    }
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun WorkAppsTab(
    apps: List<WorkAppEntry>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onLaunch: (String) -> Unit,
    onToggleFreeze: (String, Boolean) -> Unit,
    onRemove: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            placeholder = { Text("Filter work profile apps") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(apps, key = { it.packageName }) { app ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    onClick = { onLaunch(app.packageName) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconBitmap(app)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.label + if (app.isFrozen) " (Frozen)" else "",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = app.packageName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onLaunch(app.packageName) }) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Launch", tint = WasmdroidPalette.OlivePrimary)
                        }
                        IconButton(onClick = { onToggleFreeze(app.packageName, !app.isFrozen) }) {
                            Icon(
                                imageVector = if (app.isFrozen) Icons.Filled.AcUnit else Icons.Outlined.AcUnit,
                                contentDescription = if (app.isFrozen) "Unfreeze" else "Freeze",
                                tint = if (app.isFrozen) Color(0xFF0284C7) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!app.isSystemCore) {
                            IconButton(onClick = { onRemove(app.packageName) }) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove from Work")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RepairAndImeTab(
    uiState: WasmdroidUiState,
    activeUserType: String,
    activeProfileOwner: String,
    activeUserRunning: Boolean,
    onBindProfileOwner: () -> Unit,
    onRepairAll: () -> Unit,
    onToggleUserRunning: (Boolean) -> Unit,
    onClonePackage: (String) -> Unit,
    onEnableIme: (String, Boolean) -> Unit,
    onRequestRemoveProfile: () -> Unit
) {
    val isOurOwner = activeProfileOwner.contains("WorkProfileAdminReceiver")
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Profile Ownership & Type",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Type: $activeUserType",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Profile Owner: ${activeProfileOwner.ifBlank { "Unbound (no DeviceAdmin owner)" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isOurOwner) WasmdroidPalette.OlivePrimary else Color(0xFFB45309)
                    )
                    if (!isOurOwner) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = onBindProfileOwner,
                            enabled = !uiState.isWorkBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bind_profile_owner_button")
                        ) {
                            Text("Bind Wasmdroid as Profile Owner")
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFE7F2DF))) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Meizu / FlymeOS Work Profile Repair",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFF14210B)
                    )
                    Text(
                        text = "Automatically installs & enables Google Play Services, Play Store, System WebView, PermissionController, unblocks background AppOps, and enables all keyboards in User ${uiState.activeWorkUserId}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF283A1E)
                    )
                    Button(
                        onClick = onRepairAll,
                        enabled = !uiState.isWorkBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("repair_work_env_button")
                    ) {
                        Icon(Icons.Filled.Build, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Repair GMS, WebView & Keyboards Now")
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onToggleUserRunning(!activeUserRunning) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.PowerSettingsNew, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (activeUserRunning) "Freeze Profile" else "Start Profile")
                }
                OutlinedButton(
                    onClick = onRequestRemoveProfile,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Remove Profile", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        item {
            Text("Google Play Services & Core Runtime", style = MaterialTheme.typography.titleMedium)
        }
        items(uiState.coreDependencies, key = { it.packageName }) { dep ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(dep.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${dep.packageName} • ${if (dep.enabledInWork) "Ready" else if (dep.installedInWork) "Disabled" else "Missing in User ${uiState.activeWorkUserId}"}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    if (!dep.enabledInWork) {
                        Button(onClick = { onClonePackage(dep.packageName) }) {
                            Text("Enable")
                        }
                    } else {
                        Icon(Icons.Filled.CheckCircle, contentDescription = "Ready", tint = WasmdroidPalette.OlivePrimary)
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Keyboard, contentDescription = null, tint = WasmdroidPalette.OlivePrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Work Profile Keyboards (IME)", style = MaterialTheme.typography.titleMedium)
            }
        }
        items(uiState.allImes, key = { it }) { imeId ->
            val isEnabled = uiState.enabledWorkImes.contains(imeId)
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = imeId.substringBefore("/"),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (isEnabled) "Enabled in User ${uiState.activeWorkUserId}" else "Not enabled in Work Profile",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Button(onClick = { onEnableIme(imeId, true) }) {
                        Text(if (isEnabled) "Set Active" else "Enable & Set")
                    }
                }
            }
        }
    }
}

@Composable
private fun AppIconBitmap(app: WorkAppEntry) {
    if (app.icon != null) {
        Image(
            bitmap = app.icon.asImageBitmap(),
            contentDescription = app.label,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
        )
    } else {
        Icon(
            imageVector = Icons.Outlined.AdminPanelSettings,
            contentDescription = app.label,
            modifier = Modifier.size(40.dp),
            tint = WasmdroidPalette.OlivePrimary
        )
    }
}
