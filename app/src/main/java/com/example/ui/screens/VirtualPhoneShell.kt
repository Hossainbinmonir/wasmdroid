package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ShizukuConnectionState
import com.example.model.VirtualAppId
import com.example.ui.WasmdroidUiState
import com.example.ui.WasmdroidViewModel
import com.example.ui.apps.BrowserScreen
import com.example.ui.apps.CalculatorScreen
import com.example.ui.apps.ClockVirtualApp
import com.example.ui.apps.EtarCalendarApp
import com.example.ui.apps.FilesAndManagerScreen
import com.example.ui.apps.Game2048Screen
import com.example.ui.apps.AudioFxApp
import com.example.ui.apps.GalleryApp
import com.example.ui.apps.MusicApp
import com.example.ui.apps.NotesScreen
import com.example.ui.apps.SettingsScreen
import com.example.ui.apps.WorkProfileScreen
import com.example.ui.components.VirtualAppIcon
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.WasmdroidPalette
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VirtualPhoneShell(
    uiState: WasmdroidUiState,
    viewModel: WasmdroidViewModel
) {
    BackHandler {
        if (!viewModel.onNavBack()) {
            viewModel.onPowerOffToGate()
        }
    }

    var clockText by remember { mutableStateOf(formatTime()) }
    var dateText by remember { mutableStateOf(formatDate()) }
    LaunchedEffect(Unit) {
        while (true) {
            clockText = formatTime()
            dateText = formatDate()
            delay(15_000L)
        }
    }

    val homeApps = remember { VirtualAppId.entries.filter { it.onHomeScreen } }
    val allApps = remember {
        listOf(
            VirtualAppId.WORK_HUB,
            VirtualAppId.GAME_2048,
            VirtualAppId.AUDIO_FX,
            VirtualAppId.CALCULATOR,
            VirtualAppId.CLOCK,
            VirtualAppId.ETAR,
            VirtualAppId.FENNEC,
            VirtualAppId.FILE_MANAGER,
            VirtualAppId.FILES,
            VirtualAppId.FOSS_BROWSER,
            VirtualAppId.GALLERY,
            VirtualAppId.MUSIC,
            VirtualAppId.NOTES,
            VirtualAppId.SETTINGS
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E1015)),
        contentAlignment = Alignment.Center
    ) {
        // Virtual Android 17 (LineageOS 24) phone viewport with subtle blue frame matching 3-home.png
        Box(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .border(1.5.dp, WasmdroidPalette.PhoneFrameBlue, RoundedCornerShape(12.dp))
                .clip(RoundedCornerShape(12.dp))
                .drawBehind {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                WasmdroidPalette.WallpaperTopLeft,
                                WasmdroidPalette.WallpaperTopRight,
                                WasmdroidPalette.WallpaperMid,
                                WasmdroidPalette.WallpaperBottomRight,
                                WasmdroidPalette.WallpaperBottomLeft
                            ),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height)
                        )
                    )
                }
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Virtual LineageOS Status Bar
                VirtualStatusBar(
                    timeText = clockText,
                    wispEnabled = uiState.wispEnabled,
                    shizukuConnected = uiState.shizukuState == ShizukuConnectionState.CONNECTED,
                    isLightContent = uiState.activeApp != null && uiState.look.isDark
                )

                // Main Phone Screen Viewport
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    // Home Screen
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectVerticalDragGestures { _, dragAmount ->
                                    if (dragAmount < -18f) {
                                        viewModel.openDrawer()
                                    }
                                }
                            }
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = clockText,
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 56.sp,
                            fontWeight = FontWeight.Normal,
                            color = WasmdroidPalette.ClockSlate
                        )
                        Text(
                            text = dateText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = WasmdroidPalette.ClockSlate
                        )
                        Spacer(modifier = Modifier.height(34.dp))

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(22.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(homeApps, key = { it.name }) { app ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { viewModel.launchApp(app) }
                                        .padding(vertical = 4.dp)
                                        .testTag("home_app_${app.name.lowercase()}")
                                ) {
                                    VirtualAppIcon(
                                        appId = app,
                                        circular = false,
                                        size = 56.dp
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = app.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        // Subtle drawer handle pill for tap-accessibility
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { viewModel.openDrawer() }
                                .minimumInteractiveComponentSize()
                                .padding(horizontal = 24.dp, vertical = 8.dp)
                                .testTag("open_drawer_handle"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF474C5B).copy(alpha = 0.55f))
                            )
                        }
                    }

                    // App Drawer Sheet (matching 4-apps.png)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = uiState.isDrawerOpen && uiState.activeApp == null,
                        enter = slideInVertically { it / 2 } + fadeIn(),
                        exit = slideOutVertically { it / 2 } + fadeOut()
                    ) {
                        AppDrawerSheet(
                            apps = allApps,
                            searchQuery = uiState.drawerSearchQuery,
                            onSearchChange = viewModel::updateDrawerSearch,
                            onAppClick = viewModel::launchApp,
                            onCloseDrawer = viewModel::closeDrawer
                        )
                    }

                    // Active Virtual App Viewport
                    AnimatedContent(
                        targetState = uiState.activeApp,
                        label = "active_virtual_app"
                    ) { activeApp ->
                        if (activeApp != null) {
                            Surface(
                                modifier = Modifier.fillMaxSize(),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                when (activeApp) {
                                    VirtualAppId.WORK_HUB -> WorkProfileScreen(
                                        uiState = uiState,
                                        viewModel = viewModel
                                    )
                                    VirtualAppId.GAME_2048 -> Game2048Screen(
                                        bestScore = uiState.best2048Score,
                                        onNewBestScore = viewModel::updateBest2048Score
                                    )
                                    VirtualAppId.CALCULATOR -> CalculatorScreen()
                                    VirtualAppId.NOTES -> NotesScreen(
                                        notes = uiState.notes,
                                        onSaveNote = viewModel::upsertNote,
                                        onDeleteNote = viewModel::deleteNote
                                    )
                                    VirtualAppId.FILES, VirtualAppId.FILE_MANAGER -> FilesAndManagerScreen(
                                        isFileManagerMode = activeApp == VirtualAppId.FILE_MANAGER,
                                        uiState = uiState,
                                        onSafFolderGranted = viewModel::onSafFolderGranted,
                                        onRemoveSafFolder = viewModel::removeSafFolder
                                    )
                                    VirtualAppId.FENNEC, VirtualAppId.FOSS_BROWSER -> BrowserScreen(
                                        browserName = activeApp.title,
                                        wispEnabled = uiState.wispEnabled,
                                        initialUrl = if (activeApp == VirtualAppId.FENNEC) {
                                            uiState.serverBaseUrl
                                        } else {
                                            "https://f-droid.org"
                                        }
                                    )
                                    VirtualAppId.SETTINGS -> SettingsScreen(
                                        uiState = uiState,
                                        onUpdateProfile = viewModel::updateSnapshotProfile,
                                        onUpdateServerUrl = viewModel::updateServerBaseUrl,
                                        onToggleWisp = viewModel::toggleWisp,
                                        onRunSmokeSuite = viewModel::runSmokeSuite,
                                        onClearCache = viewModel::onClearSnapshotCache,
                                        onPowerOff = viewModel::onPowerOffToGate
                                    )
                                    VirtualAppId.CLOCK -> ClockVirtualApp()
                                    VirtualAppId.ETAR -> EtarCalendarApp()
                                    VirtualAppId.AUDIO_FX -> AudioFxApp()
                                    VirtualAppId.MUSIC -> MusicApp()
                                    VirtualAppId.GALLERY -> GalleryApp()
                                }
                            }
                        }
                    }

                    // Recents Switcher Overlay
                    androidx.compose.animation.AnimatedVisibility(
                        visible = uiState.showRecentsOverlay,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        RecentsOverlay(
                            recentApps = uiState.recentApps,
                            onSelectApp = viewModel::launchApp,
                            onClearAll = viewModel::clearRecentApps,
                            onPowerOff = viewModel::onPowerOffToGate,
                            onDismiss = { viewModel.onNavRecents() }
                        )
                    }
                }

                // Classic 3-Button Android Navigation Bar
                VirtualNavigationBar(
                    onBack = {
                        if (!viewModel.onNavBack()) {
                            viewModel.onPowerOffToGate()
                        }
                    },
                    onHome = viewModel::onNavHome,
                    onRecents = viewModel::onNavRecents
                )
            }
        }
    }
}

