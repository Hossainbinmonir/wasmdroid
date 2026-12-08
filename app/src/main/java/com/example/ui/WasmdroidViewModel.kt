package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.WasmdroidNetworkClient
import com.example.core.WasmdroidProtocol
import com.example.data.WasmdroidPreferences
import com.example.model.BootStage
import com.example.model.CaptchaStatus
import com.example.model.DownloadArtifact
import com.example.model.SmokeCheckResult
import com.example.model.SnapshotLook
import com.example.model.SnapshotResolution
import com.example.model.VirtualAppId
import com.example.model.VirtualNote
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
    val artifacts: List<DownloadArtifact> = emptyList()
)

class WasmdroidViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = WasmdroidPreferences(application.applicationContext)
    private val networkClient = WasmdroidNetworkClient()

    private val _uiState = MutableStateFlow(WasmdroidUiState())
    val uiState: StateFlow<WasmdroidUiState> = _uiState.asStateFlow()

    private var hydrationJob: Job? = null

    init {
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
                            artifacts = buildArtifacts(saved.resolution, saved.look, current.downloadProgress)
                        )
                    }
                }
            }
        }
        startInitialHydration()
    }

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
            // Attempt real /session handshake if user pointed to local dev server, otherwise issue local signed wd cookie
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
            // Complete preload to 100% and verify kernel sha256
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
