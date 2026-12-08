package com.example.model

import android.graphics.Bitmap
import androidx.compose.runtime.Immutable

enum class BootStage {
    GATE_AND_DOWNLOAD,
    READY_TO_START,
    RUNNING_PHONE
}

enum class CaptchaStatus {
    UNVERIFIED,
    CHECKING,
    VERIFIED,
    FAILED
}

enum class SnapshotResolution(val label: String, val widthPx: Int, val heightPx: Int) {
    RES_1080("1080", 1080, 2400),
    RES_1440("1440", 1440, 3120)
}

enum class SnapshotLook(val key: String, val displayName: String, val cpuCount: Int, val isDark: Boolean) {
    DARK_4("dark", "Dark (4 CPUs)", 4, true),
    LIGHT_4("light", "Light (4 CPUs)", 4, false),
    DARK_8("dark-8", "Dark (8 CPUs)", 8, true),
    LIGHT_8("light-8", "Light (8 CPUs)", 8, false)
}

enum class VirtualAppId(
    val title: String,
    val onHomeScreen: Boolean
) {
    WORK_HUB("Work Space", onHomeScreen = true),
    FILES("Files", onHomeScreen = true),
    FILE_MANAGER("File Manager", onHomeScreen = true),
    NOTES("Notes", onHomeScreen = true),
    CALCULATOR("Calculator", onHomeScreen = true),
    FENNEC("Fennec", onHomeScreen = true),
    GAME_2048("2048", onHomeScreen = true),
    AUDIO_FX("AudioFX", onHomeScreen = false),
    CLOCK("Clock", onHomeScreen = false),
    ETAR("Etar", onHomeScreen = false),
    FOSS_BROWSER("FOSS Browser", onHomeScreen = false),
    GALLERY("Gallery", onHomeScreen = false),
    MUSIC("Music", onHomeScreen = false),
    SETTINGS("Settings", onHomeScreen = false)
}

enum class ShizukuConnectionState {
    CHECKING,
    NOT_RUNNING,
    PERMISSION_REQUIRED,
    CONNECTING,
    CONNECTED
}

@Immutable
data class AndroidUserProfile(
    val id: Int,
    val name: String,
    val userType: String,
    val isManaged: Boolean,
    val isRunning: Boolean,
    val profileOwner: String
)

@Immutable
data class WorkAppEntry(
    val packageName: String,
    val label: String,
    val isInstalledInWork: Boolean,
    val isFrozen: Boolean,
    val isSystemCore: Boolean,
    val icon: Bitmap?
)

@Immutable
data class CoreDependencyStatus(
    val packageName: String,
    val title: String,
    val installedInWork: Boolean,
    val enabledInWork: Boolean
)

@Immutable
data class SafDocumentItem(
    val uriString: String,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val isDirectory: Boolean
)

@Immutable
data class DownloadArtifact(
    val name: String,
    val remotePath: String,
    val sizeMb: Int,
    val downloadedMb: Int,
    val sha256Label: String
)

@Immutable
data class VirtualNote(
    val id: String,
    val title: String,
    val body: String,
    val updatedAtLabel: String
)

@Immutable
data class VirtualFileEntry(
    val name: String,
    val path: String,
    val sizeLabel: String,
    val isDirectory: Boolean,
    val details: String
)

@Immutable
data class SmokeCheckResult(
    val name: String,
    val expected: String,
    val actual: String,
    val passed: Boolean
)
