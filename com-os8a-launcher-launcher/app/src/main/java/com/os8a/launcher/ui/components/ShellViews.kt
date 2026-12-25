package com.os8a.launcher.ui.components

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.os8a.launcher.LauncherController
import com.os8a.launcher.data.SafeMath
import com.os8a.launcher.model.ActiveView
import com.os8a.launcher.model.FontScaleMode
import com.os8a.launcher.model.LauncherUiState
import com.os8a.launcher.model.NoteItem
import com.os8a.launcher.model.OsPaletteColors
import com.os8a.launcher.model.ThemeMode
import com.os8a.launcher.ui.theme.OsMono

@Composable
fun SectionHeader(title: String, rightAction: String?, p: OsPaletteColors, onRightClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicText(
            text = title,
            style = TextStyle(fontFamily = OsMono, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = p.accent)
        )
        if (rightAction != null) {
            BasicText(
                text = rightAction,
                modifier = Modifier.clickable(onClick = onRightClick).padding(4.dp),
                style = TextStyle(fontFamily = OsMono, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = p.accent)
            )
        }
    }
}

@Composable
fun InboxView(state: LauncherUiState, controller: LauncherController, p: OsPaletteColors, modifier: Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(
            title = "INBOX (${state.notifications.size})",
            rightAction = if (state.notifications.isNotEmpty()) "[CLEAR ALL]" else "[REFRESH]",
            p = p
        ) {
            if (state.notifications.isNotEmpty()) controller.clearAllNotifications()
            else controller.refreshControls()
        }

        if (!state.controls.notifAccessGranted) {
            Column(
                modifier = Modifier.fillMaxWidth().background(p.surface).border(1.dp, p.accent).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BasicText(
                    text = "Notification Access is off.",
                    style = TextStyle(fontFamily = OsMono, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = p.accent)
                )
                BasicText(
                    text = "Turn on Notification Access once so incoming alerts appear inside this monochrome terminal.",
                    style = TextStyle(fontFamily = OsMono, fontSize = 11.sp, color = p.ink)
                )
                ShellButton("[ENABLE ACCESS]", p, Modifier.fillMaxWidth()) {
                    controller.openNotificationAccess()
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().background(p.surface).border(1.dp, p.border)
        ) {
            if (state.notifications.isEmpty()) {
                item {
                    BasicText(
                        text = "No active notifications.",
                        modifier = Modifier.padding(16.dp),
                        style = TextStyle(fontFamily = OsMono, fontSize = 12.sp, color = p.muted)
                    )
                }
            } else {
                items(state.notifications, key = { it.key }) { item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.5.dp, p.border)
                            .clickable { controller.openNotification(item) }
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            BasicText(
                                text = "${item.appName} · ${item.timeLabel}",
                                style = TextStyle(fontFamily = OsMono, fontSize = 10.sp, color = p.muted)
                            )
                            BasicText(
                                text = "[X]",
                                modifier = Modifier.clickable { controller.dismissNotification(item.key) },
                                style = TextStyle(fontFamily = OsMono, fontSize = 11.sp, color = p.danger)
                            )
                        }
                        BasicText(
                            text = item.title,
                            style = TextStyle(fontFamily = OsMono, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.accent)
                        )
                        if (item.text.isNotEmpty()) {
                            BasicText(
                                text = item.text,
                                maxLines = 2,
                                style = TextStyle(fontFamily = OsMono, fontSize = 11.sp, color = p.ink)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ControlPanelView(state: LauncherUiState, controller: LauncherController, p: OsPaletteColors, modifier: Modifier) {
    val c = state.controls
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader("QUICK CONTROLS", "[SYS]", p) {
            controller.executeCommand("sys")
            controller.setView(ActiveView.HOME)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ShellButton(if (c.torchOn) "[TORCH: ON]" else "[TORCH: OFF]", p, Modifier.weight(1f), c.torchOn) {
                controller.toggleTorch()
            }
            ShellButton("[RINGER: ${c.ringerMode}]", p, Modifier.weight(1f)) {
                controller.cycleRinger()
            }
        }

        // Volume row
        Row(
            modifier = Modifier.fillMaxWidth().background(p.surface).border(1.dp, p.border).padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                text = "VOL ${c.volumePct}%",
                style = TextStyle(fontFamily = OsMono, fontSize = 12.sp, color = p.ink)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SmallBtn("[-]", p) { controller.adjustVolume(-15) }
                SmallBtn("[+]", p) { controller.adjustVolume(15) }
                SmallBtn("[MUTE]", p) { controller.setVolume(0) }
            }
        }

        // Brightness row
        Row(
            modifier = Modifier.fillMaxWidth().background(p.surface).border(1.dp, p.border).padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                text = "BRI ${c.brightnessPct}%",
                style = TextStyle(fontFamily = OsMono, fontSize = 12.sp, color = p.ink)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SmallBtn("[-]", p) { controller.adjustBrightness(-15) }
                SmallBtn("[+]", p) { controller.adjustBrightness(15) }
            }
        }

        // Media playback bar
        Column(
            modifier = Modifier.fillMaxWidth().background(p.surface).border(1.dp, p.border).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BasicText(
                text = "MEDIA TRANSPORT",
                style = TextStyle(fontFamily = OsMono, fontSize = 10.sp, color = p.muted)
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ShellButton("[PREV]", p, Modifier.weight(1f)) { controller.mediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS) }
                ShellButton("[PLAY/PAUSE]", p, Modifier.weight(1f)) { controller.mediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) }
                ShellButton("[NEXT]", p, Modifier.weight(1f)) { controller.mediaKey(KeyEvent.KEYCODE_MEDIA_NEXT) }
            }
        }

        // Native system panels
        BasicText(
            text = "SYSTEM PANELS",
            style = TextStyle(fontFamily = OsMono, fontSize = 10.sp, color = p.muted)
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ShellButton("[WIFI]", p, Modifier.weight(1f)) { controller.openWifiPanel() }
            ShellButton("[BT]", p, Modifier.weight(1f)) { controller.openBluetoothSettings() }
            ShellButton("[DISP]", p, Modifier.weight(1f)) { controller.openDisplaySettings() }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ShellButton("[BATTERY]", p, Modifier.weight(1f)) { controller.openBatterySettings() }
            ShellButton("[DEFAULT HOME]", p, Modifier.weight(1f)) { controller.openHomeSettings() }
        }
    }
}

@Composable
fun ToolsHubView(controller: LauncherController, p: OsPaletteColors, modifier: Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader("BUILT-IN OS APPS", null, p) {}
        val items = listOf(
            Triple("[TXT] NOTES", "Offline scratchpad", ActiveView.NOTES),
            Triple("[CHK] TASKS", "Fast checklist", ActiveView.TODO),
            Triple("[CAL] CALC", "Safe arithmetic", ActiveView.CALC),
            Triple("[TMR] TIMER", "Focus countdown", ActiveView.TIMER),
            Triple("[CFG] SETTINGS", "On-device theme & apps", ActiveView.SETTINGS)
        )
        items.forEach { (title, sub, target) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(p.surface)
                    .border(1.dp, p.border)
                    .clickable { controller.setView(target) }
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    text = title,
                    style = TextStyle(fontFamily = OsMono, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = p.accent)
                )
                BasicText(
                    text = sub,
                    style = TextStyle(fontFamily = OsMono, fontSize = 11.sp, color = p.muted)
                )
            }
        }
    }
}

