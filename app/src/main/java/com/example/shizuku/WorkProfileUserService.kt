package com.example.shizuku

import android.os.Process
import androidx.annotation.Keep
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.system.exitProcess

@Keep
class WorkProfileUserService : IWorkProfileService.Stub {

    constructor()

    private val pkgRegex = Regex("""^[a-zA-Z0-9_]+(\.[a-zA-Z0-9_]+)+$""")
    private val imeRegex = Regex("""^[a-zA-Z0-9_]+(\.[a-zA-Z0-9_]+)+/[a-zA-Z0-9_.$]+$""")
    private val componentRegex = Regex("""^[a-zA-Z0-9_]+(\.[a-zA-Z0-9_]+)+/[a-zA-Z0-9_.$]+$""")

    override fun destroy() {
        exitProcess(0)
    }

    override fun getServiceUid(): Int = Process.myUid()

    override fun getUsersJson(): String {
        val pmRes = execCmd("pm", "list", "users")
        val dumpsysUser = execCmd("dumpsys", "user").stdout
        val dumpsysDpm = execCmd("dumpsys", "device_policy").stdout

        // Parse user types from dumpsys user (Android 11+)
        val typeById = mutableMapOf<Int, String>()
        var currentParseId = -1
        dumpsysUser.lineSequence().forEach { line ->
            val uMatch = Regex("""UserInfo\{(\d+):""").find(line)
            if (uMatch != null) {
                currentParseId = uMatch.groupValues[1].toIntOrNull() ?: -1
            } else if (currentParseId >= 0 && line.contains("Type:", ignoreCase = true)) {
                val t = line.substringAfter("Type:").trim().substringBefore(" ")
                if (t.isNotEmpty()) typeById[currentParseId] = t
            }
        }

        // Parse Profile Owner per user from dumpsys device_policy
        val ownerById = mutableMapOf<Int, String>()
        var currentDpmUser = -1
        dumpsysDpm.lineSequence().forEach { line ->
            val poHeader = Regex("""Profile Owner\s*\(User\s*(\d+)\)\s*:""", RegexOption.IGNORE_CASE).find(line)
            if (poHeader != null) {
                currentDpmUser = poHeader.groupValues[1].toIntOrNull() ?: -1
            } else if (currentDpmUser >= 0 && line.contains("admin=")) {
                val adminComp = line.substringAfter("admin=").trim().substringBefore(" ").substringBefore("}")
                ownerById[currentDpmUser] = adminComp
                currentDpmUser = -1
            }
        }

        val arr = JSONArray()
        val lineRegex = Regex("""UserInfo\{(\d+):([^:}]*):([0-9a-fA-Fx]+)\}(?:\s+(running))?""")
        pmRes.stdout.lineSequence().forEach { line ->
            val m = lineRegex.find(line) ?: return@forEach
            val id = m.groupValues[1].toIntOrNull() ?: return@forEach
            val name = m.groupValues[2]
            val flagsHex = m.groupValues[3]
            val running = m.groupValues[4].equals("running", ignoreCase = true)
            val flags = flagsHex.removePrefix("0x").toIntOrNull(16) ?: 0
            val rawType = typeById[id] ?: ""

            val isCloneOrDualApp = rawType.contains("CLONE", ignoreCase = true) ||
                name.contains("Dual", ignoreCase = true) ||
                name.contains("Multi-App", ignoreCase = true) ||
                id == 999

            // True Android Managed Work Profile check:
            // Type is android.os.usertype.profile.MANAGED OR (FLAG_MANAGED_PROFILE 0x20 set and NOT a clone/dual app)
            val isManaged = !isCloneOrDualApp && (
                rawType.equals("android.os.usertype.profile.MANAGED", ignoreCase = true) ||
                    (flags and 0x20) != 0 ||
                    ownerById.containsKey(id)
                )

            val friendlyType = when {
                id == 0 -> "Primary (Owner)"
                isManaged -> "Android Work Profile (Managed)"
                isCloneOrDualApp -> "Phone Dual App / Clone"
                else -> rawType.ifBlank { "Secondary User" }
            }

            arr.put(
                JSONObject().apply {
                    put("id", id)
                    put("name", name)
                    put("flagsHex", flagsHex)
                    put("userType", friendlyType)
                    put("isManaged", isManaged)
                    put("isRunning", running)
                    put("profileOwner", ownerById[id] ?: "")
                }
            )
        }
        return JSONObject().apply {
            put("ok", pmRes.exitCode == 0)
            put("raw", pmRes.stdout)
            put("users", arr)
        }.toString()
    }

