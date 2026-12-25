package com.os8a.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.os8a.launcher.model.OsPaletteColors
import com.os8a.launcher.ui.theme.OsMono

@Composable
fun CliInputBar(
    prompt: String,
    value: String,
    p: OsPaletteColors,
    placeholder: String = "help, alias, or = 12*8",
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(p.surface)
            .border(1.dp, p.border)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicText(
            text = "$prompt ",
            style = TextStyle(
                fontFamily = OsMono,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = p.accent
            )
        )
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                BasicText(
                    text = placeholder,
                    style = TextStyle(
                        fontFamily = OsMono,
                        fontSize = 12.sp,
                        color = p.muted
                    )
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = OsMono,
                    fontSize = 13.sp,
                    color = p.ink
                ),
                cursorBrush = SolidColor(p.accent),
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Go,
                    autoCorrectEnabled = false
                ),
                keyboardActions = KeyboardActions(
                    onGo = { onSubmit() },
                    onDone = { onSubmit() }
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
        BasicText(
            text = "[RUN]",
            modifier = Modifier
                .clickable(onClick = onSubmit)
                .padding(start = 8.dp),
            style = TextStyle(
                fontFamily = OsMono,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = p.accent
            )
        )
    }
}
