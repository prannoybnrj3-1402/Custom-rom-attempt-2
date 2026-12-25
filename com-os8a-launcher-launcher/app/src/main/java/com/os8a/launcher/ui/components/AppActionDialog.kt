package com.os8a.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.os8a.launcher.model.AppEntry
import com.os8a.launcher.model.OsPaletteColors
import com.os8a.launcher.ui.theme.OsMono

@Composable
fun AppActionDialog(
    app: AppEntry,
    p: OsPaletteColors,
    onDismiss: () -> Unit,
    onLaunch: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleHide: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.80f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .background(p.surface)
                .border(1.dp, p.accent)
                .clickable(enabled = false, onClick = {})
                .padding(16.dp)
        ) {
            BasicText(
                text = "[${app.code}] ${app.label}",
                style = TextStyle(
                    fontFamily = OsMono,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = p.accent
                )
            )
            BasicText(
                text = app.packageName,
                modifier = Modifier.padding(top = 2.dp, bottom = 14.dp),
                style = TextStyle(
                    fontFamily = OsMono,
                    fontSize = 11.sp,
                    color = p.muted
                )
            )

            ActionRow("1. Launch (${app.alias})", p.ink, p.border, onLaunch)
            ActionRow(
                if (app.isPinned) "2. Unpin from quick bar" else "2. Pin to quick bar",
                p.ink,
                p.border,
                onTogglePin
            )
            ActionRow(
                if (app.isHidden) "3. Unhide from drawer" else "3. Hide from drawer",
                p.ink,
                p.border,
                onToggleHide
            )
            ActionRow("4. App info", p.ink, p.border, onAppInfo)
            ActionRow("5. Uninstall", p.danger, p.border, onUninstall)
            ActionRow("0. Cancel", p.muted, p.border, onDismiss)
        }
    }
}

@Composable
private fun ActionRow(label: String, color: Color, border: Color, onClick: () -> Unit) {
    BasicText(
        text = label,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, border)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        style = TextStyle(
            fontFamily = OsMono,
            fontSize = 13.sp,
            color = color
        )
    )
}