    override fun createWorkProfile(name: String, hostPackage: String): String {
        val safeName = name.replace(Regex("""[^a-zA-Z0-9 _-]"""), "").trim().ifEmpty { "WorkSpace" }
        val logs = mutableListOf<String>()

        // Try Android 11+ explicit MANAGED profile type first so ROMs never confuse it with CLONE/DualApp
        var res = execCmd(
            "pm", "create-user",
            "--profileOf", "0",
            "--user-type", "android.os.usertype.profile.MANAGED",
            safeName
        )
        logs += "create-user (--user-type MANAGED) [${res.exitCode}]: ${res.combined}"
        if (res.exitCode != 0) {
            res = execCmd("pm", "create-user", "--profileOf", "0", "--managed", safeName)
            logs += "create-user (--managed) [${res.exitCode}]: ${res.combined}"
        }

        val createdId = Regex("""id\s+(\d+)""").find(res.stdout)?.groupValues?.get(1)?.toIntOrNull()
        var ownerBound = false
        if (createdId != null && createdId > 0) {
            val startRes = execCmd("am", "start-user", "-w", createdId.toString())
            logs += "start-user $createdId (${startRes.exitCode}): ${startRes.combined}"

            if (pkgRegex.matches(hostPackage)) {
                val inst = execCmd("pm", "install-existing", "--user", createdId.toString(), hostPackage)
                logs += "install-existing host: ${inst.combined}"
                val receiverComp = "$hostPackage/com.example.shizuku.WorkProfileAdminReceiver"
                val dpmRes = execCmd("dpm", "set-profile-owner", "--user", createdId.toString(), receiverComp)
                logs += "dpm set-profile-owner (${dpmRes.exitCode}): ${dpmRes.combined}"
                ownerBound = dpmRes.exitCode == 0
            }

            val repairRaw = repairWorkEnvironment(createdId)
            logs += "auto-repair: $repairRaw"
        }
        return JSONObject().apply {
            put("ok", res.exitCode == 0 && createdId != null)
            put("userId", createdId ?: -1)
            put("ownerBound", ownerBound)
            put("log", logs.joinToString("\n"))
        }.toString()
    }

    override fun setAsProfileOwner(userId: Int, hostPackage: String): String {
        if (userId <= 0 || !pkgRegex.matches(hostPackage)) {
            return errorJson("Invalid userId or hostPackage")
        }
        val logs = mutableListOf<String>()
        execCmd("am", "start-user", "-w", userId.toString())
        val inst = execCmd("pm", "install-existing", "--user", userId.toString(), hostPackage)
        logs += "install-existing: ${inst.combined}"
        val comp = "$hostPackage/com.example.shizuku.WorkProfileAdminReceiver"
        val dpmRes = execCmd("dpm", "set-profile-owner", "--user", userId.toString(), comp)
        logs += "dpm set-profile-owner: ${dpmRes.combined}"
        return JSONObject().apply {
            put("ok", dpmRes.exitCode == 0)
            put("log", logs.joinToString("\n"))
        }.toString()
    }

    override fun startUser(userId: Int): String {
        if (userId <= 0) return errorJson("Invalid work profile userId")
        val res = execCmd("am", "start-user", "-w", userId.toString())
        return resultJson(res)
    }

