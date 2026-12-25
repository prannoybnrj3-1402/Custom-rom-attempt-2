package com.os8a.launcher.data

import android.content.Context
import android.content.SharedPreferences

class PinnedStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadPinned(): Set<String> {
        return prefs.getStringSet(KEY_PINNED, emptySet())?.toSet() ?: emptySet()
    }

    fun savePinned(packages: Set<String>) {
        prefs.edit().putStringSet(KEY_PINNED, packages).apply()
    }

    fun togglePin(packageName: String): Set<String> {
        val updated = loadPinned().toMutableSet()
        if (!updated.add(packageName)) {
            updated.remove(packageName)
        }
        savePinned(updated)
        return updated
    }

    fun hasSeededDefaults(): Boolean {
        return prefs.getBoolean(KEY_SEEDED, false)
    }

    fun markDefaultsSeeded() {
        prefs.edit().putBoolean(KEY_SEEDED, true).apply()
    }

    companion object {
        private const val PREFS_NAME = "os8a_prefs"
        private const val KEY_PINNED = "pinned_packages"
        private const val KEY_SEEDED = "defaults_seeded"
    }
}
