package com.example.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.IBinder
import android.os.UserHandle
import android.os.UserManager
import com.example.model.AndroidUserProfile
import com.example.model.CoreDependencyStatus
import com.example.model.ShizukuConnectionState
import com.example.model.WorkAppEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import rikka.shizuku.Shizuku

class ShizukuWorkController(private val context: Context) {

    private var userService: IWorkProfileService? = null
    private var serviceBound = false

    private val _connectionState = MutableStateFlow(ShizukuConnectionState.CHECKING)
    val connectionState: StateFlow<ShizukuConnectionState> = _connectionState.asStateFlow()

    private val _serviceUid = MutableStateFlow<Int?>(null)
    val serviceUid: StateFlow<Int?> = _serviceUid.asStateFlow()

    private val _lastActionLog = MutableStateFlow("")
    val lastActionLog: StateFlow<String> = _lastActionLog.asStateFlow()

    private val userServiceArgs by lazy {
        Shizuku.UserServiceArgs(
            ComponentName(context.packageName, WorkProfileUserService::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("work_profile_svc")
            .version(1)
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            userService = IWorkProfileService.Stub.asInterface(service)
            serviceBound = true
            _serviceUid.value = runCatching { userService?.serviceUid }.getOrNull()
            _connectionState.value = ShizukuConnectionState.CONNECTED
            onServiceReadyCallback?.invoke()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            userService = null
            serviceBound = false
            _serviceUid.value = null
            refreshStatus()
        }
    }

    var onServiceReadyCallback: (() -> Unit)? = null

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshStatus()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        userService = null
        serviceBound = false
        _serviceUid.value = null
        _connectionState.value = ShizukuConnectionState.NOT_RUNNING
    }