@Composable
fun NotesView(state: LauncherUiState, controller: LauncherController, p: OsPaletteColors, modifier: Modifier) {
    var editing by remember { mutableStateOf<NoteItem?>(null) }
    var draftTitle by remember { mutableStateOf("") }
    var draftBody by remember { mutableStateOf("") }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (editing != null) {
            SectionHeader("EDIT NOTE", "[BACK]", p) { editing = null }
            InputBox(draftTitle, { draftTitle = it }, "Title", p)
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth().background(p.surface).border(1.dp, p.border).padding(10.dp)
            ) {
                if (draftBody.isEmpty()) {
                    BasicText("Write note...", style = TextStyle(fontFamily = OsMono, fontSize = 12.sp, color = p.muted))
                }
                BasicTextField(
                    value = draftBody,
                    onValueChange = { draftBody = it },
                    textStyle = TextStyle(fontFamily = OsMono, fontSize = 12.sp, color = p.ink),
                    cursorBrush = SolidColor(p.accent),
                    modifier = Modifier.fillMaxWidth().fillMaxHeight()
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ShellButton("[SAVE]", p, Modifier.weight(1f), true) {
                    val current = editing!!
                    controller.saveNote(current.copy(title = draftTitle.ifBlank { "Untitled" }, body = draftBody))
                    editing = null
                }
                ShellButton("[DELETE]", p, Modifier.weight(1f)) {
                    controller.deleteNote(editing!!.id)
                    editing = null
                }
            }
        } else {
            SectionHeader("NOTES (${state.notes.size})", "[+ NEW]", p) {
                val created = NoteItem(id = System.currentTimeMillis().toString(), title = "", body = "")
                draftTitle = ""
                draftBody = ""
                editing = created
            }
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().background(p.surface).border(1.dp, p.border)
            ) {
                items(state.notes, key = { it.id }) { note ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.5.dp, p.border)
                            .clickable {
                                draftTitle = note.title
                                draftBody = note.body
                                editing = note
                            }
                            .padding(12.dp)
                    ) {
                        BasicText(
                            text = note.title,
                            style = TextStyle(fontFamily = OsMono, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = p.accent)
                        )
                        if (note.body.isNotEmpty()) {
                            BasicText(
                                text = note.body,
                                maxLines = 2,
                                style = TextStyle(fontFamily = OsMono, fontSize = 11.sp, color = p.muted)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TodoView(state: LauncherUiState, controller: LauncherController, p: OsPaletteColors, modifier: Modifier) {
    var draft by remember { mutableStateOf("") }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader("TASKS (${state.todos.count { !it.done }})", "[CLR DONE]", p) {
            controller.clearDoneTodos()
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.weight(1f)) { InputBox(draft, { draft = it }, "new task...", p) }
            ShellButton("[ADD]", p, Modifier, true) {
                if (draft.isNotBlank()) {
                    controller.addTodo(draft.trim())
                    draft = ""
                }
            }
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().background(p.surface).border(1.dp, p.border)
        ) {
            items(state.todos, key = { it.id }) { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.5.dp, p.border)
                        .clickable { controller.toggleTodo(item.id) }
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicText(
                        text = "${if (item.done) "[x]" else "[ ]"} ${item.text}",
                        modifier = Modifier.weight(1f),
                        style = TextStyle(
                            fontFamily = OsMono,
                            fontSize = 12.sp,
                            color = if (item.done) p.muted else p.ink
                        )
                    )
                    BasicText(
                        text = "[X]",
                        modifier = Modifier.clickable { controller.deleteTodo(item.id) }.padding(start = 8.dp),
                        style = TextStyle(fontFamily = OsMono, fontSize = 11.sp, color = p.danger)
                    )
                }
            }
        }
    }
}

