package com.os8a.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.os8a.launcher.model.AppEntry

class AppRepository(
    private val context: Context,
    private val pinnedStore: PinnedStore
) {
    private val pm: PackageManager = context.packageManager

    fun loadInstalledApps(hiddenPackages: Set<String> = emptySet()): List<AppEntry> {
        val queryIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(queryIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(queryIntent, 0)
        }

        val selfPackage = context.packageName
        var pinned = pinnedStore.loadPinned()

        val rawEntries = resolveInfos
            .asSequence()
            .filter { it.activityInfo != null && it.activityInfo.packageName != selfPackage }
            .map { info ->
                val label = info.loadLabel(pm).toString().trim().ifEmpty {
                    info.activityInfo.packageName.substringAfterLast('.')
                }
                Triple(label, info.activityInfo.packageName, info.activityInfo.name)
            }
            .distinctBy { it.second }
            .sortedBy { it.first.lowercase() }
            .toList()

        // Seed up to 6 common apps on first boot so the quick bar is never empty
        if (!pinnedStore.hasSeededDefaults() && rawEntries.isNotEmpty()) {
            val preferred = listOf("dialer", "phone", "messag", "camera", "browser", "settings", "files")
            val autoPinned = rawEntries
                .filter { (label, pkg, _) ->
                    val hay = "${label.lowercase()} ${pkg.lowercase()}"
                    preferred.any { hay.contains(it) }
                }
                .take(6)
                .map { it.second }
                .ifEmpty { rawEntries.take(6).map { it.second } }
                .toSet()

            pinnedStore.savePinned(autoPinned)
            pinnedStore.markDefaultsSeeded()
            pinned = autoPinned
        }

        val usedAliases = HashSet<String>()
        return rawEntries.map { (label, pkg, activity) ->
            val baseAlias = buildAlias(label)
            var alias = baseAlias
            var suffix = 2
            while (!usedAliases.add(alias)) {
                alias = "$baseAlias$suffix"
                suffix++
            }
            AppEntry(
                label = label,
                packageName = pkg,
                activityName = activity,
                alias = alias,
                code = buildCode(label),
                isPinned = pinned.contains(pkg),
                isHidden = hiddenPackages.contains(pkg)
            )
        }
    }

    fun launchApp(entry: AppEntry): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = ComponentName(entry.packageName, entry.activityName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
            context.startActivity(intent)
        }.isSuccess
    }

    fun openAppInfo(packageName: String): Boolean {
        return runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.isSuccess
    }

    fun requestUninstall(packageName: String): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.isSuccess
    }

    private fun buildAlias(label: String): String {
        val clean = label.lowercase().replace(Regex("[^a-z0-9]"), "")
        return clean.take(6).ifEmpty { "app" }
    }

    private fun buildCode(label: String): String {
        val words = label.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val raw = if (words.size >= 3) {
            "${words[0][0]}${words[1][0]}${words[2][0]}"
        } else {
            label.replace(Regex("[^A-Za-z0-9]"), "").take(3)
        }
        return raw.uppercase().padEnd(3, 'X')
    }
}