    private val permissionResultListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == SHIZUKU_PERMISSION_REQ_CODE) {
                if (grantResult == PackageManager.PERMISSION_GRANTED) {
                    bindServiceIfReady()
                } else {
                    _connectionState.value = ShizukuConnectionState.PERMISSION_REQUIRED
                }
            }
        }

    fun register() {
        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permissionResultListener)
        refreshStatus()
    }

    fun unregister() {
        Shizuku.removeBinderReceivedListener(binderReceivedListener)
        Shizuku.removeBinderDeadListener(binderDeadListener)
        Shizuku.removeRequestPermissionResultListener(permissionResultListener)
        if (serviceBound) {
            runCatching { Shizuku.unbindUserService(userServiceArgs, serviceConnection, true) }
            serviceBound = false
            userService = null
        }
    }

    fun refreshStatus() {
        if (!Shizuku.pingBinder()) {
            _connectionState.value = ShizukuConnectionState.NOT_RUNNING
            return
        }
        if (Shizuku.isPreV11()) {
            _connectionState.value = ShizukuConnectionState.NOT_RUNNING
            return
        }
        val granted = runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        if (!granted) {
            _connectionState.value = ShizukuConnectionState.PERMISSION_REQUIRED
            return
        }
        if (serviceBound && userService != null) {
            _connectionState.value = ShizukuConnectionState.CONNECTED
        } else {
            bindServiceIfReady()
        }
    }

    fun requestShizukuPermission() {
        if (!Shizuku.pingBinder()) {
            _connectionState.value = ShizukuConnectionState.NOT_RUNNING
            return
        }
        runCatching {
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                bindServiceIfReady()
            } else {
                Shizuku.requestPermission(SHIZUKU_PERMISSION_REQ_CODE)
            }
        }
    }

    private fun bindServiceIfReady() {
        if (serviceBound && userService != null) {
            _connectionState.value = ShizukuConnectionState.CONNECTED
            return
        }
        _connectionState.value = ShizukuConnectionState.CONNECTING
        runCatching {
            Shizuku.bindUserService(userServiceArgs, serviceConnection)
        }.onFailure {
            _connectionState.value = ShizukuConnectionState.PERMISSION_REQUIRED
            _lastActionLog.value = "Bind failed: ${it.message}"
        }
    }

    fun buildOfficialProvisionIntent(): android.content.Intent {
        return android.content.Intent(android.app.admin.DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE).apply {
            putExtra(
                android.app.admin.DevicePolicyManager.EXTRA_PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME,
                ComponentName(context, WorkProfileAdminReceiver::class.java)
            )
            putExtra(
                android.app.admin.DevicePolicyManager.EXTRA_PROVISIONING_SKIP_ENCRYPTION,
                true
            )
        }
    }

    suspend fun loadUsers(): List<AndroidUserProfile> = withContext(Dispatchers.IO) {
        val svc = userService ?: return@withContext emptyList()
        val raw = runCatching { svc.usersJson }.getOrNull() ?: return@withContext emptyList()
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return@withContext emptyList()
        val arr = json.optJSONArray("users") ?: return@withContext emptyList()
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    AndroidUserProfile(
                        id = obj.getInt("id"),
                        name = obj.optString("name", "User ${obj.getInt("id")}"),
                        userType = obj.optString("userType", ""),
                        isManaged = obj.optBoolean("isManaged", false),
                        isRunning = obj.optBoolean("isRunning", false),
                        profileOwner = obj.optString("profileOwner", "")
                    )
                )
            }
        }
    }

    suspend fun createWorkProfile(name: String): Pair<Boolean, Int> = withContext(Dispatchers.IO) {
        val svc = userService ?: return@withContext false to -1
        val raw = runCatching { svc.createWorkProfile(name, context.packageName) }.getOrNull()
            ?: return@withContext false to -1
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return@withContext false to -1
        _lastActionLog.value = obj.optString("log", raw)
        obj.optBoolean("ok", false) to obj.optInt("userId", -1)
    }

    suspend fun setAsProfileOwner(userId: Int): Boolean = withContext(Dispatchers.IO) {
        val svc = userService ?: return@withContext false
        val raw = runCatching { svc.setAsProfileOwner(userId, context.packageName) }.getOrNull()
            ?: return@withContext false
        val obj = runCatching { JSONObject(raw) }.getOrNull()
        _lastActionLog.value = obj?.optString("log", raw) ?: raw
        obj?.optBoolean("ok", false) ?: false
    }

    suspend fun setUserRunning(userId: Int, start: Boolean): Boolean = withContext(Dispatchers.IO) {
        val svc = userService ?: return@withContext false
        val raw = runCatching {
            if (start) svc.startUser(userId) else svc.stopUser(userId)
        }.getOrNull() ?: return@withContext false
        val obj = runCatching { JSONObject(raw) }.getOrNull()
        _lastActionLog.value = obj?.optString("log", raw) ?: raw
        obj?.optBoolean("ok", false) ?: false
    }

    suspend fun removeWorkProfile(userId: Int): Boolean = withContext(Dispatchers.IO) {
        val svc = userService ?: return@withContext false
        val raw = runCatching { svc.removeUser(userId) }.getOrNull() ?: return@withContext false
        val obj = runCatching { JSONObject(raw) }.getOrNull()
        _lastActionLog.value = obj?.optString("log", raw) ?: raw
        obj?.optBoolean("ok", false) ?: false
    }

    suspend fun repairWorkEnvironment(userId: Int): Boolean = withContext(Dispatchers.IO) {
        val svc = userService ?: return@withContext false
        val raw = runCatching { svc.repairWorkEnvironment(userId) }.getOrNull()
            ?: return@withContext false
        val obj = runCatching { JSONObject(raw) }.getOrNull()
        _lastActionLog.value = obj?.optString("log", raw) ?: raw
        obj?.optBoolean("ok", false) ?: false
    }

    suspend fun loadWorkApps(workUserId: Int): List<WorkAppEntry> = withContext(Dispatchers.IO) {
        val svc = userService ?: return@withContext emptyList()
        val pm = context.packageManager

        val workPkgsJson = JSONObject(svc.listPackagesForUser(workUserId, false))
        val workPkgArr = workPkgsJson.optJSONArray("packages")
        val workPkgSet = buildSet {
            if (workPkgArr != null) {
                for (i in 0 until workPkgArr.length()) add(workPkgArr.getString(i))
            }
        }

        val disabledJson = JSONObject(svc.listDisabledOrSuspendedForUser(workUserId))
        val disabledArr = disabledJson.optJSONArray("packages")
        val frozenSet = buildSet {
            if (disabledArr != null) {
                for (i in 0 until disabledArr.length()) add(disabledArr.getString(i))
            }
        }

        val user0PkgsJson = JSONObject(svc.listPackagesForUser(0, true))
        val user0Arr = user0PkgsJson.optJSONArray("packages")
        val user0ThirdParty = buildSet {
            if (user0Arr != null) {
                for (i in 0 until user0Arr.length()) add(user0Arr.getString(i))
            }
        }

        val allRelevant = (user0ThirdParty + workPkgSet.filter { pkg ->
            user0ThirdParty.contains(pkg) ||
                pkg == "com.android.vending" ||
                pkg == "com.google.android.gms" ||
                pkg == "com.android.chrome" ||
                pkg == "com.google.android.documentsui"
        }).distinct().sorted()

        allRelevant.map { pkg ->
            val appInfo = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull()
            val label = appInfo?.loadLabel(pm)?.toString() ?: pkg
            val iconBitmap = appInfo?.loadIcon(pm)?.toBitmapOrNull()
            WorkAppEntry(
                packageName = pkg,
                label = label,
                isInstalledInWork = workPkgSet.contains(pkg),
                isFrozen = frozenSet.contains(pkg),
                isSystemCore = !user0ThirdParty.contains(pkg),
                icon = iconBitmap
            )
        }.sortedWith(compareByDescending<WorkAppEntry> { it.isInstalledInWork }.thenBy { it.label.lowercase() })
    }

    suspend fun loadCoreDependencyStatus(workUserId: Int): List<CoreDependencyStatus> =
        withContext(Dispatchers.IO) {
            val svc = userService ?: return@withContext emptyList()
            val user0Raw = svc.listPackagesForUser(0, false)
            val workRaw = svc.listPackagesForUser(workUserId, false)
            val frozenRaw = svc.listDisabledOrSuspendedForUser(workUserId)

            val checks = listOf(
                "com.google.android.gms" to "Google Play Services",
                "com.android.vending" to "Google Play Store",
                "com.google.android.gsf" to "Google Services Framework",
                "com.google.android.trichromelibrary" to "Trichrome Library (Chrome/WebView)",
                "com.google.android.webview" to "Android System WebView",
                "com.android.webview" to "System WebView (AOSP)",
                "com.google.android.permissioncontroller" to "Permission Controller",
                "com.android.providers.downloads" to "Download Manager"
            )
            checks.filter { (pkg, _) -> user0Raw.contains("\"$pkg\"") }
                .map { (pkg, title) ->
                    CoreDependencyStatus(
                        packageName = pkg,
                        title = title,
                        installedInWork = workRaw.contains("\"$pkg\""),
                        enabledInWork = workRaw.contains("\"$pkg\"") && !frozenRaw.contains("\"$pkg\"")
                    )
                }
        }

    suspend fun loadImes(workUserId: Int): Pair<List<String>, List<String>> = withContext(Dispatchers.IO) {
        val svc = userService ?: return@withContext emptyList<String>() to emptyList()
        val allObj = runCatching { JSONObject(svc.listAllImes()) }.getOrNull()
        val enabledObj = runCatching { JSONObject(svc.listEnabledImesForUser(workUserId)) }.getOrNull()
        val all = buildList {
            val arr = allObj?.optJSONArray("imes")
            if (arr != null) for (i in 0 until arr.length()) add(arr.getString(i))
        }
        val enabled = buildList {
            val arr = enabledObj?.optJSONArray("imes")
            if (arr != null) for (i in 0 until arr.length()) add(arr.getString(i))
        }
        all to enabled
    }

    suspend fun cloneAppToWork(packageName: String, workUserId: Int): Boolean = withContext(Dispatchers.IO) {
        val svc = userService ?: return@withContext false
        val raw = runCatching { svc.cloneAndPreparePackage(packageName, workUserId) }.getOrNull()
            ?: return@withContext false
        val obj = runCatching { JSONObject(raw) }.getOrNull()
        _lastActionLog.value = obj?.optString("log", raw) ?: raw
        obj?.optBoolean("ok", false) ?: false
    }

    suspend fun toggleFreezeWorkApp(packageName: String, workUserId: Int, freeze: Boolean): Boolean =
        withContext(Dispatchers.IO) {
            val svc = userService ?: return@withContext false
            val raw = runCatching { svc.setPackageSuspended(packageName, workUserId, freeze) }.getOrNull()
                ?: return@withContext false
            val obj = runCatching { JSONObject(raw) }.getOrNull()
            _lastActionLog.value = obj?.optString("log", raw) ?: raw
            obj?.optBoolean("ok", false) ?: false
        }

    suspend fun removeAppFromWork(packageName: String, workUserId: Int): Boolean =
        withContext(Dispatchers.IO) {
            val svc = userService ?: return@withContext false
            val raw = runCatching { svc.uninstallPackageForUser(packageName, workUserId) }.getOrNull()
                ?: return@withContext false
            val obj = runCatching { JSONObject(raw) }.getOrNull()
            _lastActionLog.value = obj?.optString("log", raw) ?: raw
            obj?.optBoolean("ok", false) ?: false
        }

    suspend fun launchWorkApp(packageName: String, workUserId: Int): Boolean =
        withContext(Dispatchers.IO) {
            // Try Shizuku privileged `am start --user` first (bypasses FlymeOS launcher restrictions)
            val svc = userService
            if (svc != null) {
                val raw = runCatching { svc.launchPackageInUser(packageName, workUserId) }.getOrNull()
                if (raw != null) {
                    val obj = runCatching { JSONObject(raw) }.getOrNull()
                    _lastActionLog.value = obj?.optString("log", raw) ?: raw
                    if (obj?.optBoolean("ok", false) == true) return@withContext true
                }
            }
            // Fallback to Android LauncherApps API for matching managed profile
            withContext(Dispatchers.Main) {
                launchViaLauncherApps(packageName, workUserId)
            }
        }

    suspend fun enableImeForWork(imeId: String, workUserId: Int, setDefault: Boolean): Boolean =
        withContext(Dispatchers.IO) {
            val svc = userService ?: return@withContext false
            val raw = runCatching { svc.enableAndSelectIme(imeId, workUserId, setDefault) }.getOrNull()
                ?: return@withContext false
            val obj = runCatching { JSONObject(raw) }.getOrNull()
            _lastActionLog.value = obj?.optString("log", raw) ?: raw
            obj?.optBoolean("ok", false) ?: false
        }

    private fun launchViaLauncherApps(packageName: String, targetUserId: Int): Boolean {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            ?: return false
        val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
            ?: return false
        val profiles = launcherApps.profiles
        val targetProfile: UserHandle = profiles.firstOrNull { handle ->
            val serial = userManager.getSerialNumberForUser(handle)
            serial.toInt() == targetUserId || handle.hashCode() == targetUserId
        } ?: profiles.lastOrNull() ?: return false

        val activities = launcherApps.getActivityList(packageName, targetProfile)
        val first = activities.firstOrNull() ?: return false
        return runCatching {
            launcherApps.startMainActivity(first.componentName, targetProfile, null, null)
            true
        }.getOrDefault(false)
    }

    private fun Drawable.toBitmapOrNull(): Bitmap? = runCatching {
        if (this is BitmapDrawable && bitmap != null) return bitmap
        val w = intrinsicWidth.coerceIn(48, 128)
        val h = intrinsicHeight.coerceIn(48, 128)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        setBounds(0, 0, canvas.width, canvas.height)
        draw(canvas)
        bmp
    }.getOrNull()

    companion object {
        const val SHIZUKU_PERMISSION_REQ_CODE = 1001
    }
}
