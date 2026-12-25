package com.os8a.launcher

import android.content.Context
import android.view.KeyEvent
import com.os8a.launcher.data.AppRepository
import com.os8a.launcher.data.DeviceControls
import com.os8a.launcher.data.NotificationBridge
import com.os8a.launcher.data.PinnedStore
import com.os8a.launcher.data.SafeMath
import com.os8a.launcher.data.ShellPrefs
import com.os8a.launcher.data.SystemMonitor
import com.os8a.launcher.model.ActiveView
import com.os8a.launcher.model.AppEntry
import com.os8a.launcher.model.FontScaleMode
import com.os8a.launcher.model.LauncherUiState
import com.os8a.launcher.model.LogKind
import com.os8a.launcher.model.NoteItem
import com.os8a.launcher.model.OsNotification
import com.os8a.launcher.model.TerminalLine
import com.os8a.launcher.model.ThemeMode
import com.os8a.launcher.model.TodoItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

class LauncherController(
    private val appContext: Context,
    private val appRepository: AppRepository,
    private val pinnedStore: PinnedStore,
    private val systemMonitor: SystemMonitor,
    private val shellPrefs: ShellPrefs,
    private val deviceControls: DeviceControls
) {
    private var nextLineId = 1L
    private var lastTimerPresetSec = 300

    private val _state = MutableStateFlow(
        LauncherUiState(
            logs = listOf(
                line(LogKind.SYS, "OS-8A Shell v2 ready. Type 'help' or tap a bar button.")
            ),
            notes = shellPrefs.loadNotes(),
            todos = shellPrefs.loadTodos(),
            themeMode = shellPrefs.loadTheme(),
            fontScale = shellPrefs.loadFontScale(),
            prompt = shellPrefs.loadPrompt(),
            showRam = shellPrefs.loadShowRam(),
            showAscii = shellPrefs.loadShowAscii(),
            controls = deviceControls.readState()
        )
    )
    val state: StateFlow<LauncherUiState> = _state.asStateFlow()

    fun refreshApps() {
        val hidden = shellPrefs.loadHidden()
        val all = appRepository.loadInstalledApps(hidden)
        _state.update { current ->
            current.copy(
                apps = all,
                pinnedApps = all.filter { it.isPinned && !it.isHidden }.take(6)
            )
        }
    }

    fun refreshHud() {
        val hud = systemMonitor.snapshot()
        _state.update { it.copy(hud = hud) }
    }

    fun refreshControls() {
        val controls = deviceControls.readState()
        _state.update { it.copy(controls = controls) }
    }

    fun setNotifications(items: List<OsNotification>) {
        _state.update { it.copy(notifications = items) }
    }

    fun setView(view: ActiveView) {
        if (view == ActiveView.CTL || view == ActiveView.INBOX || view == ActiveView.SETTINGS) {
            refreshControls()
        }
        _state.update { it.copy(view = view, drawerFilter = "") }
    }

    fun updateDrawerFilter(query: String) {
        _state.update { it.copy(drawerFilter = query) }
    }

    fun selectAppForMenu(app: AppEntry?) {
        _state.update { it.copy(selectedApp = app) }
    }

    fun handleBackPressed(): Boolean {
        val current = _state.value
        return when {
            current.selectedApp != null -> {
                selectAppForMenu(null)
                true
            }
            current.view in listOf(
                ActiveView.NOTES,
                ActiveView.TODO,
                ActiveView.CALC,
                ActiveView.TIMER,
                ActiveView.SETTINGS
            ) -> {
                setView(ActiveView.TOOLS)
                true
            }
            current.view != ActiveView.HOME -> {
                setView(ActiveView.HOME)
                true
            }
            else -> true
        }
    }

    fun launch(app: AppEntry) {
        val ok = appRepository.launchApp(app)
        appendLogs(
            if (ok) listOf(line(LogKind.OUT, "exec ${app.packageName}"))
            else listOf(line(LogKind.ERR, "failed to launch ${app.label}"))
        )
    }

    fun togglePin(app: AppEntry) {
        pinnedStore.togglePin(app.packageName)
        refreshApps()
        val msg = if (app.isPinned) "unpinned ${app.label}" else "pinned ${app.label}"
        appendLogs(listOf(line(LogKind.OUT, msg)))
        selectAppForMenu(null)
    }

    fun setHidden(app: AppEntry, hide: Boolean) {
        shellPrefs.toggleHidden(app.packageName, hide)
        refreshApps()
        appendLogs(listOf(line(LogKind.OUT, "${if (hide) "hidden" else "restored"} ${app.label}")))
        selectAppForMenu(null)
    }

    fun openInfo(app: AppEntry) {
        appRepository.openAppInfo(app.packageName)
        appendLogs(listOf(line(LogKind.SYS, "settings -> ${app.packageName}")))
        selectAppForMenu(null)
    }

    fun uninstall(app: AppEntry) {
        appRepository.requestUninstall(app.packageName)
        appendLogs(listOf(line(LogKind.SYS, "ACTION_DELETE -> ${app.packageName}")))
        selectAppForMenu(null)
    }

    // Notifications
    fun openNotification(item: OsNotification) {
        NotificationBridge.openNotification(appContext, item.key, item.packageName)
    }

    fun dismissNotification(key: String) {
        NotificationBridge.dismiss(key)
    }

    fun clearAllNotifications() {
        NotificationBridge.clearAll()
    }

    fun openNotificationAccess() {
        NotificationBridge.openAccessSettings(appContext)
    }

    // Hardware & quick controls
    fun toggleTorch() {
        val next = !_state.value.controls.torchOn
        val ok = deviceControls.setTorch(next)
        if (ok) {
            refreshControls()
            appendLogs(listOf(line(LogKind.OUT, "torch -> ${if (next) "ON" else "OFF"}")))
        } else {
            appendLogs(listOf(line(LogKind.ERR, "torch unavailable on this device")))
        }
    }

    fun adjustVolume(delta: Int) {
        setVolume(_state.value.controls.volumePct + delta)
    }

    fun setVolume(percent: Int) {
        val clamped = percent.coerceIn(0, 100)
        deviceControls.setVolumePercent(clamped)
        refreshControls()
        appendLogs(listOf(line(LogKind.OUT, "volume -> $clamped%")))
    }

    fun adjustBrightness(delta: Int) {
        val target = (_state.value.controls.brightnessPct + delta).coerceIn(5, 100)
        val ok = deviceControls.setBrightnessPercent(target)
        refreshControls()
        if (!ok) {
            appendLogs(listOf(line(LogKind.SYS, "allow Modify System Settings for brightness")))
        }
    }

    fun cycleRinger() {
        val mode = deviceControls.cycleRinger()
        refreshControls()
        appendLogs(listOf(line(LogKind.OUT, "ringer -> $mode")))
    }

    fun mediaKey(keyCode: Int) {
        deviceControls.sendMediaKey(keyCode)
    }

    fun openWifiPanel() = deviceControls.openWifiPanel()
    fun openBluetoothSettings() = deviceControls.openBluetoothSettings()
    fun openDisplaySettings() = deviceControls.openDisplaySettings()
    fun openBatterySettings() = deviceControls.openBatterySettings()
    fun openHomeSettings() = deviceControls.openHomeSettings()
    fun openWriteSettings() = deviceControls.openWriteSettings()

    // Notes
    fun saveNote(note: NoteItem) {
        _state.update { current ->
            val exists = current.notes.any { it.id == note.id }
            val next = if (exists) current.notes.map { if (it.id == note.id) note else it }
            else listOf(note) + current.notes
            shellPrefs.saveNotes(next)
            current.copy(notes = next)
        }
    }

    fun deleteNote(id: String) {
        _state.update { current ->
            val next = current.notes.filterNot { it.id == id }
            shellPrefs.saveNotes(next)
            current.copy(notes = next)
        }
    }

    // Tasks
    fun addTodo(text: String) {
        val item = TodoItem(id = System.currentTimeMillis().toString(), text = text, done = false)
        _state.update { current ->
            val next = listOf(item) + current.todos
            shellPrefs.saveTodos(next)
            current.copy(todos = next)
        }
    }

    fun toggleTodo(id: String) {
        _state.update { current ->
            val next = current.todos.map { if (it.id == id) it.copy(done = !it.done) else it }
            shellPrefs.saveTodos(next)
            current.copy(todos = next)
        }
    }

    fun deleteTodo(id: String) {
        _state.update { current ->
            val next = current.todos.filterNot { it.id == id }
            shellPrefs.saveTodos(next)
            current.copy(todos = next)
        }
    }

    fun clearDoneTodos() {
        _state.update { current ->
            val next = current.todos.filterNot { it.done }
            shellPrefs.saveTodos(next)
            current.copy(todos = next)
        }
    }

    // Timer
    fun setTimer(seconds: Int) {
        val clamped = seconds.coerceIn(10, 14400)
        lastTimerPresetSec = clamped
        _state.update { it.copy(timerRemainingSec = clamped, timerRunning = false) }
    }

    fun toggleTimer() {
        _state.update { current ->
            if (current.timerRemainingSec <= 0) current.copy(timerRemainingSec = lastTimerPresetSec, timerRunning = true)
            else current.copy(timerRunning = !current.timerRunning)
        }
    }

    fun resetTimer() {
        _state.update { it.copy(timerRemainingSec = lastTimerPresetSec, timerRunning = false) }
    }

    fun tickTimer() {
        var finished = false
        _state.update { current ->
            if (!current.timerRunning) return@update current
            val next = (current.timerRemainingSec - 1).coerceAtLeast(0)
            if (next == 0) {
                finished = true
                current.copy(timerRemainingSec = 0, timerRunning = false)
            } else {
                current.copy(timerRemainingSec = next)
            }
        }
        if (finished) {
            deviceControls.vibrateDone()
            appendLogs(listOf(line(LogKind.SYS, "timer complete!")))
        }
    }

    // On-device settings
    fun setThemeMode(mode: ThemeMode) {
        shellPrefs.saveTheme(mode)
        _state.update { it.copy(themeMode = mode) }
        appendLogs(listOf(line(LogKind.OUT, "palette -> ${mode.name.lowercase(Locale.ROOT)}")))
    }

    fun setFontScale(mode: FontScaleMode) {
        shellPrefs.saveFontScale(mode)
        _state.update { it.copy(fontScale = mode) }
        appendLogs(listOf(line(LogKind.OUT, "font -> ${mode.name.lowercase(Locale.ROOT)}")))
    }

    fun setPrompt(value: String) {
        val clean = value.trim().take(10).ifEmpty { "os8a>" }
        shellPrefs.savePrompt(clean)
        _state.update { it.copy(prompt = clean) }
    }

    fun toggleShowRam() {
        val next = !_state.value.showRam
        shellPrefs.saveShowRam(next)
        _state.update { it.copy(showRam = next) }
    }

    fun toggleShowAscii() {
        val next = !_state.value.showAscii
        shellPrefs.saveShowAscii(next)
        _state.update { it.copy(showAscii = next) }
    }

    fun executeCommand(rawInput: String) {
        val input = rawInput.trim()
        if (input.isEmpty()) return

        appendLogs(listOf(line(LogKind.CMD, "${_state.value.prompt} $input")))

        if (input.startsWith("=")) {
            val expr = input.drop(1).trim()
            val result = SafeMath.evaluate(expr)
            appendLogs(
                listOf(
                    if (result != null) line(LogKind.OUT, "= ${SafeMath.format(result)}")
                    else line(LogKind.ERR, "bad math: '$expr'")
                )
            )
            return
        }

        val parts = input.split(Regex("\\s+"))
        val verb = parts[0].lowercase(Locale.ROOT)
        val arg = parts.drop(1).joinToString(" ").trim()
        val currentApps = _state.value.apps

        when (verb) {
            "help", "?" -> appendLogs(
                listOf(
                    line(LogKind.SYS, "CORE:"),
                    line(LogKind.OUT, "  ls [q] | open <a> | pin/hide/info/rm <a>"),
                    line(LogKind.SYS, "OS MODULES:"),
                    line(LogKind.OUT, "  inbox | ctl | tools | set"),
                    line(LogKind.OUT, "  torch on|off | vol +|-|mute|0-100"),
                    line(LogKind.OUT, "  media play|next|prev | = 12*8"),
                    line(LogKind.OUT, "  notes | todo [add x] | calc [expr]"),
                    line(LogKind.OUT, "  timer [mins] | hidden | sys | clear"),
                    line(LogKind.OUT, "  theme bone|green|amber"),
                    line(LogKind.OUT, "  font compact|normal|large")
                )
            )
            "clear", "cls" -> _state.update { it.copy(logs = emptyList()) }
            "apps", "drawer" -> setView(ActiveView.DRAWER)
            "inbox", "notif", "notifications" -> setView(ActiveView.INBOX)
            "ctl", "panel", "controls" -> setView(ActiveView.CTL)
            "tools" -> setView(ActiveView.TOOLS)
            "set", "config", "settings" -> setView(ActiveView.SETTINGS)
            "notes", "note" -> {
                if (arg.lowercase(Locale.ROOT).startsWith("add ")) {
                    val title = arg.drop(4).trim()
                    if (title.isNotEmpty()) {
                        saveNote(NoteItem(System.currentTimeMillis().toString(), title, ""))
                        appendLogs(listOf(line(LogKind.OUT, "note created: $title")))
                    }
                }
                setView(ActiveView.NOTES)
            }
            "todo", "task", "tasks" -> {
                if (arg.lowercase(Locale.ROOT).startsWith("add ")) {
                    val text = arg.drop(4).trim()
                    if (text.isNotEmpty()) {
                        addTodo(text)
                        appendLogs(listOf(line(LogKind.OUT, "task added: [ ] $text")))
                        return
                    }
                }
                setView(ActiveView.TODO)
            }
            "calc" -> {
                if (arg.isEmpty()) setView(ActiveView.CALC)
                else {
                    val res = SafeMath.evaluate(arg)
                    appendLogs(
                        listOf(
                            if (res != null) line(LogKind.OUT, "$arg = ${SafeMath.format(res)}")
                            else line(LogKind.ERR, "bad expression: '$arg'")
                        )
                    )
                }
            }
            "timer" -> {
                if (arg.isEmpty()) setView(ActiveView.TIMER)
                else {
                    val mins = arg.toDoubleOrNull()
                    if (mins == null || mins <= 0 || mins > 240) {
                        appendLogs(listOf(line(LogKind.ERR, "usage: timer <1-240 mins>")))
                    } else {
                        setTimer((mins * 60).toInt())
                        toggleTimer()
                        setView(ActiveView.TIMER)
                    }
                }
            }
            "torch", "flash" -> {
                when (arg.lowercase(Locale.ROOT)) {
                    "on" -> {
                        deviceControls.setTorch(true)
                        refreshControls()
                        appendLogs(listOf(line(LogKind.OUT, "torch -> ON")))
                    }
                    "off" -> {
                        deviceControls.setTorch(false)
                        refreshControls()
                        appendLogs(listOf(line(LogKind.OUT, "torch -> OFF")))
                    }
                    else -> toggleTorch()
                }
            }
            "vol", "volume" -> {
                val sub = arg.lowercase(Locale.ROOT)
                when (sub) {
                    "+", "up" -> adjustVolume(15)
                    "-", "down" -> adjustVolume(-15)
                    "mute" -> setVolume(0)
                    else -> {
                        val v = sub.toIntOrNull()
                        if (v != null && v in 0..100) setVolume(v)
                        else appendLogs(listOf(line(LogKind.ERR, "usage: vol +|-|mute|0-100")))
                    }
                }
            }
            "media" -> {
                when (arg.lowercase(Locale.ROOT)) {
                    "next" -> mediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
                    "prev" -> mediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                    else -> mediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                }
                appendLogs(listOf(line(LogKind.OUT, "media key dispatched")))
            }
            "theme" -> {
                val next = runCatching { ThemeMode.valueOf(arg.uppercase(Locale.ROOT)) }.getOrNull()
                if (next != null) setThemeMode(next)
                else appendLogs(listOf(line(LogKind.ERR, "usage: theme bone|green|amber")))
            }
            "font" -> {
                val next = runCatching { FontScaleMode.valueOf(arg.uppercase(Locale.ROOT)) }.getOrNull()
                if (next != null) setFontScale(next)
                else appendLogs(listOf(line(LogKind.ERR, "usage: font compact|normal|large")))
            }
            "hidden" -> {
                val hidden = currentApps.filter { it.isHidden }
                if (hidden.isEmpty()) appendLogs(listOf(line(LogKind.SYS, "no hidden apps")))
                else appendLogs(
                    listOf(line(LogKind.SYS, "${hidden.size} hidden:")) +
                        hidden.map { line(LogKind.OUT, "  ${it.alias.padEnd(7)} ${it.label}") }
                )
            }
            "hide", "unhide" -> {
                val shouldHide = verb == "hide"
                val target = matchApps(currentApps, arg, includeHidden = true).firstOrNull()
                if (target == null) appendLogs(listOf(line(LogKind.ERR, "not found: $arg")))
                else setHidden(target, shouldHide)
            }
            "ls", "dir" -> {
                val list = matchApps(currentApps, arg, includeHidden = false)
                if (list.isEmpty()) {
                    appendLogs(listOf(line(LogKind.ERR, "no match for '$arg'")))
                } else {
                    appendLogs(
                        listOf(line(LogKind.SYS, "${list.size} visible app(s):")) +
                            list.take(24).map { app ->
                                val mark = if (app.isPinned) "*" else " "
                                line(LogKind.OUT, "  $mark ${app.alias.padEnd(7)} ${app.label}")
                            }
                    )
                }
            }
            "sys", "status" -> {
                val h = systemMonitor.snapshot()
                val c = deviceControls.readState()
                _state.update { it.copy(hud = h, controls = c) }
                val usedGb = String.format(Locale.US, "%.1f", h.usedRamMb / 1024.0)
                val totalGb = String.format(Locale.US, "%.1f", h.totalRamMb / 1024.0)
                appendLogs(
                    listOf(
                        line(LogKind.SYS, "SYSTEM:"),
                        line(LogKind.OUT, "  RAM   : $usedGb / $totalGb GB"),
                        line(LogKind.OUT, "  BAT   : ${h.batteryPct}%${if (h.isCharging) " [CHG]" else ""}"),
                        line(LogKind.OUT, "  WIFI  : ${if (h.wifiConnected) "ON" else "OFF"}"),
                        line(LogKind.OUT, "  TORCH : ${if (c.torchOn) "ON" else "OFF"} | VOL ${c.volumePct}% | ${c.ringerMode}"),
                        line(LogKind.OUT, "  APPS  : ${currentApps.count { !it.isHidden }} visible / ${currentApps.size} total")
                    )
                )
            }
            "pin", "unpin" -> {
                val target = matchApps(currentApps, arg).firstOrNull()
                if (target == null) appendLogs(listOf(line(LogKind.ERR, "not found: $arg")))
                else togglePin(target)
            }
            "info" -> {
                val target = matchApps(currentApps, arg, includeHidden = true).firstOrNull()
                if (target == null) appendLogs(listOf(line(LogKind.ERR, "not found: $arg")))
                else openInfo(target)
            }
            "rm", "uninstall" -> {
                val target = matchApps(currentApps, arg, includeHidden = true).firstOrNull()
                if (target == null) appendLogs(listOf(line(LogKind.ERR, "not found: $arg")))
                else uninstall(target)
            }
            "open", "run", "launch" -> {
                val target = matchApps(currentApps, arg).firstOrNull()
                if (target == null) appendLogs(listOf(line(LogKind.ERR, "not found: $arg")))
                else launch(target)
            }
            else -> {
                val direct = matchApps(currentApps, input).firstOrNull()
                if (direct != null) launch(direct)
                else appendLogs(listOf(line(LogKind.ERR, "unknown cmd: '$verb' (try 'help')")))
            }
        }
    }

    fun matchApps(apps: List<AppEntry>, rawQuery: String, includeHidden: Boolean = false): List<AppEntry> {
        val pool = if (includeHidden) apps else apps.filter { !it.isHidden }
        val q = rawQuery.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return pool
        val exact = pool.filter {
            it.alias == q || it.code.lowercase(Locale.ROOT) == q || it.label.lowercase(Locale.ROOT) == q
        }
        if (exact.isNotEmpty()) return exact
        val prefix = pool.filter {
            it.alias.startsWith(q) || it.label.lowercase(Locale.ROOT).startsWith(q)
        }
        if (prefix.isNotEmpty()) return prefix
        return pool.filter {
            it.label.lowercase(Locale.ROOT).contains(q) || it.packageName.lowercase(Locale.ROOT).contains(q)
        }
    }

    private fun appendLogs(newLines: List<TerminalLine>) {
        _state.update { current ->
            current.copy(logs = (current.logs + newLines).takeLast(40))
        }
    }

    private fun line(kind: LogKind, text: String): TerminalLine =
        TerminalLine(id = nextLineId++, kind = kind, text = text)
}