@Composable
private fun VirtualStatusBar(
    timeText: String,
    wispEnabled: Boolean,
    shizukuConnected: Boolean,
    isLightContent: Boolean
) {
    val tint = if (isLightContent) Color.White else Color(0xFF14161D)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = timeText,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = tint
            )
            Spacer(modifier = Modifier.width(8.dp))
            // LineageOS / unkernel notification badge
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .border(1.5.dp, tint, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("L", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = tint)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = buildString {
                    if (shizukuConnected) append("SHIZUKU • ")
                    append(if (wispEnabled) "WISP" else "OFFLINE")
                },
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = tint.copy(alpha = 0.78f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            // Battery pill matching screenshot 3
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(12.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(tint.copy(alpha = 0.35f))
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("?", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = tint)
        }
    }
}

@Composable
private fun AppDrawerSheet(
    apps: List<VirtualAppId>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onAppClick: (VirtualAppId) -> Unit,
    onCloseDrawer: () -> Unit
) {
    val filtered = remember(apps, searchQuery) {
        if (searchQuery.isBlank()) apps
        else apps.filter { it.title.contains(searchQuery.trim(), ignoreCase = true) }
    }

    Surface(
        color = WasmdroidPalette.DrawerSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 8.dp)
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount > 26f) onCloseDrawer()
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onCloseDrawer)
                    .padding(horizontal = 24.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF2E323D))
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            // Pill Search Bar matching 4-apps.png
            Surface(
                color = WasmdroidPalette.DrawerSearchPill,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = Color(0xFF2B2E38),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search_apps_hint),
                                color = Color(0xFF3E424D),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = TextStyle(
                                color = Color(0xFF1A1C22),
                                fontSize = 15.sp
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("drawer_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear search",
                                tint = Color(0xFF2B2E38)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.no_apps_found),
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFF3E424D)
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(22.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.name }) { app ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onAppClick(app) }
                                .padding(vertical = 4.dp)
                                .testTag("drawer_app_${app.name.lowercase()}")
                        ) {
                            VirtualAppIcon(
                                appId = app,
                                circular = true,
                                size = 56.dp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = app.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF1D2026),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentsOverlay(
    recentApps: List<VirtualAppId>,
    onSelectApp: (VirtualAppId) -> Unit,
    onClearAll: () -> Unit,
    onPowerOff: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD912141A))
            .clickable(onClick = onDismiss)
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.recents_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Row {
                    if (recentApps.isNotEmpty()) {
                        TextButton(onClick = onClearAll) {
                            Text(stringResource(R.string.clear_all_recents), color = Color.White)
                        }
                    }
                    IconButton(onClick = onPowerOff) {
                        Icon(
                            imageVector = Icons.Filled.PowerSettingsNew,
                            contentDescription = "Power off virtual device",
                            tint = Color(0xFFE98A82)
                        )
                    }
                }
            }

            if (recentApps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.recents_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = WasmdroidPalette.GateMutedText
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    items(recentApps, key = { it.name }) { app ->
                        Card(
                            onClick = { onSelectApp(app) },
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF232732)),
                            border = BorderStroke(1.dp, Color(0xFF3A4052))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                VirtualAppIcon(appId = app, circular = true, size = 44.dp)
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Running in LineageOS 24 container",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = WasmdroidPalette.GateMutedText
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onPowerOff,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Suspend & Return to Start Screen")
            }
        }
    }
}

@Composable
private fun VirtualNavigationBar(
    onBack: () -> Unit,
    onHome: () -> Unit,
    onRecents: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0x28FFFFFF))
            .navigationBarsPadding()
            .height(52.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Triangle Back
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onBack)
                .testTag("virtual_nav_back"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(18.dp)) {
                val tri = Path().apply {
                    moveTo(size.width * 0.85f, size.height * 0.12f)
                    lineTo(size.width * 0.15f, size.height * 0.5f)
                    lineTo(size.width * 0.85f, size.height * 0.88f)
                    close()
                }
                drawPath(tri, color = WasmdroidPalette.NavBarIcon)
            }
        }
        // Circle Home
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onHome)
                .testTag("virtual_nav_home"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(18.dp)) {
                drawCircle(color = WasmdroidPalette.NavBarIcon, radius = size.minDimension * 0.44f)
            }
        }
        // Square Recents
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onRecents)
                .testTag("virtual_nav_recents"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(16.dp)) {
                drawRoundRect(
                    color = WasmdroidPalette.NavBarIcon,
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
        }
    }
}

private fun formatTime(): String =
    SimpleDateFormat("H:mm", Locale.getDefault()).format(Date())

private fun formatDate(): String =
    SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date())
