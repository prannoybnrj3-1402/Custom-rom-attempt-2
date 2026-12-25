package com.os8a.launcher.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.os8a.launcher.LauncherController
import com.os8a.launcher.data.NotificationBridge
import com.os8a.launcher.model.ActiveView
import com.os8a.launcher.model.AppEntry
import com.os8a.launcher.model.LogKind
import com.os8a.launcher.model.OsPaletteColors
import com.os8a.launcher.ui.components.AppActionDialog
import com.os8a.launcher.ui.components.CalculatorView
import com.os8a.launcher.ui.components.CliInputBar
import com.os8a.launcher.ui.components.ControlPanelView
import com.os8a.launcher.ui.components.InboxView
import com.os8a.launcher.ui.components.NotesView
import com.os8a.launcher.ui.components.SettingsView
import com.os8a.launcher.ui.components.StatusHud
import com.os8a.launcher.ui.components.TimerView
import com.os8a.launcher.ui.components.TodoView
import com.os8a.launcher.ui.components.ToolsHubView
import com.os8a.launcher.ui.theme.OsMono
import com.os8a.launcher.ui.theme.fontScaleFactor
import com.os8a.launcher.ui.theme.paletteFor
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LauncherScreen(controller: LauncherController) {
    val state by controller.state.collectAsState()
    val liveNotifs by NotificationBridge.notifications.collectAsState()
    var cliInput by remember { mutableStateOf("") }

    LaunchedEffect(liveNotifs) {
        controller.setNotifications(liveNotifs)
    }

    LaunchedEffect(state.timerRunning) {
        while (state.timerRunning) {
            delay(1000L)
            controller.tickTimer()
        }
    }

    val p = paletteFor(state.themeMode)
    val baseDensity = LocalDensity.current
    val scaledDensity = Density(
        density = baseDensity.density,
        fontScale = baseDensity.fontScale * fontScaleFactor(state.fontScale)
    )

    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(p.bg)
                .systemBarsPadding()
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusHud(
                    hud = state.hud,
                    p = p,
                    showRam = state.showRam,
                    unreadCount = state.notifications.size,
                    onInboxTap = { controller.setView(ActiveView.INBOX) }
                )

                val bodyModifier = Modifier.weight(1f).fillMaxWidth()

                when (state.view) {
                    ActiveView.HOME -> {
                        Column(modifier = bodyModifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (state.showAscii) {
                                BasicText(
                                    text = "+-- PINNED FAVORITES (HOLD FOR MENU) --+",
                                    style = TextStyle(fontFamily = OsMono, fontSize = 10.sp, color = p.muted)
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                state.pinnedApps.chunked(3).forEach { rowApps ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        rowApps.forEach { app ->
                                            AsciiTile(
                                                app = app,
                                                p = p,
                                                modifier = Modifier.weight(1f),
                                                onTap = { controller.launch(app) },
                                                onLongPress = { controller.selectAppForMenu(app) }
                                            )
                                        }
                                        repeat(3 - rowApps.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }

                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .background(p.surface)
                                    .border(1.dp, p.border)
                                    .padding(10.dp)
                            ) {
                                items(state.logs, key = { it.id }) { entry ->
                                    val color = when (entry.kind) {
                                        LogKind.CMD -> p.accent
                                        LogKind.ERR -> p.danger
                                        LogKind.SYS -> p.muted
                                        LogKind.OUT -> p.ink
                                    }
                                    BasicText(
                                        text = entry.text,
                                        modifier = Modifier.padding(vertical = 2.dp),
                                        style = TextStyle(fontFamily = OsMono, fontSize = 11.sp, color = color)
                                    )
                                }
                            }

                            CliInputBar(
                                prompt = state.prompt,
                                value = cliInput,
                                p = p,
                                onValueChange = { cliInput = it },
                                onSubmit = {
                                    controller.executeCommand(cliInput)
                                    cliInput = ""
                                }
                            )
                        }
                    }
                    ActiveView.DRAWER -> {
                        val filtered = remember(state.apps, state.drawerFilter) {
                            controller.matchApps(state.apps, state.drawerFilter, includeHidden = false)
                        }
                        Column(modifier = bodyModifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                BasicText(
                                    text = "APP INDEX (${filtered.size})",
                                    style = TextStyle(fontFamily = OsMono, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = p.accent)
                                )
                                BasicText(
                                    text = "[HOME]",
                                    modifier = Modifier.clickable { controller.setView(ActiveView.HOME) },
                                    style = TextStyle(fontFamily = OsMono, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = p.accent)
                                )
                            }
                            CliInputBar(
                                prompt = "/",
                                value = state.drawerFilter,
                                p = p,
                                placeholder = "filter visible apps",
                                onValueChange = { controller.updateDrawerFilter(it) },
                                onSubmit = { filtered.firstOrNull()?.let { controller.launch(it) } }
                            )
                            LazyColumn(
                                modifier = Modifier.weight(1f).fillMaxWidth().background(p.surface).border(1.dp, p.border)
                            ) {
                                items(filtered, key = { it.packageName }) { app ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .combinedClickable(
                                                onClick = { controller.launch(app) },
                                                onLongClick = { controller.selectAppForMenu(app) }
                                            )
                                            .border(0.5.dp, p.border)
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        BasicText(
                                            text = "${if (app.isPinned) "*" else " "} ${app.label}",
                                            style = TextStyle(fontFamily = OsMono, fontSize = 12.sp, color = p.ink)
                                        )
                                        BasicText(
                                            text = app.alias,
                                            style = TextStyle(fontFamily = OsMono, fontSize = 11.sp, color = p.muted)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    ActiveView.INBOX -> InboxView(state, controller, p, bodyModifier)
                    ActiveView.CTL -> ControlPanelView(state, controller, p, bodyModifier)
                    ActiveView.TOOLS -> ToolsHubView(controller, p, bodyModifier)
                    ActiveView.NOTES -> NotesView(state, controller, p, bodyModifier)
                    ActiveView.TODO -> TodoView(state, controller, p, bodyModifier)
                    ActiveView.CALC -> CalculatorView(p, bodyModifier)
                    ActiveView.TIMER -> TimerView(state, controller, p, bodyModifier)
                    ActiveView.SETTINGS -> SettingsView(state, controller, p, bodyModifier)
                }

                // Persistent OS-8A bottom navigation rail
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    NavSlot("HOME", state.view == ActiveView.HOME, p, Modifier.weight(1f)) {
                        controller.setView(ActiveView.HOME)
                    }
                    NavSlot("APPS", state.view == ActiveView.DRAWER, p, Modifier.weight(1f)) {
                        controller.setView(ActiveView.DRAWER)
                    }
                    NavSlot(
                        if (state.notifications.isNotEmpty()) "MSG(${state.notifications.size})" else "INBOX",
                        state.view == ActiveView.INBOX,
                        p,
                        Modifier.weight(1f)
                    ) {
                        controller.setView(ActiveView.INBOX)
                    }
                    NavSlot("CTL", state.view == ActiveView.CTL, p, Modifier.weight(1f)) {
                        controller.setView(ActiveView.CTL)
                    }
                    NavSlot(
                        "TOOLS",
                        state.view in listOf(
                            ActiveView.TOOLS,
                            ActiveView.NOTES,
                            ActiveView.TODO,
                            ActiveView.CALC,
                            ActiveView.TIMER,
                            ActiveView.SETTINGS
                        ),
                        p,
                        Modifier.weight(1f)
                    ) {
                        controller.setView(ActiveView.TOOLS)
                    }
                }
            }

            state.selectedApp?.let { app ->
                AppActionDialog(
                    app = app,
                    p = p,
                    onDismiss = { controller.selectAppForMenu(null) },
                    onLaunch = {
                        controller.selectAppForMenu(null)
                        controller.launch(app)
                    },
                    onTogglePin = { controller.togglePin(app) },
                    onToggleHide = { controller.setHidden(app, !app.isHidden) },
                    onAppInfo = { controller.openInfo(app) },
                    onUninstall = { controller.uninstall(app) }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AsciiTile(
    app: AppEntry,
    p: OsPaletteColors,
    modifier: Modifier,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    Column(
        modifier = modifier
            .height(62.dp)
            .background(p.surface)
            .border(1.dp, p.border)
            .combinedClickable(onClick = onTap, onLongClick = onLongPress)
            .padding(8.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        BasicText(
            text = "[${app.code}]",
            style = TextStyle(fontFamily = OsMono, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = p.accent)
        )
        BasicText(
            text = app.alias,
            maxLines = 1,
            style = TextStyle(fontFamily = OsMono, fontSize = 10.sp, color = p.muted)
        )
    }
}

@Composable
private fun NavSlot(
    label: String,
    active: Boolean,
    p: OsPaletteColors,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .background(p.surface)
            .border(1.dp, if (active) p.accent else p.border)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        BasicText(
            text = label,
            maxLines = 1,
            style = TextStyle(
                fontFamily = OsMono,
                fontSize = 10.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                color = if (active) p.accent else p.muted
            )
        )
    }
}
