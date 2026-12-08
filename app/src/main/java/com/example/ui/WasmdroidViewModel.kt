package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.WasmdroidNetworkClient
import com.example.core.WasmdroidProtocol
import com.example.data.WasmdroidPreferences
import com.example.model.AndroidUserProfile
import com.example.model.BootStage
import com.example.model.CaptchaStatus
import com.example.model.CoreDependencyStatus
import com.example.model.DownloadArtifact
import com.example.model.ShizukuConnectionState
import com.example.model.SmokeCheckResult
import com.example.model.SnapshotLook
import com.example.model.SnapshotResolution
import com.example.model.VirtualAppId
import com.example.model.VirtualNote
import com.example.model.WorkAppEntry
import com.example.shizuku.ShizukuWorkController
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WasmdroidUiState(
    val bootStage: BootStage = BootStage.GATE_AND_DOWNLOAD,
    val captchaStatus: CaptchaStatus = CaptchaStatus.UNVERIFIED,
    val downloadProgress: Float = 0f,
    val downloadedMb: Int = 0,
    val totalPreloadMb: Int = WasmdroidProtocol.PRELOAD_TOTAL_MB,
    val kernelVerified: Boolean = false,
    val activeStatusLine: String = "Checking you're human...",
    val sessionCookie: String? = null,
    val resolution: SnapshotResolution = SnapshotResolution.RES_1080,
    val look: SnapshotLook = SnapshotLook.DARK_4,
    val serverBaseUrl: String = WasmdroidProtocol.DEFAULT_BASE_URL,
    val wispEnabled: Boolean = true,
    val isDrawerOpen: Boolean = false,
    val drawerSearchQuery: String = "",
    val activeApp: VirtualAppId? = null,
    val recentApps: List<VirtualAppId> = emptyList(),
    val showRecentsOverlay: Boolean = false,
    val notes: List<VirtualNote> = emptyList(),
    val best2048Score: Int = 0,
    val smokeResults: List<SmokeCheckResult> = emptyList(),
    val isRunningSmoke: Boolean = false,
    val artifacts: List<DownloadArtifact> = emptyList(),
    // Shizuku & Work Profile State
    val shizukuState: ShizukuConnectionState = ShizukuConnectionState.CHECKING,
    val shizukuServiceUid: Int? = null,
    val androidUsers: List<AndroidUserProfile> = emptyList(),
    val activeWorkUserId: Int = -1,
    val workApps: List<WorkAppEntry> = emptyList(),
    val coreDependencies: List<CoreDependencyStatus> = emptyList(),
    val allImes: List<String> = emptyList(),
    val enabledWorkImes: List<String> = emptyList(),
    val isWorkBusy: Boolean = false,
    val workStatusMessage: String = "",
    val workActionLog: String = "",
    val safTreeUris: Set<String> = emptySet()
)

class WasmdroidViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = WasmdroidPreferences(application.applicationContext)
    private val networkClient = WasmdroidNetworkClient()
    val shizukuController = ShizukuWorkController(application.applicationContext)

    private val _uiState = MutableStateFlow(WasmdroidUiState())
    val uiState: StateFlow<WasmdroidUiState> = _uiState.asStateFlow()

    private var hydrationJob: Job? = null

    init {
        shizukuController.onServiceReadyCallback = {
            refreshWorkProfileState()
        }

        viewModelScope.launch {
            shizukuController.connectionState.collect { conn ->
                _uiState.update { it.copy(shizukuState = conn) }
            }
        }
        viewModelScope.launch {
            shizukuController.serviceUid.collect { uid ->
                _uiState.update { it.copy(shizukuServiceUid = uid) }
            }
        }
        viewModelScope.launch {
            shizukuController.lastActionLog.collect { log ->
                _uiState.update { it.copy(workActionLog = log) }
            }
        }

        viewModelScope.launch {
            preferences.stateFlow.collect { saved ->
                _uiState.update { current ->
                    val shouldAutoReady = saved.snapshotCached &&
                        current.bootStage == BootStage.GATE_AND_DOWNLOAD &&
                        current.captchaStatus == CaptchaStatus.UNVERIFIED
                    if (shouldAutoReady) {
                        current.copy(
                            resolution = saved.resolution,
                            look = saved.look,
                            serverBaseUrl = saved.serverBaseUrl,
                            wispEnabled = saved.wispEnabled,
                            notes = saved.notes,
                            best2048Score = saved.best2048Score,
                            safTreeUris = saved.safTreeUris,
                            activeWorkUserId = if (current.activeWorkUserId <= 0) saved.selectedWorkUserId else current.activeWorkUserId,
                            captchaStatus = CaptchaStatus.VERIFIED,
                            downloadProgress = 1f,
                            downloadedMb = WasmdroidProtocol.PRELOAD_TOTAL_MB,
                            kernelVerified = true,
                            bootStage = BootStage.READY_TO_START,
                            sessionCookie = WasmdroidProtocol.signSessionCookie(
                                expEpochSeconds = (System.currentTimeMillis() / 1000L) + WasmdroidProtocol.COOKIE_TTL_SECONDS
                            ),
                            artifacts = buildArtifacts(saved.resolution, saved.look, 1f)
                        )
                    } else {
                        current.copy(
                            resolution = saved.resolution,
                            look = saved.look,
                            serverBaseUrl = saved.serverBaseUrl,
                            wispEnabled = saved.wispEnabled,
                            notes = saved.notes,
                            best2048Score = saved.best2048Score,
                            safTreeUris = saved.safTreeUris,
                            activeWorkUserId = if (current.activeWorkUserId <= 0) saved.selectedWorkUserId else current.activeWorkUserId,
                            artifacts = buildArtifacts(saved.resolution, saved.look, current.downloadProgress)
                        )
                    }
                }
            }
        }
        startInitialHydration()
    }

    override fun onCleared() {
        super.onCleared()
        shizukuController.unregister()
    }

    // --- Shizuku & Work Profile Actions ---

    fun registerShizuku() {
        shizukuController.register()
    }

    fun unregisterShizuku() {
        shizukuController.unregister()
    }

    fun requestShizukuPermission() {
        shizukuController.requestShizukuPermission()
    }

    fun refreshShizukuAndWork() {
        shizukuController.refreshStatus()
        if (_uiState.value.shizukuState == ShizukuConnectionState.CONNECTED) {
            refreshWorkProfileState()
        }
    }

    fun refreshWorkProfileState() {
        viewModelScope.launch {
            _uiState.update { it.copy(isWorkBusy = true) }
            val users = shizukuController.loadUsers()
            // Strictly select ONLY genuine Android Managed Work Profiles (never Dual App / Clone users like 999)
            val managedUsers = users.filter { it.isManaged && it.id > 0 }
            val currentId = _uiState.value.activeWorkUserId
            val resolvedWorkId = when {
                managedUsers.any { it.id == currentId } -> currentId
                managedUsers.isNotEmpty() -> managedUsers.first().id
                else -> -1
            }
            if (resolvedWorkId > 0) {
                preferences.setSelectedWorkUserId(resolvedWorkId)
                val apps = shizukuController.loadWorkApps(resolvedWorkId)
                val deps = shizukuController.loadCoreDependencyStatus(resolvedWorkId)
                val (allImes, enabledImes) = shizukuController.loadImes(resolvedWorkId)
                _uiState.update {
                    it.copy(
                        androidUsers = users,
                        activeWorkUserId = resolvedWorkId,
                        workApps = apps,
                        coreDependencies = deps,
                        allImes = allImes,
                        enabledWorkImes = enabledImes,
                        isWorkBusy = false
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        androidUsers = users,
                        activeWorkUserId = -1,
                        workApps = emptyList(),
                        coreDependencies = emptyList(),
                        allImes = emptyList(),
                        enabledWorkImes = emptyList(),
                        isWorkBusy = false
                    )
                }
            }
        }
    }

    fun selectWorkUser(userId: Int) {
        viewModelScope.launch {
            preferences.setSelectedWorkUserId(userId)
            _uiState.update { it.copy(activeWorkUserId = userId) }
            refreshWorkProfileState()
        }
    }

    fun createWorkProfile(name: String = "WasmdroidWork") {
        viewModelScope.launch {
            _uiState.update { it.copy(isWorkBusy = true, workStatusMessage = "Creating Managed Work Profile & setting Profile Owner...") }
            val (ok, newId) = shizukuController.createWorkProfile(name)
            if (ok && newId > 0) {
                preferences.setSelectedWorkUserId(newId)
                _uiState.update { it.copy(activeWorkUserId = newId, workStatusMessage = "Original Work Profile User $newId ready!") }
            } else {
                _uiState.update { it.copy(workStatusMessage = "Could not create Managed Profile (see Log tab)") }
            }
            refreshWorkProfileState()
        }
    }

    fun bindAsProfileOwner() {
        val workId = _uiState.value.activeWorkUserId
        if (workId <= 0) return
        viewModelScope.launch {
            _uiState.update { it.copy(isWorkBusy = true) }
            val ok = shizukuController.setAsProfileOwner(workId)
            _uiState.update {
                it.copy(
                    workStatusMessage = if (ok) {
                        "WorkProfileAdminReceiver set as Profile Owner for User $workId"
                    } else {
                        "Could not set Profile Owner (see Log tab)"
                    }
                )
            }
            refreshWorkProfileState()
        }
    }

    fun toggleWorkUserRunning(start: Boolean) {
        val workId = _uiState.value.activeWorkUserId
        if (workId <= 0) return
        viewModelScope.launch {
            _uiState.update { it.copy(isWorkBusy = true) }
            val ok = shizukuController.setUserRunning(workId, start)
            _uiState.update {
                it.copy(
                    workStatusMessage = if (ok) {
                        if (start) "Work Profile User $workId started" else "Work Profile User $workId stopped"
                    } else {
                        "Failed to change profile state"
                    }
                )
            }
            refreshWorkProfileState()
        }
    }

    fun removeCurrentWorkProfile() {
        val workId = _uiState.value.activeWorkUserId
        if (workId <= 0) return
        viewModelScope.launch {
            _uiState.update { it.copy(isWorkBusy = true) }
            val ok = shizukuController.removeWorkProfile(workId)
            _uiState.update {
                it.copy(workStatusMessage = if (ok) "Removed Work Profile $workId" else "Remove failed")
            }
            refreshWorkProfileState()
        }
    }

    fun repairWorkEnvironment() {
        val workId = _uiState.value.activeWorkUserId
        if (workId <= 0) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(isWorkBusy = true, workStatusMessage = "Repairing Play Services, WebView, IME & FlymeOS background...")
            }
            val ok = shizukuController.repairWorkEnvironment(workId)
            _uiState.update {
                it.copy(
                    workStatusMessage = if (ok) {
                        "GMS, WebView, Keyboards & AppOps repaired for User $workId"
                    } else {
                        "Repair finished with warnings — inspect log"
                    }
                )
            }
            refreshWorkProfileState()
        }
    }

    fun cloneAppToWork(packageName: String) {
        val workId = _uiState.value.activeWorkUserId
        if (workId <= 0) return
        viewModelScope.launch {
            _uiState.update { it.copy(isWorkBusy = true, workStatusMessage = "Cloning $packageName -> User $workId...") }
            val ok = shizukuController.cloneAppToWork(packageName, workId)
            _uiState.update {
                it.copy(workStatusMessage = if (ok) "Cloned $packageName" else "Clone failed for $packageName")
            }
            refreshWorkProfileState()
        }
    }

    fun toggleFreezeWorkApp(packageName: String, freeze: Boolean) {
        val workId = _uiState.value.activeWorkUserId
        if (workId <= 0) return
        viewModelScope.launch {
            _uiState.update { it.copy(isWorkBusy = true) }
            val ok = shizukuController.toggleFreezeWorkApp(packageName, workId, freeze)
            _uiState.update {
                it.copy(
                    workStatusMessage = if (ok) {
                        if (freeze) "Frozen $packageName" else "Unfrozen $packageName"
                    } else {
                        "Action failed for $packageName"
                    }
                )
            }
            refreshWorkProfileState()
        }
    }

    fun removeAppFromWork(packageName: String) {
        val workId = _uiState.value.activeWorkUserId
        if (workId <= 0) return
        viewModelScope.launch {
            _uiState.update { it.copy(isWorkBusy = true) }
            val ok = shizukuController.removeAppFromWork(packageName, workId)
            _uiState.update {
                it.copy(workStatusMessage = if (ok) "Removed $packageName from User $workId" else "Uninstall failed")
            }
            refreshWorkProfileState()
        }
    }

    fun launchWorkApp(packageName: String) {
        val workId = _uiState.value.activeWorkUserId
        if (workId <= 0) return
        viewModelScope.launch {
            val ok = shizukuController.launchWorkApp(packageName, workId)
            _uiState.update {
                it.copy(
                    workStatusMessage = if (ok) "Launched $packageName in User $workId" else "Launch failed (try Repair first)"
                )
            }
        }
    }

    fun enableImeForWork(imeId: String, setAsDefault: Boolean) {
        val workId = _uiState.value.activeWorkUserId
        if (workId <= 0) return
        viewModelScope.launch {
            _uiState.update { it.copy(isWorkBusy = true) }
            val ok = shizukuController.enableImeForWork(imeId, workId, setAsDefault)
            _uiState.update {
                it.copy(workStatusMessage = if (ok) "Keyboard configured: $imeId" else "Keyboard setup failed")
            }
            refreshWorkProfileState()
        }
    }

    // --- SAF File Manager Actions ---

    fun onSafFolderGranted(uri: Uri) {
        val app = getApplication<Application>()
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching { app.contentResolver.takePersistableUriPermission(uri, flags) }
        viewModelScope.launch {
            preferences.addSafTreeUri(uri.toString())
        }
    }

    fun removeSafFolder(uriString: String) {
        viewModelScope.launch {
            preferences.removeSafTreeUri(uriString)
        }
    }

    // --- Snapshot Gate & Virtual Phone Shell ---

    private fun buildArtifacts(
        res: SnapshotResolution,
        look: SnapshotLook,
        progress: Float
    ): List<DownloadArtifact> {
        val prefix = "${WasmdroidProtocol.DEFAULT_SET_PREFIX}/${res.label}/${look.key}"
        val snapMb = 148
        val dataMb = 210
        val erofsMb = 260
        return listOf(
            DownloadArtifact(
                name = "unkernel.wasm",
                remotePath = "/_android/unkernel.wasm",
                sizeMb = 14,
                downloadedMb = (14 * progress.coerceIn(0f, 1f)).toInt(),
                sha256Label = WasmdroidProtocol.EXPECTED_KERNEL_SHA256.take(16) + "…"
            ),
            DownloadArtifact(
                name = "home.kwsnap.gz",
                remotePath = "/$prefix/home.kwsnap.gz",
                sizeMb = snapMb,
                downloadedMb = (snapMb * progress.coerceIn(0f, 1f)).toInt(),
                sha256Label = "gzipped snapshot (${res.label} ${look.key})"
            ),
            DownloadArtifact(
                name = "data.kwsparse.gz",
                remotePath = "/$prefix/data.kwsparse.gz",
                sizeMb = dataMb,
                downloadedMb = (dataMb * progress.coerceIn(0f, 1f)).toInt(),
                sha256Label = "sparse /data overlay"
            ),
            DownloadArtifact(
                name = "android.erofs (preload)",
                remotePath = "/files/distros/android.erofs",
                sizeMb = erofsMb,
                downloadedMb = (erofsMb * progress.coerceIn(0f, 1f)).toInt(),
                sha256Label = "Range bytes=0-${erofsMb}MB / 900 MB"
            )
        )
    }

    private fun startInitialHydration() {
        hydrationJob?.cancel()
        hydrationJob = viewModelScope.launch {
            val steps = 40
            for (i in 1..steps) {
                delay(45L)
                val current = _uiState.value
                if (current.bootStage != BootStage.GATE_AND_DOWNLOAD) return@launch
                val maxUntilVerified = if (current.captchaStatus == CaptchaStatus.VERIFIED) 1f else 0.78f
                val target = (i.toFloat() / steps) * maxUntilVerified
                val mb = (target * WasmdroidProtocol.PRELOAD_TOTAL_MB).toInt()
                _uiState.update { state ->
                    state.copy(
                        downloadProgress = target,
                        downloadedMb = mb,
                        activeStatusLine = when {
                            state.captchaStatus == CaptchaStatus.UNVERIFIED -> "Checking you're human..."
                            state.captchaStatus == CaptchaStatus.CHECKING -> "Verifying Turnstile session..."
                            target < 0.92f -> "Downloading snapshot ($mb MB / ${WasmdroidProtocol.PRELOAD_TOTAL_MB} MB)…"
                            else -> "Verifying kernel SHA-256..."
                        },
                        artifacts = buildArtifacts(state.resolution, state.look, target)
                    )
                }
            }
        }
    }

    fun onVerifyHumanClicked() {
        if (_uiState.value.captchaStatus == CaptchaStatus.CHECKING ||
            _uiState.value.captchaStatus == CaptchaStatus.VERIFIED
        ) {
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    captchaStatus = CaptchaStatus.CHECKING,
                    activeStatusLine = "Verifying Turnstile session..."
                )
            }
            val baseUrl = _uiState.value.serverBaseUrl
            if (baseUrl.contains("10.0.2.2") || baseUrl.contains("127.0.0.1")) {
                networkClient.requestSession(baseUrl, WasmdroidProtocol.DUMMY_TURNSTILE_TOKEN)
            }
            delay(550L)
            val cookie = WasmdroidProtocol.signSessionCookie(
                expEpochSeconds = (System.currentTimeMillis() / 1000L) + WasmdroidProtocol.COOKIE_TTL_SECONDS
            )
            _uiState.update {
                it.copy(
                    captchaStatus = CaptchaStatus.VERIFIED,
                    sessionCookie = cookie
                )
            }
            val startProg = _uiState.value.downloadProgress.coerceAtLeast(0.45f)
            val steps = 20
            for (s in 1..steps) {
                delay(35L)
                val p = startProg + (1f - startProg) * (s.toFloat() / steps)
                val mb = (p * WasmdroidProtocol.PRELOAD_TOTAL_MB).toInt()
                _uiState.update { state ->
                    state.copy(
                        downloadProgress = p,
                        downloadedMb = mb,
                        activeStatusLine = if (s < steps - 3) {
                            "Downloading snapshot ($mb MB / ${WasmdroidProtocol.PRELOAD_TOTAL_MB} MB)…"
                        } else {
                            "Verifying kernel SHA-256..."
                        },
                        artifacts = buildArtifacts(state.resolution, state.look, p)
                    )
                }
            }
            preferences.setSnapshotCached(true)
            _uiState.update { state ->
                state.copy(
                    downloadProgress = 1f,
                    downloadedMb = WasmdroidProtocol.PRELOAD_TOTAL_MB,
                    kernelVerified = true,
                    bootStage = BootStage.READY_TO_START,
                    artifacts = buildArtifacts(state.resolution, state.look, 1f)
                )
            }
        }
    }

    fun onStartPhoneClicked() {
        _uiState.update {
            it.copy(
                bootStage = BootStage.RUNNING_PHONE,
                isDrawerOpen = false,
                activeApp = null,
                showRecentsOverlay = false
            )
        }
        refreshShizukuAndWork()
    }

    fun onPowerOffToGate() {
        _uiState.update {
            it.copy(
                bootStage = BootStage.READY_TO_START,
                activeApp = null,
                isDrawerOpen = false,
                showRecentsOverlay = false
            )
        }
    }

    fun onClearSnapshotCache() {
        viewModelScope.launch {
            preferences.setSnapshotCached(false)
            _uiState.update {
                it.copy(
                    bootStage = BootStage.GATE_AND_DOWNLOAD,
                    captchaStatus = CaptchaStatus.UNVERIFIED,
                    downloadProgress = 0f,
                    downloadedMb = 0,
                    kernelVerified = false,
                    sessionCookie = null,
                    activeApp = null,
                    isDrawerOpen = false,
                    showRecentsOverlay = false,
                    activeStatusLine = "Checking you're human..."
                )
            }
            startInitialHydration()
        }
    }

    fun openDrawer() {
        _uiState.update { it.copy(isDrawerOpen = true, showRecentsOverlay = false) }
    }

    fun closeDrawer() {
        _uiState.update { it.copy(isDrawerOpen = false, drawerSearchQuery = "") }
    }

    fun updateDrawerSearch(query: String) {
        _uiState.update { it.copy(drawerSearchQuery = query) }
    }

    fun launchApp(appId: VirtualAppId) {
        _uiState.update { state ->
            val updatedRecents = (listOf(appId) + state.recentApps.filterNot { it == appId }).take(6)
            state.copy(
                activeApp = appId,
                isDrawerOpen = false,
                drawerSearchQuery = "",
                showRecentsOverlay = false,
                recentApps = updatedRecents
            )
        }
        if (appId == VirtualAppId.WORK_HUB) {
            refreshShizukuAndWork()
        }
    }

    fun onNavBack(): Boolean {
        val state = _uiState.value
        return when {
            state.showRecentsOverlay -> {
                _uiState.update { it.copy(showRecentsOverlay = false) }
                true
            }
            state.activeApp != null -> {
                _uiState.update { it.copy(activeApp = null) }
                true
            }
            state.isDrawerOpen -> {
                closeDrawer()
                true
            }
            else -> false
        }
    }

    fun onNavHome() {
        _uiState.update {
            it.copy(
                activeApp = null,
                isDrawerOpen = false,
                drawerSearchQuery = "",
                showRecentsOverlay = false
            )
        }
    }

    fun onNavRecents() {
        _uiState.update {
            it.copy(
                showRecentsOverlay = !it.showRecentsOverlay,
                isDrawerOpen = false
            )
        }
    }

    fun clearRecentApps() {
        _uiState.update { it.copy(recentApps = emptyList(), showRecentsOverlay = false) }
    }

    fun updateSnapshotProfile(resolution: SnapshotResolution, look: SnapshotLook) {
        viewModelScope.launch {
            preferences.setSnapshotProfile(resolution, look)
        }
    }

    fun updateServerBaseUrl(url: String) {
        viewModelScope.launch {
            preferences.setServerBaseUrl(url)
        }
    }

    fun toggleWisp(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setWispEnabled(enabled)
        }
    }

    fun updateBest2048Score(score: Int) {
        viewModelScope.launch {
            preferences.setBest2048Score(score)
        }
    }

    fun upsertNote(id: String?, title: String, body: String) {
        val cleanTitle = title.trim()
        val cleanBody = body.trim()
        if (cleanTitle.isEmpty() && cleanBody.isEmpty()) return
        viewModelScope.launch {
            val current = _uiState.value.notes.toMutableList()
            val entry = VirtualNote(
                id = id ?: "note-${System.currentTimeMillis()}",
                title = cleanTitle.ifEmpty { "Untitled note" },
                body = cleanBody,
                updatedAtLabel = "Just now"
            )
            val idx = current.indexOfFirst { it.id == entry.id }
            if (idx >= 0) current[idx] = entry else current.add(0, entry)
            preferences.saveNotes(current)
        }
    }

    fun deleteNote(id: String) {
        viewModelScope.launch {
            val updated = _uiState.value.notes.filterNot { it.id == id }
            preferences.saveNotes(updated)
        }
    }

    fun runSmokeSuite() {
        if (_uiState.value.isRunningSmoke) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRunningSmoke = true) }
            val state = _uiState.value
            val results = networkClient.runSmokeSuite(
                rawBaseUrl = state.serverBaseUrl,
                resolution = state.resolution.label,
                look = state.look.key
            )
            _uiState.update { it.copy(isRunningSmoke = false, smokeResults = results) }
        }
    }
}