@Composable
fun CalculatorView(p: OsPaletteColors, modifier: Modifier) {
    var expr by remember { mutableStateOf("") }
    val preview = remember(expr) {
        if (expr.isBlank()) "0"
        else SafeMath.evaluate(expr)?.let { SafeMath.format(it) } ?: "..."
    }

    val rows = listOf(
        listOf("C", "(", ")", "/"),
        listOf("7", "8", "9", "*"),
        listOf("4", "5", "6", "-"),
        listOf("1", "2", "3", "+"),
        listOf("0", ".", "<", "=")
    )

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader("CALCULATOR", null, p) {}
        Column(
            modifier = Modifier.fillMaxWidth().background(p.surface).border(1.dp, p.border).padding(14.dp),
            horizontalAlignment = Alignment.End
        ) {
            BasicText(
                text = expr.ifEmpty { "0" },
                style = TextStyle(fontFamily = OsMono, fontSize = 14.sp, color = p.muted)
            )
            BasicText(
                text = preview,
                style = TextStyle(fontFamily = OsMono, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = p.accent)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    row.forEach { key ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(p.surface)
                                .border(1.dp, if (key == "=") p.accent else p.border)
                                .clickable {
                                    when (key) {
                                        "C" -> expr = ""
                                        "<" -> expr = expr.dropLast(1)
                                        "=" -> {
                                            val result = SafeMath.evaluate(expr)
                                            if (result != null) expr = SafeMath.format(result)
                                        }
                                        else -> expr += key
                                    }
                                }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                text = key,
                                style = TextStyle(
                                    fontFamily = OsMono,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (key == "=") p.accent else p.ink
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TimerView(state: LauncherUiState, controller: LauncherController, p: OsPaletteColors, modifier: Modifier) {
    val secs = state.timerRemainingSec
    val mm = (secs / 60).toString().padStart(2, '0')
    val ss = (secs % 60).toString().padStart(2, '0')

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader("FOCUS TIMER", null, p) {}
        Box(
            modifier = Modifier.fillMaxWidth().background(p.surface).border(1.dp, p.accent).padding(vertical = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                text = "$mm:$ss",
                style = TextStyle(fontFamily = OsMono, fontSize = 44.sp, fontWeight = FontWeight.Bold, color = p.accent)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(5, 10, 15, 25).forEach { mins ->
                ShellButton("${mins}m", p, Modifier.weight(1f)) { controller.setTimer(mins * 60) }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ShellButton(if (state.timerRunning) "[PAUSE]" else "[START]", p, Modifier.weight(1f), true) {
                controller.toggleTimer()
            }
            ShellButton("[RESET]", p, Modifier.weight(1f)) { controller.resetTimer() }
        }
    }
}

@Composable
fun SettingsView(state: LauncherUiState, controller: LauncherController, p: OsPaletteColors, modifier: Modifier) {
    var promptDraft by remember(state.prompt) { mutableStateOf(state.prompt) }
    val hiddenApps = state.apps.filter { it.isHidden }

    LazyColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { SectionHeader("OS SETTINGS", "[HOME]", p) { controller.setView(ActiveView.HOME) } }

        item {
            BasicText("PALETTE", style = TextStyle(fontFamily = OsMono, fontSize = 10.sp, color = p.muted))
            Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ThemeMode.values().forEach { mode ->
                    ShellButton(mode.name, p, Modifier.weight(1f), state.themeMode == mode) {
                        controller.setThemeMode(mode)
                    }
                }
            }
        }

        item {
            BasicText("FONT SIZE", style = TextStyle(fontFamily = OsMono, fontSize = 10.sp, color = p.muted))
            Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FontScaleMode.values().forEach { mode ->
                    ShellButton(mode.name, p, Modifier.weight(1f), state.fontScale == mode) {
                        controller.setFontScale(mode)
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ShellButton(if (state.showRam) "[RAM: ON]" else "[RAM: OFF]", p, Modifier.weight(1f)) {
                    controller.toggleShowRam()
                }
                ShellButton(if (state.showAscii) "[FRAME: ON]" else "[FRAME: OFF]", p, Modifier.weight(1f)) {
                    controller.toggleShowAscii()
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.weight(1f)) { InputBox(promptDraft, { promptDraft = it }, "os8a>", p) }
                ShellButton("[SET]", p, Modifier, true) { controller.setPrompt(promptDraft) }
            }
        }

        item {
            BasicText("PERMISSIONS", style = TextStyle(fontFamily = OsMono, fontSize = 10.sp, color = p.muted))
            Column(modifier = Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ShellButton(
                    if (state.controls.notifAccessGranted) "[NOTIF ACCESS: ON]" else "[ENABLE NOTIF ACCESS]",
                    p, Modifier.fillMaxWidth()
                ) { controller.openNotificationAccess() }
                ShellButton(
                    if (state.controls.canWriteBrightness) "[BRIGHTNESS ACCESS: ON]" else "[ALLOW BRIGHTNESS]",
                    p, Modifier.fillMaxWidth()
                ) { controller.openWriteSettings() }
                ShellButton("[DEFAULT HOME SETTINGS]", p, Modifier.fillMaxWidth()) {
                    controller.openHomeSettings()
                }
            }
        }

        if (hiddenApps.isNotEmpty()) {
            item {
                BasicText("HIDDEN APPS (${hiddenApps.size})", style = TextStyle(fontFamily = OsMono, fontSize = 10.sp, color = p.muted))
            }
            items(hiddenApps, key = { it.packageName }) { app ->
                Row(
                    modifier = Modifier.fillMaxWidth().background(p.surface).border(1.dp, p.border).padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicText(app.label, style = TextStyle(fontFamily = OsMono, fontSize = 12.sp, color = p.ink))
                    BasicText(
                        text = "[UNHIDE]",
                        modifier = Modifier.clickable { controller.setHidden(app, false) },
                        style = TextStyle(fontFamily = OsMono, fontSize = 11.sp, color = p.accent)
                    )
                }
            }
        }
    }
}

@Composable
fun ShellButton(
    label: String,
    p: OsPaletteColors,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .background(p.surface)
            .border(1.dp, if (active) p.accent else p.border)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        BasicText(
            text = label,
            maxLines = 1,
            style = TextStyle(
                fontFamily = OsMono,
                fontSize = 11.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                color = if (active) p.accent else p.ink
            )
        )
    }
}

@Composable
private fun SmallBtn(label: String, p: OsPaletteColors, onClick: () -> Unit) {
    BasicText(
        text = label,
        modifier = Modifier
            .border(1.dp, p.border)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        style = TextStyle(fontFamily = OsMono, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = p.accent)
    )
}

@Composable
private fun InputBox(value: String, onValueChange: (String) -> Unit, placeholder: String, p: OsPaletteColors) {
    Box(
        modifier = Modifier.fillMaxWidth().background(p.surface).border(1.dp, p.border).padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        if (value.isEmpty()) {
            BasicText(placeholder, style = TextStyle(fontFamily = OsMono, fontSize = 12.sp, color = p.muted))
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(fontFamily = OsMono, fontSize = 12.sp, color = p.ink),
            cursorBrush = SolidColor(p.accent),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
