package com.os8a.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.os8a.launcher.model.HudState
import com.os8a.launcher.model.OsPaletteColors
import com.os8a.launcher.ui.theme.OsMono
import java.util.Locale

@Composable
fun StatusHud(
    hud: HudState,
    p: OsPaletteColors,
    showRam: Boolean,
    unreadCount: Int,
    onInboxTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ramUsedGb = String.format(Locale.US, "%.1f", hud.usedRamMb / 1024.0)
    val ramTotalGb = String.format(Locale.US, "%.1f", hud.totalRamMb / 1024.0)
    val batLabel = "BAT ${hud.batteryPct}%${if (hud.isCharging) "+" else ""}"
    val wifiLabel = if (hud.wifiConnected) "WIFI" else "OFF"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(p.surface)
            .border(1.dp, p.border)
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                text = hud.clockText,
                style = TextStyle(
                    fontFamily = OsMono,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = p.accent
                )
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    text = "MSG:$unreadCount",
                    modifier = Modifier
                        .border(1.dp, if (unreadCount > 0) p.accent else p.border)
                        .clickable(onClick = onInboxTap)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    style = TextStyle(
                        fontFamily = OsMono,
                        fontSize = 10.sp,
                        fontWeight = if (unreadCount > 0) FontWeight.Bold else FontWeight.Normal,
                        color = if (unreadCount > 0) p.accent else p.muted
                    )
                )
                BasicText(
                    text = "$batLabel | $wifiLabel",
                    style = TextStyle(
                        fontFamily = OsMono,
                        fontSize = 11.sp,
                        color = p.ink
                    )
                )
            }
        }
        if (showRam && hud.totalRamMb > 0L) {
            val pct = ((hud.usedRamMb.toFloat() / hud.totalRamMb.toFloat()) * 100f)
                .toInt()
                .coerceIn(0, 100)
            val blocks = (pct / 10).coerceIn(0, 10)
            val bar = "#".repeat(blocks) + "-".repeat(10 - blocks)
            BasicText(
                text = "RAM [$bar] $ramUsedGb/${ramTotalGb}G ($pct%)",
                modifier = Modifier.padding(top = 4.dp),
                style = TextStyle(
                    fontFamily = OsMono,
                    fontSize = 10.sp,
                    color = p.muted
                )
            )
        }
    }
}
