package com.os8a.launcher.data

import android.content.Context
import android.content.SharedPreferences
import com.os8a.launcher.model.FontScaleMode
import com.os8a.launcher.model.NoteItem
import com.os8a.launcher.model.ThemeMode
import com.os8a.launcher.model.TodoItem

class ShellPrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadHidden(): Set<String> =
        prefs.getStringSet(KEY_HIDDEN, emptySet())?.toSet() ?: emptySet()

    fun toggleHidden(packageName: String, hide: Boolean): Set<String> {
        val next = loadHidden().toMutableSet()
        if (hide) next.add(packageName) else next.remove(packageName)
        prefs.edit().putStringSet(KEY_HIDDEN, next).apply()
        return next
    }

    fun loadTheme(): ThemeMode {
        val raw = prefs.getString(KEY_THEME, "AMBER") ?: "BONE"
        return runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.BONE)
    }

    fun saveTheme(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
    }

    fun loadFontScale(): FontScaleMode {
        val raw = prefs.getString(KEY_FONT, "NORMAL") ?: "NORMAL"
        return runCatching { FontScaleMode.valueOf(raw) }.getOrDefault(FontScaleMode.NORMAL)
    }

    fun saveFontScale(mode: FontScaleMode) {
        prefs.edit().putString(KEY_FONT, mode.name).apply()
    }

    fun loadPrompt(): String =
        prefs.getString(KEY_PROMPT, "os8a>")?.ifBlank { "os8a>" } ?: "os8a>"

    fun savePrompt(value: String) {
        prefs.edit().putString(KEY_PROMPT, value.trim().take(10).ifEmpty { "os8a>" }).apply()
    }

    fun loadShowRam(): Boolean = prefs.getBoolean(KEY_SHOW_RAM, true)
    fun saveShowRam(show: Boolean) { prefs.edit().putBoolean(KEY_SHOW_RAM, show).apply() }

    fun loadShowAscii(): Boolean = prefs.getBoolean(KEY_SHOW_ASCII, true)
    fun saveShowAscii(show: Boolean) { prefs.edit().putBoolean(KEY_SHOW_ASCII, show).apply() }

    fun loadNotes(): List<NoteItem> {
        val raw = prefs.getString(KEY_NOTES, null) ?: return listOf(
            NoteItem("welcome", "Welcome", "Write offline notes here. Everything stays on your phone.")
        )
        if (raw.isEmpty()) return emptyList()
        return raw.split(REC_SEP).mapNotNull { chunk ->
            val parts = chunk.split(FLD_SEP)
            if (parts.size >= 3) NoteItem(parts[0], parts[1], parts[2]) else null
        }
    }

    fun saveNotes(notes: List<NoteItem>) {
        val serialized = notes.take(50).joinToString(REC_SEP) { note ->
            listOf(sanitize(note.id), sanitize(note.title), sanitize(note.body)).joinToString(FLD_SEP)
        }
        prefs.edit().putString(KEY_NOTES, serialized).apply()
    }

    fun loadTodos(): List<TodoItem> {
        val raw = prefs.getString(KEY_TODOS, null) ?: return listOf(
            TodoItem("t1", "Enable Notification Access in Settings", false),
            TodoItem("t2", "Long-press apps to pin or hide", false)
        )
        if (raw.isEmpty()) return emptyList()
        return raw.split(REC_SEP).mapNotNull { chunk ->
            val parts = chunk.split(FLD_SEP)
            if (parts.size >= 3) TodoItem(parts[0], parts[1], parts[2] == "1") else null
        }
    }

    fun saveTodos(todos: List<TodoItem>) {
        val serialized = todos.take(80).joinToString(REC_SEP) { item ->
            listOf(sanitize(item.id), sanitize(item.text), if (item.done) "1" else "0").joinToString(FLD_SEP)
        }
        prefs.edit().putString(KEY_TODOS, serialized).apply()
    }

    private fun sanitize(input: String): String =
        input.replace(REC_SEP, " ").replace(FLD_SEP, " ")

    companion object {
        private const val PREFS_NAME = "os8a_prefs"
        private const val KEY_HIDDEN = "hidden_packages"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_FONT = "font_scale"
        private const val KEY_PROMPT = "prompt_symbol"
        private const val KEY_SHOW_RAM = "show_ram"
        private const val KEY_SHOW_ASCII = "show_ascii"
        private const val KEY_NOTES = "notes_blob"
        private const val KEY_TODOS = "todos_blob"
        private const val REC_SEP = "\u001E"
        private const val FLD_SEP = "\u001F"
    }
}
