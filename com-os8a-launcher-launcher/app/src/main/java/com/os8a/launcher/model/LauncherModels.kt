package com.os8a.launcher.model

import androidx.compose.ui.graphics.Color

enum class ThemeMode { BONE, GREEN, AMBER }

enum class FontScaleMode { COMPACT, NORMAL, LARGE }

data class OsPaletteColors(
    val bg: Color,
    val surface: Color,
    val border: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val danger: Color
)

/**
 * Lightweight app record. Notice we intentionally omit app icon Bitmaps/Drawables
 * so the launcher stays lean on a 2-3 GB RAM Redmi 8A.
 */
data class AppEntry(
    val label: String,
    val packageName: String,
    val activityName: String,
    val alias: String,
    val code: String,
    val isPinned: Boolean = false,
    val isHidden: Boolean = false
)

data class HudState(
    val clockText: String = "00:00",
    val batteryPct: Int = 100,
    val isCharging: Boolean = false,
    val wifiConnected: Boolean = false,
    val usedRamMb: Long = 0L,
    val totalRamMb: Long = 0L
)

data class OsNotification(
    val key: String,
    val appName: String,
    val title: String,
    val text: String,
    val timeLabel: String,
    val packageName: String
)

data class ControlState(
    val torchOn: Boolean = false,
    val volumePct: Int = 50,
    val brightnessPct: Int = 50,
    val ringerMode: String = "NORMAL",
    val canWriteBrightness: Boolean = false,
    val canSetSilent: Boolean = false,
    val notifAccessGranted: Boolean = false
)

data class NoteItem(
    val id: String,
    val title: String,
    val body: String
)

data class TodoItem(
    val id: String,
    val text: String,
    val done: Boolean
)

enum class LogKind { CMD, OUT, ERR, SYS }

data class TerminalLine(
    val id: Long,
    val kind: LogKind,
    val text: String
)

enum class ActiveView {
    HOME, DRAWER, INBOX, CTL, TOOLS, NOTES, TODO, CALC, TIMER, SETTINGS
}

data class LauncherUiState(
    val view: ActiveView = ActiveView.HOME,
    val apps: List<AppEntry> = emptyList(),
    val pinnedApps: List<AppEntry> = emptyList(),
    val hud: HudState = HudState(),
    val logs: List<TerminalLine> = emptyList(),
    val drawerFilter: String = "",
    val selectedApp: AppEntry? = null,
    val notifications: List<OsNotification> = emptyList(),
    val controls: ControlState = ControlState(),
    val notes: List<NoteItem> = emptyList(),
    val todos: List<TodoItem> = emptyList(),
    val themeMode: ThemeMode = ThemeMode.AMBER,
    val fontScale: FontScaleMode = FontScaleMode.NORMAL,
    val prompt: String = "os8a>",
    val showRam: Boolean = true,
    val showAscii: Boolean = true,
    val timerRemainingSec: Int = 300,
    val timerRunning: Boolean = false
)
