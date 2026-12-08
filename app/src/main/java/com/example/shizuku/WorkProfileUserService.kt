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
        val res = execCmd("pm", "list", "users")
        val arr = JSONArray()
        val lineRegex = Regex("""UserInfo\{(\d+):([^:}]*):([0-9a-fA-Fx]+)\}(?:\s+(running))?""")
        res.stdout.lineSequence().forEach { line ->
            val m = lineRegex.find(line) ?: return@forEach
            val id = m.groupValues[1].toIntOrNull() ?: return@forEach
            val name = m.groupValues[2]
            val flagsHex = m.groupValues[3]
            val running = m.groupValues[4].equals("running", ignoreCase = true)
            val flags = flagsHex.removePrefix("0x").toIntOrNull(16) ?: 0
            // FLAG_MANAGED_PROFILE = 0x20
            val isManaged = (flags and 0x20) != 0 || line.contains("MANAGED", ignoreCase = true)
            arr.put(
                JSONObject().apply {
                    put("id", id)
                    put("name", name)
                    put("flagsHex", flagsHex)
                    put("isManaged", isManaged)
                    put("isRunning", running)
                }
            )
        }
        return JSONObject().apply {
            put("ok", res.exitCode == 0)
            put("raw", res.stdout)
            put("users", arr)
        }.toString()
    }

    override fun createWorkProfile(name: String): String {
        val safeName = name.replace(Regex("""[^a-zA-Z0-9 _-]"""), "").trim().ifEmpty { "WorkSpace" }
        var res = execCmd("pm", "create-user", "--profileOf", "0", "--managed", safeName)
        if (res.exitCode != 0) {
            res = execCmd("pm", "create-user", "--managed", "--profileOf", "0", safeName)
        }
        val createdId = Regex("""id\s+(\d+)""").find(res.stdout)?.groupValues?.get(1)?.toIntOrNull()
        val logs = mutableListOf<String>()
        logs += "create-user (${res.exitCode}): ${res.combined}"
        if (createdId != null && createdId > 0) {
            val startRes = execCmd("am", "start-user", "-w", createdId.toString())
            logs += "start-user $createdId (${startRes.exitCode}): ${startRes.combined}"
            val repairRaw = repairWorkEnvironment(createdId)
            logs += "auto-repair: $repairRaw"
        }
        return JSONObject().apply {
            put("ok", res.exitCode == 0 && createdId != null)
            put("userId", createdId ?: -1)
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

    override fun repairWorkEnvironment(userId: Int): String {
        if (userId <= 0) return errorJson("Invalid work profile userId")
        val logs = mutableListOf<String>()

        // 1. Ensure user is running
        val start = execCmd("am", "start-user", "-w", userId.toString())
        logs += "[User $userId] start-user -> ${start.combined}"

        // 2. Clone & enable Google Play Services, Store, WebView, PermissionController, DocumentsUI
        val criticalPackages = listOf(
            "com.google.android.gsf",
            "com.google.android.gms",
            "com.android.vending",
            "com.google.android.ext.services",
            "com.google.android.ext.shared",
            "com.google.android.webview",
            "com.android.webview",
            "com.android.chrome",
            "com.google.android.permissioncontroller",
            "com.android.permissioncontroller",
            "com.google.android.documentsui",
            "com.android.documentsui",
            "com.android.providers.downloads"
        )
        val installedUser0 = execCmd("pm", "list", "packages", "--user", "0").stdout
        var gmsCount = 0
        criticalPackages.forEach { pkg ->
            if (installedUser0.contains("package:$pkg")) {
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

        // 3. Find and enable keyboards (IMEs) for Work Profile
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
        // Prefer Gboard / FlorisBoard / OpenBoard over Flyme secure keyboard if available
        val preferredIme = allImes.firstOrNull {
            it.startsWith("com.google.android.inputmethod") ||
                it.startsWith("dev.patrickgold.florisboard") ||
                it.startsWith("org.dslul.openboard")
        } ?: allImes.firstOrNull()
        if (preferredIme != null) {
            val setIme = execCmd("ime", "set", "--user", userId.toString(), preferredIme)
            logs += "[IME] Default set to $preferredIme -> ${setIme.combined}"
        }

        // 4. Relax cross-profile copy-paste & allow Work Profile background wake
        execCmd("pm", "set-user-restriction", "--user", userId.toString(), "no_cross_profile_copy_paste", "0")
        execCmd("cmd", "deviceidle", "whitelist", "+com.google.android.gms")
        execCmd("cmd", "deviceidle", "whitelist", "+com.android.vending")

        return JSONObject().apply {
            put("ok", true)
            put("corePackagesReady", gmsCount)
            put("imesEnabled", enabledImeCount)
            put("preferredIme", preferredIme ?: "")
            put("log", logs.joinToString("\n"))
        }.toString()
    }

    private fun applyBackgroundFixes(packageName: String, userId: Int, logs: MutableList<String>) {
        execCmd("cmd", "appops", "set", "--user", userId.toString(), packageName, "RUN_IN_BACKGROUND", "allow")
        execCmd("cmd", "appops", "set", "--user", userId.toString(), packageName, "RUN_ANY_IN_BACKGROUND", "allow")
        execCmd("cmd", "appops", "set", "--user", userId.toString(), packageName, "START_FOREGROUND", "allow")
        execCmd("cmd", "deviceidle", "whitelist", "+$packageName")
        // Allow Flyme / Chinese ROM background launch & floating windows when supported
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