    override fun stopUser(userId: Int): String {
        if (userId <= 0) return errorJson("Refusing to stop primary user 0")
        val res = execCmd("am", "stop-user", "-f", userId.toString())
        return resultJson(res)
    }

    override fun removeUser(userId: Int): String {
        if (userId <= 0) return errorJson("Refusing to remove primary user 0")
        val res = execCmd("pm", "remove-user", userId.toString())
        return resultJson(res)
    }

    override fun listPackagesForUser(userId: Int, thirdPartyOnly: Boolean): String {
        if (userId < 0) return errorJson("Invalid userId")
        val args = mutableListOf("pm", "list", "packages", "--user", userId.toString())
        if (thirdPartyOnly) args.add("-3")
        val res = execCmd(*args.toTypedArray())
        val pkgs = res.stdout.lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("package:") }
            .map { it.removePrefix("package:") }
            .sorted()
            .toList()
        return JSONObject().apply {
            put("ok", res.exitCode == 0)
            put("packages", JSONArray(pkgs))
            put("raw", res.stderr)
        }.toString()
    }

    override fun listDisabledOrSuspendedForUser(userId: Int): String {
        if (userId < 0) return errorJson("Invalid userId")
        val disabled = execCmd("pm", "list", "packages", "-d", "--user", userId.toString())
        val suspended = execCmd("cmd", "package", "list", "packages", "--user", userId.toString(), "--match-quarantined")
        val set = linkedSetOf<String>()
        disabled.stdout.lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("package:") }
            .forEach { set.add(it.removePrefix("package:")) }
        suspended.stdout.lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("package:") }
            .forEach { set.add(it.removePrefix("package:")) }
        return JSONObject().apply {
            put("ok", true)
            put("packages", JSONArray(set.toList()))
        }.toString()
    }

    override fun listAllImes(): String {
        val res = execCmd("ime", "list", "-a", "-s")
        val imes = res.stdout.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && it.contains("/") }
            .toList()
        return JSONObject().apply {
            put("ok", res.exitCode == 0)
            put("imes", JSONArray(imes))
        }.toString()
    }

    override fun listEnabledImesForUser(userId: Int): String {
        if (userId < 0) return errorJson("Invalid userId")
        val res = execCmd("ime", "list", "-s", "--user", userId.toString())
        val imes = res.stdout.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && it.contains("/") }
            .toList()
        return JSONObject().apply {
            put("ok", res.exitCode == 0)
            put("imes", JSONArray(imes))
        }.toString()
    }

    override fun cloneAndPreparePackage(packageName: String, userId: Int): String {
        if (!pkgRegex.matches(packageName) || userId <= 0) {
            return errorJson("Invalid package or userId")
        }
        val logs = mutableListOf<String>()
        if (packageName.contains("chrome", ignoreCase = true) || packageName.contains("webview", ignoreCase = true)) {
            ensureSharedWebDependencies(userId, logs)
        }
        val r1 = execCmd("pm", "install-existing", "--user", userId.toString(), packageName)
        logs += "install-existing: ${r1.combined}"
        val r2 = execCmd("pm", "enable", "--user", userId.toString(), packageName)
        logs += "enable: ${r2.combined}"
        val r3 = execCmd("pm", "unsuspend", "--user", userId.toString(), packageName)
        logs += "unsuspend: ${r3.combined}"
        applyBackgroundFixes(packageName, userId, logs)

        val ok = r1.exitCode == 0 || r1.combined.contains("installed", ignoreCase = true)
        return JSONObject().apply {
            put("ok", ok)
            put("log", logs.joinToString("\n"))
        }.toString()
    }

    override fun setPackageSuspended(packageName: String, userId: Int, suspend: Boolean): String {
        if (!pkgRegex.matches(packageName) || userId <= 0) {
            return errorJson("Invalid package or userId")
        }
        val res = if (suspend) {
            val s = execCmd("pm", "suspend", "--user", userId.toString(), packageName)
            if (s.exitCode == 0) s else execCmd("pm", "disable-user", "--user", userId.toString(), packageName)
        } else {
            val u = execCmd("pm", "unsuspend", "--user", userId.toString(), packageName)
            execCmd("pm", "enable", "--user", userId.toString(), packageName)
            u
        }
        return resultJson(res)
    }

    override fun uninstallPackageForUser(packageName: String, userId: Int): String {
        if (!pkgRegex.matches(packageName) || userId <= 0) {
            return errorJson("Invalid package or userId")
        }
        val res = execCmd("pm", "uninstall", "--user", userId.toString(), packageName)
        return resultJson(res)
    }

    override fun launchPackageInUser(packageName: String, userId: Int): String {
        if (!pkgRegex.matches(packageName) || userId < 0) {
            return errorJson("Invalid package or userId")
        }
        val logs = mutableListOf<String>()
        if (userId > 0) {
            val wake = execCmd("am", "start-user", "-w", userId.toString())
            logs += "start-user: ${wake.combined}"
            if (packageName.contains("chrome", ignoreCase = true) || packageName.contains("webview", ignoreCase = true)) {
                ensureSharedWebDependencies(userId, logs)
            }
            execCmd("pm", "unsuspend", "--user", userId.toString(), packageName)
            execCmd("pm", "enable", "--user", userId.toString(), packageName)
            applyBackgroundFixes(packageName, userId, logs)
        }
        val resolve = execCmd(
            "cmd", "package", "resolve-activity", "--brief",
            "--user", userId.toString(),
            "-a", "android.intent.action.MAIN",
            "-c", "android.intent.category.LAUNCHER",
            packageName
        )
        val component = resolve.stdout.lineSequence()
            .map { it.trim() }
            .lastOrNull { componentRegex.matches(it) }

        val launchRes = if (component != null) {
            execCmd(
                "am", "start",
                "--user", userId.toString(),
                "-n", component,
                "-a", "android.intent.action.MAIN",
                "-c", "android.intent.category.LAUNCHER",
                "--activity-brought-to-front"
            )
        } else {
            execCmd(
                "am", "start",
                "--user", userId.toString(),
                "-a", "android.intent.action.MAIN",
                "-c", "android.intent.category.LAUNCHER",
                packageName
            )
        }
        logs += "am start (${launchRes.exitCode}): ${launchRes.combined}"
        return JSONObject().apply {
            put("ok", launchRes.exitCode == 0 && !launchRes.combined.contains("Error:", ignoreCase = true))
            put("component", component ?: "")
            put("log", logs.joinToString("\n"))
        }.toString()
    }

    override fun enableAndSelectIme(imeId: String, userId: Int, setAsDefault: Boolean): String {
        if (!imeRegex.matches(imeId) || userId < 0) {
            return errorJson("Invalid IME id or userId")
        }
        val pkg = imeId.substringBefore("/")
        val logs = mutableListOf<String>()
        if (userId > 0) {
            val inst = execCmd("pm", "install-existing", "--user", userId.toString(), pkg)
            logs += "install-existing $pkg: ${inst.combined}"
            execCmd("pm", "enable", "--user", userId.toString(), pkg)
            execCmd("pm", "unsuspend", "--user", userId.toString(), pkg)
            applyBackgroundFixes(pkg, userId, logs)
        }
        val enable = execCmd("ime", "enable", "--user", userId.toString(), imeId)
        logs += "ime enable: ${enable.combined}"
        if (setAsDefault) {
            val setRes = execCmd("ime", "set", "--user", userId.toString(), imeId)
            logs += "ime set: ${setRes.combined}"
        }
        return JSONObject().apply {
            put("ok", enable.exitCode == 0 || enable.combined.contains("enabled", ignoreCase = true))
            put("log", logs.joinToString("\n"))
        }.toString()
    }

    private fun listAllUser0Packages(): Set<String> {
        val withAll = execCmd("pm", "list", "packages", "-a", "--user", "0")
        val raw = if (withAll.exitCode == 0 && withAll.stdout.isNotBlank()) {
            withAll.stdout
        } else {
            execCmd("pm", "list", "packages", "--user", "0").stdout
        }
        return raw.lineSequence()
            .map { it.trim().removePrefix("package:") }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    override fun repairWorkEnvironment(userId: Int): String {
        if (userId <= 0) return errorJson("Invalid work profile userId")
        val logs = mutableListOf<String>()

        val start = execCmd("am", "start-user", "-w", userId.toString())
        logs += "[User $userId] start-user -> ${start.combined}"

        val installedUser0Pkgs = listAllUser0Packages()

        val criticalPackages = linkedSetOf(
            "com.google.android.gsf",
            "com.google.android.gms",
            "com.android.vending",
            "com.google.android.trichromelibrary",
            "com.google.android.ext.services",
            "com.google.android.ext.shared",
            "com.google.android.webview",
            "com.android.webview",
            "com.android.chrome",
            "com.google.android.permissioncontroller",
            "com.android.permissioncontroller",
            "com.google.android.packageinstaller",
            "com.android.packageinstaller",
            "com.google.android.documentsui",
            "com.android.documentsui",
            "com.android.providers.downloads",
            "com.android.providers.downloads.ui",
            "com.android.providers.media",
            "com.android.providers.media.module",
            "com.google.android.providers.media.module",
            "com.android.externalstorage",
            "com.google.android.partnersetup",
            "com.google.android.onetimeinitializer",
            "com.google.android.configupdater",
            "com.android.keychain",
            "com.android.htmlviewer"
        )
        // Include any TrichromeLibrary or OEM WebView shared-library variants installed in User 0
        installedUser0Pkgs.filter { pkg ->
            pkg.contains("trichrome", ignoreCase = true) ||
                pkg.contains("webview", ignoreCase = true)
        }.forEach { criticalPackages.add(it) }

        var gmsCount = 0
        criticalPackages.forEach { pkg ->
            val alwaysTry = pkg == "com.google.android.trichromelibrary"
            if (alwaysTry || installedUser0Pkgs.contains(pkg)) {
                val r = execCmd("pm", "install-existing", "--user", userId.toString(), pkg)
                execCmd("pm", "enable", "--user", userId.toString(), pkg)
                execCmd("pm", "unsuspend", "--user", userId.toString(), pkg)
                applyBackgroundFixes(pkg, userId, logs)
                if (r.exitCode == 0 || r.combined.contains("installed", ignoreCase = true)) {
                    gmsCount++
                    logs += "[Core] Ready in User $userId: $pkg"
                }
            }
        }

        val allImes = execCmd("ime", "list", "-a", "-s").stdout
            .lineSequence()
            .map { it.trim() }
            .filter { it.contains("/") }
            .toList()
        var enabledImeCount = 0
        allImes.forEach { imeId ->
            val imePkg = imeId.substringBefore("/")
            execCmd("pm", "install-existing", "--user", userId.toString(), imePkg)
            execCmd("pm", "enable", "--user", userId.toString(), imePkg)
            val en = execCmd("ime", "enable", "--user", userId.toString(), imeId)
            applyBackgroundFixes(imePkg, userId, logs)
            if (en.exitCode == 0 || en.combined.contains("enabled", ignoreCase = true)) {
                enabledImeCount++
                logs += "[IME] Enabled: $imeId"
            }
        }
        val preferredIme = allImes.firstOrNull {
            it.startsWith("com.google.android.inputmethod") ||
                it.startsWith("dev.patrickgold.florisboard") ||
                it.startsWith("org.dslul.openboard")
        } ?: allImes.firstOrNull()
        if (preferredIme != null) {
            val setIme = execCmd("ime", "set", "--user", userId.toString(), preferredIme)
            logs += "[IME] Default set to $preferredIme -> ${setIme.combined}"
        }

        execCmd("pm", "set-user-restriction", "--user", userId.toString(), "no_cross_profile_copy_paste", "0")
        execCmd("cmd", "deviceidle", "whitelist", "+com.google.android.gms")
        execCmd("cmd", "deviceidle", "whitelist", "+com.android.vending")
        execCmd("cmd", "deviceidle", "whitelist", "+com.android.chrome")

        return JSONObject().apply {
            put("ok", true)
            put("corePackagesReady", gmsCount)
            put("imesEnabled", enabledImeCount)
            put("preferredIme", preferredIme ?: "")
            put("log", logs.joinToString("\n"))
        }.toString()
    }

    private fun ensureSharedWebDependencies(userId: Int, logs: MutableList<String>) {
        val user0Pkgs = listAllUser0Packages()
        val webDeps = linkedSetOf(
            "com.google.android.trichromelibrary",
            "com.google.android.webview",
            "com.android.webview",
            "com.google.android.ext.shared",
            "com.google.android.ext.services",
            "com.android.providers.downloads",
            "com.android.providers.media",
            "com.android.providers.media.module",
            "com.google.android.providers.media.module",
            "com.android.externalstorage",
            "com.google.android.permissioncontroller",
            "com.android.permissioncontroller"
        )
        user0Pkgs.filter {
            it.contains("trichrome", ignoreCase = true) || it.contains("webview", ignoreCase = true)
        }.forEach { webDeps.add(it) }

        webDeps.forEach { dep ->
            val alwaysTry = dep == "com.google.android.trichromelibrary"
            if (alwaysTry || user0Pkgs.contains(dep)) {
                val res = execCmd("pm", "install-existing", "--user", userId.toString(), dep)
                execCmd("pm", "enable", "--user", userId.toString(), dep)
                execCmd("pm", "unsuspend", "--user", userId.toString(), dep)
                applyBackgroundFixes(dep, userId, logs)
                logs += "[WebDep] $dep -> ${res.combined}"
            }
        }
    }

    private fun applyBackgroundFixes(packageName: String, userId: Int, logs: MutableList<String>) {
        execCmd("cmd", "appops", "set", "--user", userId.toString(), packageName, "RUN_IN_BACKGROUND", "allow")
        execCmd("cmd", "appops", "set", "--user", userId.toString(), packageName, "RUN_ANY_IN_BACKGROUND", "allow")
        execCmd("cmd", "appops", "set", "--user", userId.toString(), packageName, "START_FOREGROUND", "allow")
        execCmd("cmd", "deviceidle", "whitelist", "+$packageName")
        execCmd("cmd", "appops", "set", "--user", userId.toString(), packageName, "SYSTEM_ALERT_WINDOW", "allow")
        val amResult = execCmd("am", "set-standby-bucket", "--user", userId.toString(), packageName, "active")
        if (amResult.exitCode == 0) {
            logs += "standby=active for $packageName"
        }
    }

    private data class CmdResult(val exitCode: Int, val stdout: String, val stderr: String) {
        val combined: String
            get() = listOf(stdout.trim(), stderr.trim()).filter { it.isNotEmpty() }.joinToString(" | ")
    }

    private fun execCmd(vararg args: String): CmdResult {
        return try {
            val process = ProcessBuilder(*args).start()
            val stdout = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
            val stderr = BufferedReader(InputStreamReader(process.errorStream)).use { it.readText() }
            val exit = process.waitFor()
            CmdResult(exit, stdout, stderr)
        } catch (e: Exception) {
            CmdResult(-1, "", e.message ?: "exec failed")
        }
    }

    private fun resultJson(res: CmdResult): String = JSONObject().apply {
        put("ok", res.exitCode == 0)
        put("code", res.exitCode)
        put("log", res.combined)
    }.toString()

    private fun errorJson(message: String): String = JSONObject().apply {
        put("ok", false)
        put("log", message)
    }.toString()
}
